package org.mage.plugins.card.dl.sources;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import mage.MageException;
import mage.client.remote.XmageURLConnection;
import mage.client.util.CardLanguage;
import mage.util.JsonUtil;
import org.apache.log4j.Logger;
import org.mage.plugins.card.dl.DownloadServiceInfo;
import org.mage.plugins.card.images.CardDownloadData;
import org.mage.plugins.card.utils.CardImageUtils;

import java.io.*;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.*;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.locks.ReentrantLock;
import java.util.function.Consumer;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.zip.GZIPInputStream;

import static org.mage.plugins.card.utils.CardImageUtils.getImagesDir;

/**
 * Download: scryfall API support to download images and other data
 *
 * @author JayDi85
 */
public class ScryfallImageSource implements CardImageSource {

    private static final ScryfallImageSource instance = new ScryfallImageSource();

    private static final Logger logger = Logger.getLogger(ScryfallImageSource.class);

    private final Map<CardLanguage, String> languageAliases;
    private CardLanguage currentLanguage = CardLanguage.ENGLISH; // working language
    private final Map<CardDownloadData, String> preparedUrls = new HashMap<>();
    private final Set<CardDownloadData> unavailableCards = new HashSet<>();

    private static final ReentrantLock waitBeforeRequestLock = new ReentrantLock();
    private static final int DOWNLOAD_TIMEOUT_MS = 300;

    // bulk images optimization, how it works
    // - scryfall limit all calls to API endpoints, but allow direct calls to CDN (scryfall.io) without limitation
    // - so download and prepare whole scryfall database
    // - for each downloading card try to find it in bulk database and use direct link from it
    // - only card images supported (without tokens, emblems, etc)
    private static final boolean SCRYFALL_BULK_FILES_ENABLED = true; // use bulk data to find direct links instead API calls
    private static final long SCRYFALL_BULK_FILES_OUTDATE_IN_MILLIS = 7 * 24 * 3600 * 1000; // after 1 week need to download again
    private static final int SCRYFALL_BULK_SCHEMA_SAMPLE_LIMIT = 100; // fail fast if first N image-bearing cards lack thumb/grid/display
    private static final String BULK_SCHEMA_INCOMPATIBLE_MESSAGE =
            "Scryfall bulk data format is not supported by this XMage version. Please check logs or update XMage.";
    private static volatile String incompatibleBulkDownloadUri = null;
    private static final String SCRYFALL_BULK_FILES_DATABASE_SOURCE_API = "https://api.scryfall.com/bulk-data/all-cards"; // 300 MB in zip
    private static final boolean SCRYFALL_BULK_FILES_DEBUG_READ_ONLY_MODE = false; // default: false - for faster debug only, ignore write operations
    // run app with -Dxmage.scryfallEnableBulkData=false to disable bulk data (e.g. for testing api links generation)
    private static final String SCRYFALL_BULK_FILES_PROPERTY = "xmage.scryfallEnableBulkData";

    private static final List<ScryfallApiCard> bulkCardsDatabaseAll = new ArrayList<>(); // 100MB memory footprint, cleaning on download stop
    private static final Map<String, ScryfallApiCard> bulkCardsDatabaseDefault = new HashMap<>(); // card/set/number
    private static final Set<String> bulkCardsUnavailableKeys = new HashSet<>(); // card/set/number seen only with placeholder/missing status
    private static final Set<String> bulkTokensUnavailableKeys = new HashSet<>(); // set/number seen only with placeholder/missing status

    // api image link, e.g. https://api.scryfall.com/cards/tvow/21/en?format=image&face=back
    // (used by tokens, bulk data has the same cards, so it can be replaced by direct link without api calls)
    private static final Pattern API_IMAGE_LINK_PATTERN = Pattern.compile(
            "^https://api\\.scryfall\\.com/cards/([^/?]+)/([^/?]+)(?:/([^/?]*))?\\?format=image(?:&face=(front|back))?$");

    public static ScryfallImageSource getInstance() {
        return instance;
    }

    ScryfallImageSource() {
        // LANGUAGES
        // https://scryfall.com/docs/api/languages
        languageAliases = new HashMap<>();
        languageAliases.put(CardLanguage.ENGLISH, "en");
        languageAliases.put(CardLanguage.SPANISH, "es");
        languageAliases.put(CardLanguage.FRENCH, "fr");
        languageAliases.put(CardLanguage.GERMAN, "de");
        languageAliases.put(CardLanguage.ITALIAN, "it");
        languageAliases.put(CardLanguage.PORTUGUESE, "pt");
        languageAliases.put(CardLanguage.JAPANESE, "ja");
        languageAliases.put(CardLanguage.KOREAN, "ko");
        languageAliases.put(CardLanguage.RUSSIAN, "ru");
        languageAliases.put(CardLanguage.CHINES_SIMPLE, "zhs");
        languageAliases.put(CardLanguage.CHINES_TRADITION, "zht");
    }

    private CardImageUrls innerGenerateURL(CardDownloadData card, boolean isToken) {
        if (unavailableCards.contains(card)) {
            return null;
        }

        String prepared = preparedUrls.getOrDefault(card, null);
        if (prepared != null) {
            return new CardImageUrls(applyImageQuality(prepared));
        }

        String localizedCode = getScryfallLanguageCode();
        // loc example: https://api.scryfall.com/cards/xln/121/ru?format=image

        // WARNING, some cards haven't direct images and uses random GUID:
        // As example: Raging Ravine - https://scryfall.com/card/uma/249/raging-ravine
        // https://img.scryfall.com/cards/large/front/5/4/54f41726-e0bb-4154-a2db-4b68b50f5032.jpg
        String baseUrl = null;
        String alternativeUrl = null;

        // TOKENS TRY

        // tokens support only direct links
        if (isToken) {
            baseUrl = ScryfallImageSupportTokens.findTokenLink(card.getSet(), card.getName(), card.getImageNumber());
            alternativeUrl = null;
        }

        // CARDS TRY

        // direct links to images via hardcoded API path
        // used for cards with non-ASCII collector numbers or another use cases
        if (baseUrl == null) {
            String link = ScryfallImageSupportCards.findDirectDownloadLink(card.getSet(), card.getName(), card.getCollectorId());
            if (link != null) {
                if (ScryfallImageSupportCards.isApiLink(link)) {
                    // api link - must prepare direct link
                    baseUrl = link + localizedCode + "?format=image";
                    // workaround to use cards without english images (some promos or special cards)
                    if (link.endsWith("/")) {
                        alternativeUrl = link.substring(0, link.length() - 1) + "?format=image";
                    }
                } else {
                    // direct link to image
                    baseUrl = link;
                    // workaround to use localization in direct links
                    if (link.contains("/?format=image")) {
                        baseUrl = link.replaceFirst("\\?format=image", localizedCode + "?format=image");
                        alternativeUrl = link.replaceFirst("/\\?format=image", "?format=image");
                    }
                }
            }
        }

        // double faced cards (modal double faces cards too)
        // meld cards are excluded.
        if (card.isSecondSide()) {
            // back face - must be prepared before
            logger.warn("Can't find back face info in prepared list "
                    + card.getName() + " (" + card.getSet() + ") #" + card.getCollectorId());
            return new CardImageUrls(null, null);
        } else {
            // front face - can be downloaded normally as basic card
        }

        // basic cards by api call (redirect to img link)
        // example: https://api.scryfall.com/cards/xln/121/en?format=image
        if (baseUrl == null) {
            String cn = ScryfallApiCard.transformCardNumberFromXmageToScryfall(card.getCollectorId());
            baseUrl = String.format("https://api.scryfall.com/cards/%s/%s/%s?format=image",
                    formatSetName(card.getSet(), isToken),
                    cn,
                    localizedCode);
            alternativeUrl = String.format("https://api.scryfall.com/cards/%s/%s?format=image&include_variations=true",
                    formatSetName(card.getSet(), isToken),
                    cn);
            // with no localisation code, scryfall defaults to first available image - usually english, but may not be for some special cards
            // workaround to use cards without english images (some promos or special cards)
            // bug: https://github.com/magefree/mage/issues/6829
            // example: Mysterious Egg from IKO https://api.scryfall.com/cards/iko/385/?format=image
            // include_variations=true added to deal with the cards that scryfall has marked as variations that seem to sometimes fail
            // eg https://api.scryfall.com/cards/4ed/134†?format=image fails
            // eg https://api.scryfall.com/cards/4ed/134†?format=image&include_variations=true succeeds
        }

        return new CardImageUrls(applyImageQuality(baseUrl), applyImageQuality(alternativeUrl));
    }

    private String applyImageQuality(String url) {
        if (url == null) {
            return null;
        }
        String quality = getImageQuality();
        String res = url.replaceFirst("/display/", "/" + quality + "/");
        if (res.contains("format=image") && !res.contains("version=")) {
            res = res.replaceFirst("format=image", "format=image&version=" + quality);
        }
        return res;
    }

    /**
     * Rate limit error from the server (HTTP 429), the download must be stopped
     */
    private static class RateLimitException extends Exception {
        private final String url;
        private final String retryAfter;

        RateLimitException(String url, String retryAfter) {
            super("too many requests (HTTP 429): " + url);
            this.url = url;
            this.retryAfter = retryAfter;
        }
    }

    // TODO: delete face code after bulk data implemented?
    private String getFaceImageUrl(CardDownloadData card, boolean isToken) throws Exception {
        final String defaultCode = CardLanguage.ENGLISH.getCode();
        final String localizedCode = getScryfallLanguageCode();

        List<String> needUrls = new ArrayList<>();
        int needFaceIndex = card.isSecondSide() ? 1 : 0;

        String apiUrl = ScryfallImageSupportCards.findDirectDownloadLink(card.getSet(), card.getName(), card.getCollectorId());
        if (apiUrl != null) {
            // BY DIRECT URL
            // direct url already contains scryfall compatible card numbers (with unicode chars)
            // direct links via hardcoded API path. Used for cards with non-ASCII collector numbers
            if (localizedCode.equals(defaultCode)) {
                // english only, so can use workaround without loc param (scryfall download first available card)
                // workaround to use cards without english images (some promos or special cards)
                needUrls.add(apiUrl);
            } else {
                // localize, must use loc params
                needUrls.add(apiUrl + localizedCode);
                needUrls.add(apiUrl + defaultCode);
            }
        } else {
            // BY CARD NUMBER
            // localized and default
            String cn = ScryfallApiCard.transformCardNumberFromXmageToScryfall(card.getCollectorId());
            needUrls.add(String.format("https://api.scryfall.com/cards/%s/%s/%s",
                    formatSetName(card.getSet(), isToken),
                    cn,
                    localizedCode));
            if (!localizedCode.equals(defaultCode)) {
                needUrls.add(String.format("https://api.scryfall.com/cards/%s/%s",
                        formatSetName(card.getSet(), isToken),
                        cn));
            }
        }

        boolean foundUnavailableStatus = false;
        for (String currentUrl : needUrls) {
            // find first workable api endpoint
            waitBeforeRequest();

            XmageURLConnection connection = createConnection(currentUrl);
            connection.startConnection();
            if (!connection.isConnected()) {
                continue;
            }
            connection.setRequestHeaders(getHttpRequestHeaders(currentUrl));
            try {
                connection.connect();
            } catch (IOException e) {
                logger.error("Scryfall: can't connect to " + currentUrl + " - " + e, e);
                continue;
            }
            int responseCode = connection.getResponseCode();
            if (responseCode == XmageURLConnection.HTTP_TOO_MANY_REQUESTS) {
                throw new RateLimitException(currentUrl, connection.getHeaderField("Retry-After"));
            }
            if (responseCode == 200) {
                // ignore placeholder/missing localized images and fall back to next url (e.g. default English)
                String faceUrl = parseFaceImageUrl(connection.getGoodResponseAsStream(), needFaceIndex, currentUrl);
                if (faceUrl != null) {
                    return faceUrl;
                }
                foundUnavailableStatus = true;
            } else {
                // localized image doesn't exist, try next url
            }
        }

        if (foundUnavailableStatus) {
            return null;
        }

        throw new MageException("Couldn't find card's JSON data on the server");
    }

    String parseFaceImageUrl(InputStream jsonStream, int needFaceIndex, String jsonUrl) throws MageException {
        JsonObject jsonCard;
        try (InputStreamReader reader = new InputStreamReader(jsonStream, StandardCharsets.UTF_8)) {
            jsonCard = JsonParser.parseReader(reader).getAsJsonObject();
        } catch (IOException e) {
            throw new MageException("Can't read card's JSON data: " + jsonUrl + " - " + e.getMessage());
        }

        String imageStatus = JsonUtil.getAsString(jsonCard, "image_status");
        if (ScryfallApiCard.isImageStatusNotAvailable(imageStatus)) {
            return null;
        }

        JsonArray jsonFaces = JsonUtil.getAsArray(jsonCard, "card_faces");
        if (jsonFaces == null) {
            throw new MageException("Couldn't find card_faces in card's JSON data: " + jsonUrl);
        }
        if (jsonFaces.size() < needFaceIndex + 1) {
            throw new MageException("card_faces doesn't contains face index in card's JSON data: " + jsonUrl);
        }

        JsonObject jsonFace = jsonFaces.get(needFaceIndex).getAsJsonObject();
        JsonObject jsonImages = JsonUtil.getAsObject(jsonFace, "image_uris");
        if (jsonImages == null) {
            throw new MageException("Couldn't find image_uris in card's JSON data: " + jsonUrl);
        }

        String quality = getImageQuality();
        String url = JsonUtil.getAsString(jsonImages, quality);
        if (url == null || url.isEmpty()) {
            throw new MageException("Couldn't find image url for quality '" + quality + "' in card's JSON data: " + jsonUrl);
        }
        return url;
    }

    @Override
    public boolean prepareDownloadList(DownloadServiceInfo downloadServiceInfo, List<CardDownloadData> downloadList) {
        preparedUrls.clear();
        unavailableCards.clear();

        // direct images without api calls
        if (!prepareBulkData(downloadServiceInfo, downloadList)) {
            return false;
        }
        analyseBulkData(downloadServiceInfo, downloadList);

        // second side images need lookup for
        if (!prepareSecondSideImages(downloadServiceInfo, downloadList)) {
            return false;
        }

        return true;
    }

    boolean prepareSecondSideImages(DownloadServiceInfo downloadServiceInfo, List<CardDownloadData> downloadList) {
        // prepare stats
        int needPrepareCount = 0;
        int currentPrepareCount = 0;
        for (CardDownloadData card : downloadList) {
            if (card.isSecondSide()) {
                needPrepareCount++;
            }
        }
        updatePrepareStats(downloadServiceInfo, needPrepareCount, currentPrepareCount);

        for (CardDownloadData card : downloadList) {
            // fast cancel
            if (downloadServiceInfo.isNeedCancel()) {
                return false;
            }

            // already prepared or known unavailable from bulk data
            if (preparedUrls.containsKey(card) || unavailableCards.contains(card)) {
                continue;
            }

            // prepare the back face URL
            if (card.isSecondSide()) {
                currentPrepareCount++;
                try {
                    String url = getFaceImageUrl(card, card.isToken());
                    if (url != null && !url.isEmpty()) {
                        preparedUrls.put(card, url);
                    } else {
                        unavailableCards.add(card);
                    }
                } catch (RateLimitException e) {
                    downloadServiceInfo.stopOnRateLimit(e.url, e.retryAfter);
                    return false;
                } catch (Exception e) {
                    logger.warn("Failed to prepare image URL (back face) for " + card.getName() + " (" + card.getSet() + ") #"
                            + card.getCollectorId() + ", Error Message: " + e.getMessage());
                    downloadServiceInfo.incErrorCount();
                }

                updatePrepareStats(downloadServiceInfo, needPrepareCount, currentPrepareCount);
            }
        }

        return true;
    }

    enum BulkLoadResult {
        LOADED,
        MISSING_OR_OUTDATED,
        INCOMPATIBLE_SCHEMA,
        READ_ERROR,
        CANCELLED
    }

    boolean prepareBulkData(DownloadServiceInfo downloadServiceInfo, List<CardDownloadData> downloadList) {
        boolean isEnabled = SCRYFALL_BULK_FILES_ENABLED;
        if (System.getProperty(SCRYFALL_BULK_FILES_PROPERTY) != null) {
            isEnabled = Boolean.parseBoolean(System.getProperty(SCRYFALL_BULK_FILES_PROPERTY));
        }
        if (!isEnabled) {
            return true;
        }

        // if up to date
        BulkLoadResult localResult = loadBulkDataFile(downloadServiceInfo, Paths.get(getBulkStaticFileName()));
        if (localResult == BulkLoadResult.LOADED) {
            incompatibleBulkDownloadUri = null;
            return true;
        }
        if (localResult == BulkLoadResult.CANCELLED) {
            return false;
        }

        // NEED TO DOWNLOAD
        if (downloadServiceInfo.isNeedCancel()) {
            return false;
        }

        // clean
        Path bulkTempPath = prepareTempFileForBulkData();
        if (Files.exists(bulkTempPath)) {
            try {
                if (!SCRYFALL_BULK_FILES_DEBUG_READ_ONLY_MODE) {
                    Files.deleteIfExists(bulkTempPath);
                }
            } catch (IOException e) {
                return false;
            }
        }

        // shared HTTP 429 handler for bulk metadata and archive requests
        AtomicBoolean stoppedByRateLimit = new AtomicBoolean(false);
        Consumer<XmageURLConnection> onHttpError = con -> {
            if (con.getResponseCode() == XmageURLConnection.HTTP_TOO_MANY_REQUESTS) {
                stoppedByRateLimit.set(true);
                downloadServiceInfo.stopOnRateLimit(con.getUrl(), con.getHeaderField("Retry-After"));
            }
        };

        // find actual download link
        String s = downloadBulkInfoJson(onHttpError);
        if (stoppedByRateLimit.get() || downloadServiceInfo.isNeedCancel()) {
            return false;
        }
        if (s.isEmpty()) {
            logger.error("Can't get bulk info from scryfall api " + SCRYFALL_BULK_FILES_DATABASE_SOURCE_API);
            return false;
        }
        ScryfallApiBulkData bulkData = new Gson().fromJson(s, ScryfallApiBulkData.class);
        if (bulkData == null
                || bulkData.jsonl_download_uri == null
                || bulkData.jsonl_download_uri.isEmpty()
                || bulkData.compressed_size == 0) {
            logger.error("Unknown bulk info format from scryfall api " + SCRYFALL_BULK_FILES_DATABASE_SOURCE_API);
            return false;
        }

        // avoid re-downloading the same ~300 MB file repeatedly if this session already rejected its schema
        if (bulkData.jsonl_download_uri.equals(incompatibleBulkDownloadUri)) {
            logger.error("Scryfall: skipping re-download of previously rejected bulk file " + bulkData.jsonl_download_uri);
            downloadServiceInfo.updateGlobalMessage(BULK_SCHEMA_INCOMPATIBLE_MESSAGE);
            return false;
        }

        // download
        if (!SCRYFALL_BULK_FILES_DEBUG_READ_ONLY_MODE) {
            logger.info("Scryfall: downloading additional data files, size " + bulkData.compressed_size / (1024 * 1024) + " MB");
            String url = bulkData.jsonl_download_uri;
            InputStream inputStream = downloadBulkBinary(url, onHttpError);
            OutputStream outputStream = null;
            try {
                try {
                    if (stoppedByRateLimit.get() || downloadServiceInfo.isNeedCancel()) {
                        return false;
                    }
                    if (inputStream == null) {
                        logger.error("Can't get bulk data from scryfall api " + url);
                        return false;
                    }
                    outputStream = Files.newOutputStream(bulkTempPath);

                    byte[] buf = new byte[5 * 1024 * 1024]; // 5 MB buffer
                    int len;
                    long needDownload = bulkData.compressed_size / 1; // 1 for compressed size, 7 for text -> zip size multiplier
                    long doneDownload = 0;
                    while ((len = inputStream.read(buf)) != -1) {
                        // fast cancel
                        if (downloadServiceInfo.isNeedCancel()) {
                            // stop download and delete current file
                            inputStream.close();
                            inputStream = null;
                            outputStream.close();
                            outputStream = null;
                            Files.deleteIfExists(bulkTempPath);
                            return false;
                        }

                        // all fine, can save data part
                        outputStream.write(buf, 0, len);

                        doneDownload += len;
                        updateBulkDownloadStats(downloadServiceInfo, doneDownload, needDownload);
                    }
                    outputStream.flush();
                    outputStream.close();
                    outputStream = null;

                    // unpack
                    logger.info("Scryfall: unpacking files...");
                    Path zippedBulkPath = Paths.get(getBulkTempFileName());
                    Path textBulkPath = Paths.get(getBulkStaticFileName());
                    deleteBulkFilesWithLegacyCleanup(textBulkPath);
                    try (GZIPInputStream in = new GZIPInputStream(Files.newInputStream(zippedBulkPath));
                         FileOutputStream out = new FileOutputStream(textBulkPath.toString())) {
                        byte[] buffer = new byte[5 * 1024 * 1024];
                        long needUnpack = bulkData.compressed_size * 7; // 7 for compressed size zip -> text, 1 for text size
                        long doneUnpack = 0;
                        while ((len = in.read(buffer)) > 0) {
                            // fast cancel
                            if (downloadServiceInfo.isNeedCancel()) {
                                out.flush();
                                deleteBulkFilesWithLegacyCleanup(textBulkPath);
                                return false;
                            }

                            out.write(buffer, 0, len);

                            doneUnpack += len;
                            updateBulkUnpackingStats(downloadServiceInfo, doneUnpack, needUnpack);
                        }
                    }
                    logger.info("Scryfall: unpacking done");

                    // all fine
                } finally {
                    if (inputStream != null) {
                        inputStream.close();
                    }
                    if (outputStream != null) {
                        outputStream.close();
                    }
                }
            } catch (Exception e) {
                logger.error("Catch unknown error while download bulk data from scryfall api " + url, e);
                return false;
            }
        }

        BulkLoadResult downloadedResult = loadBulkDataFile(downloadServiceInfo, Paths.get(getBulkStaticFileName()));
        if (downloadedResult == BulkLoadResult.LOADED) {
            incompatibleBulkDownloadUri = null;
            return true;
        }
        if (downloadedResult == BulkLoadResult.INCOMPATIBLE_SCHEMA) {
            incompatibleBulkDownloadUri = bulkData.jsonl_download_uri;
            logger.error("Scryfall: freshly downloaded bulk file uses incompatible format: " + bulkData.jsonl_download_uri);
            downloadServiceInfo.updateGlobalMessage(BULK_SCHEMA_INCOMPATIBLE_MESSAGE);
        } else if (downloadedResult == BulkLoadResult.READ_ERROR) {
            downloadServiceInfo.updateGlobalMessage("Can't read Scryfall bulk data file. Please check logs and try again.");
        }
        return false;
    }

    XmageURLConnection createConnection(String url) {
        return new XmageURLConnection(url);
    }

    String downloadBulkInfoJson(Consumer<XmageURLConnection> onHttpError) {
        return XmageURLConnection.downloadText(
                createConnection(SCRYFALL_BULK_FILES_DATABASE_SOURCE_API),
                getHttpRequestHeaders(SCRYFALL_BULK_FILES_DATABASE_SOURCE_API),
                onHttpError
        );
    }

    InputStream downloadBulkBinary(String url, Consumer<XmageURLConnection> onHttpError) {
        return XmageURLConnection.downloadBinary(
                createConnection(url),
                true,
                getHttpRequestHeaders(url),
                onHttpError
        );
    }

    static void resetIncompatibleBulkDownloadUriForTests() {
        incompatibleBulkDownloadUri = null;
    }

    BulkLoadResult loadBulkDataFile(DownloadServiceInfo downloadServiceInfo, Path textBulkPath) {

        // already loaded
        if (bulkCardsDatabaseAll.size() > 0) {
            return BulkLoadResult.LOADED;
        }

        if (downloadServiceInfo.isNeedCancel()) {
            return BulkLoadResult.CANCELLED;
        }

        // file not exists
        if (!Files.exists(textBulkPath)) {
            return BulkLoadResult.MISSING_OR_OUTDATED;
        }

        // file outdated
        try {
            if (System.currentTimeMillis() - Files.getLastModifiedTime(textBulkPath).toMillis() > SCRYFALL_BULK_FILES_OUTDATE_IN_MILLIS) {
                logger.info("Scryfall: bulk files outdated, need to download new");
                return BulkLoadResult.MISSING_OR_OUTDATED;
            }
        } catch (IOException ignore) {
        }

        // bulk files are too big, so must read and parse it in stream mode only
        // 500k reprints in diff languages
        // jsonl format: one json object per line, no root array wrapping
        String scryfallLang = getScryfallLanguageCode();
        Set<String> usedCards = new HashSet<>();
        Gson gson = new Gson();
        int cardsWithRawImageUris = 0;
        int cardsWithCompatibleImages = 0;
        boolean incompatibleSchema = false;
        try (InputStream inputStream = Files.newInputStream(textBulkPath);
             InputStreamReader inputReader = new InputStreamReader(inputStream, StandardCharsets.UTF_8);
             BufferedReader bufferedReader = new BufferedReader(inputReader, 1024 * 1024)) {

            bulkCardsDatabaseAll.clear();
            bulkCardsDatabaseDefault.clear();
            bulkCardsUnavailableKeys.clear();
            bulkTokensUnavailableKeys.clear();

            String line;
            while ((line = bufferedReader.readLine()) != null) {
                if (downloadServiceInfo.isNeedCancel()) {
                    bulkCardsDatabaseAll.clear();
                    bulkCardsDatabaseDefault.clear();
                    bulkCardsUnavailableKeys.clear();
                    bulkTokensUnavailableKeys.clear();
                    return BulkLoadResult.CANCELLED;
                }

                if (line.trim().isEmpty()) {
                    continue;
                }

                ScryfallApiCard card = gson.fromJson(line, ScryfallApiCard.class);
                if (card == null) {
                    continue;
                }

                boolean rawHasImageUris = hasRawImageUris(card);

                // prepare data
                // memory optimization: fewer data, from 1145 MB to 470 MB
                card.prepareCompatibleData();

                if (rawHasImageUris) {
                    cardsWithRawImageUris++;
                    if (hasCompatibleImageUrls(card)) {
                        cardsWithCompatibleImages++;
                    } else if (cardsWithRawImageUris >= SCRYFALL_BULK_SCHEMA_SAMPLE_LIMIT && cardsWithCompatibleImages == 0) {
                        incompatibleSchema = true;
                        break;
                    }
                }

                // ignore placeholder/missing images (e.g. "Localized image not available") so fallback selects
                // English or another available language instead of downloading a placeholder (see #16533)
                String key = String.format("%s/%s/%s", card.name, card.set, card.collector_number);
                if (card.isImageNotAvailable()) {
                    bulkCardsUnavailableKeys.add(key);
                    bulkTokensUnavailableKeys.add(card.set + "/" + card.collector_number);
                    if (card.card_faces != null) {
                        for (ScryfallApiCardFace face : card.card_faces) {
                            if (face != null && face.name != null && !face.name.isEmpty()) {
                                bulkCardsUnavailableKeys.add(String.format("%s/%s/%s", face.name, card.set, card.collector_number));
                            }
                        }
                    }
                    continue;
                }

                // keep only usefully languages
                // memory optimization: fewer items, from 470 MB to 96 MB
                // make sure final list will have one version
                // example: japan only card must be in final list for any selected languages https://scryfall.com/card/war/180★/
                if (!card.lang.equals(scryfallLang)
                        && !card.lang.equals(CardLanguage.ENGLISH.getCode())
                        && bulkCardsDatabaseDefault.containsKey(key)) {
                    continue;
                }

                // workaround for duplicated lines in bulk data, see https://github.com/magefree/mage/issues/12817
                if (usedCards.contains(card.id)) {
                    logger.warn("WARNING, must report to scryfall about duplicated lines for bulk data: " + key + ", id " + card.id);
                    continue;
                }
                usedCards.add(card.id);

                // keep English as default version when available, otherwise keep first available non-English version
                ScryfallApiCard existingDefault = bulkCardsDatabaseDefault.get(key);
                if (existingDefault == null
                        || (!existingDefault.lang.equals(CardLanguage.ENGLISH.getCode()) && card.lang.equals(CardLanguage.ENGLISH.getCode()))) {
                    bulkCardsDatabaseDefault.put(key, card);
                }
                bulkCardsDatabaseAll.add(card);
            }
        } catch (Exception e) {
            logger.error("Can't read bulk file (possible reason: broken scryfall format), details: " + e, e);
            clearAndDeleteIncompatibleBulkFile(textBulkPath);
            return BulkLoadResult.READ_ERROR;
        }

        // delete only after try-with-resources closed the stream (Windows file lock safety)
        if (incompatibleSchema || bulkCardsDatabaseAll.isEmpty() || cardsWithCompatibleImages == 0) {
            logger.warn("Scryfall: bulk file uses incompatible image_uris schema (missing thumb/grid/display), need to download new");
            clearAndDeleteIncompatibleBulkFile(textBulkPath);
            return BulkLoadResult.INCOMPATIBLE_SCHEMA;
        }
        return BulkLoadResult.LOADED;
    }

    private void clearAndDeleteIncompatibleBulkFile(Path textBulkPath) {
        bulkCardsDatabaseAll.clear();
        bulkCardsDatabaseDefault.clear();
        bulkCardsUnavailableKeys.clear();
        bulkTokensUnavailableKeys.clear();
        try {
            if (!SCRYFALL_BULK_FILES_DEBUG_READ_ONLY_MODE) {
                deleteBulkFilesWithLegacyCleanup(textBulkPath);
            }
        } catch (IOException ignore) {
        }
    }

    private static boolean hasRawImageUris(ScryfallApiCard card) {
        if (card.image_uris != null && !card.image_uris.isEmpty()) {
            return true;
        }
        if (card.card_faces != null) {
            for (ScryfallApiCardFace face : card.card_faces) {
                if (face != null && face.image_uris != null && !face.image_uris.isEmpty()) {
                    return true;
                }
            }
        }
        return false;
    }

    private static boolean hasCompatibleImageUrls(ScryfallApiCard card) {
        if (!card.imageSmall.isEmpty() || !card.imageNormal.isEmpty() || !card.imageLarge.isEmpty()) {
            return true;
        }
        if (card.card_faces != null) {
            for (ScryfallApiCardFace face : card.card_faces) {
                if (face != null && (!face.imageSmall.isEmpty() || !face.imageNormal.isEmpty() || !face.imageLarge.isEmpty())) {
                    return true;
                }
            }
        }
        return false;
    }

    private void analyseBulkData(DownloadServiceInfo downloadServiceInfo, List<CardDownloadData> downloadList) {
        // prepare card indexes
        // name/set/number/lang - normal cards
        Map<String, String> bulkImagesIndexAll = createBulkImagesIndex(downloadServiceInfo, bulkCardsDatabaseAll, true);
        // name/set/number - default cards
        Map<String, String> bulkImagesIndexDefault = createBulkImagesIndex(downloadServiceInfo, bulkCardsDatabaseDefault.values(), false);

        // find good images
        AtomicInteger statsOldPrepared = new AtomicInteger();
        AtomicInteger statsDirectLinks = new AtomicInteger();
        AtomicInteger statsNewPrepared = new AtomicInteger();
        AtomicInteger statsNotAvailable = new AtomicInteger();
        AtomicInteger statsNotFound = new AtomicInteger();
        AtomicInteger statsTokensPrepared = new AtomicInteger();
        AtomicInteger statsTokensNotAvailable = new AtomicInteger();
        AtomicInteger statsTokensNotFound = new AtomicInteger();
        AtomicInteger statsTokensOther = new AtomicInteger();
        Map<String, ScryfallApiCard> bulkTokensIndex = null; // created on first token only
        for (CardDownloadData card : downloadList) {
            // fast cancel
            if (downloadServiceInfo.isNeedCancel()) {
                return;
            }

            // already prepared, e.g. from direct download links or other sources
            if (preparedUrls.containsKey(card)) {
                statsOldPrepared.incrementAndGet();
                continue;
            }

            // tokens: api links to direct links (same set, number and face in bulk data)
            if (card.isToken()) {
                if (bulkCardsDatabaseAll.isEmpty()) {
                    // bulk data disabled
                    continue;
                }
                String tokenLink = ScryfallImageSupportTokens.findTokenLink(card.getSet(), card.getName(), card.getImageNumber());
                ApiImageLink apiLink = tokenLink == null ? null : parseApiImageLink(tokenLink);
                if (apiLink == null) {
                    // non scryfall or non api link (e.g. xmage's face down image)
                    statsTokensOther.incrementAndGet();
                    continue;
                }
                if (bulkTokensIndex == null) {
                    bulkTokensIndex = createBulkTokensIndex(downloadServiceInfo, downloadList);
                }
                String link = findBulkImage(bulkTokensIndex, apiLink);
                if (link.isEmpty()) {
                    if (bulkTokensUnavailableKeys.contains(apiLink.set + "/" + apiLink.number)) {
                        unavailableCards.add(card);
                        statsTokensNotAvailable.incrementAndGet();
                    } else {
                        // how-to fix: make sure the token's link is valid (open it in a browser), it will be downloaded by api link
                        logger.info("Scryfall: bulk token image not found, api link will be used: "
                                + card.getSet() + "/" + card.getName() + "/" + card.getImageNumber() + " - " + tokenLink);
                        statsTokensNotFound.incrementAndGet();
                    }
                } else {
                    preparedUrls.put(card, link);
                    statsTokensPrepared.incrementAndGet();
                }
                continue;
            }

            // ignore direct links
            String directLink = ScryfallImageSupportCards.findDirectDownloadLink(card.getSet(), card.getName(), card.getCollectorId());
            if (directLink != null) {
                statsDirectLinks.incrementAndGet();
                continue;
            }

            String searchingName = card.getName();
            String searchingSet = card.getSet().toLowerCase(Locale.ENGLISH);
            String searchingNumber = card.getCollectorId();

            // current language
            String key = String.format("%s/%s/%s/%s",
                    searchingName,
                    searchingSet,
                    searchingNumber,
                    getScryfallLanguageCode()
            );
            String link = bulkImagesIndexAll.getOrDefault(key, "");

            // default en language
            if (link.isEmpty()) {
                key = String.format("%s/%s/%s/%s",
                        searchingName,
                        searchingSet,
                        searchingNumber,
                        CardLanguage.ENGLISH.getCode()
                );
                link = bulkImagesIndexAll.getOrDefault(key, "");
            }

            // default non en-language
            if (link.isEmpty()) {
                key = String.format("%s/%s/%s/",
                        searchingName,
                        searchingSet,
                        searchingNumber);
                link = bulkImagesIndexDefault.getOrDefault(key, "");
            }

            if (link.isEmpty()) {
                String baseKey = String.format("%s/%s/%s", searchingName, searchingSet, searchingNumber);
                if (bulkCardsUnavailableKeys.contains(baseKey)) {
                    unavailableCards.add(card);
                    statsNotAvailable.incrementAndGet();
                } else {
                    // how-to fix:
                    // - make sure name notation compatible, see workarounds in ScryfallApiCard.prepareCompatibleData
                    // - makue sure it's not fake card (xmage can use fake cards instead doubled-images) -- add it to ScryfallImageSupportCards.directDownloadLinks
                    logger.info("Scryfall: bulk image not found (outdated cards data in xmage?): " + key + " ");
                    statsNotFound.incrementAndGet();
                }
            } else {
                preparedUrls.put(card, link);
                statsNewPrepared.incrementAndGet();
            }
        }

        logger.info(String.format("Scryfall: bulk optimization result - need cards: %d, already prepared: %d, direct links: %d, new prepared: %d, not available: %d, NOT FOUND: %d",
                downloadList.size(),
                statsOldPrepared.get(),
                statsDirectLinks.get(),
                statsNewPrepared.get(),
                statsNotAvailable.get(),
                statsNotFound.get() // all not founded cards must be fixed
        ));
        if (statsTokensPrepared.get() + statsTokensNotAvailable.get() + statsTokensNotFound.get() + statsTokensOther.get() > 0) {
            logger.info(String.format("Scryfall: bulk optimization result for tokens - direct links: %d, not available: %d, NOT FOUND (api links): %d, other links: %d",
                    statsTokensPrepared.get(),
                    statsTokensNotAvailable.get(),
                    statsTokensNotFound.get(),
                    statsTokensOther.get()
            ));
        }
    }

    /**
     * Scryfall API image link info (set, number, language, face)
     */
    static final class ApiImageLink {
        final String set; // scryfall's set code
        final String number; // xmage's format (34* instead 34★, same as bulk data after prepareCompatibleData)
        final String lang; // empty for default language
        final String face; // empty, front or back

        ApiImageLink(String set, String number, String lang, String face) {
            this.set = set;
            this.number = number;
            this.lang = lang;
            this.face = face;
        }
    }

    /**
     * Parse api image link like https://api.scryfall.com/cards/tvow/21/en?format=image&face=back
     *
     * @return null for non api or unsupported links
     */
    static ApiImageLink parseApiImageLink(String link) {
        if (link == null) {
            return null;
        }
        Matcher matcher = API_IMAGE_LINK_PATTERN.matcher(link);
        if (!matcher.matches()) {
            return null;
        }
        String number = matcher.group(2);
        if (number.contains("%")) {
            try {
                number = URLDecoder.decode(number, StandardCharsets.UTF_8.name());
            } catch (UnsupportedEncodingException | IllegalArgumentException e) {
                return null;
            }
        }
        return new ApiImageLink(
                matcher.group(1).toLowerCase(Locale.ENGLISH),
                ScryfallApiCard.transformCardNumberFromScryfallToXmage(number),
                matcher.group(3) == null ? "" : matcher.group(3),
                matcher.group(4) == null ? "" : matcher.group(4)
        );
    }

    /**
     * Bulk cards index for tokens: set/number/lang and set/number/ (default version: en or first found)
     * Only sets from tokens api links are indexed
     */
    private Map<String, ScryfallApiCard> createBulkTokensIndex(DownloadServiceInfo downloadServiceInfo, List<CardDownloadData> downloadList) {
        Set<String> needSets = new HashSet<>();
        for (CardDownloadData card : downloadList) {
            if (card.isToken()) {
                ApiImageLink apiLink = parseApiImageLink(ScryfallImageSupportTokens.findTokenLink(card.getSet(), card.getName(), card.getImageNumber()));
                if (apiLink != null) {
                    needSets.add(apiLink.set);
                }
            }
        }

        Map<String, ScryfallApiCard> res = new HashMap<>();
        for (ScryfallApiCard card : bulkCardsDatabaseAll) {
            if (downloadServiceInfo.isNeedCancel()) {
                return res;
            }
            if (!needSets.contains(card.set)) {
                continue;
            }
            String key = card.set + "/" + card.collector_number + "/";
            res.putIfAbsent(key + card.lang, card);
            ScryfallApiCard defaultCard = res.get(key);
            if (defaultCard == null
                    || (!defaultCard.lang.equals(CardLanguage.ENGLISH.getCode()) && card.lang.equals(CardLanguage.ENGLISH.getCode()))) {
                res.put(key, card);
            }
        }
        return res;
    }

    /**
     * Find direct image link in bulk data like scryfall's api does for the image link (same language and face)
     *
     * @return empty for not found
     */
    private String findBulkImage(Map<String, ScryfallApiCard> bulkIndex, ApiImageLink apiLink) {
        String key = apiLink.set + "/" + apiLink.number + "/";
        ScryfallApiCard card = bulkIndex.get(key + apiLink.lang);
        if (card == null && !apiLink.lang.isEmpty()) {
            card = bulkIndex.get(key);
        }
        if (card == null) {
            return "";
        }

        String quality = getImageQuality();
        if (apiLink.face.equals("back")) {
            // double faced token
            return card.card_faces != null && card.card_faces.size() > 1 ? card.card_faces.get(1).findImage(quality) : "";
        }

        // single face or front face (api returns front face image for double faced cards without face param)
        String image = card.findImage(quality);
        if (image.isEmpty() && card.card_faces != null && !card.card_faces.isEmpty()) {
            image = card.card_faces.get(0).findImage(quality);
        }
        return image;
    }

    private Map<String, String> createBulkImagesIndex(DownloadServiceInfo downloadServiceInfo, Collection<ScryfallApiCard> sourceList, boolean useLocalization) {
        Map<String, String> res = new HashMap<>();
        for (ScryfallApiCard card : sourceList) {
            // fast cancel
            if (downloadServiceInfo.isNeedCancel()) {
                return res;
            }

            // main card
            String image = card.findImage(getImageQuality());
            if (!image.isEmpty()) {
                String mainKey = String.format("%s/%s/%s/%s",
                        card.name,
                        card.set,
                        card.collector_number,
                        useLocalization ? card.lang : ""
                );
                if (res.containsKey(mainKey)) {
                    // how-to fix: rework whole card number logic in xmage and scryfall
                    throw new IllegalArgumentException("Wrong code usage: scryfall used unique card numbers, but found duplicated: " + mainKey);
                }
                res.put(mainKey, image);
            }

            // faces
            if (card.card_faces != null) {
                // hints:
                // 1. Not all faces has images - example: adventure cards
                // 2. Some faces contain fake data in second face, search it on scryfall by "set_type:memorabilia"
                //   example: https://scryfall.com/card/aznr/25/clearwater-pathway-clearwater-pathway
                // 3. Some faces contain diff images of the same card, layout = reversible_card
                //   example: https://scryfall.com/card/rex/26/command-tower-command-tower

                Set<String> usedNames = new HashSet<>();
                card.card_faces.forEach(face -> {
                    // workaround to ignore fake data, see above about memorabilia
                    if (usedNames.contains(face.name)) {
                        return;
                    }
                    usedNames.add(face.name);

                    String faceImage = face.findImage(getImageQuality());
                    if (!faceImage.isEmpty()) {
                        String faceKey = String.format("%s/%s/%s/%s",
                                face.name,
                                card.set,
                                card.collector_number,
                                useLocalization ? card.lang : ""
                        );

                        // workaround for flip cards - ignore first face - it already in the index
                        // example: https://scryfall.com/card/sok/103/homura-human-ascendant-homuras-essence
                        if (card.layout.equals("flip")
                                && card.name.equals(face.name)
                                && res.containsKey(faceKey)) {
                            return;
                        }

                        if (res.containsKey(faceKey)) {
                            // how-to fix: rework whole card number logic in xmage and scryfall
                            throw new IllegalArgumentException("Wrong code usage: scryfall used unique card numbers, but found duplicated: " + faceKey);
                        }
                        res.put(faceKey, faceImage);
                    }
                });
            }
        }

        return res;
    }

    public static final String BULK_STATIC_FILE_NAME = "scryfall_bulk_cards.jsonl";

    String getBulkTempFileName() {
        return getImagesDir() + File.separator + CardImageUtils.DOWNLOADING_FOLDER + File.separator + "scryfall_bulk_cards.jsonl.gz";
    }

    String getBulkStaticFileName() {
        return getImagesDir() + File.separator + CardImageUtils.DOWNLOADING_FOLDER + File.separator + BULK_STATIC_FILE_NAME;
    }

    private String getLegacyBulkTempFileName() {
        return getImagesDir() + File.separator + "downloading" + File.separator + "scryfall_bulk_cards.json.gz";
    }

    private String getLegacyBulkStaticFileName() {
        return getImagesDir() + File.separator + "downloading" + File.separator + "scryfall_bulk_cards.json";
    }

    private void deleteBulkFilesWithLegacyCleanup(Path textBulkPath) throws IOException {
        Files.deleteIfExists(textBulkPath);
        // TODO: cleaning outdated file format, remove after few releases, 2026-07-05
        Files.deleteIfExists(Paths.get(getLegacyBulkTempFileName()));
        Files.deleteIfExists(Paths.get(getLegacyBulkStaticFileName()));
    }

    private Path prepareTempFileForBulkData() {
        Path file = Paths.get(getBulkTempFileName());
        Path parent = file.getParent();
        if (parent != null && !Files.exists(parent)) {
            try {
                Files.createDirectories(parent);
            } catch (IOException e) {
                logger.error("Can't create folder for Scryfall bulk data: " + parent, e);
            }
        }
        return file;
    }

    private void updateBulkDownloadStats(DownloadServiceInfo service, long done, long need) {
        int doneMb = (int) (done / (1024 * 1024));
        int needMb = (int) (need / (1024 * 1024));
        synchronized (service.getSync()) {
            service.updateProgressMessage(
                    String.format("Step 1 of 3. Downloading additional data... %d of %d MB", doneMb, needMb),
                    doneMb,
                    needMb
            );
        }
    }

    private void updateBulkUnpackingStats(DownloadServiceInfo service, long done, long need) {
        int doneMb = (int) (done / (1024 * 1024));
        int needMb = (int) (need / (1024 * 1024));
        synchronized (service.getSync()) {
            service.updateProgressMessage(
                    String.format("Step 2 of 3. Unpacking additional files... %d of %d MB", doneMb, needMb),
                    doneMb,
                    needMb
            );
        }
    }

    private void updatePrepareStats(DownloadServiceInfo service, int need, int current) {
        synchronized (service.getSync()) {
            service.updateProgressMessage(
                    String.format("Step 3 of 3. Preparing download list... %d of %d", current, need),
                    current,
                    need
            );
        }
    }

    @Override
    public CardImageUrls generateCardUrl(CardDownloadData card) throws Exception {
        return innerGenerateURL(card, false);
    }

    @Override
    public CardImageUrls generateTokenUrl(CardDownloadData card) throws Exception {
        return innerGenerateURL(card, true);
    }

    @Override
    public String getSourceName() {
        return "scryfall.com - big";
    }

    @Override
    public float getAverageSizeKb() {
        // June 2024: MH3 set - 46450 Kb / 332 = 140 Kb (jpg)
        // Nov 2026: webp images are about 62% of the jpg size, so 140 Kb * 0.62 = 87 Kb
        return 87f;
    }

    @Override
    public boolean isTokenSource() {
        return true;
    }

    @Override
    public boolean isCardSource() {
        return true;
    }

    @Override
    public boolean isLanguagesSupport() {
        return true;
    }

    @Override
    public void setCurrentLanguage(CardLanguage cardLanguage) {
        this.currentLanguage = cardLanguage;
    }

    @Override
    public CardLanguage getCurrentLanguage() {
        return currentLanguage;
    }

    private String getScryfallLanguageCode() {
        return languageAliases.getOrDefault(this.getCurrentLanguage(), CardLanguage.ENGLISH.getCode());
    }

    @Override
    public Map<String, String> getHttpRequestHeaders(String fullUrl) {
        Map<String, String> headers = CardImageSource.super.getHttpRequestHeaders(fullUrl);
        // Scryfall API requires User-Agent (set by XmageURLConnection) and explicit Accept headers
        if (fullUrl != null
                && fullUrl.startsWith("https://api.scryfall.com/")
                && !fullUrl.contains("format=image")) {
            headers.put("Accept", "application/json");
        } else {
            headers.put("Accept", "*/*");
        }
        return headers;
    }

    @Override
    public void doPause(String fullUrl) {
        // scryfall rate limits (https://scryfall.com/docs/api/rate-limits):
        // - api.scryfall.com: 10 requests per second (search/named/random/collection: 2 per second);
        // - *.scryfall.io (images, bulk data): no limits;
        // - on limit error (HTTP 429) all requests are blocked for 30 secs, continue to send requests can lead to a ban,
        //   so download service stops on first 429 (see stopOnRateLimit)
        // xmage uses 300 ms pause for all download threads (~3 requests per second, safe margin)

        // cdn source can be safe and called without pause
        if (fullUrl.contains("scryfall.io")) {
            return;
        }

        waitBeforeRequest();
    }

    private void waitBeforeRequest() {
        try {
            // single wait queue for all threads - it's guarantee min timeout before each api call
            waitBeforeRequestLock.lock();
            try {
                Thread.sleep(DOWNLOAD_TIMEOUT_MS);
            } finally {
                waitBeforeRequestLock.unlock();
            }
        } catch (InterruptedException e) {
            // keep interrupt status, so download threads can stop (see isNeedCancel)
            Thread.currentThread().interrupt();
        }
    }

    private String formatSetName(String setName, boolean isToken) {
        if (isToken) {
            // tokens uses xmage codes to find direct link download
            return setName.toLowerCase(Locale.ENGLISH);
        } else {
            return ScryfallImageSupportCards.findScryfallSetCode(setName);
        }
    }

    @Override
    public List<String> getSupportedSets() {

        // cards
        List<String> supportedSetsCopy = new ArrayList<>(ScryfallImageSupportCards.getSupportedSets());

        // tokens
        for (String code : ScryfallImageSupportTokens.getSupportedSets().keySet()) {
            if (!supportedSetsCopy.contains(code)) {
                supportedSetsCopy.add(code);
            }
        }

        return supportedSetsCopy;
    }

    @Override
    public boolean isCardImageProvided(String setCode, String cardName) {
        // all cards from set
        return ScryfallImageSupportCards.getSupportedSets().contains(setCode);
    }

    @Override
    public boolean isTokenImageProvided(String setCode, String cardName, Integer tokenNumber) {
        // only direct tokens from set
        return ScryfallImageSupportTokens.findTokenLink(setCode, cardName, tokenNumber) != null;
    }

    public String getImageQuality() {
        return "display";
    }

    @Override
    public String getImageExtension() {
        return ".webp";
    }

    @Override
    public boolean isOnlineSingleCardFetchSupported() {
        return true;
    }

    @Override
    public void onFinished() {
        // cleanup resources
        bulkCardsDatabaseAll.clear();
        bulkCardsDatabaseDefault.clear();
        bulkCardsUnavailableKeys.clear();
        bulkTokensUnavailableKeys.clear();
        preparedUrls.clear();
        unavailableCards.clear();
    }
}
