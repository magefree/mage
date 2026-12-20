package org.mage.plugins.card.images;

import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.stream.ImageInputStream;
import javax.imageio.stream.MemoryCacheImageInputStream;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.util.Arrays;
import java.util.Collections;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.atomic.AtomicReference;

/**
 * Supported card image file formats with magic-byte detection and validation.
 *
 * @author JayDi85
 */
public enum ImageFormat {

    WEBP(".webp", "webp", ".webp"),
    JPG(".jpg", "jpg", ".jpg", ".jpeg"),
    PNG(".png", "png", ".png");

    private static final List<ImageFormat> LOAD_PREFERENCE_ORDER =
            Collections.unmodifiableList(Arrays.asList(WEBP, JPG, PNG));

    private static final byte[] PNG_SIGNATURE = new byte[]{
            (byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A
    };

    private final String extension;
    private final String formatName;
    private final List<String> matchedExtensions;

    ImageFormat(String extension, String formatName, String... matchedExtensions) {
        this.extension = extension;
        this.formatName = formatName;
        this.matchedExtensions = Collections.unmodifiableList(Arrays.asList(matchedExtensions));
    }

    /**
     * Canonical lowercase file extension with leading dot (e.g. ".webp", ".jpg", ".png").
     */
    public String getExtension() {
        return extension;
    }

    /**
     * Short format name suitable for ImageIO, logs, and config values.
     */
    public String getFormatName() {
        return formatName;
    }

    /**
     * All lowercase file extensions recognized as this format (e.g. ".jpg" and ".jpeg" for JPG).
     */
    public List<String> getMatchedExtensions() {
        return matchedExtensions;
    }

    public boolean matchesExtension(String pathOrName) {
        if (pathOrName == null || pathOrName.isEmpty()) {
            return false;
        }
        String lower = pathOrName.toLowerCase(Locale.ENGLISH);
        for (String ext : matchedExtensions) {
            if (lower.endsWith(ext)) {
                return true;
            }
        }
        return false;
    }

    /**
     * Resolve format by file path or filename extension (case-insensitive).
     *
     * @return matching format or null if extension is unknown
     */
    public static ImageFormat fromExtension(String pathOrName) {
        if (pathOrName == null || pathOrName.isEmpty()) {
            return null;
        }
        for (ImageFormat format : values()) {
            if (format.matchesExtension(pathOrName)) {
                return format;
            }
        }
        return null;
    }

    /**
     * Resolve format by short name (e.g. "webp", "jpg", "jpeg", "png").
     *
     * @return matching format or null if unknown
     */
    public static ImageFormat fromName(String name) {
        if (name == null || name.isEmpty()) {
            return null;
        }
        String lower = name.trim().toLowerCase(Locale.ENGLISH);
        if ("jpeg".equals(lower)) {
            return JPG;
        }
        for (ImageFormat format : values()) {
            if (format.formatName.equals(lower)) {
                return format;
            }
        }
        return null;
    }

    /**
     * Preferred lookup order when loading card images from mixed collections.
     */
    public static List<ImageFormat> getLoadPreferenceOrder() {
        return LOAD_PREFERENCE_ORDER;
    }

    /**
     * Detect actual image format by inspecting magic bytes (ignores file extensions).
     *
     * @return detected format, or null for empty, HTML/JSON, truncated headers, or unsupported data
     */
    public static ImageFormat detect(byte[] data) {
        return data == null ? null : detect(data, data.length);
    }

    /**
     * Detect actual image format from the first length bytes of data.
     *
     * @return detected format, or null if unrecognized
     */
    public static ImageFormat detect(byte[] data, int length) {
        if (data == null || length <= 0) {
            return null;
        }
        int len = Math.min(length, data.length);

        // WebP: RIFF <4-byte size> WEBP (VP8 / VP8L / VP8X)
        if (len >= 16
                && data[0] == 'R' && data[1] == 'I' && data[2] == 'F' && data[3] == 'F'
                && data[8] == 'W' && data[9] == 'E' && data[10] == 'B' && data[11] == 'P'
                && data[12] == 'V' && data[13] == 'P' && data[14] == '8'
                && (data[15] == ' ' || data[15] == 'L' || data[15] == 'X')) {
            long riffSize = ((long) (data[4] & 0xFF))
                    | (((long) (data[5] & 0xFF)) << 8)
                    | (((long) (data[6] & 0xFF)) << 16)
                    | (((long) (data[7] & 0xFF)) << 24);
            if (riffSize >= 8) {
                return WEBP;
            }
        }

        // JPEG: SOI (FF D8) followed by a marker prefix (FF)
        if (len >= 3
                && data[0] == (byte) 0xFF
                && data[1] == (byte) 0xD8
                && data[2] == (byte) 0xFF) {
            return JPG;
        }

        // PNG: standard 8-byte signature
        if (len >= PNG_SIGNATURE.length) {
            boolean matches = true;
            for (int i = 0; i < PNG_SIGNATURE.length; i++) {
                if (data[i] != PNG_SIGNATURE[i]) {
                    matches = false;
                    break;
                }
            }
            if (matches) {
                return PNG;
            }
        }

        return null;
    }

    /**
     * Validate magic bytes and fully decode image data via ImageIO.
     * Rejects empty, non-image (HTML/JSON), corrupted, or truncated payloads.
     *
     * @throws IOException if the data is not a valid decodable image in a supported format
     */
    public static BufferedImage decode(byte[] data) throws IOException {
        ImageFormat format = detect(data);
        if (format == null) {
            throw new IOException("Unsupported or invalid image header");
        }

        // For RIFF/WebP verify complete container length upfront so truncated payloads fail cleanly
        if (format == WEBP) {
            long riffSize = ((long) (data[4] & 0xFF))
                    | (((long) (data[5] & 0xFF)) << 8)
                    | (((long) (data[6] & 0xFF)) << 16)
                    | (((long) (data[7] & 0xFF)) << 24);
            if (data.length < riffSize + 8) {
                throw new IOException("Truncated WEBP image data (expected at least " + (riffSize + 8)
                        + " bytes, got " + data.length + ")");
            }
        }

        try (ImageInputStream iis = new MemoryCacheImageInputStream(new ByteArrayInputStream(data))) {
            Iterator<ImageReader> readers = ImageIO.getImageReaders(iis);
            if (!readers.hasNext()) {
                throw new IOException("No ImageIO reader available for " + format);
            }
            ImageReader reader = readers.next();
            AtomicReference<String> fatalWarning = new AtomicReference<>();
            reader.addIIOReadWarningListener((source, warning) -> {
                if (warning != null) {
                    String lower = warning.toLowerCase(Locale.ENGLISH);
                    if (lower.contains("premature end") || lower.contains("truncated")) {
                        fatalWarning.compareAndSet(null, warning);
                    }
                }
            });
            try {
                reader.setInput(iis, true, true);
                BufferedImage image = reader.read(0);
                if (fatalWarning.get() != null) {
                    throw new IOException("Truncated " + format + " image data: " + fatalWarning.get());
                }
                if (image == null || image.getWidth() <= 0 || image.getHeight() <= 0) {
                    throw new IOException("Can't decode " + format + " image (empty result)");
                }
                return image;
            } finally {
                reader.dispose();
            }
        } catch (IOException e) {
            throw e;
        } catch (RuntimeException e) {
            throw new IOException("Can't decode " + format + " image: " + e.getMessage(), e);
        }
    }

    /**
     * Check whether the given bytes represent a valid, decodable image in a supported format.
     */
    public static boolean isValidImage(byte[] data) {
        try {
            decode(data);
            return true;
        } catch (IOException e) {
            return false;
        }
    }
}
