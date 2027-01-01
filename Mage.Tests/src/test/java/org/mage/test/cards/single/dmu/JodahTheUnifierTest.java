package org.mage.test.cards.single.dmu;

import mage.constants.PhaseStep;
import mage.constants.Zone;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestPlayerBase;

/**
 * @author JayDi85
 */
public class JodahTheUnifierTest extends CardTestPlayerBase {

    @Test
    public void test_DeclineToCastExiledLegendary_StaysInExile() {
        // Jodah, the Unifier
        // If you choose not to cast the card, it remains in exile. The rest of the cards will be
        // put on the bottom of your library in a random order.
        // (2022-09-09)

        // Whenever you cast a legendary spell from your hand, exile cards from the top of your
        // library until you exile a legendary nonland card with lesser mana value. You may cast
        // that card without paying its mana cost. Put the rest on the bottom of your library in a
        // random order.
        addCard(Zone.BATTLEFIELD, playerA, "Jodah, the Unifier");
        // Legendary Creature - Human Soldier, {1}{W} (MV 2)
        addCard(Zone.HAND, playerA, "Thalia, Guardian of Thraben");
        addCard(Zone.BATTLEFIELD, playerA, "Plains", 2);
        //
        skipInitShuffling();
        removeAllCardsFromLibrary(playerA);
        addCard(Zone.LIBRARY, playerA, "Isamaru, Hound of Konda"); // Legendary MV 1
        addCard(Zone.LIBRARY, playerA, "Forest"); // non-legendary skipped, goes to bottom

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Thalia, Guardian of Thraben");
        setChoice(playerA, false); // decline to cast Isamaru, Hound of Konda

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        assertPermanentCount(playerA, "Thalia, Guardian of Thraben", 1);
        assertExileCount(playerA, "Isamaru, Hound of Konda", 1); // stays in exile
        assertLibraryCount(playerA, "Isamaru, Hound of Konda", 0);
        assertLibraryCount(playerA, "Forest", 1);
    }
}
