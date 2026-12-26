package org.mage.test.cards.single.trk;

import mage.constants.PhaseStep;
import mage.constants.Zone;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestPlayerBase;

/**
 * @author JayDi85
 */
public class TheCaretakerTest extends CardTestPlayerBase {

    @Test
    public void test_YourEndStep_ExilesLandsAndCastsSorceryForFree() {
        // The Caretaker ruling:
        // You choose whether to cast the nonland card as The Caretaker's last ability resolves. You
        // can't wait to cast it later in the turn. Timing restrictions based on the card's types are
        // ignored.
        // (2026-10-07)

        // At the beginning of each end step, if you faced a dilemma this turn, target opponent exiles
        // cards from the top of their library until they exile a nonland card. You may cast that card
        // without paying its mana cost.
        addCard(Zone.BATTLEFIELD, playerA, "The Caretaker");
        // Choose one -- Permanents you control gain indestructible until end of turn.
        addCard(Zone.HAND, playerA, "Boros Charm"); // {R}{W}
        addCard(Zone.BATTLEFIELD, playerA, "Plateau", 2);
        // Library, last added on top: Island, Swamp, Divination (sorcery), Forest
        removeAllCardsFromLibrary(playerB);
        addCard(Zone.LIBRARY, playerB, "Forest"); // stays in library after nonland found
        // Draw two cards. (sorcery)
        addCard(Zone.LIBRARY, playerB, "Divination");
        addCard(Zone.LIBRARY, playerB, "Swamp");
        addCard(Zone.LIBRARY, playerB, "Island");
        skipInitShuffling();

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Boros Charm");
        setModeChoice(playerA, "2"); // indestructible
        addTarget(playerA, playerB); // target opponent for The Caretaker trigger
        setChoice(playerA, true); // cast Divination without paying its mana cost during end step

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.CLEANUP);
        execute();

        assertExileCount(playerB, "Island", 1);
        assertExileCount(playerB, "Swamp", 1);
        assertLibraryCount(playerB, "Forest", 1);
        assertGraveyardCount(playerB, "Divination", 1);
        assertHandCount(playerA, 2); // drew two cards from opponent's Divination
    }

    @Test
    public void test_OpponentsEndStep_TriggersWhenYouFacedDilemma() {
        // At the beginning of each end step, if you faced a dilemma this turn, target opponent exiles
        // cards from the top of their library until they exile a nonland card. You may cast that card
        // without paying its mana cost.
        addCard(Zone.BATTLEFIELD, playerA, "The Caretaker");
        // Choose one -- Permanents you control gain indestructible until end of turn.
        addCard(Zone.HAND, playerA, "Boros Charm"); // {R}{W}
        addCard(Zone.BATTLEFIELD, playerA, "Plateau", 2);
        // Library, last added on top: Mountain (turn 2 draw), Plains, Grizzly Bears
        removeAllCardsFromLibrary(playerB);
        addCard(Zone.LIBRARY, playerB, "Grizzly Bears");
        addCard(Zone.LIBRARY, playerB, "Plains");
        addCard(Zone.LIBRARY, playerB, "Mountain"); // drawn on turn 2 draw step
        skipInitShuffling();

        castSpell(2, PhaseStep.PRECOMBAT_MAIN, playerA, "Boros Charm");
        setModeChoice(playerA, "2"); // indestructible
        addTarget(playerA, playerB);
        setChoice(playerA, true); // cast Grizzly Bears during opponent's end step

        setStrictChooseMode(true);
        setStopAt(2, PhaseStep.CLEANUP);
        execute();

        assertExileCount(playerB, "Plains", 1);
        assertPermanentCount(playerA, "Grizzly Bears", 1);
    }

    @Test
    public void test_DilemmaBeforeEnters_TriggersAtEndStep() {
        // At the beginning of each end step, if you faced a dilemma this turn, target opponent exiles
        // cards from the top of their library until they exile a nonland card. You may cast that card
        // without paying its mana cost.
        addCard(Zone.HAND, playerA, "The Caretaker"); // {5}{U}
        addCard(Zone.BATTLEFIELD, playerA, "Island", 6);
        // Choose one -- Permanents you control gain indestructible until end of turn.
        addCard(Zone.HAND, playerA, "Boros Charm"); // {R}{W}
        addCard(Zone.BATTLEFIELD, playerA, "Plateau", 2);
        removeAllCardsFromLibrary(playerB);
        addCard(Zone.LIBRARY, playerB, "Grizzly Bears");
        skipInitShuffling();

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Boros Charm");
        setModeChoice(playerA, "2"); // indestructible
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "The Caretaker");
        addTarget(playerA, playerB);
        setChoice(playerA, true); // cast Grizzly Bears

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.CLEANUP);
        execute();

        assertPermanentCount(playerA, "The Caretaker", 1);
        assertPermanentCount(playerA, "Grizzly Bears", 1);
    }

    @Test
    public void test_DeclinesCast_NonlandRemainsExiled() {
        // At the beginning of each end step, if you faced a dilemma this turn, target opponent exiles
        // cards from the top of their library until they exile a nonland card. You may cast that card
        // without paying its mana cost.
        addCard(Zone.BATTLEFIELD, playerA, "The Caretaker");
        // Choose one -- Permanents you control gain indestructible until end of turn.
        addCard(Zone.HAND, playerA, "Boros Charm"); // {R}{W}
        addCard(Zone.BATTLEFIELD, playerA, "Plateau", 2);
        removeAllCardsFromLibrary(playerB);
        addCard(Zone.LIBRARY, playerB, "Grizzly Bears");
        addCard(Zone.LIBRARY, playerB, "Island");
        skipInitShuffling();

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Boros Charm");
        setModeChoice(playerA, "2"); // indestructible
        addTarget(playerA, playerB);
        setChoice(playerA, false); // decline to cast Grizzly Bears

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.CLEANUP);
        execute();

        assertExileCount(playerB, "Island", 1);
        assertExileCount(playerB, "Grizzly Bears", 1);
        assertPermanentCount(playerA, "Grizzly Bears", 0);
    }

    @Test
    public void test_XSpell_CastsWithXEqualZero() {
        // The Caretaker ruling:
        // If a spell you cast has {X} in its mana cost, you must choose 0 as the value of X when
        // casting it without paying its mana cost.
        // (2026-10-07)

        // At the beginning of each end step, if you faced a dilemma this turn, target opponent exiles
        // cards from the top of their library until they exile a nonland card. You may cast that card
        // without paying its mana cost.
        addCard(Zone.BATTLEFIELD, playerA, "The Caretaker");
        // Choose one -- Permanents you control gain indestructible until end of turn.
        addCard(Zone.HAND, playerA, "Boros Charm"); // {R}{W}
        addCard(Zone.BATTLEFIELD, playerA, "Plateau", 2);
        // Blaze deals X damage to any target.
        removeAllCardsFromLibrary(playerB);
        addCard(Zone.LIBRARY, playerB, "Blaze"); // {X}{R}
        skipInitShuffling();

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Boros Charm");
        setModeChoice(playerA, "2"); // indestructible
        addTarget(playerA, playerB); // target opponent for The Caretaker trigger
        setChoice(playerA, true); // cast Blaze without paying its mana cost (X forced to 0)
        addTarget(playerA, playerB); // target for Blaze

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.CLEANUP);
        execute();

        assertGraveyardCount(playerB, "Blaze", 1);
        assertLife(playerB, 20); // X = 0 -> 0 damage
    }

    @Test
    public void test_DilemmaFacedDuringEndStep_DoesNotTrigger() {
        // The Caretaker ruling:
        // The Caretaker's last ability will check as your end step starts to see if you faced a
        // dilemma this turn. If you didn't, the ability won't trigger at all. Casting a modal spell or
        // activating a modal ability during your end step won't cause the ability to trigger.
        // (2026-10-07)

        // At the beginning of each end step, if you faced a dilemma this turn, target opponent exiles
        // cards from the top of their library until they exile a nonland card. You may cast that card
        // without paying its mana cost.
        addCard(Zone.BATTLEFIELD, playerA, "The Caretaker");
        // Choose one -- Permanents you control gain indestructible until end of turn.
        addCard(Zone.HAND, playerA, "Boros Charm"); // {R}{W}
        addCard(Zone.BATTLEFIELD, playerA, "Plateau", 2);
        removeAllCardsFromLibrary(playerB);
        addCard(Zone.LIBRARY, playerB, "Grizzly Bears");
        skipInitShuffling();

        // Cast modal spell during end step (too late for the intervening-if trigger)
        castSpell(1, PhaseStep.END_TURN, playerA, "Boros Charm");
        setModeChoice(playerA, "2"); // indestructible

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.CLEANUP);
        execute();

        assertLibraryCount(playerB, "Grizzly Bears", 1);
        assertExileCount(playerB, 0);
    }

    @Test
    public void test_DilemmaOnPreviousTurn_DoesNotTriggerNextTurn() {
        // At the beginning of each end step, if you faced a dilemma this turn, target opponent exiles
        // cards from the top of their library until they exile a nonland card. You may cast that card
        // without paying its mana cost.
        addCard(Zone.HAND, playerA, "The Caretaker"); // {5}{U}
        addCard(Zone.BATTLEFIELD, playerA, "Island", 6);
        // Choose one -- Permanents you control gain indestructible until end of turn.
        addCard(Zone.HAND, playerA, "Boros Charm"); // {R}{W}
        addCard(Zone.BATTLEFIELD, playerA, "Plateau", 2);
        removeAllCardsFromLibrary(playerB);
        addCard(Zone.LIBRARY, playerB, "Grizzly Bears");
        addCard(Zone.LIBRARY, playerB, "Mountain"); // drawn on turn 2 draw step
        skipInitShuffling();

        // Turn 1: face a dilemma while The Caretaker is still in hand
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Boros Charm");
        setModeChoice(playerA, "2"); // indestructible
        // Turn 3: cast The Caretaker, no dilemma on turn 3
        castSpell(3, PhaseStep.PRECOMBAT_MAIN, playerA, "The Caretaker");

        setStrictChooseMode(true);
        setStopAt(3, PhaseStep.CLEANUP);
        execute();

        assertPermanentCount(playerA, "The Caretaker", 1);
        assertLibraryCount(playerB, "Grizzly Bears", 1);
        assertExileCount(playerB, 0);
    }

    @Test
    public void test_OpponentDilemma_DoesNotTrigger() {
        // At the beginning of each end step, if you faced a dilemma this turn, target opponent exiles
        // cards from the top of their library until they exile a nonland card. You may cast that card
        // without paying its mana cost.
        addCard(Zone.BATTLEFIELD, playerA, "The Caretaker");
        // Choose one -- Permanents you control gain indestructible until end of turn.
        addCard(Zone.HAND, playerB, "Boros Charm"); // {R}{W}
        addCard(Zone.BATTLEFIELD, playerB, "Plateau", 2);
        removeAllCardsFromLibrary(playerB);
        addCard(Zone.LIBRARY, playerB, "Grizzly Bears");
        addCard(Zone.LIBRARY, playerB, "Mountain"); // drawn on turn 2 draw step
        skipInitShuffling();

        castSpell(2, PhaseStep.PRECOMBAT_MAIN, playerB, "Boros Charm");
        setModeChoice(playerB, "2"); // indestructible

        setStrictChooseMode(true);
        setStopAt(2, PhaseStep.CLEANUP);
        execute();

        assertLibraryCount(playerB, "Grizzly Bears", 1);
        assertExileCount(playerB, 0);
    }

    @Test
    public void test_OnlyLandsInLibrary_ExilesAllLands() {
        // At the beginning of each end step, if you faced a dilemma this turn, target opponent exiles
        // cards from the top of their library until they exile a nonland card. You may cast that card
        // without paying its mana cost.
        addCard(Zone.BATTLEFIELD, playerA, "The Caretaker");
        // Choose one -- Permanents you control gain indestructible until end of turn.
        addCard(Zone.HAND, playerA, "Boros Charm"); // {R}{W}
        addCard(Zone.BATTLEFIELD, playerA, "Plateau", 2);
        removeAllCardsFromLibrary(playerB);
        addCard(Zone.LIBRARY, playerB, "Island", 2);
        skipInitShuffling();

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Boros Charm");
        setModeChoice(playerA, "2"); // indestructible
        addTarget(playerA, playerB);

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.CLEANUP);
        execute();

        assertLibraryCount(playerB, 0);
        assertExileCount(playerB, "Island", 2);
    }
}
