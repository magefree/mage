package org.mage.test.cards.single.trk;

import mage.constants.PhaseStep;
import mage.constants.Zone;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestPlayerBase;

/**
 * The Inner Light {3}{G}{W}
 * <p>
 * (As this Saga enters and after your draw step, add a lore counter. Sacrifice after III.)
 * I — Return target green or white creature card from your graveyard to the battlefield.
 * II — Choose target creature. Whenever it deals combat damage to a player this turn, you draw that many cards.
 * III — You gain life equal to the greatest power among creatures you control. Create a Treasure token.
 */
public class TheInnerLightTest extends CardTestPlayerBase {

    @Test
    public void test_FirstChapter() {
        addCard(Zone.HAND, playerA, "The Inner Light");
        addCard(Zone.BATTLEFIELD, playerA, "Plains", 3);
        addCard(Zone.BATTLEFIELD, playerA, "Forest", 2);
        addCard(Zone.GRAVEYARD, playerA, "Grizzly Bears"); // 2/2

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "The Inner Light");
        addTarget(playerA, "Grizzly Bears");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        assertPermanentCount(playerA, "Grizzly Bears", 1);
    }

    @Test
    public void test_SecondAndThirdChapters() {
        addCard(Zone.HAND, playerA, "The Inner Light");
        addCard(Zone.BATTLEFIELD, playerA, "Forest", 5);
        addCard(Zone.BATTLEFIELD, playerA, "Plains");
        addCard(Zone.GRAVEYARD, playerA, "Grizzly Bears"); // 2/2

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "The Inner Light");
        attack(3, playerA, "Grizzly Bears");
        checkHandCount("hand", 3, PhaseStep.POSTCOMBAT_MAIN, playerA, 3);

        addTarget(playerA, "Grizzly Bears"); // I chapter
        addTarget(playerA, "Grizzly Bears"); // II chapter

        setStrictChooseMode(true);
        setStopAt(5, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        assertLife(playerB, 18);
        assertLife(playerA, 22);
        assertPermanentCount(playerA, "Treasure Token", 1);
    }

    @Test
    public void test_DoubleStrike() {
        setStrictChooseMode(true);
        addCard(Zone.HAND, playerA, "The Inner Light");
        addCard(Zone.BATTLEFIELD, playerA, "Savannah", 5);
        addCard(Zone.BATTLEFIELD, playerA, "Fencing Ace"); // 1/1 double strike
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "The Inner Light");
        addTarget(playerA, "Fencing Ace");
        attack(3, playerA, "Fencing Ace");
        attack(5, playerA, "Fencing Ace");

        setStopAt(5, PhaseStep.END_TURN);
        execute();

        assertLife(playerB, 16);
        assertHandCount(playerA, 2 + 2);
        assertLife(playerA, 21);
        assertPermanentCount(playerA, "Treasure Token", 1);
    }

    @Test
    public void test_NoncombatDamage() {
        addCard(Zone.HAND, playerA, "The Inner Light");
        addCard(Zone.BATTLEFIELD, playerA, "Savannah", 5);
        addCard(Zone.BATTLEFIELD, playerA, "Prodigal Sorcerer"); // 1/1, {T}: This creature deals 1 damage to any target

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "The Inner Light");
        addTarget(playerA, "Prodigal Sorcerer");
        activateAbility(3, PhaseStep.POSTCOMBAT_MAIN, playerA, "{T}: {this} deals", playerB);

        setStrictChooseMode(true);
        setStopAt(3, PhaseStep.END_TURN);
        execute();

        assertLife(playerB, 19);
        assertHandCount(playerA, 1);
    }
}
