package org.mage.test.cards.rules;

import mage.abilities.mana.ManaOptions;
import mage.constants.PhaseStep;
import mage.constants.Zone;
import org.junit.Assert;
import org.junit.Test;
import org.mage.test.player.TestPlayer;
import org.mage.test.serverside.base.CardTestPlayerBase;

/**
 * Mana triggers infinite loop, see https://github.com/magefree/mage/issues/11357
 * 
 * 104.4b
 * If a game that’s not using the limited range of influence option (including a two-player game)
 * somehow enters a “loop” of mandatory actions, repeating a sequence of events with no way to stop,
 * the game is a draw. Loops that contain an optional action don’t result in a draw.
 * <p>
 * 104.4f
 * In a multiplayer game using the limited range of influence option, if the game somehow enters a
 * “loop” of mandatory actions, repeating a sequence of events with no way to stop, the game is a
 * draw for each player who controls an object that’s involved in that loop, as well as for each
 * player within the range of influence of any of those players. Only those players leave the game;
 * the game continues for all other players.
 * <p>
 * 605.1b
 * A triggered ability is a mana ability if it meets all of the following criteria: it doesn’t require
 * a target (see rule 115.6), it triggers from the activation or resolution of an activated mana
 * ability (see rule 605.1a) or from mana being added to a player’s mana pool, and it could add mana
 * to a player’s mana pool when it resolves.
 * <p>
 * 605.4a
 * A triggered mana ability doesn’t go on the stack, so it can’t be targeted, countered, or
 * otherwise responded to. Rather, it resolves immediately after the mana ability that triggered it,
 * without waiting for priority.
 * <p>
 * 733.4.
 * If a loop contains only mandatory actions, the game is a draw. (See rules 104.4b and 104.4f.)
 *
 * @author JayDi85
 */
public class TriggeredManaAbilityLoopRuleTest extends CardTestPlayerBase {

    @Test
    public void test_MandatoryLoop_TophAndCagedSun_Draw() {
        // Caged Sun:
        // An ability that triggers from the resolution of an activated mana ability is also a mana
        // ability. This means that if the land's ability that caused you to add mana was an
        // activated mana ability, Caged Sun's triggered ability won't use the stack and can't be
        // responded to.
        // (2022-06-10)

        // Nontoken artifacts you control are lands in addition to their other types.
        addCard(Zone.BATTLEFIELD, playerA, "Toph, the First Metalbender");
        // As this artifact enters, choose a color.
        // Whenever a land's ability causes you to add one or more mana of the chosen color, add an additional one mana of that color.
        addCard(Zone.BATTLEFIELD, playerA, "Caged Sun");
        setChoice(playerA, "Green"); // chosen color for Caged Sun
        //
        addCard(Zone.BATTLEFIELD, playerA, "Forest");

        activateManaAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Add {G}");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertHasNotWonTheGame(playerA);
        assertHasNotWonTheGame(playerB);
        Assert.assertTrue("Game must end on mandatory triggered mana ability loop", currentGame.hasEnded());
        Assert.assertTrue("Mandatory triggered mana ability loop must end the game in a draw", currentGame.isADraw());
    }

    @Test
    public void test_MandatoryLoopWhilePayingForSpell_TophAndCagedSun_Draw() {
        // Nontoken artifacts you control are lands in addition to their other types.
        addCard(Zone.BATTLEFIELD, playerA, "Toph, the First Metalbender");
        // As this artifact enters, choose a color.
        // Whenever a land's ability causes you to add one or more mana of the chosen color, add an additional one mana of that color.
        addCard(Zone.BATTLEFIELD, playerA, "Caged Sun");
        setChoice(playerA, "Green"); // chosen color for Caged Sun
        //
        addCard(Zone.HAND, playerA, "Grizzly Bears"); // {1}{G}
        addCard(Zone.BATTLEFIELD, playerA, "Forest");

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Grizzly Bears");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertHasNotWonTheGame(playerA);
        assertHasNotWonTheGame(playerB);
        assertPermanentCount(playerA, "Grizzly Bears", 0);
        Assert.assertTrue("Game must end on mandatory triggered mana ability loop during payment", currentGame.hasEnded());
        Assert.assertTrue("Mandatory triggered mana ability loop during payment must end in a draw", currentGame.isADraw());
    }

    @Test
    public void test_MandatoryLoopWhilePayingUnfinishedCost_TophAndCagedSun_Draw() {
        // Nontoken artifacts you control are lands in addition to their other types.
        addCard(Zone.BATTLEFIELD, playerA, "Toph, the First Metalbender");
        // As this artifact enters, choose a color.
        // Whenever a land's ability causes you to add one or more mana of the chosen color, add an additional one mana of that color.
        addCard(Zone.BATTLEFIELD, playerA, "Caged Sun");
        setChoice(playerA, "Green"); // chosen color for Caged Sun
        //
        // As an additional cost to cast this spell, sacrifice a land.
        addCard(Zone.HAND, playerA, "Crop Rotation"); // {G}
        addCard(Zone.BATTLEFIELD, playerA, "Forest");

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Crop Rotation");
        setChoice(playerA, TestPlayer.SKIP_FAILED_COMMAND); // cast stops mid-payment when the mandatory loop draws the game

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertHasNotWonTheGame(playerA);
        assertHasNotWonTheGame(playerB);
        Assert.assertTrue("Game must end on mandatory triggered mana ability loop before additional cost is paid", currentGame.hasEnded());
        Assert.assertTrue("Unfinished payment must not roll back the mandatory draw", currentGame.isADraw());
    }

    @Test
    public void test_MandatoryLoop_AshayaMarchOfTheMachinesAndCagedSun_Draw() {
        // Ashaya, Soul of the Wild:
        // A land that's a Forest has the intrinsic mana ability "{T}: Add {G}."
        // (2020-09-25)

        // Nontoken creatures you control are Forest lands in addition to their other types.
        addCard(Zone.BATTLEFIELD, playerA, "Ashaya, Soul of the Wild");
        // Each noncreature artifact is an artifact creature with power and toughness each equal to its mana value.
        addCard(Zone.BATTLEFIELD, playerA, "March of the Machines");
        // As this artifact enters, choose a color.
        // Whenever a land's ability causes you to add one or more mana of the chosen color, add an additional one mana of that color.
        addCard(Zone.BATTLEFIELD, playerA, "Caged Sun");
        setChoice(playerA, "Green"); // chosen color for Caged Sun

        // Caged Sun is a Forest land creature via March of the Machines + Ashaya and can tap itself for {G}
        activateManaAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Add {G}");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertHasNotWonTheGame(playerA);
        assertHasNotWonTheGame(playerB);
        Assert.assertTrue("Game must end on mandatory triggered mana ability loop", currentGame.hasEnded());
        Assert.assertTrue("Mandatory triggered mana ability loop must end the game in a draw", currentGame.isADraw());
    }

    @Test
    public void test_MandatoryLoop_TwoLandCagedSuns_Draw() {
        // Nontoken artifacts you control are lands in addition to their other types.
        addCard(Zone.BATTLEFIELD, playerA, "Toph, the First Metalbender");
        // As this artifact enters, choose a color.
        // Whenever a land's ability causes you to add one or more mana of the chosen color, add an additional one mana of that color.
        addCard(Zone.BATTLEFIELD, playerA, "Caged Sun", 2);
        setChoice(playerA, "Green"); // chosen color for first Caged Sun
        setChoice(playerA, "Green"); // chosen color for second Caged Sun
        //
        addCard(Zone.BATTLEFIELD, playerA, "Forest");

        activateManaAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Add {G}");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertHasNotWonTheGame(playerA);
        assertHasNotWonTheGame(playerB);
        Assert.assertTrue("Game must end on multi-source mandatory triggered mana ability loop", currentGame.hasEnded());
        Assert.assertTrue("Multi-source mandatory triggered mana ability loop must end in a draw", currentGame.isADraw());
    }

    @Test
    public void test_WrongColor_TophAndCagedSun_NoLoop() {
        // Nontoken artifacts you control are lands in addition to their other types.
        addCard(Zone.BATTLEFIELD, playerA, "Toph, the First Metalbender");
        // As this artifact enters, choose a color.
        // Whenever a land's ability causes you to add one or more mana of the chosen color, add an additional one mana of that color.
        addCard(Zone.BATTLEFIELD, playerA, "Caged Sun");
        setChoice(playerA, "Green"); // chosen color for Caged Sun
        //
        addCard(Zone.HAND, playerA, "Savannah Lions"); // {W}
        addCard(Zone.BATTLEFIELD, playerA, "Plains");

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Savannah Lions");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        Assert.assertFalse("Game must not end when land produces a non-chosen color", currentGame.hasEnded());
        Assert.assertFalse("Game must not be a draw when Caged Sun does not trigger", currentGame.isADraw());
        assertPermanentCount(playerA, "Savannah Lions", 1);
    }

    @Test
    public void test_NonLandCagedSun_NoLoop() {
        // As this artifact enters, choose a color.
        // Whenever a land's ability causes you to add one or more mana of the chosen color, add an additional one mana of that color.
        addCard(Zone.BATTLEFIELD, playerA, "Caged Sun");
        setChoice(playerA, "Green"); // chosen color for Caged Sun
        //
        addCard(Zone.HAND, playerA, "Grizzly Bears"); // {1}{G}
        addCard(Zone.BATTLEFIELD, playerA, "Forest");

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Grizzly Bears");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        Assert.assertFalse("Game must not end when Caged Sun is not a land", currentGame.hasEnded());
        Assert.assertFalse("Game must not be a draw when Caged Sun is not a land", currentGame.isADraw());
        assertPermanentCount(playerA, "Grizzly Bears", 1);
    }

    @Test
    public void test_NestedNonLoopingChain_AshayaBadgermoleCubAndCagedSun_NoLoop() {
        // Badgermole Cub:
        // Badgermole Cub's last ability is a triggered mana ability. It doesn't use the stack and
        // can't be responded to.
        // (2025-10-02)

        // Nontoken creatures you control are Forest lands in addition to their other types.
        addCard(Zone.BATTLEFIELD, playerA, "Ashaya, Soul of the Wild");
        // Whenever you tap a creature for mana, add an additional {G}.
        addCard(Zone.BATTLEFIELD, playerA, "Badgermole Cub");
        // As this artifact enters, choose a color.
        // Whenever a land's ability causes you to add one or more mana of the chosen color, add an additional one mana of that color.
        addCard(Zone.BATTLEFIELD, playerA, "Caged Sun");
        setChoice(playerA, "Green"); // chosen color for Caged Sun
        //
        // {T}: Add {G}.
        addCard(Zone.BATTLEFIELD, playerA, "Llanowar Elves");
        addCard(Zone.HAND, playerA, "Rumbling Baloth"); // {2}{G}{G}

        // Tapping Llanowar Elves (a Forest land creature) yields:
        // {G} from Badgermole Cub (land creature) -> nested Caged Sun +{G}, plus {G} from Llanowar Elves -> Caged Sun +{G} = {G}{G}{G}{G}
        activateManaAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Add {G}");
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Rumbling Baloth");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        Assert.assertFalse("Nested non-looping triggered mana chain must not end the game", currentGame.hasEnded());
        Assert.assertFalse("Nested non-looping triggered mana chain must not draw the game", currentGame.isADraw());
        assertPermanentCount(playerA, "Rumbling Baloth", 1);
    }

    @Test
    public void test_CheckPlayableMana_TophAndCagedSun_NoLoop() {
        // Nontoken artifacts you control are lands in addition to their other types.
        addCard(Zone.BATTLEFIELD, playerA, "Toph, the First Metalbender");
        // As this artifact enters, choose a color.
        // Whenever a land's ability causes you to add one or more mana of the chosen color, add an additional one mana of that color.
        addCard(Zone.BATTLEFIELD, playerA, "Caged Sun");
        setChoice(playerA, "Green"); // chosen color for Caged Sun
        //
        addCard(Zone.BATTLEFIELD, playerA, "Forest");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.PRECOMBAT_MAIN);
        execute();

        Assert.assertFalse("Checking playable mana must not end the game", currentGame.hasEnded());
        ManaOptions manaOptions = playerA.getAvailableManaTest(currentGame);
        Assert.assertEquals("Available mana calculation must finish without looping", 1, manaOptions.size());
        Assert.assertEquals("{G}{G}", manaOptions.iterator().next().toString());
    }
}
