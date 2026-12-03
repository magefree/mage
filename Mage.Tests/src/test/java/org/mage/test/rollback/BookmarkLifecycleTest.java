package org.mage.test.rollback;

import mage.cards.Card;
import mage.constants.PhaseStep;
import mage.constants.Zone;
import mage.game.GameState;
import org.junit.Assert;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestPlayerBase;

/**
 * Verifies GameImpl bookmark stack invariants (R1 single-use restore & cleanup, R2 bounds, R6 replay separation).
 *
 * @author JayDi85
 */
public class BookmarkLifecycleTest extends CardTestPlayerBase {

    @Test
    public void test_RestoreState_ConsumesBookmarkAndRemovesSavedState() {
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 1);

        runCode("restoreState must pop bookmark and detach saved GameState from bookmark buffer",
                1, PhaseStep.PRECOMBAT_MAIN, playerA, (info, player, game) -> {
                    int savedBefore = game.getSavedStateSize();
                    int replayBefore = game.getGameStates().getSize();

                    int b1 = game.bookmarkState();
                    Assert.assertEquals("bookmark pushed", savedBefore + 1, game.getSavedStateSize());
                    Assert.assertEquals("bookmark must not write to replay gameStates", replayBefore, game.getGameStates().getSize());

                    player.setLife(15, game, null);
                    Assert.assertEquals(15, player.getLife());

                    GameState restored = game.restoreState(b1, "test R1 single-use restore");
                    Assert.assertNotNull("restoreState must succeed", restored);
                    Assert.assertEquals("life restored", 20, player.getLife());
                    Assert.assertEquals("consumed bookmark must be popped", savedBefore, game.getSavedStateSize());

                    // Subsequent mutations must not affect any retained snapshot
                    player.setLife(11, game, null);
                    Assert.assertEquals(11, player.getLife());
                    Assert.assertEquals("no extra bookmarks retained", savedBefore, game.getSavedStateSize());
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

                    int outer = game.bookmarkState();
                    player.setLife(17, game, null);

                    int inner = game.bookmarkState();
                    player.setLife(12, game, null);

                    GameState afterInner = game.restoreState(inner, "inner rollback");
                    Assert.assertNotNull(afterInner);
                    Assert.assertEquals(17, player.getLife());
                    Assert.assertEquals(savedBefore + 1, game.getSavedStateSize());

                    // Mutate state after inner rollback, then roll back to outer bookmark
                    player.setLife(9, game, null);

                    GameState afterOuter = game.restoreState(outer, "outer rollback");
                    Assert.assertNotNull(afterOuter);
                    Assert.assertEquals(20, player.getLife());
                    Assert.assertEquals(savedBefore, game.getSavedStateSize());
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

                    Card bolt = player.getHand().getCards(game).iterator().next();
                    Assert.assertTrue("cast Lightning Bolt", player.activateAbility(bolt.getSpellAbility(), game));

                    Assert.assertEquals("cast bookmark must be removed on success", savedBefore, game.getSavedStateSize());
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

        runCode("restoreState must succeed when saveState(false) preceded bookmark",
                1, PhaseStep.PRECOMBAT_MAIN, playerA, (info, player, game) -> {
                    boolean prevSaveGame = game.isSaveGame();
                    try {
                        game.setSaveGame(true);
                        game.saveState(false);

                        int savedBefore = game.getSavedStateSize();
                        int replayBefore = game.getGameStates().getSize();

                        int b = game.bookmarkState();
                        player.setLife(5, game, null);
                        Assert.assertEquals(5, player.getLife());

                        GameState restored = game.restoreState(b, "test R2/R6 separation");
                        Assert.assertNotNull("restoreState must succeed even when saveState(false) preceded bookmark", restored);
                        Assert.assertEquals("life must be restored to 20", 20, player.getLife());
                        Assert.assertEquals(savedBefore, game.getSavedStateSize());
                        Assert.assertEquals("replay gameStates untouched by bookmark rollback", replayBefore, game.getGameStates().getSize());
                    } finally {
                        game.setSaveGame(prevSaveGame);
                    }
                });

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertLife(playerA, 20);
    }

    @Test
    public void test_SaveGameReplayHistory_SurvivesPriorityAndClearAllBookmarks() {
        // Lightning Bolt deals 3 damage to any target.
        addCard(Zone.HAND, playerA, "Lightning Bolt");
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 1);

        runCode("enable saveGame replay recording", 1, PhaseStep.UPKEEP, playerA, (info, player, game) -> {
            game.setSaveGame(true);
        });
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Lightning Bolt", playerB);

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_COMBAT);
        execute();

        assertLife(playerB, 20 - 3);
        Assert.assertTrue(
                "replay gameStates must retain saved frames after priority clearAllBookmarks (issue #16818), got size="
                        + currentGame.getGameStates().getSize(),
                currentGame.getGameStates().getSize() > 0
        );
    }

    @Test
    public void test_BookmarkOperations_DoNotModifyReplayGameStates() {
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 1);

        runCode("bookmarks must not append to or truncate replay gameStates",
                1, PhaseStep.PRECOMBAT_MAIN, playerA, (info, player, game) -> {
                    boolean prevSaveGame = game.isSaveGame();
                    try {
                        game.setSaveGame(true);
                        game.saveState(false);
                        int replaySize = game.getGameStates().getSize();
                        Assert.assertTrue("replay state must be saved", replaySize > 0);

                        int b1 = game.bookmarkState();
                        Assert.assertEquals("bookmarkState must not modify replay gameStates", replaySize, game.getGameStates().getSize());

                        player.setLife(13, game, null);
                        Assert.assertNotNull(game.restoreState(b1, "test R6 isolation"));
                        Assert.assertEquals(20, player.getLife());
                        Assert.assertEquals("restoreState must not modify replay gameStates", replaySize, game.getGameStates().getSize());

                        int b2 = game.bookmarkState();
                        game.removeBookmark_v2(b2);
                        Assert.assertEquals("removeBookmark_v2 must not modify replay gameStates", replaySize, game.getGameStates().getSize());
                    } finally {
                        game.setSaveGame(prevSaveGame);
                    }
                });

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertLife(playerA, 20);
    }

    @Test
    public void test_SaveGameReplayHistory_SurvivesTurnRollback() {
        // Lightning Bolt deals 3 damage to any target.
        addCard(Zone.HAND, playerA, "Lightning Bolt");
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 1);

        runCode("enable saveGame replay recording", 1, PhaseStep.UPKEEP, playerA, (info, player, game) -> {
            game.setSaveGame(true);
        });
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Lightning Bolt", playerB);
        rollbackTurns(1, PhaseStep.BEGIN_COMBAT, playerA, 0);

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_COMBAT);
        execute();

        assertLife(playerB, 20);
        Assert.assertTrue(
                "replay gameStates must survive turn rollback (issue #16818), got size="
                        + currentGame.getGameStates().getSize(),
                currentGame.getGameStates().getSize() > 0
        );
    }
}
