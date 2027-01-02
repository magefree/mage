package org.mage.test.cards.single.sld;

import mage.constants.PhaseStep;
import mage.constants.WatcherScope;
import mage.constants.Zone;
import mage.game.Game;
import mage.game.events.GameEvent;
import mage.watchers.Watcher;
import org.junit.Assert;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestCommander4Players;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;

/**
 * Deadpool, Trading Card {2}{B}{R} 5/3
 * <p>
 * {3}, Sacrifice this creature: Each other player draws a card.
 */
public class DeadpoolTradingCardMultiplayerTest extends CardTestCommander4Players {

    public static class DrawOrderWatcher extends Watcher {

        private final List<UUID> players = new ArrayList<>();

        public DrawOrderWatcher() {
            super(WatcherScope.GAME);
        }

        @Override
        public void watch(GameEvent event, Game game) {
            if (event.getType() == GameEvent.EventType.DREW_CARD) {
                players.add(event.getPlayerId());
            }
        }
    }

    // Player order: A -> D -> C -> B
    private void runDrawOrderTest(boolean reversed, UUID... expected) {
        addCard(Zone.BATTLEFIELD, playerA, "Deadpool, Trading Card");
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 3);

        List<UUID> drawn = new ArrayList<>();
        runCode("before", 3, PhaseStep.PRECOMBAT_MAIN, playerA, (info, player, game) -> {
            Assert.assertEquals("must be turn of C", playerC.getId(), game.getActivePlayerId());
            game.getState().setReverseTurnOrder(reversed); // like Aeon Engine
            game.getState().getWatcher(DrawOrderWatcher.class).players.clear();
        });
        activateAbility(3, PhaseStep.PRECOMBAT_MAIN, playerA, "{3}, Sacrifice");
        waitStackResolved(3, PhaseStep.PRECOMBAT_MAIN);
        runCode("after", 3, PhaseStep.PRECOMBAT_MAIN, playerA, (info, player, game) ->
                drawn.addAll(game.getState().getWatcher(DrawOrderWatcher.class).players));

        currentGame.getState().addWatcher(new DrawOrderWatcher());
        setStrictChooseMode(true);
        setStopAt(3, PhaseStep.END_TURN);
        execute();

        assertGraveyardCount(playerA, "Deadpool, Trading Card", 1);
        Assert.assertEquals("active player must draw first, then others in turn order", Arrays.asList(expected), drawn);
    }

    @Test
    public void test_DrawOrder() {
        runDrawOrderTest(false, playerC.getId(), playerB.getId(), playerD.getId());
    }

    @Test
    public void test_DrawOrder_Reversed() {
        runDrawOrderTest(true, playerC.getId(), playerD.getId(), playerB.getId());
    }
}
