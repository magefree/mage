package org.mage.test.cards.single.m21;

import mage.constants.PhaseStep;
import mage.constants.Zone;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestPlayerBase;

public class GhostlyPilfererTest extends CardTestPlayerBase {

    // Whenever an opponent casts a spell from anywhere other than their hand, draw a card.
    private static final String pilferer = "Ghostly Pilferer";

    // A spell cast from the hand doesn't trigger it; one cast with flashback from the graveyard does.
    @Test
    public void testOnlySpellsFromOutsideTheHand() {
        addCard(Zone.BATTLEFIELD, playerA, pilferer);
        addCard(Zone.BATTLEFIELD, playerB, "Island", 5);
        // Think Twice: {1}{U} instant, draw a card; flashback {2}{U}
        addCard(Zone.HAND, playerB, "Think Twice");

        castSpell(2, PhaseStep.PRECOMBAT_MAIN, playerB, "Think Twice");
        waitStackResolved(2, PhaseStep.PRECOMBAT_MAIN);
        activateAbility(2, PhaseStep.POSTCOMBAT_MAIN, playerB, "Flashback");

        setStrictChooseMode(true);
        setStopAt(2, PhaseStep.END_TURN);
        execute();

        assertExileCount(playerB, "Think Twice", 1);
        assertHandCount(playerA, 1);
    }
}
