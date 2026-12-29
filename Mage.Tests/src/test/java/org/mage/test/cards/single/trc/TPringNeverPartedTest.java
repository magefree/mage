package org.mage.test.cards.single.trc;

import mage.constants.PhaseStep;
import mage.constants.Zone;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestPlayerBase;
import org.mage.test.serverside.base.impl.CardTestPlayerAPIImpl.StackClause;

import static org.junit.Assert.*;

/**
 * T'Pring, Never Parted {3}{G}{U}
 * <p>
 * Kal-if-fee — When T'Pring enters, choose another target creature you control and target creature an opponent controls. You may have the chosen creatures fight each other. Whenever a creature that fought this way dies this turn, you draw a card.
 */
public class TPringNeverPartedTest extends CardTestPlayerBase {

    @Test
    public void test_BothDie() {
        addCard(Zone.BATTLEFIELD, playerA, "Tropical Island", 5);
        addCard(Zone.BATTLEFIELD, playerA, "Grizzly Bears"); // 2/2
        addCard(Zone.BATTLEFIELD, playerB, "Runeclaw Bear"); // 2/2
        addCard(Zone.HAND, playerA, "T'Pring, Never Parted");

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "T'Pring, Never Parted");
        setChoice(playerA, true);

        addTarget(playerA, "Grizzly Bears");
        addTarget(playerA, "Runeclaw Bear");
        setChoice(playerA, "When that creature dies"); // x2 triggers

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertGraveyardCount(playerA, "Grizzly Bears", 1);
        assertGraveyardCount(playerB, "Runeclaw Bear", 1);
        assertHandCount(playerA, 2);
    }

    @Test
    public void test_Decline() {
        addCard(Zone.BATTLEFIELD, playerA, "Tropical Island", 5);
        addCard(Zone.BATTLEFIELD, playerA, "Grizzly Bears"); // 2/2
        addCard(Zone.BATTLEFIELD, playerB, "Runeclaw Bear"); // 2/2
        addCard(Zone.HAND, playerA, "T'Pring, Never Parted");

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "T'Pring, Never Parted");
        setChoice(playerA, false);

        addTarget(playerA, "Grizzly Bears");
        addTarget(playerA, "Runeclaw Bear");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertPermanentCount(playerA, "Grizzly Bears", 1);
        assertPermanentCount(playerB, "Runeclaw Bear", 1);
        assertHandCount(playerA, 0);
    }

    @Test
    public void test_DiesLaterThisTurn() {
        addCard(Zone.BATTLEFIELD, playerA, "Tropical Island", 5);
        addCard(Zone.HAND, playerA, "T'Pring, Never Parted");
        addCard(Zone.BATTLEFIELD, playerA, "Serra Angel"); // 4/4 flying, vigilance
        addCard(Zone.BATTLEFIELD, playerB, "Hill Giant"); // 3/3

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "T'Pring, Never Parted");

        addCard(Zone.BATTLEFIELD, playerA, "Swamp", 7);
        addCard(Zone.HAND, playerA, "Hero's Downfall"); // {1}{B}{B} Destroy target creature or planeswalker
        addCard(Zone.HAND, playerA, "Bone Splinters"); // {B} As an additional cost to cast this spell, sacrifice a creature. Destroy target creature
        setChoice(playerA, true);
        castSpell(1, PhaseStep.POSTCOMBAT_MAIN, playerA, "Bone Splinters", "T'Pring, Never Parted");
        setChoice(playerA, "Serra Angel");

        addTarget(playerA, "Serra Angel");
        addTarget(playerA, "Hill Giant");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertGraveyardCount(playerB, "Hill Giant", 1);
        assertHandCount(playerA, 3);
        assertGraveyardCount(playerA, "Serra Angel", 1);
    }

    @Test
    public void test_DiesNextTurn() {
        addCard(Zone.BATTLEFIELD, playerA, "Tropical Island", 5);
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 4);
        addCard(Zone.BATTLEFIELD, playerA, "Grizzly Bears"); // 2/2
        addCard(Zone.BATTLEFIELD, playerB, "Memnite"); // 1/1
        addCard(Zone.HAND, playerA, "T'Pring, Never Parted");
        addCard(Zone.HAND, playerA, "Lightning Bolt"); // {R} {this} deals 3 damage to any target

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "T'Pring, Never Parted");
        addTarget(playerA, "Grizzly Bears");
        addTarget(playerA, "Memnite");
        setChoice(playerA, true);
        castSpell(2, PhaseStep.PRECOMBAT_MAIN, playerA, "Lightning Bolt", "Grizzly Bears");

        setStrictChooseMode(true);
        setStopAt(2, PhaseStep.BEGIN_COMBAT);
        execute();

        assertGraveyardCount(playerB, "Memnite", 1);
        assertGraveyardCount(playerA, "Grizzly Bears", 1);
        assertHandCount(playerA, 1);
    }

    @Test
    public void test_IllegalTarget() {
        addCard(Zone.BATTLEFIELD, playerA, "Tropical Island", 5);
        addCard(Zone.HAND, playerA, "T'Pring, Never Parted");
        addCard(Zone.BATTLEFIELD, playerA, "Serra Angel"); // 4/4 flying, vigilance
        addCard(Zone.BATTLEFIELD, playerB, "Hill Giant"); // 3/3

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "T'Pring, Never Parted");

        addCard(Zone.BATTLEFIELD, playerB, "Plains");
        addCard(Zone.HAND, playerB, "Cloudshift"); // {W}
        addTarget(playerA, "Serra Angel");
        addTarget(playerA, "Hill Giant");
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerB, "Cloudshift", "Hill Giant", "T'Pring, Never Parted", StackClause.WHILE_NOT_ON_STACK);

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertPermanentCount(playerB, "Hill Giant", 1);
        assertHandCount(playerA, 0);
    }
}
