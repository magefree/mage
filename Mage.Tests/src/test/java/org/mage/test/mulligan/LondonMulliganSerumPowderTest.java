package org.mage.test.mulligan;

import mage.cards.CardSetInfo;
import mage.cards.basiclands.Forest;
import mage.cards.basiclands.Island;
import mage.cards.basiclands.Mountain;
import mage.cards.decks.Deck;
import mage.cards.s.SerumPowder;
import mage.constants.Rarity;
import mage.game.mulligan.MulliganType;
import org.junit.Test;

import java.util.*;

import static org.junit.Assert.*;

/**
 * 103.5.
 * Each player draws a number of cards equal to their starting hand size, which is normally seven.
 * (Some effects can modify a player's starting hand size.) A player who is dissatisfied with their
 * initial hand may take a mulligan. First, the starting player declares whether they will take a
 * mulligan. Then each other player in turn order does the same. Once each player has made a
 * declaration, all players who decided to take mulligans do so at the same time. To take a mulligan,
 * a player shuffles the cards in their hand back into their library, draws a new hand of cards equal
 * to their starting hand size, then puts a number of those cards equal to the number of times that
 * player has taken a mulligan on the bottom of their library in any order. Once a player chooses not
 * to take a mulligan, the remaining cards become that player's opening hand, and that player may not
 * take any further mulligans. This process is then repeated until no player takes a mulligan. A
 * player can take mulligans until their opening hand would be zero cards, after which they may not
 * take further mulligans.
 * <p>
 * 103.5b
 * If an effect allows a player to perform an action "any time [that player] could mulligan," the
 * player may perform that action at a time they would declare whether they will take a mulligan.
 * This need not be in the first round of mulligans. Other players may have already made their
 * mulligan declarations by the time the player has the option to perform this action. If the player
 * performs the action, they then declare whether they will take a mulligan.
 * <p>
 * 103.5c
 * In a multiplayer game and in any Brawl game, the first mulligan a player takes doesn't count
 * toward the number of cards that player will put on the bottom of their library or the number of
 * mulligans that player may take. Subsequent mulligans are counted toward these numbers as normal.
 *
 * @author JayDi85
 */
public class LondonMulliganSerumPowderTest extends MulliganTestBase {

    private static Deck buildDeckWithCardsAtPositions(UUID playerId, int size, Map<Integer, String> cardsByIndex) {
        Deck deck = new Deck();
        for (int i = 0; i < size; i++) {
            String cardName = cardsByIndex.getOrDefault(i, "Forest");
            switch (cardName) {
                case "Serum Powder":
                    deck.getCards().add(new SerumPowder(playerId, new CardSetInfo("Serum Powder", "DST", "138", Rarity.RARE)));
                    break;
                case "Island":
                    deck.getCards().add(new Island(playerId, new CardSetInfo("Island", "TEST", "2", Rarity.LAND)));
                    break;
                case "Mountain":
                    deck.getCards().add(new Mountain(playerId, new CardSetInfo("Mountain", "TEST", "3", Rarity.LAND)));
                    break;
                default:
                    deck.getCards().add(new Forest(playerId, new CardSetInfo("Forest", "TEST", "1", Rarity.LAND)));
                    break;
            }
        }
        return deck;
    }

    @Test
    public void test_OpeningHand_UseSerumPowderExilesAndDrawsSeven() {
        // Serum Powder in opening hand (no mulligan taken): exile all 7 cards and draw 7 new cards.
        MulliganScenarioTest scenario = new MulliganScenarioTest(MulliganType.LONDON, 0);
        Map<Integer, String> positions = new LinkedHashMap<>();
        positions.put(0, "Serum Powder"); // drawn in initial 7 (indices 0..6)
        scenario.setDeck(playerId -> buildDeckWithCardsAtPositions(playerId, 40, positions));

        Set<UUID> initialHand = new LinkedHashSet<>();

        scenario.use(message -> {
            scenario.assertSizes(7, 33, 0);
            initialHand.addAll(scenario.getHand());
            return true; // exile all 7 and draw 7
        });
        scenario.mulligan(() -> {
            scenario.assertSizes(7, 26, 7);
            assertEquals("all 7 initial cards must be exiled", initialHand, scenario.getExile());
            return false; // keep 7
        });

        scenario.run(() -> {
            scenario.assertSizes(7, 26, 7);
            assertEquals(initialHand, scenario.getExile());
        });
    }

    @Test
    public void test_OneMulligan_PutCardOnBottomBeforeSerumPowder() {
        // Serum Powder:
        // You can use Serum Powder's second ability only while it's in your hand. If this card is in your
        // hand, you can choose either to mulligan or to use Serum Powder's ability. Using the ability
        // doesn't prevent you from taking further mulligans, and taking a mulligan doesn't prevent you
        // from using a Serum Powder's ability if you happen to draw one in your new hand.
        // (2017-11-17)
        //
        // After 1st mulligan, player draws 7, puts 1 card on bottom first (saving Island from exile),
        // then uses Serum Powder on the 6-card hand to exile 6 and draw 6, then keeps 6 with no extra bottom.
        MulliganScenarioTest scenario = new MulliganScenarioTest(MulliganType.LONDON, 0);
        Map<Integer, String> positions = new LinkedHashMap<>();
        positions.put(7, "Serum Powder"); // drawn on 1st mulligan (indices 7..13)
        positions.put(8, "Island"); // card to save on bottom before exiling with Serum Powder
        scenario.setDeck(playerId -> buildDeckWithCardsAtPositions(playerId, 40, positions));

        List<UUID> savedOnBottom = new ArrayList<>();
        Set<UUID> handBeforePowder = new LinkedHashSet<>();

        scenario.mulligan(() -> {
            scenario.assertSizes(7, 33, 0);
            return true; // 1st mulligan
        });
        scenario.discardBottom(count -> {
            scenario.assertSizes(7, 33, 0);
            assertEquals(1, count);
            UUID islandId = scenario.getHandCardsByName("Island").get(0);
            savedOnBottom.add(islandId);
            return Collections.singletonList(islandId); // save Island on bottom of library
        });
        scenario.use(message -> {
            scenario.assertSizes(6, 34, 0);
            assertEquals("Island must already be on bottom before Serum Powder", savedOnBottom, scenario.getNBottomOfLibrary(1));
            handBeforePowder.addAll(scenario.getHand());
            return true; // exile remaining 6 cards and draw 6
        });
        scenario.mulligan(() -> {
            scenario.assertSizes(6, 28, 6);
            assertEquals("only the 6 remaining cards must be exiled", handBeforePowder, scenario.getExile());
            assertFalse("saved bottom card must not be exiled", scenario.getExile().contains(savedOnBottom.get(0)));
            return false; // keep 6, no additional bottom prompt
        });

        scenario.run(() -> {
            scenario.assertSizes(6, 28, 6);
            assertEquals(handBeforePowder, scenario.getExile());
            assertEquals(savedOnBottom, scenario.getNBottomOfLibrary(1));
        });
    }

    @Test
    public void test_OneMulligan_BottomSerumPowderItselfCannotUseAbility() {
        // Serum Powder:
        // You can use Serum Powder's second ability only while it's in your hand. If this card is in your
        // hand, you can choose either to mulligan or to use Serum Powder's ability. Using the ability
        // doesn't prevent you from taking further mulligans, and taking a mulligan doesn't prevent you
        // from using a Serum Powder's ability if you happen to draw one in your new hand.
        // (2017-11-17)
        //
        // Negative case: putting Serum Powder itself on the bottom during the 1st mulligan removes it
        // from hand before the player could declare a mulligan, so its ability must not be offered.
        MulliganScenarioTest scenario = new MulliganScenarioTest(MulliganType.LONDON, 0);
        Map<Integer, String> positions = new LinkedHashMap<>();
        positions.put(7, "Serum Powder"); // drawn on 1st mulligan (indices 7..13)
        scenario.setDeck(playerId -> buildDeckWithCardsAtPositions(playerId, 40, positions));

        List<UUID> bottomedPowder = new ArrayList<>();

        scenario.mulligan(() -> {
            scenario.assertSizes(7, 33, 0);
            return true; // 1st mulligan
        });
        scenario.discardBottom(count -> {
            scenario.assertSizes(7, 33, 0);
            assertEquals(1, count);
            UUID powderId = scenario.getHandCardsByName("Serum Powder").get(0);
            bottomedPowder.add(powderId);
            return Collections.singletonList(powderId); // bottom Serum Powder itself
        });
        // No use() step: Serum Powder is no longer in hand so chooseUse must not fire
        scenario.mulligan(() -> {
            scenario.assertSizes(6, 34, 0);
            assertTrue("Serum Powder must no longer be in hand", scenario.getHandCardsByName("Serum Powder").isEmpty());
            return false; // keep 6
        });

        scenario.run(() -> {
            scenario.assertSizes(6, 34, 0);
            assertEquals(bottomedPowder, scenario.getNBottomOfLibrary(1));
        });
    }

    @Test
    public void test_TwoMulligans_PutTwoCardsOnBottomBeforeSerumPowder() {
        // After 2nd mulligan, player draws 7, puts 2 cards on bottom first (Island, then Mountain),
        // then uses Serum Powder on the 5-card hand to exile 5 and draw 5, then keeps 5 with no extra bottom.
        MulliganScenarioTest scenario = new MulliganScenarioTest(MulliganType.LONDON, 0);
        Map<Integer, String> positions = new LinkedHashMap<>();
        positions.put(14, "Serum Powder"); // drawn on 2nd mulligan (indices 14..20)
        positions.put(15, "Island");
        positions.put(16, "Mountain");
        scenario.setDeck(playerId -> buildDeckWithCardsAtPositions(playerId, 40, positions));

        List<UUID> savedOnBottom = new ArrayList<>();
        Set<UUID> handBeforePowder = new LinkedHashSet<>();

        scenario.mulligan(() -> {
            scenario.assertSizes(7, 33, 0);
            return true; // 1st mulligan
        });
        scenario.discardBottom(count -> {
            scenario.assertSizes(7, 33, 0);
            assertEquals(1, count);
            return Collections.singletonList(scenario.getHand().iterator().next());
        });
        scenario.mulligan(() -> {
            scenario.assertSizes(6, 34, 0);
            return true; // 2nd mulligan
        });
        scenario.discardBottom(count -> {
            scenario.assertSizes(7, 33, 0);
            assertEquals(1, count);
            UUID islandId = scenario.getHandCardsByName("Island").get(0);
            savedOnBottom.add(islandId);
            return Collections.singletonList(islandId); // 1st of 2 bottomed cards
        });
        scenario.discardBottom(count -> {
            scenario.assertSizes(6, 34, 0);
            assertEquals(1, count);
            UUID mountainId = scenario.getHandCardsByName("Mountain").get(0);
            savedOnBottom.add(mountainId);
            return Collections.singletonList(mountainId); // 2nd of 2 bottomed cards
        });
        scenario.use(message -> {
            scenario.assertSizes(5, 35, 0);
            assertEquals(savedOnBottom, scenario.getNBottomOfLibrary(2));
            handBeforePowder.addAll(scenario.getHand());
            return true; // exile remaining 5 cards and draw 5
        });
        scenario.mulligan(() -> {
            scenario.assertSizes(5, 30, 5);
            assertEquals(handBeforePowder, scenario.getExile());
            return false; // keep 5, no additional bottom prompt
        });

        scenario.run(() -> {
            scenario.assertSizes(5, 30, 5);
            assertEquals(handBeforePowder, scenario.getExile());
            assertEquals(savedOnBottom, scenario.getNBottomOfLibrary(2));
        });
    }

    @Test
    public void test_OneMulligan_DeclineSerumPowderKeepsReducedHand() {
        // After 1st mulligan, player puts 1 card on bottom first, declines Serum Powder, and keeps 6.
        MulliganScenarioTest scenario = new MulliganScenarioTest(MulliganType.LONDON, 0);
        Map<Integer, String> positions = new LinkedHashMap<>();
        positions.put(7, "Serum Powder");
        positions.put(8, "Island");
        scenario.setDeck(playerId -> buildDeckWithCardsAtPositions(playerId, 40, positions));

        List<UUID> savedOnBottom = new ArrayList<>();

        scenario.mulligan(() -> {
            scenario.assertSizes(7, 33, 0);
            return true; // 1st mulligan
        });
        scenario.discardBottom(count -> {
            scenario.assertSizes(7, 33, 0);
            assertEquals(1, count);
            UUID islandId = scenario.getHandCardsByName("Island").get(0);
            savedOnBottom.add(islandId);
            return Collections.singletonList(islandId);
        });
        scenario.use(message -> {
            scenario.assertSizes(6, 34, 0);
            return false; // decline Serum Powder
        });
        scenario.mulligan(() -> {
            scenario.assertSizes(6, 34, 0);
            assertEquals(1, scenario.getHandCardsByName("Serum Powder").size());
            return false; // keep 6
        });

        scenario.run(() -> {
            scenario.assertSizes(6, 34, 0);
            assertEquals(1, scenario.getHandCardsByName("Serum Powder").size());
            assertEquals(savedOnBottom, scenario.getNBottomOfLibrary(1));
        });
    }

    @Test
    public void test_OneMulligan_UseTwoSerumPowdersInRow() {
        // After 1st mulligan, put Island on bottom, exile 6 with 1st Serum Powder to draw 6 containing
        // a 2nd Serum Powder, exile 6 more with the 2nd Serum Powder, then keep 6.
        MulliganScenarioTest scenario = new MulliganScenarioTest(MulliganType.LONDON, 0);
        Map<Integer, String> positions = new LinkedHashMap<>();
        positions.put(7, "Serum Powder"); // 1st mulligan hand (indices 7..13)
        positions.put(8, "Island"); // saved on bottom
        positions.put(14, "Serum Powder"); // drawn by 1st Serum Powder (indices 14..19)
        scenario.setDeck(playerId -> buildDeckWithCardsAtPositions(playerId, 40, positions));

        List<UUID> savedOnBottom = new ArrayList<>();
        Set<UUID> totalExiled = new LinkedHashSet<>();

        scenario.mulligan(() -> {
            scenario.assertSizes(7, 33, 0);
            return true; // 1st mulligan
        });
        scenario.discardBottom(count -> {
            scenario.assertSizes(7, 33, 0);
            assertEquals(1, count);
            UUID islandId = scenario.getHandCardsByName("Island").get(0);
            savedOnBottom.add(islandId);
            return Collections.singletonList(islandId);
        });
        scenario.use(message -> {
            scenario.assertSizes(6, 34, 0);
            totalExiled.addAll(scenario.getHand());
            return true; // 1st Serum Powder: exile 6, draw 6
        });
        scenario.use(message -> {
            scenario.assertSizes(6, 28, 6);
            totalExiled.addAll(scenario.getHand());
            return true; // 2nd Serum Powder: exile 6 more, draw 6
        });
        scenario.mulligan(() -> {
            scenario.assertSizes(6, 22, 6 + 6);
            return false; // keep 6, no extra bottom prompt
        });

        scenario.run(() -> {
            scenario.assertSizes(6, 22, 6 + 6);
            assertEquals(totalExiled, scenario.getExile());
            assertEquals(savedOnBottom, scenario.getNBottomOfLibrary(1));
        });
    }

    @Test
    public void test_OneMulligan_UseSerumPowderThenMulliganAgain() {
        // Serum Powder:
        // The cards in your hand are exiled for the rest of the game; they aren't shuffled back into your
        // library if you take another mulligan. Cards exiled are always face up unless the effect that
        // exiled them says they aren't. Be sure to return those cards to your deck for your next game.
        // (2017-11-17)
        //
        // After 1st mulligan and using Serum Powder (6 exiled, 6 drawn), taking another mulligan counts
        // as the 2nd mulligan: exiled cards stay exiled, player draws 7 and puts 2 on bottom (hand = 5).
        MulliganScenarioTest scenario = new MulliganScenarioTest(MulliganType.LONDON, 0);
        Map<Integer, String> positions = new LinkedHashMap<>();
        positions.put(7, "Serum Powder"); // 1st mulligan hand (indices 7..13)
        positions.put(8, "Island");
        scenario.setDeck(playerId -> buildDeckWithCardsAtPositions(playerId, 40, positions));

        Set<UUID> exiledByPowder = new LinkedHashSet<>();

        scenario.mulligan(() -> {
            scenario.assertSizes(7, 33, 0);
            return true; // 1st mulligan
        });
        scenario.discardBottom(count -> {
            scenario.assertSizes(7, 33, 0);
            assertEquals(1, count);
            UUID islandId = scenario.getHandCardsByName("Island").get(0);
            return Collections.singletonList(islandId);
        });
        scenario.use(message -> {
            scenario.assertSizes(6, 34, 0);
            exiledByPowder.addAll(scenario.getHand());
            return true; // exile 6, draw 6
        });
        scenario.mulligan(() -> {
            scenario.assertSizes(6, 28, 6);
            return true; // 2nd mulligan: shuffles 6 into 28 (= 34), draws 7, must bottom 2
        });
        scenario.discardBottom(count -> {
            scenario.assertSizes(7, 27, 6);
            assertEquals(1, count);
            return Collections.singletonList(scenario.getHand().iterator().next()); // 1st of 2 bottomed
        });
        scenario.discardBottom(count -> {
            scenario.assertSizes(6, 28, 6);
            assertEquals(1, count);
            return Collections.singletonList(scenario.getHand().iterator().next()); // 2nd of 2 bottomed
        });
        scenario.mulligan(() -> {
            scenario.assertSizes(5, 29, 6);
            return false; // keep 5
        });

        scenario.run(() -> {
            scenario.assertSizes(5, 29, 6);
            assertEquals("cards exiled by Serum Powder must stay exiled", exiledByPowder, scenario.getExile());
        });
    }

    @Test
    public void test_FreeMulligan_NoBottomBeforeSerumPowderThenSecondMulliganBottomsOne() {
        // Free 1st mulligan (CR 103.5c): 0 cards bottomed, so Serum Powder exiles 7 and draws 7.
        // Subsequent 2nd mulligan counts as 1 card owed: puts 1 on bottom before 2nd Serum Powder
        // exiles 6 and draws 6.
        MulliganScenarioTest scenario = new MulliganScenarioTest(MulliganType.LONDON, 1);
        Map<Integer, String> positions = new LinkedHashMap<>();
        positions.put(7, "Serum Powder"); // 1st (free) mulligan hand (indices 7..13)
        positions.put(21, "Serum Powder"); // 2nd (paid) mulligan hand (indices 21..27)
        positions.put(22, "Island"); // saved on bottom before 2nd Serum Powder
        scenario.setDeck(playerId -> buildDeckWithCardsAtPositions(playerId, 40, positions));

        List<UUID> savedOnBottom = new ArrayList<>();
        Set<UUID> totalExiled = new LinkedHashSet<>();

        scenario.mulligan(() -> {
            scenario.assertSizes(7, 33, 0);
            return true; // 1st (free) mulligan: no bottoming
        });
        scenario.use(message -> {
            scenario.assertSizes(7, 33, 0);
            totalExiled.addAll(scenario.getHand());
            return true; // exile 7, draw 7 (indices 14..20)
        });
        scenario.mulligan(() -> {
            scenario.assertSizes(7, 26, 7);
            return true; // 2nd (paid) mulligan: shuffles 7 into 26 (= 33), draws 7 (indices 21..27), bottom 1
        });
        scenario.discardBottom(count -> {
            scenario.assertSizes(7, 26, 7);
            assertEquals(1, count);
            UUID islandId = scenario.getHandCardsByName("Island").get(0);
            savedOnBottom.add(islandId);
            return Collections.singletonList(islandId); // save Island before 2nd Serum Powder
        });
        scenario.use(message -> {
            scenario.assertSizes(6, 27, 7);
            totalExiled.addAll(scenario.getHand());
            return true; // exile 6, draw 6
        });
        scenario.mulligan(() -> {
            scenario.assertSizes(6, 21, 7 + 6);
            return false; // keep 6, no extra bottom prompt
        });

        scenario.run(() -> {
            scenario.assertSizes(6, 21, 7 + 6);
            assertEquals(totalExiled, scenario.getExile());
            assertEquals(savedOnBottom, scenario.getNBottomOfLibrary(1));
        });
    }

    @Test
    public void test_TwoPlayersBothMulligan_OpponentBottomsBeforeFirstPlayerUsesSerumPowder() {
        // CR 103.5 & 103.5b: when both players mulligan in round 1, both put cards on the bottom
        // before round 2 declarations begin, so player 2 commits their bottomed card before
        // player 1 decides whether to use Serum Powder and exile cards face up.
        MulliganScenarioTest scenario = new MulliganScenarioTest(MulliganType.LONDON, 0);
        Map<Integer, String> p1Positions = new LinkedHashMap<>();
        p1Positions.put(7, "Serum Powder"); // drawn by P1 on 1st mulligan (indices 7..13)
        p1Positions.put(8, "Island"); // saved on bottom by P1 before Serum Powder
        scenario.setDeck(playerId -> buildDeckWithCardsAtPositions(playerId, 40, p1Positions));

        Map<Integer, String> p2Positions = new LinkedHashMap<>();
        p2Positions.put(7, "Mountain"); // bottomed by P2 on 1st mulligan
        scenario.setPlayer2Deck(playerId -> buildDeckWithCardsAtPositions(playerId, 40, p2Positions));

        List<String> order = new ArrayList<>();
        List<UUID> p1Bottom = new ArrayList<>();
        Set<UUID> p1Exiled = new LinkedHashSet<>();

        scenario.mulligan(() -> {
            scenario.assertSizes(7, 33, 0);
            order.add("p1:mulligan");
            return true;
        });
        scenario.mulliganPlayer2(() -> {
            assertEquals(7, scenario.getPlayer2Hand().size());
            order.add("p2:mulligan");
            return true;
        });
        scenario.discardBottom(count -> {
            scenario.assertSizes(7, 33, 0);
            assertEquals(1, count);
            order.add("p1:bottom");
            UUID islandId = scenario.getHandCardsByName("Island").get(0);
            p1Bottom.add(islandId);
            return Collections.singletonList(islandId);
        });
        scenario.discardBottomPlayer2(count -> {
            assertEquals(7, scenario.getPlayer2Hand().size());
            assertEquals(1, count);
            assertEquals("P1 must not have exiled cards with Serum Powder before P2 bottoms", 0, scenario.getExile().size());
            order.add("p2:bottom");
            return Collections.singletonList(scenario.getPlayer2Hand().iterator().next());
        });
        scenario.use(message -> {
            scenario.assertSizes(6, 34, 0);
            assertEquals("P2 must already be down to 6 cards before P1 uses Serum Powder", 6, scenario.getPlayer2Hand().size());
            order.add("p1:serumPowder");
            p1Exiled.addAll(scenario.getHand());
            return true; // exile 6, draw 6
        });
        scenario.mulligan(() -> {
            scenario.assertSizes(6, 28, 6);
            order.add("p1:keep");
            return false;
        });
        scenario.mulliganPlayer2(() -> {
            assertEquals(6, scenario.getPlayer2Hand().size());
            order.add("p2:keep");
            return false;
        });

        scenario.run(() -> {
            scenario.assertSizes(6, 28, 6);
            assertEquals(6, scenario.getPlayer2Hand().size());
            assertEquals(34, scenario.getPlayer2Library().size());
            assertEquals(p1Exiled, scenario.getExile());
            assertEquals(p1Bottom, scenario.getNBottomOfLibrary(1));
            assertEquals(
                    Arrays.asList("p1:mulligan", "p2:mulligan", "p1:bottom", "p2:bottom", "p1:serumPowder", "p1:keep", "p2:keep"),
                    order
            );
        });
    }
}
