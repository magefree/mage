package org.mage.test.cards.single.trk;

import mage.abilities.keyword.HasteAbility;
import mage.constants.PhaseStep;
import mage.constants.SubType;
import mage.constants.Zone;
import org.junit.Test;
import org.mage.test.player.TestPlayer;
import org.mage.test.serverside.base.CardTestPlayerBase;

/**
 * @author JayDi85
 */
public class WorfIntelligenceContractorTest extends CardTestPlayerBase {

    @Test
    public void test_Enters_GainsControlUntapsAddsWarriorAndHaste() {
        // When Worf enters, for each opponent, gain control of up to one target creature that player
        // controls with mana value 3 or less until end of turn. Untap those creatures. Until end of
        // turn, they become Warriors in addition to their other types and gain haste.
        addCard(Zone.HAND, playerA, "Worf, Intelligence Contractor"); // {2}{R}
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 3);
        // Creature -- Centaur, 3/3, mana value 3 (exact upper boundary)
        addCard(Zone.BATTLEFIELD, playerB, "Centaur Courser");

        // Turn 2: Centaur Courser attacks playerA so it is tapped entering turn 3
        attack(2, playerB, "Centaur Courser");

        // Turn 3: Worf steals tapped Centaur Courser, untaps it, makes it a Warrior with haste, and attacks back
        castSpell(3, PhaseStep.PRECOMBAT_MAIN, playerA, "Worf, Intelligence Contractor");
        addTarget(playerA, "Centaur Courser");
        attack(3, playerA, "Centaur Courser");

        setStrictChooseMode(true);
        setStopAt(3, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        assertPermanentCount(playerA, "Centaur Courser", 1);
        assertSubtype("Centaur Courser", SubType.CENTAUR);
        assertSubtype("Centaur Courser", SubType.WARRIOR);
        assertAbility(playerA, "Centaur Courser", HasteAbility.getInstance(), true);
        assertLife(playerA, 20 - 3);
        assertLife(playerB, 20 - 3); // attacked back with haste on same turn
    }

    @Test
    public void test_EndOfTurn_ControlSubtypeAndHasteEnd() {
        // When Worf enters, for each opponent, gain control of up to one target creature that player
        // controls with mana value 3 or less until end of turn. Untap those creatures. Until end of
        // turn, they become Warriors in addition to their other types and gain haste.
        addCard(Zone.HAND, playerA, "Worf, Intelligence Contractor"); // {2}{R}
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 3);
        addCard(Zone.BATTLEFIELD, playerB, "Grizzly Bears"); // MV 2

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Worf, Intelligence Contractor");
        addTarget(playerA, "Grizzly Bears");

        setStrictChooseMode(true);
        setStopAt(2, PhaseStep.PRECOMBAT_MAIN);
        execute();

        assertPermanentCount(playerA, "Grizzly Bears", 0);
        assertPermanentCount(playerB, "Grizzly Bears", 1);
        assertSubtype("Grizzly Bears", SubType.BEAR);
        assertNotSubtype("Grizzly Bears", SubType.WARRIOR);
        assertAbility(playerB, "Grizzly Bears", HasteAbility.getInstance(), false);
    }

    @Test
    public void test_XCostCreatureOnBattlefield_ManaValueIsZero() {
        // Worf, Intelligence Contractor ruling:
        // If a creature on the battlefield has {X} in its mana cost, X is 0 for the purpose of
        // determining its mana value.
        // (2026-10-07)

        // When Worf enters, for each opponent, gain control of up to one target creature that player
        // controls with mana value 3 or less until end of turn. Untap those creatures. Until end of
        // turn, they become Warriors in addition to their other types and gain haste.
        addCard(Zone.HAND, playerA, "Worf, Intelligence Contractor"); // {2}{R}
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 3);
        // Endless One enters with X +1/+1 counters on it. ({X}, MV 0 on battlefield)
        addCard(Zone.HAND, playerB, "Endless One"); // {X}
        addCard(Zone.BATTLEFIELD, playerB, "Plains", 5);

        castSpell(2, PhaseStep.PRECOMBAT_MAIN, playerB, "Endless One");
        setChoice(playerB, "X=5"); // 5/5 creature, but MV on battlefield is 0 <= 3

        castSpell(3, PhaseStep.PRECOMBAT_MAIN, playerA, "Worf, Intelligence Contractor");
        addTarget(playerA, "Endless One");

        setStrictChooseMode(true);
        setStopAt(3, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        assertPermanentCount(playerA, "Endless One", 1);
        assertPowerToughness(playerA, "Endless One", 5, 5);
        assertSubtype("Endless One", SubType.WARRIOR);
        assertAbility(playerA, "Endless One", HasteAbility.getInstance(), true);
    }

    @Test
    public void test_ManaValueFour_CannotBeTargetedOrRedirectedTo() {
        // When Worf enters, for each opponent, gain control of up to one target creature that player
        // controls with mana value 3 or less until end of turn. Untap those creatures. Until end of
        // turn, they become Warriors in addition to their other types and gain haste.
        addCard(Zone.HAND, playerA, "Worf, Intelligence Contractor"); // {2}{R}
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 3);
        addCard(Zone.BATTLEFIELD, playerB, "Grizzly Bears"); // MV 2 (legal target)
        addCard(Zone.BATTLEFIELD, playerB, "Hill Giant"); // MV 4 (illegal target)
        // Change the target of target spell or ability with a single target.
        addCard(Zone.HAND, playerB, "Bolt Bend"); // {3}{R}
        addCard(Zone.BATTLEFIELD, playerB, "Mountain", 4);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Worf, Intelligence Contractor");
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN, true); // resolve Worf spell; ETB trigger now on stack
        addTarget(playerA, "Grizzly Bears");
        // PlayerB tries to force Worf's trigger onto Hill Giant (MV 4); since Hill Giant is illegal,
        // Bolt Bend has no other legal target and Grizzly Bears remains the target.
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerB, "Bolt Bend", "stack ability (When");
        addTarget(playerB, "Grizzly Bears"); // only legal target (Hill Giant is MV 4)

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        assertPermanentCount(playerA, "Grizzly Bears", 1);
        assertPermanentCount(playerB, "Hill Giant", 1);
    }

    @Test
    public void test_MayChooseZeroTargets_DeclinesSteal() {
        // When Worf enters, for each opponent, gain control of up to one target creature that player
        // controls with mana value 3 or less until end of turn. Untap those creatures. Until end of
        // turn, they become Warriors in addition to their other types and gain haste.
        addCard(Zone.HAND, playerA, "Worf, Intelligence Contractor"); // {2}{R}
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 3);
        addCard(Zone.BATTLEFIELD, playerB, "Grizzly Bears"); // MV 2

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Worf, Intelligence Contractor");
        addTarget(playerA, TestPlayer.TARGET_SKIP); // up to one -> decline

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        assertPermanentCount(playerA, "Grizzly Bears", 0);
        assertPermanentCount(playerB, "Grizzly Bears", 1);
        assertNotSubtype("Grizzly Bears", SubType.WARRIOR);
    }

    @Test
    public void test_BlinkedUnderOwnersControl_ReturnsToOwnerWithoutEffects() {
        // When Worf enters, for each opponent, gain control of up to one target creature that player
        // controls with mana value 3 or less until end of turn. Untap those creatures. Until end of
        // turn, they become Warriors in addition to their other types and gain haste.
        addCard(Zone.HAND, playerA, "Worf, Intelligence Contractor"); // {2}{R}
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 3);
        addCard(Zone.BATTLEFIELD, playerB, "Grizzly Bears"); // MV 2
        // Exile target creature or enchantment, then return it to the battlefield under its owner's control.
        addCard(Zone.HAND, playerB, "Flicker of Fate"); // {1}{W}
        addCard(Zone.BATTLEFIELD, playerB, "Plains", 2);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Worf, Intelligence Contractor");
        addTarget(playerA, "Grizzly Bears");
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerB, "Flicker of Fate", "Grizzly Bears");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        assertPermanentCount(playerA, "Grizzly Bears", 0);
        assertPermanentCount(playerB, "Grizzly Bears", 1);
        assertNotSubtype("Grizzly Bears", SubType.WARRIOR);
        assertAbility(playerB, "Grizzly Bears", HasteAbility.getInstance(), false);
    }
}
