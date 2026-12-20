package org.mage.test.cards.single.trk;

import mage.abilities.hint.HintUtils;
import mage.constants.PhaseStep;
import mage.constants.Zone;
import mage.counters.CounterType;
import mage.game.permanent.Permanent;
import org.jsoup.Jsoup;
import org.junit.Assert;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestPlayerBase;

import java.util.List;

/**
 * @author BrandonPurvis, JayDi85
 */
public class GulDukatColonialPrefectTest extends CardTestPlayerBase {

    /**
     * {@link mage.cards.g.GulDukatColonialPrefect Gul Dukat, Colonial Prefect} {4}{B}{B}{B}
     * Legendary Creature — Cardassian Rogue
     * Menace
     * At the beginning of each end step, each opponent loses life equal to the life that player lost this turn. You gain life equal to the life lost this way. (Damage causes loss of life.)
     * 6/6
     */
    private static final String dukat = "Gul Dukat, Colonial Prefect";

    @Test
    public void test_OpponentLostLife_DrainsSameAmount() {
        addCard(Zone.BATTLEFIELD, playerA, dukat);
        //
        addCard(Zone.HAND, playerA, "Lightning Bolt"); // {R}, 3 damage to any target
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 1);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Lightning Bolt", playerB);

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.CLEANUP);
        execute();

        assertLife(playerB, 20 - 3 - 3);
        assertLife(playerA, 20 + 3);
    }

    @Test
    public void test_NoLifeLost_NothingHappens() {
        addCard(Zone.BATTLEFIELD, playerA, dukat);

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.CLEANUP);
        execute();

        assertLife(playerB, 20);
        assertLife(playerA, 20);
    }

    @Test
    public void test_TriggersOnOpponentsEndStep() {
        addCard(Zone.BATTLEFIELD, playerA, dukat);
        //
        addCard(Zone.HAND, playerA, "Lightning Bolt"); // {R}, 3 damage to any target
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 1);

        // turn 2 is playerB's turn
        castSpell(2, PhaseStep.PRECOMBAT_MAIN, playerA, "Lightning Bolt", playerB);

        setStrictChooseMode(true);
        setStopAt(2, PhaseStep.CLEANUP);
        execute();

        assertLife(playerB, 20 - 3 - 3);
        assertLife(playerA, 20 + 3);
    }

    @Test
    public void test_LifeLostOnEarlierTurn_NotCounted() {
        addCard(Zone.BATTLEFIELD, playerA, dukat);
        //
        addCard(Zone.HAND, playerA, "Lightning Bolt"); // {R}, 3 damage to any target
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 1);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Lightning Bolt", playerB);

        // drains on turn 1 only, playerB loses no life during turn 2
        setStrictChooseMode(true);
        setStopAt(2, PhaseStep.CLEANUP);
        execute();

        assertLife(playerB, 20 - 3 - 3);
        assertLife(playerA, 20 + 3);
    }

    @Test
    public void test_ControllerLostLife_NotCounted() {
        addCard(Zone.BATTLEFIELD, playerA, dukat);
        // Whenever you gain life, put a +1/+1 counter on Ajani's Pridemate.
        addCard(Zone.BATTLEFIELD, playerA, "Ajani's Pridemate");
        //
        addCard(Zone.HAND, playerA, "Lightning Bolt"); // {R}, 3 damage to any target
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 1);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Lightning Bolt", playerA);

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.CLEANUP);
        execute();

        assertLife(playerA, 20 - 3);
        assertLife(playerB, 20);
        // Ensures controller neither lost nor gained life from Gul Dukat's trigger (-3/+3 would otherwise cancel out)
        assertCounterCount(playerA, "Ajani's Pridemate", CounterType.P1P1, 0);
    }

    @Test
    public void test_OpponentCantLoseLife_NothingLostOrGained() {
        addCard(Zone.BATTLEFIELD, playerA, dukat);
        //
        addCard(Zone.HAND, playerA, "Lightning Bolt"); // {R}, 3 damage to any target
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 1);
        //
        // Until your next turn, your life total can't change and you gain protection from everything.
        // All permanents you control phase out. Exile Teferi's Protection.
        addCard(Zone.HAND, playerB, "Teferi's Protection"); // {2}{W}
        addCard(Zone.BATTLEFIELD, playerB, "Plains", 3);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Lightning Bolt", playerB);
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);

        // playerB lost 3 life this turn, but now their life total can't change
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerB, "Teferi's Protection");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.CLEANUP);
        execute();

        assertLife(playerB, 20 - 3);
        assertLife(playerA, 20);
    }

    @Test
    public void test_OpponentLostLifeThenGainedLife_LifeLostStillCounted() {
        addCard(Zone.BATTLEFIELD, playerA, dukat);
        //
        addCard(Zone.HAND, playerA, "Shock"); // {R}, 2 damage to any target
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 1);
        //
        addCard(Zone.BATTLEFIELD, playerB, "Campfire"); // {1}, {T}: You gain 2 life.
        addCard(Zone.BATTLEFIELD, playerB, "Plains", 1);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Shock", playerB);
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);

        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerB, "{1}, {T}: You gain 2 life.");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.CLEANUP);
        execute();

        // life lost this turn is 2 even though playerB is back to 20 before the end step
        assertLife(playerB, 20 - 2 + 2 - 2);
        assertLife(playerA, 20 + 2);
    }

    @Test
    public void test_EarlierEndStepTriggerIncreasesLifeLost() {
        addCard(Zone.BATTLEFIELD, playerA, dukat);
        // At the beginning of each end step, each opponent loses life equal to the life that player lost this turn.
        addCard(Zone.BATTLEFIELD, playerA, "Archfiend of Despair");
        //
        addCard(Zone.HAND, playerA, "Lightning Bolt"); // {R}, 3 damage to any target
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 1);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Lightning Bolt", playerB);

        // the chosen trigger goes on the stack first, so Archfiend resolves first and Gul Dukat last
        setChoice(playerA, "Gul Dukat");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.CLEANUP);
        execute();

        // bolt 3, Archfiend 3 (6 lost this turn), Gul Dukat 6
        assertLife(playerB, 20 - 3 - 3 - 6);
        assertLife(playerA, 20 + 6);
    }

    @Test
    public void test_BloodletterOfAclazotz_GainsModifiedLifeLost() {
        // Gul Dukat, Colonial Prefect ruling:
        // In some rare cases, the amount of life each opponent loses due to Gul Dukat's last
        // ability may be different from the amount of life they lost before it resolved. (For
        // example, you might control Bloodletter of Aclazotz, a creature with "If an opponent
        // would lose life during your turn, they lose twice that much life instead.") In such
        // cases, the life you gain is based on the amount of life lost as a result of Gul
        // Dukat's last ability.
        // (2026-10-07)

        // At the beginning of each end step, each opponent loses life equal to the life that
        // player lost this turn. You gain life equal to the life lost this way.
        addCard(Zone.BATTLEFIELD, playerA, dukat);
        // If an opponent would lose life during your turn, they lose twice that much life instead.
        addCard(Zone.BATTLEFIELD, playerA, "Bloodletter of Aclazotz");
        // Lightning Bolt deals 3 damage to any target.
        addCard(Zone.HAND, playerA, "Lightning Bolt"); // {R}
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 1);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Lightning Bolt", playerB);

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.CLEANUP);
        execute();

        // Bolt 3 -> Bloodletter doubles to 6 lost; end step Gul Dukat tries 6 -> Bloodletter doubles to 12 lost
        // Controller gains 12 (the actual life lost from Gul Dukat's ability)
        assertLife(playerB, 20 - 6 - 12);
        assertLife(playerA, 20 + 12);
    }

    @Test
    public void test_NonDamageLifeLoss_DrainsSameAmount() {
        // At the beginning of each end step, each opponent loses life equal to the life that
        // player lost this turn. You gain life equal to the life lost this way.
        addCard(Zone.BATTLEFIELD, playerA, dukat);
        // Target player draws two cards and loses 2 life.
        addCard(Zone.HAND, playerB, "Sign in Blood"); // {B}{B}
        addCard(Zone.BATTLEFIELD, playerB, "Swamp", 2);

        castSpell(2, PhaseStep.PRECOMBAT_MAIN, playerB, "Sign in Blood", playerB);

        setStrictChooseMode(true);
        setStopAt(2, PhaseStep.CLEANUP);
        execute();

        assertLife(playerB, 20 - 2 - 2);
        assertLife(playerA, 20 + 2);
    }

    @Test
    public void test_RemovedInResponse_StillDrains() {
        // At the beginning of each end step, each opponent loses life equal to the life that
        // player lost this turn. You gain life equal to the life lost this way.
        addCard(Zone.BATTLEFIELD, playerA, dukat);
        // Lightning Bolt deals 3 damage to any target.
        addCard(Zone.HAND, playerA, "Lightning Bolt"); // {R}
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 1);
        // Destroy target creature.
        addCard(Zone.HAND, playerB, "Murder"); // {1}{B}{B}
        addCard(Zone.BATTLEFIELD, playerB, "Swamp", 3);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Lightning Bolt", playerB);
        castSpell(1, PhaseStep.END_TURN, playerB, "Murder", dukat);

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.CLEANUP);
        execute();

        assertGraveyardCount(playerA, dukat, 1);
        assertLife(playerB, 20 - 3 - 3);
        assertLife(playerA, 20 + 3);
    }

    @Test
    public void test_ControllerCantGainLife_OpponentStillLosesLife() {
        // At the beginning of each end step, each opponent loses life equal to the life that
        // player lost this turn. You gain life equal to the life lost this way.
        addCard(Zone.BATTLEFIELD, playerA, dukat);
        // Your opponents can't gain life.
        addCard(Zone.BATTLEFIELD, playerB, "Erebos, God of the Dead");
        // Lightning Bolt deals 3 damage to any target.
        addCard(Zone.HAND, playerA, "Lightning Bolt"); // {R}
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 1);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Lightning Bolt", playerB);

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.CLEANUP);
        execute();

        assertLife(playerB, 20 - 3 - 3);
        assertLife(playerA, 20);
    }

    @Test
    public void test_LostLifeHint_ShowsLostLifeThisTurn() {
        // At the beginning of each end step, each opponent loses life equal to the life that
        // player lost this turn. You gain life equal to the life lost this way.
        addCard(Zone.BATTLEFIELD, playerA, dukat);
        // Lightning Bolt deals 3 damage to any target.
        addCard(Zone.HAND, playerA, "Lightning Bolt"); // {R}
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 1);

        runCode("check initial hint", 1, PhaseStep.PRECOMBAT_MAIN, playerA, (info, player, game) -> {
            Permanent perm = getPermanent(dukat, playerA);
            List<String> rules = perm.getRules(game);
            int hintMarkIndex = rules.indexOf(HintUtils.HINT_START_MARK);
            Assert.assertTrue("Expected hint section in rules: " + rules, hintMarkIndex >= 0);
            String lostLifeHint = rules.subList(hintMarkIndex + 1, rules.size()).stream()
                    .filter(h -> h.startsWith("Lost life this turn: "))
                    .findFirst()
                    .orElse(null);
            Assert.assertNotNull("Expected lost-life hint in " + rules, lostLifeHint);
            Assert.assertEquals(
                    "Lost life this turn: PlayerA (0), PlayerB (0)",
                    Jsoup.parse(lostLifeHint).text()
            );
        });

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Lightning Bolt", playerB);
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);

        runCode("check updated hint", 1, PhaseStep.POSTCOMBAT_MAIN, playerA, (info, player, game) -> {
            Permanent perm = getPermanent(dukat, playerA);
            List<String> rules = perm.getRules(game);
            int hintMarkIndex = rules.indexOf(HintUtils.HINT_START_MARK);
            Assert.assertTrue("Expected hint section in rules: " + rules, hintMarkIndex >= 0);
            String lostLifeHint = rules.subList(hintMarkIndex + 1, rules.size()).stream()
                    .filter(h -> h.startsWith("Lost life this turn: "))
                    .findFirst()
                    .orElse(null);
            Assert.assertNotNull("Expected lost-life hint in " + rules, lostLifeHint);
            Assert.assertEquals(
                    "Lost life this turn: PlayerA (0), PlayerB (3)",
                    Jsoup.parse(lostLifeHint).text()
            );
        });

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.CLEANUP);
        execute();

        assertLife(playerB, 20 - 3 - 3);
        assertLife(playerA, 20 + 3);
    }
}
