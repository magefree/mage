package mage;

import mage.abilities.Ability;
import mage.abilities.common.SimpleActivatedAbility;
import mage.abilities.effects.common.DraftFromSpellbookEffect;
import mage.abilities.effects.common.PutRandomCardFromLibraryIntoGraveyardEffect;
import mage.cards.Card;
import mage.cards.CardImpl;
import mage.cards.CardSetInfo;
import mage.cards.decks.Deck;
import mage.choices.Choice;
import mage.constants.CardType;
import mage.constants.Outcome;
import mage.constants.RangeOfInfluence;
import mage.constants.Rarity;
import mage.constants.Zone;
import mage.filter.StaticFilters;
import mage.game.FakeGame;
import mage.game.Game;
import mage.game.events.AttackerDeclaredEvent;
import mage.game.permanent.Permanent;
import mage.game.permanent.PermanentCard;
import mage.players.Player;
import mage.players.StubPlayer;
import mage.players.net.UserData;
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
 * Verifies deterministic collection ordering before RandomUtil picks and choice presentation in core Mage classes.
 *
 * @author JayDi85
 */
public class RandomCollectionOrderTest {

    @Test
    public void test_SeekCards_UsesLibraryOrderUnderSameSeed() {
        Game game = new FakeGame();
        Player player = new StubPlayer("PlayerA", RangeOfInfluence.ALL);
        game.addPlayer(player, new Deck());
        player.setUserData(UserData.getDefaultUserDataView());
        player.init(game);

        // Hash order is the reverse of library order.
        Card first = cardWithHash(player.getId(), new UUID(0L, 1L), 1);
        Card second = cardWithHash(player.getId(), new UUID(0L, 0L), 0);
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
        Game game = new FakeGame();
        Player player = new StubPlayer("PlayerA", RangeOfInfluence.ALL);
        game.addPlayer(player, new Deck());
        player.setUserData(UserData.getDefaultUserDataView());
        player.init(game);

        // Hash order is the reverse of library order.
        Card first = cardWithHash(player.getId(), new UUID(0L, 1L), 1);
        Card second = cardWithHash(player.getId(), new UUID(0L, 0L), 0);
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
        Game game = new FakeGame();
        List<String> capturedChoices = new ArrayList<>();
        Player player = new StubPlayer("PlayerA", RangeOfInfluence.ALL) {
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
        Game game = new FakeGame();
        Player player = new StubPlayer("PlayerA", RangeOfInfluence.ALL);
        game.addPlayer(player, new Deck());
        player.setUserData(UserData.getDefaultUserDataView());
        player.init(game);

        // MageObjectReference hashCode puts UUID(0, 0) in bucket 7 and UUID(0, 1) in bucket 8.
        Card firstCard = cardWithHash(player.getId(), new UUID(0L, 1L), 1);
        game.loadCards(Collections.singleton(firstCard), player.getId());
        Permanent first = new PermanentCard(firstCard, player.getId(), game) {
            @Override
            public int hashCode() {
                return 1;
            }
        };
        first.setZone(Zone.BATTLEFIELD, game);
        game.getState().setZone(firstCard.getId(), Zone.BATTLEFIELD);
        game.getBattlefield().addPermanent(first);

        Card secondCard = cardWithHash(player.getId(), new UUID(0L, 0L), 0);
        game.loadCards(Collections.singleton(secondCard), player.getId());
        Permanent second = new PermanentCard(secondCard, player.getId(), game) {
            @Override
            public int hashCode() {
                return 0;
            }
        };
        second.setZone(Zone.BATTLEFIELD, game);
        game.getState().setZone(secondCard.getId(), Zone.BATTLEFIELD);
        game.getBattlefield().addPermanent(second);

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

    private static Card cardWithHash(UUID ownerId, UUID fixedId, int hash) {
        return new CardImpl(ownerId, new CardSetInfo("Relic", "10E", "1", Rarity.COMMON), new CardType[]{CardType.ARTIFACT}, "") {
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
    }
}
