package org.mage.plugins.card.images;

import javax.imageio.IIOImage;
import javax.imageio.ImageIO;
import javax.imageio.ImageWriteParam;
import javax.imageio.ImageWriter;
import javax.imageio.stream.ImageOutputStream;
import javax.imageio.stream.MemoryCacheImageOutputStream;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.Iterator;

/**
 * Pure-Java image validation and format converter for storage saving and migration.
 * <p>
 * Supports keeping original validated bytes (AUTO) or converting WebP / PNG to opaque JPG
 * with a black background for transparent pixels. Encoding to WebP is intentionally rejected
 * because the bundled TwelveMonkeys WebP plugin is decode-only.
 *
 * @author JayDi85
 */
public final class ImageConverter {

    public static final float DEFAULT_JPG_QUALITY = 0.90f;
    public static final Color ALPHA_BACKGROUND_COLOR = Color.BLACK;

    private ImageConverter() {
    }

    /**
     * Result of preparing image bytes for storage according to an ImageFormatPolicy.
     */
    public static final class ConvertedImage {
        private final byte[] data;
        private final ImageFormat format;
        private final boolean converted;

        public ConvertedImage(byte[] data, ImageFormat format, boolean converted) {
            if (data == null || format == null) {
                throw new IllegalArgumentException("Image data and format must not be null");
            }
            this.data = data;
            this.format = format;
            this.converted = converted;
        }

        public byte[] getData() {
            return data;
        }

        public ImageFormat getFormat() {
            return format;
        }

        public boolean isConverted() {
            return converted;
        }
    }

    /**
     * Validate raw image bytes and prepare them for saving under the given format policy.
     * Uses DEFAULT_JPG_QUALITY when JPEG conversion is required.
     *
     * @throws IOException if the input is not a valid decodable image or encoding fails
     */
    public static ConvertedImage prepareForStorage(byte[] rawBytes, ImageFormatPolicy policy) throws IOException {
        return prepareForStorage(rawBytes, policy, DEFAULT_JPG_QUALITY);
    }

    /**
     * Validate raw image bytes and prepare them for saving under the given format policy.
     * Existing valid JPG bytes are returned unchanged under ImageFormatPolicy.JPG to avoid generation loss.
     *
     * @throws IOException if the input is not a valid decodable image or encoding fails
     */
    public static ConvertedImage prepareForStorage(byte[] rawBytes, ImageFormatPolicy policy, float jpgQuality) throws IOException {
        validateQuality(jpgQuality);
        ImageFormatPolicy effectivePolicy = policy == null ? ImageFormatPolicy.AUTO : policy;
        ImageFormat detected = ImageFormat.detect(rawBytes);
        if (detected == null) {
            throw new IOException("Unsupported or invalid image data");
        }

        // Always decode once to reject corrupted/truncated payloads before writing to storage
        BufferedImage decoded = ImageFormat.decode(rawBytes);

        if (effectivePolicy == ImageFormatPolicy.AUTO) {
            return new ConvertedImage(rawBytes, detected, false);
        }

        if (effectivePolicy == ImageFormatPolicy.JPG) {
            if (detected == ImageFormat.JPG) {
                return new ConvertedImage(rawBytes, ImageFormat.JPG, false);
            }
            byte[] jpgBytes = encodeAsJpg(decoded, jpgQuality);
            return new ConvertedImage(jpgBytes, ImageFormat.JPG, true);
        }

        throw new UnsupportedOperationException("Unsupported image format policy: " + effectivePolicy);
    }

    /**
     * Convert validated raw image bytes to the requested target format.
     *
     * @throws UnsupportedOperationException if targetFormat is WEBP (no pure-Java WebP encoder)
     * @throws IOException                   if input data is invalid or encoding fails
     */
    public static byte[] convertTo(byte[] rawBytes, ImageFormat targetFormat, float quality) throws IOException {
        if (targetFormat == null) {
            throw new IllegalArgumentException("Target image format must not be null");
        }
        switch (targetFormat) {
            case JPG:
                return convertToJpg(rawBytes, quality);
            case PNG:
                return encodeAsPng(ImageFormat.decode(rawBytes));
            case WEBP:
                throw new UnsupportedOperationException("Encoding to WEBP is not supported (read-only WebP plugin)");
            default:
                throw new UnsupportedOperationException("Unsupported target image format: " + targetFormat);
        }
    }

    /**
     * Convert validated raw image bytes (WebP, PNG, or JPG) to JPEG using DEFAULT_JPG_QUALITY.
     */
    public static byte[] convertToJpg(byte[] rawBytes) throws IOException {
        return convertToJpg(rawBytes, DEFAULT_JPG_QUALITY);
    }

    /**
     * Convert validated raw image bytes (WebP, PNG, or JPG) to JPEG with explicit quality (0.0, 1.0].
     */
    public static byte[] convertToJpg(byte[] rawBytes, float quality) throws IOException {
        validateQuality(quality);
        BufferedImage decoded = ImageFormat.decode(rawBytes);
        return encodeAsJpg(decoded, quality);
    }

    /**
     * Encode an in-memory BufferedImage as opaque JPEG, flattening alpha onto ALPHA_BACKGROUND_COLOR (black).
     */
    public static byte[] encodeAsJpg(BufferedImage source, float quality) throws IOException {
        validateQuality(quality);
        if (source == null || source.getWidth() <= 0 || source.getHeight() <= 0) {
            throw new IOException("Source image is null or empty");
        }

        BufferedImage rgbImage = toOpaqueRgb(source);

        Iterator<ImageWriter> writers = ImageIO.getImageWritersByFormatName("jpg");
        if (!writers.hasNext()) {
            throw new IOException("No JPEG ImageIO writer available");
        }

        ImageWriter writer = writers.next();
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        try (ImageOutputStream ios = new MemoryCacheImageOutputStream(baos)) {
            writer.setOutput(ios);
            ImageWriteParam param = writer.getDefaultWriteParam();
            if (param.canWriteCompressed()) {
                param.setCompressionMode(ImageWriteParam.MODE_EXPLICIT);
                param.setCompressionQuality(quality);
            }
            writer.write(null, new IIOImage(rgbImage, null, null), param);
            ios.flush();
        } finally {
            writer.dispose();
        }
        return baos.toByteArray();
    }

    private static byte[] encodeAsPng(BufferedImage source) throws IOException {
        if (source == null || source.getWidth() <= 0 || source.getHeight() <= 0) {
            throw new IOException("Source image is null or empty");
        }
        Iterator<ImageWriter> writers = ImageIO.getImageWritersByFormatName("png");
        if (!writers.hasNext()) {
            throw new IOException("No PNG ImageIO writer available");
        }
        ImageWriter writer = writers.next();
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        try (ImageOutputStream ios = new MemoryCacheImageOutputStream(baos)) {
            writer.setOutput(ios);
            writer.write(null, new IIOImage(source, null, null), null);
            ios.flush();
        } finally {
            writer.dispose();
        }
        return baos.toByteArray();
    }

    private static BufferedImage toOpaqueRgb(BufferedImage source) {
        if (source.getType() == BufferedImage.TYPE_INT_RGB && !source.getColorModel().hasAlpha()) {
            return source;
        }
        BufferedImage rgb = new BufferedImage(source.getWidth(), source.getHeight(), BufferedImage.TYPE_INT_RGB);
        Graphics2D g2 = rgb.createGraphics();
        try {
            g2.setColor(ALPHA_BACKGROUND_COLOR);
            g2.fillRect(0, 0, rgb.getWidth(), rgb.getHeight());
            g2.drawImage(source, 0, 0, null);
        } finally {
            g2.dispose();
        }
        return rgb;
    }

    private static void validateQuality(float quality) {
        if (Float.isNaN(quality) || quality <= 0.0f || quality > 1.0f) {
            throw new IllegalArgumentException("JPEG quality must be in (0.0, 1.0], got: " + quality);
        }
    }
}
