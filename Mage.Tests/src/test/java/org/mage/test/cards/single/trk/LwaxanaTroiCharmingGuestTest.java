package org.mage.test.cards.single.trk;

import mage.constants.PhaseStep;
import mage.constants.Zone;
import mage.counters.CounterType;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestPlayerBase;

/**
 * Lwaxana Troi, Charming Guest {1}{R}
 * <p>
 * You may choose not to untap Lwaxana Troi during your untap step.
 * {2}, {T}: Choose another target creature you control. For as long as Lwaxana Troi remains tapped, if a triggered ability of that creature triggers, that ability triggers an additional time.
 */
public class LwaxanaTroiCharmingGuestTest extends CardTestPlayerBase {

    @Test
    public void test_AdditionalTrigger() {
        addCard(Zone.BATTLEFIELD, playerA, "Lwaxana Troi, Charming Guest");
        addCard(Zone.BATTLEFIELD, playerA, "Grizzly Bears"); // 2/2
        addCard(Zone.BATTLEFIELD, playerA, "Beckett Mariner, Impetuous Ensign"); // 2/1 first strike
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 2);

        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{2}, {T}:", "Beckett Mariner, Impetuous Ensign");
        attack(1, playerA, "Beckett Mariner, Impetuous Ensign");

        setChoice(playerA, "<i>Reckless Behavior</i>"); // x2 triggers

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        assertCounterCount("Beckett Mariner, Impetuous Ensign", CounterType.PROMOTION, 2);
    }

    @Test
    public void test_Untapped() {
        addCard(Zone.BATTLEFIELD, playerA, "Lwaxana Troi, Charming Guest");
        addCard(Zone.BATTLEFIELD, playerA, "Beckett Mariner, Impetuous Ensign"); // 2/1 first strike
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 2);
        addCard(Zone.BATTLEFIELD, playerA, "Island", 3);
        addCard(Zone.HAND, playerA, "Twiddle"); // {U} You may tap or untap target artifact, creature, or land

        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{2}, {T}:", "Beckett Mariner, Impetuous Ensign");
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Twiddle", "Lwaxana Troi, Charming Guest");
        setChoice(playerA, true);
        attack(1, playerA, "Beckett Mariner, Impetuous Ensign");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        assertCounterCount("Beckett Mariner, Impetuous Ensign", CounterType.PROMOTION, 1);
    }

    @Test
    public void test_DiesTrigger() {
        addCard(Zone.BATTLEFIELD, playerA, "Lwaxana Troi, Charming Guest");
        addCard(Zone.BATTLEFIELD, playerA, "Doomed Traveler"); // 1/1
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 3);
        addCard(Zone.HAND, playerA, "Shock"); // {R} {this} deals 2 damage to any target

        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{2}, {T}:", "Doomed Traveler");
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Shock", "Doomed Traveler");

        setChoice(playerA, "When {this} dies"); // x2 triggers

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        assertPermanentCount(playerA, "Spirit Token", 2);
    }

    @Test
    public void test_DoesNotUntap() {
        addCard(Zone.BATTLEFIELD, playerA, "Lwaxana Troi, Charming Guest");
        addCard(Zone.BATTLEFIELD, playerA, "Soul Warden"); // 1/1, Whenever another creature enters, you gain 1 life
        addCard(Zone.BATTLEFIELD, playerA, "Swamp", 2);
        addCard(Zone.HAND, playerA, "Memnite"); // {0} 1/1

        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{2}, {T}:", "Soul Warden");
        setChoice(playerA, false);
        castSpell(3, PhaseStep.PRECOMBAT_MAIN, playerA, "Memnite");

        setChoice(playerA, "Whenever another creature enters"); // x2 triggers

        setStrictChooseMode(true);
        setStopAt(3, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        assertLife(playerA, 22);
    }
}
