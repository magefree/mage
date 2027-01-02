package org.mage.test.cards.single.trc;

import mage.constants.PhaseStep;
import mage.constants.Zone;
import mage.counters.CounterType;
import org.junit.Test;
import org.mage.test.player.TestPlayer;
import org.mage.test.serverside.base.CardTestPlayerBase;

/**
 * Seven of Nine, Tertiary Adjunct {2}{U}
 * <p>
 * That Is Irrelevant — {T}: Draw a card, then discard a card. When you discard a nonland card this way, put two charge counters on up to one target artifact.
 */
public class SevenOfNineTertiaryAdjunctTest extends CardTestPlayerBase {

    @Test
    public void test_DiscardNonland() {
        addCard(Zone.BATTLEFIELD, playerA, "Seven of Nine, Tertiary Adjunct");
        addCard(Zone.BATTLEFIELD, playerA, "Sol Ring"); // {T}: Add {C}{C}
        addCard(Zone.HAND, playerA, "Shock"); // {R} {this} deals 2 damage to any target

        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "<i>That Is Irrelevant</i>");
        setChoice(playerA, "Shock");
        addTarget(playerA, "Sol Ring");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        assertCounterCount("Sol Ring", CounterType.CHARGE, 2);
        assertGraveyardCount(playerA, "Shock", 1);
    }

    @Test
    public void test_DiscardLand() {
        addCard(Zone.BATTLEFIELD, playerA, "Seven of Nine, Tertiary Adjunct");
        addCard(Zone.BATTLEFIELD, playerA, "Sol Ring"); // {T}: Add {C}{C}
        addCard(Zone.HAND, playerA, "Island");

        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "<i>That Is Irrelevant</i>");
        setChoice(playerA, "Island");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        assertCounterCount("Sol Ring", CounterType.CHARGE, 0);
        assertGraveyardCount(playerA, "Island", 1);
    }

    @Test
    public void test_NoTarget() {
        addCard(Zone.BATTLEFIELD, playerA, "Seven of Nine, Tertiary Adjunct");
        addCard(Zone.HAND, playerA, "Shock"); // {R} {this} deals 2 damage to any target
        addCard(Zone.BATTLEFIELD, playerB, "Sol Ring"); // {T}: Add {C}{C}

        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "<i>That Is Irrelevant</i>");
        setChoice(playerA, "Shock");
        addTarget(playerA, TestPlayer.TARGET_SKIP);

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        assertCounterCount("Sol Ring", CounterType.CHARGE, 0);
    }
}
