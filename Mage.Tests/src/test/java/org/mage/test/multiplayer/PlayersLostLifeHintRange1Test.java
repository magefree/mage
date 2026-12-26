package org.mage.test.multiplayer;

import mage.abilities.hint.HintUtils;
import mage.constants.PhaseStep;
import mage.constants.Zone;
import mage.game.Game;
import mage.game.permanent.Permanent;
import org.jsoup.Jsoup;
import org.junit.Assert;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestMultiPlayerBase;

import java.util.List;

/**
 * Tests PlayersLostLifeHint with Range of Influence 1 (only players in range are shown).
 *
 * @author JayDi85
 */
public class PlayersLostLifeHintRange1Test extends CardTestMultiPlayerBase {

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
    public void test_LostLifeHint_RangeOfInfluenceOne_ExcludesOutOfRangePlayer_WoundReflection() {
        // Player order: A -> D -> C -> B
        // Range 1: PlayerA sees [A, D, B] (not C); PlayerC sees [C, B, D] (not A)
        //
        // At the beginning of each end step, each opponent loses life equal to the life they lost this turn.
        addCard(Zone.BATTLEFIELD, playerA, "Wound Reflection");
        // At the beginning of each end step, each opponent loses life equal to the life they lost this turn.
        addCard(Zone.BATTLEFIELD, playerC, "Wound Reflection");

        // Target player draws two cards and loses 2 life.
        addCard(Zone.HAND, playerA, "Sign in Blood");
        // Lightning Bolt deals 3 damage to any target.
        addCard(Zone.HAND, playerA, "Lightning Bolt");
        addCard(Zone.BATTLEFIELD, playerA, "Swamp", 2);
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 1);

        // Target player draws two cards and loses 2 life.
        addCard(Zone.HAND, playerC, "Sign in Blood");
        // Lightning Bolt deals 3 damage to any target.
        addCard(Zone.HAND, playerC, "Lightning Bolt");
        addCard(Zone.BATTLEFIELD, playerC, "Swamp", 2);
        addCard(Zone.BATTLEFIELD, playerC, "Mountain", 1);

        // Turn 1 (PlayerA): PlayerA loses 2 life, PlayerD takes 3 damage
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Sign in Blood", playerA);
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Lightning Bolt", playerD);
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);

        runCode("check turn 1 hints in range 1", 1, PhaseStep.POSTCOMBAT_MAIN, playerA, (info, player, game) -> {
            Permanent permA = getPermanent("Wound Reflection", playerA);
            assertLostLifeHint(
                    permA, game,
                    "Lost life this turn: PlayerA (2), PlayerD (3), PlayerB (0)",
                    "Lost life this turn: " + playerA.getLogName() + " (2), "
                            + playerD.getLogName() + " (3), "
                            + playerB.getLogName() + " (0)"
            );
            Permanent permC = getPermanent("Wound Reflection", playerC);
            assertLostLifeHint(
                    permC, game,
                    "Lost life this turn: PlayerC (0), PlayerB (0), PlayerD (3)",
                    "Lost life this turn: " + playerC.getLogName() + " (0), "
                            + playerB.getLogName() + " (0), "
                            + playerD.getLogName() + " (3)"
            );
        });

        // Turn 3 (PlayerC): PlayerC loses 2 life, PlayerB takes 3 damage
        castSpell(3, PhaseStep.PRECOMBAT_MAIN, playerC, "Sign in Blood", playerC);
        waitStackResolved(3, PhaseStep.PRECOMBAT_MAIN);
        castSpell(3, PhaseStep.PRECOMBAT_MAIN, playerC, "Lightning Bolt", playerB);
        waitStackResolved(3, PhaseStep.PRECOMBAT_MAIN);

        runCode("check turn 3 hints in range 1", 3, PhaseStep.POSTCOMBAT_MAIN, playerC, (info, player, game) -> {
            Permanent permA = getPermanent("Wound Reflection", playerA);
            assertLostLifeHint(
                    permA, game,
                    "Lost life this turn: PlayerA (0), PlayerD (0), PlayerB (3)",
                    "Lost life this turn: " + playerA.getLogName() + " (0), "
                            + playerD.getLogName() + " (0), "
                            + playerB.getLogName() + " (3)"
            );
            Permanent permC = getPermanent("Wound Reflection", playerC);
            assertLostLifeHint(
                    permC, game,
                    "Lost life this turn: PlayerC (2), PlayerB (3), PlayerD (0)",
                    "Lost life this turn: " + playerC.getLogName() + " (2), "
                            + playerB.getLogName() + " (3), "
                            + playerD.getLogName() + " (0)"
            );
        });

        setStrictChooseMode(true);
        setStopAt(3, PhaseStep.POSTCOMBAT_MAIN);
        execute();
    }
}
