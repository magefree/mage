package org.mage.test.cards.single.trc;

import mage.constants.PhaseStep;
import mage.constants.Zone;
import org.junit.Test;
import org.mage.test.player.TestPlayer;
import org.mage.test.serverside.base.CardTestCommander4Players;

/**
 * Tuvok, Chief Tactical Officer {2}{U}
 * <p>
 * Flash
 * When Tuvok enters during the declare attackers step, choose up to two target attacking creatures. For each of them, you may reselect which player or permanent that creature is attacking. (A creature can't attack its controller.)
 */
public class TuvokChiefTacticalOfficerMultiplayerTest extends CardTestCommander4Players {

    @Test
    public void test_ReselectDefender() {
        addCard(Zone.BATTLEFIELD, playerA, "Grizzly Bears"); // 2/2
        addCard(Zone.BATTLEFIELD, playerA, "Hill Giant"); // 3/3
        addCard(Zone.BATTLEFIELD, playerC, "Island", 3);
        addCard(Zone.HAND, playerC, "Tuvok, Chief Tactical Officer");

        attack(1, playerA, "Grizzly Bears", playerB);
        attack(1, playerA, "Hill Giant", playerB);
        castSpell(1, PhaseStep.DECLARE_ATTACKERS, playerC, "Tuvok, Chief Tactical Officer");
        addTarget(playerC, "Grizzly Bears");
        addTarget(playerC, TestPlayer.TARGET_SKIP);
        setChoice(playerC, true);
        addTarget(playerC, playerD);

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        assertLife(playerB, 17);
        assertLife(playerD, 18);
        assertLife(playerC, 20);
    }

    @Test
    public void test_TwoTargets_DeclineFirst() {
        addCard(Zone.BATTLEFIELD, playerA, "Grizzly Bears"); // 2/2
        addCard(Zone.BATTLEFIELD, playerA, "Hill Giant"); // 3/3
        addCard(Zone.BATTLEFIELD, playerB, "Island", 3);
        addCard(Zone.COMMAND, playerB, "Tuvok, Chief Tactical Officer");

        attack(1, playerA, "Grizzly Bears", playerB);
        attack(1, playerA, "Hill Giant", playerB);
        castSpell(1, PhaseStep.DECLARE_ATTACKERS, playerB, "Tuvok, Chief Tactical Officer");
        addTarget(playerB, "Grizzly Bears");
        addTarget(playerB, "Hill Giant");
        setChoice(playerB, false);
        setChoice(playerB, true);
        addTarget(playerB, playerD);

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        assertPermanentCount(playerB, "Tuvok, Chief Tactical Officer", 1);
        assertLife(playerB, 18);
        assertLife(playerC, 20);
        assertLife(playerD, 17);
    }
}
