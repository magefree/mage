package org.mage.test.cards.single.trk;

import mage.constants.PhaseStep;
import mage.constants.Zone;
import org.junit.Test;
import org.mage.test.player.TestPlayer;
import org.mage.test.serverside.base.CardTestPlayerBase;

/**
 * Miles O'Brien, Transporter Ops {2}{W}
 * <p>
 * When Miles O'Brien enters, return up to one other target creature or artifact you control to its owner's hand.
 * At the beginning of each end step, if a permanent was returned to your hand from the battlefield this turn, draw a card.
 */
public class MilesOBrienTransporterOpsTest extends CardTestPlayerBase {

    @Test
    public void test_ReturnAndDraw() {
        addCard(Zone.HAND, playerA, "Miles O'Brien, Transporter Ops");
        addCard(Zone.BATTLEFIELD, playerA, "Plains", 3);
        addCard(Zone.BATTLEFIELD, playerA, "Sol Ring"); // {T}: Add {C}{C}

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Miles O'Brien, Transporter Ops");
        addTarget(playerA, "Sol Ring");

        setStrictChooseMode(true);
        setStopAt(2, PhaseStep.PRECOMBAT_MAIN);
        execute();

        assertHandCount(playerA, "Sol Ring", 1);
        assertHandCount(playerA, 2);
    }

    @Test
    public void test_OpponentsTurn_OwnHandOnly() {
        addCard(Zone.BATTLEFIELD, playerA, "Miles O'Brien, Transporter Ops");
        addCard(Zone.BATTLEFIELD, playerA, "Memnite"); // 1/1
        addCard(Zone.BATTLEFIELD, playerB, "Island", 2);
        addCard(Zone.BATTLEFIELD, playerB, "Grizzly Bears"); // 2/2
        addCard(Zone.HAND, playerB, "Unsummon", 2); // {U} Return target creature to its owner's hand

        castSpell(1, PhaseStep.POSTCOMBAT_MAIN, playerB, "Unsummon", "Grizzly Bears");
        checkHandCount("hand", 2, PhaseStep.UPKEEP, playerA, 0);
        castSpell(2, PhaseStep.PRECOMBAT_MAIN, playerB, "Unsummon", "Memnite");

        setStrictChooseMode(true);
        setStopAt(3, PhaseStep.UPKEEP);
        execute();

        assertHandCount(playerA, "Memnite", 1);
        assertHandCount(playerA, 2);
    }

    @Test
    public void test_Token() {
        addCard(Zone.BATTLEFIELD, playerA, "Miles O'Brien, Transporter Ops");
        addCard(Zone.HAND, playerA, "Raise the Alarm"); // {1}{W} Create two 1/1 white Soldier creature tokens
        addCard(Zone.HAND, playerA, "Unsummon"); // {U} Return target creature to its owner's hand
        addCard(Zone.BATTLEFIELD, playerA, "Tundra", 3);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Raise the Alarm", true);
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Unsummon", "Soldier Token");

        setStrictChooseMode(true);
        setStopAt(2, PhaseStep.UPKEEP);
        execute();

        assertPermanentCount(playerA, "Soldier Token", 1);
        assertHandCount(playerA, 1);
    }

    @Test
    public void test_EntersLater() {
        addCard(Zone.HAND, playerA, "Miles O'Brien, Transporter Ops");
        addCard(Zone.HAND, playerA, "Unsummon"); // {U} Return target creature to its owner's hand
        addCard(Zone.BATTLEFIELD, playerA, "Tundra", 4);
        addCard(Zone.BATTLEFIELD, playerA, "Grizzly Bears"); // 2/2

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Unsummon", "Grizzly Bears", true);
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Miles O'Brien, Transporter Ops", true);

        addTarget(playerA, TestPlayer.TARGET_SKIP);

        setStrictChooseMode(true);
        setStopAt(2, PhaseStep.UPKEEP);
        execute();

        assertHandCount(playerA, 2);
    }
}
