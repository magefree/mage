package org.mage.test.cards.abilities.keywords;

import mage.constants.PhaseStep;
import mage.constants.Zone;
import mage.counters.CounterType;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestPlayerBase;

/**
 * Tests for the Valiant ability word ("Whenever this creature becomes the target of
 * a spell or ability you control for the first time each turn, ...").
 *
 * @author adamskijow, JayDi85
 */
public class ValiantTest extends CardTestPlayerBase {

    @Test
    public void test_ControllersFirstSpell_Triggers() {
        // Valiant — Whenever this creature becomes the target of a spell or ability you control for the first time each turn, put a +1/+1 counter on it.
        addCard(Zone.BATTLEFIELD, playerA, "Heartfire Hero"); // 1/1
        //
        // Target creature gets +3/+3 until end of turn.
        addCard(Zone.HAND, playerA, "Giant Growth"); // {G}
        addCard(Zone.BATTLEFIELD, playerA, "Forest");

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Giant Growth", "Heartfire Hero");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertGraveyardCount(playerA, "Giant Growth", 1);
        assertCounterCount(playerA, "Heartfire Hero", CounterType.P1P1, 1);
    }

    @Test
    public void test_ControllersSecondSpell_DoesNotTrigger() {
        // Valiant — Whenever this creature becomes the target of a spell or ability you control for the first time each turn, put a +1/+1 counter on it.
        addCard(Zone.BATTLEFIELD, playerA, "Heartfire Hero"); // 1/1
        //
        // Target creature gets +3/+3 until end of turn.
        addCard(Zone.HAND, playerA, "Giant Growth"); // {G}
        addCard(Zone.BATTLEFIELD, playerA, "Forest");
        // Target creature gets +3/+3 until end of turn.
        addCard(Zone.HAND, playerA, "Giant Growth"); // {G}
        addCard(Zone.BATTLEFIELD, playerA, "Forest");

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Giant Growth", "Heartfire Hero");
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);
        castSpell(1, PhaseStep.POSTCOMBAT_MAIN, playerA, "Giant Growth", "Heartfire Hero");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertGraveyardCount(playerA, "Giant Growth", 2);
        assertCounterCount(playerA, "Heartfire Hero", CounterType.P1P1, 1);
    }

    @Test
    public void test_OpponentsSpell_DoesNotTrigger() {
        // Valiant — Whenever this creature becomes the target of a spell or ability you control for the first time each turn, put a +1/+1 counter on it.
        addCard(Zone.BATTLEFIELD, playerA, "Heartfire Hero"); // 1/1
        //
        // Target creature gets +3/+3 until end of turn.
        addCard(Zone.HAND, playerB, "Giant Growth"); // {G}
        addCard(Zone.BATTLEFIELD, playerB, "Forest");

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerB, "Giant Growth", "Heartfire Hero");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertGraveyardCount(playerB, "Giant Growth", 1);
        assertCounterCount(playerA, "Heartfire Hero", CounterType.P1P1, 0);
    }

    @Test
    public void test_OpponentsSpellBeforeControllersSpell_Triggers() {
        // Valiant — Whenever this creature becomes the target of a spell or ability you control for the first time each turn, put a +1/+1 counter on it.
        addCard(Zone.BATTLEFIELD, playerA, "Heartfire Hero"); // 1/1
        //
        // Target creature gets +3/+3 until end of turn.
        addCard(Zone.HAND, playerB, "Giant Growth"); // {G}
        addCard(Zone.BATTLEFIELD, playerB, "Forest");
        // Target creature gets +3/+3 until end of turn.
        addCard(Zone.HAND, playerA, "Giant Growth"); // {G}
        addCard(Zone.BATTLEFIELD, playerA, "Forest");

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerB, "Giant Growth", "Heartfire Hero");
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);
        castSpell(1, PhaseStep.POSTCOMBAT_MAIN, playerA, "Giant Growth", "Heartfire Hero");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertGraveyardCount(playerA, "Giant Growth", 1);
        assertGraveyardCount(playerB, "Giant Growth", 1);
        assertCounterCount(playerA, "Heartfire Hero", CounterType.P1P1, 1);
    }

    @Test
    public void test_OpponentsAbilityBeforeControllersSpell_Triggers() {
        // Valiant — Whenever this creature becomes the target of a spell or ability you control for the first time each turn, put a +1/+1 counter on it.
        addCard(Zone.BATTLEFIELD, playerA, "Heartfire Hero"); // 1/1
        //
        // {1}, {T}: Tap target artifact, creature, or land.
        addCard(Zone.BATTLEFIELD, playerB, "Icy Manipulator");
        addCard(Zone.BATTLEFIELD, playerB, "Mountain");
        // Target creature gets +3/+3 until end of turn.
        addCard(Zone.HAND, playerA, "Giant Growth"); // {G}
        addCard(Zone.BATTLEFIELD, playerA, "Forest");

        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerB, "{1}, {T}: Tap target", "Heartfire Hero");
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);
        castSpell(1, PhaseStep.POSTCOMBAT_MAIN, playerA, "Giant Growth", "Heartfire Hero");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertTapped("Heartfire Hero", true);
        assertGraveyardCount(playerA, "Giant Growth", 1);
        assertCounterCount(playerA, "Heartfire Hero", CounterType.P1P1, 1);
    }

    @Test
    public void test_NextTurn_TriggersAgain() {
        // Valiant — Whenever this creature becomes the target of a spell or ability you control for the first time each turn, put a +1/+1 counter on it.
        addCard(Zone.BATTLEFIELD, playerA, "Heartfire Hero"); // 1/1
        //
        // Target creature gets +3/+3 until end of turn.
        addCard(Zone.HAND, playerA, "Giant Growth"); // {G}
        addCard(Zone.BATTLEFIELD, playerA, "Forest");
        // Target creature gets +3/+3 until end of turn.
        addCard(Zone.HAND, playerA, "Giant Growth"); // {G}
        addCard(Zone.BATTLEFIELD, playerA, "Forest");

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Giant Growth", "Heartfire Hero");
        castSpell(2, PhaseStep.PRECOMBAT_MAIN, playerA, "Giant Growth", "Heartfire Hero");

        setStrictChooseMode(true);
        setStopAt(2, PhaseStep.END_TURN);
        execute();

        assertGraveyardCount(playerA, "Giant Growth", 2);
        assertCounterCount(playerA, "Heartfire Hero", CounterType.P1P1, 1 + 1); // turn 1 + turn 2
    }

    @Test
    public void test_PreviousControllersTargeting_StillTriggersForNewController() {
        // Valiant — Whenever this creature becomes the target of a spell or ability you control for the first time each turn, put a +1/+1 counter on it.
        addCard(Zone.BATTLEFIELD, playerB, "Heartfire Hero"); // 1/1
        //
        // Target creature gets +3/+3 until end of turn.
        addCard(Zone.HAND, playerB, "Giant Growth"); // {G}
        addCard(Zone.BATTLEFIELD, playerB, "Forest");
        // Untap all creatures and gain control of them until end of turn. They gain haste until end of turn.
        addCard(Zone.HAND, playerA, "Insurrection"); // {5}{R}{R}{R}
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 8);
        // Target creature gets +3/+3 until end of turn.
        addCard(Zone.HAND, playerA, "Giant Growth"); // {G}
        addCard(Zone.BATTLEFIELD, playerA, "Forest");

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerB, "Giant Growth", "Heartfire Hero");
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);
        activateManaAbility(1, PhaseStep.POSTCOMBAT_MAIN, playerA, "{T}: Add {R}", 8); // pay Insurrection with Mountains only
        castSpell(1, PhaseStep.POSTCOMBAT_MAIN, playerA, "Insurrection");
        waitStackResolved(1, PhaseStep.POSTCOMBAT_MAIN);
        castSpell(1, PhaseStep.POSTCOMBAT_MAIN, playerA, "Giant Growth", "Heartfire Hero");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertPermanentCount(playerA, "Heartfire Hero", 1);
        assertGraveyardCount(playerA, "Giant Growth", 1);
        assertGraveyardCount(playerB, "Giant Growth", 1);
        assertCounterCount(playerA, "Heartfire Hero", CounterType.P1P1, 1 + 1); // player B's trigger + player A's trigger
    }

    @Test
    public void test_NewControllerTargetedEarlierBeforeGainingControl_DoesNotTrigger() {
        // Valiant — Whenever this creature becomes the target of a spell or ability you control for the first time each turn, put a +1/+1 counter on it.
        addCard(Zone.BATTLEFIELD, playerB, "Heartfire Hero"); // 1/1
        //
        // Target creature gets +3/+3 until end of turn.
        addCard(Zone.HAND, playerA, "Giant Growth"); // {G}
        addCard(Zone.BATTLEFIELD, playerA, "Forest");
        // Untap all creatures and gain control of them until end of turn. They gain haste until end of turn.
        addCard(Zone.HAND, playerA, "Insurrection"); // {5}{R}{R}{R}
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 8);
        // Target creature gets +3/+3 until end of turn.
        addCard(Zone.HAND, playerA, "Giant Growth"); // {G}
        addCard(Zone.BATTLEFIELD, playerA, "Forest");

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Giant Growth", "Heartfire Hero");
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);
        activateManaAbility(1, PhaseStep.POSTCOMBAT_MAIN, playerA, "{T}: Add {R}", 8); // pay Insurrection with Mountains only
        castSpell(1, PhaseStep.POSTCOMBAT_MAIN, playerA, "Insurrection");
        waitStackResolved(1, PhaseStep.POSTCOMBAT_MAIN);
        castSpell(1, PhaseStep.POSTCOMBAT_MAIN, playerA, "Giant Growth", "Heartfire Hero");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertPermanentCount(playerA, "Heartfire Hero", 1);
        assertGraveyardCount(playerA, "Giant Growth", 2);
        assertCounterCount(playerA, "Heartfire Hero", CounterType.P1P1, 0);
    }

    @Test
    public void test_WithKiraGreatGlassSpinner_OpponentUsesKiraControllerTriggersValiant() {
        // Valiant — Whenever this creature becomes the target of a spell or ability you control for the first time each turn, put a +1/+1 counter on it.
        addCard(Zone.BATTLEFIELD, playerA, "Heartfire Hero"); // 1/1
        // Creatures you control have "Whenever this creature becomes the target of a spell or ability for the first time each turn, counter that spell or ability."
        addCard(Zone.BATTLEFIELD, playerA, "Kira, Great Glass-Spinner");
        //
        // Lightning Bolt deals 3 damage to any target.
        addCard(Zone.HAND, playerB, "Lightning Bolt"); // {R}
        addCard(Zone.BATTLEFIELD, playerB, "Mountain");
        // Target creature gets +3/+3 until end of turn.
        addCard(Zone.HAND, playerA, "Giant Growth"); // {G}
        addCard(Zone.BATTLEFIELD, playerA, "Forest");

        // Opponent's Lightning Bolt is countered by Kira's first-time trigger
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerB, "Lightning Bolt", "Heartfire Hero");
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);
        // Controller's Giant Growth is not countered (second targeting overall), and triggers Valiant (first targeting by controller)
        castSpell(1, PhaseStep.POSTCOMBAT_MAIN, playerA, "Giant Growth", "Heartfire Hero");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertPermanentCount(playerA, "Heartfire Hero", 1);
        assertCounterCount(playerA, "Heartfire Hero", CounterType.P1P1, 1);
        assertPowerToughness(playerA, "Heartfire Hero", 1 + 1 + 3, 1 + 1 + 3); // base 1/1 + counter + Giant Growth
    }

    @Test
    public void test_BlinkedAfterTriggering_TriggersAgain() {
        // Valiant — Whenever this creature becomes the target of a spell or ability you control for the first time each turn, put a +1/+1 counter on it.
        addCard(Zone.BATTLEFIELD, playerA, "Heartfire Hero"); // 1/1
        //
        // Exile target creature you control, then return that card to the battlefield under your control.
        addCard(Zone.HAND, playerA, "Cloudshift"); // {W}
        addCard(Zone.BATTLEFIELD, playerA, "Plains");
        // Target creature gets +3/+3 until end of turn.
        addCard(Zone.HAND, playerA, "Giant Growth"); // {G}
        addCard(Zone.BATTLEFIELD, playerA, "Forest");

        // Cloudshift triggers Valiant on the old object (counter is lost on exile)
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Cloudshift", "Heartfire Hero");
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);
        // Returned permanent is a new object and triggers Valiant again
        castSpell(1, PhaseStep.POSTCOMBAT_MAIN, playerA, "Giant Growth", "Heartfire Hero");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertCounterCount(playerA, "Heartfire Hero", CounterType.P1P1, 1);
    }

    @Test
    public void test_TargetedWhileLosingAbilities_DoesNotTriggerAfterRegaining() {
        // Valiant — Whenever this creature becomes the target of a spell or ability you control for the first time each turn, put a +1/+1 counter on it.
        addCard(Zone.BATTLEFIELD, playerA, "Heartfire Hero"); // 1/1
        // Creatures lose all abilities.
        addCard(Zone.BATTLEFIELD, playerB, "Dress Down");
        //
        // Target creature gets +3/+3 until end of turn.
        addCard(Zone.HAND, playerA, "Giant Growth"); // {G}
        addCard(Zone.BATTLEFIELD, playerA, "Forest");
        // Destroy target artifact or enchantment.
        addCard(Zone.HAND, playerA, "Disenchant"); // {1}{W}
        addCard(Zone.BATTLEFIELD, playerA, "Plains", 2);
        // Target creature gets +3/+3 until end of turn.
        addCard(Zone.HAND, playerA, "Giant Growth"); // {G}
        addCard(Zone.BATTLEFIELD, playerA, "Forest");

        // First targeting by controller happens while Heartfire Hero has no abilities
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Giant Growth", "Heartfire Hero");
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);
        activateManaAbility(1, PhaseStep.POSTCOMBAT_MAIN, playerA, "{T}: Add {W}", 2); // pay Disenchant with Plains only
        castSpell(1, PhaseStep.POSTCOMBAT_MAIN, playerA, "Disenchant", "Dress Down");
        waitStackResolved(1, PhaseStep.POSTCOMBAT_MAIN);
        // Second targeting after regaining Valiant still does not trigger
        castSpell(1, PhaseStep.POSTCOMBAT_MAIN, playerA, "Giant Growth", "Heartfire Hero");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertGraveyardCount(playerB, "Dress Down", 1);
        assertGraveyardCount(playerA, "Giant Growth", 2);
        assertCounterCount(playerA, "Heartfire Hero", CounterType.P1P1, 0);
    }
}
