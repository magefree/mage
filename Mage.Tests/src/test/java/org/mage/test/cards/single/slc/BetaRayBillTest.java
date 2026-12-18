package org.mage.test.cards.single.slc;

import mage.constants.PhaseStep;
import mage.constants.SubType;
import mage.constants.Zone;
import mage.counters.CounterType;
import org.junit.Test;
import org.mage.test.player.TestPlayer;
import org.mage.test.serverside.base.CardTestPlayerBase;

/**
 * @author JayDi85
 */
public class BetaRayBillTest extends CardTestPlayerBase {

    @Test
    public void test_TargetedByYourSpell_AddsCountersToSelfAndGod() {
        // Heartfire Hero ruling (Valiant):
        // Valiant abilities will resolve before the spell or ability that caused them to trigger.
        // (2024-07-26)
        //
        // Valiant -- Whenever Beta Ray Bill becomes the target of a spell or ability you control for the first time
        // each turn, put a +1/+1 counter on him and up to one target God you control.
        addCard(Zone.BATTLEFIELD, playerA, "Beta Ray Bill"); // 2/3
        //
        addCard(Zone.BATTLEFIELD, playerA, "Rhonas the Indomitable"); // God 5/5
        // Lightning Bolt deals 3 damage to any target.
        addCard(Zone.HAND, playerA, "Lightning Bolt"); // {R}
        addCard(Zone.BATTLEFIELD, playerA, "Mountain");
        // Target creature gets +3/+3 until end of turn.
        addCard(Zone.HAND, playerA, "Giant Growth"); // {G}
        addCard(Zone.BATTLEFIELD, playerA, "Forest");

        // First targeting by controller triggers Valiant, which resolves before Lightning Bolt so Beta Ray Bill survives
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Lightning Bolt", "Beta Ray Bill");
        addTarget(playerA, "Rhonas the Indomitable"); // target God for Valiant trigger
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);

        // Second targeting in the same turn does not trigger Valiant again
        castSpell(1, PhaseStep.POSTCOMBAT_MAIN, playerA, "Giant Growth", "Beta Ray Bill");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertPermanentCount(playerA, "Beta Ray Bill", 1);
        assertCounterCount(playerA, "Beta Ray Bill", CounterType.P1P1, 1);
        assertPowerToughness(playerA, "Beta Ray Bill", 2 + 1 + 3, 3 + 1 + 3); // base 2/3 + counter + Giant Growth
        assertCounterCount(playerA, "Rhonas the Indomitable", CounterType.P1P1, 1);
        assertPowerToughness(playerA, "Rhonas the Indomitable", 5 + 1, 5 + 1); // base 5/5 + counter
    }

    @Test
    public void test_TargetedByYourAbility_AddsCountersToSelfAndGod() {
        // Valiant -- Whenever Beta Ray Bill becomes the target of a spell or ability you control for the first time
        // each turn, put a +1/+1 counter on him and up to one target God you control.
        addCard(Zone.BATTLEFIELD, playerA, "Beta Ray Bill"); // 2/3
        //
        addCard(Zone.BATTLEFIELD, playerA, "Rhonas the Indomitable"); // God 5/5
        // {T}: Prevent the next 1 damage that would be dealt to any target this turn.
        addCard(Zone.BATTLEFIELD, playerA, "Samite Healer"); // 1/1

        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Prevent the next 1 damage", "Beta Ray Bill");
        addTarget(playerA, "Rhonas the Indomitable"); // target God for Valiant trigger

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertCounterCount(playerA, "Beta Ray Bill", CounterType.P1P1, 1);
        assertCounterCount(playerA, "Rhonas the Indomitable", CounterType.P1P1, 1);
    }

    @Test
    public void test_SkipTargetGod_AddsCounterToSelfOnly() {
        // Valiant -- Whenever Beta Ray Bill becomes the target of a spell or ability you control for the first time
        // each turn, put a +1/+1 counter on him and up to one target God you control.
        addCard(Zone.BATTLEFIELD, playerA, "Beta Ray Bill"); // 2/3
        //
        addCard(Zone.BATTLEFIELD, playerA, "Rhonas the Indomitable"); // God 5/5
        // Target creature gets +3/+3 until end of turn.
        addCard(Zone.HAND, playerA, "Giant Growth"); // {G}
        addCard(Zone.BATTLEFIELD, playerA, "Forest");

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Giant Growth", "Beta Ray Bill");
        addTarget(playerA, TestPlayer.TARGET_SKIP); // choose zero Gods for "up to one target God you control"

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertCounterCount(playerA, "Beta Ray Bill", CounterType.P1P1, 1);
        assertCounterCount(playerA, "Rhonas the Indomitable", CounterType.P1P1, 0);
    }

    @Test
    public void test_NonGodYouControl_CannotBeTargeted() {
        // Valiant -- Whenever Beta Ray Bill becomes the target of a spell or ability you control for the first time
        // each turn, put a +1/+1 counter on him and up to one target God you control.
        addCard(Zone.BATTLEFIELD, playerA, "Beta Ray Bill"); // 2/3
        //
        addCard(Zone.BATTLEFIELD, playerA, "Rhonas the Indomitable"); // God 5/5
        // {U/P}: Change a target of target spell or ability to this creature.
        addCard(Zone.BATTLEFIELD, playerA, "Spellskite"); // non-God 0/4
        addCard(Zone.BATTLEFIELD, playerA, "Island");
        // Target creature gets +3/+3 until end of turn.
        addCard(Zone.HAND, playerA, "Giant Growth"); // {G}
        addCard(Zone.BATTLEFIELD, playerA, "Forest");

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Giant Growth", "Beta Ray Bill");
        addTarget(playerA, "Rhonas the Indomitable"); // target God for Valiant trigger
        // Try to redirect Valiant's target to non-God Spellskite you control: must not change target
        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{U/P}: Change a target", "stack ability (<i>Valiant</i>");
        setChoice(playerA, false); // pay {U} instead of 2 life

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertNotSubtype("Spellskite", SubType.GOD);
        assertCounterCount(playerA, "Beta Ray Bill", CounterType.P1P1, 1);
        assertCounterCount(playerA, "Rhonas the Indomitable", CounterType.P1P1, 1);
        assertCounterCount(playerA, "Spellskite", CounterType.P1P1, 0);
    }

    @Test
    public void test_OpponentsGod_CannotBeTargeted() {
        // Valiant -- Whenever Beta Ray Bill becomes the target of a spell or ability you control for the first time
        // each turn, put a +1/+1 counter on him and up to one target God you control.
        addCard(Zone.BATTLEFIELD, playerA, "Beta Ray Bill"); // 2/3
        //
        addCard(Zone.BATTLEFIELD, playerA, "Rhonas the Indomitable"); // God 5/5
        // Target creature gets +3/+3 until end of turn.
        addCard(Zone.HAND, playerA, "Giant Growth"); // {G}
        addCard(Zone.BATTLEFIELD, playerA, "Forest");
        // {U/P}: Change a target of target spell or ability to this creature.
        addCard(Zone.BATTLEFIELD, playerB, "Spellskite"); // 0/4, becomes God via Maskwood Nexus
        addCard(Zone.BATTLEFIELD, playerB, "Island");
        // Creatures you control are every creature type.
        addCard(Zone.BATTLEFIELD, playerB, "Maskwood Nexus");

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Giant Growth", "Beta Ray Bill");
        addTarget(playerA, "Rhonas the Indomitable"); // target God for Valiant trigger
        // Opponent tries to redirect Valiant's target to their own God (Spellskite): must not change target
        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerB, "{U/P}: Change a target", "stack ability (<i>Valiant</i>");
        setChoice(playerB, false); // pay {U} instead of 2 life

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertSubtype("Spellskite", SubType.GOD);
        assertCounterCount(playerA, "Beta Ray Bill", CounterType.P1P1, 1);
        assertCounterCount(playerA, "Rhonas the Indomitable", CounterType.P1P1, 1);
        assertCounterCount(playerB, "Spellskite", CounterType.P1P1, 0);
    }

    @Test
    public void test_TargetGodBecomesIllegal_AbilityFizzles() {
        // Drillworks Mole ruling (same self + up-to-one-target counter structure):
        // If you target a commander creature with Drillworks Mole's activated ability and that creature
        // is no longer a legal target as the ability resolves, you will not put a +1/+1 counter on
        // Drillworks Mole. Conversely, if the target is still legal, you will put a counter on the
        // commander creature you control, even if Drillworks Mole is no longer on the battlefield as
        // the ability resolves.
        // (2022-06-10)
        //
        // Valiant -- Whenever Beta Ray Bill becomes the target of a spell or ability you control for the first time
        // each turn, put a +1/+1 counter on him and up to one target God you control.
        addCard(Zone.BATTLEFIELD, playerA, "Beta Ray Bill"); // 2/3
        //
        addCard(Zone.BATTLEFIELD, playerA, "Rhonas the Indomitable"); // God 5/5
        // Target creature gets +3/+3 until end of turn.
        addCard(Zone.HAND, playerA, "Giant Growth"); // {G}
        addCard(Zone.BATTLEFIELD, playerA, "Forest");
        // Return target creature to its owner's hand.
        addCard(Zone.HAND, playerB, "Unsummon"); // {U}
        addCard(Zone.BATTLEFIELD, playerB, "Island");

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Giant Growth", "Beta Ray Bill");
        addTarget(playerA, "Rhonas the Indomitable"); // target God for Valiant trigger
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerB, "Unsummon", "Rhonas the Indomitable"); // remove sole target in response

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertHandCount(playerA, "Rhonas the Indomitable", 1);
        assertCounterCount(playerA, "Beta Ray Bill", CounterType.P1P1, 0);
    }

    @Test
    public void test_OpponentTargetsFirst_StillTriggersForYourSpell() {
        // Valiant -- Whenever Beta Ray Bill becomes the target of a spell or ability you control for the first time
        // each turn, put a +1/+1 counter on him and up to one target God you control.
        addCard(Zone.BATTLEFIELD, playerA, "Beta Ray Bill"); // 2/3
        //
        addCard(Zone.BATTLEFIELD, playerA, "Rhonas the Indomitable"); // God 5/5
        // Shock deals 2 damage to any target.
        addCard(Zone.HAND, playerB, "Shock"); // {R}
        addCard(Zone.BATTLEFIELD, playerB, "Mountain");
        // Target creature gets +3/+3 until end of turn.
        addCard(Zone.HAND, playerA, "Giant Growth"); // {G}
        addCard(Zone.BATTLEFIELD, playerA, "Forest");

        // Opponent's spell does not trigger Valiant
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerB, "Shock", "Beta Ray Bill");
        checkStackSize("opponent spell does not trigger Valiant", 1, PhaseStep.PRECOMBAT_MAIN, playerB, 1);
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);

        // Controller's first spell still triggers Valiant
        castSpell(1, PhaseStep.POSTCOMBAT_MAIN, playerA, "Giant Growth", "Beta Ray Bill");
        addTarget(playerA, "Rhonas the Indomitable"); // target God for Valiant trigger

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertCounterCount(playerA, "Beta Ray Bill", CounterType.P1P1, 1);
        assertCounterCount(playerA, "Rhonas the Indomitable", CounterType.P1P1, 1);
    }

    @Test
    public void test_BlinkInResponse_NewObjectGetsNoOldCounterAndTriggersAgain() {
        // Drillworks Mole ruling (same self + up-to-one-target counter structure):
        // If you target a commander creature with Drillworks Mole's activated ability and that creature
        // is no longer a legal target as the ability resolves, you will not put a +1/+1 counter on
        // Drillworks Mole. Conversely, if the target is still legal, you will put a counter on the
        // commander creature you control, even if Drillworks Mole is no longer on the battlefield as
        // the ability resolves.
        // (2022-06-10)
        //
        // Valiant -- Whenever Beta Ray Bill becomes the target of a spell or ability you control for the first time
        // each turn, put a +1/+1 counter on him and up to one target God you control.
        addCard(Zone.BATTLEFIELD, playerA, "Beta Ray Bill"); // 2/3
        //
        addCard(Zone.BATTLEFIELD, playerA, "Rhonas the Indomitable"); // God 5/5
        // Target creature gets +3/+3 until end of turn.
        addCard(Zone.HAND, playerA, "Giant Growth"); // {G}
        addCard(Zone.BATTLEFIELD, playerA, "Forest");
        // Exile target creature you control, then return that card to the battlefield under your control.
        addCard(Zone.HAND, playerA, "Cloudshift"); // {W}
        addCard(Zone.BATTLEFIELD, playerA, "Plains");
        // Target creature gets +3/+3 until end of turn.
        addCard(Zone.HAND, playerA, "Giant Growth"); // {G}
        addCard(Zone.BATTLEFIELD, playerA, "Forest");

        // Trigger Valiant, then blink Beta Ray Bill before Valiant resolves:
        // Rhonas still gets its counter, while the returned Beta Ray Bill is a new object and gets none from the old trigger
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Giant Growth", "Beta Ray Bill");
        addTarget(playerA, "Rhonas the Indomitable"); // target God for first Valiant trigger
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Cloudshift", "Beta Ray Bill");
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);
        checkPermanentCounters("new Beta Ray Bill gets no counter from old trigger", 1, PhaseStep.PRECOMBAT_MAIN, playerA, "Beta Ray Bill", CounterType.P1P1, 0);
        checkPermanentCounters("target God still gets counter when Beta Ray Bill left", 1, PhaseStep.PRECOMBAT_MAIN, playerA, "Rhonas the Indomitable", CounterType.P1P1, 1);

        // New Beta Ray Bill object can trigger Valiant again on the same turn
        castSpell(1, PhaseStep.POSTCOMBAT_MAIN, playerA, "Giant Growth", "Beta Ray Bill");
        addTarget(playerA, "Rhonas the Indomitable"); // target God for second Valiant trigger

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertCounterCount(playerA, "Beta Ray Bill", CounterType.P1P1, 1);
        assertCounterCount(playerA, "Rhonas the Indomitable", CounterType.P1P1, 1 + 1); // old trigger + new object trigger
    }
}
