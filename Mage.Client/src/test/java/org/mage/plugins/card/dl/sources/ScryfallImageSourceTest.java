package org.mage.plugins.card.dl.sources;

import mage.MageException;
import mage.client.remote.XmageURLConnection;
import mage.client.util.CardLanguage;
import org.apache.log4j.AppenderSkeleton;
import org.apache.log4j.Logger;
import org.apache.log4j.spi.LoggingEvent;
import org.junit.After;
import org.junit.Assert;
import org.junit.Before;
import org.junit.Test;
import org.mage.plugins.card.dl.DownloadServiceInfo;
import org.mage.plugins.card.images.CardDownloadData;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Supplier;
import java.util.zip.GZIPOutputStream;

/**
 * Unit tests for Scryfall image link detection, HTTP headers, rate-limit handling,
 * back-face JSON parsing, and bulk cache schema validation.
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

    @Test
    public void test_XmageURLConnection_DownloadTextAndBinary_OnHttpErrorBehavior() throws Exception {
        Map<String, Map<String, String>> headers = new LinkedHashMap<>();
        Map<String, String> acceptJson = Collections.singletonMap("Accept", "application/json");
        AtomicInteger errorCalls = new AtomicInteger();

        // 1. 200 OK: returns content, passes headers & gzip flag, does NOT invoke onHttpError
        FakeConnection okTextCon = new FakeConnection("https://api.scryfall.com/test", 200, null, "ok-body", null, headers);
        Assert.assertEquals("ok-body", XmageURLConnection.downloadText(okTextCon, acceptJson, con -> errorCalls.incrementAndGet()));
        Assert.assertEquals("application/json", headers.get("https://api.scryfall.com/test").get("Accept"));
        Assert.assertEquals(0, errorCalls.get());

        FakeConnection okBinCon = new FakeConnection("https://data.scryfall.io/test.gz", 200, null, "", toStream("bin-data"), headers);
        try (InputStream in = XmageURLConnection.downloadBinary(okBinCon, true, Collections.singletonMap("Accept", "*/*"), con -> errorCalls.incrementAndGet())) {
            Assert.assertNotNull(in);
            Assert.assertTrue("downloadAsGZip flag must be forwarded", okBinCon.forceGZip);
        }
        Assert.assertEquals("*/*", headers.get("https://data.scryfall.io/test.gz").get("Accept"));
        Assert.assertEquals(0, errorCalls.get());

        // 2. Non-200 HTTP response (429): returns empty/null and invokes onHttpError with response details
        AtomicReference<String> errorUrl = new AtomicReference<>();
        AtomicReference<String> retryAfter = new AtomicReference<>();
        AtomicInteger errorCode = new AtomicInteger();
        FakeConnection rlTextCon = new FakeConnection("https://api.scryfall.com/bulk", XmageURLConnection.HTTP_TOO_MANY_REQUESTS, "30", "", null, headers);
        Assert.assertEquals("", XmageURLConnection.downloadText(rlTextCon, acceptJson, con -> {
            errorCalls.incrementAndGet();
            errorUrl.set(con.getUrl());
            errorCode.set(con.getResponseCode());
            retryAfter.set(con.getHeaderField("Retry-After"));
        }));
        Assert.assertEquals(1, errorCalls.get());
        Assert.assertEquals("https://api.scryfall.com/bulk", errorUrl.get());
        Assert.assertEquals(XmageURLConnection.HTTP_TOO_MANY_REQUESTS, errorCode.get());
        Assert.assertEquals("30", retryAfter.get());

        // 3. Not connected or IOException during connect: returns empty/null and must NOT invoke onHttpError
        FakeConnection disconnectedCon = new FakeConnection("https://bad.url", 0, null, "", null, headers).withConnected(false);
        Assert.assertEquals("", XmageURLConnection.downloadText(disconnectedCon, acceptJson, con -> errorCalls.incrementAndGet()));
        Assert.assertNull(XmageURLConnection.downloadBinary(disconnectedCon, true, acceptJson, con -> errorCalls.incrementAndGet()));

        FakeConnection ioErrorCon = new FakeConnection("https://io.fail", 0, null, "", null, headers).withConnectError(new IOException("simulated timeout"));
        Assert.assertEquals("", XmageURLConnection.downloadText(ioErrorCon, acceptJson, con -> errorCalls.incrementAndGet()));
        Assert.assertNull(XmageURLConnection.downloadBinary(ioErrorCon, true, acceptJson, con -> errorCalls.incrementAndGet()));
        Assert.assertEquals("onHttpError must not run on disconnected or IOException failures", 1, errorCalls.get());
    }

    @Test
    public void test_GetHttpRequestHeaders_SetsExplicitAcceptForJsonAndImages() {
        for (ScryfallImageSource source : new ScryfallImageSource[]{
                ScryfallImageSource.getInstance(),
                ScryfallImageSourceNormal.getInstance(),
                ScryfallImageSourceSmall.getInstance()
        }) {
            // JSON API endpoints
            Assert.assertEquals("application/json",
                    source.getHttpRequestHeaders("https://api.scryfall.com/bulk-data/all-cards").get("Accept"));
            Assert.assertEquals("application/json",
                    source.getHttpRequestHeaders("https://api.scryfall.com/cards/isd/51/en").get("Accept"));
            Assert.assertEquals("application/json",
                    source.getHttpRequestHeaders("https://api.scryfall.com/cards/sld/1541/en?format=json").get("Accept"));

            // Image redirects, CDN assets, bulk gzip, external tokens, and null guard
            Assert.assertEquals("*/*",
                    source.getHttpRequestHeaders("https://api.scryfall.com/cards/xln/121/ru?format=image&version=display").get("Accept"));
            Assert.assertEquals("*/*",
                    source.getHttpRequestHeaders("https://cards.scryfall.io/display/front/a/b/1.webp").get("Accept"));
            Assert.assertEquals("*/*",
                    source.getHttpRequestHeaders("https://data.scryfall.io/all-cards/all-cards-20261220.jsonl.gz").get("Accept"));
            Assert.assertEquals("*/*",
                    source.getHttpRequestHeaders("https://upload.wikimedia.org/wikipedia/commons/a/ab/test.jpg").get("Accept"));
            Assert.assertEquals("*/*",
                    source.getHttpRequestHeaders(null).get("Accept"));
        }
    }

    @Test
    public void test_PrepareBulkData_BulkInfoRateLimitStopsDownloadAndSendsJsonAccept() {
        List<String> requestedUrls = new ArrayList<>();
        Map<String, Map<String, String>> capturedHeaders = new LinkedHashMap<>();
        ScryfallImageSource source = createFakeHttpSource(url -> {
            requestedUrls.add(url);
            return new FakeConnection(url, XmageURLConnection.HTTP_TOO_MANY_REQUESTS, "30", "", null, capturedHeaders);
        });

        List<String> loggedMessages = new ArrayList<>();
        AppenderSkeleton appender = attachLogCapture(loggedMessages);
        try {
            DummyServiceInfo serviceInfo = new DummyServiceInfo();
            Assert.assertFalse("HTTP 429 on bulk metadata must fail prepareBulkData",
                    source.prepareBulkData(serviceInfo, Collections.emptyList()));
            Assert.assertEquals("must send exactly one request", 1, requestedUrls.size());
            Assert.assertEquals("bulk metadata request must send Accept: application/json",
                    "application/json", capturedHeaders.get(requestedUrls.get(0)).get("Accept"));
            Assert.assertEquals("stopOnRateLimit must receive bulk metadata URL",
                    requestedUrls.get(0), serviceInfo.rateLimitUrl);
            Assert.assertEquals("stopOnRateLimit must receive Retry-After header",
                    "30", serviceInfo.rateLimitRetryAfter);
            Assert.assertTrue("rate-limited bulk info must not log a redundant 'Can't get bulk info' error: " + loggedMessages,
                    loggedMessages.stream().noneMatch(msg -> msg.contains("Can't get bulk info")));
        } finally {
            Logger.getLogger(ScryfallImageSource.class).removeAppender(appender);
        }
    }

    @Test
    public void test_PrepareBulkData_BulkBinaryRateLimitStopsDownloadAndSendsWildcardAccept() {
        String binaryUrl = "https://data.scryfall.io/all-cards/all-cards-20261220.jsonl.gz";
        String bulkInfoJson = "{\"jsonl_download_uri\":\"" + binaryUrl + "\",\"compressed_size\":1024}";
        List<String> requestedUrls = new ArrayList<>();
        Map<String, Map<String, String>> capturedHeaders = new LinkedHashMap<>();

        ScryfallImageSource source = createFakeHttpSource(url -> {
            requestedUrls.add(url);
            if (url.contains("/bulk-data/")) {
                return new FakeConnection(url, 200, null, bulkInfoJson, null, capturedHeaders);
            }
            return new FakeConnection(url, XmageURLConnection.HTTP_TOO_MANY_REQUESTS, "45", "", null, capturedHeaders);
        });

        List<String> loggedMessages = new ArrayList<>();
        AppenderSkeleton appender = attachLogCapture(loggedMessages);
        try {
            DummyServiceInfo serviceInfo = new DummyServiceInfo();
            Assert.assertFalse("HTTP 429 on bulk binary download must fail prepareBulkData",
                    source.prepareBulkData(serviceInfo, Collections.emptyList()));
            Assert.assertEquals("must request bulk info then bulk binary", 2, requestedUrls.size());
            Assert.assertEquals("application/json", capturedHeaders.get(requestedUrls.get(0)).get("Accept"));
            Assert.assertEquals("*/*", capturedHeaders.get(binaryUrl).get("Accept"));
            Assert.assertEquals("stopOnRateLimit must receive bulk binary URL", binaryUrl, serviceInfo.rateLimitUrl);
            Assert.assertEquals("stopOnRateLimit must receive Retry-After header", "45", serviceInfo.rateLimitRetryAfter);
            Assert.assertTrue("rate-limited bulk binary must not log a redundant 'Can't get bulk data' error: " + loggedMessages,
                    loggedMessages.stream().noneMatch(msg -> msg.contains("Can't get bulk data")));
        } finally {
            Logger.getLogger(ScryfallImageSource.class).removeAppender(appender);
        }
    }

    @Test
    public void test_PrepareSecondSideImages_SendsJsonAcceptAndStopsOnRateLimit() throws Exception {
        String backFaceJson = "{"
                + "\"card_faces\":["
                + "{\"image_uris\":{\"display\":\"https://cards.scryfall.io/display/front/51.webp\",\"grid\":\"https://cards.scryfall.io/grid/front/51.webp\",\"thumb\":\"https://cards.scryfall.io/thumb/front/51.webp\"}},"
                + "{\"image_uris\":{\"display\":\"https://cards.scryfall.io/display/back/51.webp\",\"grid\":\"https://cards.scryfall.io/grid/back/51.webp\",\"thumb\":\"https://cards.scryfall.io/thumb/back/51.webp\"}}"
                + "]}";

        // Positive case: 200 OK sends Accept: application/json and prepares back-face URL
        List<String> okUrls = new ArrayList<>();
        Map<String, Map<String, String>> okHeaders = new LinkedHashMap<>();
        ScryfallImageSource okSource = createFakeHttpSource(url -> {
            okUrls.add(url);
            return new FakeConnection(url, 200, null, backFaceJson, toStream(backFaceJson), okHeaders);
        });
        CardDownloadData backCard = new CardDownloadData("Insectile Aberration", "ISD", "51", false, 0);
        backCard.setSecondSide(true);

        DummyServiceInfo okInfo = new DummyServiceInfo();
        Assert.assertTrue("200 back-face lookup must succeed",
                okSource.prepareSecondSideImages(okInfo, Collections.singletonList(backCard)));
        Assert.assertEquals(1, okUrls.size());
        Assert.assertEquals("back-face JSON lookup must send Accept: application/json",
                "application/json", okHeaders.get(okUrls.get(0)).get("Accept"));
        Assert.assertEquals("https://cards.scryfall.io/display/back/51.webp",
                okSource.generateCardUrl(backCard).getBaseUrl());
        Assert.assertNull("no rate limit should be triggered on 200", okInfo.rateLimitUrl);

        // Negative case: HTTP 429 on first localized URL must stop immediately without requesting fallback URL
        List<String> rlUrls = new ArrayList<>();
        Map<String, Map<String, String>> rlHeaders = new LinkedHashMap<>();
        ScryfallImageSource rlSource = createFakeHttpSource(url -> {
            rlUrls.add(url);
            return new FakeConnection(url, XmageURLConnection.HTTP_TOO_MANY_REQUESTS, "30", "", null, rlHeaders);
        });
        rlSource.setCurrentLanguage(CardLanguage.GERMAN);

        DummyServiceInfo rlInfo = new DummyServiceInfo();
        Assert.assertFalse("HTTP 429 on back-face lookup must stop preparation",
                rlSource.prepareSecondSideImages(rlInfo, Collections.singletonList(backCard)));
        Assert.assertEquals("must stop after first 429 without requesting fallback URL", 1, rlUrls.size());
        Assert.assertEquals("application/json", rlHeaders.get(rlUrls.get(0)).get("Accept"));
        Assert.assertEquals(rlUrls.get(0), rlInfo.rateLimitUrl);
        Assert.assertEquals("30", rlInfo.rateLimitRetryAfter);
    }

    @Test
    public void test_PrepareDownloadList_IgnoresPlaceholderAndMissingImagesWithFallback() throws Exception {
        writeBulkLines(
                // #16533: Sakura-Tribe Scout PT is placeholder ("Localized image not available PT"), EN is highres_scan
                "{\"id\":\"sakura-pt\",\"name\":\"Sakura-Tribe Scout\",\"set\":\"sok\",\"collector_number\":\"144\",\"lang\":\"pt\",\"layout\":\"normal\",\"image_status\":\"placeholder\","
                        + "\"image_uris\":{\"thumb\":\"https://cards.scryfall.io/thumb/front/pt-placeholder.webp\",\"grid\":\"https://cards.scryfall.io/grid/front/pt-placeholder.webp\",\"display\":\"https://cards.scryfall.io/display/front/pt-placeholder.webp\"}}",
                "{\"id\":\"sakura-en\",\"name\":\"Sakura-Tribe Scout\",\"set\":\"sok\",\"collector_number\":\"144\",\"lang\":\"en\",\"layout\":\"normal\",\"image_status\":\"highres_scan\","
                        + "\"image_uris\":{\"thumb\":\"https://cards.scryfall.io/thumb/front/en-real.webp\",\"grid\":\"https://cards.scryfall.io/grid/front/en-real.webp\",\"display\":\"https://cards.scryfall.io/display/front/en-real.webp\"}}",
                // PT placeholder, EN missing, JA highres_scan -> must fall back to first available non-English image (JA)
                "{\"id\":\"promo-pt\",\"name\":\"Promo Card\",\"set\":\"war\",\"collector_number\":\"180\",\"lang\":\"pt\",\"layout\":\"normal\",\"image_status\":\"placeholder\","
                        + "\"image_uris\":{\"thumb\":\"https://cards.scryfall.io/thumb/front/promo-pt.webp\",\"grid\":\"https://cards.scryfall.io/grid/front/promo-pt.webp\",\"display\":\"https://cards.scryfall.io/display/front/promo-pt.webp\"}}",
                "{\"id\":\"promo-en\",\"name\":\"Promo Card\",\"set\":\"war\",\"collector_number\":\"180\",\"lang\":\"en\",\"layout\":\"normal\",\"image_status\":\"missing\"}",
                "{\"id\":\"promo-ja\",\"name\":\"Promo Card\",\"set\":\"war\",\"collector_number\":\"180\",\"lang\":\"ja\",\"layout\":\"normal\",\"image_status\":\"highres_scan\","
                        + "\"image_uris\":{\"thumb\":\"https://cards.scryfall.io/thumb/front/promo-ja.webp\",\"grid\":\"https://cards.scryfall.io/grid/front/promo-ja.webp\",\"display\":\"https://cards.scryfall.io/display/front/promo-ja.webp\"}}",
                // PT lowres is a real image (not placeholder) -> must be selected for PT
                "{\"id\":\"lowres-pt\",\"name\":\"Storm Crow\",\"set\":\"all\",\"collector_number\":\"36\",\"lang\":\"pt\",\"layout\":\"normal\",\"image_status\":\"lowres\","
                        + "\"image_uris\":{\"thumb\":\"https://cards.scryfall.io/thumb/front/crow-pt.webp\",\"grid\":\"https://cards.scryfall.io/grid/front/crow-pt.webp\",\"display\":\"https://cards.scryfall.io/display/front/crow-pt.webp\"}}",
                "{\"id\":\"lowres-en\",\"name\":\"Storm Crow\",\"set\":\"all\",\"collector_number\":\"36\",\"lang\":\"en\",\"layout\":\"normal\",\"image_status\":\"highres_scan\","
                        + "\"image_uris\":{\"thumb\":\"https://cards.scryfall.io/thumb/front/crow-en.webp\",\"grid\":\"https://cards.scryfall.io/grid/front/crow-en.webp\",\"display\":\"https://cards.scryfall.io/display/front/crow-en.webp\"}}",
                // Only placeholder version exists (like M3C display commanders) -> must return null instead of downloading placeholder
                "{\"id\":\"omo-en\",\"name\":\"Omo, Queen of Vesuva\",\"set\":\"m3c\",\"collector_number\":\"149\",\"lang\":\"en\",\"layout\":\"normal\",\"image_status\":\"placeholder\","
                        + "\"image_uris\":{\"thumb\":\"https://cards.scryfall.io/thumb/front/omo-placeholder.webp\",\"grid\":\"https://cards.scryfall.io/grid/front/omo-placeholder.webp\",\"display\":\"https://cards.scryfall.io/display/front/omo-placeholder.webp\"}}",
                // Only missing version exists -> must return null instead of slow API fallback
                "{\"id\":\"miss-en\",\"name\":\"Missing Card\",\"set\":\"m3c\",\"collector_number\":\"200\",\"lang\":\"en\",\"layout\":\"normal\",\"image_status\":\"missing\"}"
        );

        ScryfallImageSource source = createFakeHttpSource(url -> {
            throw new AssertionError("No network calls should happen when bulk file is cached: " + url);
        });
        source.setCurrentLanguage(CardLanguage.PORTUGUESE);

        CardDownloadData sakura = new CardDownloadData("Sakura-Tribe Scout", "SOK", "144", false, 0);
        CardDownloadData promo = new CardDownloadData("Promo Card", "WAR", "180", false, 0);
        CardDownloadData crow = new CardDownloadData("Storm Crow", "ALL", "36", false, 0);
        CardDownloadData omo = new CardDownloadData("Omo, Queen of Vesuva", "M3C", "149", false, 0);
        CardDownloadData missing = new CardDownloadData("Missing Card", "M3C", "200", false, 0);
        List<CardDownloadData> cards = Arrays.asList(sakura, promo, crow, omo, missing);

        Assert.assertTrue(source.prepareDownloadList(new DummyServiceInfo(), cards));

        Assert.assertEquals("PT placeholder must be ignored and fall back to EN highres_scan",
                "https://cards.scryfall.io/display/front/en-real.webp",
                source.generateCardUrl(sakura).getBaseUrl());
        Assert.assertEquals("PT placeholder with missing EN must fall back to available JA image",
                "https://cards.scryfall.io/display/front/promo-ja.webp",
                source.generateCardUrl(promo).getBaseUrl());
        Assert.assertEquals("PT lowres image must still be used when localized scan exists",
                "https://cards.scryfall.io/display/front/crow-pt.webp",
                source.generateCardUrl(crow).getBaseUrl());
        Assert.assertNull("card with only placeholder image must be skipped (null URL)",
                source.generateCardUrl(omo));
        Assert.assertNull("card with only missing image status must be skipped (null URL)",
                source.generateCardUrl(missing));
    }

    @Test
    public void test_PrepareSecondSideImages_LocalizedPlaceholderFallsBackToEnglishAndAllPlaceholderReturnsNull() throws Exception {
        String placeholderJson = "{"
                + "\"image_status\":\"placeholder\","
                + "\"card_faces\":["
                + "{\"image_uris\":{\"display\":\"https://cards.scryfall.io/display/front/placeholder.webp\"}},"
                + "{\"image_uris\":{\"display\":\"https://cards.scryfall.io/display/back/placeholder.webp\"}}"
                + "]}";
        String realEnglishJson = "{"
                + "\"image_status\":\"highres_scan\","
                + "\"card_faces\":["
                + "{\"image_uris\":{\"display\":\"https://cards.scryfall.io/display/front/51-en.webp\"}},"
                + "{\"image_uris\":{\"display\":\"https://cards.scryfall.io/display/back/51-en.webp\"}}"
                + "]}";

        CardDownloadData backCard = new CardDownloadData("Insectile Aberration", "ISD", "51", false, 0);
        backCard.setSecondSide(true);

        // Case 1: PT returns placeholder, fallback English URL returns highres_scan
        List<String> fallbackUrls = new ArrayList<>();
        Map<String, Map<String, String>> headers = new LinkedHashMap<>();
        ScryfallImageSource fallbackSource = createFakeHttpSource(url -> {
            fallbackUrls.add(url);
            String body = url.endsWith("/pt") ? placeholderJson : realEnglishJson;
            return new FakeConnection(url, 200, null, body, toStream(body), headers);
        });
        fallbackSource.setCurrentLanguage(CardLanguage.PORTUGUESE);

        DummyServiceInfo fallbackInfo = new DummyServiceInfo();
        Assert.assertTrue(fallbackSource.prepareSecondSideImages(fallbackInfo, Collections.singletonList(backCard)));
        Assert.assertEquals("must try localized URL then fall back to default URL", 2, fallbackUrls.size());
        Assert.assertEquals("https://cards.scryfall.io/display/back/51-en.webp",
                fallbackSource.generateCardUrl(backCard).getBaseUrl());
        Assert.assertEquals("fallback must not count as download error", 0, fallbackInfo.errorCount);

        // Case 2: Both localized and default URLs return placeholder -> skip image cleanly (null URL, 0 errors)
        List<String> allPlaceholderUrls = new ArrayList<>();
        ScryfallImageSource allPlaceholderSource = createFakeHttpSource(url -> {
            allPlaceholderUrls.add(url);
            return new FakeConnection(url, 200, null, placeholderJson, toStream(placeholderJson), headers);
        });
        allPlaceholderSource.setCurrentLanguage(CardLanguage.PORTUGUESE);

        DummyServiceInfo allPlaceholderInfo = new DummyServiceInfo();
        Assert.assertTrue(allPlaceholderSource.prepareSecondSideImages(allPlaceholderInfo, Collections.singletonList(backCard)));
        Assert.assertEquals("must check both localized and default URLs before marking unavailable", 2, allPlaceholderUrls.size());
        Assert.assertNull("card whose back face is placeholder in all languages must return null URL",
                allPlaceholderSource.generateCardUrl(backCard));
        Assert.assertEquals("unavailable placeholder image must not increment error count", 0, allPlaceholderInfo.errorCount);
    }

    @Test
    public void test_PrepareDownloadList_UsesScryfallLanguageAliasesForJapaneseAndChinese() throws Exception {
        // Put EN first (same order as real Scryfall bulk data) so loadBulkDataFile's language filter is exercised too
        writeBulkLines(
                "{\"id\":\"bears-en\",\"name\":\"Grizzly Bears\",\"set\":\"10e\",\"collector_number\":\"268\",\"lang\":\"en\",\"layout\":\"normal\",\"image_status\":\"highres_scan\","
                        + "\"image_uris\":{\"thumb\":\"https://cards.scryfall.io/thumb/front/en.webp\",\"grid\":\"https://cards.scryfall.io/grid/front/en.webp\",\"display\":\"https://cards.scryfall.io/display/front/en.webp\"}}",
                "{\"id\":\"bears-ja\",\"name\":\"Grizzly Bears\",\"set\":\"10e\",\"collector_number\":\"268\",\"lang\":\"ja\",\"layout\":\"normal\",\"image_status\":\"highres_scan\","
                        + "\"image_uris\":{\"thumb\":\"https://cards.scryfall.io/thumb/front/ja.webp\",\"grid\":\"https://cards.scryfall.io/grid/front/ja.webp\",\"display\":\"https://cards.scryfall.io/display/front/ja.webp\"}}",
                "{\"id\":\"bears-zhs\",\"name\":\"Grizzly Bears\",\"set\":\"10e\",\"collector_number\":\"268\",\"lang\":\"zhs\",\"layout\":\"normal\",\"image_status\":\"highres_scan\","
                        + "\"image_uris\":{\"thumb\":\"https://cards.scryfall.io/thumb/front/zhs.webp\",\"grid\":\"https://cards.scryfall.io/grid/front/zhs.webp\",\"display\":\"https://cards.scryfall.io/display/front/zhs.webp\"}}",
                "{\"id\":\"bears-zht\",\"name\":\"Grizzly Bears\",\"set\":\"10e\",\"collector_number\":\"268\",\"lang\":\"zht\",\"layout\":\"normal\",\"image_status\":\"highres_scan\","
                        + "\"image_uris\":{\"thumb\":\"https://cards.scryfall.io/thumb/front/zht.webp\",\"grid\":\"https://cards.scryfall.io/grid/front/zht.webp\",\"display\":\"https://cards.scryfall.io/display/front/zht.webp\"}}",
                // EN-only card to verify fallback still works when JA is absent
                "{\"id\":\"en-only\",\"name\":\"Lightning Bolt\",\"set\":\"lea\",\"collector_number\":\"161\",\"lang\":\"en\",\"layout\":\"normal\",\"image_status\":\"highres_scan\","
                        + "\"image_uris\":{\"thumb\":\"https://cards.scryfall.io/thumb/front/bolt-en.webp\",\"grid\":\"https://cards.scryfall.io/grid/front/bolt-en.webp\",\"display\":\"https://cards.scryfall.io/display/front/bolt-en.webp\"}}"
        );

        CardDownloadData bears = new CardDownloadData("Grizzly Bears", "10E", "268", false, 0);
        CardDownloadData bolt = new CardDownloadData("Lightning Bolt", "LEA", "161", false, 0);
        List<CardDownloadData> cards = Arrays.asList(bears, bolt);

        Map<CardLanguage, String> expectedByLang = new LinkedHashMap<>();
        expectedByLang.put(CardLanguage.JAPANESE, "https://cards.scryfall.io/display/front/ja.webp");
        expectedByLang.put(CardLanguage.CHINES_SIMPLE, "https://cards.scryfall.io/display/front/zhs.webp");
        expectedByLang.put(CardLanguage.CHINES_TRADITION, "https://cards.scryfall.io/display/front/zht.webp");

        for (Map.Entry<CardLanguage, String> entry : expectedByLang.entrySet()) {
            ScryfallImageSource.getInstance().onFinished();
            ScryfallImageSource source = createFakeHttpSource(url -> {
                throw new AssertionError("No network calls expected for cached bulk file: " + url);
            });
            source.setCurrentLanguage(entry.getKey());
            Assert.assertTrue(source.prepareDownloadList(new DummyServiceInfo(), cards));
            Assert.assertEquals("bulk lookup must map " + entry.getKey() + " to Scryfall language alias",
                    entry.getValue(), source.generateCardUrl(bears).getBaseUrl());
            Assert.assertEquals("missing localized image must still fall back to English",
                    "https://cards.scryfall.io/display/front/bolt-en.webp",
                    source.generateCardUrl(bolt).getBaseUrl());
        }
    }

    private static AppenderSkeleton attachLogCapture(List<String> target) {
        AppenderSkeleton appender = new AppenderSkeleton() {
            @Override
            protected void append(LoggingEvent event) {
                target.add(String.valueOf(event.getMessage()));
            }

            @Override
            public void close() {
            }

            @Override
            public boolean requiresLayout() {
                return false;
            }
        };
        Logger.getLogger(ScryfallImageSource.class).addAppender(appender);
        return appender;
    }

    private ScryfallImageSource createFakeHttpSource(Function<String, XmageURLConnection> connectionFactory) {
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
            XmageURLConnection createConnection(String url) {
                return connectionFactory.apply(url);
            }
        };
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
            String downloadBulkInfoJson(Consumer<XmageURLConnection> onHttpError) {
                return infoSupplier.get();
            }

            @Override
            InputStream downloadBulkBinary(String url, Consumer<XmageURLConnection> onHttpError) {
                return binaryProvider.apply(url);
            }
        };
    }

    private static class FakeConnection extends XmageURLConnection {
        private final String requestUrl;
        private final int statusCode;
        private final String retryAfter;
        private final String textBody;
        private final InputStream streamBody;
        private final Map<String, Map<String, String>> capturedHeaders;
        private boolean connected = true;
        private IOException connectError = null;
        private boolean forceGZip = false;

        FakeConnection(String url, int statusCode, String retryAfter, String textBody, InputStream streamBody,
                       Map<String, Map<String, String>> capturedHeaders) {
            super(url);
            this.requestUrl = url;
            this.statusCode = statusCode;
            this.retryAfter = retryAfter;
            this.textBody = textBody;
            this.streamBody = streamBody;
            this.capturedHeaders = capturedHeaders;
        }

        FakeConnection withConnected(boolean connected) {
            this.connected = connected;
            return this;
        }

        FakeConnection withConnectError(IOException connectError) {
            this.connectError = connectError;
            return this;
        }

        @Override
        public void setForceGZipEncoding(boolean enable) {
            this.forceGZip = enable;
        }

        @Override
        public void startConnection() {
            // no network
        }

        @Override
        public boolean isConnected() {
            return connected;
        }

        @Override
        public void setRequestHeaders(Map<String, String> additionalHeaders) {
            capturedHeaders.put(requestUrl, new LinkedHashMap<>(additionalHeaders));
        }

        @Override
        public void connect() throws IOException {
            if (connectError != null) {
                throw connectError;
            }
        }

        @Override
        public int getResponseCode() {
            return statusCode;
        }

        @Override
        public String getHeaderField(String name) {
            return "Retry-After".equalsIgnoreCase(name) ? retryAfter : null;
        }

        @Override
        public String getGoodResponseAsString() {
            return textBody;
        }

        @Override
        public InputStream getGoodResponseAsStream() {
            return streamBody;
        }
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
        private String rateLimitUrl;
        private String rateLimitRetryAfter;
        private int errorCount;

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
            this.errorCount++;
        }

        @Override
        public void stopOnRateLimit(String url, String retryAfter) {
            this.rateLimitUrl = url;
            this.rateLimitRetryAfter = retryAfter;
        }

        @Override
        public Object getSync() {
            return sync;
        }
    }
}
