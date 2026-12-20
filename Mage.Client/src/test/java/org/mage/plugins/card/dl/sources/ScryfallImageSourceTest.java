package org.mage.plugins.card.dl.sources;

import mage.MageException;
import org.junit.After;
import org.junit.Assert;
import org.junit.Before;
import org.junit.Test;
import org.mage.plugins.card.dl.DownloadServiceInfo;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Collections;
import java.util.Comparator;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Function;
import java.util.function.Supplier;
import java.util.zip.GZIPOutputStream;

/**
 * Unit tests for Scryfall image link detection, back-face JSON parsing, and bulk cache schema validation.
 *
 * @author JayDi85
 */
public class ScryfallImageSourceTest {

    private Path tempDir;

    @Before
    public void setUp() throws Exception {
        tempDir = Files.createTempDirectory("xmage-scryfall-source-test");
        ScryfallImageSource.getInstance().onFinished();
        ScryfallImageSource.resetIncompatibleBulkDownloadUriForTests();
    }

    @After
    public void tearDown() throws Exception {
        ScryfallImageSource.getInstance().onFinished();
        ScryfallImageSource.resetIncompatibleBulkDownloadUriForTests();
        if (tempDir != null && Files.exists(tempDir)) {
            Files.walk(tempDir)
                    .sorted(Comparator.reverseOrder())
                    .forEach(p -> p.toFile().delete());
        }
    }

    @Test
    public void test_IsApiLink_DistinguishesApiPrefixesFromDirectImageUrls() {
        // API prefix links that need localized language + ?format=image appended
        Assert.assertTrue(ScryfallImageSupportCards.isApiLink("https://api.scryfall.com/cards/soi/265\u2020a/"));
        Assert.assertTrue(ScryfallImageSupportCards.isApiLink("https://api.scryfall.com/cards/plst/EMA-203/"));

        // Direct image links and already-formatted ?format=image links must NOT be treated as API prefixes
        Assert.assertFalse(ScryfallImageSupportCards.isApiLink(null));
        Assert.assertFalse(ScryfallImageSupportCards.isApiLink("https://api.scryfall.com/cards/rex/26/en?format=image&face=back"));
        Assert.assertFalse(ScryfallImageSupportCards.isApiLink("https://api.scryfall.com/cards/ltr/0/qya?format=image"));
        Assert.assertFalse(ScryfallImageSupportCards.isApiLink("https://cards.scryfall.io/display/front/a/b/abc.webp"));
        Assert.assertFalse(ScryfallImageSupportCards.isApiLink("https://cards.scryfall.io/display/front/a/b/abc.webp?1790002213"));
        Assert.assertFalse(ScryfallImageSupportCards.isApiLink("https://cards.scryfall.io/large/front/a/b/abc.jpg?1790002213#frag"));
        Assert.assertFalse(ScryfallImageSupportCards.isApiLink("https://cards.scryfall.io/large/front/a/b/abc.JPEG?v=2"));
        Assert.assertFalse(ScryfallImageSupportCards.isApiLink("https://example.com/images/card.PNG?cache=1"));
    }

    @Test
    public void test_ParseFaceImageUrl_UsesSourceQuality() throws Exception {
        String json = "{"
                + "\"card_faces\":["
                + "{\"image_uris\":{\"display\":\"https://cards.scryfall.io/display/front/1.webp\",\"grid\":\"https://cards.scryfall.io/grid/front/1.webp\",\"thumb\":\"https://cards.scryfall.io/thumb/front/1.webp\"}},"
                + "{\"image_uris\":{\"display\":\"https://cards.scryfall.io/display/back/2.webp\",\"grid\":\"https://cards.scryfall.io/grid/back/2.webp\",\"thumb\":\"https://cards.scryfall.io/thumb/back/2.webp\"}}"
                + "]}";

        Assert.assertEquals(
                "https://cards.scryfall.io/display/back/2.webp",
                ScryfallImageSource.getInstance().parseFaceImageUrl(toStream(json), 1, "https://api.scryfall.com/cards/test/1")
        );
        Assert.assertEquals(
                "https://cards.scryfall.io/grid/back/2.webp",
                ScryfallImageSourceNormal.getInstance().parseFaceImageUrl(toStream(json), 1, "https://api.scryfall.com/cards/test/1")
        );
        Assert.assertEquals(
                "https://cards.scryfall.io/thumb/back/2.webp",
                ScryfallImageSourceSmall.getInstance().parseFaceImageUrl(toStream(json), 1, "https://api.scryfall.com/cards/test/1")
        );
    }

    @Test
    public void test_ParseFaceImageUrl_MissingOrEmptyQualityThrows() {
        String legacyOnlyJson = "{"
                + "\"card_faces\":["
                + "{\"image_uris\":{\"large\":\"https://cards.scryfall.io/large/front/1.jpg\"}},"
                + "{\"image_uris\":{\"large\":\"https://cards.scryfall.io/large/back/2.jpg\",\"display\":\"\"}}"
                + "]}";

        for (ScryfallImageSource source : new ScryfallImageSource[]{
                ScryfallImageSource.getInstance(),
                ScryfallImageSourceNormal.getInstance(),
                ScryfallImageSourceSmall.getInstance()
        }) {
            try {
                source.parseFaceImageUrl(toStream(legacyOnlyJson), 1, "https://api.scryfall.com/cards/test/1");
                Assert.fail("Expected MageException when quality '" + source.getImageQuality() + "' is missing or empty");
            } catch (MageException e) {
                Assert.assertTrue("Exception message must mention missing quality: " + e.getMessage(),
                        e.getMessage().contains(source.getImageQuality()));
            }
        }
    }

    @Test
    public void test_LoadBulkDataFile_ValidWebpSchemaLoadsAndKeepsCache() throws Exception {
        Path bulkFile = writeBulkLines(
                "{\"id\":\"id-1\",\"name\":\"Grizzly Bears\",\"set\":\"10e\",\"collector_number\":\"268\",\"lang\":\"en\",\"layout\":\"normal\","
                        + "\"image_uris\":{\"thumb\":\"https://cards.scryfall.io/thumb/front/1.webp\",\"grid\":\"https://cards.scryfall.io/grid/front/1.webp\",\"display\":\"https://cards.scryfall.io/display/front/1.webp\"}}"
        );

        Assert.assertEquals("valid WebP bulk schema must load",
                ScryfallImageSource.BulkLoadResult.LOADED,
                ScryfallImageSource.getInstance().loadBulkDataFile(new DummyServiceInfo(), bulkFile));
        Assert.assertTrue("valid bulk file must remain cached on disk", Files.exists(bulkFile));
    }

    @Test
    public void test_LoadBulkDataFile_DoubleFacedCardsOnlyValidSchemaAccepted() throws Exception {
        Path bulkFile = writeBulkLines(
                "{\"id\":\"id-dfc\",\"name\":\"Delver of Secrets // Insectile Aberration\",\"set\":\"isd\",\"collector_number\":\"51\",\"lang\":\"en\",\"layout\":\"transform\","
                        + "\"card_faces\":["
                        + "{\"name\":\"Delver of Secrets\",\"image_uris\":{\"thumb\":\"https://cards.scryfall.io/thumb/front/51.webp\",\"grid\":\"https://cards.scryfall.io/grid/front/51.webp\",\"display\":\"https://cards.scryfall.io/display/front/51.webp\"}},"
                        + "{\"name\":\"Insectile Aberration\",\"image_uris\":{\"thumb\":\"https://cards.scryfall.io/thumb/back/51.webp\",\"grid\":\"https://cards.scryfall.io/grid/back/51.webp\",\"display\":\"https://cards.scryfall.io/display/back/51.webp\"}}"
                        + "]}"
        );

        Assert.assertEquals("valid DFC-only WebP bulk schema must load",
                ScryfallImageSource.BulkLoadResult.LOADED,
                ScryfallImageSource.getInstance().loadBulkDataFile(new DummyServiceInfo(), bulkFile));
        Assert.assertTrue("valid DFC bulk file must remain cached on disk", Files.exists(bulkFile));
    }

    @Test
    public void test_LoadBulkDataFile_LegacyJpgOnlySchemaRejectedAndDeleted() throws Exception {
        Path bulkFile = writeBulkLines(
                "{\"id\":\"id-old-1\",\"name\":\"Grizzly Bears\",\"set\":\"10e\",\"collector_number\":\"268\",\"lang\":\"en\",\"layout\":\"normal\","
                        + "\"image_uris\":{\"small\":\"https://cards.scryfall.io/small/front/1.jpg\",\"normal\":\"https://cards.scryfall.io/normal/front/1.jpg\",\"large\":\"https://cards.scryfall.io/large/front/1.jpg\"}}"
        );

        Assert.assertEquals("legacy JPG-only bulk schema must be rejected so fresh bulk data downloads",
                ScryfallImageSource.BulkLoadResult.INCOMPATIBLE_SCHEMA,
                ScryfallImageSource.getInstance().loadBulkDataFile(new DummyServiceInfo(), bulkFile));
        Assert.assertFalse("incompatible legacy bulk file must be removed", Files.exists(bulkFile));
        Assert.assertEquals("in-memory bulk database must stay empty after rejection",
                ScryfallImageSource.BulkLoadResult.MISSING_OR_OUTDATED,
                ScryfallImageSource.getInstance().loadBulkDataFile(new DummyServiceInfo(), bulkFile));
    }

    @Test
    public void test_LoadBulkDataFile_LegacySchemaFailsFastBeforeReadingWholeFile() throws Exception {
        String[] lines = new String[105];
        for (int i = 0; i < 100; i++) {
            lines[i] = "{\"id\":\"old-" + i + "\",\"name\":\"Card " + i + "\",\"set\":\"10e\",\"collector_number\":\"" + (i + 1) + "\",\"lang\":\"en\",\"layout\":\"normal\","
                    + "\"image_uris\":{\"small\":\"https://cards.scryfall.io/small/front/" + i + ".jpg\",\"normal\":\"https://cards.scryfall.io/normal/front/" + i + ".jpg\",\"large\":\"https://cards.scryfall.io/large/front/" + i + ".jpg\"}}";
        }
        // valid WebP cards placed AFTER the 100-card sample window must never be reached if fail-fast triggers
        for (int i = 100; i < 105; i++) {
            lines[i] = "{\"id\":\"new-" + i + "\",\"name\":\"Card " + i + "\",\"set\":\"10e\",\"collector_number\":\"" + (i + 1) + "\",\"lang\":\"en\",\"layout\":\"normal\","
                    + "\"image_uris\":{\"thumb\":\"https://cards.scryfall.io/thumb/front/" + i + ".webp\",\"grid\":\"https://cards.scryfall.io/grid/front/" + i + ".webp\",\"display\":\"https://cards.scryfall.io/display/front/" + i + ".webp\"}}";
        }
        Path bulkFile = writeBulkLines(lines);

        Assert.assertEquals("legacy bulk file must fail fast once 100 image-bearing cards lack thumb/grid/display",
                ScryfallImageSource.BulkLoadResult.INCOMPATIBLE_SCHEMA,
                ScryfallImageSource.getInstance().loadBulkDataFile(new DummyServiceInfo(), bulkFile));
        Assert.assertFalse("incompatible bulk file must be removed after stream closes", Files.exists(bulkFile));
    }

    @Test
    public void test_PrepareBulkData_ReplacesLegacyLocalCacheWithFreshWebpBulk() throws Exception {
        String legacyCard = "{\"id\":\"old-1\",\"name\":\"Grizzly Bears\",\"set\":\"10e\",\"collector_number\":\"268\",\"lang\":\"en\",\"layout\":\"normal\","
                + "\"image_uris\":{\"small\":\"https://cards.scryfall.io/small/front/1.jpg\",\"normal\":\"https://cards.scryfall.io/normal/front/1.jpg\",\"large\":\"https://cards.scryfall.io/large/front/1.jpg\"}}";
        String validWebpCard = "{\"id\":\"new-1\",\"name\":\"Grizzly Bears\",\"set\":\"10e\",\"collector_number\":\"268\",\"lang\":\"en\",\"layout\":\"normal\","
                + "\"image_uris\":{\"thumb\":\"https://cards.scryfall.io/thumb/front/1.webp\",\"grid\":\"https://cards.scryfall.io/grid/front/1.webp\",\"display\":\"https://cards.scryfall.io/display/front/1.webp\"}}";

        Path bulkFile = writeBulkLines(legacyCard);
        byte[] gzPayload = gzip(validWebpCard);
        AtomicInteger binaryDownloads = new AtomicInteger();
        ScryfallImageSource source = createStubBulkSource(
                () -> "{\"jsonl_download_uri\":\"https://data.scryfall.io/all-cards-good.jsonl.gz\",\"compressed_size\":" + gzPayload.length + "}",
                url -> {
                    binaryDownloads.incrementAndGet();
                    return new ByteArrayInputStream(gzPayload);
                }
        );

        DummyServiceInfo serviceInfo = new DummyServiceInfo();
        Assert.assertTrue("legacy local cache must be replaced by valid freshly downloaded bulk file",
                source.prepareBulkData(serviceInfo, Collections.emptyList()));
        Assert.assertEquals("bulk file must be downloaded exactly once", 1, binaryDownloads.get());
        Assert.assertTrue("freshly downloaded valid bulk file must remain cached on disk", Files.exists(bulkFile));
        Assert.assertNull("no global error message should be set on successful replacement", serviceInfo.lastGlobalMessage);
    }

    @Test
    public void test_PrepareBulkData_IncompatibleServerBulkStopsAndSkipsRepeatedDownloadUntilUriChanges() throws Exception {
        String legacyCard = "{\"id\":\"old-1\",\"name\":\"Grizzly Bears\",\"set\":\"10e\",\"collector_number\":\"268\",\"lang\":\"en\",\"layout\":\"normal\","
                + "\"image_uris\":{\"small\":\"https://cards.scryfall.io/small/front/1.jpg\",\"normal\":\"https://cards.scryfall.io/normal/front/1.jpg\",\"large\":\"https://cards.scryfall.io/large/front/1.jpg\"}}";
        String validWebpCard = "{\"id\":\"new-1\",\"name\":\"Grizzly Bears\",\"set\":\"10e\",\"collector_number\":\"268\",\"lang\":\"en\",\"layout\":\"normal\","
                + "\"image_uris\":{\"thumb\":\"https://cards.scryfall.io/thumb/front/1.webp\",\"grid\":\"https://cards.scryfall.io/grid/front/1.webp\",\"display\":\"https://cards.scryfall.io/display/front/1.webp\"}}";

        byte[] badGz = gzip(legacyCard);
        byte[] goodGz = gzip(validWebpCard);
        AtomicReference<String> currentUri = new AtomicReference<>("https://data.scryfall.io/all-cards-bad-1.jsonl.gz");
        AtomicReference<byte[]> currentPayload = new AtomicReference<>(badGz);
        AtomicInteger binaryDownloads = new AtomicInteger();

        ScryfallImageSource source = createStubBulkSource(
                () -> "{\"jsonl_download_uri\":\"" + currentUri.get() + "\",\"compressed_size\":" + currentPayload.get().length + "}",
                url -> {
                    binaryDownloads.incrementAndGet();
                    return new ByteArrayInputStream(currentPayload.get());
                }
        );

        // First run: downloads once, rejects incompatible schema, deletes file, and informs user
        DummyServiceInfo firstRun = new DummyServiceInfo();
        Assert.assertFalse("incompatible server bulk must fail prepareBulkData",
                source.prepareBulkData(firstRun, Collections.emptyList()));
        Assert.assertEquals("first run must download the bulk file once", 1, binaryDownloads.get());
        Assert.assertFalse("incompatible freshly downloaded bulk file must be removed",
                Files.exists(tempDir.resolve("scryfall_bulk_cards.jsonl")));
        Assert.assertNotNull("user must see a clear error message in UI", firstRun.lastGlobalMessage);
        Assert.assertTrue("error message must explain incompatible bulk data format: " + firstRun.lastGlobalMessage,
                firstRun.lastGlobalMessage.contains("Scryfall bulk data format"));

        // Second run with the SAME rejected URI: must skip re-downloading ~300 MB and still report the error
        DummyServiceInfo secondRun = new DummyServiceInfo();
        Assert.assertFalse("repeated run on same rejected URI must fail fast",
                source.prepareBulkData(secondRun, Collections.emptyList()));
        Assert.assertEquals("same rejected URI must NOT be downloaded again", 1, binaryDownloads.get());
        Assert.assertNotNull("repeated run must still inform user in UI", secondRun.lastGlobalMessage);

        // Third run after Scryfall publishes a NEW URI with valid WebP schema: must download and succeed
        currentUri.set("https://data.scryfall.io/all-cards-good-2.jsonl.gz");
        currentPayload.set(goodGz);
        DummyServiceInfo thirdRun = new DummyServiceInfo();
        Assert.assertTrue("new bulk URI with valid WebP schema must be downloaded and accepted",
                source.prepareBulkData(thirdRun, Collections.emptyList()));
        Assert.assertEquals("new URI must trigger exactly one download", 2, binaryDownloads.get());
        Assert.assertTrue("valid bulk file must remain cached on disk",
                Files.exists(tempDir.resolve("scryfall_bulk_cards.jsonl")));
        Assert.assertNull("successful run must not emit a global error message", thirdRun.lastGlobalMessage);
    }

    private ScryfallImageSource createStubBulkSource(Supplier<String> infoSupplier,
                                                     Function<String, InputStream> binaryProvider) {
        return new ScryfallImageSource() {
            @Override
            String getBulkTempFileName() {
                return tempDir.resolve("scryfall_bulk_cards.jsonl.gz").toString();
            }

            @Override
            String getBulkStaticFileName() {
                return tempDir.resolve("scryfall_bulk_cards.jsonl").toString();
            }

            @Override
            String downloadBulkInfoJson() {
                return infoSupplier.get();
            }

            @Override
            InputStream downloadBulkBinary(String url) {
                return binaryProvider.apply(url);
            }
        };
    }

    private static byte[] gzip(String content) throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        try (GZIPOutputStream gz = new GZIPOutputStream(out)) {
            gz.write(content.getBytes(StandardCharsets.UTF_8));
        }
        return out.toByteArray();
    }

    private Path writeBulkLines(String... lines) throws IOException {
        Path bulkFile = tempDir.resolve("scryfall_bulk_cards.jsonl");
        Files.write(bulkFile, String.join("\n", lines).getBytes(StandardCharsets.UTF_8));
        return bulkFile;
    }

    private static InputStream toStream(String content) {
        return new ByteArrayInputStream(content.getBytes(StandardCharsets.UTF_8));
    }

    private static class DummyServiceInfo implements DownloadServiceInfo {
        private final Object sync = new Object();
        private String lastGlobalMessage;

        @Override
        public boolean isNeedCancel() {
            return false;
        }

        @Override
        public void updateGlobalMessage(String text) {
            this.lastGlobalMessage = text;
        }

        @Override
        public void updateProgressMessage(String text) {
        }

        @Override
        public void updateProgressMessage(String text, int progressCurrent, int progressNeed) {
        }

        @Override
        public void incErrorCount() {
        }

        @Override
        public void stopOnRateLimit(String url, String retryAfter) {
        }

        @Override
        public Object getSync() {
            return sync;
        }
    }
}
