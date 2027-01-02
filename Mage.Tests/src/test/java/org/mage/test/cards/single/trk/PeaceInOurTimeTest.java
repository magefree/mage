package org.mage.test.cards.single.trk;

import mage.constants.PhaseStep;
import mage.constants.Zone;
import org.junit.Assert;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestPlayerBase;

import static org.junit.Assert.assertFalse;

/**
 * Peace in Our Time {3}{W}
 * <p>
 * At the beginning of combat on each player's turn, that player may draw a card. If they do, they can't attack this turn and you put a peace counter on this enchantment.
 * At the beginning of your upkeep, if this enchantment has twelve or more peace counters on it, you win the game.
 */
public class PeaceInOurTimeTest extends CardTestPlayerBase {

    @Test
    public void test_OpponentDraws() {
        addCard(Zone.BATTLEFIELD, playerA, "Peace in Our Time");
        addCard(Zone.BATTLEFIELD, playerB, "Grizzly Bears"); // 2/2

        setChoice(playerA, false);
        setChoice(playerB, true);

        setStrictChooseMode(true);
        setStopAt(2, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        assertCounterCount(playerA, "Peace in Our Time", "peace", 1);
    }

    @Test
    public void test_Draw_CantAttack() {
        addCard(Zone.BATTLEFIELD, playerA, "Peace in Our Time");
        addCard(Zone.BATTLEFIELD, playerB, "Grizzly Bears"); // 2/2

        setChoice(playerA, false);
        setChoice(playerB, true);
        runCode("check", 2, PhaseStep.POSTCOMBAT_MAIN, playerB, (info, player, game) -> Assert.assertFalse(
                game.getBattlefield().getAllActivePermanents(playerB.getId()).get(0).canAttack(playerA.getId(), game)));

        setStrictChooseMode(true);
        setStopAt(2, PhaseStep.END_TURN);
        execute();
    }

    @Test
    public void test_Decline_CanAttack() {
        addCard(Zone.BATTLEFIELD, playerA, "Peace in Our Time");
        addCard(Zone.BATTLEFIELD, playerB, "Grizzly Bears"); // 2/2
        addCard(Zone.BATTLEFIELD, playerA, "Hill Giant"); // 3/3

        setChoice(playerA, false);
        setChoice(playerB, true);
        setChoice(playerA, true);
        setChoice(playerB, false);
        attack(1, playerA, "Hill Giant");
        checkMayAttackDefender("check", 4, playerB, "Grizzly Bears", playerA, true);

        setStrictChooseMode(true);
        setStopAt(4, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        assertLife(playerB, 17);
        assertCounterCount(playerA, "Peace in Our Time", "peace", 2);
    }

    @Test
    public void test_CantDraw() {
        addCard(Zone.BATTLEFIELD, playerA, "Peace in Our Time");
        addCard(Zone.BATTLEFIELD, playerA, "Narset, Parter of Veils");

        setChoice(playerA, false);

        setStrictChooseMode(true);
        setStopAt(2, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        assertHandCount(playerB, 1);
        assertCounterCount(playerA, "Peace in Our Time", "peace", 0);
    }

    @Test
    public void test_ReplacedDraw() {
        addCard(Zone.BATTLEFIELD, playerA, "Peace in Our Time");
        addCard(Zone.GRAVEYARD, playerA, "Stinkweed Imp"); // 1/2 flying
        addCard(Zone.LIBRARY, playerA, "Forest", 5);

        setChoice(playerA, true);
        setChoice(playerA, true);

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        assertHandCount(playerA, "Stinkweed Imp", 1);
        assertCounterCount(playerA, "Peace in Our Time", "peace", 1);
    }
}
