package org.mage.plugins.card.dl.sources;

import mage.client.util.CardLanguage;
import org.mage.plugins.card.dl.DownloadServiceInfo;
import org.mage.plugins.card.images.CardDownloadData;

import java.io.IOException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * @author North, JayDi85
 */
public interface CardImageSource {

    CardImageUrls generateCardUrl(CardDownloadData card) throws Exception;

    CardImageUrls generateTokenUrl(CardDownloadData card) throws Exception;

    boolean prepareDownloadList(DownloadServiceInfo downloadServiceInfo, List<CardDownloadData> downloadList);

    String getSourceName();

    float getAverageSizeKb();

    boolean isCardSource();

    boolean isTokenSource();

    /**
     * File extension of the downloaded images, must match the real image data
     * (images are saved as is, without any transcode)
     */
    default String getImageExtension() {
        return ".jpg";
    }

    default boolean isLanguagesSupport() {
        return false;
    }

    default void setCurrentLanguage(CardLanguage cardLanguage) {
    }

    default CardLanguage getCurrentLanguage() {
        return CardLanguage.ENGLISH;
    }

    /**
     * Timeout before each http request (must use for services with rate limits)
     */
    default void doPause(String fullUrl) {
        // nothing
    }

    /**
     * Set additional headers like user agent, referer, cookies, etc
     */
    default Map<String, String> getHttpRequestHeaders(String fullUrl) {
        return new LinkedHashMap<>();
    }

    default List<String> getSupportedSets() {
        return new ArrayList<>();
    }


    boolean isCardImageProvided(String setCode, String cardName);

    default boolean isTokenImageProvided(String setCode, String cardName, Integer tokenNumber) {
        return false;
    }

    /**
     * True when this source can fetch a single missing card on demand during gameplay (e.g. Scryfall).
     */
    default boolean isOnlineSingleCardFetchSupported() {
        return false;
    }

    /**
     * True when this source reads directly from a local ImageStorage instead of HTTP URLs (e.g. StorageImageSource).
     */
    default boolean isLocalStorageSource() {
        return false;
    }

    /**
     * Read raw image bytes directly from a local source without HTTP requests.
     *
     * @return raw image bytes, or null if not supported or missing
     */
    default byte[] readDirectImageBytes(CardDownloadData card) throws IOException {
        return null;
    }

    default void onFinished() {
        // cleanup temp resources
    }
}
