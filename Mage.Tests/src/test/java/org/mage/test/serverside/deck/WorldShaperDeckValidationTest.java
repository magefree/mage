
package org.mage.test.serverside.deck;

import mage.deck.WorldShaper;

import org.junit.Test;
import org.mage.test.serverside.base.MageTestPlayerBase;

/**
 * @author thebear132
 */
public class WorldShaperDeckValidationTest extends MageTestPlayerBase {

    @Test
    public void testWorldShaperValidDeck() {
        DeckTester deckTester = new DeckTester(new WorldShaper());

        deckTester.addMaindeck("Forest", 60);
        deckTester.addMaindeck("Siege Rhino", 4);
        deckTester.addMaindeck("Windswept Heath", 4);
        deckTester.addMaindeck("Reality Shift", 4);
        deckTester.addMaindeck("Dragonlord Silumgar", 4);
        deckTester.addMaindeck("Dracogenesis", 4);

        deckTester.validate("Should be valid Tarkir deck");
    }

    @Test
    public void testWorldShaperBasicLandsOnly() {
        DeckTester deckTester = new DeckTester(new WorldShaper());

        // Basic lands have no copy limit and need no printing lookup.
        deckTester.addMaindeck("Forest", 60);

        deckTester.validate("Basic lands should always be legal");
    }

    @Test(expected = AssertionError.class)
    public void testWorldShaperTooManyCoresetCards() {
        DeckTester deckTester = new DeckTester(new WorldShaper());

        deckTester.addMaindeck("Forest", 60);
        deckTester.addMaindeck("Siege Rhino", 4);

        deckTester.addMaindeck("Archangel of Thune", 4);
        deckTester.addMaindeck("Life's Legacy", 4);
        deckTester.addMaindeck("Stoke the Flames", 4);
        deckTester.addMaindeck("Grim Tutor", 4);
        deckTester.addMaindeck("Fiery Emancipation", 4);

        deckTester.validate("Should reject more than 16 core-set slots for a Tarkir deck");
    }

    @Test(expected = AssertionError.class)
    public void testWorldShaperTooManyCopies() {
        DeckTester deckTester = new DeckTester(new WorldShaper());

        deckTester.addMaindeck("Forest", 60);
        deckTester.addMaindeck("Siege Rhino", 5);

        deckTester.validate("Should reject more than four copies");
    }

    @Test(expected = AssertionError.class)
    public void testWorldShaperGlobalBan() {
        DeckTester deckTester = new DeckTester(new WorldShaper());

        deckTester.addMaindeck("Forest", 60);
        deckTester.addMaindeck("Urborg, Tomb of Yawgmoth", 1);

        deckTester.validate("Should reject globally banned cards");
    }

    @Test(expected = AssertionError.class)
    public void testWorldShaperWorldSpecificRestriction() {
        DeckTester deckTester = new DeckTester(new WorldShaper());

        deckTester.addMaindeck("Forest", 60);
        deckTester.addMaindeck("Oko, Thief of Crowns", 4);

        deckTester.validate("Should reject more than the Eldraine restriction");
    }
}
