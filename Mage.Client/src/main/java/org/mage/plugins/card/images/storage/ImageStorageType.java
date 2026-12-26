package org.mage.plugins.card.images.storage;

import java.util.Locale;

/**
 * Images: container type for storing card and token images on disk
 * <p>
 * Supported container types:
 * - FOLDER: individual image files inside per-set folders
 * - ZIP: one .zip archive per set (and TOK.zip for tokens)
 *
 * @author JayDi85
 */
public enum ImageStorageType {

    FOLDER("folder", "Folders", "Folders (separate image files)"),
    ZIP("zip", "ZIP", "ZIP archives (one .zip per set)");

    private final String code;
    private final String shortDisplayName;
    private final String displayName;

    ImageStorageType(String code, String shortDisplayName, String displayName) {
        this.code = code;
        this.shortDisplayName = shortDisplayName;
        this.displayName = displayName;
    }

    public String getCode() {
        return code;
    }

    public String getShortDisplayName() {
        return shortDisplayName;
    }

    public String getDisplayName() {
        return displayName;
    }

    public boolean isZip() {
        return this == ZIP;
    }

    public static ImageStorageType fromSaveToZipFlag(boolean saveToZip) {
        return saveToZip ? ZIP : FOLDER;
    }

    /**
     * Parse storage type from persisted code ("folder" or "zip"), returning null if unset or unknown.
     */
    public static ImageStorageType fromCode(String code) {
        if (code == null || code.trim().isEmpty()) {
            return null;
        }
        String normalized = code.trim().toLowerCase(Locale.ENGLISH);
        for (ImageStorageType type : values()) {
            if (type.code.equals(normalized)) {
                return type;
            }
        }
        return null;
    }

    /**
     * Parse storage type from persisted code, falling back to defaultType if unset or unknown.
     */
    public static ImageStorageType fromCode(String code, ImageStorageType defaultType) {
        ImageStorageType parsed = fromCode(code);
        return parsed != null ? parsed : defaultType;
    }
}
