package org.mage.plugins.card.images;

import org.junit.Assert;
import org.junit.Test;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Base64;
import javax.imageio.ImageIO;

/**
 * Unit tests for ImageFormat detection, extension mapping, ImageIO/WebP decoding,
 * truncated/corrupted payload rejection, and ImageFormatPolicy parsing.
 *
 * @author JayDi85
 */
public class ImageFormatTest {

    // Real 8x8 WebP images generated with libwebp (top half red (220,40,30), bottom half blue (30,60,220);
    // alpha variants have top-left (x<4,y<4) transparent a=0, bottom-left (x<4,y>=4) translucent a=128,
    // right half (x>=4) opaque a=255).
    static final String WEBP_VP8_LOSSY_RGB_B64 =
            "UklGRloAAABXRUJQVlA4IE4AAACwAwCdASoIAAgAAMASJagCdLoB+AEsA/gH4AXf/dgH8ABq5xdmgAD++b/32dNH/z1OHRTMxpcE3/dAn/ugT/6tWKrS/y1YqtL/GkfKaAA=";
    static final String WEBP_VP8X_LOSSY_ALPHA_B64 =
            "UklGRo4AAABXRUJQVlA4WAoAAAAQAAAABwAABwAAQUxQSBgAAAABFyAQSFKffI2ICAeBAGHSpE4REf0PfBdWUDggUAAAALADAJ0BKggACAAAwBIlqAJ0ugH4ASwD+AfgBd/92AfwAFcsHjlAAP79nrfzhRTf+epw6KZmNLgm/7oE/90Cf/VqxVaX+WrFVpf40j5TQAAA";
    static final String WEBP_VP8L_LOSSLESS_RGB_B64 =
            "UklGRiQAAABXRUJQVlA4TBcAAAAvB8ABAA9wCpQLcd/Dd/5jCfMf0f+ABwA=";
    static final String WEBP_VP8L_LOSSLESS_ALPHA_B64 =
            "UklGRkIAAABXRUJQVlA4TDYAAAAvB8ABEB8gEEhxEEMsEEhi2x9hGIFAEsn+FLMJCIquWy7gu4agoG0bpiRLsiTfBiKi/wF+6wM=";

    static byte[] decodeBase64(String b64) {
        return Base64.getDecoder().decode(b64);
    }

    static byte[] createJpgBytes(int width, int height) throws IOException {
        BufferedImage img = createGradientImage(width, height, false);
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        Assert.assertTrue(ImageIO.write(img, "jpg", baos));
        return baos.toByteArray();
    }

    static byte[] createPngBytes(int width, int height, boolean withAlpha) throws IOException {
        BufferedImage img = withAlpha ? createAlphaQuadrantImage(width, height) : createGradientImage(width, height, false);
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        Assert.assertTrue(ImageIO.write(img, "png", baos));
        return baos.toByteArray();
    }

    static BufferedImage createGradientImage(int width, int height, boolean withAlpha) {
        BufferedImage img = new BufferedImage(width, height,
                withAlpha ? BufferedImage.TYPE_INT_ARGB : BufferedImage.TYPE_INT_RGB);
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                int r = (x * 255) / Math.max(1, width - 1);
                int g = (y * 255) / Math.max(1, height - 1);
                int b = ((x + y) * 127) / Math.max(1, width + height - 2);
                int rgb = withAlpha
                        ? ((255 << 24) | (r << 16) | (g << 8) | b)
                        : ((r << 16) | (g << 8) | b);
                img.setRGB(x, y, rgb);
            }
        }
        return img;
    }

    static BufferedImage createAlphaQuadrantImage(int width, int height) {
        BufferedImage img = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2 = img.createGraphics();
        try {
            // Top-left: fully transparent
            g2.setColor(new Color(220, 40, 30, 0));
            g2.fillRect(0, 0, width / 2, height / 2);
            // Top-right: opaque red
            g2.setColor(new Color(220, 40, 30, 255));
            g2.fillRect(width / 2, 0, width - width / 2, height / 2);
            // Bottom-left: semi-transparent blue
            g2.setColor(new Color(30, 60, 220, 128));
            g2.fillRect(0, height / 2, width / 2, height - height / 2);
            // Bottom-right: opaque blue
            g2.setColor(new Color(30, 60, 220, 255));
            g2.fillRect(width / 2, height / 2, width - width / 2, height - height / 2);
        } finally {
            g2.dispose();
        }
        return img;
    }

    @Test
    public void test_ExtensionAndNameMapping() {
        Assert.assertEquals(ImageFormat.WEBP, ImageFormat.fromExtension("Lightning Bolt.full.webp"));
        Assert.assertEquals(ImageFormat.WEBP, ImageFormat.fromExtension("SET/CARD.FULL.WEBP"));
        Assert.assertEquals(ImageFormat.JPG, ImageFormat.fromExtension("Lightning Bolt.full.jpg"));
        Assert.assertEquals(ImageFormat.JPG, ImageFormat.fromExtension("Lightning Bolt.full.JPG"));
        Assert.assertEquals(ImageFormat.JPG, ImageFormat.fromExtension("photo.jpeg"));
        Assert.assertEquals(ImageFormat.JPG, ImageFormat.fromExtension("photo.JPEG"));
        Assert.assertEquals(ImageFormat.PNG, ImageFormat.fromExtension("token.full.png"));
        Assert.assertEquals(ImageFormat.PNG, ImageFormat.fromExtension("TOKEN.PNG"));

        Assert.assertNull(ImageFormat.fromExtension(null));
        Assert.assertNull(ImageFormat.fromExtension(""));
        Assert.assertNull(ImageFormat.fromExtension("card.gif"));
        Assert.assertNull(ImageFormat.fromExtension("last-download.log"));
        Assert.assertNull(ImageFormat.fromExtension("card_without_extension"));

        Assert.assertTrue(ImageFormat.JPG.matchesExtension("a.jpeg"));
        Assert.assertFalse(ImageFormat.WEBP.matchesExtension("a.jpg"));
        Assert.assertFalse(ImageFormat.PNG.matchesExtension(null));

        Assert.assertEquals(ImageFormat.WEBP, ImageFormat.fromName("webp"));
        Assert.assertEquals(ImageFormat.WEBP, ImageFormat.fromName(" WEBP "));
        Assert.assertEquals(ImageFormat.JPG, ImageFormat.fromName("jpg"));
        Assert.assertEquals(ImageFormat.JPG, ImageFormat.fromName("JPEG"));
        Assert.assertEquals(ImageFormat.PNG, ImageFormat.fromName("png"));
        Assert.assertNull(ImageFormat.fromName(null));
        Assert.assertNull(ImageFormat.fromName(""));
        Assert.assertNull(ImageFormat.fromName("gif"));

        Assert.assertEquals(
                Arrays.asList(ImageFormat.WEBP, ImageFormat.JPG, ImageFormat.PNG),
                ImageFormat.getLoadPreferenceOrder()
        );
    }

    @Test
    public void test_DetectMagicBytes_PositiveAndNegative() throws Exception {
        byte[] vp8 = decodeBase64(WEBP_VP8_LOSSY_RGB_B64);
        byte[] vp8x = decodeBase64(WEBP_VP8X_LOSSY_ALPHA_B64);
        byte[] vp8l = decodeBase64(WEBP_VP8L_LOSSLESS_RGB_B64);
        byte[] vp8lAlpha = decodeBase64(WEBP_VP8L_LOSSLESS_ALPHA_B64);
        byte[] jpg = createJpgBytes(8, 8);
        byte[] png = createPngBytes(8, 8, false);

        Assert.assertEquals(ImageFormat.WEBP, ImageFormat.detect(vp8));
        Assert.assertEquals(ImageFormat.WEBP, ImageFormat.detect(vp8x));
        Assert.assertEquals(ImageFormat.WEBP, ImageFormat.detect(vp8l));
        Assert.assertEquals(ImageFormat.WEBP, ImageFormat.detect(vp8lAlpha));
        Assert.assertEquals(ImageFormat.WEBP, ImageFormat.detect(vp8, 16));
        Assert.assertEquals(ImageFormat.JPG, ImageFormat.detect(jpg));
        Assert.assertEquals(ImageFormat.JPG, ImageFormat.detect(jpg, 3));
        Assert.assertEquals(ImageFormat.PNG, ImageFormat.detect(png));
        Assert.assertEquals(ImageFormat.PNG, ImageFormat.detect(png, 8));

        // Negative cases: null, empty, truncated headers, non-supported formats, HTML/JSON error pages
        Assert.assertNull(ImageFormat.detect(null));
        Assert.assertNull(ImageFormat.detect(new byte[0]));
        Assert.assertNull(ImageFormat.detect(vp8, 0));
        Assert.assertNull(ImageFormat.detect(vp8, 12));
        Assert.assertNull(ImageFormat.detect(jpg, 2));
        Assert.assertNull(ImageFormat.detect(png, 7));
        Assert.assertNull(ImageFormat.detect("<html><body>404 Not Found</body></html>".getBytes(StandardCharsets.UTF_8)));
        Assert.assertNull(ImageFormat.detect("{\"object\":\"error\",\"status\":404}".getBytes(StandardCharsets.UTF_8)));
        Assert.assertNull(ImageFormat.detect("GIF89a\u0001\u0000\u0001\u0000".getBytes(StandardCharsets.ISO_8859_1)));

        // RIFF WEBP with invalid chunk FourCC must not be detected as WebP
        byte[] badWebpChunk = Arrays.copyOf(vp8, vp8.length);
        badWebpChunk[15] = 'Z';
        Assert.assertNull(ImageFormat.detect(badWebpChunk));

        // RIFF WEBP with invalid tiny RIFF size (< 8) must not be detected as WebP
        byte[] tinyRiffSize = Arrays.copyOf(vp8, vp8.length);
        tinyRiffSize[4] = 4;
        tinyRiffSize[5] = 0;
        tinyRiffSize[6] = 0;
        tinyRiffSize[7] = 0;
        Assert.assertNull(ImageFormat.detect(tinyRiffSize));
    }

    @Test
    public void test_Decode_RealWebpVariantsAndJpgAndPng() throws Exception {
        byte[][] webpVariants = new byte[][]{
                decodeBase64(WEBP_VP8_LOSSY_RGB_B64),
                decodeBase64(WEBP_VP8X_LOSSY_ALPHA_B64),
                decodeBase64(WEBP_VP8L_LOSSLESS_RGB_B64),
                decodeBase64(WEBP_VP8L_LOSSLESS_ALPHA_B64)
        };

        for (byte[] webp : webpVariants) {
            Assert.assertTrue("WebP variant should be valid", ImageFormat.isValidImage(webp));
            BufferedImage img = ImageFormat.decode(webp);
            Assert.assertEquals(8, img.getWidth());
            Assert.assertEquals(8, img.getHeight());
            // Top-right pixel (6, 1) is opaque red in all 4 variants
            int topRight = img.getRGB(6, 1);
            int r = (topRight >> 16) & 0xFF;
            int g = (topRight >> 8) & 0xFF;
            int b = topRight & 0xFF;
            Assert.assertTrue("Expected red pixel at (6,1), got rgb=" + r + "," + g + "," + b,
                    r > 170 && g < 90 && b < 90);
            // Bottom-right pixel (6, 6) is opaque blue in all 4 variants
            int bottomRight = img.getRGB(6, 6);
            int br = (bottomRight >> 16) & 0xFF;
            int bg = (bottomRight >> 8) & 0xFF;
            int bb = bottomRight & 0xFF;
            Assert.assertTrue("Expected blue pixel at (6,6), got rgb=" + br + "," + bg + "," + bb,
                    bb > 170 && br < 90 && bg < 110);
        }

        // Alpha WebP variants preserve alpha channel on top-left (1, 1)
        BufferedImage vp8xAlpha = ImageFormat.decode(decodeBase64(WEBP_VP8X_LOSSY_ALPHA_B64));
        Assert.assertEquals(0, (vp8xAlpha.getRGB(1, 1) >>> 24) & 0xFF);
        BufferedImage vp8lAlpha = ImageFormat.decode(decodeBase64(WEBP_VP8L_LOSSLESS_ALPHA_B64));
        Assert.assertEquals(0, (vp8lAlpha.getRGB(1, 1) >>> 24) & 0xFF);

        // JPG and PNG decode cleanly
        byte[] jpg = createJpgBytes(32, 24);
        Assert.assertTrue(ImageFormat.isValidImage(jpg));
        BufferedImage decodedJpg = ImageFormat.decode(jpg);
        Assert.assertEquals(32, decodedJpg.getWidth());
        Assert.assertEquals(24, decodedJpg.getHeight());

        byte[] png = createPngBytes(16, 16, true);
        Assert.assertTrue(ImageFormat.isValidImage(png));
        BufferedImage decodedPng = ImageFormat.decode(png);
        Assert.assertEquals(16, decodedPng.getWidth());
        Assert.assertEquals(16, decodedPng.getHeight());
        Assert.assertEquals(0, (decodedPng.getRGB(1, 1) >>> 24) & 0xFF);
    }

    @Test
    public void test_Decode_RejectsHtmlJsonTruncatedAndCorruptedData() throws Exception {
        // Null, empty, HTML, JSON
        Assert.assertFalse(ImageFormat.isValidImage(null));
        Assert.assertFalse(ImageFormat.isValidImage(new byte[0]));
        Assert.assertFalse(ImageFormat.isValidImage("<html><body>502 Bad Gateway</body></html>".getBytes(StandardCharsets.UTF_8)));
        Assert.assertFalse(ImageFormat.isValidImage("{\"status\":429,\"details\":\"rate limited\"}".getBytes(StandardCharsets.UTF_8)));

        // Truncated WebP (header declares full RIFF size, payload cut in half)
        byte[] validWebp = decodeBase64(WEBP_VP8_LOSSY_RGB_B64);
        byte[] truncatedWebp = Arrays.copyOf(validWebp, validWebp.length / 2);
        Assert.assertEquals(ImageFormat.WEBP, ImageFormat.detect(truncatedWebp));
        Assert.assertFalse("Truncated WebP must be rejected", ImageFormat.isValidImage(truncatedWebp));

        // Corrupted WebP (valid RIFF length, garbage VP8 bitstream)
        byte[] corruptedWebp = Arrays.copyOf(validWebp, validWebp.length);
        Arrays.fill(corruptedWebp, 20, corruptedWebp.length, (byte) 0xFF);
        Assert.assertEquals(ImageFormat.WEBP, ImageFormat.detect(corruptedWebp));
        Assert.assertFalse("Corrupted WebP payload must be rejected", ImageFormat.isValidImage(corruptedWebp));

        // Truncated JPEG (64x64 image cut mid-scan)
        byte[] validJpg = createJpgBytes(64, 64);
        byte[] truncatedJpg = Arrays.copyOf(validJpg, validJpg.length / 2);
        Assert.assertEquals(ImageFormat.JPG, ImageFormat.detect(truncatedJpg));
        Assert.assertFalse("Truncated JPEG must be rejected", ImageFormat.isValidImage(truncatedJpg));

        // Truncated JPEG missing EOI marker (last 2 bytes cut off)
        byte[] missingEoiJpg = Arrays.copyOf(validJpg, validJpg.length - 2);
        Assert.assertEquals(ImageFormat.JPG, ImageFormat.detect(missingEoiJpg));
        Assert.assertFalse("JPEG missing EOI marker must be rejected", ImageFormat.isValidImage(missingEoiJpg));

        // Corrupted JPEG (SOI + garbage)
        byte[] corruptedJpg = new byte[]{(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, 0x00, 0x11, 0x22, 0x33, 0x44};
        Assert.assertEquals(ImageFormat.JPG, ImageFormat.detect(corruptedJpg));
        Assert.assertFalse("Corrupted JPEG must be rejected", ImageFormat.isValidImage(corruptedJpg));

        // Truncated PNG (cut mid-file)
        byte[] validPng = createPngBytes(32, 32, false);
        byte[] truncatedPng = Arrays.copyOf(validPng, validPng.length / 2);
        Assert.assertEquals(ImageFormat.PNG, ImageFormat.detect(truncatedPng));
        Assert.assertFalse("Truncated PNG must be rejected", ImageFormat.isValidImage(truncatedPng));
    }

    @Test
    public void test_HasValidStructure_AcceptsValidAndPaddedImages_RejectsTruncatedPayloads() throws Exception {
        // User scenario: fast Deep Scan checks magic header plus format completeness markers (RIFF length,
        // JPG EOI FF D9, PNG IEND) to catch truncated downloads quickly without decoding pixels, while
        // never producing false positives on healthy or zero-padded real-world images.
        byte[] validWebp = decodeBase64(WEBP_VP8_LOSSY_RGB_B64);
        byte[] validWebpAlpha = decodeBase64(WEBP_VP8X_LOSSY_ALPHA_B64);
        byte[] validJpg = createJpgBytes(32, 32);
        byte[] validPng = createPngBytes(32, 32, true);

        Assert.assertTrue(ImageFormat.hasValidStructure(validWebp));
        Assert.assertTrue(ImageFormat.hasValidStructure(validWebpAlpha));
        Assert.assertTrue(ImageFormat.hasValidStructure(validJpg));
        Assert.assertTrue(ImageFormat.hasValidStructure(validPng));

        // Healthy JPEG and PNG with trailing zero-byte padding (seen in real-world encoders) must still pass
        byte[] paddedJpg = Arrays.copyOf(validJpg, validJpg.length + 12);
        byte[] paddedPng = Arrays.copyOf(validPng, validPng.length + 8);
        Assert.assertTrue("Padded JPEG with FF D9 inside tail window must pass", ImageFormat.hasValidStructure(paddedJpg));
        Assert.assertTrue("Padded PNG with IEND inside tail window must pass", ImageFormat.hasValidStructure(paddedPng));

        // Truncated WebP, JPEG, and PNG must all be rejected by fast structural check
        Assert.assertFalse("Truncated WebP must fail RIFF length check",
                ImageFormat.hasValidStructure(Arrays.copyOf(validWebp, validWebp.length - 4)));
        Assert.assertFalse("Truncated JPEG missing FF D9 must fail EOI check",
                ImageFormat.hasValidStructure(Arrays.copyOf(validJpg, validJpg.length - 2)));
        Assert.assertFalse("Truncated PNG missing IEND must fail trailer check",
                ImageFormat.hasValidStructure(Arrays.copyOf(validPng, validPng.length - 6)));
        Assert.assertFalse("HTML error payload must fail structural check",
                ImageFormat.hasValidStructure("<html><body>502</body></html>".getBytes(StandardCharsets.UTF_8)));
    }

    @Test
    public void test_ImageFormatPolicy_FromCode() {
        Assert.assertEquals(ImageFormatPolicy.AUTO, ImageFormatPolicy.fromCode("auto"));
        Assert.assertEquals(ImageFormatPolicy.AUTO, ImageFormatPolicy.fromCode(" AUTO "));
        Assert.assertEquals(ImageFormatPolicy.JPG, ImageFormatPolicy.fromCode("jpg"));
        Assert.assertEquals(ImageFormatPolicy.JPG, ImageFormatPolicy.fromCode(" JPG "));

        // Null, blank, or unknown values default safely to AUTO
        Assert.assertEquals(ImageFormatPolicy.AUTO, ImageFormatPolicy.fromCode(null));
        Assert.assertEquals(ImageFormatPolicy.AUTO, ImageFormatPolicy.fromCode(""));
        Assert.assertEquals(ImageFormatPolicy.AUTO, ImageFormatPolicy.fromCode("   "));
        Assert.assertEquals(ImageFormatPolicy.AUTO, ImageFormatPolicy.fromCode("webp"));
        Assert.assertEquals(ImageFormatPolicy.AUTO, ImageFormatPolicy.fromCode("unknown"));
    }
}
