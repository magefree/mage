package org.mage.test.cards.enchantments;

import mage.constants.PhaseStep;
import mage.constants.Zone;
import mage.counters.CounterType;
import org.junit.Test;
import org.mage.test.player.TestPlayer;
import org.mage.test.serverside.base.CardTestPlayerBase;

/**
 * Tests Saga lore counter placement rules on entering the battlefield and at the beginning of
 * precombat main phase (turn-based action vs replacement effects).
 * <p>
 * 505.4
 * Second, if the active player controls one or more Saga enchantments and it's the active
 * player's precombat main phase, the active player puts a lore counter on each Saga they control
 * with one or more chapter abilities. (See rule 715, "Saga Cards.") This turn-based action
 * doesn't use the stack.
 * <p>
 * 614.16
 * Some replacement effects apply "if an effect would create one or more tokens" or "if an effect
 * would put one or more counters on a permanent." These replacement effects apply if the effect
 * of a resolving spell or ability creates a token or puts a counter on a permanent, and they also
 * apply if another replacement or prevention effect does so, even if the original event being
 * modified wasn't itself an effect.
 * <p>
 * 702.155a
 * Read ahead is a keyword found on some Saga cards. "Read ahead" means "Chapter abilities of this
 * Saga can't trigger the turn it entered the battlefield unless it has exactly the number of lore
 * counters on it specified in the chapter symbol of that ability." See rule 715, "Saga Cards."
 * <p>
 * 715.3a
 * Each Saga without read ahead has the intrinsic ability "This Saga enters with a lore counter on
 * it." This ability creates a replacement effect (see rule 614.1c).
 * <p>
 * 715.3b
 * Each Saga with read ahead has the intrinsic abilities "As this Saga enters, choose a number
 * between one and this Saga's final chapter number" and "This Saga enters with the chosen number
 * of lore counters on it." (See rule 702.155, "Read Ahead.") These abilities create replacement
 * effects (see rule 614.1c).
 * <p>
 * 715.3c
 * As a player's precombat main phase begins, that player puts a lore counter on each Saga they
 * control with one or more chapter abilities. This turn-based action doesn't use the stack.
 * <p>
 * 715.4
 * If the number of lore counters on a Saga permanent with one or more chapter abilities is
 * greater than or equal to its final chapter number, and it isn't the source of a chapter ability
 * that has triggered but not yet left the stack, that Saga's controller sacrifices it. This
 * state-based action doesn't use the stack.
 *
 * @author JayDi85
 */
public class SagaLoreCountersTest extends CardTestPlayerBase {

    @Test
    public void test_PrecombatMainLoreCounter_NotDoubledByDoublingSeason_SummonKnightsOfRound() {
        // Doubling Season ruling:
        // Doubling Season affects permanents that enter with counters.
        // (2024-11-08)

        // If an effect would create one or more tokens under your control, it creates twice that many of those tokens instead.
        // If an effect would put one or more counters on a permanent you control, it puts twice that many of those counters on that permanent instead.
        addCard(Zone.BATTLEFIELD, playerA, "Doubling Season");
        //
        // (As this Saga enters and after your draw step, add a lore counter. Sacrifice after V.)
        // I, II, III, IV -- Create three 2/2 white Knight creature tokens.
        addCard(Zone.HAND, playerA, "Summon: Knights of Round"); // {6}{W}{W}
        addCard(Zone.BATTLEFIELD, playerA, "Plains", 8);

        // Turn 1 ETB: enters with 1 * 2 = 2 lore counters (intrinsic replacement effect doubled by Doubling Season)
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Summon: Knights of Round");
        setChoice(playerA, "I, II, III, IV - Create"); // order chapter I and II triggers
        checkPermanentCounters("entered with 2 lore counters", 1, PhaseStep.BEGIN_COMBAT, playerA, "Summon: Knights of Round", CounterType.LORE, 1 * 2);
        checkPermanentCount("chapters I and II created doubled tokens", 1, PhaseStep.BEGIN_COMBAT, playerA, "Knight Token", 2 * 3 * 2);

        // Turn 3 precombat main: turn-based action adds 1 lore counter (not an effect, so not doubled) -> total 3
        setStrictChooseMode(true);
        setStopAt(3, PhaseStep.BEGIN_COMBAT);
        execute();

        assertPermanentCount(playerA, "Summon: Knights of Round", 1);
        assertCounterCount(playerA, "Summon: Knights of Round", CounterType.LORE, 2 + 1);
        assertPermanentCount(playerA, "Knight Token", 3 * 3 * 2);
    }

    @Test
    public void test_PrecombatMainLoreCounter_DoubledByVorinclex_SummonKnightsOfRound() {
        // If you would put one or more counters on a permanent or player, put twice that many of each of those kinds of counters on that permanent or player instead.
        addCard(Zone.BATTLEFIELD, playerA, "Vorinclex, Monstrous Raider");
        //
        // (As this Saga enters and after your draw step, add a lore counter. Sacrifice after V.)
        // I, II, III, IV -- Create three 2/2 white Knight creature tokens.
        addCard(Zone.HAND, playerA, "Summon: Knights of Round"); // {6}{W}{W}
        addCard(Zone.BATTLEFIELD, playerA, "Plains", 8);

        // Turn 1 ETB: enters with 1 * 2 = 2 lore counters
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Summon: Knights of Round");
        setChoice(playerA, "I, II, III, IV - Create"); // order chapter I and II triggers
        checkPermanentCounters("entered with 2 lore counters", 1, PhaseStep.BEGIN_COMBAT, playerA, "Summon: Knights of Round", CounterType.LORE, 1 * 2);

        // Turn 3 precombat main: Vorinclex applies to turn-based action too (+2 -> total 4, chapters III and IV trigger)
        setChoice(playerA, "III, IV - Create"); // order chapter III and IV triggers

        setStrictChooseMode(true);
        setStopAt(3, PhaseStep.BEGIN_COMBAT);
        execute();

        assertPermanentCount(playerA, "Summon: Knights of Round", 1);
        assertCounterCount(playerA, "Summon: Knights of Round", CounterType.LORE, 2 + 1 * 2);
        assertPermanentCount(playerA, "Knight Token", 4 * 3);
    }

    @Test
    public void test_PrecombatMainLoreCounter_DoublingSeasonAppliesAfterWindingConstrictor_SummonBahamut() {
        // (As this Saga enters and after your draw step, add a lore counter. Sacrifice after IV.)
        // I, II -- Destroy up to one target nonland permanent.
        // III -- Draw two cards.
        // IV -- Mega Flare -- This creature deals damage equal to the total mana value of other permanents you control to each opponent.
        addCard(Zone.HAND, playerA, "Summon: Bahamut"); // {9}
        addCard(Zone.BATTLEFIELD, playerA, "Plains", 9);
        //
        // If one or more counters would be put on an artifact or creature you control, that many plus one of each of those kinds of counters are put on that permanent instead.
        addCard(Zone.HAND, playerA, "Winding Constrictor"); // {B}{G}
        addCard(Zone.BATTLEFIELD, playerA, "Swamp", 1);
        addCard(Zone.BATTLEFIELD, playerA, "Forest", 1);
        //
        // If an effect would put one or more counters on a permanent you control, it puts twice that many of those counters on that permanent instead.
        addCard(Zone.HAND, playerA, "Doubling Season"); // {4}{G}
        addCard(Zone.BATTLEFIELD, playerA, "Forest", 5);

        // Turn 1 precombat main: Saga enters normally with 1 lore counter
        activateManaAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Add {W}", 9);
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Summon: Bahamut");
        addTarget(playerA, TestPlayer.TARGET_SKIP); // destroy 0 targets for chapter I
        checkPermanentCounters("entered with 1 lore counter", 1, PhaseStep.BEGIN_COMBAT, playerA, "Summon: Bahamut", CounterType.LORE, 1);

        // Turn 1 postcombat main: cast Winding Constrictor and Doubling Season
        activateManaAbility(1, PhaseStep.POSTCOMBAT_MAIN, playerA, "{T}: Add {B}", 1);
        activateManaAbility(1, PhaseStep.POSTCOMBAT_MAIN, playerA, "{T}: Add {G}", 1);
        castSpell(1, PhaseStep.POSTCOMBAT_MAIN, playerA, "Winding Constrictor", true);
        castSpell(1, PhaseStep.POSTCOMBAT_MAIN, playerA, "Doubling Season");

        // Turn 3 precombat main: turn-based action (1, non-effect) cannot be replaced by Doubling Season directly;
        // Winding Constrictor replaces it first (1 + 1 = 2, now an effect), then Doubling Season applies (2 * 2 = 4) -> total 5.
        // Chapters II, III, IV all trigger (no replacement order choice between Winding Constrictor and Doubling Season).
        setChoice(playerA, "II - Destroy"); // order chapter triggers (1st of 3)
        setChoice(playerA, "III - Draw"); // order chapter triggers (2nd of 3)
        addTarget(playerA, TestPlayer.TARGET_SKIP); // destroy 0 targets for chapter II

        setStrictChooseMode(true);
        setStopAt(3, PhaseStep.BEGIN_COMBAT);
        execute();

        // Sacrificed after chapter IV resolves (deals 2 + 5 = 7 damage for Winding Constrictor + Doubling Season)
        assertPermanentCount(playerA, "Summon: Bahamut", 0);
        assertGraveyardCount(playerA, "Summon: Bahamut", 1);
        assertLife(playerB, 20 - (2 + 5));
        assertHandCount(playerA, 1 + 2); // turn 3 draw + chapter III draw two cards
    }

    @Test
    public void test_PrecombatMainLoreCounter_HalvedByOpponentVorinclex_RiteOfBelzenlok() {
        // (As this Saga enters and after your draw step, add a lore counter. Sacrifice after III.)
        // I, II -- Create two 0/1 black Cleric creature tokens.
        addCard(Zone.HAND, playerA, "Rite of Belzenlok"); // {2}{B}{B}
        addCard(Zone.BATTLEFIELD, playerA, "Swamp", 4);
        //
        // If an opponent would put one or more counters on a permanent or player, they put half that many of each of those kinds of counters on that permanent or player instead, rounded down.
        addCard(Zone.HAND, playerB, "Vorinclex, Monstrous Raider"); // {4}{G}{G}
        addCard(Zone.BATTLEFIELD, playerB, "Forest", 6);

        // Turn 1: Rite of Belzenlok enters with 1 lore counter -> 2 Cleric tokens
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Rite of Belzenlok");
        checkPermanentCounters("entered with 1 lore counter", 1, PhaseStep.BEGIN_COMBAT, playerA, "Rite of Belzenlok", CounterType.LORE, 1);

        // Turn 2: opponent casts Vorinclex
        castSpell(2, PhaseStep.PRECOMBAT_MAIN, playerB, "Vorinclex, Monstrous Raider");

        // Turn 3 precombat main: turn-based action 1 is halved to 0 -> stays at 1 lore counter, no chapter II trigger
        setStrictChooseMode(true);
        setStopAt(3, PhaseStep.BEGIN_COMBAT);
        execute();

        assertPermanentCount(playerA, "Rite of Belzenlok", 1);
        assertCounterCount(playerA, "Rite of Belzenlok", CounterType.LORE, 1);
        assertPermanentCount(playerA, "Cleric Token", 2);
    }

    @Test
    public void test_ReadAheadEntersWithDoublingSeason_TriggersOnlyMatchingChapter_TheElderDragonWar() {
        // The Elder Dragon War ruling:
        // As a Saga with read ahead enters the battlefield, its controller chooses a number from one
        // to that Saga's greatest chapter number. The Saga enters the battlefield with the chosen
        // number of lore counters. Neither choosing the number nor putting the counters on the Saga
        // use the stack, and neither can be responded to.
        // (2022-09-09)

        // If an effect would create one or more tokens under your control, it creates twice that many of those tokens instead.
        // If an effect would put one or more counters on a permanent you control, it puts twice that many of those counters on that permanent instead.
        addCard(Zone.BATTLEFIELD, playerA, "Doubling Season");
        //
        // Read ahead
        // I -- This Saga deals 2 damage to each creature and each opponent.
        // II -- Discard any number of cards, then draw that many cards.
        // III -- Create a 4/4 red Dragon creature token with flying.
        addCard(Zone.HAND, playerA, "The Elder Dragon War"); // {2}{R}{R}
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 4);
        //
        addCard(Zone.HAND, playerA, "Grizzly Bears"); // card to discard to chapter II

        // Turn 1 ETB: choose 1 -> Doubling Season doubles to 2 lore counters; under Read Ahead (702.155a),
        // only chapter II triggers (not chapter I, so opponent stays at 20 life).
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "The Elder Dragon War");
        setChoice(playerA, "X=1"); // choose 1 lore counter for read ahead -> doubled to 2
        setChoice(playerA, "Grizzly Bears"); // discard Grizzly Bears to chapter II and draw a card
        checkPermanentCounters("entered with 2 lore counters", 1, PhaseStep.BEGIN_COMBAT, playerA, "The Elder Dragon War", CounterType.LORE, 1 * 2);
        checkGraveyardCount("chapter II discarded Grizzly Bears", 1, PhaseStep.BEGIN_COMBAT, playerA, "Grizzly Bears", 1);

        // Turn 3 precombat main: turn-based action adds 1 lore counter -> total 3 -> chapter III creates doubled Dragon tokens
        setStrictChooseMode(true);
        setStopAt(3, PhaseStep.BEGIN_COMBAT);
        execute();

        assertLife(playerB, 20); // chapter I was skipped
        assertGraveyardCount(playerA, "Grizzly Bears", 1);
        assertPermanentCount(playerA, "The Elder Dragon War", 0);
        assertGraveyardCount(playerA, "The Elder Dragon War", 1);
        assertPermanentCount(playerA, "Dragon Token", 1 * 2);
    }

    @Test
    public void test_ReadAheadEntersWithDoublingSeason_ExceedsFinalChapterSacrificesImmediately_TheElderDragonWar() {
        // If an effect would put one or more counters on a permanent you control, it puts twice that many of those counters on that permanent instead.
        addCard(Zone.BATTLEFIELD, playerA, "Doubling Season");
        //
        // Read ahead
        // I -- This Saga deals 2 damage to each creature and each opponent.
        // II -- Discard any number of cards, then draw that many cards.
        // III -- Create a 4/4 red Dragon creature token with flying.
        addCard(Zone.HAND, playerA, "The Elder Dragon War"); // {2}{R}{R}
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 4);

        // Choose 2 -> Doubling Season doubles to 4 lore counters; no chapter has number 4 (702.155a),
        // so zero chapters trigger and SBA (715.4) sacrifices the Saga immediately.
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "The Elder Dragon War");
        setChoice(playerA, "X=2"); // choose 2 lore counters for read ahead -> doubled to 4

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertLife(playerB, 20);
        assertPermanentCount(playerA, "Dragon Token", 0);
        assertPermanentCount(playerA, "The Elder Dragon War", 0);
        assertGraveyardCount(playerA, "The Elder Dragon War", 1);
    }
}
