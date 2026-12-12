package org.mage.test.cards.single.zen;

import mage.constants.PhaseStep;
import mage.constants.Zone;
import mage.counters.CounterType;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestPlayerBase;

/**
 * @author JayDi85
 */
public class ArchmageAscensionTest extends CardTestPlayerBase {

    @Test
    public void test_SixQuestCounters_SearchInsteadOfDraw() {
        removeAllCardsFromHand(playerA);
        removeAllCardsFromLibrary(playerA);
        skipInitShuffling();

        // As long as this enchantment has six or more quest counters on it, if you would draw a card,
        // you may instead search your library for a card, put that card into your hand, then shuffle.
        addCard(Zone.BATTLEFIELD, playerA, "Archmage Ascension");
        addCounters(1, PhaseStep.UPKEEP, playerA, "Archmage Ascension", CounterType.QUEST, 6);
        // Draw a card.
        addCard(Zone.HAND, playerA, "Think Twice"); // {1}{U}
        addCard(Zone.BATTLEFIELD, playerA, "Island", 2);
        //
        // Library bottom -> top: Lightning Bolt, Grizzly Bears
        addCard(Zone.LIBRARY, playerA, "Lightning Bolt");
        addCard(Zone.LIBRARY, playerA, "Grizzly Bears");

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Think Twice");
        setChoice(playerA, true); // use Archmage Ascension
        addTarget(playerA, "Lightning Bolt");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertHandCount(playerA, "Lightning Bolt", 1);
        assertLibraryCount(playerA, "Grizzly Bears", 1);
    }

    @Test
    public void test_FiveQuestCounters_NormalDraw() {
        removeAllCardsFromHand(playerA);
        removeAllCardsFromLibrary(playerA);
        skipInitShuffling();

        // As long as this enchantment has six or more quest counters on it, if you would draw a card,
        // you may instead search your library for a card, put that card into your hand, then shuffle.
        addCard(Zone.BATTLEFIELD, playerA, "Archmage Ascension");
        addCounters(1, PhaseStep.UPKEEP, playerA, "Archmage Ascension", CounterType.QUEST, 5);
        // Draw a card.
        addCard(Zone.HAND, playerA, "Think Twice"); // {1}{U}
        addCard(Zone.BATTLEFIELD, playerA, "Island", 2);
        //
        // Library bottom -> top: Lightning Bolt, Grizzly Bears
        addCard(Zone.LIBRARY, playerA, "Lightning Bolt");
        addCard(Zone.LIBRARY, playerA, "Grizzly Bears");

        // With only 5 quest counters, Archmage Ascension does not apply (no dialog)
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Think Twice");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertHandCount(playerA, "Grizzly Bears", 1);
        assertLibraryCount(playerA, "Lightning Bolt", 1);
    }

    @Test
    public void test_TwoArchmageAscensions_ApplyFirst_SecondDoesNotPrompt() {
        // Archmage Ascension ruling:
        // If two or more replacement effects would apply to a card-drawing event, the player who’s drawing the card
        // chooses what order to apply them. It’s possible that after applying one of them, the others will no longer
        // be applicable because the player would no longer draw a card. For example, if you control more than one
        // Archmage Ascension with six quest counters on it and you would draw a card, each Archmage Ascension’s
        // replacement effect could apply. Once you use one, the rest are no longer applicable.
        // (2009-10-01)
        removeAllCardsFromHand(playerA);
        removeAllCardsFromLibrary(playerA);
        skipInitShuffling();

        // As long as this enchantment has six or more quest counters on it, if you would draw a card,
        // you may instead search your library for a card, put that card into your hand, then shuffle.
        addCard(Zone.BATTLEFIELD, playerA, "Archmage Ascension");
        // As long as this enchantment has six or more quest counters on it, if you would draw a card,
        // you may instead search your library for a card, put that card into your hand, then shuffle.
        addCard(Zone.HAND, playerA, "Archmage Ascension"); // {2}{U}
        addCard(Zone.BATTLEFIELD, playerA, "Island", 3); // pays second Archmage Ascension {2}{U}
        // Draw a card.
        addCard(Zone.HAND, playerA, "Think Twice"); // {1}{U}
        addCard(Zone.BATTLEFIELD, playerA, "Island", 2); // pays Think Twice {1}{U}
        //
        // Library bottom -> top: Lightning Bolt, Grizzly Bears
        addCard(Zone.LIBRARY, playerA, "Lightning Bolt");
        addCard(Zone.LIBRARY, playerA, "Grizzly Bears");

        addCounters(1, PhaseStep.UPKEEP, playerA, "Archmage Ascension", CounterType.QUEST, 6);
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Archmage Ascension");
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);
        runCode("put 6 quest counters on second Archmage Ascension", 1, PhaseStep.PRECOMBAT_MAIN, playerA,
                (info, player, game) -> game.getBattlefield().getAllActivePermanents().stream()
                        .filter(p -> p.getName().equals("Archmage Ascension") && p.getCounters(game).getCount(CounterType.QUEST) == 0)
                        .forEach(p -> p.addCounters(CounterType.QUEST.createInstance(6), player.getId(), null, game)));

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Think Twice");
        // Choose which Archmage Ascension applies first, then accept it -> second one never prompts
        setChoice(playerA, "Archmage Ascension"); // replacement effect order
        setChoice(playerA, true); // use first Archmage Ascension
        addTarget(playerA, "Lightning Bolt");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertHandCount(playerA, "Lightning Bolt", 1);
        assertLibraryCount(playerA, "Grizzly Bears", 1);
    }
}
