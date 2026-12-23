package org.mage.test.cards.single.lea;

import mage.constants.PhaseStep;
import mage.constants.Zone;
import org.junit.Assert;
import org.junit.Test;
import org.mage.test.player.TestPlayer;
import org.mage.test.serverside.base.CardTestPlayerBase;

public class WordOfCommandTest extends CardTestPlayerBase {

    // {B}{B} Instant
    // Look at target opponent's hand and choose a card from it. You control that player until Word of Command
    // finishes resolving. The player plays that card if able. While doing so, the player can activate mana abilities
    // only if they're from lands that player controls and only if mana they produce is spent to activate other mana
    // abilities of lands the player controls and/or to play that card.
    private static final String word = "Word of Command";

    @Test
    public void test_ConvokePaysWholeCost() {
        addCard(Zone.HAND, playerA, word);
        addCard(Zone.BATTLEFIELD, playerA, "Swamp", 2);
        // {2}{R}{R} Instant, convoke
        // Stoke the Flames deals 4 damage to any target.
        addCard(Zone.HAND, playerB, "Stoke the Flames");
        addCard(Zone.BATTLEFIELD, playerB, "Goblin Racketeer", 4);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, word, playerB);
        setChoice(playerA, "Stoke the Flames");
        setChoice(playerA, true); // acknowledge control of B
        addTarget(playerB, playerA);
        addTarget(playerB, "Goblin Racketeer", 4);

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertLife(playerA, 20 - 4);
        assertGraveyardCount(playerB, "Stoke the Flames", 1);
        assertTappedCount("Goblin Racketeer", true, 4);
    }

    @Test
    public void test_LandsPayCost() {
        addCard(Zone.HAND, playerA, word);
        addCard(Zone.BATTLEFIELD, playerA, "Swamp", 2);
        addCard(Zone.HAND, playerB, "Stoke the Flames");
        addCard(Zone.BATTLEFIELD, playerB, "Mountain", 4);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, word, playerB);
        setChoice(playerA, "Stoke the Flames");
        setChoice(playerA, true); // acknowledge control of B
        addTarget(playerB, playerA);

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertLife(playerA, 20 - 4);
        assertGraveyardCount(playerB, "Stoke the Flames", 1);
        assertTappedCount("Mountain", true, 4);
    }

    @Test
    public void test_ConvokeInTwoActivations() {
        addCard(Zone.HAND, playerA, word);
        addCard(Zone.BATTLEFIELD, playerA, "Swamp", 2);
        addCard(Zone.HAND, playerB, "Stoke the Flames");
        addCard(Zone.BATTLEFIELD, playerB, "Goblin Racketeer", 4);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, word, playerB);
        setChoice(playerA, "Stoke the Flames");
        setChoice(playerA, true); // acknowledge control of B
        addTarget(playerB, playerA);
        addTarget(playerB, "Goblin Racketeer");
        addTarget(playerB, TestPlayer.TARGET_SKIP); // ends the first convoke after one creature
        addTarget(playerB, "Goblin Racketeer", 3);

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertLife(playerA, 20 - 4);
        assertGraveyardCount(playerB, "Stoke the Flames", 1);
        assertTappedCount("Goblin Racketeer", true, 4);
    }

    @Test
    public void test_XSpell() {
        addCard(Zone.HAND, playerA, word);
        addCard(Zone.BATTLEFIELD, playerA, "Swamp", 2);
        // {X}{R} Sorcery
        // Blaze deals X damage to any target.
        addCard(Zone.HAND, playerB, "Blaze");
        addCard(Zone.BATTLEFIELD, playerB, "Mountain", 3);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, word, playerB);
        setChoice(playerA, "Blaze");
        setChoice(playerA, true); // acknowledge control of B
        setChoice(playerB, "X=2");
        addTarget(playerB, playerA);

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertLife(playerA, 20 - 2);
        assertGraveyardCount(playerB, "Blaze", 1);
        assertTappedCount("Mountain", true, 3);
    }

    @Test
    public void test_ControlFromAnotherEffectMustStay() {
        // {4}, {T}, Sacrifice Mindslaver: You control target player during that player's next turn.
        addCard(Zone.BATTLEFIELD, playerA, "Mindslaver");
        addCard(Zone.BATTLEFIELD, playerA, "Swamp", 6);
        addCard(Zone.HAND, playerA, word);
        addCard(Zone.HAND, playerB, "Stoke the Flames");
        addCard(Zone.BATTLEFIELD, playerB, "Mountain", 4);

        // turn 2 under A's control
        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{4}, {T}, Sacrifice", playerB);
        checkUnderControl("before Word of Command", 2, PhaseStep.UPKEEP);

        // take and return control of the same player
        castSpell(2, PhaseStep.PRECOMBAT_MAIN, playerA, word, playerB);
        setChoice(playerA, "Stoke the Flames");
        setChoice(playerA, true); // acknowledge control of B
        addTarget(playerB, playerA);

        // Mindslaver's effect works until end of turn
        checkUnderControl("after Word of Command", 2, PhaseStep.POSTCOMBAT_MAIN);

        setStrictChooseMode(true);
        setStopAt(2, PhaseStep.END_TURN);
        execute();

        assertLife(playerA, 20 - 4);
        assertGraveyardCount(playerB, "Stoke the Flames", 1);
    }

    private void checkUnderControl(String info, int turnNum, PhaseStep step) {
        runCode(info, turnNum, step, playerA, (info1, player, game) -> {
            Assert.assertEquals(info, playerA.getId(), playerB.getTurnControlledBy());
            Assert.assertTrue(info + ", B must be in A's controlled players", playerA.getPlayersUnderYourControl().contains(playerB.getId()));
            // client side
            Assert.assertFalse(info + ", A must see B's hand", getGameView(playerA).getOpponentHands().isEmpty());
        });
    }
}
