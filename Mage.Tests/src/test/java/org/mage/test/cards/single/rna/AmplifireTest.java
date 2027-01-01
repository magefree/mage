package org.mage.test.cards.single.rna;

import mage.constants.PhaseStep;
import mage.constants.Zone;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestPlayerBase;

/**
 * @author JayDi85
 */
public class AmplifireTest extends CardTestPlayerBase {

    @Test
    public void test_NoCreatureCardInLibrary_BecomesZeroZeroAndDies() {
        // Amplifire
        // If you reveal your entire library and don't reveal a creature card, Amplifire becomes a
        // 0/0 creature and you put your library back in a random order.
        // (2019-01-25)

        // At the beginning of your upkeep, reveal cards from the top of your library until you
        // reveal a creature card. Until your next turn, this creature's base power becomes twice
        // that card's power and its base toughness becomes twice that card's toughness. Put the
        // revealed cards on the bottom of your library in a random order.
        addCard(Zone.BATTLEFIELD, playerA, "Amplifire"); // 1/1
        removeAllCardsFromLibrary(playerA);
        addCard(Zone.LIBRARY, playerA, "Mountain", 3);

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.PRECOMBAT_MAIN);
        execute();

        assertPermanentCount(playerA, "Amplifire", 0);
        assertGraveyardCount(playerA, "Amplifire", 1);
        assertLibraryCount(playerA, "Mountain", 3);
    }
}
