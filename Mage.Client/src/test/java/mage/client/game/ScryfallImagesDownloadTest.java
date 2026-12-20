package mage.client.game;

import mage.sets.TheLordOfTheRingsTalesOfMiddleEarth;
import org.junit.Assert;
import org.junit.Test;
import org.mage.plugins.card.dl.sources.CardImageSource;
import org.mage.plugins.card.dl.sources.CardImageUrls;
import org.mage.plugins.card.dl.sources.ScryfallImageSource;
import org.mage.plugins.card.dl.sources.ScryfallImageSourceNormal;
import org.mage.plugins.card.dl.sources.ScryfallImageSourceSmall;
import org.mage.plugins.card.images.CardDownloadData;

import java.util.Arrays;

/**
 * @author JayDi85
 */
public class ScryfallImagesDownloadTest {

    @Test
    public void test_Cards_DownloadLinks() throws Exception {
        // the one ring
        Assert.assertTrue("LTR must use The One Ring with 001 number, not 0", TheLordOfTheRingsTalesOfMiddleEarth.getInstance().getSetCardInfo()
                .stream()
                .filter(c -> c.getName().equals("The One Ring"))
                .anyMatch(c -> c.getCardNumber().equals("001"))
        );

        assertSourceDownloadLinks(ScryfallImageSource.getInstance(), "display");
        assertSourceDownloadLinks(ScryfallImageSourceNormal.getInstance(), "grid");
        assertSourceDownloadLinks(ScryfallImageSourceSmall.getInstance(), "thumb");
    }

    private void assertSourceDownloadLinks(CardImageSource imageSource, String expectedVersion) throws Exception {
        // normal card (base + alternative variation fallback)
        CardImageUrls urls = imageSource.generateCardUrl(new CardDownloadData("Grizzly Bears", "10E", "268", false, 0));
        Assert.assertEquals(
                Arrays.asList(
                        "https://api.scryfall.com/cards/10e/268/en?format=image&version=" + expectedVersion,
                        "https://api.scryfall.com/cards/10e/268?format=image&version=" + expectedVersion + "&include_variations=true"
                ),
                urls.getDownloadList()
        );

        // various card
        urls = imageSource.generateCardUrl(new CardDownloadData("Grizzly Bears", "30A", "195", true, 1));
        Assert.assertEquals("https://api.scryfall.com/cards/30a/195/en?format=image&version=" + expectedVersion, urls.getBaseUrl());
        urls = imageSource.generateCardUrl(new CardDownloadData("Grizzly Bears", "30A", "492", true, 2));
        Assert.assertEquals("https://api.scryfall.com/cards/30a/492/en?format=image&version=" + expectedVersion, urls.getBaseUrl());

        // api link
        urls = imageSource.generateCardUrl(new CardDownloadData("Ajani, the Greathearted", "WAR", "184*", false, 0));
        Assert.assertEquals("https://api.scryfall.com/cards/war/184\u2605/en?format=image&version=" + expectedVersion, urls.getBaseUrl());

        // direct api prefix link (base + alternative fallback)
        urls = imageSource.generateCardUrl(new CardDownloadData("Tamiyo's Journal", "SOI", "265+a", false, 0));
        Assert.assertEquals(
                Arrays.asList(
                        "https://api.scryfall.com/cards/soi/265\u2020a/en?format=image&version=" + expectedVersion,
                        "https://api.scryfall.com/cards/soi/265\u2020a?format=image&version=" + expectedVersion
                ),
                urls.getDownloadList()
        );

        // direct api link with face parameter
        urls = imageSource.generateCardUrl(new CardDownloadData("Command Tower", "REX", "26b", false, 0));
        Assert.assertEquals("https://api.scryfall.com/cards/rex/26/en?format=image&version=" + expectedVersion + "&face=back", urls.getBaseUrl());

        // the one ring direct link
        urls = imageSource.generateCardUrl(new CardDownloadData("The One Ring", "LTR", "001", false, 0));
        Assert.assertEquals("https://api.scryfall.com/cards/ltr/0/qya?format=image&version=" + expectedVersion, urls.getBaseUrl());
    }
}
