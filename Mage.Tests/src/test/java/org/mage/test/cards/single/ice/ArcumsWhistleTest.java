package org.mage.test.cards.single.ice;

import mage.constants.PhaseStep;
import mage.constants.Zone;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestPlayerBase;

/**
 * Arcum's Whistle {3}
 * <p>
 * {3}, {T}: Choose target non-Wall creature the active player has controlled continuously since the beginning of the turn. That player may pay {X}, where X is that creature's mana value. If they don't pay, the creature attacks this turn if able, and at the beginning of the next end step, destroy it if it didn't attack this turn. Activate only before attackers are declared.
 */
public class ArcumsWhistleTest extends CardTestPlayerBase {

    @Test
    public void test_NotPaid_DidNotAttack_Destroyed() {
        // The creature is tapped before attackers, so it can't attack and is destroyed.
        addCard(Zone.BATTLEFIELD, playerA, "Arcum's Whistle");
        addCard(Zone.BATTLEFIELD, playerA, "Island", 4);
        addCard(Zone.HAND, playerA, "Twiddle"); // {U} You may tap or untap target artifact, creature, or land
        addCard(Zone.BATTLEFIELD, playerB, "Hill Giant"); // 3/3
        addCard(Zone.BATTLEFIELD, playerB, "Wall of Wood"); // 0/3 defender

        activateAbility(2, PhaseStep.PRECOMBAT_MAIN, playerA, "{3}, {T}: Choose", "Hill Giant");
        setChoice(playerB, "No");
        waitStackResolved(2, PhaseStep.PRECOMBAT_MAIN);
        castSpell(2, PhaseStep.BEGIN_COMBAT, playerA, "Twiddle", "Hill Giant");
        setChoice(playerA, "Yes");

        setStrictChooseMode(true);
        setStopAt(3, PhaseStep.UPKEEP);
        execute();

        assertGraveyardCount(playerB, "Hill Giant", 1);
        assertPermanentCount(playerB, "Wall of Wood", 1);
    }

    @Test
    public void test_Paid_NothingHappens() {
        addCard(Zone.BATTLEFIELD, playerA, "Arcum's Whistle");
        addCard(Zone.BATTLEFIELD, playerA, "Island", 3);
        addCard(Zone.BATTLEFIELD, playerB, "Grizzly Bears"); // 2/2
        addCard(Zone.BATTLEFIELD, playerB, "Forest", 2);

        activateAbility(2, PhaseStep.PRECOMBAT_MAIN, playerA, "{3}, {T}: Choose", "Grizzly Bears");
        setChoice(playerB, "Yes");

        checkPlayableAbility("not playable", 2, PhaseStep.POSTCOMBAT_MAIN, playerA, "{3}, {T}: Choose", false);

        setStrictChooseMode(true);
        setStopAt(3, PhaseStep.UPKEEP);
        execute();

        assertPermanentCount(playerB, "Grizzly Bears", 1);
        assertLife(playerA, 20);
    }

    @Test
    public void test_NotPaid_MustAttack_Survives() {
        addCard(Zone.BATTLEFIELD, playerA, "Arcum's Whistle");
        addCard(Zone.BATTLEFIELD, playerA, "Island", 3);
        addCard(Zone.BATTLEFIELD, playerB, "Grizzly Bears"); // 2/2
        addCard(Zone.BATTLEFIELD, playerB, "Plains", 1);
        addCard(Zone.HAND, playerB, "Savannah Lions"); // {W} 2/1

        castSpell(2, PhaseStep.PRECOMBAT_MAIN, playerB, "Savannah Lions");
        waitStackResolved(2, PhaseStep.PRECOMBAT_MAIN);

        activateAbility(2, PhaseStep.PRECOMBAT_MAIN, playerA, "{3}, {T}: Choose", "Grizzly Bears");
        setChoice(playerB, "No");

        setStrictChooseMode(true);
        setStopAt(3, PhaseStep.UPKEEP);
        execute();

        assertPermanentCount(playerB, "Grizzly Bears", 1);
        assertPermanentCount(playerB, "Savannah Lions", 1);
        assertLife(playerA, 18);
    }

    @Test
    public void test_CantTargetWallOrNewCreature() {
        addCard(Zone.BATTLEFIELD, playerA, "Arcum's Whistle");
        addCard(Zone.BATTLEFIELD, playerA, "Island", 3);
        addCard(Zone.BATTLEFIELD, playerB, "Wall of Wood"); // 0/3 defender
        addCard(Zone.BATTLEFIELD, playerB, "Mountain", 1);
        addCard(Zone.HAND, playerB, "Raging Goblin"); // {R} 1/1 haste

        castSpell(2, PhaseStep.PRECOMBAT_MAIN, playerB, "Raging Goblin");
        waitStackResolved(2, PhaseStep.PRECOMBAT_MAIN);
        checkPlayableAbility("not playable", 2, PhaseStep.PRECOMBAT_MAIN, playerA, "{3}, {T}: Choose", false);

        setStrictChooseMode(true);
        setStopAt(2, PhaseStep.BEGIN_COMBAT);
        execute();
    }

    @Test
    public void test_SecondCombat_CantActivate() {
        // Only before attackers are declared in the first combat phase of the turn.
        addCard(Zone.BATTLEFIELD, playerA, "Arcum's Whistle");
        addCard(Zone.BATTLEFIELD, playerA, "Island", 3);
        addCard(Zone.BATTLEFIELD, playerB, "Grizzly Bears"); // 2/2
        addCard(Zone.BATTLEFIELD, playerB, "Mountain", 4);
        addCard(Zone.HAND, playerB, "Relentless Assault"); // {2}{R}{R}

        castSpell(2, PhaseStep.POSTCOMBAT_MAIN, playerB, "Relentless Assault");
        waitStackResolved(2, PhaseStep.POSTCOMBAT_MAIN);
        runCode("check", 2, PhaseStep.POSTCOMBAT_MAIN, playerA, (info, player, game) -> {
            checkPlayableAbility("not playable", 2, PhaseStep.BEGIN_COMBAT, playerA, "{3}, {T}: Choose", false);
        });

        setStrictChooseMode(true);
        setStopAt(2, PhaseStep.END_TURN);
        execute();
    }

    @Test
    public void test_SkippedCombat_CantActivateInPostcombat() {
        addCard(Zone.BATTLEFIELD, playerA, "Arcum's Whistle");
        addCard(Zone.BATTLEFIELD, playerA, "Plains", 7);
        addCard(Zone.HAND, playerA, "Stonehorn Dignitary"); // {3}{W} 1/4
        addCard(Zone.BATTLEFIELD, playerB, "Grizzly Bears"); // 2/2

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Stonehorn Dignitary");
        addTarget(playerA, playerB);
        checkPlayableAbility("playable", 2, PhaseStep.PRECOMBAT_MAIN, playerA, "{3}, {T}: Choose", true);
        checkPlayableAbility("not playable", 2, PhaseStep.POSTCOMBAT_MAIN, playerA, "{3}, {T}: Choose", false);

        setStrictChooseMode(true);
        setStopAt(2, PhaseStep.END_TURN);
        execute();
    }
}
