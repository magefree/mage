package org.mage.plugins.card.images;

import mage.cards.Card;
import mage.cards.CardGraphicInfo;
import mage.cards.CardImpl;
import mage.cards.CardSetInfo;
import mage.cards.MeldCard;
import mage.cards.ModalDoubleFacedCard;
import mage.cards.TransformingDoubleFacedCard;
import mage.cards.repository.CardInfo;
import mage.client.ClientGuiTestBase;
import mage.client.dialog.DownloadImagesDialog;
import mage.client.dialog.PreferencesDialog;
import mage.client.remote.XmageURLConnection;
import mage.client.util.GUISizeHelper;
import mage.client.util.ImageCaches;
import mage.constants.CardType;
import mage.constants.Rarity;
import mage.constants.SubType;
import mage.view.CardView;
import org.apache.log4j.AppenderSkeleton;
import org.apache.log4j.Level;
import org.apache.log4j.Logger;
import org.apache.log4j.spi.LoggingEvent;
import org.junit.After;
import org.junit.Assert;
import org.junit.Before;
import org.junit.Test;
import org.mage.plugins.card.dl.DownloadServiceInfo;
import org.mage.plugins.card.dl.sources.CardImageSource;
import org.mage.plugins.card.dl.sources.CardImageUrls;
import org.mage.plugins.card.dl.sources.DirectLinksForDownload;
import org.mage.plugins.card.images.storage.ImageStorage;
import org.mage.plugins.card.utils.CardImageUtils;

import javax.imageio.ImageIO;
import javax.swing.*;
import java.awt.event.ActionEvent;
import java.awt.image.BufferedImage;
import java.beans.PropertyChangeListener;
import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.lang.reflect.Field;
import java.net.HttpURLConnection;
import java.nio.ByteBuffer;
import java.nio.channels.FileChannel;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.StandardOpenOption;
import java.util.*;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.BooleanSupplier;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

/**
 * Images download: images download, save and GUI refresh tests without real network usage
 * <p>
 * all downloaded images must be saved and GUI must be refreshed one time after it
 * <p>
 * Features:
 * - use fake network and isolated app's preferences (settings cache only, user's settings untouched) to simulate real downloads and saves;
 * - tests whole images lifecycle (check -> queue -> download -> save -> finish and refresh)
 * - tests multithreads, thread safe downloads and saves, and data consistence;
 * - tests GUI update after download (one time and after the last image; EDT usage is a separate task, see PR #16497);
 * - tests different storages:
 * ---- jpg inside zip files;
 * ---- jpg inside folders;
 * ---- TODO: webp inside folders;
 * - tests different problems:
 * ---- broken archives (on check and on save);
 * ---- broken or zero size files;
 * ---- broken url, broken website and non-image results, blocked network (as a fake network fail, see TestDownloadService);
 * - tests different images:
 * ----- cards;
 * ----- tokens;
 * - tests cancel actions;
 * - tests finish and cleanup files;
 * - tests re-downloads and forced re-download;
 * - tests download and miss stats;
 * - tests max errors stops;
 * - tests http errors: failed images (404, 5xx, 403, no response) stop the download after max fails in a row only
 * ---- (any good image resets it, so a broken set or many missing images can't stop the whole download);
 * - tests rate limit (HTTP 429): the download stops at once, no more requests (alternative urls too), clear message, next start works;
 * - tests read only storage (e.g. Program Files on Windows);
 * - tests archive changed by another program while download runs;
 * - tests images reading by a game while download runs (no errors, no locks, periodic archives save);
 * - tests double faced (transforming and modal) and meld cards (single entry per side, exact collector numbers, various art);
 * - tests dialog re-open while a cancelled download is finishing (lists reload waits the finish, cancel is not reset);
 * - tests errors on download finish (dialog's controls must be enabled after any errors);
 *
 * @author JayDi85
 */
public class DownloadPicturesServiceTest extends ClientGuiTestBase {

    private static final Logger logger = Logger.getLogger(DownloadPicturesServiceTest.class);

    private static final byte[] VALID_TEST_JPG = createValidLargeJpg();
    private static final byte[] VALID_TEST_WEBP = ImageFormatTest.decodeBase64(ImageFormatTest.WEBP_VP8_LOSSY_RGB_B64);
    private static final int IMAGE_SIZE_BYTES = VALID_TEST_JPG.length; // valid JPEG > 5 KB
    private static final String[] SET_CODES = {"TS1", "TS2", "TS3", "TS4", "TS5"};
    private static final int DOWNLOAD_THREADS = 10;

    private static byte[] createValidLargeJpg() {
        try {
            BufferedImage img = new BufferedImage(160, 160, BufferedImage.TYPE_INT_RGB);
            for (int y = 0; y < 160; y++) {
                for (int x = 0; x < 160; x++) {
                    int r = (x * 7 + y * 13) & 0xFF;
                    int g = (x * 11 ^ y * 5) & 0xFF;
                    int b = ((x * y) + x + y) & 0xFF;
                    img.setRGB(x, y, (r << 16) | (g << 8) | b);
                }
            }
            java.io.ByteArrayOutputStream baos = new java.io.ByteArrayOutputStream();
            if (!ImageIO.write(img, "jpg", baos)) {
                throw new IllegalStateException("No JPEG writer available");
            }
            byte[] bytes = baos.toByteArray();
            if (bytes.length < 5 * 1024) {
                throw new IllegalStateException("Test JPEG too small: " + bytes.length);
            }
            return bytes;
        } catch (IOException e) {
            throw new IllegalStateException("Can't build test JPEG", e);
        }
    }

    private File imagesDir;
    private final Map<String, String> oldSettings = new HashMap<>();

    @Before
    public void setUp() throws Exception {
        imagesDir = Files.createTempDirectory("xmage-images-test").toFile();

        // use own images folder (settings cache only, real user's settings are untouched)
        setCachedSetting(PreferencesDialog.KEY_CARD_IMAGES_USE_DEFAULT, "false");
        setCachedSetting(PreferencesDialog.KEY_CARD_IMAGES_PATH, imagesDir.getAbsolutePath());
        setCachedSetting(PreferencesDialog.KEY_CARD_IMAGES_SAVE_TO_ZIP, "true");
        setCachedSetting(PreferencesDialog.KEY_CARD_IMAGES_FORMAT_POLICY, ImageFormatPolicy.AUTO.getCode());
    }

    @After
    public void tearDown() throws Exception {
        // drain pending finishDownloadInSwingThread / GUI refresh tasks before closing storage and deleting temp dir
        drainSwing();
        ImageStorageManager.closeActiveStorage();
        for (Map.Entry<String, String> entry : oldSettings.entrySet()) {
            setCachedSetting(entry.getKey(), entry.getValue());
        }
        onSwing(GUISizeHelper::calculateGUISizes); // restore fonts on Swing EDT
        deleteFolder(imagesDir);
    }

    @Test
    public void test_DialogCreation_RequiresSwingThread() throws Exception {
        Assert.assertFalse("test thread must not be the Swing EDT", SwingUtilities.isEventDispatchThread());

        // Negative case: constructing the service or dialog off the Swing EDT must fail fast
        // instead of racing with LookAndFeel / theme initialization on the EDT
        Assert.assertThrows(IllegalArgumentException.class, () -> new TestDownloadService(0));
        Assert.assertThrows(IllegalArgumentException.class, () -> new DownloadImagesDialog() {
            @Override
            public void makeWindowCentered() {
                // headless tests have no display screen
            }
        });
        // Clear expected off-EDT Swing dirties from JInternalFrame super() before ensureRunInGUISwingThread() threw
        consumeEdtViolations();

        // Positive case: constructing on the Swing EDT succeeds cleanly
        TestDownloadService service = createService(0);
        Assert.assertNotNull(service.getDialogForTests());
    }

    @Test
    public void test_OffEdtMessageUpdates_DispatchOntoSwingThread() throws Exception {
        Assert.assertFalse("test thread must not be the Swing EDT", SwingUtilities.isEventDispatchThread());

        TestDownloadService service = createService(0);

        // Worker / non-EDT updates must dispatch onto EDT instead of mutating Swing components off-EDT
        service.updateGlobalMessage("Worker status");
        service.updateProgressMessage("3 of 10", 3, 10);
        drainSwing();

        List<String> offEdtSites = consumeEdtViolations();
        Assert.assertTrue("Off-EDT message updates must not mutate Swing components off EDT, saw: " + offEdtSites,
                offEdtSites.isEmpty());
        onSwing(() -> {
            Assert.assertEquals("Worker status", service.getGlobalMessageForTests());
            Assert.assertEquals("3 of 10", service.getDialogForTests().getProgressBar().getString());
            Assert.assertEquals(3, service.getDialogForTests().getProgressBar().getValue());
            Assert.assertEquals(10, service.getDialogForTests().getProgressBar().getMaximum());

            // On-EDT updates apply immediately without queuing
            service.updateGlobalMessage("Ready");
            service.updateProgressMessage("Done", 10, 10);
            Assert.assertEquals("Ready", service.getGlobalMessageForTests());
            Assert.assertEquals("Done", service.getDialogForTests().getProgressBar().getString());
            Assert.assertEquals(10, service.getDialogForTests().getProgressBar().getValue());
            Assert.assertEquals(10, service.getDialogForTests().getProgressBar().getMaximum());
        });
        Assert.assertTrue("On-EDT updates must not trigger off-EDT mutations",
                consumeEdtViolations().isEmpty());
    }

    @Test
    public void test_DefaultSource_MatchesDialogSelection() throws Exception {
        onSwing(() -> {
            TestDownloadService service = new TestDownloadService(0);

            Assert.assertEquals("default source in dialog must be scryfall normal",
                    DownloadPicturesService.DownloadSources.SCRYFALL_NORM,
                    service.getSelectedSourceInDialogForTests());
            Assert.assertSame("default selected source must match dialog combobox",
                    DownloadPicturesService.DownloadSources.SCRYFALL_NORM.getSource(),
                    service.getSelectedSourceForTests());
        });
    }

    @Test
    public void test_MissingInfoLabel_ShowsFutureSourceNoteOnlyWhenMissingImagesExist() throws Exception {
        List<CardDownloadData> missingCards = cards(2);
        onSwing(() -> {
            TestDownloadService serviceWithMissing = new TestDownloadService(missingCards.size());
            serviceWithMissing.prepareDownloadForTests(new TestImageSource(), missingCards, 1);
            String missingText = serviceWithMissing.getCurrentInfoForTests();
            Assert.assertTrue("missing info must show counts: " + missingText,
                    missingText.startsWith("Missing: " + missingCards.size() + " card images / 0 token images"));
            Assert.assertTrue("missing info must mention images may be added later: " + missingText,
                    missingText.contains("added to Scryfall or other sources later"));

            TestDownloadService serviceComplete = new TestDownloadService(0);
            serviceComplete.prepareDownloadForTests(new TestImageSource(), Collections.emptyList(), 1);
            Assert.assertEquals("complete collection must not show the missing note",
                    "Missing: 0 card images / 0 token images",
                    serviceComplete.getCurrentInfoForTests());
        });
    }

    @Test
    public void test_ImageCache_TokenUsesTokenImageOrCardback() throws Exception {
        try {
            // 1. Folder mode
            setCachedSetting(PreferencesDialog.KEY_CARD_IMAGES_SAVE_TO_ZIP, "false");
            ImageCaches.clearAll();

            // normal token loads from TOK folder
            CardDownloadData soldierToken = new CardDownloadData("Soldier", "AKH", "0", false, 0);
            soldierToken.setToken(true);
            String soldierTokenPath = writeValidJpgImage(soldierToken);

            ImageCacheData soldierData = ImageCache.getCardImageOriginal(new CardView(new TestCard("Soldier", "AKH", "0")));
            Assert.assertEquals("normal token image must load from TOK folder", soldierTokenPath, soldierData.getPath());
            Assert.assertNotNull("normal token image must load", soldierData.getImage());

            // missing token without cardNumber falls back directly to cardback (does not search card folders)
            CardDownloadData sacredCatCard = new CardDownloadData("Sacred Cat", "AKH", "27", false, 0);
            String sacredCatCardPath = writeValidJpgImage(sacredCatCard);

            ImageCacheData missingTokenData = ImageCache.getCardImageOriginal(new CardView(new TestCard("Sacred Cat", "AKH", "0")));
            Assert.assertEquals("missing token image must fall back to default cardback",
                    CardImageUtils.buildImagePathToDefault(DirectLinksForDownload.cardbackFilename),
                    missingTokenData.getPath());

            // card-based token (e.g. Embalm / Offspring copy) carries cardNumber and loads from card folder
            ImageCacheData cardCopyData = ImageCache.getCardImageOriginal(new CardView(new TestCard("Sacred Cat", "AKH", "27")));
            Assert.assertEquals("object with cardNumber must load from card folder", sacredCatCardPath, cardCopyData.getPath());
            Assert.assertNotNull("card image must load", cardCopyData.getImage());

            // 2. Zip mode
            setCachedSetting(PreferencesDialog.KEY_CARD_IMAGES_SAVE_TO_ZIP, "true");
            ImageCaches.clearAll();

            CardDownloadData zipCatCard = new CardDownloadData("Sacred Cat", "AKH", "27", false, 0);
            String zipCatCardPath = writeValidJpgImage(zipCatCard);

            ImageCacheData zipMissingTokenData = ImageCache.getCardImageOriginal(new CardView(new TestCard("Sacred Cat", "AKH", "0")));
            Assert.assertEquals("missing token in zip mode must fall back to default cardback",
                    CardImageUtils.buildImagePathToDefault(DirectLinksForDownload.cardbackFilename),
                    zipMissingTokenData.getPath());

            ImageCacheData zipCardCopyData = ImageCache.getCardImageOriginal(new CardView(new TestCard("Sacred Cat", "AKH", "27")));
            Assert.assertEquals("object with cardNumber in zip mode must load from set zip",
                    zipCatCardPath, zipCardCopyData.getPath());
            Assert.assertNotNull("card image in zip mode must load", zipCardCopyData.getImage());
        } finally {
            ImageCaches.clearAll();
        }
    }

    private String writeValidJpgImage(CardDownloadData data) throws IOException {
        ImageStorage storage = ImageStorageManager.getActiveStorage();
        byte[] jpgBytes = ImageFormatTest.createJpgBytes(16, 16);
        storage.write(data, jpgBytes, ImageFormat.JPG);
        storage.flush();
        return storage.resolveCardPath(data, ImageFormat.JPG);
    }

    @Test
    public void test_ZipMode_AllImagesSavedAfterLongDownload() throws Exception {
        // old code closes zip files 30 secs after download start, so a long download must lose nothing
        int imagesPerSet = 70; // 350 images with 1 sec each on 10 threads = 35 secs

        // a game reads images while download runs (old image from a previous download, new images, missing images):
        // must work without errors and must find saved images
        writeImageFile("OLD", "Old card", IMAGE_SIZE_BYTES);
        long zipSizeBefore = totalSetArchivesLength();
        List<String> readErrors = Collections.synchronizedList(new ArrayList<>());
        AtomicInteger foundNewImages = new AtomicInteger();
        AtomicInteger zipSaves = new AtomicInteger();
        // stop via flag instead of Thread.interrupt() so TrueVFS NIO reads do not fail with ClosedByInterruptException
        AtomicBoolean stopReading = new AtomicBoolean(false);
        Thread reader = new Thread(() -> {
            long lastSize = zipSizeBefore;
            while (!stopReading.get()) {
                try {
                    Assert.assertEquals("old image must be readable", IMAGE_SIZE_BYTES, readImageFile("OLD", "Old card"));
                    Assert.assertEquals("missing image must be missing", -1, readImageFile("TS1", "Unknown card"));
                    if (readImageFile("TS1", "Card 5") == IMAGE_SIZE_BYTES) {
                        foundNewImages.incrementAndGet();
                    }
                    long currentSize = totalSetArchivesLength();
                    if (currentSize != lastSize) {
                        lastSize = currentSize;
                        zipSaves.incrementAndGet();
                    }
                    sleep(200);
                } catch (Throwable e) {
                    readErrors.add(e.toString());
                }
            }
            // Check once more after download finishes (fast indexed stats can finish before the 200 ms poll wakes up)
            if (totalSetArchivesLength() != lastSize) {
                zipSaves.incrementAndGet();
            }
        }, "test-images-reader");
        reader.start();
        TestDownloadService service;
        try {
            service = runDownload(cards(imagesPerSet), 1000);
        } finally {
            stopReading.set(true);
            reader.join();
        }

        assertSavedImages(imagesPerSet);
        assertNoTempFiles();
        assertRefreshedOnceAfterDownload(service);
        assertMissing(service, 0);
        Assert.assertEquals("images reading while download must work: " + readErrors, 0, readErrors.size());
        Assert.assertTrue("new image must be readable while download", foundNewImages.get() > 0);
        Assert.assertTrue("archives must be saved periodically while download (30 secs), saves: " + zipSaves.get(), zipSaves.get() >= 2);
        assertLogContains(service, "archives saved (periodic)");
    }

    @Test
    public void test_ReadOnlyStorage_NoDownloadAndClearError() throws Exception {
        // images folder is a file, so nothing can be created there (like a Program Files folder without write access)
        File fileInsteadOfFolder = new File(imagesDir, "read-only-images");
        Assert.assertTrue(fileInsteadOfFolder.createNewFile());
        setCachedSetting(PreferencesDialog.KEY_CARD_IMAGES_PATH, fileInsteadOfFolder.getAbsolutePath());

        TestDownloadService service = createService(10);
        prepareDownload(service, new TestImageSource(), cards(10), DOWNLOAD_THREADS);
        service.run();
        drainSwing();

        Assert.assertEquals("nothing must be downloaded", 0, service.finishedDownloads.get() + service.failedDownloads.get());
        String globalMessage = onSwing(service::getGlobalMessageForTests);
        Assert.assertTrue("user must see the storage error: " + globalMessage,
                globalMessage.startsWith("Images folder is not writable"));
        Assert.assertTrue("storage is untouched", fileInsteadOfFolder.isFile());
    }

    @Test
    public void test_ArchiveReplacedByAnotherProgramWhileDownload() throws Exception {
        // another program saved a new file with the same name (new inode) while download runs:
        // download must finish fine, the archive must be readable (the other program's changes are lost)
        int imagesPerSet = 10;
        runDownload(cards(imagesPerSet), 10);
        File zipFile = new File(imagesDir, "TS1.zip");
        List<CardDownloadData> moreCards = cards("TS1", imagesPerSet, imagesPerSet * 2);

        TestDownloadService service = createService(10);
        service.onDownload = card -> {
            if (card.getCollectorId().equals("15")) {
                sleep(500); // other download threads must save their images into the mounted archive first
                try {
                    File other = writeOtherZip();
                    Files.move(other.toPath(), zipFile.toPath(), java.nio.file.StandardCopyOption.REPLACE_EXISTING);
                } catch (IOException e) {
                    throw new IllegalStateException(e);
                }
            }
        };
        prepareDownload(service, new TestImageSource(), moreCards, DOWNLOAD_THREADS);
        service.run();
        drainSwing();

        Assert.assertEquals(moreCards.size(), service.finishedDownloads.get());
        Assert.assertTrue("archive must be readable", countZipEntries(zipFile, "TS1/") >= imagesPerSet);
        assertNoTempFiles();
    }

    @Test
    public void test_ArchiveRewrittenByAnotherProgramWhileDownload() throws Exception {
        // another program overwrote TS1.zip with corrupted bytes in place while download runs:
        // ZipImageStorage recovers cleanly on flushSet by rebuilding a valid TS1.zip with all newly downloaded cards
        int imagesPerSet = 10;
        runDownload(cards(imagesPerSet), 10);
        File zipFile = new File(imagesDir, "TS1.zip");
        List<CardDownloadData> moreCards = cards("TS1", imagesPerSet, imagesPerSet * 2);

        TestDownloadService service = createService(10);
        service.onDownload = card -> {
            if (card.getCollectorId().equals("15")) {
                sleep(200);
                try (OutputStream out = new java.io.FileOutputStream(zipFile, false)) {
                    out.write("corrupted by external program".getBytes(StandardCharsets.UTF_8));
                } catch (IOException e) {
                    throw new IllegalStateException(e);
                }
            }
        };
        prepareDownload(service, new TestImageSource(), moreCards, DOWNLOAD_THREADS);
        service.run();
        drainSwing();

        Assert.assertEquals(moreCards.size(), service.finishedDownloads.get());
        Assert.assertTrue("rebuilt archive must exist and contain all newly downloaded cards",
                countZipEntries(zipFile, "TS1/") >= imagesPerSet);
        assertNoTempFiles();

        // next download restores any missing old cards cleanly
        TestDownloadService restore = runDownload(cards("TS1", 0, imagesPerSet * 2), 10);
        Assert.assertEquals(imagesPerSet * 2, countZipEntries(zipFile, "TS1/"));
        assertMissing(restore, 0);
    }

    @Test
    public void test_GuiRefresh_RunsOnceInSwingThreadAfterDownload() throws Exception {
        // the app runs the service in a separate thread, but GUI changes are allowed in the Swing thread only
        // (random NPE in layouts like BasicScrollBarUI.layoutHScrollbar, see #13503)
        int imagesPerSet = 10;

        TestDownloadService service = runDownload(cards(imagesPerSet), 10, true);

        assertRefreshedOnceAfterDownload(service);
        SwingUtilities.invokeAndWait(() -> Assert.assertTrue("dialog's start button must be enabled after download",
                service.isStartButtonEnabledForTests()));
        assertSavedImages(imagesPerSet);
        assertMissing(service, 0);
    }

    @Test
    public void test_FolderMode_AllImagesSaved() throws Exception {
        setCachedSetting(PreferencesDialog.KEY_CARD_IMAGES_SAVE_TO_ZIP, "false");
        int imagesPerSet = 20;

        TestDownloadService service = runDownload(cards(imagesPerSet), 10);

        for (String setCode : SET_CODES) {
            File setDir = new File(imagesDir, setCode);
            String[] files = setDir.list();
            Assert.assertNotNull("set folder must exist: " + setDir, files);
            Assert.assertEquals("all images must be saved in " + setCode, imagesPerSet, files.length);
        }
        assertNoTempFiles();
        assertRefreshedOnceAfterDownload(service);
        assertMissing(service, 0);
    }

    @Test
    public void test_FinishProgress_ArchivesSaveAndStatsShown() throws Exception {
        // finish steps must show a progress instead of a single "please wait" (see issue #14014)
        int imagesPerSet = 10;
        List<CardDownloadData> allCards = cards(imagesPerSet);

        TestDownloadService service = runDownload(allCards, 10);

        // archives save: one archive per set, saved one by one
        int archives = SET_CODES.length;
        assertProgressMessage(service, "saving archives... 0 of " + archives, 0, archives);
        assertProgressMessage(service, "saving archives... " + (archives - 1) + " of " + archives, archives - 1, archives);
        // stats: from 0 to all missing images
        assertProgressMessage(service, "refreshing stats... 0 of " + allCards.size(), 0, allCards.size());
        assertProgressMessage(service, "refreshing stats... " + allCards.size() + " of " + allCards.size(), allCards.size(), allCards.size());
        assertSavedImages(imagesPerSet);
        assertMissing(service, 0);
    }

    @Test
    public void test_Tokens_SavedInTokensArchive() throws Exception {
        int imagesPerSet = 10;
        List<CardDownloadData> tokens = new ArrayList<>();
        for (String setCode : SET_CODES) {
            for (int i = 0; i < imagesPerSet; i++) {
                CardDownloadData token = new CardDownloadData("Token " + i, setCode, "0", false, i + 1);
                token.setToken(true);
                tokens.add(token);
            }
        }

        TestDownloadService service = runDownload(tokens, 10);

        File tokensZip = new File(imagesDir, "TOK.zip");
        Assert.assertTrue("tokens zip must exist", tokensZip.exists());
        for (String setCode : SET_CODES) {
            Assert.assertEquals("all tokens must be saved in TOK.zip/" + setCode, imagesPerSet, countZipEntries(tokensZip, setCode + "/"));
        }
        assertNoTempFiles();
        assertMissing(service, 0);
    }

    @Test
    public void test_Cancel_SavedImagesKeptAndThreadsFinished() throws Exception {
        int imagesPerSet = 20; // 100 images with 500 ms each on 10 threads = 5 secs
        TestDownloadService service = createService(500);
        prepareDownload(service, new TestImageSource(), cards(imagesPerSet), DOWNLOAD_THREADS);

        // cancel in the middle of the download (like a user's stop button)
        Thread canceller = new Thread(() -> {
            sleep(1500);
            service.setNeedCancel(true);
        });
        canceller.start();
        service.run();
        canceller.join();
        drainSwing();

        Assert.assertTrue("download must be stopped before the end", service.finishedDownloads.get() < imagesPerSet * SET_CODES.length);
        Assert.assertEquals("download threads must be finished before run() ends", 0, service.activeDownloads.get());
        int saved = 0;
        for (String setCode : SET_CODES) {
            File zipFile = new File(imagesDir, setCode + ".zip");
            if (zipFile.exists()) {
                saved += countZipEntries(zipFile, setCode + "/");
            }
        }
        Assert.assertTrue("downloaded images must be saved on cancel", saved > 0);
        Assert.assertEquals("missing stats must be refreshed on cancel", imagesPerSet * SET_CODES.length - saved, service.getCardsMissingForTests().size());
        assertNoTempFiles();
    }

    @Test
    public void test_DialogReopen_WhileCancelledDownloadFinishing() throws Exception {
        // cancel/close doesn't wait the download threads, so a user can open the dialog again while the
        // cancelled download is finishing (in-flight images, archives save, stats); the dialog must not
        // reset the cancel and must not reload the lists in that time (NPE in stats and disabled dialog's controls)
        int imagesPerSet = 20; // 100 images with 500 ms each on 10 threads = 5 secs
        TestDownloadService service = createService(500);
        prepareDownload(service, new TestImageSource(), cards(imagesPerSet), DOWNLOAD_THREADS);

        Thread downloadThread = new Thread(service, "test-images-download");
        downloadThread.start();
        sleep(1500);

        // close and open the dialog again (cancel, then open while the in-flight images are still downloading)
        service.setNeedCancel(true);
        SwingUtilities.invokeAndWait(() -> {
            Assert.assertFalse("dialog open must not load lists while the previous download is finishing", service.prepareDialogOpen());
            Assert.assertTrue("dialog open must not reset the cancel of the previous download", service.isNeedCancel());
            Assert.assertTrue("dialog must show a wait message, but found: " + service.getGlobalMessageForTests(),
                    service.getGlobalMessageForTests().contains("Stopping the previous download"));
        });
        Assert.assertEquals("missing cards must not be loaded while the download is finishing", 0, service.loadMissingCalls.get());

        downloadThread.join(TimeUnit.MINUTES.toMillis(1));
        Assert.assertFalse("download thread must be finished", downloadThread.isAlive());
        SwingUtilities.invokeAndWait(() -> {
        }); // workaround to wait GUI refresh

        Assert.assertTrue("cancelled download must be stopped before the end", service.finishedDownloads.get() < imagesPerSet * SET_CODES.length);
        Assert.assertEquals("missing cards must be loaded one time after the download finished", 1, service.loadMissingCalls.get());
        Assert.assertFalse("new dialog must be ready for a new download", service.isNeedCancel());
        SwingUtilities.invokeAndWait(() -> {
            Assert.assertTrue("dialog's start button must be enabled after download", service.isStartButtonEnabledForTests());
            Assert.assertTrue("next dialog open must load lists at once", service.prepareDialogOpen());
        });
    }

    @Test
    public void test_FinishErrors_DialogControlsEnabled() throws Exception {
        // any errors on download finish (stats, GUI refresh) must not keep the dialog in a disabled state
        int imagesPerSet = 2;
        TestDownloadService service = createService(10);
        prepareDownload(service, new TestImageSource(), cards(imagesPerSet), DOWNLOAD_THREADS);
        service.getCardsMissingForTests().add(null); // broken data, raise NPE in stats and GUI refresh

        service.run(); // must not fail
        SwingUtilities.invokeAndWait(() -> {
        }); // workaround to wait GUI refresh

        Assert.assertEquals("all images must be downloaded", imagesPerSet * SET_CODES.length, service.finishedDownloads.get());
        assertSavedImages(imagesPerSet);
        assertLogContains(service, "can't finish download");
        SwingUtilities.invokeAndWait(() -> {
            Assert.assertTrue("dialog's start button must be enabled after finish errors", service.isStartButtonEnabledForTests());
            Assert.assertTrue("next dialog open must load lists at once", service.prepareDialogOpen());
        });
    }

    @Test
    public void test_StopDuringRedownloadToggle_StaysOpenRevertsCheckboxAndClosesOnSecondClick() throws Exception {
        // User scenario: a player has Download Images open with controls visible (button says "Close"),
        // checks [x] Re-download all selected images (button switches to "Stop" while recalculating in background),
        // then clicks "Stop" before the scan finishes.
        // Step 1: button disables as "Stopping..." while waiting for worker exit; when worker stops, the dialog stays
        // open, restores controls, reverts the Re-download checkbox, and switches the button back to "Close".
        // Step 2: clicking "Close" when idle closes the dialog cleanly.
        CountDownLatch recalcStarted = new CountDownLatch(1);
        CountDownLatch allowExit = new CountDownLatch(1);

        TestDownloadService service = createService(0);
        prepareDownload(service, new TestImageSource(), cards(2), DOWNLOAD_THREADS);
        service.setCardsAllForTests(Collections.singletonList(new CardInfo(new TestCard("Card 1", "TS1", "1"))));
        service.onMissingCardsScan = () -> {
            recalcStarted.countDown();
            try {
                allowExit.await(5, TimeUnit.SECONDS);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        };

        SwingUtilities.invokeAndWait(() -> {
            service.getDialogForTests().showDownloadControls(true);
            service.getDialogForTests().setVisible(true);
            Assert.assertEquals("Idle button must say Close", "Close", service.getDialogForTests().getCancelButton().getText());
            service.getDialogForTests().getRedownloadCheckbox().doClick();
        });

        Assert.assertTrue("Background recalculation must start promptly", recalcStarted.await(5, TimeUnit.SECONDS));
        SwingUtilities.invokeAndWait(() -> {
            Assert.assertFalse("Controls must disable while recalculating missing cards",
                    service.isStartButtonEnabledForTests());
            Assert.assertTrue("Stop button must stay enabled while recalculating",
                    service.getDialogForTests().getCancelButton().isEnabled());
            Assert.assertEquals("Button must say Stop while recalculating",
                    "Stop", service.getDialogForTests().getCancelButton().getText());

            // Step 1: User clicks Stop while recalculation is running -> enters guaranteed-stop state
            service.getDialogForTests().getCancelButton().doClick();
            Assert.assertTrue("Dialog must stay visible while stopping",
                    service.getDialogForTests().isVisible());
            Assert.assertFalse("Stop button must disable while stopping",
                    service.getDialogForTests().getCancelButton().isEnabled());
            Assert.assertEquals("Stopping...", service.getDialogForTests().getCancelButton().getText());
            Assert.assertFalse("Start button must stay locked until worker exits",
                    service.isStartButtonEnabledForTests());
            Assert.assertTrue("Global message must show Stopping status: " + service.getGlobalMessageForTests(),
                    service.getGlobalMessageForTests().contains("Stopping"));
        });

        allowExit.countDown();
        Assert.assertTrue("Recalculation worker must exit promptly", service.awaitActiveLoadForTests(5000));
        SwingUtilities.invokeAndWait(() -> {
            Assert.assertFalse("Loading flag must clear after worker exits", service.isLoadingMissingForTests());
            Assert.assertTrue("Dialog must stay open after stopping in-dialog recalculation",
                    service.getDialogForTests().isVisible());
            Assert.assertFalse("Cancelled Re-download toggle must revert checkbox to previous state",
                    service.getDialogForTests().getRedownloadCheckbox().isSelected());
            Assert.assertTrue("Start button must be restored after worker exits",
                    service.isStartButtonEnabledForTests());
            Assert.assertTrue("Close button must be enabled after worker exits",
                    service.getDialogForTests().getCancelButton().isEnabled());
            Assert.assertEquals("Close", service.getDialogForTests().getCancelButton().getText());
            Assert.assertTrue("Source combo must be restored after worker exits",
                    service.getDialogForTests().getSourcesCombo().isEnabled());

            // Step 2: Clicking Close while idle closes the dialog
            service.getDialogForTests().getCancelButton().doClick();
            Assert.assertFalse("Clicking Close when idle must hide the dialog",
                    service.getDialogForTests().isVisible());
            Assert.assertTrue("Next open must prepare cleanly with enabled controls",
                    service.prepareDialogOpen());
            Assert.assertTrue(service.isStartButtonEnabledForTests());
            Assert.assertTrue(service.getDialogForTests().getRedownloadCheckbox().isEnabled());
        });
    }

    @Test
    public void test_TwoStepStopAndClose_ButtonAndEscDuringActiveDownload() throws Exception {
        // User scenario: a player starts downloading images; while downloading, the button changes from "Close"
        // to "Stop". Pressing Stop or Esc once stops the download WITHOUT closing the dialog, shows "Stopping..."
        // while saving archives and recalculating missing stats, keeps the dialog open with updated stats and
        // switches the button back to "Close". Pressing Close or Esc when idle then closes the dialog.
        int imagesPerSet = 8; // 40 images total
        int totalCards = imagesPerSet * SET_CODES.length;
        TestDownloadService service = createService(200);
        prepareDownload(service, new TestImageSource(), cards(imagesPerSet), 2);

        SwingUtilities.invokeAndWait(() -> {
            service.getDialogForTests().showDownloadControls(true);
            service.getDialogForTests().setVisible(true);
            Assert.assertEquals("Close", service.getDialogForTests().getCancelButton().getText());
            service.getDialogForTests().getStartButton().doClick();
        });

        // Wait until at least 2 images have completed downloading
        long startDeadline = System.currentTimeMillis() + 5000L;
        while (System.currentTimeMillis() < startDeadline && service.finishedDownloads.get() < 2) {
            sleep(25);
        }
        Assert.assertTrue("At least 2 images must finish downloading before stop", service.finishedDownloads.get() >= 2);

        SwingUtilities.invokeAndWait(() -> {
            Assert.assertFalse("Start button must be disabled while downloading",
                    service.isStartButtonEnabledForTests());
            Assert.assertTrue("Stop button must be enabled while downloading",
                    service.getDialogForTests().getCancelButton().isEnabled());
            Assert.assertEquals("Stop", service.getDialogForTests().getCancelButton().getText());

            // Step 1 via Esc: must stop download without closing the dialog
            Action escAction = service.getDialogForTests().getRootPane().getActionMap().get("cancel");
            Assert.assertNotNull("Esc cancel action must be registered", escAction);
            escAction.actionPerformed(new ActionEvent(service.getDialogForTests(), 0, "cancel"));

            Assert.assertTrue("First Esc during active download must NOT close the dialog",
                    service.getDialogForTests().isVisible());
            Assert.assertFalse("Stop button must disable as Stopping... while finishing",
                    service.getDialogForTests().getCancelButton().isEnabled());
            Assert.assertEquals("Stopping...", service.getDialogForTests().getCancelButton().getText());
            Assert.assertTrue("Global status must indicate stopping: " + service.getGlobalMessageForTests(),
                    service.getGlobalMessageForTests().contains("Stopping download"));

            // Second Esc while still stopping must also keep the dialog open until finish
            escAction.actionPerformed(new ActionEvent(service.getDialogForTests(), 0, "cancel"));
            Assert.assertTrue("Repeated Esc while Stopping... must NOT close the dialog prematurely",
                    service.getDialogForTests().isVisible());
        });

        // Wait until download finishes flushing and recalculating stats on EDT
        long deadline = System.currentTimeMillis() + 15000L;
        boolean finishedOnEdt = false;
        while (System.currentTimeMillis() < deadline) {
            AtomicBoolean ready = new AtomicBoolean(false);
            SwingUtilities.invokeAndWait(() -> ready.set(service.isStartButtonEnabledForTests()));
            if (ready.get()) {
                finishedOnEdt = true;
                break;
            }
            sleep(50);
        }
        Assert.assertTrue("Download must finish stopping and re-enable controls promptly", finishedOnEdt);

        final int[] savedAfterFirstStop = new int[1];
        SwingUtilities.invokeAndWait(() -> {
            Assert.assertTrue("Dialog must remain open after stopping so player sees refreshed stats",
                    service.getDialogForTests().isVisible());
            Assert.assertEquals("Button must switch back to Close once idle",
                    "Close", service.getDialogForTests().getCancelButton().getText());
            Assert.assertTrue("Close button must be enabled once idle",
                    service.getDialogForTests().getCancelButton().isEnabled());
            Assert.assertEquals("Temporary stopping message must clear after finish",
                    "", service.getGlobalMessageForTests());
            Assert.assertTrue("Some images must have been saved before stop", service.finishedDownloads.get() > 0);
            Assert.assertTrue("Download must stop before finishing entire queue",
                    service.finishedDownloads.get() < totalCards);
            savedAfterFirstStop[0] = totalCards - service.getCardsMissingForTests().size();
            Assert.assertTrue("Recalculated missing count must reflect saved images", savedAfterFirstStop[0] > 0);
            Assert.assertEquals("Download queue must match recalculated missing count",
                    service.getCardsMissingForTests().size(), service.getDownloadQueueForTests().size());
            String progressText = service.getDialogForTests().getProgressBar().getString();
            Assert.assertTrue("Progress bar must show STOPPED status instead of downloading: " + progressText,
                    progressText.contains("STOPPED"));
            Assert.assertFalse("Progress bar must not claim image downloading after stop: " + progressText,
                    progressText.contains("image downloading"));

            // Also verify restarting and stopping via Stop button click works in the same open dialog
            service.getDialogForTests().getStartButton().doClick();
            Assert.assertEquals("Stop", service.getDialogForTests().getCancelButton().getText());
            service.getDialogForTests().getCancelButton().doClick();
            Assert.assertTrue("Clicking Stop button must NOT close the dialog",
                    service.getDialogForTests().isVisible());
            Assert.assertEquals("Stopping...", service.getDialogForTests().getCancelButton().getText());
            Assert.assertFalse(service.getDialogForTests().getCancelButton().isEnabled());
        });

        long secondDeadline = System.currentTimeMillis() + 15000L;
        boolean secondFinished = false;
        while (System.currentTimeMillis() < secondDeadline) {
            AtomicBoolean ready = new AtomicBoolean(false);
            SwingUtilities.invokeAndWait(() -> ready.set(service.isStartButtonEnabledForTests()));
            if (ready.get()) {
                secondFinished = true;
                break;
            }
            sleep(50);
        }
        Assert.assertTrue("Second stop must finish cleanly", secondFinished);

        SwingUtilities.invokeAndWait(() -> {
            Assert.assertTrue("Dialog must stay open after button Stop", service.getDialogForTests().isVisible());
            Assert.assertEquals("Close", service.getDialogForTests().getCancelButton().getText());
            Assert.assertTrue(service.getDialogForTests().getCancelButton().isEnabled());

            // Step 2 via Esc when idle: closes the dialog cleanly
            Action escAction = service.getDialogForTests().getRootPane().getActionMap().get("cancel");
            escAction.actionPerformed(new ActionEvent(service.getDialogForTests(), 0, "cancel"));
            Assert.assertFalse("Esc when idle (Close state) must close the dialog",
                    service.getDialogForTests().isVisible());
        });
    }

    @Test
    public void test_StopDuringInitialLoading_ClosesWhenWorkerExits() throws Exception {
        // User scenario: a player opens Download Images and clicks Stop while the initial loading screen
        // (before main controls have appeared) is still scanning. Button disables as "Stopping..." and the
        // dialog closes automatically once the background scan worker exits.
        CountDownLatch scanStarted = new CountDownLatch(1);
        CountDownLatch allowExit = new CountDownLatch(1);

        TestDownloadService service = onSwing(() -> new TestDownloadService(0) {
            @Override
            void loadMissingCardsInBackground() {
                super.loadMissingCardsInBackground();
            }
        });
        service.setCardsAllForTests(Collections.singletonList(new CardInfo(new TestCard("Card 1", "TS1", "1"))));
        service.onMissingCardsScan = () -> {
            scanStarted.countDown();
            try {
                allowExit.await(5, TimeUnit.SECONDS);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        };

        SwingUtilities.invokeAndWait(() -> {
            service.getDialogForTests().showDownloadControls(false);
            service.getDialogForTests().setVisible(true);
            // Trigger background scan while dialog is still in loading-only mode (!showingControls)
            service.getDialogForTests().getRedownloadCheckbox().doClick();
        });

        Assert.assertTrue("Initial background scan must start promptly", scanStarted.await(5, TimeUnit.SECONDS));
        SwingUtilities.invokeAndWait(() -> {
            Assert.assertEquals("Stop", service.getDialogForTests().getStopButton().getText());
            service.getDialogForTests().getStopButton().doClick();
            Assert.assertTrue("Dialog must stay visible until initial scan exits",
                    service.getDialogForTests().isVisible());
            Assert.assertEquals("Stopping...", service.getDialogForTests().getStopButton().getText());
            Assert.assertFalse(service.getDialogForTests().getStopButton().isEnabled());
        });

        allowExit.countDown();
        Assert.assertTrue("Initial scan worker must exit promptly", service.awaitActiveLoadForTests(5000));
        SwingUtilities.invokeAndWait(() -> {
            Assert.assertFalse("Dialog must hide cleanly after initial loading is stopped",
                    service.getDialogForTests().isVisible());
            Assert.assertEquals("Close", service.getDialogForTests().getCancelButton().getText());
        });
    }

    @Test
    public void test_RateLimit_StopsDownloadAtOnce() throws Exception {
        // server's rate limit (HTTP 429, example: scryfall api) blocks all next requests for some time,
        // so download must stop on first 429 - new requests are useless and can lead to a ban
        int imagesPerSet = 100; // 500 images
        String limitedUrl = "http://test.local/TS2/10"; // first 429 in the middle of the queue
        TestDownloadService service = createService(0);
        service.httpCodes = url -> {
            // like a real server: after the first 429 all requests are blocked
            if (url.equals(limitedUrl) || service.httpRequests.contains(limitedUrl)) {
                return XmageURLConnection.HTTP_TOO_MANY_REQUESTS;
            }
            return 200;
        };
        prepareDownload(service, new TestImageSource(true), cards(imagesPerSet), DOWNLOAD_THREADS);

        service.run();
        drainSwing();

        List<String> requests = new ArrayList<>(service.httpRequests);
        int limitedIndex = requests.indexOf(limitedUrl);
        Assert.assertTrue("rate limited url must be requested", limitedIndex >= 0);
        int requestsAfterLimit = requests.size() - limitedIndex - 1;
        Assert.assertTrue("download must stop at once on rate limit, but found " + requestsAfterLimit + " requests after it",
                requestsAfterLimit <= DOWNLOAD_THREADS);
        Assert.assertFalse("alternative url must not be requested after rate limit",
                requests.contains(limitedUrl + TestImageSource.ALTERNATIVE_URL_SUFFIX));
        Assert.assertEquals("download threads must be finished before run() ends", 0, service.activeDownloads.get());
        String rateLimitMessage = onSwing(service::getGlobalMessageForTests);
        Assert.assertTrue("clear message about rate limit must be shown: " + rateLimitMessage,
                rateLimitMessage.contains("HTTP 429"));
        assertLogContains(service, "rate limit (HTTP 429)");
        // in-flight images can be cancelled while saving, so stats must be the same as saved files
        int savedImages = 0;
        for (String setCode : SET_CODES) {
            File zipFile = new File(imagesDir, setCode + ".zip");
            savedImages += zipFile.exists() ? countZipEntries(zipFile, setCode + "/") : 0;
        }
        Assert.assertTrue("images before rate limit must be saved", savedImages > 0);
        assertMissing(service, imagesPerSet * SET_CODES.length - savedImages);
        assertNoTempFiles();

        // next start (same dialog) must work and download all missing images
        int missingBefore = service.getCardsMissingForTests().size();
        service.httpRequests.clear();
        service.httpCodes = url -> 200;
        service.setNeedCancel(false); // start button
        prepareDownload(service, new TestImageSource(true), new ArrayList<>(service.getCardsMissingForTests()), DOWNLOAD_THREADS);
        service.run();
        drainSwing();
        Assert.assertEquals("next start must download all missing images", missingBefore, service.httpRequests.size());
        Assert.assertEquals("rate limit message must be cleared on next start", "", onSwing(service::getGlobalMessageForTests));
        assertMissing(service, 0);
        assertSavedImages(imagesPerSet);
    }

    @Test
    public void test_HttpErrors_TooManyFailsInRowStopDownload() throws Exception {
        // dead or blocked server: all images fail, download must stop after max fails in a row (not run through the whole queue)
        int imagesPerSet = 100; // 500 images
        for (int code : new int[]{HttpURLConnection.HTTP_NOT_FOUND, HttpURLConnection.HTTP_UNAVAILABLE, HttpURLConnection.HTTP_FORBIDDEN, -1}) {
            TestDownloadService service = createService(0);
            service.httpCodes = url -> code;
            prepareDownload(service, new TestImageSource(true), cards(imagesPerSet), DOWNLOAD_THREADS);

            service.run();
            drainSwing();

            int triedImages = service.httpRequests.size() / 2; // main and alternative urls
            Assert.assertTrue("download must stop on too many fails in a row " + code + ", tried images: " + triedImages,
                    triedImages > 300 && triedImages < imagesPerSet * SET_CODES.length);
            Assert.assertTrue("must stop by max fails", service.isNeedCancel());
            Assert.assertEquals("download threads must be finished before run() ends", 0, service.activeDownloads.get());
            assertMissing(service, imagesPerSet * SET_CODES.length);
            assertLogContains(service, "http code: " + code);
        }
    }

    @Test
    public void test_HttpErrors_BrokenSetAndManyMissingImagesDoNotStopDownload() throws Exception {
        // a whole broken set (all images missing) and many missing images in other sets, but with good images between
        // them - download must try the whole list
        int imagesPerSet = 100; // 500 images
        TestDownloadService service = createService(0);
        service.httpCodes = url -> {
            if (url.contains("/TS2/")) {
                return HttpURLConnection.HTTP_NOT_FOUND; // broken set
            }
            int number = Integer.parseInt(url.replaceAll(".*/(\\d+)(\\?.*)?$", "$1"));
            return number % 5 == 0 ? 200 : HttpURLConnection.HTTP_UNAVAILABLE; // 80% of images fail
        };
        prepareDownload(service, new TestImageSource(true), cards(imagesPerSet), DOWNLOAD_THREADS);

        service.run();
        drainSwing();

        Assert.assertFalse("fails with good images between them must not stop the download", service.isNeedCancel());
        Assert.assertEquals("all images and alternative urls must be tried",
                imagesPerSet * SET_CODES.length * 2 - 80, service.httpRequests.size()); // good images use main url only
        assertMissing(service, imagesPerSet + 4 * 80); // broken set + 80% of other sets
    }

    @Test
    public void test_MaxErrors_DownloadStops() throws Exception {
        int imagesPerSet = 100; // 500 images, download must stop after 50 errors
        TestDownloadService service = createService(10);
        service.failAll = true;
        prepareDownload(service, new TestImageSource(), cards(imagesPerSet), DOWNLOAD_THREADS);

        service.run();
        drainSwing();

        Assert.assertTrue("download must stop on too many errors (fails: " + service.failedDownloads.get() + ")",
                service.failedDownloads.get() < imagesPerSet * SET_CODES.length);
        Assert.assertEquals("download threads must be finished before run() ends", 0, service.activeDownloads.get());
        assertMissing(service, imagesPerSet * SET_CODES.length);
        assertNoTempFiles();
        assertLogContains(service, "FAILED: ");
    }

    @Test
    public void test_Stats_FailedImagesStayMissing() throws Exception {
        int imagesPerSet = 10;
        TestDownloadService service = createService(10);
        service.failFilter = card -> card.getCollectorId().equals("3"); // one fail per set
        prepareDownload(service, new TestImageSource(), cards(imagesPerSet), DOWNLOAD_THREADS);

        service.run();
        drainSwing();

        assertSavedImages(imagesPerSet - 1);
        assertMissing(service, SET_CODES.length);
        Assert.assertTrue("missing list must keep failed images only",
                service.getCardsMissingForTests().stream().allMatch(card -> card.getCollectorId().equals("3")));
        assertLogContains(service, "FAILED: TS1 - Card 2");
    }

    @Test
    public void test_ReDownload_NewImagesAddedToExistingArchives() throws Exception {
        int imagesPerSet = 10;
        runDownload(cards(imagesPerSet), 10);
        assertSavedImages(imagesPerSet);

        // second download of other images must keep the old ones
        List<CardDownloadData> moreCards = new ArrayList<>();
        for (String setCode : SET_CODES) {
            for (int i = imagesPerSet; i < imagesPerSet * 2; i++) {
                moreCards.add(new CardDownloadData("Card " + i, setCode, String.valueOf(i + 1), false, 0));
            }
        }
        TestDownloadService service = runDownload(moreCards, 10);

        assertSavedImages(imagesPerSet * 2);
        assertNoTempFiles();
        assertMissing(service, 0);
    }

    @Test
    public void test_ReDownload_ImageInOtherFormatReplaced_ZipMode() throws Exception {
        assertImageInOtherFormatReplacedOnReDownload(true);
    }

    @Test
    public void test_ReDownload_ImageInOtherFormatReplaced_FolderMode() throws Exception {
        setCachedSetting(PreferencesDialog.KEY_CARD_IMAGES_SAVE_TO_ZIP, "false");
        assertImageInOtherFormatReplacedOnReDownload(false);
    }

    private void assertImageInOtherFormatReplacedOnReDownload(boolean zipMode) throws Exception {
        // a re-download must replace an image in other format, otherwise the old image will be loaded first
        // and the re-download is useless (old image is webp, test source saves jpg images)
        writeImageFile("TS1", "Card 0", IMAGE_SIZE_BYTES);
        CardDownloadData card = new CardDownloadData("Card 0", "TS1", "1", false, 0);
        ImageStorage storage = ImageStorageManager.getActiveStorage();
        String jpgPath = CardImageUtils.buildImagePathToCardOrToken(card, ".jpg");
        Assert.assertNotNull("wrong test: old webp image must exist", storage.resolveExistingPath(card, ImageFormat.WEBP));

        TestDownloadService service = runDownload(cards("TS1", 0, 2), 10);

        Assert.assertNull("old image in other format must be deleted", storage.resolveExistingPath(card, ImageFormat.WEBP));
        Assert.assertNotNull("new image must be saved", storage.resolveExistingPath(card, ImageFormat.JPG));
        Assert.assertEquals("new image must be loaded", jpgPath, CardImageUtils.findImagePathToCardOrToken(card));
        assertLogContains(service, "REPLACED: ");
        assertNoTempFiles();
        assertMissing(service, 0);

        if (zipMode) {
            File zipFile = new File(imagesDir, "TS1.zip");
            Assert.assertEquals("old image must be deleted from archive", 0, countZipEntries(zipFile, "TS1/Card 0.full.webp"));
            Assert.assertEquals("new image must be saved in archive", 1, countZipEntries(zipFile, "TS1/Card 0.full.jpg"));
            Assert.assertEquals("archive must contain new images only", 2, countZipEntries(zipFile, "TS1/"));
        }
    }

    @Test
    public void test_Check_MissingAndBrokenFilesFoundOnly() throws Exception {
        // check step: existing good images are skipped, missing and broken images (small files) are queued
        List<CardInfo> cards = new ArrayList<>();
        for (int i = 0; i < 4; i++) {
            cards.add(new CardInfo(new TestCard("Card " + i, "TS1", String.valueOf(i + 1))));
        }
        writeImageFile("TS1", "Card 0", IMAGE_SIZE_BYTES); // good
        writeImageFile("TS1", "Card 1", 100); // broken (too small)
        // Card 2 and Card 3 are missing

        // (all tokens from the tokens repository are always in the list, so check cards only)
        List<CardDownloadData> missing = DownloadPicturesService.prepareMissingCards(cards, false);
        List<String> missingNames = missing.stream().filter(card -> !card.isToken()).map(CardDownloadData::getName).sorted().collect(Collectors.toList());
        Assert.assertEquals(Arrays.asList("Card 1", "Card 2", "Card 3"), missingNames);

        // forced re-download: all cards
        List<CardDownloadData> all = DownloadPicturesService.prepareMissingCards(cards, true);
        Assert.assertEquals(4, all.stream().filter(card -> !card.isToken()).count());
    }

    @Test
    public void test_Check_DoubleFacedCards_BothSidesQueuedOnce() throws Exception {
        // transforming DFCs (single art + multiple printings with various art) and modal DFCs (permanent//permanent + spell//land)
        // must queue each side once with the card's exact collector number and without database lookups
        List<CardInfo> cards = Arrays.asList(
                new CardInfo(new TestTransformingCard("Day Card", "Night Card", "TS1", "1", true)),
                new CardInfo(new TestTransformingCard("Day Card", "Night Card", "TS1", "2a", true)),
                new CardInfo(new TestTransformingCard("Single Day", "Single Night", "TS1", "3", false)),
                new CardInfo(new TestModalCard("Modal Perm Front", CardType.CREATURE, "{1}{W}", "Modal Perm Back", CardType.LAND, "", "TS1", "10", false)),
                new CardInfo(new TestModalCard("Modal Spell Front", CardType.INSTANT, "{U}", "Modal Spell Back", CardType.LAND, "", "TS1", "11", false))
        );
        // front side already saved: must be skipped while its missing back side is still queued once
        writeImageFile("TS1", "Single Day", IMAGE_SIZE_BYTES);

        List<CardDownloadData> missingCards = nonTokenCards(DownloadPicturesService.prepareMissingCards(cards, false));
        Assert.assertEquals("each missing face must appear exactly once", Arrays.asList(
                "TS1/1/Day Card/second=false/variousArt=true",
                "TS1/1/Night Card/second=true/variousArt=true",
                "TS1/10/Modal Perm Back/second=true/variousArt=false",
                "TS1/10/Modal Perm Front/second=false/variousArt=false",
                "TS1/11/Modal Spell Back/second=true/variousArt=false",
                "TS1/11/Modal Spell Front/second=false/variousArt=false",
                "TS1/2a/Day Card/second=false/variousArt=true",
                "TS1/2a/Night Card/second=true/variousArt=true",
                "TS1/3/Single Night/second=true/variousArt=false"
        ), formatCards(missingCards));

        TestDownloadService service = runDownload(missingCards, 0);
        Assert.assertEquals("all front and back images must be saved in TS1.zip", 10, countZipEntries(new File(imagesDir, "TS1.zip"), "TS1/"));
        assertNoTempFiles();
        assertMissing(service, 0);

        Assert.assertTrue("no missing images after download",
                nonTokenCards(DownloadPicturesService.prepareMissingCards(cards, false)).isEmpty());

        List<CardDownloadData> redownloadCards = nonTokenCards(DownloadPicturesService.prepareMissingCards(cards, true));
        Assert.assertEquals("forced re-download must include every face once", Arrays.asList(
                "TS1/1/Day Card/second=false/variousArt=true",
                "TS1/1/Night Card/second=true/variousArt=true",
                "TS1/10/Modal Perm Back/second=true/variousArt=false",
                "TS1/10/Modal Perm Front/second=false/variousArt=false",
                "TS1/11/Modal Spell Back/second=true/variousArt=false",
                "TS1/11/Modal Spell Front/second=false/variousArt=false",
                "TS1/2a/Day Card/second=false/variousArt=true",
                "TS1/2a/Night Card/second=true/variousArt=true",
                "TS1/3/Single Day/second=false/variousArt=false",
                "TS1/3/Single Night/second=true/variousArt=false"
        ), formatCards(redownloadCards));
    }

    @Test
    public void test_Check_MeldCards_FrontHalvesAndMeldedCardQueuedOnce() throws Exception {
        // meld cards are loaded directly alongside their front halves (CardCriteria.nightCard(null));
        // both front halves and the melded card itself must each be queued once with their own collector numbers
        TestMeldCard meldedSingle = new TestMeldCard("Melded Creature", "TS1", "15b", false);
        TestMeldCard meldedArt1 = new TestMeldCard("Variant Melded", "TS1", "101b", true);
        TestMeldCard meldedArt2 = new TestMeldCard("Variant Melded", "TS1", "201b", true);
        List<CardInfo> cards = Arrays.asList(
                new CardInfo(new TestMeldFrontCard("Meld Half A", "TS1", "15a", false, meldedSingle)),
                new CardInfo(new TestMeldFrontCard("Meld Half B", "TS1", "28", false, meldedSingle)),
                new CardInfo(meldedSingle),
                new CardInfo(new TestMeldFrontCard("Variant Half A", "TS1", "101a", true, meldedArt1)),
                new CardInfo(new TestMeldFrontCard("Variant Half B", "TS1", "102", true, meldedArt1)),
                new CardInfo(meldedArt1),
                new CardInfo(new TestMeldFrontCard("Variant Half A", "TS1", "201a", true, meldedArt2)),
                new CardInfo(new TestMeldFrontCard("Variant Half B", "TS1", "202", true, meldedArt2)),
                new CardInfo(meldedArt2)
        );
        // one front half already saved: must be skipped while its partner and melded card are still queued
        writeImageFile("TS1", "Meld Half A", IMAGE_SIZE_BYTES);

        List<CardDownloadData> missingCards = nonTokenCards(DownloadPicturesService.prepareMissingCards(cards, false));
        Assert.assertEquals("each missing front half and melded card must appear exactly once", Arrays.asList(
                "TS1/101a/Variant Half A/second=false/variousArt=true",
                "TS1/101b/Variant Melded/second=false/variousArt=true",
                "TS1/102/Variant Half B/second=false/variousArt=true",
                "TS1/15b/Melded Creature/second=false/variousArt=false",
                "TS1/201a/Variant Half A/second=false/variousArt=true",
                "TS1/201b/Variant Melded/second=false/variousArt=true",
                "TS1/202/Variant Half B/second=false/variousArt=true",
                "TS1/28/Meld Half B/second=false/variousArt=false"
        ), formatCards(missingCards));

        TestDownloadService service = runDownload(missingCards, 0);
        Assert.assertEquals("all front halves and melded cards must be saved in TS1.zip", 9, countZipEntries(new File(imagesDir, "TS1.zip"), "TS1/"));
        assertNoTempFiles();
        assertMissing(service, 0);

        Assert.assertTrue("no missing images after download",
                nonTokenCards(DownloadPicturesService.prepareMissingCards(cards, false)).isEmpty());

        List<CardDownloadData> redownloadCards = nonTokenCards(DownloadPicturesService.prepareMissingCards(cards, true));
        Assert.assertEquals("forced re-download must include every front half and melded card once", Arrays.asList(
                "TS1/101a/Variant Half A/second=false/variousArt=true",
                "TS1/101b/Variant Melded/second=false/variousArt=true",
                "TS1/102/Variant Half B/second=false/variousArt=true",
                "TS1/15a/Meld Half A/second=false/variousArt=false",
                "TS1/15b/Melded Creature/second=false/variousArt=false",
                "TS1/201a/Variant Half A/second=false/variousArt=true",
                "TS1/201b/Variant Melded/second=false/variousArt=true",
                "TS1/202/Variant Half B/second=false/variousArt=true",
                "TS1/28/Meld Half B/second=false/variousArt=false"
        ), formatCards(redownloadCards));
    }

    @Test
    public void test_BrokenArchive_DeletedOnCheck() throws Exception {
        // not a zip file at all
        File brokenZip = new File(imagesDir, "TS1.zip");
        Files.write(brokenZip.toPath(), "garbage".getBytes(StandardCharsets.UTF_8));
        // zero size archive
        File emptyZip = new File(imagesDir, "TS2.zip");
        Assert.assertTrue(emptyZip.createNewFile());

        List<String> problems = CardImageUtils.checkAndFixImageFiles();

        Assert.assertFalse("broken archive must be deleted", brokenZip.exists());
        Assert.assertFalse("empty archive must be deleted", emptyZip.exists());
        Assert.assertEquals("must report 2 problems: " + problems, 2, problems.size());
    }

    @Test
    public void test_CheckAndFix_DownloadLogIgnored() throws Exception {
        // download log lives in images/downloading/last-download.log and stays open while
        // checkAndFixImageFiles runs on download finish; on Windows NTFS FindNextFile can report
        // size 0 for an open file being written to, so it must never be treated as a broken image file
        File downloadingDir = new File(imagesDir, CardImageUtils.DOWNLOADING_FOLDER);
        Assert.assertTrue(downloadingDir.mkdirs());
        File emptyLog = new File(downloadingDir, DownloadLog.LOG_FILE_NAME);
        Assert.assertTrue(emptyLog.createNewFile());
        Assert.assertEquals(0, emptyLog.length());

        List<String> problems = CardImageUtils.checkAndFixImageFiles();

        Assert.assertTrue("empty download log must not be deleted", emptyLog.exists());
        Assert.assertTrue("empty download log must not be reported as a problem: " + problems, problems.isEmpty());

        // active open DownloadLog during check (same lifecycle as DownloadPicturesService.run)
        DownloadLog downloadLog = new DownloadLog(downloadingDir);
        try {
            downloadLog.start();
            List<String> activeProblems = CardImageUtils.checkAndFixImageFiles();
            Assert.assertTrue("active download log must not be deleted", downloadLog.getFile().exists());
            Assert.assertTrue("active download log must not be reported as a problem: " + activeProblems, activeProblems.isEmpty());
        } finally {
            downloadLog.close();
        }
        String logContent = new String(Files.readAllBytes(downloadLog.getFile().toPath()), StandardCharsets.UTF_8);
        Assert.assertTrue("download log must keep start entry:\n" + logContent, logContent.contains("download started"));
        Assert.assertTrue("download log must keep finish entry:\n" + logContent, logContent.contains("download finished"));
    }

    @Test
    public void test_CheckAndFix_BrokenTempAndOutdatedFilesHandled() throws Exception {
        File downloadingDir = new File(imagesDir, CardImageUtils.DOWNLOADING_FOLDER);
        Assert.assertTrue(downloadingDir.mkdirs());
        File emptyLog = new File(downloadingDir, DownloadLog.LOG_FILE_NAME);
        Assert.assertTrue(emptyLog.createNewFile());

        File setDir = new File(imagesDir, "TS1");
        Assert.assertTrue(setDir.mkdirs());
        File brokenCard = new File(setDir, "Broken Card.full.webp");
        Assert.assertTrue(brokenCard.createNewFile());
        File goodCard = new File(setDir, "Good Card.full.webp");
        Files.write(goodCard.toPath(), new byte[IMAGE_SIZE_BYTES]);

        File emptyTemp = new File(downloadingDir, "write-test.tmp");
        Assert.assertTrue(emptyTemp.createNewFile());
        File nonEmptyTemp = new File(imagesDir, "TS1.zip.0001.tmp");
        Files.write(nonEmptyTemp.toPath(), "temp".getBytes(StandardCharsets.UTF_8));

        File outdatedThumb = new File(imagesDir, "TS1.thumb.zip");
        Files.write(outdatedThumb.toPath(), "old-thumbs".getBytes(StandardCharsets.UTF_8));
        File emptyOutdatedThumb = new File(imagesDir, "TS2.thumb.zip");
        Assert.assertTrue(emptyOutdatedThumb.createNewFile());

        List<LoggingEvent> events = new ArrayList<>();
        AppenderSkeleton appender = attachLogCapture(CardImageUtils.class, events);
        List<String> problems;
        try {
            problems = CardImageUtils.checkAndFixImageFiles();
        } finally {
            Logger.getLogger(CardImageUtils.class).removeAppender(appender);
        }

        Assert.assertTrue("download log must be kept", emptyLog.exists());
        Assert.assertTrue("valid card image must be kept", goodCard.exists());
        Assert.assertFalse("broken card image must be deleted", brokenCard.exists());
        Assert.assertFalse("empty temp file must be deleted", emptyTemp.exists());
        Assert.assertFalse("temp file must be deleted", nonEmptyTemp.exists());
        Assert.assertFalse("outdated thumb archive must be deleted", outdatedThumb.exists());
        Assert.assertFalse("empty outdated thumb archive must be deleted", emptyOutdatedThumb.exists());

        List<String> brokenProblems = problems.stream()
                .filter(p -> p.startsWith("deleted broken file:"))
                .collect(Collectors.toList());
        List<String> tempOrOutdatedProblems = problems.stream()
                .filter(p -> p.startsWith("deleted temp or outdated file:"))
                .collect(Collectors.toList());
        Assert.assertEquals("only the broken card image must be reported as broken: " + problems, 1, brokenProblems.size());
        Assert.assertTrue("broken problem must name the broken card file: " + brokenProblems,
                brokenProblems.get(0).contains("Broken Card.full.webp"));
        Assert.assertEquals("all 4 temp/outdated files must be reported as temp/outdated: " + problems, 4, tempOrOutdatedProblems.size());
        Assert.assertEquals("total problems count: " + problems, 5, problems.size());

        List<String> warnMessages = events.stream()
                .filter(e -> e.getLevel().equals(Level.WARN))
                .map(LoggingEvent::getRenderedMessage)
                .collect(Collectors.toList());
        List<String> errorMessages = events.stream()
                .filter(e -> e.getLevel().equals(Level.ERROR))
                .map(LoggingEvent::getRenderedMessage)
                .collect(Collectors.toList());
        Assert.assertTrue("no errors expected (e.g. outdated thumb archive must not be checked as zip): " + errorMessages,
                errorMessages.isEmpty());
        Assert.assertTrue("console warning must report broken count: " + warnMessages,
                warnMessages.stream().anyMatch(m -> m.contains("found 1 broken files")));
        Assert.assertTrue("console warning must log the deleted broken file path: " + warnMessages,
                warnMessages.stream().anyMatch(m -> m.contains("deleted broken file:") && m.contains("Broken Card.full.webp")));
    }

    @Test
    public void test_CheckAndFix_ManyBrokenFilesLogCapped() throws Exception {
        File setDir = new File(imagesDir, "TS1");
        Assert.assertTrue(setDir.mkdirs());
        int totalBroken = 25;
        for (int i = 0; i < totalBroken; i++) {
            File broken = new File(setDir, "Broken " + i + ".full.webp");
            Assert.assertTrue(broken.createNewFile());
        }

        List<LoggingEvent> events = new ArrayList<>();
        AppenderSkeleton appender = attachLogCapture(CardImageUtils.class, events);
        List<String> problems;
        try {
            problems = CardImageUtils.checkAndFixImageFiles();
        } finally {
            Logger.getLogger(CardImageUtils.class).removeAppender(appender);
        }

        Assert.assertEquals("all broken files must be deleted and recorded in problems", totalBroken, problems.size());
        for (int i = 0; i < totalBroken; i++) {
            Assert.assertFalse("broken file must be deleted: " + i, new File(setDir, "Broken " + i + ".full.webp").exists());
        }

        List<String> warnMessages = events.stream()
                .filter(e -> e.getLevel().equals(Level.WARN))
                .map(LoggingEvent::getRenderedMessage)
                .collect(Collectors.toList());
        long loggedFiles = warnMessages.stream().filter(m -> m.contains("deleted broken file:")).count();
        Assert.assertEquals("console logging of deleted broken files must be capped: " + warnMessages, 20, loggedFiles);
        Assert.assertTrue("console warning must report remaining count: " + warnMessages,
                warnMessages.stream().anyMatch(m -> m.contains("and 5 more broken files deleted")));
    }

    private static AppenderSkeleton attachLogCapture(Class<?> loggerClass, List<LoggingEvent> events) {
        AppenderSkeleton appender = new AppenderSkeleton() {
            @Override
            protected void append(LoggingEvent event) {
                events.add(event);
            }

            @Override
            public void close() {
            }

            @Override
            public boolean requiresLayout() {
                return false;
            }
        };
        Logger.getLogger(loggerClass).addAppender(appender);
        return appender;
    }

    @Test
    public void test_BrokenArchive_DeletedOnSaveFail() throws Exception {
        // archive with one broken image entry: zip central directory is readable, while Card 5's local header is damaged.
        // ZipImageStorage skips the damaged entry during flush, preserving all healthy old entries plus new ones.
        int imagesPerSet = 10;
        runDownload(cards(imagesPerSet), 10);
        File zipFile = new File(imagesDir, "TS1.zip");
        damageZipEntry(zipFile, "TS1/Card 5.full.jpg");
        Assert.assertEquals("damaged archive must be readable", imagesPerSet, countZipEntries(zipFile, "TS1/"));

        // new download to the archive with 1 damaged entry
        List<CardDownloadData> moreCards = new ArrayList<>();
        for (int i = imagesPerSet; i < imagesPerSet * 2; i++) {
            moreCards.add(new CardDownloadData("Card " + i, "TS1", String.valueOf(i + 1), false, 0));
        }
        runDownload(moreCards, 10);

        Assert.assertTrue("rebuilt healthy archive must exist", zipFile.exists());
        Assert.assertEquals("all 9 healthy old entries + 10 new entries must survive",
                imagesPerSet * 2 - 1, countZipEntries(zipFile, "TS1/"));
        assertNoTempFiles();

        // next download restores the 1 skipped damaged entry
        List<CardDownloadData> allCards = cards(imagesPerSet * 2).stream().filter(card -> card.getSet().equals("TS1")).collect(Collectors.toList());
        runDownload(allCards, 10);
        Assert.assertEquals(imagesPerSet * 2, countZipEntries(zipFile, "TS1/"));
    }

    @Test
    public void test_RealFormatDetection_JpegBytesSavedAsJpgEvenUnderWebpSource() throws Exception {
        // Source claims .webp (like Scryfall), but server returns real JPEG bytes (like Wikimedia tokens):
        // must save under .jpg so file extension always matches real content
        TestImageSource webpClaimingSource = new TestImageSource() {
            @Override
            public String getImageExtension() {
                return ".webp";
            }
        };
        List<CardDownloadData> cards = cards("TS1", 0, 2);
        TestDownloadService service = createService(5);
        service.payloadProvider = card -> VALID_TEST_JPG;
        prepareDownload(service, webpClaimingSource, cards, 2);
        service.run();
        drainSwing();

        File zipFile = new File(imagesDir, "TS1.zip");
        Assert.assertEquals(2, countZipEntries(zipFile, "TS1/"));
        Assert.assertEquals("Real JPEG bytes must be saved with .jpg extension", 1, countZipEntries(zipFile, "TS1/Card 0.full.jpg"));
        Assert.assertEquals("Must not save JPEG bytes under .webp extension", 0, countZipEntries(zipFile, "TS1/Card 0.full.webp"));
        assertMissing(service, 0);
    }

    @Test
    public void test_CorruptHttp200Payload_RejectedWithoutDestroyingExistingJpg() throws Exception {
        // Existing valid .jpg must survive when re-download receives HTTP 200 HTML error page
        setCachedSetting(PreferencesDialog.KEY_CARD_IMAGES_SAVE_TO_ZIP, "false");
        CardDownloadData card = new CardDownloadData("Card 0", "TS1", "1", false, 0);
        ImageStorageManager.getActiveStorage().write(card, VALID_TEST_JPG, ImageFormat.JPG);

        TestDownloadService service = createService(5);
        service.payloadProvider = c -> "<html><body>502 Bad Gateway</body></html>".getBytes(StandardCharsets.UTF_8);
        prepareDownload(service, new TestImageSource(), Collections.singletonList(card), 1);
        service.run();
        drainSwing();

        Assert.assertEquals("Existing valid JPG must remain intact after corrupt HTTP 200 response",
                ImageFormat.JPG, ImageStorageManager.getActiveStorage().findExistingFormat(card));
        Assert.assertArrayEquals(VALID_TEST_JPG, ImageStorageManager.getActiveStorage().readBytes(card));
        assertLogContains(service, "ERROR: TS1 - Card 0");
        assertNoTempFiles();
    }

    @Test
    public void test_FormatPolicyJpg_ConvertsDownloadedWebpToJpg() throws Exception {
        setCachedSetting(PreferencesDialog.KEY_CARD_IMAGES_FORMAT_POLICY, ImageFormatPolicy.JPG.getCode());
        List<CardDownloadData> cards = cards("TS1", 0, 2);

        TestDownloadService service = createService(5);
        service.payloadProvider = card -> VALID_TEST_WEBP;
        prepareDownload(service, new TestImageSource(), cards, 2);
        service.run();
        drainSwing();

        File zipFile = new File(imagesDir, "TS1.zip");
        Assert.assertEquals(2, countZipEntries(zipFile, "TS1/"));
        Assert.assertEquals("JPG policy must convert WebP to .jpg", 1, countZipEntries(zipFile, "TS1/Card 0.full.jpg"));
        Assert.assertEquals(0, countZipEntries(zipFile, "TS1/Card 0.full.webp"));
        Assert.assertEquals(ImageFormat.JPG, ImageFormat.detect(ImageStorageManager.getActiveStorage().readBytes(cards.get(0))));
        assertMissing(service, 0);
    }

    @Test
    public void test_BusyWriteLock_SkipsDownloadWithClearMessage() throws Exception {
        List<CardDownloadData> cards = cards("TS1", 0, 2);
        java.util.concurrent.CountDownLatch locked = new java.util.concurrent.CountDownLatch(1);
        java.util.concurrent.CountDownLatch release = new java.util.concurrent.CountDownLatch(1);
        Thread otherWriter = new Thread(() -> {
            try (ImageStorageManager.WriteLockGuard guard = ImageStorageManager.tryLockForWrite("Storage Migration")) {
                Assert.assertNotNull(guard);
                locked.countDown();
                release.await(5, TimeUnit.SECONDS);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        });
        otherWriter.start();
        Assert.assertTrue(locked.await(5, TimeUnit.SECONDS));
        try {
            TestDownloadService service = createService(5);
            prepareDownload(service, new TestImageSource(), cards, 2);
            service.run();
            drainSwing();

            Assert.assertEquals(0, service.finishedDownloads.get());
            String busyMessage = onSwing(service::getGlobalMessageForTests);
            Assert.assertTrue("User must see busy storage message: " + busyMessage,
                    busyMessage.contains("Storage Migration"));
        } finally {
            release.countDown();
            otherWriter.join(5000);
        }
    }

    @Test
    public void test_LockedZipArchiveDuringDownload_KeepsArchiveIntactAndOtherSetsSaved() throws Exception {
        // User scenario: the user starts downloading images for multiple sets (TS1, TS2) while keeping TS1.zip
        // open/locked in an external archive viewer (e.g. 7-Zip or Explorer on Windows). TS2.zip must still save
        // normally, TS1.zip must NOT be deleted or wiped by checkAndFixImageFiles, TS1 cards must remain in Missing
        // with a clear user warning, and closing the viewer lets the next download succeed cleanly without restart.
        setCachedSetting(PreferencesDialog.KEY_CARD_IMAGES_SAVE_TO_ZIP, "true");
        CardDownloadData oldCard = new CardDownloadData("Old Card", "TS1", "90", false, 0);
        ImageStorage initialStorage = ImageStorageManager.getActiveStorage();
        initialStorage.write(oldCard, VALID_TEST_JPG, ImageFormat.JPG);
        initialStorage.flushSet("TS1");

        File ts1Zip = new File(imagesDir, "TS1.zip");
        Assert.assertTrue("Initial TS1.zip must exist", ts1Zip.isFile());

        List<CardDownloadData> toDownload = new ArrayList<>();
        toDownload.addAll(cards("TS1", 0, 2));
        toDownload.addAll(cards("TS2", 0, 2));

        boolean locked = ts1Zip.setReadable(false, false);
        org.junit.Assume.assumeTrue("OS/user must enforce unreadable file permissions for lock simulation",
                locked && !java.nio.file.Files.isReadable(ts1Zip.toPath()));
        try {
            TestDownloadService service = createService(5);
            service.payloadProvider = card -> VALID_TEST_WEBP;
            prepareDownload(service, new TestImageSource(), toDownload, 2);
            service.run();
            drainSwing();

            // Unlocked TS2.zip must save normally with both downloaded cards
            File ts2Zip = new File(imagesDir, "TS2.zip");
            Assert.assertTrue("Unlocked TS2.zip must be saved", ts2Zip.isFile());
            Assert.assertEquals(2, countZipEntries(ts2Zip, "TS2/"));

            // Locked TS1.zip must NOT be deleted by checkAndFixImageFiles
            Assert.assertTrue("Locked TS1.zip must NOT be deleted as a broken archive", ts1Zip.isFile());

            // User must see a clear warning mentioning TS1 and another program, and TS1 cards must stay missing
            String lockedMessage = onSwing(service::getGlobalMessageForTests);
            Assert.assertTrue("Global message must warn about locked TS1 archive: " + lockedMessage,
                    lockedMessage.contains("TS1")
                            && lockedMessage.contains("another program"));
            assertMissing(service, 2);
            for (CardDownloadData remaining : service.getCardsMissingForTests()) {
                Assert.assertEquals("Only locked TS1 cards should remain missing", "TS1", remaining.getSet());
            }
            assertNoTempFiles();
        } finally {
            Assert.assertTrue(ts1Zip.setReadable(true, false));
        }

        // User closes external viewer: Old Card in TS1.zip must still be intact, and re-running finishes TS1 cleanly
        ImageStorage storage = ImageStorageManager.getActiveStorage();
        Assert.assertTrue("Old Card inside TS1.zip must survive untouched", storage.exists(oldCard));
        Assert.assertArrayEquals(VALID_TEST_JPG, storage.readBytes(oldCard));

        TestDownloadService retryService = createService(5);
        retryService.payloadProvider = card -> VALID_TEST_WEBP;
        prepareDownload(retryService, new TestImageSource(), cards("TS1", 0, 2), 2);
        retryService.run();
        drainSwing();

        Assert.assertEquals("TS1.zip must now hold Old Card plus 2 new cards", 3, countZipEntries(ts1Zip, "TS1/"));
        assertMissing(retryService, 0);
        assertNoTempFiles();
    }

    @Test
    public void test_FolderMode_LockedSetFolderDuringDownload_PreservesOpenFileAndDownloadsOthers() throws Exception {
        // User scenario: in folder mode, the user has card images open/locked in an external viewer or editor
        // inside one set folder (TS1) while downloading multiple sets (TS1, TS2). The existing open file in TS1
        // must stay intact with no stray temp files, while all cards in TS2 finish downloading normally.
        setCachedSetting(PreferencesDialog.KEY_CARD_IMAGES_SAVE_TO_ZIP, "false");
        CardDownloadData lockedCard = new CardDownloadData("Card 0", "TS1", "1", false, 0);
        ImageStorage storage = ImageStorageManager.getActiveStorage();
        storage.write(lockedCard, VALID_TEST_JPG, ImageFormat.JPG);

        File ts1Dir = new File(imagesDir, "TS1");
        Assert.assertTrue(ts1Dir.isDirectory());

        List<CardDownloadData> toDownload = new ArrayList<>();
        toDownload.add(lockedCard);
        toDownload.addAll(cards("TS2", 0, 2));

        boolean locked = ts1Dir.setWritable(false, false);
        org.junit.Assume.assumeTrue("OS/user must enforce read-only folder permissions for lock simulation",
                locked && !java.nio.file.Files.isWritable(ts1Dir.toPath()));
        try {
            TestDownloadService service = createService(5);
            service.payloadProvider = card -> VALID_TEST_WEBP;
            prepareDownload(service, new TestImageSource(), toDownload, 2);
            service.run();
            drainSwing();

            // TS2 cards must download normally despite TS1 being locked
            for (CardDownloadData ts2Card : cards("TS2", 0, 2)) {
                Assert.assertTrue("Unlocked TS2 card must save cleanly: " + ts2Card, storage.exists(ts2Card));
            }
            // Existing open TS1 card must remain completely intact
            Assert.assertEquals(ImageFormat.JPG, storage.findExistingFormat(lockedCard));
            Assert.assertArrayEquals(VALID_TEST_JPG, storage.readBytes(lockedCard));
            assertNoTempFiles();
        } finally {
            Assert.assertTrue(ts1Dir.setWritable(true, false));
        }
    }

    @Test
    public void test_CustomDeckDownload_QueuesAndDownloadsOnlySelectedDeckCards() throws Exception {
        // User scenario: a player checks a deck in CheckDeckImagesDialog and clicks Download for 2 missing cards.
        // DownloadPicturesService must queue ONLY those 2 selected cards (not the full catalog), display the deck
        // title hint in currentInfo, save both into active storage, and clear missing count on finish.
        CardDownloadData cardA = new CardDownloadData("Card 0", SET_CODES[0], "1", false, 0);
        CardDownloadData cardB = new CardDownloadData("Card 1", SET_CODES[1], "2", false, 0);
        List<CardDownloadData> selected = Arrays.asList(cardA, cardB, new CardDownloadData(cardA)); // duplicate ignored

        TestDownloadService service = createService(0);
        prepareCustomDownload(service, new TestImageSource(), selected, "Modern Burn.dck", 2);

        Assert.assertEquals("Only deduplicated selected deck cards must be queued", 2, service.getDownloadQueueForTests().size());
        String currentInfo = onSwing(service::getCurrentInfoForTests);
        Assert.assertTrue("Current info must identify deck check title: " + currentInfo,
                currentInfo.contains("Modern Burn.dck"));

        service.run();
        drainSwing();

        Assert.assertEquals(2, service.finishedDownloads.get());
        Assert.assertEquals(0, service.getCardsMissingForTests().size());
        Assert.assertTrue(ImageStorageManager.getActiveStorage().getEntrySize(cardA) > 0);
        Assert.assertTrue(ImageStorageManager.getActiveStorage().getEntrySize(cardB) > 0);
    }

    @Test
    public void test_FindMissingCards_PopulatesWhenActiveAndSkipsWhenCancelled() throws Exception {
        // User scenario: opening Download Images in deck-check mode loads the queued missing cards and refreshes
        // the Storage Status Strip in the same worker; if cancelled before completion, it leaves queued data
        // untouched and unlocks controls cleanly without leaving a lingering background scan.
        CardDownloadData cardA = new CardDownloadData("Card 0", SET_CODES[0], "1", false, 0);
        CardDownloadData cardB = new CardDownloadData("Card 1", SET_CODES[1], "2", false, 0);

        TestDownloadService service = createService(0);
        prepareCustomDownload(service, new TestImageSource(), Arrays.asList(cardA, cardB), "Deck Check Queue", 2);

        // Positive case: active findMissingCards populates cardsMissing, updates storage strip, and clears loading message
        service.getCardsMissingForTests().clear();
        service.setNeedCancel(false);
        service.findMissingCards();
        onSwing(() -> {
            Assert.assertFalse("Loading flag must clear after findMissingCards completes", service.isLoadingMissingForTests());
            Assert.assertEquals("Active load must populate custom cardsMissing list", 2, service.getCardsMissingForTests().size());
            Assert.assertTrue("Active load must clear loading message on finish", service.getGlobalMessageForTests().isEmpty());
            Assert.assertTrue("Storage status strip must be populated directly by the same worker: "
                            + service.getDialogForTests().getStorageSummaryLabel().getText(),
                    service.getDialogForTests().getStorageSummaryLabel().getText().contains("ZIP"));
        });

        // Negative case: cancelled load must not repopulate cardsMissing or overwrite global message
        service.getCardsMissingForTests().clear();
        service.setNeedCancel(true);
        onSwing(() -> service.updateGlobalMessage("Waiting for new open..."));
        service.findMissingCards();
        onSwing(() -> {
            Assert.assertFalse("Loading flag must clear after cancelled load", service.isLoadingMissingForTests());
            Assert.assertEquals("Cancelled load must not repopulate cardsMissing", 0, service.getCardsMissingForTests().size());
            Assert.assertEquals("Cancelled load must not overwrite global message",
                    "Waiting for new open...", service.getGlobalMessageForTests());
            Assert.assertTrue("Controls must be unlocked after cancelled load", service.isStartButtonEnabledForTests());
        });
    }

    @Test
    public void test_SetComboChangeDuringActiveDownload_IgnoredBySingleOperationLock() throws Exception {
        // Real non-blocking UI scenario: user opens non-blocking set search (FastSearchUtil), starts a download
        // (locking controls and setting downloadRunning=true), then confirms a set in the still-open search dialog,
        // which calls comboSets.setSelectedIndex(...) even though comboSets is disabled.
        // The single-operation lock must ignore that event so cardsDownloadQueue and cardsMissing are never mutated mid-download.
        List<CardDownloadData> missing = new ArrayList<>();
        missing.addAll(cards(SET_CODES[0], 0, 2));
        missing.addAll(cards(SET_CODES[1], 0, 2));

        CountDownLatch downloadEntered = new CountDownLatch(1);
        CountDownLatch releaseDownload = new CountDownLatch(1);

        TestDownloadService service = createService(0);
        service.onDownload = card -> {
            downloadEntered.countDown();
            try {
                releaseDownload.await(10, TimeUnit.SECONDS);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        };
        prepareDownload(service, new TestImageSource(), missing, 1);
        Assert.assertEquals(4, service.getDownloadQueueForTests().size());

        int[] tokensIndex = new int[]{-1};
        onSwing(() -> {
            javax.swing.JComboBox<Object> combo = service.getDialogForTests().getSetsCombo();
            for (int i = 0; i < combo.getItemCount(); i++) {
                if (String.valueOf(combo.getItemAt(i)).contains("TOKEN")) {
                    tokensIndex[0] = i;
                    break;
                }
            }
            Assert.assertTrue("Sets combo must contain a TOKEN filter option", tokensIndex[0] > 0);
            service.getDialogForTests().getStartButton().doClick();
        });

        try {
            Assert.assertTrue("Download worker must start", downloadEntered.await(5, TimeUnit.SECONDS));

            // Fire programmatic set selection while download is active and comboSets is disabled
            onSwing(() -> {
                Assert.assertFalse("Sets combo must be disabled while download is running",
                        service.getDialogForTests().getSetsCombo().isEnabled());
                service.getDialogForTests().getSetsCombo().setSelectedIndex(tokensIndex[0]);
            });
            Assert.assertEquals("Active download queue must not be cleared by set combo event mid-download",
                    4, service.getDownloadQueueForTests().size());
            String progressDuringDownload = onSwing(() -> service.getDialogForTests().getProgressBar().getString());
            Assert.assertFalse("Progress bar must not reset to NOT STARTED during active download: " + progressDuringDownload,
                    progressDuringDownload != null && progressDuringDownload.contains("NOT STARTED"));
        } finally {
            releaseDownload.countDown();
        }

        waitForEdt("download completes and re-enables Start button", service::isStartButtonEnabledForTests, 5000);
        Assert.assertEquals("All 4 images must finish downloading", 4, service.finishedDownloads.get());
        Assert.assertEquals("All 4 downloaded images must be removed from cardsMissing", 0, service.getCardsMissingForTests().size());

        // Positive case: once idle, changing set selection to TOKEN filter updates cardsDownloadQueue normally
        prepareDownload(service, new TestImageSource(), missing, 1);
        Assert.assertEquals(4, service.getDownloadQueueForTests().size());
        onSwing(() -> service.getDialogForTests().getSetsCombo().setSelectedIndex(tokensIndex[0]));
        Assert.assertEquals("Idle set selection change to TOKEN filter must filter out non-token cards",
                0, service.getDownloadQueueForTests().size());
    }

    @Test
    public void test_RemoveDownloadedFromMissing_UpdatesListInPlaceWithoutReplacingReference() throws Exception {
        // Removing downloaded entries on finish must compact cardsMissing in-place (no 90k list copy
        // and no non-volatile field reassignment from the download thread).
        List<CardDownloadData> missing = new ArrayList<>();
        missing.addAll(cards(SET_CODES[0], 0, 2)); // downloadable
        missing.addAll(cards("TSX", 0, 2)); // unsupported by source, must remain missing

        TestDownloadService service = createService(0);
        prepareDownload(service, new TestImageSource(), missing, DOWNLOAD_THREADS);
        List<CardDownloadData> listRefBefore = service.getCardsMissingForTests();
        Assert.assertEquals(4, listRefBefore.size());

        service.run();
        drainSwing();

        Assert.assertSame("cardsMissing must be updated in-place without swapping list reference",
                listRefBefore, service.getCardsMissingForTests());
        Assert.assertEquals(2, service.getCardsMissingForTests().size());
        Assert.assertTrue("Only unsupported TSX cards must remain missing",
                service.getCardsMissingForTests().stream().allMatch(c -> "TSX".equals(c.getSet())));
    }

    private List<CardDownloadData> cards(String setCode, int from, int to) {
        List<CardDownloadData> missingCards = new ArrayList<>();
        for (int i = from; i < to; i++) {
            missingCards.add(new CardDownloadData("Card " + i, setCode, String.valueOf(i + 1), false, 0));
        }
        return missingCards;
    }

    private List<CardDownloadData> cards(int imagesPerSet) {
        List<CardDownloadData> missingCards = new ArrayList<>();
        for (String setCode : SET_CODES) {
            for (int i = 0; i < imagesPerSet; i++) {
                missingCards.add(new CardDownloadData("Card " + i, setCode, String.valueOf(i + 1), false, 0));
            }
        }
        return missingCards;
    }

    private TestDownloadService runDownload(List<CardDownloadData> missingCards, int imageDownloadMillis) throws Exception {
        return runDownload(missingCards, imageDownloadMillis, false);
    }

    /**
     * @param inDownloadThread true - run the service in a separate thread like the app's start button does
     *                         (false - run in the current thread, same result)
     */
    private TestDownloadService createService(int imageDownloadMillis) throws Exception {
        return onSwing(() -> new TestDownloadService(imageDownloadMillis));
    }

    private void prepareDownload(TestDownloadService service, CardImageSource source, List<CardDownloadData> missingCards, int downloadThreads) throws Exception {
        onSwing(() -> service.prepareDownloadForTests(source, missingCards, downloadThreads));
    }

    private void prepareCustomDownload(TestDownloadService service, CardImageSource source, List<CardDownloadData> targetCards, String titleHint, int downloadThreads) throws Exception {
        onSwing(() -> service.prepareCustomDownloadForTests(source, targetCards, titleHint, downloadThreads));
    }

    private TestDownloadService runDownload(List<CardDownloadData> missingCards, int imageDownloadMillis, boolean inDownloadThread) throws Exception {
        TestDownloadService service = createService(imageDownloadMillis);
        prepareDownload(service, new TestImageSource(), missingCards, DOWNLOAD_THREADS);

        // GUI refresh (reset fonts) must be one time, after the last image only and in the Swing thread
        // (new font size, so a refresh will change the fonts and raise an event)
        setCachedSetting(PreferencesDialog.KEY_GUI_DIALOG_FONT_SIZE, String.valueOf(GUISizeHelper.dialogFont.getSize() + 1));
        PropertyChangeListener refreshListener = event -> {
            if ("InternalFrame.titleFont".equals(event.getPropertyName())) {
                service.refreshCalls.incrementAndGet();
                service.downloadsOnRefresh.set(service.finishedDownloads.get());
                if (!SwingUtilities.isEventDispatchThread()) {
                    service.refreshOutsideSwingThread.set(true);
                }
            }
        };
        onSwing(() -> UIManager.getDefaults().addPropertyChangeListener(refreshListener));
        try {
            if (inDownloadThread) {
                Thread downloadThread = new Thread(service, "test-images-download");
                downloadThread.start();
                downloadThread.join(TimeUnit.MINUTES.toMillis(5));
                Assert.assertFalse("download thread must be finished", downloadThread.isAlive());
            } else {
                service.run(); // same thread, returns after a full download process
            }
            // workaround to wait GUI refresh
            drainSwing();
        } finally {
            onSwing(() -> UIManager.getDefaults().removePropertyChangeListener(refreshListener));
        }

        Assert.assertEquals("all images must be downloaded", missingCards.size(), service.finishedDownloads.get());
        Assert.assertEquals("download threads must be finished before run() ends", 0, service.activeDownloads.get());
        return service;
    }

    private void assertSavedImages(int imagesPerSet) throws IOException {
        for (String setCode : SET_CODES) {
            File zipFile = new File(imagesDir, setCode + ".zip");
            Assert.assertTrue("zip file must exist: " + zipFile, zipFile.exists());
            Assert.assertEquals("all images must be saved in " + zipFile.getName(), imagesPerSet, countZipEntries(zipFile, setCode + "/"));
        }
    }

    private void assertRefreshedOnceAfterDownload(TestDownloadService service) {
        Assert.assertEquals("GUI must be refreshed one time", 1, service.refreshCalls.get());
        Assert.assertEquals("GUI must be refreshed after the last image", service.finishedDownloads.get(), service.downloadsOnRefresh.get());
        Assert.assertFalse("GUI must be refreshed in the Swing thread only (see #13503)", service.refreshOutsideSwingThread.get());
    }

    private void assertProgressMessage(TestDownloadService service, String text, int progressCurrent, int progressNeed) {
        String need = String.format("%s [%d/%d]", text, progressCurrent, progressNeed);
        Assert.assertTrue("progress message must be shown: " + need + ", but found: " + service.progressMessages,
                service.progressMessages.stream().anyMatch(m -> m.contains(need)));
    }

    private void assertMissing(TestDownloadService service, int expectedMissing) {
        Assert.assertEquals("missing images stats after download", expectedMissing, service.getCardsMissingForTests().size());
    }

    private void assertNoTempFiles() {
        List<String> leftovers = new ArrayList<>();
        for (File file : Objects.requireNonNull(imagesDir.listFiles())) {
            if (file.isDirectory()) {
                if (file.getName().equals("downloading")) {
                    for (String inner : Objects.requireNonNull(file.list())) {
                        if (!inner.equals(DownloadLog.LOG_FILE_NAME)) {
                            leftovers.add(file.getName() + "/" + inner);
                        }
                    }
                }
            } else if (!file.getName().endsWith(".zip")) {
                leftovers.add(file.getName()); // e.g. SET.zip.NNN.tmp (TrueVFS's buffer of an unsaved zip)
            }
        }
        Assert.assertEquals("must be no temp files after download: " + leftovers, 0, leftovers.size());
    }

    private void assertLogContains(TestDownloadService service, String text) throws IOException {
        File logFile = service.getDownloadLogFileForTests();
        Assert.assertNotNull("download log must exist", logFile);
        String log = new String(Files.readAllBytes(logFile.toPath()), StandardCharsets.UTF_8);
        Assert.assertTrue("download log must contain [" + text + "]:\n" + log, log.contains(text));
    }

    private static int countZipEntries(File zipFile, String prefix) throws IOException {
        int count = 0;
        try (ZipFile zip = new ZipFile(zipFile)) {
            Enumeration<? extends ZipEntry> entries = zip.entries();
            while (entries.hasMoreElements()) {
                ZipEntry entry = entries.nextElement();
                if (!entry.isDirectory() && entry.getName().startsWith(prefix)) {
                    count++;
                }
            }
        }
        return count;
    }

    private void writeImageFile(String setCode, String cardName, int size) throws IOException {
        CardDownloadData card = new CardDownloadData(cardName, setCode, "1", false, 0);
        byte[] content = (size == IMAGE_SIZE_BYTES) ? VALID_TEST_JPG : new byte[size];
        ImageStorageManager.getActiveStorage().write(card, content, ImageFormat.WEBP);
        ImageStorageManager.getActiveStorage().flush();
    }

    /**
     * Zip file made by "another program" (without TrueVFS, so the download's archives stay mounted)
     */
    private File writeOtherZip() throws IOException {
        File other = new File(imagesDir, "other-program.tmp");
        try (java.util.zip.ZipOutputStream zip = new java.util.zip.ZipOutputStream(Files.newOutputStream(other.toPath()))) {
            for (int i = 0; i < 5; i++) {
                zip.putNextEntry(new ZipEntry("OTHER/Other card " + i + ".full.jpg"));
                byte[] data = new byte[IMAGE_SIZE_BYTES];
                ThreadLocalRandom.current().nextBytes(data);
                zip.write(data);
                zip.closeEntry();
            }
        }
        return other;
    }

    private long totalSetArchivesLength() {
        long total = 0;
        for (String setCode : SET_CODES) {
            total += new File(imagesDir, setCode + ".zip").length();
        }
        return total;
    }

    /**
     * @return image size or -1 on missing
     */
    private int readImageFile(String setCode, String cardName) throws IOException {
        CardDownloadData card = new CardDownloadData(cardName, setCode, "1", false, 0);
        byte[] bytes = ImageStorageManager.getActiveStorage().readBytes(card);
        return bytes == null ? -1 : bytes.length;
    }

    /**
     * Break a local header of the zip entry (zip's list is fine, but the entry can't be read or copied)
     */
    private static void damageZipEntry(File zipFile, String entryName) throws IOException {
        byte[] all = Files.readAllBytes(zipFile.toPath());
        byte[] name = entryName.getBytes(StandardCharsets.UTF_8);
        for (int i = 0; i < all.length - 30 - name.length; i++) {
            if (all[i] == 0x50 && all[i + 1] == 0x4b && all[i + 2] == 3 && all[i + 3] == 4
                    && Arrays.equals(Arrays.copyOfRange(all, i + 30, i + 30 + name.length), name)) {
                try (FileChannel channel = FileChannel.open(zipFile.toPath(), StandardOpenOption.WRITE)) {
                    channel.position(i).write(ByteBuffer.wrap(new byte[4]));
                }
                return;
            }
        }
        throw new IOException("entry not found: " + entryName);
    }

    private void setCachedSetting(String key, String value) throws Exception {
        Field cacheField = PreferencesDialog.class.getDeclaredField("CACHE");
        cacheField.setAccessible(true);
        @SuppressWarnings("unchecked")
        Map<String, String> cache = (Map<String, String>) cacheField.get(null);
        if (!oldSettings.containsKey(key)) {
            oldSettings.put(key, cache.get(key));
        }
        if (value == null) {
            cache.remove(key);
        } else {
            cache.put(key, value);
        }
    }

    private static void sleep(int millis) {
        try {
            Thread.sleep(millis);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    private static void deleteFolder(File folder) throws IOException {
        if (folder == null || !folder.exists()) {
            return;
        }
        Files.walk(folder.toPath())
                .sorted(Comparator.reverseOrder())
                .forEach(path -> {
                    if (!path.toFile().delete()) {
                        logger.warn("Can't delete test file " + path);
                    }
                });
    }

    /**
     * Download service with a fake network: each image is a slow stream of random bytes, or a fail
     */
    private static class TestDownloadService extends DownloadPicturesService {

        final int imageDownloadMillis;
        final AtomicInteger activeDownloads = new AtomicInteger();
        final AtomicInteger finishedDownloads = new AtomicInteger();
        final AtomicInteger failedDownloads = new AtomicInteger();
        final AtomicInteger refreshCalls = new AtomicInteger();
        final AtomicInteger downloadsOnRefresh = new AtomicInteger(-1);
        final AtomicBoolean refreshOutsideSwingThread = new AtomicBoolean(false);
        final List<String> progressMessages = Collections.synchronizedList(new ArrayList<>()); // text [current/need]
        boolean failAll = false;
        Function<CardDownloadData, Boolean> failFilter = card -> false;
        java.util.function.Consumer<CardDownloadData> onDownload = card -> {
        }; // e.g. a storage change by another program
        Function<CardDownloadData, byte[]> payloadProvider = card -> VALID_TEST_JPG;
        Function<String, Integer> httpCodes = null; // fake http mode: response code by url (null - fake images stream only)
        final List<String> httpRequests = Collections.synchronizedList(new ArrayList<>()); // urls in requests order
        final AtomicInteger loadMissingCalls = new AtomicInteger(); // dialog's lists reload (no cards database in tests)
        Runnable onMissingCardsScan = null;

        TestDownloadService(int imageDownloadMillis) {
            this.imageDownloadMillis = imageDownloadMillis;
        }

        @Override
        DownloadImagesDialog createDialog() {
            return new DownloadImagesDialog() {
                @Override
                public void makeWindowCentered() {
                    // headless tests have no display screen
                }
            };
        }

        @Override
        public void updateProgressMessage(String text, int progressCurrent, int progressNeed) {
            progressMessages.add(String.format("%s [%d/%d]", text, progressCurrent, progressNeed));
            super.updateProgressMessage(text, progressCurrent, progressNeed);
        }

        @Override
        InputStream openImageStream(CardDownloadData card, List<String> downloadUrls, List<String> errorsList) throws IOException {
            if (httpCodes != null) {
                // real urls processing with fake http connections
                return super.openImageStream(card, downloadUrls, errorsList);
            }
            if (failAll || failFilter.apply(card)) {
                // like a broken url, a blocked network or a non-image result
                incErrorCount();
                failedDownloads.incrementAndGet();
                errorsList.add("test fail of " + card);
                return null;
            }

            onDownload.accept(card);
            return createImageStream(payloadProvider.apply(card));
        }

        @Override
        void loadMissingCardsInBackground() {
            loadMissingCalls.incrementAndGet();
        }

        @Override
        List<CardDownloadData> computeMissingCardsForService(List<CardInfo> allCards, boolean redownloadMode, BooleanSupplier cancelCheck) {
            if (onMissingCardsScan != null) {
                onMissingCardsScan.run();
            }
            return super.computeMissingCardsForService(allCards, redownloadMode, cancelCheck);
        }

        @Override
        XmageURLConnection createConnection(String url) {
            if (httpCodes == null) {
                throw new IllegalStateException("Wrong test usage: http requests are not allowed in fake images stream mode");
            }
            return new XmageURLConnection(url) {
                int responseCode = -1;

                @Override
                public void startConnection() {
                    // no network
                }

                @Override
                public boolean isConnected() {
                    return true;
                }

                @Override
                public void setRequestHeaders(Map<String, String> additionalHeaders) {
                }

                @Override
                public void connect() {
                    httpRequests.add(url);
                    responseCode = httpCodes.apply(url);
                }

                @Override
                public int getResponseCode() {
                    return responseCode;
                }

                @Override
                public String getHeaderField(String name) {
                    return responseCode == HTTP_TOO_MANY_REQUESTS && "Retry-After".equals(name) ? "30" : null;
                }

                @Override
                public String getErrorResponseAsString() {
                    return "";
                }

                @Override
                public InputStream getGoodResponseAsStream() {
                    return createImageStream(VALID_TEST_JPG);
                }
            };
        }

        private InputStream createImageStream(byte[] data) {
            activeDownloads.incrementAndGet();
            return new ByteArrayInputStream(data) {
                boolean started = false;

                @Override
                public synchronized int read(byte[] b, int off, int len) {
                    if (!started) {
                        started = true;
                        sleep(imageDownloadMillis);
                    }
                    return super.read(b, off, len);
                }

                @Override
                public void close() {
                    activeDownloads.decrementAndGet();
                    finishedDownloads.incrementAndGet();
                }
            };
        }
    }

    private static class TestImageSource implements CardImageSource {

        static final String ALTERNATIVE_URL_SUFFIX = "?alternative";

        final boolean useAlternativeUrls; // like scryfall: localized url + default url

        TestImageSource() {
            this(false);
        }

        TestImageSource(boolean useAlternativeUrls) {
            this.useAlternativeUrls = useAlternativeUrls;
        }

        @Override
        public CardImageUrls generateCardUrl(CardDownloadData card) {
            String url = "http://test.local/" + card.getSet() + "/" + card.getCollectorId();
            if (useAlternativeUrls) {
                return new CardImageUrls(url, url + ALTERNATIVE_URL_SUFFIX);
            }
            return new CardImageUrls(url);
        }

        @Override
        public CardImageUrls generateTokenUrl(CardDownloadData card) {
            return new CardImageUrls("http://test.local/tokens/" + card.getSet() + "/" + card.getImageNumber());
        }

        @Override
        public boolean prepareDownloadList(DownloadServiceInfo downloadServiceInfo, List<CardDownloadData> downloadList) {
            return true;
        }

        @Override
        public String getSourceName() {
            return "test source";
        }

        @Override
        public float getAverageSizeKb() {
            return IMAGE_SIZE_BYTES / 1024f;
        }

        @Override
        public boolean isCardSource() {
            return true;
        }

        @Override
        public boolean isTokenSource() {
            return true;
        }

        @Override
        public boolean isCardImageProvided(String setCode, String cardName) {
            return true;
        }

        @Override
        public boolean isTokenImageProvided(String setCode, String cardName, Integer tokenNumber) {
            return true;
        }

        @Override
        public List<String> getSupportedSets() {
            return Arrays.asList(SET_CODES);
        }
    }

    private static List<CardDownloadData> nonTokenCards(List<CardDownloadData> cards) {
        return cards.stream().filter(card -> !card.isToken()).collect(Collectors.toList());
    }

    private static List<String> formatCards(List<CardDownloadData> cards) {
        return cards.stream()
                .map(card -> String.format("%s/%s/%s/second=%s/variousArt=%s",
                        card.getSet(), card.getCollectorId(), card.getName(), card.isSecondSide(), card.getUsesVariousArt()))
                .sorted()
                .collect(Collectors.toList());
    }

    private static class TestCard extends CardImpl {

        TestCard(String name, String setCode, String cardNumber) {
            super(UUID.randomUUID(), new CardSetInfo(name, setCode, cardNumber, Rarity.COMMON), new CardType[]{CardType.ARTIFACT}, "{1}");
        }

        private TestCard(final TestCard card) {
            super(card);
        }

        @Override
        public Card copy() {
            return new TestCard(this);
        }
    }

    private static class TestTransformingCard extends TransformingDoubleFacedCard {

        TestTransformingCard(String frontName, String backName, String setCode, String cardNumber, boolean usesVariousArt) {
            super(UUID.randomUUID(),
                    new CardSetInfo(frontName, setCode, cardNumber, Rarity.RARE, new CardGraphicInfo(null, usesVariousArt)),
                    new CardType[]{CardType.CREATURE}, new SubType[]{}, "{1}",
                    backName,
                    new CardType[]{CardType.CREATURE}, new SubType[]{}, "B");
        }

        private TestTransformingCard(final TestTransformingCard card) {
            super(card);
        }

        @Override
        public TestTransformingCard copy() {
            return new TestTransformingCard(this);
        }
    }

    private static class TestModalCard extends ModalDoubleFacedCard {

        TestModalCard(String frontName, CardType frontType, String frontCost,
                      String backName, CardType backType, String backCost,
                      String setCode, String cardNumber, boolean usesVariousArt) {
            super(UUID.randomUUID(),
                    new CardSetInfo(frontName, setCode, cardNumber, Rarity.RARE, new CardGraphicInfo(null, usesVariousArt)),
                    new CardType[]{frontType}, new SubType[]{}, frontCost,
                    backName,
                    new CardType[]{backType}, new SubType[]{}, backCost);
        }

        private TestModalCard(final TestModalCard card) {
            super(card);
        }

        @Override
        public TestModalCard copy() {
            return new TestModalCard(this);
        }
    }

    private static class TestMeldCard extends MeldCard {

        TestMeldCard(String name, String setCode, String cardNumber, boolean usesVariousArt) {
            super(UUID.randomUUID(),
                    new CardSetInfo(name, setCode, cardNumber, Rarity.MYTHIC, new CardGraphicInfo(null, usesVariousArt)),
                    new CardType[]{CardType.CREATURE}, "");
        }

        private TestMeldCard(final TestMeldCard card) {
            super(card);
        }

        @Override
        public TestMeldCard copy() {
            return new TestMeldCard(this);
        }
    }

    private static class TestMeldFrontCard extends CardImpl {

        TestMeldFrontCard(String name, String setCode, String cardNumber, boolean usesVariousArt, MeldCard meldsToCard) {
            super(UUID.randomUUID(),
                    new CardSetInfo(name, setCode, cardNumber, Rarity.RARE, new CardGraphicInfo(null, usesVariousArt)),
                    new CardType[]{CardType.CREATURE}, "{2}");
            this.meldsToCard = meldsToCard;
        }

        private TestMeldFrontCard(final TestMeldFrontCard card) {
            super(card);
        }

        @Override
        public Card copy() {
            return new TestMeldFrontCard(this);
        }
    }
}