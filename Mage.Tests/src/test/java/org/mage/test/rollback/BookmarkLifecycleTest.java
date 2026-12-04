package org.mage.test.rollback;

import mage.abilities.Ability;
import mage.abilities.TriggeredAbilityImpl;
import mage.abilities.costs.CostImpl;
import mage.abilities.effects.common.GainLifeEffect;
import mage.cards.Card;
import mage.constants.CardType;
import mage.constants.PhaseStep;
import mage.constants.Zone;
import mage.game.Game;
import mage.game.GameState;
import mage.game.events.GameEvent;
import mage.game.permanent.Permanent;
import mage.players.Player;
import org.junit.Assert;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestPlayerBase;

import java.util.UUID;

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
                        game.removeBookmark(b2);
                        Assert.assertEquals("removeBookmark must not modify replay gameStates", replaySize, game.getGameStates().getSize());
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

    @Test
    public void test_ResetStoredBookmark_DoesNotDestroyNewerLocalBookmark() {
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 1);

        runCode("resetStoredBookmark must block player undo without destroying newer local engine bookmarks (issue #6941)",
                1, PhaseStep.PRECOMBAT_MAIN, playerA, (info, player, game) -> {
                    int b1 = game.bookmarkState();
                    player.setStoredBookmark(b1);
                    player.setLife(18, game, null);

                    int b2 = game.bookmarkState();
                    player.setLife(12, game, null);

                    // Disabling user undo must not destroy the active local bookmark b2
                    player.resetStoredBookmark(game);
                    Assert.assertEquals("storedBookmark must be cleared", -1, player.getStoredBookmark());

                    // Player undo is now blocked
                    game.undo(player.getId());
                    Assert.assertEquals("undo must be blocked after resetStoredBookmark", 12, player.getLife());

                    // Local engine rollback to b2 must still succeed
                    GameState restored = player.restoreState(b2, "test #6941 local bookmark", game);
                    Assert.assertNotNull("local bookmark b2 must survive resetStoredBookmark (issue #6941)", restored);
                    Assert.assertEquals("life must roll back to b2", 18, player.getLife());
                });

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertLife(playerA, 18);
    }

    @Test
    public void test_ResetStoredBookmark_BlocksUndoAfterTappingLand() {
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 1);

        runCode("tapping a land sets storedBookmark; resetStoredBookmark must prevent subsequent game.undo",
                1, PhaseStep.PRECOMBAT_MAIN, playerA, (info, player, game) -> {
                    Permanent mountain = game.getBattlefield().getAllActivePermanents(player.getId()).get(0);
                    Assert.assertTrue(player.activateAbility(mountain.getAbilities().getActivatedManaAbilities(Zone.BATTLEFIELD).get(0), game));
                    Assert.assertTrue("Mountain tapped", mountain.isTapped());
                    Assert.assertTrue("storedBookmark set by undoable mana ability", player.getStoredBookmark() > 0);

                    player.resetStoredBookmark(game);
                    Assert.assertEquals(-1, player.getStoredBookmark());

                    game.undo(player.getId());
                    Permanent mountainAfter = game.getPermanent(mountain.getId());
                    Assert.assertTrue("Mountain must remain tapped after resetStoredBookmark + undo", mountainAfter.isTapped());
                });

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertTapped("Mountain", true);
    }

    @Test
    public void test_TriggerAbility_RollsBackOffStackAfterResetStoredBookmark() {
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 1);

        // Custom triggered ability whose cost calls resetStoredBookmark and then fails (issue #6941 repro)
        TriggeredAbilityImpl failingTrigger = new TriggeredAbilityImpl(Zone.BATTLEFIELD, new GainLifeEffect(5), false) {
            @Override
            public TriggeredAbilityImpl copy() {
                return this;
            }

            @Override
            public boolean checkEventType(GameEvent event, Game game) {
                return false;
            }

            @Override
            public boolean checkTrigger(GameEvent event, Game game) {
                return false;
            }

            @Override
            public String getRule() {
                return "Test trigger that resets storedBookmark and fails payment";
            }
        };
        failingTrigger.addCost(new CostImpl() {
            @Override
            public boolean canPay(Ability ability, Ability source, UUID controllerId, Game game) {
                return true;
            }

            @Override
            public boolean pay(Ability ability, Game game, Ability source, UUID controllerId, boolean noMana, mage.abilities.costs.Cost costToPay) {
                Player controller = game.getPlayer(controllerId);
                if (controller != null) {
                    controller.resetStoredBookmark(game);
                }
                return false;
            }

            @Override
            public CostImpl copy() {
                return this;
            }
        });
        addCustomCardWithAbility("trigger source", playerA, failingTrigger, null, CardType.ARTIFACT, "", Zone.BATTLEFIELD);

        runCode("failed triggerAbility after prior mana tap + resetStoredBookmark must not remain on stack (issue #6941)",
                1, PhaseStep.PRECOMBAT_MAIN, playerA, (info, player, game) -> {
                    // Tap Mountain first so player.storedBookmark points to an earlier bookmark
                    Permanent mountain = game.getBattlefield().getAllActivePermanents(player.getId()).stream()
                            .filter(p -> p.getName().equals("Mountain"))
                            .findFirst().orElseThrow(AssertionError::new);
                    Assert.assertTrue(player.activateAbility(mountain.getAbilities().getActivatedManaAbilities(Zone.BATTLEFIELD).get(0), game));
                    Assert.assertTrue(player.getStoredBookmark() > 0);

                    Permanent triggerPerm = game.getBattlefield().getAllActivePermanents(player.getId()).stream()
                            .filter(p -> p.getName().equals("trigger source"))
                            .findFirst().orElseThrow(AssertionError::new);
                    TriggeredAbilityImpl ta = (TriggeredAbilityImpl) triggerPerm.getAbilities().getTriggeredAbilities(Zone.BATTLEFIELD).get(0);

                    Assert.assertFalse("triggerAbility must fail when payment fails", player.triggerAbility(ta, game));
                    Assert.assertTrue("failed trigger must be rolled back off the stack (issue #6941)", game.getStack().isEmpty());
                });

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertLife(playerA, 20);
    }
}
