package org.mage.test.cards.single.msc;

import mage.constants.PhaseStep;
import mage.constants.Zone;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestCommander4Players;

/**
 * {@link mage.cards.p.PuppetMasterStringPuller}
 *
 * @author JayDi85
 */
public class PuppetMasterStringPullerTest extends CardTestCommander4Players {

    // Player turn order in CardTestCommander4Players:
    // Turn 1: playerA, Turn 2: playerD, Turn 3: playerC, Turn 4: playerB, Turn 5: playerA

    @Test
    public void test_AttackWithOtherCreature_GoadsTargetAndPreventsBlockingThisTurn() {
        // Whenever you attack, goad target creature an opponent controls. It can't block this turn.
        // Whenever one or more goaded creatures deal combat damage to one of your opponents, create a Treasure token.
        addCard(Zone.BATTLEFIELD, playerA, "Puppet Master, String Puller"); // 2/4
        //
        addCard(Zone.BATTLEFIELD, playerA, "Balduvian Bears"); // 2/2
        addCard(Zone.BATTLEFIELD, playerD, "Centaur Courser"); // 3/3

        // Turn 1 (playerA): attack with Balduvian Bears only (Puppet Master stays home)
        attack(1, playerA, "Balduvian Bears", playerD);
        addTarget(playerA, "Centaur Courser"); // goad and prevent blocking this turn
        block(1, playerD, "Centaur Courser", "Balduvian Bears"); // illegal block, must be ignored

        // Turn 2 (playerD): Centaur Courser is goaded by playerA, so it must attack another opponent
        addTarget(playerD, playerB); // defender for goaded Centaur Courser

        setStrictChooseMode(true);
        setStopAt(2, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        assertPermanentCount(playerA, "Balduvian Bears", 1); // survived because Centaur Courser could not block
        assertLife(playerD, 20 - 2);
        assertLife(playerA, 20);
        assertLife(playerB, 20 - 3); // goaded Centaur Courser forced to attack playerB
        assertPermanentCount(playerA, "Treasure Token", 1);
    }

    @Test
    public void test_CantBlockRestriction_ExpiresAtEndOfTurn() {
        // Whenever you attack, goad target creature an opponent controls. It can't block this turn.
        addCard(Zone.BATTLEFIELD, playerA, "Puppet Master, String Puller"); // 2/4
        //
        addCard(Zone.BATTLEFIELD, playerA, "Balduvian Bears"); // 2/2
        addCard(Zone.BATTLEFIELD, playerB, "Centaur Courser"); // 3/3
        addCard(Zone.BATTLEFIELD, playerC, "Grizzly Bears"); // 2/2

        // Turn 1 (playerA): goad Centaur Courser; it can't block this turn
        attack(1, playerA, "Balduvian Bears", playerB);
        addTarget(playerA, "Centaur Courser"); // goad and prevent blocking this turn
        block(1, playerB, "Centaur Courser", "Balduvian Bears"); // illegal on turn 1, ignored

        // Turn 3 (playerC): "can't block this turn" expired at end of turn 1 (even though goad lasts until turn 5)
        attack(3, playerC, "Grizzly Bears", playerB);
        block(3, playerB, "Centaur Courser", "Grizzly Bears");

        setStrictChooseMode(true);
        setStopAt(3, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        assertLife(playerB, 20 - 2); // took 2 on turn 1, blocked on turn 3
        assertGraveyardCount(playerC, "Grizzly Bears", 1);
        assertPermanentCount(playerB, "Centaur Courser", 1);
    }

    @Test
    public void test_AttackWithMultipleCreatures_TriggersOnlyOnce() {
        // Whenever you attack, goad target creature an opponent controls. It can't block this turn.
        addCard(Zone.BATTLEFIELD, playerA, "Puppet Master, String Puller"); // 2/4
        //
        addCard(Zone.BATTLEFIELD, playerA, "Balduvian Bears"); // 2/2
        addCard(Zone.BATTLEFIELD, playerA, "Grizzly Bears"); // 2/2
        addCard(Zone.BATTLEFIELD, playerD, "Centaur Courser"); // 3/3

        // Turn 1 (playerA): attacking with two creatures triggers "Whenever you attack" only once
        attack(1, playerA, "Balduvian Bears", playerD);
        attack(1, playerA, "Grizzly Bears", playerD);
        addTarget(playerA, "Centaur Courser"); // single trigger target
        checkStackSize("only one attack trigger", 1, PhaseStep.DECLARE_ATTACKERS, playerA, 1);

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        assertLife(playerD, 20 - 2 - 2);
    }

    @Test
    public void test_OpponentAttacks_DoesNotTriggerGoad() {
        // Whenever you attack, goad target creature an opponent controls. It can't block this turn.
        addCard(Zone.BATTLEFIELD, playerA, "Puppet Master, String Puller"); // 2/4
        //
        addCard(Zone.BATTLEFIELD, playerD, "Grizzly Bears"); // 2/2
        addCard(Zone.BATTLEFIELD, playerB, "Balduvian Bears"); // 2/2

        // Turn 2 (playerD): opponent attacking must not trigger playerA's Puppet Master
        attack(2, playerD, "Grizzly Bears", playerB);
        checkStackSize("no attack trigger for opponent", 2, PhaseStep.DECLARE_ATTACKERS, playerD, 0);

        setStrictChooseMode(true);
        setStopAt(2, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        assertLife(playerB, 20 - 2);
    }

    @Test
    public void test_GoadedCreaturesDamageTwoOpponents_CreatesTwoTreasures() {
        // Whenever one or more goaded creatures deal combat damage to one of your opponents, create a Treasure token.
        addCard(Zone.BATTLEFIELD, playerA, "Puppet Master, String Puller"); // 2/4
        // Goad all creatures you don't control.
        addCard(Zone.HAND, playerA, "Disrupt Decorum"); // {2}{R}{R}
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 4);
        //
        addCard(Zone.BATTLEFIELD, playerD, "Grizzly Bears"); // 2/2
        addCard(Zone.BATTLEFIELD, playerD, "Balduvian Bears"); // 2/2

        // Turn 1 (playerA): goad both of playerD's creatures
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Disrupt Decorum");

        // Turn 2 (playerD): goaded creatures must attack and deal combat damage to two different opponents simultaneously
        addTarget(playerD, playerB); // defender for first goaded creature
        addTarget(playerD, playerC); // defender for second goaded creature
        setChoice(playerA, "Whenever one or more goaded creatures"); // order two simultaneous Treasure triggers
        checkStackSize("triggers once per damaged opponent", 2, PhaseStep.COMBAT_DAMAGE, playerA, 2);

        setStrictChooseMode(true);
        setStopAt(2, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        assertLife(playerB, 20 - 2);
        assertLife(playerC, 20 - 2);
        assertPermanentCount(playerA, "Treasure Token", 2);
    }

    @Test
    public void test_MultipleGoadedCreaturesDamageSameOpponent_CreatesOneTreasure() {
        // Whenever one or more goaded creatures deal combat damage to one of your opponents, create a Treasure token.
        addCard(Zone.BATTLEFIELD, playerA, "Puppet Master, String Puller"); // 2/4
        // Goad all creatures you don't control.
        addCard(Zone.HAND, playerA, "Disrupt Decorum"); // {2}{R}{R}
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 4);
        //
        addCard(Zone.BATTLEFIELD, playerD, "Grizzly Bears"); // 2/2
        addCard(Zone.BATTLEFIELD, playerD, "Balduvian Bears"); // 2/2

        // Turn 1 (playerA): goad both of playerD's creatures
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Disrupt Decorum");

        // Turn 2 (playerD): both goaded creatures must attack and deal combat damage to the same opponent simultaneously
        addTarget(playerD, playerB); // defender for first goaded creature
        addTarget(playerD, playerB); // defender for second goaded creature
        checkStackSize("single trigger for one opponent", 2, PhaseStep.COMBAT_DAMAGE, playerA, 1);

        setStrictChooseMode(true);
        setStopAt(2, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        assertLife(playerB, 20 - 2 - 2);
        assertPermanentCount(playerA, "Treasure Token", 1);
    }

    @Test
    public void test_FirstStrikeAndRegularGoadedDamageSameOpponent_CreatesTwoTreasures() {
        // Whenever one or more goaded creatures deal combat damage to one of your opponents, create a Treasure token.
        addCard(Zone.BATTLEFIELD, playerA, "Puppet Master, String Puller"); // 2/4
        // Goad all creatures you don't control.
        addCard(Zone.HAND, playerA, "Disrupt Decorum"); // {2}{R}{R}
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 4);
        //
        // First strike
        addCard(Zone.BATTLEFIELD, playerD, "Youthful Knight"); // 2/1 first strike
        addCard(Zone.BATTLEFIELD, playerD, "Grizzly Bears"); // 2/2

        // Turn 1 (playerA): goad both of playerD's creatures
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Disrupt Decorum");

        // Turn 2 (playerD): first strike and regular combat damage happen in two separate steps
        addTarget(playerD, playerB); // defender for first goaded creature
        addTarget(playerD, playerB); // defender for second goaded creature

        setStrictChooseMode(true);
        setStopAt(2, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        assertLife(playerB, 20 - 2 - 2);
        assertPermanentCount(playerA, "Treasure Token", 2);
    }

    @Test
    public void test_GoadedByAnotherPlayer_DamagesOpponent_CreatesTreasure() {
        // Whenever one or more goaded creatures deal combat damage to one of your opponents, create a Treasure token.
        addCard(Zone.BATTLEFIELD, playerA, "Puppet Master, String Puller"); // 2/4
        //
        // Goad all creatures you don't control.
        addCard(Zone.HAND, playerC, "Disrupt Decorum"); // {2}{R}{R}
        addCard(Zone.BATTLEFIELD, playerC, "Mountain", 4);
        addCard(Zone.BATTLEFIELD, playerB, "Grizzly Bears"); // 2/2

        // Turn 3 (playerC): playerC goads playerB's Grizzly Bears (not goaded by playerA)
        castSpell(3, PhaseStep.PRECOMBAT_MAIN, playerC, "Disrupt Decorum");

        // Turn 4 (playerB): goaded Grizzly Bears must attack and damages playerD (one of playerA's opponents)
        addTarget(playerB, playerD); // defender for goaded Grizzly Bears

        setStrictChooseMode(true);
        setStopAt(4, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        assertLife(playerD, 20 - 2);
        assertPermanentCount(playerA, "Treasure Token", 1);
    }

    @Test
    public void test_GoadedCreatureDamagesYou_NoTreasure() {
        // Whenever one or more goaded creatures deal combat damage to one of your opponents, create a Treasure token.
        addCard(Zone.BATTLEFIELD, playerA, "Puppet Master, String Puller"); // 2/4
        //
        // Goad all creatures you don't control.
        addCard(Zone.HAND, playerC, "Disrupt Decorum"); // {2}{R}{R}
        addCard(Zone.BATTLEFIELD, playerC, "Mountain", 4);
        addCard(Zone.BATTLEFIELD, playerB, "Grizzly Bears"); // 2/2

        // Turn 3 (playerC): playerC goads playerB's Grizzly Bears, so it can legally attack playerA
        castSpell(3, PhaseStep.PRECOMBAT_MAIN, playerC, "Disrupt Decorum");

        // Turn 4 (playerB): goaded Grizzly Bears must attack and deals combat damage to playerA (not an opponent of playerA)
        addTarget(playerB, playerA); // defender for goaded Grizzly Bears

        setStrictChooseMode(true);
        setStopAt(4, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        assertLife(playerA, 20 - 2);
        assertPermanentCount(playerA, "Treasure Token", 0);
    }

    @Test
    public void test_NonGoadedCreatureCombatDamage_NoTreasure() {
        // Whenever one or more goaded creatures deal combat damage to one of your opponents, create a Treasure token.
        addCard(Zone.BATTLEFIELD, playerA, "Puppet Master, String Puller"); // 2/4
        //
        addCard(Zone.BATTLEFIELD, playerD, "Grizzly Bears"); // 2/2, not goaded

        // Turn 2 (playerD): non-goaded creature deals combat damage to an opponent
        attack(2, playerD, "Grizzly Bears", playerB);

        setStrictChooseMode(true);
        setStopAt(2, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        assertLife(playerB, 20 - 2);
        assertPermanentCount(playerA, "Treasure Token", 0);
    }

    @Test
    public void test_GoadedCreatureNoncombatDamage_NoTreasure() {
        // Whenever one or more goaded creatures deal combat damage to one of your opponents, create a Treasure token.
        addCard(Zone.BATTLEFIELD, playerA, "Puppet Master, String Puller"); // 2/4
        // Goad all creatures you don't control.
        addCard(Zone.HAND, playerA, "Disrupt Decorum"); // {2}{R}{R}
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 4);
        //
        // {T}: This creature deals 1 damage to any target.
        addCard(Zone.BATTLEFIELD, playerD, "Prodigal Sorcerer"); // 1/1

        // Turn 1 (playerA): goad Prodigal Sorcerer
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Disrupt Decorum");

        // Turn 2 (playerD): noncombat damage to playerB does not trigger (and tapping prevents attacking)
        activateAbility(2, PhaseStep.PRECOMBAT_MAIN, playerD, "{T}: {this} deals 1 damage", playerB);

        setStrictChooseMode(true);
        setStopAt(2, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        assertLife(playerB, 20 - 1);
        assertPermanentCount(playerA, "Treasure Token", 0);
    }

    @Test
    public void test_GoadedCreatureDiesDealingCombatDamage_CreatesTreasure() {
        // Whenever one or more goaded creatures deal combat damage to one of your opponents, create a Treasure token.
        addCard(Zone.BATTLEFIELD, playerA, "Puppet Master, String Puller"); // 2/4
        // Goad all creatures you don't control.
        addCard(Zone.HAND, playerA, "Disrupt Decorum"); // {2}{R}{R}
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 4);
        //
        // Trample
        addCard(Zone.BATTLEFIELD, playerD, "Colossal Dreadmaw"); // 6/6 trample
        // Deathtouch
        addCard(Zone.BATTLEFIELD, playerB, "Typhoid Rats"); // 1/1 deathtouch

        // Turn 1 (playerA): goad Colossal Dreadmaw
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Disrupt Decorum");

        // Turn 2 (playerD): goaded Colossal Dreadmaw must attack, tramples over Typhoid Rats, and dies to deathtouch
        addTarget(playerD, playerB); // defender for goaded Colossal Dreadmaw
        block(2, playerB, "Typhoid Rats", "Colossal Dreadmaw");
        setChoiceAmount(playerD, 1); // assign 1 lethal damage to Typhoid Rats, 5 trample to playerB

        setStrictChooseMode(true);
        setStopAt(2, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        assertLife(playerB, 20 - 5);
        assertGraveyardCount(playerD, "Colossal Dreadmaw", 1);
        assertGraveyardCount(playerB, "Typhoid Rats", 1);
        assertPermanentCount(playerA, "Treasure Token", 1);
    }

    @Test
    public void test_BlinkedGoadedCreature_NoTreasure() {
        // Whenever one or more goaded creatures deal combat damage to one of your opponents, create a Treasure token.
        addCard(Zone.BATTLEFIELD, playerA, "Puppet Master, String Puller"); // 2/4
        // Goad all creatures you don't control.
        addCard(Zone.HAND, playerA, "Disrupt Decorum"); // {2}{R}{R}
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 4);
        //
        addCard(Zone.BATTLEFIELD, playerD, "Grizzly Bears"); // 2/2
        // Exile target creature you control, then return that card to the battlefield under your control.
        addCard(Zone.HAND, playerD, "Cloudshift"); // {W}
        addCard(Zone.BATTLEFIELD, playerD, "Plains");

        // Turn 1 (playerA): goad Grizzly Bears, then playerD blinks it into a new non-goaded object (CR 400.7)
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Disrupt Decorum");
        castSpell(1, PhaseStep.POSTCOMBAT_MAIN, playerD, "Cloudshift", "Grizzly Bears");

        // Turn 2 (playerD): the returned Grizzly Bears is no longer goaded
        attack(2, playerD, "Grizzly Bears", playerB);

        setStrictChooseMode(true);
        setStopAt(2, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        assertLife(playerB, 20 - 2);
        assertPermanentCount(playerA, "Treasure Token", 0);
    }
}
