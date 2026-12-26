package org.mage.plugins.card.dl.sources;

import org.apache.log4j.Logger;
import org.mage.plugins.card.dl.DownloadServiceInfo;
import org.mage.plugins.card.images.CardDownloadData;
import org.mage.plugins.card.images.storage.ImageStorage;
import org.mage.plugins.card.utils.CardImageUtils;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Images: CardImageSource adapter backed by an existing local ImageStorage
 * <p>
 * Enables reusing the shared ImageTransferService pipeline for offline collection operations:
 * - ZIP <-> Folders storage conversion
 * - moving, copying, or merging local collections
 * - offline WebP / PNG -> JPG format conversion
 * <p>
 * Reads image bytes directly via readDirectImageBytes() without HTTP requests or temp files.
 *
 * @author JayDi85
 */
public class StorageImageSource implements CardImageSource {

    private static final Logger LOGGER = Logger.getLogger(StorageImageSource.class);
    private static final float DEFAULT_AVERAGE_SIZE_KB = 85.0f;

    private final ImageStorage sourceStorage;

    public StorageImageSource(ImageStorage sourceStorage) {
        if (sourceStorage == null) {
            throw new IllegalArgumentException("Source ImageStorage must not be null");
        }
        this.sourceStorage = sourceStorage;
    }

    public ImageStorage getSourceStorage() {
        return sourceStorage;
    }

    @Override
    public CardImageUrls generateCardUrl(CardDownloadData card) {
        // Local storage source serves bytes directly via readDirectImageBytes()
        return null;
    }

    @Override
    public CardImageUrls generateTokenUrl(CardDownloadData card) {
        // Local storage source serves bytes directly via readDirectImageBytes()
        return null;
    }

    @Override
    public boolean prepareDownloadList(DownloadServiceInfo downloadServiceInfo, List<CardDownloadData> downloadList) {
        return true;
    }

    @Override
    public String getSourceName() {
        return "Local storage (" + sourceStorage.getType().getCode() + ": " + sourceStorage.getRootPath() + ")";
    }

    @Override
    public float getAverageSizeKb() {
        return DEFAULT_AVERAGE_SIZE_KB;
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
    public boolean isLocalStorageSource() {
        return true;
    }

    @Override
    public byte[] readDirectImageBytes(CardDownloadData card) throws IOException {
        if (card == null) {
            return null;
        }
        return sourceStorage.readBytes(card);
    }

    public boolean hasImage(CardDownloadData card) {
        return card != null && sourceStorage.exists(card);
    }

    @Override
    public List<String> getSupportedSets() {
        try {
            Set<String> keys = sourceStorage.listContainerKeys();
            List<String> sets = new ArrayList<>();
            for (String key : keys) {
                if (!ImageStorage.TOKENS_CONTAINER_KEY.equalsIgnoreCase(key)) {
                    sets.add(key);
                }
            }
            return sets;
        } catch (IOException e) {
            LOGGER.warn("Can't list sets from local storage " + sourceStorage.getRootPath() + ": " + e.getMessage());
            return new ArrayList<>();
        }
    }

    @Override
    public boolean isCardImageProvided(String setCode, String cardName) {
        if (setCode == null || setCode.trim().isEmpty()) {
            return false;
        }
        String normalizedSet = CardImageUtils.fixSetNameForWindows(setCode.trim().toUpperCase(Locale.ENGLISH));
        for (String existingSet : getSupportedSets()) {
            if (existingSet.equalsIgnoreCase(normalizedSet)) {
                return true;
            }
        }
        return false;
    }

    @Override
    public boolean isTokenImageProvided(String setCode, String cardName, Integer tokenNumber) {
        try {
            for (String key : sourceStorage.listContainerKeys()) {
                if (ImageStorage.TOKENS_CONTAINER_KEY.equalsIgnoreCase(key)) {
                    return true;
                }
            }
        } catch (IOException e) {
            LOGGER.warn("Can't check TOK container in local storage " + sourceStorage.getRootPath() + ": " + e.getMessage());
        }
        return false;
    }
}
