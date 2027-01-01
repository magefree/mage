package org.mage.test.utils;

import mage.MageObjectReference;
import mage.abilities.Ability;
import mage.abilities.common.SimpleActivatedAbility;
import mage.abilities.effects.Effect;
import mage.abilities.effects.common.DraftFromSpellbookEffect;
import mage.abilities.effects.common.PutRandomCardFromLibraryIntoGraveyardEffect;
import mage.cards.Card;
import mage.cards.CardImpl;
import mage.cards.CardSetInfo;
import mage.cards.basiclands.Island;
import mage.cards.c.ChaosDefiler;
import mage.cards.decks.Deck;
import mage.cards.p.PathOfMettle;
import mage.choices.Choice;
import mage.constants.CardType;
import mage.constants.MultiplayerAttackOption;
import mage.constants.Outcome;
import mage.constants.RangeOfInfluence;
import mage.constants.Rarity;
import mage.constants.Zone;
import mage.filter.StaticFilters;
import mage.game.FreeForAll;
import mage.game.Game;
import mage.game.TwoPlayerDuel;
import mage.game.events.AttackerDeclaredEvent;
import mage.game.mulligan.MulliganType;
import mage.game.permanent.Permanent;
import mage.game.permanent.PermanentCard;
import mage.player.human.HumanPlayer;
import mage.players.Player;
import mage.players.net.UserData;
import mage.target.Target;
import mage.util.RandomUtil;
import mage.watchers.common.AttackedThisTurnWatcher;
import org.junit.Assert;
import org.junit.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Verifies deterministic collection ordering before RandomUtil picks and choice presentation.
 *
 * @author JayDi85
 */
public class RandomCollectionOrderTest {

    @Test
    public void test_SeekCards_UsesLibraryOrderUnderSameSeed() {
        Game game = newTwoPlayerGame();
        Player player = addPlayer(game, "PlayerA");

        // Hash order is the reverse of library order.
        Card first = islandWithHash(player.getId(), new UUID(0L, 1L), 1);
        Card second = islandWithHash(player.getId(), new UUID(0L, 0L), 0);
        List<Card> libraryOrder = Arrays.asList(first, second);
        game.loadCards(new LinkedHashSet<>(libraryOrder), player.getId());
        player.getLibrary().putOnTop(second, game);
        player.getLibrary().putOnTop(first, game);
        Assert.assertEquals(libraryOrder, player.getLibrary().getCards(game));

        RandomUtil.setSeed(123L);
        int expectedIndex = RandomUtil.nextInt(libraryOrder.size());

        RandomUtil.setSeed(123L);
        Ability source = new SimpleActivatedAbility(null, null);
        source.setControllerId(player.getId());
        Assert.assertTrue(player.seekCard(StaticFilters.FILTER_CARD, source, game));
        Assert.assertEquals(1, player.getHand().size());
        Assert.assertEquals(libraryOrder.get(expectedIndex).getId(), player.getHand().iterator().next());
    }

    @Test
    public void test_PutRandomCardFromLibraryIntoGraveyardEffect_UsesLibraryOrderUnderSameSeed() {
        Game game = newTwoPlayerGame();
        Player player = addPlayer(game, "PlayerA");

        // Hash order is the reverse of library order.
        Card first = islandWithHash(player.getId(), new UUID(0L, 1L), 1);
        Card second = islandWithHash(player.getId(), new UUID(0L, 0L), 0);
        List<Card> libraryOrder = Arrays.asList(first, second);
        game.loadCards(new LinkedHashSet<>(libraryOrder), player.getId());
        player.getLibrary().putOnTop(second, game);
        player.getLibrary().putOnTop(first, game);

        RandomUtil.setSeed(123L);
        int expectedIndex = RandomUtil.nextInt(libraryOrder.size());

        RandomUtil.setSeed(123L);
        Ability source = new SimpleActivatedAbility(null, null);
        source.setControllerId(player.getId());
        PutRandomCardFromLibraryIntoGraveyardEffect effect = new PutRandomCardFromLibraryIntoGraveyardEffect(StaticFilters.FILTER_CARD);
        Assert.assertTrue(effect.apply(game, source));
        Assert.assertEquals(1, player.getGraveyard().size());
        Assert.assertEquals(libraryOrder.get(expectedIndex).getId(), player.getGraveyard().iterator().next());
    }

    @Test
    public void test_DraftFromSpellbookEffect_PreservesDraftOrderInChoice() {
        Game game = newTwoPlayerGame();
        List<String> capturedChoices = new ArrayList<>();
        Player player = new HumanPlayer("PlayerA", RangeOfInfluence.ALL, 1) {
            @Override
            public boolean choose(Outcome outcome, Choice choice, Game game) {
                capturedChoices.addAll(choice.getChoices());
                return false;
            }
        };
        game.addPlayer(player, new Deck());
        player.init(game);

        List<String> spellbook = Arrays.asList("Island", "Mountain", "Forest", "Plains", "Swamp");
        RandomUtil.setSeed(123L);
        Set<String> expected = new LinkedHashSet<>();
        while (expected.size() < 3) {
            expected.add(RandomUtil.randomFromCollection(spellbook));
        }

        RandomUtil.setSeed(123L);
        Ability source = new SimpleActivatedAbility(null, null);
        source.setControllerId(player.getId());
        new DraftFromSpellbookEffect(spellbook).apply(game, source);

        Assert.assertEquals(new ArrayList<>(expected), capturedChoices);
    }

    @Test
    public void test_AttackedThisTurnWatcher_PreservesAttackDeclarationOrder() {
        Game game = newTwoPlayerGame();
        Player player = addPlayer(game, "PlayerA");

        // MageObjectReference hashCode puts UUID(0, 0) in bucket 7 and UUID(0, 1) in bucket 8.
        Permanent first = addPermanentWithHash(game, player.getId(), new UUID(0L, 1L), 1);
        Permanent second = addPermanentWithHash(game, player.getId(), new UUID(0L, 0L), 0);

        AttackedThisTurnWatcher watcher = new AttackedThisTurnWatcher();
        watcher.watch(new AttackerDeclaredEvent(player.getId(), first.getId(), player.getId()), game);
        watcher.watch(new AttackerDeclaredEvent(player.getId(), second.getId(), player.getId()), game);

        List<MageObjectReference> expectedRefs = Arrays.asList(
                new MageObjectReference(first.getId(), game),
                new MageObjectReference(second.getId(), game)
        );
        Assert.assertEquals(expectedRefs, new ArrayList<>(watcher.getAttackedThisTurnCreatures()));
        Assert.assertEquals(expectedRefs, new ArrayList<>(watcher.getAttackedThisTurnCreaturesCounts().keySet()));
        Assert.assertEquals(Arrays.asList(first, second), new ArrayList<>(watcher.getAttackedThisTurnCreaturesPermanentLKI()));
    }

    @Test
    public void test_PathOfMettle_RandomDestroyUsesAttackOrderUnderSameSeed() {
        Game game = newTwoPlayerGame();
        Player player = addPlayer(game, "PlayerA");

        // Keep MOR buckets already ordered (UUID(0,0) -> bucket 7, UUID(0,1) -> bucket 8)
        // so only Metzali's own collector reverses the two permanents via Permanent.hashCode().
        Permanent first = addPermanentWithHash(game, player.getId(), new UUID(0L, 0L), 1);
        Permanent second = addPermanentWithHash(game, player.getId(), new UUID(0L, 1L), 0);
        List<Permanent> attackOrder = Arrays.asList(first, second);

        AttackedThisTurnWatcher watcher = game.getState().getWatcher(AttackedThisTurnWatcher.class);
        watcher.watch(new AttackerDeclaredEvent(player.getId(), first.getId(), player.getId()), game);
        watcher.watch(new AttackerDeclaredEvent(player.getId(), second.getId(), player.getId()), game);

        PathOfMettle pathOfMettle = new PathOfMettle(player.getId(), new CardSetInfo("Path of Mettle", "RIX", "165", Rarity.RARE));
        Ability destroyAbility = pathOfMettle.getRightHalfCard().getAbilities().stream()
                .filter(a -> a.getRule().contains("at random that attacked this turn"))
                .findFirst()
                .orElseThrow(AssertionError::new);
        destroyAbility.setControllerId(player.getId());
        destroyAbility.setSourceId(pathOfMettle.getId());

        RandomUtil.setSeed(123L);
        int expectedIndex = RandomUtil.nextInt(attackOrder.size());
        Permanent expectedDestroyed = attackOrder.get(expectedIndex);
        Permanent expectedSurvivor = attackOrder.get(1 - expectedIndex);

        RandomUtil.setSeed(123L);
        Effect effect = destroyAbility.getEffects().get(0);
        Assert.assertTrue(effect.apply(game, destroyAbility));
        Assert.assertNull("expected attacker should be destroyed", game.getPermanent(expectedDestroyed.getId()));
        Assert.assertNotNull("other attacker should survive", game.getPermanent(expectedSurvivor.getId()));
    }

    @Test
    public void test_ChaosDefiler_RandomDestroyUsesOpponentTurnOrderUnderSameSeed() {
        Game game = new FreeForAll(MultiplayerAttackOption.MULTIPLE, RangeOfInfluence.ALL,
                MulliganType.GAME_DEFAULT.getMulligan(0), 20, 7);
        Player playerA = new HumanPlayer("PlayerA", RangeOfInfluence.ALL, 1) {
            @Override
            public boolean choose(Outcome outcome, Target target, Ability source, Game game) {
                Set<UUID> possible = target.possibleTargets(getId(), source, game);
                if (possible.isEmpty()) {
                    return false;
                }
                target.add(possible.iterator().next(), game);
                return true;
            }
        };
        game.addPlayer(playerA, new Deck());
        playerA.setUserData(UserData.getDefaultUserDataView());
        playerA.init(game);
        Player playerB = addPlayer(game, "PlayerB");
        Player playerC = addPlayer(game, "PlayerC");
        playerA.updateRange(game);
        playerB.updateRange(game);
        playerC.updateRange(game);

        // Query actual opponent turn order from game.getOpponents; Permanent hashCode reverses them in HashSet.
        List<UUID> opponentIds = new ArrayList<>(game.getOpponents(playerA.getId()));
        Assert.assertEquals(2, opponentIds.size());
        Permanent firstOpponentPerm = addNonlandPermanentWithHash(game, opponentIds.get(0), new UUID(0L, 1L), 1);
        Permanent secondOpponentPerm = addNonlandPermanentWithHash(game, opponentIds.get(1), new UUID(0L, 0L), 0);
        List<Permanent> opponentOrder = Arrays.asList(firstOpponentPerm, secondOpponentPerm);

        ChaosDefiler defiler = new ChaosDefiler(playerA.getId(), new CardSetInfo("Chaos Defiler", "40K", "110", Rarity.RARE));
        Ability triggerAbility = defiler.getAbilities().stream()
                .filter(a -> a.getRule().contains("Destroy one of them chosen at random"))
                .findFirst()
                .orElseThrow(AssertionError::new);
        triggerAbility.setControllerId(playerA.getId());
        triggerAbility.setSourceId(defiler.getId());

        RandomUtil.setSeed(123L);
        int expectedIndex = RandomUtil.nextInt(opponentOrder.size());
        Permanent expectedDestroyed = opponentOrder.get(expectedIndex);
        Permanent expectedSurvivor = opponentOrder.get(1 - expectedIndex);

        RandomUtil.setSeed(123L);
        Effect effect = triggerAbility.getEffects().get(0);
        Assert.assertTrue(effect.apply(game, triggerAbility));
        Assert.assertNull("expected opponent permanent should be destroyed", game.getPermanent(expectedDestroyed.getId()));
        Assert.assertNotNull("other opponent permanent should survive", game.getPermanent(expectedSurvivor.getId()));
    }

    private static Game newTwoPlayerGame() {
        return new TwoPlayerDuel(MultiplayerAttackOption.MULTIPLE, RangeOfInfluence.ALL,
                MulliganType.GAME_DEFAULT.getMulligan(0), 60, 20, 7);
    }

    private static Player addPlayer(Game game, String name) {
        Player player = new HumanPlayer(name, RangeOfInfluence.ALL, 1);
        game.addPlayer(player, new Deck());
        player.setUserData(UserData.getDefaultUserDataView());
        player.init(game);
        return player;
    }

    private static Card islandWithHash(UUID ownerId, UUID fixedId, int hash) {
        return new Island(ownerId, new CardSetInfo("Island", "10E", "368", Rarity.LAND)) {
            {
                this.objectId = fixedId;
            }

            @Override
            public int hashCode() {
                return hash;
            }
        };
    }

    private static Permanent addPermanentWithHash(Game game, UUID controllerId, UUID fixedId, int hash) {
        Card card = islandWithHash(controllerId, fixedId, hash);
        game.loadCards(Collections.singleton(card), controllerId);
        Permanent permanent = new PermanentCard(card, controllerId, game) {
            @Override
            public int hashCode() {
                return hash;
            }
        };
        permanent.setZone(Zone.BATTLEFIELD, game);
        game.getState().setZone(card.getId(), Zone.BATTLEFIELD);
        game.getBattlefield().addPermanent(permanent);
        return permanent;
    }

    private static Permanent addNonlandPermanentWithHash(Game game, UUID controllerId, UUID fixedId, int hash) {
        Card card = new CardImpl(controllerId, new CardSetInfo("Relic", "10E", "1", Rarity.COMMON), new CardType[]{CardType.ARTIFACT}, "") {
            {
                this.objectId = fixedId;
            }

            @Override
            public int hashCode() {
                return hash;
            }

            @Override
            public Card copy() {
                return this;
            }
        };
        game.loadCards(Collections.singleton(card), controllerId);
        Permanent permanent = new PermanentCard(card, controllerId, game) {
            @Override
            public int hashCode() {
                return hash;
            }
        };
        permanent.setZone(Zone.BATTLEFIELD, game);
        game.getState().setZone(card.getId(), Zone.BATTLEFIELD);
        game.getBattlefield().addPermanent(permanent);
        return permanent;
    }
}
