package org.mage.plugins.card.dl.sources;

/**
 * @author tiera3
 */
public class ScryfallImageSourceNormal extends ScryfallImageSource {

    private static final ScryfallImageSourceNormal instanceNormal = new ScryfallImageSourceNormal();

    public static ScryfallImageSource getInstance() {
        return instanceNormal;
    }

    @Override
    public String getSourceName() {
        return "scryfall.com - normal";
    }

    @Override
    public float getAverageSizeKb() {
        // June 2024: MH3 set - 30500 Kb / 332 = 92 Kb (jpg)
        // Nov 2026: webp images are about 62% of the jpg size, so 92 Kb * 0.62 = 57 Kb
        return 57f;
    }

    @Override
    public String getImageQuality() {
        return "grid";
    }
}
