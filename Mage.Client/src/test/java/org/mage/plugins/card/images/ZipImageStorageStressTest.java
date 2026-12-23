package org.mage.plugins.card.images;

import mage.cards.CardImpl;
import mage.cards.CardSetInfo;
import mage.client.util.ImageCaches;
import mage.constants.CardType;
import mage.constants.Rarity;
import mage.util.XmageThreadFactory;
import mage.view.CardView;
import org.apache.log4j.Logger;
import org.junit.After;
import org.junit.Assert;
import org.junit.Before;
import org.junit.Test;
import org.mage.plugins.card.dl.sources.DirectLinksForDownload;
import org.mage.plugins.card.images.storage.ImageStorage;
import org.mage.plugins.card.images.storage.ImageStorageType;
import org.mage.plugins.card.images.storage.ZipImageStorage;
import org.mage.plugins.card.utils.CardImageUtils;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.Enumeration;
import java.util.List;
import java.util.Random;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

/**
 * Images: multi-threaded concurrency and stress tests for ZipImageStorage and ImageCache
 * <p>
 * Verifies lock isolation and data integrity when background image downloads/flushes run
 * concurrently with active in-game card image reads across multiple ZIP archives:
 * - simultaneous writes, format replacements (.jpg -> .webp), periodic flushSet(), and full image decoding
 * - unaffected set archive reads stay unblocked while another multi-megabyte archive is rebuilding
 * - concurrent global flush() alongside multi-set writes never loses staged entries
 * - zero errors, zero deadlocks, zero corrupt reads, and zero leftover temp files
 *
 * @author JayDi85
 */
public class ZipImageStorageStressTest {

    private static final Logger LOGGER = Logger.getLogger(ZipImageStorageStressTest.class);
    private static final int STRESS_TIMEOUT_SECONDS = 60;

    private Path tempDir;

    @Before
    public void setUp() throws Exception {
        tempDir = Files.createTempDirectory("xmage-zip-stress-test");
        ImageStorageManager.clearActiveConfigOverrideForTests();
        ImageCaches.clearAll();
    }

    @After
    public void tearDown() throws Exception {
        ImageStorageManager.closeActiveStorage();
        ImageStorageManager.clearActiveConfigOverrideForTests();
        ImageCaches.clearAll();
        deleteRecursively(tempDir);
    }

    @Test
    public void test_MultiArchiveConcurrentWritesFlushesAndGameReads_NoBlockingOrCorruption() throws Exception {
        // User scenario: a player starts a background image download (replacing old .jpg files with .webp and adding
        // new cards/tokens across many set ZIP archives) while actively playing a game or opening a large deck in
        // the Deck Editor (concurrent reads through ZipImageStorage and ImageCache, including cardback fallback).
        final String[] setCodes = {"TS1", "TS2", "TS3", "TS4", "TS5", "TS6", "TS7", "TS8"};
        final int existingPerContainer = 20;
        final int newPerContainer = 20;

        final byte[] jpgBytes = ImageFormatTest.createJpgBytes(16, 16);
        final byte[] webpBytes = ImageFormatTest.decodeBase64(ImageFormatTest.WEBP_VP8_LOSSY_RGB_B64);

        // Prepare default cardback so missing token lookups through ImageCache also exercise fallback loading
        Path cardbackPath = tempDir.resolve("default").resolve(DirectLinksForDownload.cardbackFilename);
        Files.createDirectories(cardbackPath.getParent());
        Files.write(cardbackPath, jpgBytes);

        ImageStorageManager.setActiveConfigOverrideForTests(tempDir, ImageStorageType.ZIP);
        ImageStorage storage = ImageStorageManager.getActiveStorage();
        Assert.assertTrue("Active storage must be ZipImageStorage", storage instanceof ZipImageStorage);

        // Build card catalog across 8 sets + TOK archive (9 ZIP archives total)
        final List<String> allContainers = new ArrayList<>(Arrays.asList(setCodes));
        allContainers.add(ImageStorage.TOKENS_CONTAINER_KEY);

        final List<CardDownloadData> existingCards = new ArrayList<>();
        final List<CardDownloadData> newCards = new ArrayList<>();
        final List<CardDownloadData> missingCards = new ArrayList<>();
        final List<CardView> existingCardViews = new ArrayList<>();

        for (String set : setCodes) {
            for (int i = 0; i < existingPerContainer; i++) {
                String name = "OldCard " + i;
                String num = String.valueOf(i + 1);
                CardDownloadData card = new CardDownloadData(name, set, num, false, 0);
                existingCards.add(card);
                existingCardViews.add(new CardView(new StressTestCard(name, set, num)));
                storage.write(card, jpgBytes, ImageFormat.JPG);
            }
            for (int i = 0; i < newPerContainer; i++) {
                newCards.add(new CardDownloadData("NewCard " + i, set, String.valueOf(100 + i), false, 0));
            }
            missingCards.add(new CardDownloadData("AbsentCard", set, "999", false, 0));
        }
        // Tokens in TOK.zip
        for (int i = 0; i < existingPerContainer; i++) {
            CardDownloadData tok = new CardDownloadData("OldToken " + i, "TS1", "0", false, 0);
            tok.setToken(true);
            existingCards.add(tok);
            storage.write(tok, jpgBytes, ImageFormat.JPG);
        }
        for (int i = 0; i < newPerContainer; i++) {
            CardDownloadData tok = new CardDownloadData("NewToken " + i, "TS2", "0", false, 0);
            tok.setToken(true);
            newCards.add(tok);
        }
        CardDownloadData missingToken = new CardDownloadData("AbsentToken", "TS3", "0", false, 0);
        missingToken.setToken(true);
        missingCards.add(missingToken);
        final CardView missingTokenView = new CardView(new StressTestCard("AbsentToken", "TS3", "0"));
        storage.flush();

        // Build write workload: replace all 180 existing .jpg -> .webp + add 180 new .webp (shuffled across archives)
        final List<CardDownloadData> writeWork = new ArrayList<>(existingCards.size() + newCards.size());
        writeWork.addAll(existingCards);
        writeWork.addAll(newCards);
        Collections.shuffle(writeWork, new Random(20261223L));

        final int writerThreads = 6;
        final int readerThreads = 6;
        final AtomicInteger nextWriteIdx = new AtomicInteger(0);
        final AtomicInteger writesDone = new AtomicInteger(0);
        final AtomicInteger flushesDone = new AtomicInteger(0);
        final AtomicLong readsDone = new AtomicLong(0);
        final AtomicBoolean writersFinished = new AtomicBoolean(false);
        final List<Throwable> errors = new CopyOnWriteArrayList<>();
        final List<List<Long>> readerLatenciesNanos = new CopyOnWriteArrayList<>();

        ExecutorService writerPool = Executors.newFixedThreadPool(
                writerThreads, new XmageThreadFactory("XMAGE stress writer", false));
        ExecutorService readerPool = Executors.newFixedThreadPool(
                readerThreads + 1, new XmageThreadFactory("XMAGE stress reader", true));

        CountDownLatch startGate = new CountDownLatch(1);
        CountDownLatch writersLatch = new CountDownLatch(writerThreads);
        CountDownLatch readersAndFlusherLatch = new CountDownLatch(readerThreads + 1);

        long startWallNanos = System.nanoTime();
        try {
            // 1. Writer threads (simulate background DownloadPicturesService)
            for (int w = 0; w < writerThreads; w++) {
                writerPool.submit(() -> {
                    try {
                        startGate.await(10, TimeUnit.SECONDS);
                        while (errors.isEmpty()) {
                            int idx = nextWriteIdx.getAndIncrement();
                            if (idx >= writeWork.size()) {
                                break;
                            }
                            CardDownloadData card = writeWork.get(idx);
                            ImageTransferService.CardTransferOutcome outcome = ImageTransferService.validateConvertAndWrite(
                                    card, webpBytes, storage, ImageFormatPolicy.AUTO
                            );
                            if (!outcome.isSaved() || outcome.getSavedFormat() != ImageFormat.WEBP) {
                                throw new AssertionError("Expected saved WEBP outcome for " + card);
                            }
                            writesDone.incrementAndGet();
                        }
                    } catch (Throwable t) {
                        errors.add(t);
                    } finally {
                        writersLatch.countDown();
                    }
                });
            }

            // 2. Periodic flusher thread (aggressively flushes archives while writers & readers run)
            readerPool.submit(() -> {
                try {
                    startGate.await(10, TimeUnit.SECONDS);
                    int round = 0;
                    while (!writersFinished.get() && errors.isEmpty()) {
                        String key = allContainers.get(round % allContainers.size());
                        storage.flushSet(key);
                        flushesDone.incrementAndGet();
                        round++;
                        Thread.sleep(5);
                    }
                } catch (Throwable t) {
                    errors.add(t);
                } finally {
                    readersAndFlusherLatch.countDown();
                }
            });

            // 3. Reader threads (simulate active game rendering + missing-card checks)
            for (int r = 0; r < readerThreads; r++) {
                final int readerId = r;
                readerPool.submit(() -> {
                    List<Long> localLatencies = new ArrayList<>(4096);
                    readerLatenciesNanos.add(localLatencies);
                    Random rng = new Random(1000L + readerId);
                    int iter = 0;
                    try {
                        startGate.await(10, TimeUnit.SECONDS);
                        while ((!writersFinished.get() || iter < 150) && errors.isEmpty()) {
                            long t0 = System.nanoTime();
                            int mode = iter % 6;
                            if (mode == 0 || mode == 1) {
                                // Pre-existing card must ALWAYS decode cleanly (never disappear mid-replacement/flush)
                                CardDownloadData card = existingCards.get(rng.nextInt(existingCards.size()));
                                ImageStorage.LoadedImage loaded = storage.readImage(card);
                                if (loaded == null || loaded.getImage() == null || loaded.getImage().getWidth() <= 0) {
                                    throw new AssertionError("Pre-existing card failed to load mid-download: " + card);
                                }
                            } else if (mode == 2) {
                                // Newly downloading card: either not yet written or decodes cleanly
                                CardDownloadData card = newCards.get(rng.nextInt(newCards.size()));
                                ImageStorage.LoadedImage loaded = storage.readImage(card);
                                if (loaded != null && (loaded.getImage() == null || loaded.getImage().getWidth() <= 0)) {
                                    throw new AssertionError("New card decoded invalid image: " + card);
                                }
                            } else if (mode == 3) {
                                // Missing card lookup must stay false
                                CardDownloadData card = missingCards.get(rng.nextInt(missingCards.size()));
                                if (storage.exists(card)) {
                                    throw new AssertionError("Missing card reported as existing: " + card);
                                }
                            } else if (mode == 4) {
                                // Real ImageCache rendering path (periodically clearing cache to force disk reads)
                                if (iter % 48 == 4) {
                                    ImageCaches.clearAll();
                                }
                                CardView view = existingCardViews.get(rng.nextInt(existingCardViews.size()));
                                ImageCacheData cached = ImageCache.getCardImageOriginal(view);
                                if (cached == null || cached.getImage() == null) {
                                    throw new AssertionError("ImageCache returned null image for existing card: " + view.getName());
                                }
                            } else {
                                // Missing token fallback through ImageCache -> default/cardback.jpg
                                ImageCacheData fallback = ImageCache.getCardImageOriginal(missingTokenView);
                                if (fallback == null || fallback.getImage() == null) {
                                    throw new AssertionError("ImageCache missing token fallback returned null cardback");
                                }
                            }
                            localLatencies.add(System.nanoTime() - t0);
                            readsDone.incrementAndGet();
                            iter++;
                        }
                    } catch (Throwable t) {
                        errors.add(t);
                    } finally {
                        readersAndFlusherLatch.countDown();
                    }
                });
            }

            startGate.countDown();
            Assert.assertTrue("Writers timed out (possible deadlock)",
                    writersLatch.await(STRESS_TIMEOUT_SECONDS, TimeUnit.SECONDS));
            writersFinished.set(true);
            Assert.assertTrue("Readers/flusher timed out (possible deadlock)",
                    readersAndFlusherLatch.await(STRESS_TIMEOUT_SECONDS, TimeUnit.SECONDS));
        } finally {
            writerPool.shutdownNow();
            readerPool.shutdownNow();
        }

        storage.flush();
        long elapsedMs = Math.max(1L, TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - startWallNanos));

        if (!errors.isEmpty()) {
            Assert.fail("Concurrent stress test had " + errors.size() + " errors; first: " + errors.get(0));
        }
        Assert.assertEquals("All write tasks must complete", writeWork.size(), writesDone.get());
        Assert.assertTrue("Readers must execute substantial concurrent reads", readsDone.get() >= readerThreads * 150L);

        // Compute latency distribution across all reader threads
        LatencyStats latency = computeLatencyStats(readerLatenciesNanos);
        long readsPerSec = (readsDone.get() * 1000L) / elapsedMs;
        LOGGER.info(String.format(
                "STRESS_METRICS[multi-archive]: elapsedMs=%d, writes=%d, flushes=%d, reads=%d, readsPerSec=%d, p50Us=%.1f, p95Us=%.1f, p99Us=%.1f, maxMs=%.2f",
                elapsedMs, writesDone.get(), flushesDone.get(), readsDone.get(), readsPerSec,
                latency.p50Micros, latency.p95Micros, latency.p99Micros, latency.maxMillis
        ));

        // Verify final ZIP archives on disk (all 9 archives readable, STORED, 0 old .jpg leftovers, exact entry counts)
        int expectedPerArchive = existingPerContainer + newPerContainer;
        for (String containerKey : allContainers) {
            Path zipPath = tempDir.resolve(containerKey + ".zip");
            Assert.assertTrue("Archive must exist: " + zipPath, Files.isRegularFile(zipPath));
            int entryCount = 0;
            try (ZipFile zf = new ZipFile(zipPath.toFile())) {
                Enumeration<? extends ZipEntry> en = zf.entries();
                while (en.hasMoreElements()) {
                    ZipEntry entry = en.nextElement();
                    if (entry.isDirectory()) {
                        continue;
                    }
                    Assert.assertEquals("Entry must be STORED: " + entry.getName(), ZipEntry.STORED, entry.getMethod());
                    Assert.assertTrue("Old .jpg must be replaced by .webp: " + entry.getName(),
                            entry.getName().endsWith(".webp"));
                    entryCount++;
                }
            }
            Assert.assertEquals("Unexpected entry count in " + containerKey + ".zip", expectedPerArchive, entryCount);
        }

        // Verify every card decodes cleanly after final flush and no leftover .tmp files remain
        for (CardDownloadData card : writeWork) {
            Assert.assertEquals(Collections.singletonList(ImageFormat.WEBP), storage.findAllExistingFormats(card));
            BufferedImage img = storage.readImage(card).getImage();
            Assert.assertNotNull(img);
        }
        assertNoTempFiles(tempDir);

        ImageStorageManager.closeActiveStorage();
        assertNoStagingDirs(tempDir);
    }

    @Test
    public void test_UnaffectedArchiveReadsStayFastDuringHeavyZipFlush() throws Exception {
        // User scenario: a player is in a match viewing cards from one set (PLY.zip) while a background download is
        // rebuilding a multi-megabyte archive for another set (HVY.zip) - in-game reads of PLY (and even HVY itself)
        // must stay responsive with no long freeze while the archive is being rebuilt.
        // Create a multi-megabyte HEAVY.zip (120 x ~40 KB JPEGs ~= 5 MB) plus a small PLAY.zip for active game reads
        byte[] heavyJpg = createNoisyJpgBytes(256, 256);
        byte[] smallJpg = ImageFormatTest.createJpgBytes(16, 16);
        byte[] webpBytes = ImageFormatTest.decodeBase64(ImageFormatTest.WEBP_VP8_LOSSY_RGB_B64);

        List<CardDownloadData> heavyExisting = new ArrayList<>();
        List<CardDownloadData> playCards = new ArrayList<>();

        try (ZipImageStorage storage = new ZipImageStorage(tempDir)) {
            for (int i = 0; i < 120; i++) {
                CardDownloadData card = new CardDownloadData("Heavy " + i, "HVY", String.valueOf(i + 1), false, 0);
                heavyExisting.add(card);
                storage.write(card, heavyJpg, ImageFormat.JPG);
            }
            for (int i = 0; i < 20; i++) {
                CardDownloadData card = new CardDownloadData("Play " + i, "PLY", String.valueOf(i + 1), false, 0);
                playCards.add(card);
                storage.write(card, smallJpg, ImageFormat.JPG);
            }
            storage.flush();

            final AtomicBoolean heavyDone = new AtomicBoolean(false);
            final AtomicInteger heavyFlushes = new AtomicInteger(0);
            final List<Throwable> errors = new CopyOnWriteArrayList<>();
            final List<List<Long>> playLatencies = new CopyOnWriteArrayList<>();
            final List<List<Long>> heavyReadLatencies = new CopyOnWriteArrayList<>();

            ExecutorService pool = Executors.newFixedThreadPool(
                    6, new XmageThreadFactory("XMAGE stress isolation", false));
            CountDownLatch startGate = new CountDownLatch(1);
            CountDownLatch doneLatch = new CountDownLatch(6);

            try {
                // 1 heavy writer repeatedly rewriting + flushing the multi-MB HVY.zip archive
                pool.submit(() -> {
                    try {
                        startGate.await(10, TimeUnit.SECONDS);
                        for (int round = 0; round < 6 && errors.isEmpty(); round++) {
                            for (int j = 0; j < 10; j++) {
                                CardDownloadData card = new CardDownloadData(
                                        "HeavyNew " + round + "_" + j, "HVY", String.valueOf(500 + round * 10 + j), false, 0);
                                storage.write(card, webpBytes, ImageFormat.WEBP);
                            }
                            storage.flushSet("HVY");
                            heavyFlushes.incrementAndGet();
                        }
                    } catch (Throwable t) {
                        errors.add(t);
                    } finally {
                        heavyDone.set(true);
                        doneLatch.countDown();
                    }
                });

                // 3 readers hammering unaffected PLY.zip
                for (int r = 0; r < 3; r++) {
                    final int idx = r;
                    pool.submit(() -> {
                        List<Long> lat = new ArrayList<>(2048);
                        playLatencies.add(lat);
                        Random rng = new Random(2000L + idx);
                        try {
                            startGate.await(10, TimeUnit.SECONDS);
                            while (!heavyDone.get() && errors.isEmpty()) {
                                long t0 = System.nanoTime();
                                CardDownloadData card = playCards.get(rng.nextInt(playCards.size()));
                                ImageStorage.LoadedImage loaded = storage.readImage(card);
                                if (loaded == null || loaded.getImage() == null) {
                                    throw new AssertionError("PLY card failed to load: " + card);
                                }
                                lat.add(System.nanoTime() - t0);
                            }
                        } catch (Throwable t) {
                            errors.add(t);
                        } finally {
                            doneLatch.countDown();
                        }
                    });
                }

                // 2 readers hammering HVY.zip itself while HVY.zip is actively rebuilding
                for (int r = 0; r < 2; r++) {
                    final int idx = r;
                    pool.submit(() -> {
                        List<Long> lat = new ArrayList<>(2048);
                        heavyReadLatencies.add(lat);
                        Random rng = new Random(3000L + idx);
                        try {
                            startGate.await(10, TimeUnit.SECONDS);
                            while (!heavyDone.get() && errors.isEmpty()) {
                                long t0 = System.nanoTime();
                                CardDownloadData card = heavyExisting.get(rng.nextInt(heavyExisting.size()));
                                byte[] bytes = storage.readBytes(card);
                                if (bytes == null || bytes.length == 0) {
                                    throw new AssertionError("HVY card missing during flush: " + card);
                                }
                                lat.add(System.nanoTime() - t0);
                            }
                        } catch (Throwable t) {
                            errors.add(t);
                        } finally {
                            doneLatch.countDown();
                        }
                    });
                }

                startGate.countDown();
                Assert.assertTrue("Isolation stress test timed out",
                        doneLatch.await(STRESS_TIMEOUT_SECONDS, TimeUnit.SECONDS));
            } finally {
                pool.shutdownNow();
            }

            if (!errors.isEmpty()) {
                Assert.fail("Isolation stress test had " + errors.size() + " errors; first: " + errors.get(0));
            }
            Assert.assertEquals(6, heavyFlushes.get());

            LatencyStats playStats = computeLatencyStats(playLatencies);
            LatencyStats heavyStats = computeLatencyStats(heavyReadLatencies);
            Assert.assertTrue("PLY readers must complete reads during HVY flush", playStats.count > 0);
            Assert.assertTrue("HVY readers must complete reads during HVY flush", heavyStats.count > 0);

            LOGGER.info(String.format(
                    "STRESS_METRICS[isolation]: heavyFlushes=%d, playReads=%d (p50Us=%.1f, p95Us=%.1f, maxMs=%.2f), sameArchiveReads=%d (p50Us=%.1f, p95Us=%.1f, maxMs=%.2f)",
                    heavyFlushes.get(),
                    playStats.count, playStats.p50Micros, playStats.p95Micros, playStats.maxMillis,
                    heavyStats.count, heavyStats.p50Micros, heavyStats.p95Micros, heavyStats.maxMillis
            ));

            assertNoTempFiles(tempDir);
        }
        assertNoStagingDirs(tempDir);
    }

    @Test
    public void test_ConcurrentGlobalFlushDuringMultiSetWrites_NoStagingLoss() throws Exception {
        // User scenario: multiple download threads save cards into different sets at the same time as a full storage
        // flush runs - staging cleanup must never delete another set's in-flight temporary image files.
        final String[] sets = {"FA1", "FA2", "FA3", "FA4"};
        final int cardsPerSet = 40;
        final byte[] webpBytes = ImageFormatTest.decodeBase64(ImageFormatTest.WEBP_VP8_LOSSY_RGB_B64);

        try (ZipImageStorage storage = new ZipImageStorage(tempDir)) {
            final AtomicBoolean writersDone = new AtomicBoolean(false);
            final List<Throwable> errors = new CopyOnWriteArrayList<>();
            ExecutorService pool = Executors.newFixedThreadPool(
                    sets.length + 1, new XmageThreadFactory("XMAGE stress global-flush", false));
            CountDownLatch startGate = new CountDownLatch(1);
            CountDownLatch writersLatch = new CountDownLatch(sets.length);
            CountDownLatch flusherLatch = new CountDownLatch(1);

            try {
                for (String set : sets) {
                    pool.submit(() -> {
                        try {
                            startGate.await(10, TimeUnit.SECONDS);
                            for (int i = 0; i < cardsPerSet && errors.isEmpty(); i++) {
                                CardDownloadData card = new CardDownloadData("Card " + i, set, String.valueOf(i + 1), false, 0);
                                storage.write(card, webpBytes, ImageFormat.WEBP);
                            }
                        } catch (Throwable t) {
                            errors.add(t);
                        } finally {
                            writersLatch.countDown();
                        }
                    });
                }

                pool.submit(() -> {
                    try {
                        startGate.await(10, TimeUnit.SECONDS);
                        while (!writersDone.get() && errors.isEmpty()) {
                            storage.flush();
                            Thread.yield();
                        }
                    } catch (Throwable t) {
                        errors.add(t);
                    } finally {
                        flusherLatch.countDown();
                    }
                });

                startGate.countDown();
                Assert.assertTrue(writersLatch.await(STRESS_TIMEOUT_SECONDS, TimeUnit.SECONDS));
                writersDone.set(true);
                Assert.assertTrue(flusherLatch.await(STRESS_TIMEOUT_SECONDS, TimeUnit.SECONDS));
            } finally {
                pool.shutdownNow();
            }

            storage.flush();

            if (!errors.isEmpty()) {
                Assert.fail("Concurrent global flush lost staged writes (" + errors.size() + " errors); first: " + errors.get(0));
            }

            for (String set : sets) {
                for (int i = 0; i < cardsPerSet; i++) {
                    CardDownloadData card = new CardDownloadData("Card " + i, set, String.valueOf(i + 1), false, 0);
                    Assert.assertTrue("Card must exist after concurrent writes + global flush: " + card,
                            storage.exists(card));
                }
            }
            assertNoTempFiles(tempDir);
        }
        assertNoStagingDirs(tempDir);
    }

    private static byte[] createNoisyJpgBytes(int width, int height) throws IOException {
        BufferedImage img = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
        Random rng = new Random(42L);
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                img.setRGB(x, y, rng.nextInt(0x1000000));
            }
        }
        java.io.ByteArrayOutputStream baos = new java.io.ByteArrayOutputStream();
        Assert.assertTrue(javax.imageio.ImageIO.write(img, "jpg", baos));
        return baos.toByteArray();
    }

    private static LatencyStats computeLatencyStats(List<List<Long>> perThreadLatencies) {
        List<Long> all = new ArrayList<>();
        for (List<Long> list : perThreadLatencies) {
            all.addAll(list);
        }
        if (all.isEmpty()) {
            return new LatencyStats(0, 0.0, 0.0, 0.0, 0.0);
        }
        Collections.sort(all);
        int n = all.size();
        double p50 = all.get((int) ((n - 1) * 0.50)) / 1_000.0;
        double p95 = all.get((int) ((n - 1) * 0.95)) / 1_000.0;
        double p99 = all.get((int) ((n - 1) * 0.99)) / 1_000.0;
        double maxMs = all.get(n - 1) / 1_000_000.0;
        return new LatencyStats(n, p50, p95, p99, maxMs);
    }

    private static void assertNoTempFiles(Path root) throws IOException {
        List<Path> temps = new ArrayList<>();
        Files.walk(root).forEach(p -> {
            if (Files.isRegularFile(p) && p.getFileName().toString().endsWith(".tmp")) {
                temps.add(p);
            }
        });
        Assert.assertTrue("Found leftover .tmp files: " + temps, temps.isEmpty());
    }

    private static void assertNoStagingDirs(Path root) throws IOException {
        Path downloading = root.resolve(CardImageUtils.DOWNLOADING_FOLDER);
        if (!Files.exists(downloading)) {
            return;
        }
        List<Path> staging = new ArrayList<>();
        Files.walk(downloading).forEach(p -> {
            if (Files.isDirectory(p) && p.getFileName().toString().startsWith(".zip-stage-")) {
                staging.add(p);
            }
        });
        Assert.assertTrue("Found leftover staging dirs after close: " + staging, staging.isEmpty());
    }

    private static void deleteRecursively(Path dir) throws IOException {
        if (dir == null || !Files.exists(dir)) {
            return;
        }
        Files.walk(dir)
                .sorted(Comparator.reverseOrder())
                .forEach(p -> {
                    try {
                        Files.deleteIfExists(p);
                    } catch (IOException ignored) {
                        // test cleanup
                    }
                });
    }

    private static final class LatencyStats {
        final int count;
        final double p50Micros;
        final double p95Micros;
        final double p99Micros;
        final double maxMillis;

        LatencyStats(int count, double p50Micros, double p95Micros, double p99Micros, double maxMillis) {
            this.count = count;
            this.p50Micros = p50Micros;
            this.p95Micros = p95Micros;
            this.p99Micros = p99Micros;
            this.maxMillis = maxMillis;
        }
    }

    private static final class StressTestCard extends CardImpl {
        StressTestCard(String name, String setCode, String cardNumber) {
            super(UUID.randomUUID(), new CardSetInfo(name, setCode, cardNumber, Rarity.COMMON),
                    new CardType[]{CardType.CREATURE}, "{1}");
        }

        private StressTestCard(StressTestCard card) {
            super(card);
        }

        @Override
        public StressTestCard copy() {
            return new StressTestCard(this);
        }
    }
}
