package org.mage.test.cards.single.rna;

import mage.constants.PhaseStep;
import mage.constants.Zone;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestPlayerBase;

public class IncubationIncongruityTest extends CardTestPlayerBase {

    // Incongruity {1}{G}{U}: Exile target creature. That creature's controller creates a 3/3 green Frog Lizard
    // creature token.
    private static final String incongruity = "Incubation // Incongruity";

    // The token goes to the controller of the creature it has just exiled.
    @Test
    public void testExiledCreaturesControllerGetsToken() {
        addCard(Zone.HAND, playerA, incongruity);
        addCard(Zone.BATTLEFIELD, playerA, "Tropical Island", 3);
        addCard(Zone.BATTLEFIELD, playerB, "Grizzly Bears");

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Incongruity", "Grizzly Bears");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertExileCount(playerB, "Grizzly Bears", 1);
        assertPermanentCount(playerB, "Frog Lizard Token", 1);
        assertPermanentCount(playerA, "Frog Lizard Token", 0);
    }
}
