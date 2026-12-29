package org.mage.test.cards.single.trk;

import mage.constants.PhaseStep;
import mage.constants.Zone;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestPlayerBase;

/**
 * Gray and Adira, Forever Joined {2}{U/R}{U/R}
 * <p>
 * At the beginning of combat on your turn, if you've cast a noncreature spell this turn, create a token that's a copy of target creature you control, except it isn't legendary. It gains haste until end of turn. Sacrifice it at the beginning of the next end step.
 */
public class GrayAndAdiraForeverJoinedTest extends CardTestPlayerBase {

    @Test
    public void test_Copy() {
        addCard(Zone.BATTLEFIELD, playerA, "Gray and Adira, Forever Joined");
        addCard(Zone.BATTLEFIELD, playerA, "Isamaru, Hound of Konda"); // 2/2
        addCard(Zone.HAND, playerA, "Sol Ring"); // {1} {T}: Add {C}{C}
        addCard(Zone.BATTLEFIELD, playerA, "Mountain");

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Sol Ring");
        addTarget(playerA, "Isamaru, Hound of Konda");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        assertPermanentCount(playerA, "Isamaru, Hound of Konda", 2);
    }

    @Test
    public void test_CreatureSpell_NoTrigger() {
        addCard(Zone.BATTLEFIELD, playerA, "Gray and Adira, Forever Joined");
        addCard(Zone.BATTLEFIELD, playerA, "Grizzly Bears"); // 2/2
        addCard(Zone.HAND, playerA, "Memnite"); // {0} 1/1

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Memnite");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        assertPermanentCount(playerA, "Grizzly Bears", 1);
        assertPermanentCount(playerA, "Memnite", 1);
    }

    @Test
    public void test_CopyItself() {
        setStrictChooseMode(true);
        addCard(Zone.BATTLEFIELD, playerA, "Gray and Adira, Forever Joined");
        addCard(Zone.BATTLEFIELD, playerA, "Mountain");
        addCard(Zone.HAND, playerA, "Shock"); // {R} {this} deals 2 damage to any target
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Shock", playerB);
        addTarget(playerA, "Gray and Adira, Forever Joined");
        checkPermanentCount("permanents", 1, PhaseStep.POSTCOMBAT_MAIN, playerA, "Gray and Adira, Forever Joined", 2);

        setStopAt(2, PhaseStep.PRECOMBAT_MAIN);
        execute();

        assertPermanentCount(playerA, "Gray and Adira, Forever Joined", 1);
        assertGraveyardCount(playerA, "Gray and Adira, Forever Joined", 0);
    }

    @Test
    public void test_CounteredSpell() {
        addCard(Zone.BATTLEFIELD, playerA, "Gray and Adira, Forever Joined");
        addCard(Zone.BATTLEFIELD, playerA, "Mountain");
        addCard(Zone.BATTLEFIELD, playerA, "Hill Giant"); // 3/3
        addCard(Zone.HAND, playerA, "Shock"); // {R} {this} deals 2 damage to any target
        addCard(Zone.HAND, playerB, "Counterspell"); // {U}{U} Counter target spell
        addCard(Zone.BATTLEFIELD, playerB, "Island", 2);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Shock", playerB);
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerB, "Counterspell", "Shock");
        addTarget(playerA, "Hill Giant");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        assertPermanentCount(playerA, "Hill Giant", 2);
        assertLife(playerB, 20);
    }
}
