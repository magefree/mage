package org.mage.test.turnmod;

import mage.constants.PhaseStep;
import mage.constants.Zone;
import mage.players.Player;
import org.junit.Assert;
import org.junit.Test;
import org.mage.test.player.TestPlayer;
import org.mage.test.serverside.base.CardTestMultiPlayerBaseWithRangeAll;

/**
 * Multiple player-controlling effects on the same turn, see rule 724.1a
 */
public class ControlNextTurnMultiplayerTest extends CardTestMultiPlayerBaseWithRangeAll {

    // {4}, {T}, Sacrifice Mindslaver: You control target player during that player's next turn.
    private static final String mindslaver = "Mindslaver";
    private static final String mindslaverAbility = "{4}, {T}, Sacrifice";

    private void checkTurn(int turn, TestPlayer activePlayer, TestPlayer turnController, boolean isExtraTurn) {
        runCode("checking turn " + turn, turn, PhaseStep.POSTCOMBAT_MAIN, activePlayer, (info, player, game) -> {
            Player active = game.getPlayer(game.getActivePlayerId());
            Assert.assertEquals(info + ", active player", activePlayer.getName(), active.getName());
            Assert.assertEquals(info + ", turn controller", turnController.getName(), game.getPlayer(active.getTurnControlledBy()).getName());
            Assert.assertEquals(info + ", extra turn", isExtraTurn, game.getState().isExtraTurn());
        });
    }

    @Test
    public void test_LastCreatedEffectMustWork() {
        // Player order: A -> D -> C -> B
        addCard(Zone.BATTLEFIELD, playerA, mindslaver);
        addCard(Zone.BATTLEFIELD, playerA, "Wastes", 4);
        addCard(Zone.BATTLEFIELD, playerC, mindslaver);
        addCard(Zone.BATTLEFIELD, playerC, "Wastes", 4);

        // both effects are waiting for the same turn, C's one is the last created
        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, mindslaverAbility, playerD);
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);
        activateAbility(1, PhaseStep.POSTCOMBAT_MAIN, playerC, mindslaverAbility, playerD);

        checkTurn(2, playerD, playerC, false);
        checkTurn(3, playerC, playerC, false);

        setStrictChooseMode(true);
        setStopAt(3, PhaseStep.END_TURN);
        execute();

        assertGraveyardCount(playerA, mindslaver, 1);
        assertGraveyardCount(playerC, mindslaver, 1);
    }

    @Test
    public void test_EachEmrakulMustGiveExtraTurn() {
        // When you cast this spell, you gain control of target opponent during that player's next turn.
        // After that turn, that player takes an extra turn.
        //
        // If multiple players have cast Emrakul and targeted the same player, each ability's effect will create
        // an extra turn. (2025-01-24)
        addCard(Zone.HAND, playerA, "Emrakul, the Promised End"); // {13}
        addCard(Zone.BATTLEFIELD, playerA, "Wastes", 13);
        addCard(Zone.HAND, playerC, "Emrakul, the Promised End"); // {13}
        addCard(Zone.BATTLEFIELD, playerC, "Wastes", 13);
        // You may cast nonland cards as though they had flash.
        addCard(Zone.BATTLEFIELD, playerC, "Vedalken Orrery");

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Emrakul, the Promised End");
        addTarget(playerA, playerD);
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);
        castSpell(1, PhaseStep.POSTCOMBAT_MAIN, playerC, "Emrakul, the Promised End");
        addTarget(playerC, playerD);

        checkTurn(2, playerD, playerC, false); // C's effect is the last created
        checkTurn(3, playerD, playerD, true);
        checkTurn(4, playerD, playerD, true);
        checkTurn(5, playerC, playerC, false);

        setStrictChooseMode(true);
        setStopAt(5, PhaseStep.END_TURN);
        execute();
    }
}
