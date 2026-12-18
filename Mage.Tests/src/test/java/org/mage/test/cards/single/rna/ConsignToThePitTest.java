package org.mage.test.cards.single.rna;

import mage.constants.PhaseStep;
import mage.constants.Zone;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestPlayerBase;

public class ConsignToThePitTest extends CardTestPlayerBase {

    // Destroy target creature. Consign to the Pit deals 2 damage to that creature's controller.
    private static final String consign = "Consign to the Pit"; // {5}{B}

    // The damage still finds the controller of the creature it has just destroyed.
    @Test
    public void testDamagesDestroyedCreaturesController() {
        addCard(Zone.HAND, playerA, consign);
        addCard(Zone.BATTLEFIELD, playerA, "Swamp", 6);
        addCard(Zone.BATTLEFIELD, playerB, "Grizzly Bears");

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, consign, "Grizzly Bears");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertGraveyardCount(playerB, "Grizzly Bears", 1);
        assertLife(playerB, 20 - 2);
        assertLife(playerA, 20);
    }
}
