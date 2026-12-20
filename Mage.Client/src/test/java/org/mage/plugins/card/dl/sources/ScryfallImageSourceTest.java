package org.mage.plugins.card.dl.sources;

import mage.MageException;
import org.junit.Assert;
import org.junit.Test;

import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;

/**
 * Unit tests for Scryfall image link detection and back-face JSON image URI parsing.
 *
 * @author JayDi85
 */
public class ScryfallImageSourceTest {

    @Test
    public void test_IsApiLink_DistinguishesApiPrefixesFromDirectImageUrls() {
        // API prefix links that need localized language + ?format=image appended
        Assert.assertTrue(ScryfallImageSupportCards.isApiLink("https://api.scryfall.com/cards/soi/265\u2020a/"));
        Assert.assertTrue(ScryfallImageSupportCards.isApiLink("https://api.scryfall.com/cards/plst/EMA-203/"));

        // Direct image links and already-formatted ?format=image links must NOT be treated as API prefixes
        Assert.assertFalse(ScryfallImageSupportCards.isApiLink(null));
        Assert.assertFalse(ScryfallImageSupportCards.isApiLink("https://api.scryfall.com/cards/rex/26/en?format=image&face=back"));
        Assert.assertFalse(ScryfallImageSupportCards.isApiLink("https://api.scryfall.com/cards/ltr/0/qya?format=image"));
        Assert.assertFalse(ScryfallImageSupportCards.isApiLink("https://cards.scryfall.io/display/front/a/b/abc.webp"));
        Assert.assertFalse(ScryfallImageSupportCards.isApiLink("https://cards.scryfall.io/display/front/a/b/abc.webp?1790002213"));
        Assert.assertFalse(ScryfallImageSupportCards.isApiLink("https://cards.scryfall.io/large/front/a/b/abc.jpg?1790002213#frag"));
        Assert.assertFalse(ScryfallImageSupportCards.isApiLink("https://cards.scryfall.io/large/front/a/b/abc.JPEG?v=2"));
        Assert.assertFalse(ScryfallImageSupportCards.isApiLink("https://example.com/images/card.PNG?cache=1"));
    }

    @Test
    public void test_ParseFaceImageUrl_UsesSourceQuality() throws Exception {
        String json = "{"
                + "\"card_faces\":["
                + "{\"image_uris\":{\"display\":\"https://cards.scryfall.io/display/front/1.webp\",\"grid\":\"https://cards.scryfall.io/grid/front/1.webp\",\"thumb\":\"https://cards.scryfall.io/thumb/front/1.webp\"}},"
                + "{\"image_uris\":{\"display\":\"https://cards.scryfall.io/display/back/2.webp\",\"grid\":\"https://cards.scryfall.io/grid/back/2.webp\",\"thumb\":\"https://cards.scryfall.io/thumb/back/2.webp\"}}"
                + "]}";

        Assert.assertEquals(
                "https://cards.scryfall.io/display/back/2.webp",
                ScryfallImageSource.getInstance().parseFaceImageUrl(toStream(json), 1, "https://api.scryfall.com/cards/test/1")
        );
        Assert.assertEquals(
                "https://cards.scryfall.io/grid/back/2.webp",
                ScryfallImageSourceNormal.getInstance().parseFaceImageUrl(toStream(json), 1, "https://api.scryfall.com/cards/test/1")
        );
        Assert.assertEquals(
                "https://cards.scryfall.io/thumb/back/2.webp",
                ScryfallImageSourceSmall.getInstance().parseFaceImageUrl(toStream(json), 1, "https://api.scryfall.com/cards/test/1")
        );
    }

    @Test
    public void test_ParseFaceImageUrl_MissingOrEmptyQualityThrows() {
        String legacyOnlyJson = "{"
                + "\"card_faces\":["
                + "{\"image_uris\":{\"large\":\"https://cards.scryfall.io/large/front/1.jpg\"}},"
                + "{\"image_uris\":{\"large\":\"https://cards.scryfall.io/large/back/2.jpg\",\"display\":\"\"}}"
                + "]}";

        for (ScryfallImageSource source : new ScryfallImageSource[]{
                ScryfallImageSource.getInstance(),
                ScryfallImageSourceNormal.getInstance(),
                ScryfallImageSourceSmall.getInstance()
        }) {
            try {
                source.parseFaceImageUrl(toStream(legacyOnlyJson), 1, "https://api.scryfall.com/cards/test/1");
                Assert.fail("Expected MageException when quality '" + source.getImageQuality() + "' is missing or empty");
            } catch (MageException e) {
                Assert.assertTrue("Exception message must mention missing quality: " + e.getMessage(),
                        e.getMessage().contains(source.getImageQuality()));
            }
        }
    }

    private static InputStream toStream(String content) {
        return new ByteArrayInputStream(content.getBytes(StandardCharsets.UTF_8));
    }
}
