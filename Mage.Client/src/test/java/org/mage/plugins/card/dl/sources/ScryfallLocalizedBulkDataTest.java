package org.mage.plugins.card.dl.sources;

import com.google.gson.Gson;
import mage.client.dialog.PreferencesDialog;
import mage.client.util.CardLanguage;
import org.junit.After;
import org.junit.Assert;
import org.junit.Before;
import org.junit.Test;
import org.mage.plugins.card.dl.DownloadServiceInfo;
import org.mage.plugins.card.images.CardDownloadData;

import java.io.File;
import java.lang.reflect.Field;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.*;

/**
 * Images download: scryfall must ignore not available localized images from bulk data (placeholder or missing)
 * and use english or first available non-english image instead, see https://github.com/magefree/mage/issues/16533
 * <p>
 * Uses fake bulk data file and app's preferences cache only (no network, user's settings untouched)
 */
public class ScryfallLocalizedBulkDataTest {

    private static final String CDN = "https://cards.scryfall.io/";

    private File imagesDir;
    private final Map<String, String> oldSettings = new HashMap<>();

    @Before
    public void setUp() throws Exception {
        imagesDir = Files.createTempDirectory("xmage-scryfall-test").toFile();
        setCachedSetting(PreferencesDialog.KEY_CARD_IMAGES_USE_DEFAULT, "false");
        setCachedSetting(PreferencesDialog.KEY_CARD_IMAGES_PATH, imagesDir.getAbsolutePath());
        ScryfallImageSource.getInstance().onFinished(); // clear static bulk data from other tests
    }

    @After
    public void tearDown() throws Exception {
        ScryfallImageSource.getInstance().setCurrentLanguage(CardLanguage.ENGLISH);
        ScryfallImageSource.getInstance().onFinished();
        for (Map.Entry<String, String> entry : oldSettings.entrySet()) {
            setCachedSetting(entry.getKey(), entry.getValue());
        }
        deleteFolder(imagesDir);
    }

    @Test
    public void test_Localized_MustIgnoreNotAvailableImages() throws Exception {
        // fake bulk data (all-cards: all languages, en first)
        List<String> bulk = new ArrayList<>();
        // real example: https://api.scryfall.com/cards/sok/144/pt
        bulk.add(bulkCard("Sakura-Tribe Scout", "sok", "144", "en", "highres_scan"));
        bulk.add(bulkCard("Sakura-Tribe Scout", "sok", "144", "pt", "placeholder"));
        // non-english only card
        bulk.add(bulkCard("Test Japan", "tst", "1", "ja", "highres_scan"));
        bulk.add(bulkCard("Test Japan", "tst", "1", "pt", "placeholder"));
        // good localized image
        bulk.add(bulkCard("Test Good", "tst", "2", "en", "highres_scan"));
        bulk.add(bulkCard("Test Good", "tst", "2", "pt", "highres_scan"));
        // not available image before available (must not depend on bulk data order)
        bulk.add(bulkCard("Test Japan First Placeholder", "tst", "3", "pt", "placeholder"));
        bulk.add(bulkCard("Test Japan First Placeholder", "tst", "3", "ja", "highres_scan"));
        bulk.add(bulkCard("Test English First Placeholder", "tst", "4", "pt", "missing"));
        bulk.add(bulkCard("Test English First Placeholder", "tst", "4", "en", "highres_scan"));
        // not available image only - use it as last resort
        bulk.add(bulkCard("Test Placeholder Only", "tst", "5", "pt", "placeholder"));
        writeBulkData(bulk);

        CardDownloadData cardPlaceholder = new CardDownloadData("Sakura-Tribe Scout", "SOK", "144", false, 0);
        CardDownloadData cardJapan = new CardDownloadData("Test Japan", "TST", "1", false, 0);
        CardDownloadData cardGood = new CardDownloadData("Test Good", "TST", "2", false, 0);
        CardDownloadData cardJapanFirstPlaceholder = new CardDownloadData("Test Japan First Placeholder", "TST", "3", false, 0);
        CardDownloadData cardEnglishFirstPlaceholder = new CardDownloadData("Test English First Placeholder", "TST", "4", false, 0);
        CardDownloadData cardPlaceholderOnly = new CardDownloadData("Test Placeholder Only", "TST", "5", false, 0);
        List<CardDownloadData> downloadList = Arrays.asList(cardPlaceholder, cardJapan, cardGood,
                cardJapanFirstPlaceholder, cardEnglishFirstPlaceholder, cardPlaceholderOnly);

        ScryfallImageSource source = ScryfallImageSource.getInstance();
        source.setCurrentLanguage(CardLanguage.PORTUGUESE);
        Assert.assertTrue(source.prepareDownloadList(new TestServiceInfo(), downloadList));
        // compare all cards at once, so each wrong card will be visible on fail
        List<String> expected = Arrays.asList(
                imageLink("sok", "144", "en"),
                imageLink("tst", "1", "ja"),
                imageLink("tst", "2", "pt"),
                imageLink("tst", "3", "ja"),
                imageLink("tst", "4", "en"),
                imageLink("tst", "5", "pt")
        );
        List<String> actual = new ArrayList<>();
        for (CardDownloadData card : downloadList) {
            actual.add(source.generateCardUrl(card).getBaseUrl());
        }
        Assert.assertEquals(expected, actual);
    }

    private static String imageLink(String set, String number, String lang) {
        return CDN + "display/front/" + set + "-" + number + "-" + lang + ".webp";
    }

    private static String bulkCard(String name, String set, String number, String lang, String imageStatus) {
        Map<String, String> imageUris = new LinkedHashMap<>();
        for (String quality : Arrays.asList("thumb", "grid", "display")) {
            imageUris.put(quality, CDN + quality + "/front/" + set + "-" + number + "-" + lang + ".webp");
        }
        Map<String, Object> json = new LinkedHashMap<>();
        json.put("id", UUID.randomUUID().toString());
        json.put("name", name);
        json.put("set", set);
        json.put("collector_number", number);
        json.put("lang", lang);
        json.put("layout", "normal");
        json.put("image_status", imageStatus);
        json.put("image_uris", imageUris);
        return new Gson().toJson(json);
    }

    private void writeBulkData(List<String> lines) throws Exception {
        // fresh file - no download
        File file = new File(imagesDir, "downloading" + File.separator + "scryfall_bulk_cards.jsonl");
        Assert.assertTrue(file.getParentFile().mkdirs());
        Files.write(file.toPath(), lines, StandardCharsets.UTF_8);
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

    private static void deleteFolder(File folder) {
        File[] files = folder.listFiles();
        if (files != null) {
            for (File file : files) {
                if (file.isDirectory()) {
                    deleteFolder(file);
                } else {
                    file.delete();
                }
            }
        }
        folder.delete();
    }

    private static class TestServiceInfo implements DownloadServiceInfo {

        private final Object sync = new Object();

        @Override
        public boolean isNeedCancel() {
            return false;
        }

        @Override
        public void incErrorCount() {
            Assert.fail("unexpected error on prepare");
        }

        @Override
        public void stopOnRateLimit(String url, String retryAfter) {
            Assert.fail("unexpected api call on prepare: " + url);
        }

        @Override
        public void updateGlobalMessage(String text) {
        }

        @Override
        public void updateProgressMessage(String text) {
        }

        @Override
        public void updateProgressMessage(String text, int progressCurrent, int progressNeed) {
        }

        @Override
        public Object getSync() {
            return sync;
        }
    }
}
