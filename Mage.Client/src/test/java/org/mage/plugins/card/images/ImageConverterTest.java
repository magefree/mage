package org.mage.plugins.card.images;

import org.junit.Assert;
import org.junit.Test;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;

/**
 * Unit tests for ImageConverter storage preparation, WebP/PNG to JPG conversion,
 * black-background alpha flattening, and error handling.
 *
 * @author JayDi85
 */
public class ImageConverterTest {

    @Test
    public void test_PrepareForStorage_AutoKeepsOriginalBytesUnchanged() throws Exception {
        byte[] webp = ImageFormatTest.decodeBase64(ImageFormatTest.WEBP_VP8_LOSSY_RGB_B64);
        byte[] jpg = ImageFormatTest.createJpgBytes(16, 16);
        byte[] png = ImageFormatTest.createPngBytes(16, 16, true);

        ImageConverter.ConvertedImage resWebp = ImageConverter.prepareForStorage(webp, ImageFormatPolicy.AUTO);
        Assert.assertEquals(ImageFormat.WEBP, resWebp.getFormat());
        Assert.assertFalse(resWebp.isConverted());
        Assert.assertSame(webp, resWebp.getData());

        ImageConverter.ConvertedImage resJpg = ImageConverter.prepareForStorage(jpg, ImageFormatPolicy.AUTO);
        Assert.assertEquals(ImageFormat.JPG, resJpg.getFormat());
        Assert.assertFalse(resJpg.isConverted());
        Assert.assertSame(jpg, resJpg.getData());

        ImageConverter.ConvertedImage resPng = ImageConverter.prepareForStorage(png, ImageFormatPolicy.AUTO);
        Assert.assertEquals(ImageFormat.PNG, resPng.getFormat());
        Assert.assertFalse(resPng.isConverted());
        Assert.assertSame(png, resPng.getData());

        // Null policy defaults safely to AUTO
        ImageConverter.ConvertedImage resNullPolicy = ImageConverter.prepareForStorage(webp, null);
        Assert.assertEquals(ImageFormat.WEBP, resNullPolicy.getFormat());
        Assert.assertFalse(resNullPolicy.isConverted());
        Assert.assertSame(webp, resNullPolicy.getData());
    }

    @Test
    public void test_PrepareForStorage_JpgPolicyPreservesExistingJpgBytes() throws Exception {
        byte[] jpg = ImageFormatTest.createJpgBytes(32, 32);

        ImageConverter.ConvertedImage res = ImageConverter.prepareForStorage(jpg, ImageFormatPolicy.JPG);
        Assert.assertEquals(ImageFormat.JPG, res.getFormat());
        Assert.assertFalse("Existing JPG must not be re-encoded", res.isConverted());
        Assert.assertSame(jpg, res.getData());
    }

    @Test
    public void test_PrepareForStorage_JpgPolicyConvertsAllWebpVariantsAndFlattensAlphaToBlack() throws Exception {
        byte[][] alphaWebpVariants = new byte[][]{
                ImageFormatTest.decodeBase64(ImageFormatTest.WEBP_VP8X_LOSSY_ALPHA_B64),
                ImageFormatTest.decodeBase64(ImageFormatTest.WEBP_VP8L_LOSSLESS_ALPHA_B64)
        };
        for (byte[] alphaWebp : alphaWebpVariants) {
            ImageConverter.ConvertedImage res = ImageConverter.prepareForStorage(alphaWebp, ImageFormatPolicy.JPG);
            Assert.assertEquals(ImageFormat.JPG, res.getFormat());
            Assert.assertTrue(res.isConverted());
            Assert.assertEquals(ImageFormat.JPG, ImageFormat.detect(res.getData()));

            BufferedImage decoded = ImageFormat.decode(res.getData());
            Assert.assertEquals(8, decoded.getWidth());
            Assert.assertEquals(8, decoded.getHeight());
            assertAlphaQuadrantFlattenedToBlack(decoded);
        }

        // Opaque WebP variants (lossy VP8 and lossless VP8L) convert cleanly too
        byte[][] opaqueWebpVariants = new byte[][]{
                ImageFormatTest.decodeBase64(ImageFormatTest.WEBP_VP8_LOSSY_RGB_B64),
                ImageFormatTest.decodeBase64(ImageFormatTest.WEBP_VP8L_LOSSLESS_RGB_B64)
        };
        for (byte[] opaqueWebp : opaqueWebpVariants) {
            ImageConverter.ConvertedImage res = ImageConverter.prepareForStorage(opaqueWebp, ImageFormatPolicy.JPG);
            Assert.assertEquals(ImageFormat.JPG, res.getFormat());
            Assert.assertTrue(res.isConverted());
            Assert.assertEquals(ImageFormat.JPG, ImageFormat.detect(res.getData()));

            BufferedImage decoded = ImageFormat.decode(res.getData());
            Assert.assertEquals(8, decoded.getWidth());
            Assert.assertEquals(8, decoded.getHeight());
            assertRedAt(decoded, 6, 1);
            assertBlueAt(decoded, 6, 6);
        }
    }

    @Test
    public void test_PrepareForStorage_JpgPolicyConvertsAlphaPngToOpaqueBlackBackgroundJpg() throws Exception {
        byte[] alphaPng = ImageFormatTest.createPngBytes(16, 16, true);

        ImageConverter.ConvertedImage res = ImageConverter.prepareForStorage(alphaPng, ImageFormatPolicy.JPG);
        Assert.assertEquals(ImageFormat.JPG, res.getFormat());
        Assert.assertTrue(res.isConverted());
        Assert.assertEquals(ImageFormat.JPG, ImageFormat.detect(res.getData()));

        BufferedImage decoded = ImageFormat.decode(res.getData());
        Assert.assertEquals(16, decoded.getWidth());
        Assert.assertEquals(16, decoded.getHeight());
        assertAlphaQuadrantFlattenedToBlack(decoded);
    }

    @Test
    public void test_ConvertTo_JpgAndPngAndRejectsWebp() throws Exception {
        byte[] webp = ImageFormatTest.decodeBase64(ImageFormatTest.WEBP_VP8L_LOSSLESS_ALPHA_B64);

        byte[] jpgBytes = ImageConverter.convertTo(webp, ImageFormat.JPG, ImageConverter.DEFAULT_JPG_QUALITY);
        Assert.assertEquals(ImageFormat.JPG, ImageFormat.detect(jpgBytes));
        Assert.assertTrue(ImageFormat.isValidImage(jpgBytes));

        byte[] pngBytes = ImageConverter.convertTo(webp, ImageFormat.PNG, ImageConverter.DEFAULT_JPG_QUALITY);
        Assert.assertEquals(ImageFormat.PNG, ImageFormat.detect(pngBytes));
        BufferedImage decodedPng = ImageFormat.decode(pngBytes);
        Assert.assertEquals(8, decodedPng.getWidth());
        Assert.assertEquals(8, decodedPng.getHeight());
        Assert.assertEquals(0, (decodedPng.getRGB(1, 1) >>> 24) & 0xFF);

        try {
            ImageConverter.convertTo(webp, ImageFormat.WEBP, ImageConverter.DEFAULT_JPG_QUALITY);
            Assert.fail("Encoding to WEBP must throw UnsupportedOperationException");
        } catch (UnsupportedOperationException expected) {
            Assert.assertTrue(expected.getMessage().contains("WEBP"));
        }

        try {
            ImageConverter.convertTo(webp, null, ImageConverter.DEFAULT_JPG_QUALITY);
            Assert.fail("Null target format must throw IllegalArgumentException");
        } catch (IllegalArgumentException expected) {
            // expected
        }
    }

    @Test
    public void test_JpgQualityValidationAndCompressionEffect() throws Exception {
        byte[] png = ImageFormatTest.createPngBytes(64, 64, false);

        byte[] lowQuality = ImageConverter.convertToJpg(png, 0.25f);
        byte[] highQuality = ImageConverter.convertToJpg(png, 0.95f);
        Assert.assertTrue(ImageFormat.isValidImage(lowQuality));
        Assert.assertTrue(ImageFormat.isValidImage(highQuality));
        Assert.assertTrue("Lower JPEG quality should produce smaller file ("
                        + lowQuality.length + " vs " + highQuality.length + ")",
                lowQuality.length < highQuality.length);

        float[] invalidQualities = new float[]{0.0f, -0.1f, 1.01f, Float.NaN};
        for (float badQuality : invalidQualities) {
            try {
                ImageConverter.convertToJpg(png, badQuality);
                Assert.fail("Expected IllegalArgumentException for quality=" + badQuality);
            } catch (IllegalArgumentException expected) {
                // expected
            }
            try {
                ImageConverter.prepareForStorage(png, ImageFormatPolicy.AUTO, badQuality);
                Assert.fail("Expected IllegalArgumentException in prepareForStorage for quality=" + badQuality);
            } catch (IllegalArgumentException expected) {
                // expected
            }
        }
    }

    @Test
    public void test_PrepareForStorage_RejectsInvalidAndTruncatedInputs() throws Exception {
        byte[] validWebp = ImageFormatTest.decodeBase64(ImageFormatTest.WEBP_VP8_LOSSY_RGB_B64);
        byte[] truncatedWebp = Arrays.copyOf(validWebp, validWebp.length / 2);
        byte[] html = "<html><body>Error</body></html>".getBytes(StandardCharsets.UTF_8);

        byte[][] badInputs = new byte[][]{null, new byte[0], html, truncatedWebp};
        ImageFormatPolicy[] policies = new ImageFormatPolicy[]{ImageFormatPolicy.AUTO, ImageFormatPolicy.JPG};

        for (ImageFormatPolicy policy : policies) {
            for (byte[] bad : badInputs) {
                try {
                    ImageConverter.prepareForStorage(bad, policy);
                    Assert.fail("Expected IOException for invalid input under policy " + policy);
                } catch (IOException expected) {
                    // expected
                }
            }
        }
    }

    private static void assertAlphaQuadrantFlattenedToBlack(BufferedImage img) {
        int w = img.getWidth();
        int h = img.getHeight();
        // Top-left transparent area must be flattened onto black (Color.BLACK)
        int topLeft = img.getRGB(1, 1);
        int r = (topLeft >> 16) & 0xFF;
        int g = (topLeft >> 8) & 0xFF;
        int b = topLeft & 0xFF;
        Assert.assertTrue("Transparent pixel should flatten onto black, got rgb=" + r + "," + g + "," + b,
                r < 30 && g < 30 && b < 30);

        // Top-right remains opaque red, bottom-right remains opaque blue
        assertRedAt(img, w - 2, 1);
        assertBlueAt(img, w - 2, h - 2);
    }

    private static void assertRedAt(BufferedImage img, int x, int y) {
        int rgb = img.getRGB(x, y);
        int r = (rgb >> 16) & 0xFF;
        int g = (rgb >> 8) & 0xFF;
        int b = rgb & 0xFF;
        Assert.assertTrue("Expected red pixel at (" + x + "," + y + "), got rgb=" + r + "," + g + "," + b,
                r > 170 && g < 90 && b < 90);
    }

    private static void assertBlueAt(BufferedImage img, int x, int y) {
        int rgb = img.getRGB(x, y);
        int r = (rgb >> 16) & 0xFF;
        int g = (rgb >> 8) & 0xFF;
        int b = rgb & 0xFF;
        Assert.assertTrue("Expected blue pixel at (" + x + "," + y + "), got rgb=" + r + "," + g + "," + b,
                b > 170 && r < 90 && g < 110);
    }
}
