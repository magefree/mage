package org.mage.test.cards.single.thb;

import mage.constants.PhaseStep;
import mage.constants.Zone;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestPlayerBase;

public class AgonizingRemorseTest extends CardTestPlayerBase {

    /**
     * Agonizing Remorse {1}{B}
     * Sorcery
     * Target opponent reveals their hand. You choose a nonland card from it or a card from their graveyard.
     * Exile that card. You lose 1 life.
     */
    private static final String remorse = "Agonizing Remorse";

    // The caster had to pick a zone first, so they could pick the hand when it held only lands and exile nothing.
    @Test
    public void test_OnlyGraveyardHasChoosableCard() {
        addCard(Zone.BATTLEFIELD, playerA, "Swamp", 2);
        addCard(Zone.HAND, playerA, remorse);
        addCard(Zone.HAND, playerB, "Forest");
        addCard(Zone.GRAVEYARD, playerB, "Grizzly Bears");

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, remorse, playerB);
        setChoice(playerA, "Grizzly Bears");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertExileCount(playerB, "Grizzly Bears", 1);
        assertHandCount(playerB, "Forest", 1);
        assertLife(playerA, 19);
    }
}
