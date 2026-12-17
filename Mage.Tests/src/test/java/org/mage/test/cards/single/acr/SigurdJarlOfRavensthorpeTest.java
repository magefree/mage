package org.mage.test.cards.single.acr;

import mage.constants.PhaseStep;
import mage.constants.Zone;
import mage.counters.CounterType;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestPlayerBase;

/**
 * @author jmlundeen, JayDi85
 */
public class SigurdJarlOfRavensthorpeTest extends CardTestPlayerBase {

    /**
     * Whenever you put a lore counter on a Saga you control, put a +1/+1 counter on up to one other target creature.
     * Boast -- {1}: Put a lore counter on target Saga you control or remove one from it.
     */
    private static final String sigurd = "Sigurd, Jarl of Ravensthorpe";
    /**
     * Saga land
     */
    private static final String saga = "Urza's Saga";
    /**
     * 2/2 Green Creature
     */
    private static final String bear = "Bear Cub";

    @Test
    public void testSigurd() {
        setStrictChooseMode(true);
        addCard(Zone.BATTLEFIELD, playerA, sigurd);
        addCard(Zone.BATTLEFIELD, playerA, bear);
        addCard(Zone.HAND, playerA, saga);
        addCard(Zone.BATTLEFIELD, playerA, "Forest");

        // Saga entering triggers
        playLand(1, PhaseStep.PRECOMBAT_MAIN,playerA, saga);
        addTarget(playerA, bear);
        setChoice(playerA, "I - {this} gains"); // Stack Sigurd ability last
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);
        checkPermanentCounters("Saga entering counter", 1, PhaseStep.PRECOMBAT_MAIN, playerA, saga, CounterType.LORE, 1);
        checkPermanentCounters("Bear cub single counter", 1, PhaseStep.PRECOMBAT_MAIN, playerA, bear, CounterType.P1P1, 1);

        // Activate boast
        attack(1, playerA, sigurd);
        activateAbility(1, PhaseStep.POSTCOMBAT_MAIN, playerA, "Boast &mdash; {1}: ", saga);
        setChoice(playerA, true); // add counter
        setChoice(playerA, "II - {this} gains"); // Stack Sigurd ability last
        addTarget(playerA, bear);
        waitStackResolved(1, PhaseStep.POSTCOMBAT_MAIN);
        checkPermanentCounters("Saga boast counter", 1, PhaseStep.POSTCOMBAT_MAIN, playerA, saga, CounterType.LORE, 2);
        checkPermanentCounters("Bear cub two counters", 1, PhaseStep.POSTCOMBAT_MAIN, playerA, bear, CounterType.P1P1, 2);

        setStopAt(1, PhaseStep.END_TURN);
        execute();
    }

    @Test
    public void test_SagaEntersAndPrecombatMainLoreCounter_TriggersSigurd() {
        // Whenever you put a lore counter on a Saga you control, put a +1/+1 counter on up to one other target creature.
        addCard(Zone.BATTLEFIELD, playerA, sigurd);
        // Whenever Historian's Boon or another nontoken enchantment you control enters, create a 1/1 white Soldier creature token.
        addCard(Zone.BATTLEFIELD, playerA, "Historian's Boon");
        addCard(Zone.BATTLEFIELD, playerA, "Grizzly Bears"); // 2/2
        // (As this Saga enters and after your draw step, add a lore counter. Sacrifice after IV.)
        // I, II, III -- Mill three cards. You may put a historic card from among them into your hand.
        addCard(Zone.HAND, playerA, "Ballad of the Black Flag"); // {1}{U}{U}
        addCard(Zone.BATTLEFIELD, playerA, "Island", 3);

        removeAllCardsFromLibrary(playerA);
        addCard(Zone.LIBRARY, playerA, "Plains", 10);
        skipInitShuffling();

        // Turn 1: casting Saga puts first lore counter as it enters -> triggers Ballad I, Historian's Boon, and Sigurd
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Ballad of the Black Flag");
        setChoice(playerA, "Whenever"); // order triggers
        setChoice(playerA, "Whenever");
        addTarget(playerA, "Grizzly Bears"); // Sigurd trigger target
        checkPermanentCounters("first lore counter on ETB", 1, PhaseStep.BEGIN_COMBAT, playerA, "Ballad of the Black Flag", CounterType.LORE, 1);
        checkPermanentCounters("Sigurd triggered on ETB lore counter", 1, PhaseStep.BEGIN_COMBAT, playerA, "Grizzly Bears", CounterType.P1P1, 1);
        checkPermanentCount("Historian's Boon created Soldier token", 1, PhaseStep.BEGIN_COMBAT, playerA, "Soldier Token", 1);

        // Turn 3 precombat main: turn-based lore counter triggers Ballad II and Sigurd
        setChoice(playerA, "Whenever"); // order triggers
        addTarget(playerA, "Grizzly Bears"); // Sigurd trigger target

        setStrictChooseMode(true);
        setStopAt(3, PhaseStep.BEGIN_COMBAT);
        execute();

        assertPermanentCount(playerA, "Ballad of the Black Flag", 1);
        assertCounterCount(playerA, "Ballad of the Black Flag", CounterType.LORE, 1 + 1);
        assertCounterCount(playerA, "Grizzly Bears", CounterType.P1P1, 1 + 1);
        assertPowerToughness(playerA, "Grizzly Bears", 2 + 2, 2 + 2);
    }
}