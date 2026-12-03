package org.mage.test.rollback;

import mage.cards.Card;
import mage.constants.PhaseStep;
import mage.constants.Zone;
import mage.game.GameState;
import org.junit.Assert;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestPlayerBase;

/**
 * Verifies GameImpl bookmark stack invariants (R1 single-use restore & cleanup, R2 non-contiguous indices).
 *
 * @author JayDi85
 */
public class BookmarkLifecycleTest extends CardTestPlayerBase {

    @Test
    public void test_RestoreState_ConsumesBookmarkAndRemovesSavedState() {
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 1);

        runCode("restoreState must pop bookmark and detach saved GameState from gameStates",
                1, PhaseStep.PRECOMBAT_MAIN, playerA, (info, player, game) -> {
                    int savedBefore = game.getSavedStateSize();
                    int statesBefore = game.getGameStates().getSize();

                    int b1 = game.bookmarkState();
                    Assert.assertEquals("bookmark pushed", savedBefore + 1, game.getSavedStateSize());
                    Assert.assertEquals("state saved", statesBefore + 1, game.getGameStates().getSize());

                    player.setLife(15, game, null);
                    Assert.assertEquals(15, player.getLife());

                    GameState restored = game.restoreState(b1, "test R1 single-use restore");
                    Assert.assertNotNull("restoreState must succeed", restored);
                    Assert.assertEquals("life restored", 20, player.getLife());
                    Assert.assertEquals("consumed bookmark must be popped", savedBefore, game.getSavedStateSize());
                    Assert.assertEquals("consumed GameState must be removed from gameStates", statesBefore, game.getGameStates().getSize());

                    // Subsequent mutations must not affect any retained snapshot
                    player.setLife(11, game, null);
                    Assert.assertEquals(11, player.getLife());
                    Assert.assertEquals("no extra states retained", statesBefore, game.getGameStates().getSize());
                });

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertLife(playerA, 11);
    }

    @Test
    public void test_NestedRestoreState_OuterBookmarkRemainsIntactAfterInnerRollback() {
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 1);

        runCode("inner rollback must not alias or corrupt outer bookmark",
                1, PhaseStep.PRECOMBAT_MAIN, playerA, (info, player, game) -> {
                    int savedBefore = game.getSavedStateSize();
                    int statesBefore = game.getGameStates().getSize();

                    int outer = game.bookmarkState();
                    player.setLife(17, game, null);

                    int inner = game.bookmarkState();
                    player.setLife(12, game, null);

                    GameState afterInner = game.restoreState(inner, "inner rollback");
                    Assert.assertNotNull(afterInner);
                    Assert.assertEquals(17, player.getLife());
                    Assert.assertEquals(savedBefore + 1, game.getSavedStateSize());
                    Assert.assertEquals(statesBefore + 1, game.getGameStates().getSize());

                    // Mutate state after inner rollback, then roll back to outer bookmark
                    player.setLife(9, game, null);

                    GameState afterOuter = game.restoreState(outer, "outer rollback");
                    Assert.assertNotNull(afterOuter);
                    Assert.assertEquals(20, player.getLife());
                    Assert.assertEquals(savedBefore, game.getSavedStateSize());
                    Assert.assertEquals(statesBefore, game.getGameStates().getSize());
                });

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertLife(playerA, 20);
    }

    @Test
    public void test_SuccessfulCast_DoesNotLeakBookmarksOrGameStates() {
        // Lightning Bolt deals 3 damage to any target.
        addCard(Zone.HAND, playerA, "Lightning Bolt");
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 1);

        runCode("successful cast must clean up its local bookmark and mana bookmarks",
                1, PhaseStep.PRECOMBAT_MAIN, playerA, (info, player, game) -> {
                    int savedBefore = game.getSavedStateSize();
                    int statesBefore = game.getGameStates().getSize();

                    Card bolt = player.getHand().getCards(game).iterator().next();
                    Assert.assertTrue("cast Lightning Bolt", player.activateAbility(bolt.getSpellAbility(), game));

                    Assert.assertEquals("cast bookmark must be removed on success", savedBefore, game.getSavedStateSize());
                    Assert.assertEquals("cast saved GameState must be removed on success", statesBefore, game.getGameStates().getSize());
                });
        addTarget(playerA, playerB);

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertLife(playerB, 20 - 3);
    }

    @Test
    public void test_RestoreState_SucceedsWhenSaveGameEntriesPrecedeBookmark() {
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 1);

        runCode("restoreState must use bookmark stack bounds, not savedStates.contains(bookmark - 1)",
                1, PhaseStep.PRECOMBAT_MAIN, playerA, (info, player, game) -> {
                    boolean prevSaveGame = game.isSaveGame();
                    try {
                        game.setSaveGame(true);
                        // Add a non-bookmark replay state so gameStates index > savedStates position
                        game.saveState(false);

                        int savedBefore = game.getSavedStateSize();
                        int statesBefore = game.getGameStates().getSize();

                        int b = game.bookmarkState();
                        player.setLife(5, game, null);
                        Assert.assertEquals(5, player.getLife());

                        GameState restored = game.restoreState(b, "test R2 non-contiguous index");
                        Assert.assertNotNull("restoreState must succeed even when saveState(false) preceded bookmark", restored);
                        Assert.assertEquals("life must be restored to 20", 20, player.getLife());
                        Assert.assertEquals(savedBefore, game.getSavedStateSize());
                        Assert.assertEquals(statesBefore, game.getGameStates().getSize());
                    } finally {
                        game.setSaveGame(prevSaveGame);
                    }
                });

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertLife(playerA, 20);
    }
}
