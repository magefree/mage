package mage;

import mage.abilities.Ability;
import mage.cards.Card;
import mage.cards.CardImpl;
import mage.cards.CardSetInfo;
import mage.cards.CardsImpl;
import mage.cards.decks.Deck;
import mage.constants.CardType;
import mage.constants.Rarity;
import mage.game.FakeGame;
import mage.game.Game;
import mage.game.command.emblems.EllywickTumblestrumEmblem;
import mage.game.events.CreateTokenEvent;
import mage.game.events.GameEvent;
import mage.game.permanent.token.Token;
import mage.game.permanent.token.TokenImpl;
import mage.watchers.common.CompletedDungeonWatcher;
import org.junit.Assert;
import org.junit.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Verifies deterministic insertion-order preservation in core collections
 * (token creation events, maindeck materialization, unique card views, and completed dungeons).
 *
 * @author JayDi85
 */
public class DeterministicCollectionOrderTest {

    @Test
    public void test_CreateTokenEvent_PreservesTokenInsertionOrder() {
        // Hash order is the reverse of insertion order (bucket 0 before bucket 1).
        Token first = tokenWithHash("First Wurm", 1);
        Token second = tokenWithHash("Second Wurm", 0);
        List<Token> given = Arrays.asList(first, second);

        CreateTokenEvent event = new CreateTokenEvent(null, UUID.randomUUID(), 1, given);
        List<Token> created = new ArrayList<>(event.getTokens().keySet());
        Assert.assertEquals(2, created.size());
        Assert.assertSame("first token must stay first", first, created.get(0));
        Assert.assertSame("second token must stay second", second, created.get(1));

        event.multiplyTokens(2);
        List<Token> afterMultiply = new ArrayList<>(event.getTokens().keySet());
        Assert.assertSame("first token must stay first after multiply", first, afterMultiply.get(0));
        Assert.assertSame("second token must stay second after multiply", second, afterMultiply.get(1));
        Assert.assertEquals(Integer.valueOf(2), event.getTokens().get(first));
        Assert.assertEquals(Integer.valueOf(2), event.getTokens().get(second));
    }

    @Test
    public void test_DeckGetMaindeckCards_PreservesInsertionOrder() {
        UUID ownerId = UUID.randomUUID();
        // Hash order is the reverse of declared deck order.
        Card first = cardWithNameAndHash(ownerId, "Island", 1);
        Card second = cardWithNameAndHash(ownerId, "Island", 0);

        Deck deck = new Deck();
        deck.getCards().add(first);
        deck.getCards().add(second);

        List<Card> maindeck = new ArrayList<>(deck.getMaindeckCards());
        Assert.assertEquals(2, maindeck.size());
        Assert.assertSame("first declared card must stay first", first, maindeck.get(0));
        Assert.assertSame("second declared card must stay second", second, maindeck.get(1));
    }

    @Test
    public void test_CardsImplGetUniqueCards_PreservesInsertionOrder() {
        UUID ownerId = UUID.randomUUID();
        Game game = new FakeGame();

        List<Card> cards = Arrays.asList(
                cardWithNameAndHash(ownerId, "Delta", 1),
                cardWithNameAndHash(ownerId, "Charlie", 2),
                cardWithNameAndHash(ownerId, "Bravo", 3),
                cardWithNameAndHash(ownerId, "Alpha", 4),
                cardWithNameAndHash(ownerId, "Delta", 5)
        );
        game.loadCards(new LinkedHashSet<>(cards), ownerId);

        CardsImpl zoneCards = new CardsImpl(cards);
        List<String> uniqueNames = zoneCards.getUniqueCards(game).stream()
                .map(Card::getName)
                .collect(Collectors.toList());

        Assert.assertEquals(
                "unique cards must preserve first-seen insertion order",
                Arrays.asList("Delta", "Charlie", "Bravo", "Alpha"),
                uniqueNames
        );
    }

    @Test
    public void test_CompletedDungeonWatcher_PreservesCompletionOrder() {
        UUID playerId = UUID.randomUUID();
        Game game = new FakeGame();
        CompletedDungeonWatcher watcher = new CompletedDungeonWatcher();
        game.getState().addWatcher(watcher);

        List<String> expectedOrder = Arrays.asList(
                "Tomb of Annihilation",
                "Lost Mine of Phandelver",
                "Dungeon of the Mad Mage"
        );
        for (String dungeonName : expectedOrder) {
            watcher.watch(GameEvent.getEvent(
                    GameEvent.EventType.DUNGEON_COMPLETED, UUID.randomUUID(), null, playerId, dungeonName, 0
            ), game);
        }

        Assert.assertEquals(
                "completed dungeon names must preserve completion order",
                expectedOrder,
                new ArrayList<>(CompletedDungeonWatcher.getCompletedNames(playerId, game))
        );

        EllywickTumblestrumEmblem emblem = new EllywickTumblestrumEmblem();
        emblem.setControllerId(playerId);
        Ability ability = emblem.getAbilities().get(0);
        ability.setControllerId(playerId);
        Assert.assertEquals(
                "Completed dungeons: Tomb of Annihilation, Lost Mine of Phandelver, Dungeon of the Mad Mage",
                ability.getHints().get(0).getText(game, ability)
        );
    }

    private static Token tokenWithHash(String name, int hash) {
        return new TokenImpl(name, name) {
            @Override
            public TokenImpl copy() {
                return this;
            }

            @Override
            public int hashCode() {
                return hash;
            }
        };
    }

    private static Card cardWithNameAndHash(UUID ownerId, String name, int hash) {
        return new CardImpl(ownerId, new CardSetInfo(name, "10E", "368", Rarity.COMMON), new CardType[]{CardType.ARTIFACT}, "") {
            @Override
            public Card copy() {
                return this;
            }

            @Override
            public int hashCode() {
                return hash;
            }
        };
    }
}
