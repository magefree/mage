package org.mage.test.multiplayer;

import mage.abilities.hint.HintUtils;
import mage.constants.PhaseStep;
import mage.constants.Zone;
import mage.game.Game;
import mage.game.permanent.Permanent;
import org.jsoup.Jsoup;
import org.junit.Assert;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestMultiPlayerBaseWithRangeAll;

import java.util.List;

/**
 * Tests PlayersLostLifeHint output, controller-first range order, life-loss
 * accumulation across events, turn reset, and exclusion of departed players.
 *
 * @author JayDi85
 */
public class PlayersLostLifeHintTest extends CardTestMultiPlayerBaseWithRangeAll {

    private static void assertLostLifeHint(Permanent permanent, Game game, String expectedVisible, String expectedRaw) {
        Assert.assertNotNull("Expected permanent on battlefield", permanent);
        List<String> rules = permanent.getRules(game);
        int hintMarkIndex = rules.indexOf(HintUtils.HINT_START_MARK);
        Assert.assertTrue("Expected hint section in rules: " + rules, hintMarkIndex >= 0);
        List<String> hints = rules.subList(hintMarkIndex + 1, rules.size());
        String lostLifeHint = hints.stream()
                .filter(h -> h.startsWith("Lost life this turn: "))
                .findFirst()
                .orElse(null);
        Assert.assertNotNull("Expected lost-life hint in " + hints, lostLifeHint);
        Assert.assertEquals("Raw HTML lost-life hint mismatch", expectedRaw, lostLifeHint);
        Assert.assertEquals("Visible lost-life hint mismatch", expectedVisible, Jsoup.parse(lostLifeHint).text());
    }

    @Test
    public void test_LostLifeHint_ControllerFirstAndRangeOrderAndTurnReset_WoundReflection() {
        // At the beginning of each end step, each opponent loses life equal to the life they lost this turn.
        addCard(Zone.BATTLEFIELD, playerA, "Wound Reflection");
        // At the beginning of each end step, each opponent loses life equal to the life they lost this turn.
        addCard(Zone.BATTLEFIELD, playerB, "Wound Reflection");

        // Target player draws two cards and loses 2 life.
        addCard(Zone.HAND, playerA, "Sign in Blood");
        // Lightning Bolt deals 3 damage to any target.
        addCard(Zone.HAND, playerA, "Lightning Bolt");
        // Lava Axe deals 5 damage to target player or planeswalker.
        addCard(Zone.HAND, playerA, "Lava Axe");
        addCard(Zone.BATTLEFIELD, playerA, "Swamp", 2);
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 6);

        // Before any life loss on turn 1: all players start at 0, controller first in range order (A -> D -> C -> B)
        runCode("check initial hints", 1, PhaseStep.PRECOMBAT_MAIN, playerA, (info, player, game) -> {
            Permanent permA = getPermanent("Wound Reflection", playerA);
            assertLostLifeHint(
                    permA, game,
                    "Lost life this turn: PlayerA (0), PlayerD (0), PlayerC (0), PlayerB (0)",
                    "Lost life this turn: " + playerA.getLogName() + " (0), "
                            + playerD.getLogName() + " (0), "
                            + playerC.getLogName() + " (0), "
                            + playerB.getLogName() + " (0)"
            );
            Permanent permB = getPermanent("Wound Reflection", playerB);
            assertLostLifeHint(
                    permB, game,
                    "Lost life this turn: PlayerB (0), PlayerA (0), PlayerD (0), PlayerC (0)",
                    "Lost life this turn: " + playerB.getLogName() + " (0), "
                            + playerA.getLogName() + " (0), "
                            + playerD.getLogName() + " (0), "
                            + playerC.getLogName() + " (0)"
            );
        });

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Sign in Blood", playerA);
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Lightning Bolt", playerD);
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Lava Axe", playerB);
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);

        // After life loss on turn 1: each controller sees themselves first, then remaining players in range order
        runCode("check updated hints", 1, PhaseStep.POSTCOMBAT_MAIN, playerA, (info, player, game) -> {
            Permanent permA = getPermanent("Wound Reflection", playerA);
            assertLostLifeHint(
                    permA, game,
                    "Lost life this turn: PlayerA (2), PlayerD (3), PlayerC (0), PlayerB (5)",
                    "Lost life this turn: " + playerA.getLogName() + " (2), "
                            + playerD.getLogName() + " (3), "
                            + playerC.getLogName() + " (0), "
                            + playerB.getLogName() + " (5)"
            );
            Permanent permB = getPermanent("Wound Reflection", playerB);
            assertLostLifeHint(
                    permB, game,
                    "Lost life this turn: PlayerB (5), PlayerA (2), PlayerD (3), PlayerC (0)",
                    "Lost life this turn: " + playerB.getLogName() + " (5), "
                            + playerA.getLogName() + " (2), "
                            + playerD.getLogName() + " (3), "
                            + playerC.getLogName() + " (0)"
            );
        });

        // On turn 2 (PlayerD's turn), lost life counters reset to 0
        runCode("check reset on next turn", 2, PhaseStep.PRECOMBAT_MAIN, playerD, (info, player, game) -> {
            Permanent permA = getPermanent("Wound Reflection", playerA);
            assertLostLifeHint(
                    permA, game,
                    "Lost life this turn: PlayerA (0), PlayerD (0), PlayerC (0), PlayerB (0)",
                    "Lost life this turn: " + playerA.getLogName() + " (0), "
                            + playerD.getLogName() + " (0), "
                            + playerC.getLogName() + " (0), "
                            + playerB.getLogName() + " (0)"
            );
        });

        setStrictChooseMode(true);
        setStopAt(2, PhaseStep.POSTCOMBAT_MAIN);
        execute();
    }

    @Test
    public void test_LostLifeHint_AccumulatesMultipleEvents_AstarionTheDecadent() {
        // At the beginning of your end step, choose one --
        // * Feed -- Target opponent loses life equal to the amount of life they lost this turn.
        addCard(Zone.BATTLEFIELD, playerA, "Astarion, the Decadent");

        // Target player draws two cards and loses 2 life.
        addCard(Zone.HAND, playerA, "Sign in Blood", 2);
        // Lightning Bolt deals 3 damage to any target.
        addCard(Zone.HAND, playerA, "Lightning Bolt");
        // Shock deals 2 damage to any target.
        addCard(Zone.HAND, playerA, "Shock");
        addCard(Zone.BATTLEFIELD, playerA, "Swamp", 4);
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 2);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Sign in Blood", playerB);
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Lightning Bolt", playerB);
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Shock", playerC);
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Sign in Blood", playerA);
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);

        runCode("check accumulated life loss", 1, PhaseStep.POSTCOMBAT_MAIN, playerA, (info, player, game) -> {
            Permanent astarion = getPermanent("Astarion, the Decadent", playerA);
            assertLostLifeHint(
                    astarion, game,
                    "Lost life this turn: PlayerA (2), PlayerD (0), PlayerC (2), PlayerB (5)",
                    "Lost life this turn: " + playerA.getLogName() + " (2), "
                            + playerD.getLogName() + " (0), "
                            + playerC.getLogName() + " (2), "
                            + playerB.getLogName() + " (5)"
            );
        });

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.POSTCOMBAT_MAIN);
        execute();
    }

    @Test
    public void test_LostLifeHint_ExcludesPlayerWhoLeftGame_ArchfiendOfDespair() {
        // At the beginning of each end step, each opponent loses life equal to the life that player lost this turn.
        addCard(Zone.BATTLEFIELD, playerA, "Archfiend of Despair");

        // Lava Axe deals 5 damage to target player or planeswalker.
        addCard(Zone.HAND, playerA, "Lava Axe", 4);
        // Lightning Bolt deals 3 damage to any target.
        addCard(Zone.HAND, playerA, "Lightning Bolt");
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 21);

        // Deal 3 damage to PlayerB, then deal lethal 20 damage to PlayerD so PlayerD leaves the game
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Lightning Bolt", playerB);
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN, playerA);
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Lava Axe", playerD);
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN, playerA);
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Lava Axe", playerD);
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN, playerA);
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Lava Axe", playerD);
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN, playerA);
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Lava Axe", playerD);
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN, playerA);

        runCode("check departed player excluded", 1, PhaseStep.POSTCOMBAT_MAIN, playerA, (info, player, game) -> {
            Assert.assertFalse("PlayerD must have left the game", playerD.isInGame());
            Permanent archfiend = getPermanent("Archfiend of Despair", playerA);
            assertLostLifeHint(
                    archfiend, game,
                    "Lost life this turn: PlayerA (0), PlayerC (0), PlayerB (3)",
                    "Lost life this turn: " + playerA.getLogName() + " (0), "
                            + playerC.getLogName() + " (0), "
                            + playerB.getLogName() + " (3)"
            );
        });

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.POSTCOMBAT_MAIN);
        execute();
    }
}
