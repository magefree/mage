package org.mage.plugins.card.images;

import java.util.Locale;

/**
 * Policy controlling the format used when saving downloaded or migrated card images.
 *
 * @author JayDi85
 */
public enum ImageFormatPolicy {

    /**
     * Save images in their detected source format without transcoding (e.g. WebP stays .webp, JPG stays .jpg).
     */
    AUTO("auto", "Auto (keep original format)"),

    /**
     * Save all images as JPEG (.jpg), converting WebP and PNG on the fly while preserving existing JPG bytes as-is.
     */
    JPG("jpg", "Always JPG (convert WebP / PNG to JPG)");

    private final String code;
    private final String description;

    ImageFormatPolicy(String code, String description) {
        this.code = code;
        this.description = description;
    }

    public String getCode() {
        return code;
    }

    public String getDescription() {
        return description;
    }

    /**
     * Resolve policy from persisted string code; defaults to AUTO on null or unknown values.
     */
    public static ImageFormatPolicy fromCode(String code) {
        if (code == null || code.trim().isEmpty()) {
            return AUTO;
        }
        String normalized = code.trim().toLowerCase(Locale.ENGLISH);
        for (ImageFormatPolicy policy : values()) {
            if (policy.code.equals(normalized)) {
                return policy;
            }
        }
        return AUTO;
    }
}
