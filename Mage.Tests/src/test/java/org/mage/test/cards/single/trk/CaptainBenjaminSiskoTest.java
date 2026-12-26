package org.mage.test.cards.single.trk;

import mage.constants.PhaseStep;
import mage.constants.Zone;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestPlayerBase;

/**
 * @author JayDi85
 */
public class CaptainBenjaminSiskoTest extends CardTestPlayerBase {

    @Test
    public void test_YourEndStep_CreatesOneOfficerTokenPerDilemma() {
        // Captain Benjamin Sisko ruling:
        // If a player chooses more than one mode for a spell or ability, that player still faced only
        // one dilemma.
        // (2026-10-07)

        // At the beginning of your end step, create a 1/1 red Officer creature token for each dilemma
        // you've faced this turn.
        addCard(Zone.BATTLEFIELD, playerA, "Captain Benjamin Sisko");
        // Choose one -- Permanents you control gain indestructible until end of turn.
        addCard(Zone.HAND, playerA, "Boros Charm"); // {R}{W}
        addCard(Zone.BATTLEFIELD, playerA, "Plateau", 2);
        // Choose two -- Tap all creatures your opponents control. / Draw a card.
        addCard(Zone.HAND, playerA, "Cryptic Command"); // {1}{U}{U}{U}
        addCard(Zone.BATTLEFIELD, playerA, "Island", 4);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Boros Charm");
        setModeChoice(playerA, "2"); // 1st dilemma
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Cryptic Command");
        setModeChoice(playerA, "3"); // tap opponents' creatures
        setModeChoice(playerA, "4"); // draw a card (2 modes = still 1 dilemma -> 2 total)

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.CLEANUP);
        execute();

        assertPermanentCount(playerA, "Officer Token", 1 + 1);
    }

    @Test
    public void test_YourEndStep_DilemmaBeforeEnters_CountsEarlierDilemma() {
        // At the beginning of your end step, create a 1/1 red Officer creature token for each dilemma
        // you've faced this turn.
        addCard(Zone.HAND, playerA, "Captain Benjamin Sisko"); // {1}{W}
        addCard(Zone.BATTLEFIELD, playerA, "Plains", 2);
        // Choose one -- Permanents you control gain indestructible until end of turn.
        addCard(Zone.HAND, playerA, "Boros Charm"); // {R}{W}
        addCard(Zone.BATTLEFIELD, playerA, "Plateau", 2);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Boros Charm");
        setModeChoice(playerA, "2"); // indestructible
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Captain Benjamin Sisko");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.CLEANUP);
        execute();

        assertPermanentCount(playerA, "Captain Benjamin Sisko", 1);
        assertPermanentCount(playerA, "Officer Token", 1);
    }

    @Test
    public void test_OpponentsEndStep_DoesNotTrigger() {
        // At the beginning of your end step, create a 1/1 red Officer creature token for each dilemma
        // you've faced this turn.
        addCard(Zone.BATTLEFIELD, playerA, "Captain Benjamin Sisko");
        // Choose one -- Permanents you control gain indestructible until end of turn.
        addCard(Zone.HAND, playerA, "Boros Charm"); // {R}{W}
        addCard(Zone.BATTLEFIELD, playerA, "Plateau", 2);

        castSpell(2, PhaseStep.PRECOMBAT_MAIN, playerA, "Boros Charm");
        setModeChoice(playerA, "2"); // indestructible

        setStrictChooseMode(true);
        setStopAt(2, PhaseStep.CLEANUP);
        execute();

        assertPermanentCount(playerA, "Officer Token", 0);
    }

    @Test
    public void test_DilemmaOnPreviousTurn_CreatesNoTokensNextTurn() {
        // At the beginning of your end step, create a 1/1 red Officer creature token for each dilemma
        // you've faced this turn.
        addCard(Zone.HAND, playerA, "Captain Benjamin Sisko"); // {1}{W}
        addCard(Zone.BATTLEFIELD, playerA, "Plains", 2);
        // Choose one -- Permanents you control gain indestructible until end of turn.
        addCard(Zone.HAND, playerA, "Boros Charm"); // {R}{W}
        addCard(Zone.BATTLEFIELD, playerA, "Plateau", 2);

        // Turn 1: face a dilemma while Sisko is in hand
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Boros Charm");
        setModeChoice(playerA, "2"); // indestructible
        // Turn 3: cast Sisko, no dilemma on turn 3
        castSpell(3, PhaseStep.PRECOMBAT_MAIN, playerA, "Captain Benjamin Sisko");

        setStrictChooseMode(true);
        setStopAt(3, PhaseStep.CLEANUP);
        execute();

        assertPermanentCount(playerA, "Captain Benjamin Sisko", 1);
        assertPermanentCount(playerA, "Officer Token", 0);
    }

    @Test
    public void test_OpponentDilemma_CreatesNoTokens() {
        // At the beginning of your end step, create a 1/1 red Officer creature token for each dilemma
        // you've faced this turn.
        addCard(Zone.BATTLEFIELD, playerA, "Captain Benjamin Sisko");
        // Choose one -- Permanents you control gain indestructible until end of turn.
        addCard(Zone.HAND, playerB, "Boros Charm"); // {R}{W}
        addCard(Zone.BATTLEFIELD, playerB, "Plateau", 2);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerB, "Boros Charm");
        setModeChoice(playerB, "2"); // indestructible

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.CLEANUP);
        execute();

        assertPermanentCount(playerA, "Officer Token", 0);
    }

    @Test
    public void test_ActivatedAbility_CastsMultipleSpellsWithManaValueUpToOfficers() {
        // Captain Benjamin Sisko ruling:
        // You choose whether to cast spells from among the exiled cards as Captain Sisko's last
        // ability resolves. You can't wait to cast them later in the turn. Timing restrictions based
        // on the cards' types are ignored.
        // (2026-10-07)

        // {2}{W}{U}{B}{R}{G}, {T}: Exile the top five cards of your library. You may cast any number of
        // spells with mana value less than or equal to the number of Officers you control from among
        // those cards without paying their mana costs.
        addCard(Zone.BATTLEFIELD, playerA, "Captain Benjamin Sisko"); // Officer #1
        addCard(Zone.BATTLEFIELD, playerA, "Tactical Officer"); // Officer #2
        addCard(Zone.BATTLEFIELD, playerB, "Tactical Officer"); // opponent's Officer (must not be counted)
        addCard(Zone.BATTLEFIELD, playerA, "Plains", 1);
        addCard(Zone.BATTLEFIELD, playerA, "Island", 1);
        addCard(Zone.BATTLEFIELD, playerA, "Swamp", 1);
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 1);
        addCard(Zone.BATTLEFIELD, playerA, "Forest", 3); // {G} + {2}
        // Library, last added on top:
        // #1 Grizzly Bears (MV 2 <= 2 -> castable on opponent's turn, ignores creature timing)
        // #2 Divination (MV 3 > 2 -> not castable, remains exiled)
        // #3 Plains (land -> not castable, remains exiled)
        // #4 Lightning Bolt (MV 1 <= 2 -> castable)
        // #5 Savannah Lions (MV 1 <= 2 -> 5th card, castable)
        // #6 Forest (6th card -> remains in library)
        removeAllCardsFromLibrary(playerA);
        addCard(Zone.LIBRARY, playerA, "Forest"); // 6th card
        addCard(Zone.LIBRARY, playerA, "Savannah Lions"); // 5th card, MV 1
        // Lightning Bolt deals 3 damage to any target.
        addCard(Zone.LIBRARY, playerA, "Lightning Bolt"); // 4th card, MV 1
        addCard(Zone.LIBRARY, playerA, "Plains"); // 3rd card, land
        addCard(Zone.LIBRARY, playerA, "Divination"); // 2nd card, MV 3
        addCard(Zone.LIBRARY, playerA, "Grizzly Bears"); // 1st card (top), MV 2
        skipInitShuffling();

        // Activate during opponent's turn to prove timing restrictions are ignored for creature spells
        activateAbility(2, PhaseStep.PRECOMBAT_MAIN, playerA, "{2}{W}{U}{B}{R}{G}");
        setChoice(playerA, "Grizzly Bears"); // choose first spell to cast from among exiled cards
        setChoice(playerA, true); // cast Grizzly Bears
        setChoice(playerA, "Lightning Bolt"); // choose second spell to cast
        setChoice(playerA, true); // cast Lightning Bolt
        addTarget(playerA, playerB); // target for Lightning Bolt
        setChoice(playerA, true); // last remaining castable card (Savannah Lions) auto-selected

        setStrictChooseMode(true);
        setStopAt(2, PhaseStep.END_TURN);
        execute();

        assertPermanentCount(playerA, "Grizzly Bears", 1);
        assertPermanentCount(playerA, "Savannah Lions", 1);
        assertGraveyardCount(playerA, "Lightning Bolt", 1);
        assertLife(playerB, 20 - 3);
        assertExileCount(playerA, "Divination", 1); // MV 3 > 2 Officers
        assertExileCount(playerA, "Plains", 1); // land cannot be cast
        assertLibraryCount(playerA, "Forest", 1); // 6th card untouched
    }

    @Test
    public void test_ActivatedAbility_XSpellCastsWithXEqualZero() {
        // Captain Benjamin Sisko ruling:
        // If a spell you cast has {X} in its mana cost, you must choose 0 as the value of X when
        // casting it without paying its mana cost.
        // (2026-10-07)

        // {2}{W}{U}{B}{R}{G}, {T}: Exile the top five cards of your library. You may cast any number of
        // spells with mana value less than or equal to the number of Officers you control from among
        // those cards without paying their mana costs.
        addCard(Zone.BATTLEFIELD, playerA, "Captain Benjamin Sisko"); // 1 Officer
        addCard(Zone.BATTLEFIELD, playerA, "Plains", 1);
        addCard(Zone.BATTLEFIELD, playerA, "Island", 1);
        addCard(Zone.BATTLEFIELD, playerA, "Swamp", 1);
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 1);
        addCard(Zone.BATTLEFIELD, playerA, "Forest", 3);
        removeAllCardsFromLibrary(playerA);
        addCard(Zone.LIBRARY, playerA, "Plains", 4);
        // Blaze deals X damage to any target.
        addCard(Zone.LIBRARY, playerA, "Blaze"); // {X}{R}, MV 1 <= 1 Officer
        skipInitShuffling();

        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{2}{W}{U}{B}{R}{G}");
        setChoice(playerA, true); // cast Blaze (X forced to 0)
        addTarget(playerA, playerB);

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertGraveyardCount(playerA, "Blaze", 1);
        assertExileCount(playerA, "Plains", 4);
        assertLife(playerB, 20); // X = 0 -> 0 damage
    }

    @Test
    public void test_ActivatedAbility_DeclinesCast_CardsRemainExiled() {
        // {2}{W}{U}{B}{R}{G}, {T}: Exile the top five cards of your library. You may cast any number of
        // spells with mana value less than or equal to the number of Officers you control from among
        // those cards without paying their mana costs.
        addCard(Zone.BATTLEFIELD, playerA, "Captain Benjamin Sisko"); // 1 Officer
        addCard(Zone.BATTLEFIELD, playerA, "Plains", 1);
        addCard(Zone.BATTLEFIELD, playerA, "Island", 1);
        addCard(Zone.BATTLEFIELD, playerA, "Swamp", 1);
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 1);
        addCard(Zone.BATTLEFIELD, playerA, "Forest", 3);
        removeAllCardsFromLibrary(playerA);
        addCard(Zone.LIBRARY, playerA, "Plains", 4);
        addCard(Zone.LIBRARY, playerA, "Savannah Lions"); // MV 1 <= 1 Officer
        skipInitShuffling();

        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{2}{W}{U}{B}{R}{G}");
        setChoice(playerA, false); // decline to cast Savannah Lions
        setChoice(playerA, false); // stop casting additional spells

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertExileCount(playerA, "Savannah Lions", 1);
        assertExileCount(playerA, "Plains", 4);
        assertPermanentCount(playerA, "Savannah Lions", 0);
    }
}
