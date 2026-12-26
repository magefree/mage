package org.mage.plugins.card.dl.sources;

/**
 * @author tiera3
 */
public class ScryfallImageSourceSmall extends ScryfallImageSource {

    private static final ScryfallImageSourceSmall instanceSmall = new ScryfallImageSourceSmall();

    public static ScryfallImageSource getInstance() {
        return instanceSmall;
    }

    @Override
    public String getSourceName() {
        return "scryfall.com - small";
    }

    @Override
    public float getAverageSizeKb() {
        // June 2024: MH3 set - 4500 Kb / 332 = 14 Kb (jpg)
        // Nov 2026: webp images are about 62% of the jpg size, so 14 Kb * 0.62 = 9 Kb
        return 9f;
    }

    @Override
    public String getImageQuality() {
        return "thumb";
    }
}
