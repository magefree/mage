package org.mage.test.mulligan;

import com.google.common.collect.Sets;
import mage.cards.CardSetInfo;
import mage.cards.decks.Deck;
import mage.cards.s.Squire;
import mage.constants.MultiplayerAttackOption;
import mage.constants.RangeOfInfluence;
import mage.constants.Rarity;
import mage.game.Game;
import mage.game.GameOptions;
import mage.game.TwoPlayerDuel;
import mage.game.mulligan.MulliganType;
import mage.player.ai.ComputerPlayer;
import org.junit.Test;

import java.util.*;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import static org.junit.Assert.assertEquals;

/**
 * @author hitch17, JayDi85
 */
public class LondonMulliganTest extends MulliganTestBase {
    protected MulliganType getMullType() {
        return MulliganType.LONDON;
    }
    protected int getCardsPerMull() {
        return 7;
    }
    @Test
    public void testLondonMulligan_NoMulligan() {
        MulliganScenarioTest scenario = new MulliganScenarioTest(getMullType(), 0);
        Set<UUID> hand1 = new HashSet<>();
        scenario.mulligan(() -> {
            scenario.assertSizes(7, 33);
            hand1.addAll(scenario.getHand());
            return false;
        });
        scenario.run(() -> {
            scenario.assertSizes(7, 33);
            assertEquals(hand1, scenario.getHand());
        });
    }

    @Test
    public void testLondonMulligan_OneMulligan() {
        MulliganScenarioTest scenario = new MulliganScenarioTest(getMullType(), 0);
        Set<UUID> hand1 = new HashSet<>();
        Set<UUID> hand2 = new HashSet<>();
        List<UUID> discarded = new ArrayList<>();
        Set<UUID> remainingHand = new HashSet<>();
        scenario.mulligan(() -> {
            scenario.assertSizes(7, 33);
            hand1.addAll(scenario.getHand());
            return true;
        });
        scenario.discardBottom(count -> {
            scenario.assertSizes(7, 33);
            assertEquals(1, count);
            assertEquals(hand1, new HashSet<>(scenario.getLibraryRangeSize(33-getCardsPerMull(), 7)));
            scenario.getHand().stream().limit(count).forEach(discarded::add);
            remainingHand.addAll(Sets.difference(scenario.getHand(), new HashSet<>(discarded)));
            return discarded;
        });
        scenario.mulligan(() -> {
            scenario.assertSizes(6, 34);
            assertEquals(hand1, new HashSet<>(scenario.getLibraryRangeSize(33-getCardsPerMull(), 7)));
            assertEquals(remainingHand, scenario.getHand());
            hand2.addAll(scenario.getHand());
            return false;
        });
        scenario.run(() -> {
            scenario.assertSizes(6, 34);
            assertEquals(remainingHand, new HashSet<>(scenario.getHand()));
            assertEquals(hand1, new HashSet<>(scenario.getLibraryRangeSize(33-getCardsPerMull(), 7)));
            assertEquals(hand2, scenario.getHand());
            assertEquals(discarded, scenario.getNBottomOfLibrary(1));
        });
    }

    @Test
    public void testLondonMulligan_TwoMulligan() {
        MulliganScenarioTest scenario = new MulliganScenarioTest(getMullType(), 0);
        Set<UUID> hand1 = new HashSet<>();
        Set<UUID> hand2 = new HashSet<>();
        Set<UUID> hand3 = new HashSet<>();
        List<UUID> discarded = new ArrayList<>();
        Set<UUID> remainingHand = new HashSet<>();
        scenario.mulligan(() -> {
            scenario.assertSizes(7, 33);
            hand1.addAll(scenario.getHand());
            return true;
        });
        scenario.discardBottom(count -> {
            scenario.assertSizes(7, 33);
            assertEquals(1, count);
            assertEquals(hand1, new HashSet<>(scenario.getLibraryRangeSize(33-getCardsPerMull(), 7)));
            scenario.getHand().stream().limit(count).forEach(discarded::add);
            remainingHand.addAll(Sets.difference(scenario.getHand(), new HashSet<>(discarded)));
            return discarded;
        });
        scenario.mulligan(() -> {
            scenario.assertSizes(6, 34);
            assertEquals(hand1, new HashSet<>(scenario.getLibraryRangeSize(33-getCardsPerMull(), 7)));
            hand2.addAll(scenario.getHand());
            return true;
        });
        scenario.discardBottom(count -> {
            scenario.assertSizes(7, 33);
            assertEquals(1, count);
            assertEquals(hand1, new HashSet<>(scenario.getLibraryRangeSize(33-getCardsPerMull()*2, 7)));
            assertEquals(discarded, scenario.getLibraryRangeSize(33-getCardsPerMull(), 1));
            assertEquals(hand2, new HashSet<>(scenario.getLibraryRangeSize(34-getCardsPerMull(), 6)));
            discarded.clear();
            remainingHand.clear();
            scenario.getHand().stream().limit(count).forEach(discarded::add);
            remainingHand.addAll(Sets.difference(scenario.getHand(), new HashSet<>(discarded)));
            return discarded;
        });
        scenario.discardBottom(count -> {
            scenario.assertSizes(6, 34);
            assertEquals(1, count);
            assertEquals(hand1, new HashSet<>(scenario.getLibraryRangeSize(33-getCardsPerMull()*2, 7)));
            assertEquals(discarded, scenario.getNBottomOfLibrary(1));
            assertEquals(hand2, new HashSet<>(scenario.getLibraryRangeSize(34-getCardsPerMull(), 6)));
            discarded.clear();
            remainingHand.clear();
            scenario.getHand().stream().limit(count).forEach(discarded::add);
            remainingHand.addAll(Sets.difference(scenario.getHand(), new HashSet<>(discarded)));
            return discarded;
        });
        scenario.mulligan(() -> {
            scenario.assertSizes(5, 35);
            assertEquals(hand1, new HashSet<>(scenario.getLibraryRangeSize(33-getCardsPerMull()*2, 7)));
            assertEquals(hand2, new HashSet<>(scenario.getLibraryRangeSize(34-getCardsPerMull(), 6)));
            assertEquals(discarded, scenario.getNBottomOfLibrary(1));
            hand3.addAll(scenario.getHand());
            return false;
        });
        scenario.run(() -> {
            scenario.assertSizes(5, 35);
            assertEquals(remainingHand, new HashSet<>(scenario.getHand()));
            assertEquals(hand1, new HashSet<>(scenario.getLibraryRangeSize(33-getCardsPerMull()*2, 7)));
            assertEquals(hand2, new HashSet<>(scenario.getLibraryRangeSize(34-getCardsPerMull(), 6)));
            assertEquals(hand3, scenario.getHand());
            assertEquals(discarded, scenario.getNBottomOfLibrary(1));
        });
    }

    @Test
    public void testLondonMulligan_FreeMulligan_NoMulligan() {
        MulliganScenarioTest scenario = new MulliganScenarioTest(getMullType(), 1);
        Set<UUID> hand1 = new HashSet<>();
        scenario.mulligan(() -> {
            scenario.assertSizes(7, 33);
            hand1.addAll(scenario.getHand());
            return false;
        });
        scenario.run(() -> {
            scenario.assertSizes(7, 33);
            assertEquals(hand1, scenario.getHand());
        });
    }

    @Test
    public void testLondonMulligan_FreeMulligan_OneMulligan() {
        MulliganScenarioTest scenario = new MulliganScenarioTest(getMullType(), 1);
        Set<UUID> hand1 = new HashSet<>();
        Set<UUID> hand2 = new HashSet<>();
        scenario.mulligan(() -> {
            scenario.assertSizes(7, 33);
            hand1.addAll(scenario.getHand());
            return true;
        });
        scenario.mulligan(() -> {
            scenario.assertSizes(7, 33);
            hand2.addAll(scenario.getHand());
            assertEquals(hand1, new HashSet<>(scenario.getLibraryRangeSize(33-getCardsPerMull(), 7)));
            return false;
        });
        scenario.run(() -> {
            scenario.assertSizes(7, 33);
            assertEquals(hand1, new HashSet<>(scenario.getLibraryRangeSize(33-getCardsPerMull(), 7)));
            assertEquals(hand2, new HashSet<>(scenario.getHand()));
        });
    }

    @Test
    public void testLondonMulligan_FreeMulligan_TwoMulligan() {
        MulliganScenarioTest scenario = new MulliganScenarioTest(getMullType(), 1);
        Set<UUID> hand1 = new HashSet<>();
        Set<UUID> hand2 = new HashSet<>();
        Set<UUID> hand3 = new HashSet<>();
        List<UUID> discarded = new ArrayList<>();
        Set<UUID> remainingHand = new HashSet<>();
        scenario.mulligan(() -> {
            scenario.assertSizes(7, 33);
            hand1.addAll(scenario.getHand());
            return true;
        });
        scenario.mulligan(() -> {
            scenario.assertSizes(7, 33);
            assertEquals(hand1, new HashSet<>(scenario.getLibraryRangeSize(33-getCardsPerMull(), 7)));
            hand2.addAll(scenario.getHand());
            return true;
        });
        scenario.discardBottom(count -> {
            scenario.assertSizes(7, 33);
            assertEquals(1, count);
            assertEquals(hand1, new HashSet<>(scenario.getLibraryRangeSize(33-getCardsPerMull()*2, 7)));
            assertEquals(hand2, new HashSet<>(scenario.getLibraryRangeSize(33-getCardsPerMull(), 7)));
            scenario.getHand().stream().limit(count).forEach(discarded::add);
            remainingHand.addAll(Sets.difference(scenario.getHand(), new HashSet<>(discarded)));
            return discarded;
        });
        scenario.mulligan(() -> {
            scenario.assertSizes(6, 34);
            assertEquals(hand1, new HashSet<>(scenario.getLibraryRangeSize(33-getCardsPerMull()*2, 7)));
            assertEquals(hand2, new HashSet<>(scenario.getLibraryRangeSize(33-getCardsPerMull(), 7)));
            assertEquals(discarded, scenario.getNBottomOfLibrary(1));
            hand3.addAll(scenario.getHand());
            return false;
        });
        scenario.run(() -> {
            scenario.assertSizes(6, 34);
            assertEquals(hand1, new HashSet<>(scenario.getLibraryRangeSize(33-getCardsPerMull()*2, 7)));
            assertEquals(hand2, new HashSet<>(scenario.getLibraryRangeSize(33-getCardsPerMull(), 7)));
            assertEquals(hand3, scenario.getHand());
            assertEquals(remainingHand, new HashSet<>(scenario.getHand()));
            assertEquals(discarded, scenario.getNBottomOfLibrary(1));
        });
    }

    @Test
    public void testLondonMulligan_AlwaysMulligan() {
        MulliganScenarioTest scenario = new MulliganScenarioTest(getMullType(), 0);
        scenario.mulligan(() -> {
            scenario.assertSizes(7, 33);
            return true;
        });
        scenario.discardBottom(count -> {
            scenario.assertSizes(7, 33);
            assertEquals(1, count);
            return scenario.getHand().stream().limit(count).collect(Collectors.toList());
        });
        scenario.mulligan(() -> {
            scenario.assertSizes(6, 34);
            return true;
        });
        scenario.discardBottom(count -> {
            scenario.assertSizes(7, 33);
            assertEquals(1, count);
            return scenario.getHand().stream().limit(count).collect(Collectors.toList());
        });
        scenario.discardBottom(count -> {
            scenario.assertSizes(6, 34);
            assertEquals(1, count);
            return scenario.getHand().stream().limit(count).collect(Collectors.toList());
        });
        scenario.mulligan(() -> {
            scenario.assertSizes(5, 35);
            return true;
        });
        scenario.discardBottom(count -> {
            scenario.assertSizes(7, 33);
            assertEquals(1, count);
            return scenario.getHand().stream().limit(count).collect(Collectors.toList());
        });
        scenario.discardBottom(count -> {
            scenario.assertSizes(6, 34);
            assertEquals(1, count);
            return scenario.getHand().stream().limit(count).collect(Collectors.toList());
        });
        scenario.discardBottom(count -> {
            scenario.assertSizes(5, 35);
            assertEquals(1, count);
            return scenario.getHand().stream().limit(count).collect(Collectors.toList());
        });
        scenario.mulligan(() -> {
            scenario.assertSizes(4, 36);
            return true;
        });
        scenario.discardBottom(count -> {
            scenario.assertSizes(7, 33);
            assertEquals(1, count);
            return scenario.getHand().stream().limit(count).collect(Collectors.toList());
        });
        scenario.discardBottom(count -> {
            scenario.assertSizes(6, 34);
            assertEquals(1, count);
            return scenario.getHand().stream().limit(count).collect(Collectors.toList());
        });
        scenario.discardBottom(count -> {
            scenario.assertSizes(5, 35);
            assertEquals(1, count);
            return scenario.getHand().stream().limit(count).collect(Collectors.toList());
        });
        scenario.discardBottom(count -> {
            scenario.assertSizes(4, 36);
            assertEquals(1, count);
            return scenario.getHand().stream().limit(count).collect(Collectors.toList());
        });
        scenario.mulligan(() -> {
            scenario.assertSizes(3, 37);
            return true;
        });
        scenario.discardBottom(count -> {
            scenario.assertSizes(7, 33);
            assertEquals(1, count);
            return scenario.getHand().stream().limit(count).collect(Collectors.toList());
        });
        scenario.discardBottom(count -> {
            scenario.assertSizes(6, 34);
            assertEquals(1, count);
            return scenario.getHand().stream().limit(count).collect(Collectors.toList());
        });
        scenario.discardBottom(count -> {
            scenario.assertSizes(5, 35);
            assertEquals(1, count);
            return scenario.getHand().stream().limit(count).collect(Collectors.toList());
        });
        scenario.discardBottom(count -> {
            scenario.assertSizes(4, 36);
            assertEquals(1, count);
            return scenario.getHand().stream().limit(count).collect(Collectors.toList());
        });
        scenario.discardBottom(count -> {
            scenario.assertSizes(3, 37);
            assertEquals(1, count);
            return scenario.getHand().stream().limit(count).collect(Collectors.toList());
        });
        scenario.mulligan(() -> {
            scenario.assertSizes(2, 38);
            return true;
        });
        scenario.discardBottom(count -> {
            scenario.assertSizes(7, 33);
            assertEquals(1, count);
            return scenario.getHand().stream().limit(count).collect(Collectors.toList());
        });
        scenario.discardBottom(count -> {
            scenario.assertSizes(6, 34);
            assertEquals(1, count);
            return scenario.getHand().stream().limit(count).collect(Collectors.toList());
        });
        scenario.discardBottom(count -> {
            scenario.assertSizes(5, 35);
            assertEquals(1, count);
            return scenario.getHand().stream().limit(count).collect(Collectors.toList());
        });
        scenario.discardBottom(count -> {
            scenario.assertSizes(4, 36);
            assertEquals(1, count);
            return scenario.getHand().stream().limit(count).collect(Collectors.toList());
        });
        scenario.discardBottom(count -> {
            scenario.assertSizes(3, 37);
            assertEquals(1, count);
            return scenario.getHand().stream().limit(count).collect(Collectors.toList());
        });
        scenario.discardBottom(count -> {
            scenario.assertSizes(2, 38);
            assertEquals(1, count);
            return scenario.getHand().stream().limit(count).collect(Collectors.toList());
        });
        scenario.mulligan(() -> {
            scenario.assertSizes(1, 39);
            return true;
        });
        scenario.discardBottom(count -> {
            scenario.assertSizes(7, 33);
            assertEquals(1, count);
            return scenario.getHand().stream().limit(count).collect(Collectors.toList());
        });
        scenario.discardBottom(count -> {
            scenario.assertSizes(6, 34);
            assertEquals(1, count);
            return scenario.getHand().stream().limit(count).collect(Collectors.toList());
        });
        scenario.discardBottom(count -> {
            scenario.assertSizes(5, 35);
            assertEquals(1, count);
            return scenario.getHand().stream().limit(count).collect(Collectors.toList());
        });
        scenario.discardBottom(count -> {
            scenario.assertSizes(4, 36);
            assertEquals(1, count);
            return scenario.getHand().stream().limit(count).collect(Collectors.toList());
        });
        scenario.discardBottom(count -> {
            scenario.assertSizes(3, 37);
            assertEquals(1, count);
            return scenario.getHand().stream().limit(count).collect(Collectors.toList());
        });
        scenario.discardBottom(count -> {
            scenario.assertSizes(2, 38);
            assertEquals(1, count);
            return scenario.getHand().stream().limit(count).collect(Collectors.toList());
        });
        scenario.discardBottom(count -> {
            scenario.assertSizes(1, 39);
            assertEquals(1, count);
            return scenario.getHand().stream().limit(count).collect(Collectors.toList());
        });
        scenario.run(() -> {
            scenario.assertSizes(0, 40);
        });
    }

    @Test
    public void testLondonMulligan_TwoPlayersBothMulligan_BottomBeforeNextDeclarations() {
        // CR 103.5: when both players mulligan in the same round, both put cards on the bottom
        // as part of taking the mulligan before the next round of keep/mulligan declarations begins.
        MulliganScenarioTest scenario = new MulliganScenarioTest(getMullType(), 0);
        List<String> order = new ArrayList<>();

        scenario.mulligan(() -> {
            scenario.assertSizes(7, 33);
            order.add("p1:mulligan");
            return true;
        });
        scenario.mulliganPlayer2(() -> {
            assertEquals(7, scenario.getPlayer2Hand().size());
            order.add("p2:mulligan");
            return true;
        });
        scenario.discardBottom(count -> {
            scenario.assertSizes(7, 33);
            assertEquals(1, count);
            order.add("p1:bottom");
            return Collections.singletonList(scenario.getHand().iterator().next());
        });
        scenario.discardBottomPlayer2(count -> {
            assertEquals(7, scenario.getPlayer2Hand().size());
            assertEquals(1, count);
            order.add("p2:bottom");
            return Collections.singletonList(scenario.getPlayer2Hand().iterator().next());
        });
        scenario.mulligan(() -> {
            scenario.assertSizes(6, 34);
            order.add("p1:keep");
            return false;
        });
        scenario.mulliganPlayer2(() -> {
            assertEquals(6, scenario.getPlayer2Hand().size());
            order.add("p2:keep");
            return false;
        });

        scenario.run(() -> {
            scenario.assertSizes(6, 34);
            assertEquals(6, scenario.getPlayer2Hand().size());
            assertEquals(34, scenario.getPlayer2Library().size());
            assertEquals(
                    Arrays.asList("p1:mulligan", "p2:mulligan", "p1:bottom", "p2:bottom", "p1:keep", "p2:keep"),
                    order
            );
        });
    }

    @Test
    public void testLondonMulligan_AIMulliganStopsAtFiveCards() {
        // ComputerPlayer keeps once hand size drops below 6 (after 2 mulligans -> 5 cards),
        // rather than mulliganing down to 0 cards on an all-nonland deck.
        Game game = new TwoPlayerDuel(
                MultiplayerAttackOption.LEFT,
                RangeOfInfluence.ONE,
                getMullType().getMulligan(0),
                60,
                20,
                7
        ) {
            @Override
            protected void play(UUID nextPlayerId) {
            }
        };
        GameOptions options = new GameOptions();
        options.skipInitShuffling = true;
        game.setGameOptions(options);

        ComputerPlayer aiPlayer = new ComputerPlayer("ai", RangeOfInfluence.ONE);
        Deck noLandDeck = new Deck();
        Stream.generate(() -> new Squire(aiPlayer.getId(), new CardSetInfo("Squire", "TEST", "2", Rarity.COMMON)))
                .limit(40)
                .forEach(noLandDeck.getCards()::add);
        game.loadCards(noLandDeck.getCards(), aiPlayer.getId());
        game.addPlayer(aiPlayer, noLandDeck);

        MulliganStubPlayer opponent = new MulliganStubPlayer("p2", RangeOfInfluence.ONE);
        Deck opponentDeck = generateDeck(opponent.getId(), 40);
        game.loadCards(opponentDeck.getCards(), opponent.getId());
        game.addPlayer(opponent, opponentDeck);

        game.start(aiPlayer.getId());

        assertEquals("AI player must stop mulliganing at 5 cards", 5, aiPlayer.getHand().size());
        assertEquals(35, aiPlayer.getLibrary().size());
    }
}
