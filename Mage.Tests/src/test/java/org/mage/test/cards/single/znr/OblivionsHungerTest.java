package org.mage.test.cards.single.znr;

import mage.constants.PhaseStep;
import mage.constants.Zone;
import mage.counters.CounterType;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestPlayerBase;

public class OblivionsHungerTest extends CardTestPlayerBase {

    /**
     * Per the ruling, if the target is illegal as the spell resolves, you don't draw, even though the creature
     * had a +1/+1 counter on it.
     */
    @Test
    public void testNoDrawIfTargetIsGone() {
        // Target creature you control gains indestructible until end of turn.
        // Draw a card if that creature has a +1/+1 counter on it.
        addCard(Zone.HAND, playerA, "Oblivion's Hunger", 2); // {1}{B}
        addCard(Zone.BATTLEFIELD, playerA, "Swamp", 4);
        addCard(Zone.BATTLEFIELD, playerA, "Grizzly Bears");
        addCard(Zone.BATTLEFIELD, playerA, "Runeclaw Bear");
        addCard(Zone.HAND, playerB, "Lightning Bolt", 2);
        addCard(Zone.BATTLEFIELD, playerB, "Mountain", 2);

        addCounters(1, PhaseStep.UPKEEP, playerA, "Grizzly Bears", CounterType.P1P1, 1);
        addCounters(1, PhaseStep.UPKEEP, playerA, "Runeclaw Bear", CounterType.P1P1, 1);
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Oblivion's Hunger", "Grizzly Bears");
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerB, "Lightning Bolt", "Grizzly Bears");

        castSpell(1, PhaseStep.POSTCOMBAT_MAIN, playerA, "Oblivion's Hunger", "Runeclaw Bear");
        castSpell(1, PhaseStep.POSTCOMBAT_MAIN, playerB, "Lightning Bolt", "Runeclaw Bear", "Oblivion's Hunger");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertPermanentCount(playerA, "Grizzly Bears", 1);
        assertGraveyardCount(playerA, "Runeclaw Bear", 1);
        assertHandCount(playerA, 1);
    }
}
