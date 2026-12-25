package org.mage.test.serverside;

import mage.constants.PhaseStep;
import mage.constants.PlayerAction;
import mage.constants.Zone;
import mage.players.net.UserData;
import mage.players.net.UserGroup;
import mage.players.net.UserSkipPrioritySteps;
import mage.view.GameView;
import mage.view.PlayerView;
import org.junit.Assert;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestPlayerBase;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.ObjectOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Tests that PlayerView filters UserData for every viewer (copyPublicAndMeOnly for the controlled
 * player, copyPublicOnly for opponents and watchers), never sends server-only fields such as
 * userIdStr or requestedHandPlayersList, and exposes bookmark count and auto-pass flags only to
 * the controlled player.
 *
 * @author JayDi85
 */
public class PlayerViewPrivacyTest extends CardTestPlayerBase {

    private static final String SECRET_USER_ID = "SecretUserId_8c7e1a";

    private static UserData createCustomUserData(UUID gameId, UUID requesterId) {
        UserSkipPrioritySteps steps = new UserSkipPrioritySteps();
        steps.getYourTurn().setUpkeep(true);
        steps.getOpponentTurn().setEndOfTurn(true);
        steps.setStopOnAllEndPhases(false);
        steps.setStopOnAllMainPhases(false);
        steps.setStopOnStackNewObjects(false);
        steps.setStopOnDeclareAttackersDuringSkipActions(false);
        steps.setStopOnDeclareBlockersWithZeroPermanents(true);
        steps.setStopOnDeclareBlockersWithAnyPermanents(false);

        UserData data = new UserData(
                UserGroup.PLAYER,
                42,
                true,
                false,
                steps,
                "ru.png",
                true,
                false,
                false,
                true,
                true,
                false,
                3,
                false,
                true,
                SECRET_USER_ID
        );
        data.setMatchHistory("10-2");
        data.setMatchQuitRatio(5);
        data.setTourneyHistory("3-1");
        data.setTourneyQuitRatio(2);
        data.setGeneralRating(1750);
        data.setConstructedRating(1820);
        data.setLimitedRating(1690);
        data.addPlayerToRequestedHandList(gameId, requesterId);
        return data;
    }

    private static PlayerView findPlayerView(GameView gameView, UUID playerId) {
        return gameView.getPlayers().stream()
                .filter(p -> p.getPlayerId().equals(playerId))
                .findFirst()
                .orElseThrow(() -> new AssertionError("PlayerView not found for " + playerId));
    }

    private static String serializeToLatin1(Object obj) throws IOException {
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        try (ObjectOutputStream oos = new ObjectOutputStream(baos)) {
            oos.writeObject(obj);
        }
        return new String(baos.toByteArray(), StandardCharsets.ISO_8859_1);
    }

    @Test
    public void test_PlayerView_HidesPrivateUserDataAndBookmarkFromOpponentAndWatcher() throws IOException {
        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        UUID userA = UUID.randomUUID();
        UUID userB = UUID.randomUUID();
        UUID userWatcher = UUID.randomUUID();
        UUID requesterId = UUID.randomUUID();

        UserData customDataA = createCustomUserData(currentGame.getId(), requesterId);
        // Sanity check: raw server-side UserData contains userIdStr and hand-request history
        Assert.assertTrue("Raw server UserData should contain userIdStr",
                serializeToLatin1(customDataA).contains(SECRET_USER_ID));
        Assert.assertFalse("Raw server UserData should record prior hand requester",
                customDataA.isAllowRequestHandToPlayer(currentGame.getId(), requesterId));

        playerA.setUserData(customDataA);
        playerA.setStoredBookmark(3);

        // Controlled player receives public fields + own gameplay settings and bookmark count,
        // but NEVER server-only fields (userIdStr, requestedHandPlayersList) or live server references
        GameView ownGameView = getGameView(playerA, userA);
        PlayerView ownPlayerView = findPlayerView(ownGameView, playerA.getId());
        Assert.assertTrue(ownPlayerView.getControlled());
        UserData ownData = ownPlayerView.getUserData();
        Assert.assertEquals(UserGroup.PLAYER.getGroupId(), ownData.getGroupId());
        Assert.assertEquals(42, ownData.getAvatarId());
        Assert.assertEquals("ru.png", ownData.getFlagName());
        Assert.assertEquals("10-2", ownData.getMatchHistory());
        Assert.assertEquals(5, ownData.getMatchQuitRatio());
        Assert.assertEquals("3-1", ownData.getTourneyHistory());
        Assert.assertEquals(2, ownData.getTourneyQuitRatio());
        Assert.assertEquals(1750, ownData.getGeneralRating());
        Assert.assertEquals(1820, ownData.getConstructedRating());
        Assert.assertEquals(1690, ownData.getLimitedRating());
        Assert.assertTrue(ownData.isAllowRequestHandToAll());
        Assert.assertFalse(ownData.confirmEmptyManaPool());
        Assert.assertTrue(ownData.askMoveToGraveOrder());
        Assert.assertFalse(ownData.isManaPoolAutomatic());
        Assert.assertFalse(ownData.isManaPoolAutomaticRestricted());
        Assert.assertTrue(ownData.isPassPriorityCast());
        Assert.assertTrue(ownData.isPassPriorityActivation());
        Assert.assertFalse(ownData.isAutoOrderTrigger());
        Assert.assertEquals(3, ownData.getAutoTargetLevel());
        Assert.assertFalse(ownData.isUseSameSettingsForReplacementEffects());
        Assert.assertTrue(ownData.isUseFirstManaAbility());
        Assert.assertTrue(ownData.getUserSkipPrioritySteps().getYourTurn().isUpkeep());
        Assert.assertTrue(ownData.getUserSkipPrioritySteps().getOpponentTurn().isEndOfTurn());
        Assert.assertFalse(ownData.getUserSkipPrioritySteps().isStopOnAllEndPhases());
        Assert.assertFalse(ownData.getUserSkipPrioritySteps().isStopOnAllMainPhases());
        Assert.assertFalse(ownData.getUserSkipPrioritySteps().isStopOnStackNewObjects());
        Assert.assertFalse(ownData.getUserSkipPrioritySteps().isStopOnDeclareAttackers());
        Assert.assertTrue(ownData.getUserSkipPrioritySteps().isStopOnDeclareBlockersWithZeroPermanents());
        Assert.assertFalse(ownData.getUserSkipPrioritySteps().isStopOnDeclareBlockersWithAnyPermanents());
        Assert.assertEquals(3, ownPlayerView.getStatesSavedSize());

        // Server-only fields are stripped even from the controlled player's own PlayerView
        Assert.assertTrue("Own PlayerView must not carry server requestedHandPlayersList",
                ownData.isAllowRequestHandToPlayer(currentGame.getId(), requesterId));
        Assert.assertFalse("Own serialized GameView must not contain server-only userIdStr",
                serializeToLatin1(ownGameView).contains(SECRET_USER_ID));

        // Own PlayerView UserData and UserSkipPrioritySteps are decoupled copies (mutations do not affect server state)
        ownData.setFlagName("own-modified.png");
        ownData.getUserSkipPrioritySteps().setStopOnAllEndPhases(true);
        ownData.getUserSkipPrioritySteps().getYourTurn().setUpkeep(false);
        Assert.assertEquals("ru.png", playerA.getUserData().getFlagName());
        Assert.assertFalse(playerA.getUserData().getUserSkipPrioritySteps().isStopOnAllEndPhases());
        Assert.assertTrue(playerA.getUserData().getUserSkipPrioritySteps().getYourTurn().isUpkeep());

        // Opponent sees only public fields of playerA, zero private settings, empty hand-request history, no userIdStr
        GameView opponentGameView = getGameView(playerB, userB);
        assertPublicOnlyForOtherViewer("opponent", opponentGameView, playerA.getId(), currentGame.getId(), requesterId);

        // Watcher sees only public fields of playerA, zero private settings, empty hand-request history, no userIdStr
        GameView watcherGameView = getGameView(null, userWatcher);
        assertPublicOnlyForOtherViewer("watcher", watcherGameView, playerA.getId(), currentGame.getId(), requesterId);

        // Mutating the public copy returned to opponents/watchers did not affect playerA's real UserData
        Assert.assertEquals("ru.png", playerA.getUserData().getFlagName());
        Assert.assertFalse(playerA.getUserData().isAllowRequestHandToPlayer(currentGame.getId(), requesterId));
        Assert.assertTrue("Server UserData still keeps userIdStr for server/admin use",
                serializeToLatin1(playerA.getUserData()).contains(SECRET_USER_ID));
    }

    @Test
    public void test_PlayerView_HidesAllAutoPassFlagsFromOpponentAndWatcher() {
        // Basic red mana source to cast Lightning Bolt
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 1);
        // Lightning Bolt deals 3 damage to any target. (Put on stack to test F10 pass until stack resolved.)
        addCard(Zone.HAND, playerA, "Lightning Bolt", 1);

        UUID userA = UUID.randomUUID();
        UUID userB = UUID.randomUUID();
        UUID userWatcher = UUID.randomUUID();
        AtomicBoolean stackCheckRan = new AtomicBoolean(false);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Lightning Bolt", playerB);
        runCode("check F10 pass-until-stack-resolved visibility while spell is on stack",
                1, PhaseStep.PRECOMBAT_MAIN, playerA, (info, player, game) -> {
                    Assert.assertFalse("Stack must be non-empty for F10 check", game.getStack().isEmpty());
                    playerA.sendPlayerAction(PlayerAction.PASS_PRIORITY_UNTIL_STACK_RESOLVED, game, null);

                    PlayerView ownView = findPlayerView(getGameView(playerA, userA), playerA.getId());
                    PlayerView oppView = findPlayerView(getGameView(playerB, userB), playerA.getId());
                    PlayerView watchView = findPlayerView(getGameView(null, userWatcher), playerA.getId());

                    Assert.assertTrue("Own view must show passedUntilStackResolved", ownView.isPassedUntilStackResolved());
                    Assert.assertFalse("Opponent view must hide passedUntilStackResolved", oppView.isPassedUntilStackResolved());
                    Assert.assertFalse("Watcher view must hide passedUntilStackResolved", watchView.isPassedUntilStackResolved());

                    playerA.sendPlayerAction(PlayerAction.PASS_PRIORITY_CANCEL_ALL_ACTIONS, game, null);
                    stackCheckRan.set(true);
                });

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        Assert.assertTrue("Stack visibility check must have executed", stackCheckRan.get());

        // F4: passedTurn
        playerA.sendPlayerAction(PlayerAction.PASS_PRIORITY_UNTIL_NEXT_TURN, currentGame, null);
        Assert.assertTrue(findPlayerView(getGameView(playerA, userA), playerA.getId()).isPassedTurn());
        Assert.assertFalse(findPlayerView(getGameView(playerB, userB), playerA.getId()).isPassedTurn());
        Assert.assertFalse(findPlayerView(getGameView(null, userWatcher), playerA.getId()).isPassedTurn());

        // F5: passedUntilEndOfTurn
        playerA.sendPlayerAction(PlayerAction.PASS_PRIORITY_UNTIL_TURN_END_STEP, currentGame, null);
        Assert.assertTrue(findPlayerView(getGameView(playerA, userA), playerA.getId()).isPassedUntilEndOfTurn());
        Assert.assertFalse(findPlayerView(getGameView(playerB, userB), playerA.getId()).isPassedUntilEndOfTurn());
        Assert.assertFalse(findPlayerView(getGameView(null, userWatcher), playerA.getId()).isPassedUntilEndOfTurn());

        // F7: passedUntilNextMain
        playerA.sendPlayerAction(PlayerAction.PASS_PRIORITY_UNTIL_NEXT_MAIN_PHASE, currentGame, null);
        Assert.assertTrue(findPlayerView(getGameView(playerA, userA), playerA.getId()).isPassedUntilNextMain());
        Assert.assertFalse(findPlayerView(getGameView(playerB, userB), playerA.getId()).isPassedUntilNextMain());
        Assert.assertFalse(findPlayerView(getGameView(null, userWatcher), playerA.getId()).isPassedUntilNextMain());

        // F9: passedAllTurns
        playerA.sendPlayerAction(PlayerAction.PASS_PRIORITY_UNTIL_MY_NEXT_TURN, currentGame, null);
        Assert.assertTrue(findPlayerView(getGameView(playerA, userA), playerA.getId()).isPassedAllTurns());
        Assert.assertFalse(findPlayerView(getGameView(playerB, userB), playerA.getId()).isPassedAllTurns());
        Assert.assertFalse(findPlayerView(getGameView(null, userWatcher), playerA.getId()).isPassedAllTurns());

        // F11: passedUntilEndStepBeforeMyTurn
        playerA.sendPlayerAction(PlayerAction.PASS_PRIORITY_UNTIL_END_STEP_BEFORE_MY_NEXT_TURN, currentGame, null);
        Assert.assertTrue(findPlayerView(getGameView(playerA, userA), playerA.getId()).isPassedUntilEndStepBeforeMyTurn());
        Assert.assertFalse(findPlayerView(getGameView(playerB, userB), playerA.getId()).isPassedUntilEndStepBeforeMyTurn());
        Assert.assertFalse(findPlayerView(getGameView(null, userWatcher), playerA.getId()).isPassedUntilEndStepBeforeMyTurn());
    }

    private static void assertPublicOnlyForOtherViewer(String viewerRole,
                                                       GameView gameView,
                                                       UUID targetPlayerId,
                                                       UUID gameId,
                                                       UUID requesterId) throws IOException {
        PlayerView view = findPlayerView(gameView, targetPlayerId);
        Assert.assertFalse(viewerRole + " must not control target player", view.getControlled());

        // Public fields visible for all players are preserved
        UserData visible = view.getUserData();
        Assert.assertEquals(viewerRole + ": groupId", UserGroup.PLAYER.getGroupId(), visible.getGroupId());
        Assert.assertEquals(viewerRole + ": avatarId", 42, visible.getAvatarId());
        Assert.assertEquals(viewerRole + ": flagName", "ru.png", visible.getFlagName());
        Assert.assertEquals(viewerRole + ": matchHistory", "10-2", visible.getMatchHistory());
        Assert.assertEquals(viewerRole + ": matchQuitRatio", 5, visible.getMatchQuitRatio());
        Assert.assertEquals(viewerRole + ": tourneyHistory", "3-1", visible.getTourneyHistory());
        Assert.assertEquals(viewerRole + ": tourneyQuitRatio", 2, visible.getTourneyQuitRatio());
        Assert.assertEquals(viewerRole + ": generalRating", 1750, visible.getGeneralRating());
        Assert.assertEquals(viewerRole + ": constructedRating", 1820, visible.getConstructedRating());
        Assert.assertEquals(viewerRole + ": limitedRating", 1690, visible.getLimitedRating());

        // Private UserData fields are reset to defaults
        UserData defaults = UserData.getDefaultUserDataView();
        Assert.assertEquals(viewerRole + ": allowRequestHandToAll", defaults.isAllowRequestHandToAll(), visible.isAllowRequestHandToAll());
        Assert.assertEquals(viewerRole + ": confirmEmptyManaPool", defaults.confirmEmptyManaPool(), visible.confirmEmptyManaPool());
        Assert.assertEquals(viewerRole + ": askMoveToGraveOrder", defaults.askMoveToGraveOrder(), visible.askMoveToGraveOrder());
        Assert.assertEquals(viewerRole + ": manaPoolAutomatic", defaults.isManaPoolAutomatic(), visible.isManaPoolAutomatic());
        Assert.assertEquals(viewerRole + ": manaPoolAutomaticRestricted", defaults.isManaPoolAutomaticRestricted(), visible.isManaPoolAutomaticRestricted());
        Assert.assertEquals(viewerRole + ": passPriorityCast", defaults.isPassPriorityCast(), visible.isPassPriorityCast());
        Assert.assertEquals(viewerRole + ": passPriorityActivation", defaults.isPassPriorityActivation(), visible.isPassPriorityActivation());
        Assert.assertEquals(viewerRole + ": autoOrderTrigger", defaults.isAutoOrderTrigger(), visible.isAutoOrderTrigger());
        Assert.assertEquals(viewerRole + ": autoTargetLevel", defaults.getAutoTargetLevel(), visible.getAutoTargetLevel());
        Assert.assertEquals(viewerRole + ": useSameSettingsForReplacementEffects",
                defaults.isUseSameSettingsForReplacementEffects(), visible.isUseSameSettingsForReplacementEffects());
        Assert.assertEquals(viewerRole + ": useFirstManaAbility", defaults.isUseFirstManaAbility(), visible.isUseFirstManaAbility());
        Assert.assertFalse(viewerRole + ": yourTurn upkeep reset to default", visible.getUserSkipPrioritySteps().getYourTurn().isUpkeep());
        Assert.assertFalse(viewerRole + ": opponentTurn endOfTurn reset to default", visible.getUserSkipPrioritySteps().getOpponentTurn().isEndOfTurn());
        Assert.assertTrue(viewerRole + ": stopOnAllEndPhases reset to default", visible.getUserSkipPrioritySteps().isStopOnAllEndPhases());
        Assert.assertTrue(viewerRole + ": stopOnAllMainPhases reset to default", visible.getUserSkipPrioritySteps().isStopOnAllMainPhases());
        Assert.assertTrue(viewerRole + ": stopOnStackNewObjects reset to default", visible.getUserSkipPrioritySteps().isStopOnStackNewObjects());
        Assert.assertTrue(viewerRole + ": stopOnDeclareAttackers reset to default", visible.getUserSkipPrioritySteps().isStopOnDeclareAttackers());
        Assert.assertFalse(viewerRole + ": stopOnDeclareBlockersWithZeroPermanents reset to default",
                visible.getUserSkipPrioritySteps().isStopOnDeclareBlockersWithZeroPermanents());
        Assert.assertTrue(viewerRole + ": stopOnDeclareBlockersWithAnyPermanents reset to default",
                visible.getUserSkipPrioritySteps().isStopOnDeclareBlockersWithAnyPermanents());

        // Hand-request history is empty and decoupled from the target player's real UserData
        visible.setAllowRequestShowHandCards(true);
        Assert.assertTrue(viewerRole + ": requestedHandPlayersList must be empty",
                visible.isAllowRequestHandToPlayer(gameId, requesterId));
        visible.setFlagName("modified.png");

        // Bookmark count is hidden from other players and watchers
        Assert.assertEquals(viewerRole + ": statesSavedSize", 0, view.getStatesSavedSize());

        // Serialized GameView sent over the wire must not contain userIdStr
        String serialized = serializeToLatin1(gameView);
        Assert.assertFalse(viewerRole + ": serialized GameView must not contain userIdStr",
                serialized.contains(SECRET_USER_ID));
    }
}
