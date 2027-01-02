package org.mage.test.cards.single.trc;

import mage.constants.PhaseStep;
import mage.constants.Zone;
import mage.counters.CounterType;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestPlayerBase;

import java.util.stream.*;

import static org.junit.Assert.*;

/**
 * Chekov and McCoy {3}{G}{U}
 * <p>
 * Whenever you put one or more +1/+1 counters on Chekov and McCoy, you may draw that many cards. Do this only once each turn.
 */
public class ChekovAndMcCoyTest extends CardTestPlayerBase {

    @Test
    public void test_OncePerTurn() {
        addCard(Zone.BATTLEFIELD, playerA, "Chekov and McCoy");
        addCard(Zone.BATTLEFIELD, playerA, "Forest", 8);
        addCard(Zone.HAND, playerA, "Increasing Savagery", 2); // {2}{G}{G}

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Increasing Savagery", "Chekov and McCoy");
        setChoice(playerA, true);
        castSpell(1, PhaseStep.POSTCOMBAT_MAIN, playerA, "Increasing Savagery", "Chekov and McCoy");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertCounterCount("Chekov and McCoy", CounterType.P1P1, 10);
        assertHandCount(playerA, 5);
    }

    @Test
    public void test_Decline() {
        addCard(Zone.BATTLEFIELD, playerA, "Chekov and McCoy");
        addCard(Zone.BATTLEFIELD, playerA, "Forest", 5);
        addCard(Zone.HAND, playerA, "Increasing Savagery"); // {2}{G}{G}
        addCard(Zone.HAND, playerA, "Snakeskin Veil"); // {G} Put a +1/+1 counter on target creature you control. It gains hexproof until end of turn

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Increasing Savagery", "Chekov and McCoy");
        setChoice(playerA, false);
        castSpell(1, PhaseStep.POSTCOMBAT_MAIN, playerA, "Snakeskin Veil", "Chekov and McCoy");
        setChoice(playerA, true);

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertCounterCount("Chekov and McCoy", CounterType.P1P1, 6);
        assertHandCount(playerA, 1);
    }

    @Test
    public void test_CountersFromOpponent() {
        addCard(Zone.BATTLEFIELD, playerA, "Chekov and McCoy");
        addCard(Zone.BATTLEFIELD, playerA, "Forest", 4);
        addCard(Zone.BATTLEFIELD, playerB, "Forest", 4);
        addCard(Zone.HAND, playerA, "Increasing Savagery"); // {2}{G}{G}
        addCard(Zone.HAND, playerB, "Increasing Savagery"); // {2}{G}{G}

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Increasing Savagery", "Chekov and McCoy");
        setChoice(playerA, true);
        castSpell(2, PhaseStep.PRECOMBAT_MAIN, playerB, "Increasing Savagery", "Chekov and McCoy");

        setStrictChooseMode(true);
        setStopAt(2, PhaseStep.END_TURN);
        execute();

        assertCounterCount("Chekov and McCoy", CounterType.P1P1, 10);
        assertHandCount(playerA, 5);
    }

    @Test
    public void test_EntersWithCounters() {
        addCard(Zone.BATTLEFIELD, playerA, "Master Biomancer"); // 2/4
        addCard(Zone.BATTLEFIELD, playerA, "Tropical Island", 5);
        addCard(Zone.HAND, playerA, "Chekov and McCoy");

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Chekov and McCoy");
        setChoice(playerA, true);

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertHandCount(playerA, 2);
        assertCounterCount("Chekov and McCoy", CounterType.P1P1, 2);
    }

    @Test
    public void test_ReplacedCounters() {
        addCard(Zone.BATTLEFIELD, playerA, "Hardened Scales");
        addCard(Zone.BATTLEFIELD, playerA, "Chekov and McCoy");
        addCard(Zone.BATTLEFIELD, playerA, "Forest");
        addCard(Zone.HAND, playerA, "Snakeskin Veil"); // {G} Put a +1/+1 counter on target creature you control. It gains hexproof until end of turn

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Snakeskin Veil", "Chekov and McCoy");
        setChoice(playerA, true);

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertHandCount(playerA, 2);
    }
}
