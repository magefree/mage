package org.mage.test.cards.single.eld;

import mage.constants.PhaseStep;
import mage.constants.Zone;
import mage.counters.CounterType;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestPlayerBase;

/**
 * @author JayDi85
 */
public class TheRoyalScionsTest extends CardTestPlayerBase {

    @Test
    public void test_UltimateDrawsFewerThanFourCards_ReflexiveTriggerDoesNotFire() {
        // The Royal Scions
        // If you draw fewer than four cards while resolving the last ability of The Royal Scions,
        // its reflexive triggered ability doesn't trigger.
        // (2019-10-04)

        // -8: Draw four cards. When you do, The Royal Scions deals damage to any target equal to
        // the number of cards in your hand.
        addCard(Zone.BATTLEFIELD, playerA, "The Royal Scions"); // starting loyalty 5
        addCounters(1, PhaseStep.UPKEEP, playerA, "The Royal Scions", CounterType.LOYALTY, 3);
        // Each opponent can't draw more than one card each turn.
        addCard(Zone.BATTLEFIELD, playerB, "Narset, Parter of Veils");

        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "-8:");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        assertHandCount(playerA, 1); // Narset capped draw to 1 card (< 4)
        assertLife(playerB, 20); // reflexive trigger must not fire
    }

    @Test
    public void test_UltimateDrawsFourCards_ReflexiveTriggerDealsHandSizeDamage() {
        // -8: Draw four cards. When you do, The Royal Scions deals damage to any target equal to
        // the number of cards in your hand.
        addCard(Zone.BATTLEFIELD, playerA, "The Royal Scions"); // starting loyalty 5
        addCounters(1, PhaseStep.UPKEEP, playerA, "The Royal Scions", CounterType.LOYALTY, 3);

        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "-8:");
        addTarget(playerA, playerB);

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        assertHandCount(playerA, 4);
        assertLife(playerB, 20 - 4);
    }
}
