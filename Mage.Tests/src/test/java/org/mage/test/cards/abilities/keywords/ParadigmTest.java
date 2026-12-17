package org.mage.test.cards.abilities.keywords;

import mage.Mana;
import mage.abilities.mana.SimpleManaAbility;
import mage.cards.Card;
import mage.constants.EmptyNames;
import mage.constants.PhaseStep;
import mage.constants.Zone;
import mage.counters.CounterType;
import org.junit.Assert;
import org.junit.Test;
import org.mage.test.player.TestPlayer;
import org.mage.test.rollback.CanceledCost;
import org.mage.test.serverside.base.CardTestPlayerBase;

import java.util.List;

/**
 * 702.192
 * Paradigm
 * <p>
 * 702.192a
 * Paradigm represents two spell abilities, one of which creates a delayed triggered ability.
 * Paradigm means "If this is the first time a spell you control with this spell's name has
 * resolved this game, at the beginning of each of your precombat main phases for the rest of the
 * game, create a copy of this object in exile. You may cast the copy without paying its mana
 * cost" and "Exile this spell." See rule 707.10.
 * <p>
 * 707.10a
 * If a copy of a spell is in a zone other than the stack, it ceases to exist. If a copy of a card
 * is in any zone other than the stack or the battlefield, it ceases to exist. These are
 * state-based actions. See rule 704.
 * <p>
 * 704.5e
 * If a copy of a spell is in a zone other than the stack, it ceases to exist. If a copy of a card
 * is in any zone other than the stack or the battlefield, it ceases to exist.
 *
 * @author JayDi85
 */
public class ParadigmTest extends CardTestPlayerBase {

    @Test
    public void test_Resolve_ExilesSpellAndCastsFreeCopyEachFirstMainPhase() {
        // Target player draws two cards and loses 2 life. Paradigm
        addCard(Zone.HAND, playerA, "Decorum Dissertation"); // {3}{B}{B}
        addCard(Zone.BATTLEFIELD, playerA, "Swamp", 5);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Decorum Dissertation", playerB);

        // Turn 2 is playerB's turn (no Paradigm trigger for playerA)
        // Turn 3: Paradigm triggers at start of playerA's first main phase
        setChoice(playerA, true); // cast copy of Decorum Dissertation without paying its mana cost
        addTarget(playerA, playerB); // target player for turn 3 copy

        // Turn 5: Paradigm triggers again on next precombat main phase
        setChoice(playerA, true); // cast copy of Decorum Dissertation without paying its mana cost
        addTarget(playerA, playerB); // target player for turn 5 copy

        setStrictChooseMode(true);
        setStopAt(5, PhaseStep.BEGIN_COMBAT);
        execute();

        assertExileCount(playerA, "Decorum Dissertation", 1); // original card only; copies cease to exist
        assertGraveyardCount(playerA, "Decorum Dissertation", 0);
        assertLife(playerB, 20 - 2 - 2 - 2);
        assertHandCount(playerB, 1 + 1 + 2 + 2 + 2); // turn 2 and 4 draws + three Decorum Dissertation resolutions
    }

    @Test
    public void test_DeclineCopy_CopyCeasesToExistAndTriggerContinuesNextTurn() {
        // Decorum Dissertation ruling:
        // Paradigm creates a delayed triggered ability that triggers at the beginning of each of
        // your first main phases for the rest of the game. When that ability resolves and the copy
        // is created, you can choose not to cast the copy. In that case, the copy will cease to
        // exist the next time state-based actions are checked. The delayed triggered ability will
        // still trigger again at the beginning of your first main phase on your next turn
        // regardless.
        // (2026-03-20)

        // Target player draws two cards and loses 2 life. Paradigm
        addCard(Zone.HAND, playerA, "Decorum Dissertation"); // {3}{B}{B}
        addCard(Zone.BATTLEFIELD, playerA, "Swamp", 5);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Decorum Dissertation", playerB);

        // Turn 3: decline casting the copy; uncast copy ceases to exist in exile
        setChoice(playerA, false); // decline casting copy on turn 3
        checkExileCount("declined copy ceases to exist in exile", 3, PhaseStep.BEGIN_COMBAT, playerA, "Decorum Dissertation", 1);

        // Turn 5: delayed trigger still fires and player casts the copy
        setChoice(playerA, true); // cast copy on turn 5
        addTarget(playerA, playerB); // target player for turn 5 copy

        setStrictChooseMode(true);
        setStopAt(5, PhaseStep.BEGIN_COMBAT);
        execute();

        assertExileCount(playerA, "Decorum Dissertation", 1);
        assertLife(playerB, 20 - 2 - 2);
    }

    @Test
    public void test_CounteredSpell_NotExiledAndNoTrigger() {
        // Target player draws two cards and loses 2 life. Paradigm
        addCard(Zone.HAND, playerA, "Decorum Dissertation"); // {3}{B}{B}
        addCard(Zone.BATTLEFIELD, playerA, "Swamp", 5);
        //
        // Counter target spell.
        addCard(Zone.HAND, playerB, "Counterspell"); // {U}{U}
        addCard(Zone.BATTLEFIELD, playerB, "Island", 2);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Decorum Dissertation", playerB);
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerB, "Counterspell", "Decorum Dissertation");

        // Turn 3: no Paradigm trigger because the spell never resolved
        setStrictChooseMode(true);
        setStopAt(3, PhaseStep.BEGIN_COMBAT);
        execute();

        assertGraveyardCount(playerA, "Decorum Dissertation", 1);
        assertExileCount(playerA, "Decorum Dissertation", 0);
        assertLife(playerB, 20);
    }

    @Test
    public void test_AllTargetsIllegal_FizzlesNoExileAndNoTrigger() {
        // Return target nonland permanent card from your graveyard to the battlefield. Paradigm
        addCard(Zone.HAND, playerA, "Restoration Seminar"); // {5}{W}{W}
        addCard(Zone.BATTLEFIELD, playerA, "Plains", 7);
        //
        addCard(Zone.GRAVEYARD, playerA, "Grizzly Bears"); // bear 2/2, target in graveyard
        // Exile target card from a graveyard. Draw a card.
        addCard(Zone.HAND, playerB, "Cremate"); // {B}
        addCard(Zone.BATTLEFIELD, playerB, "Swamp", 1);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Restoration Seminar", "Grizzly Bears");
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerB, "Cremate", "Grizzly Bears");

        // Turn 3: no Paradigm trigger because Restoration Seminar did not resolve
        setStrictChooseMode(true);
        setStopAt(3, PhaseStep.BEGIN_COMBAT);
        execute();

        assertGraveyardCount(playerA, "Restoration Seminar", 1);
        assertExileCount(playerA, "Restoration Seminar", 0);
        assertPermanentCount(playerA, "Grizzly Bears", 0);
    }

    @Test
    public void test_PartialFizzle_StillExilesAndCreatesParadigm() {
        // Target player creates a token that's a copy of target creature you control. Paradigm
        addCard(Zone.HAND, playerA, "Echocasting Symposium"); // {4}{U}{U}
        addCard(Zone.BATTLEFIELD, playerA, "Island", 6);
        //
        addCard(Zone.BATTLEFIELD, playerA, "Grizzly Bears"); // bear 2/2, initial target
        addCard(Zone.BATTLEFIELD, playerA, "Hill Giant"); // giant 3/3, surviving creature for turn 3 copy
        // Destroy target creature.
        addCard(Zone.HAND, playerB, "Murder"); // {1}{B}{B}
        addCard(Zone.BATTLEFIELD, playerB, "Swamp", 3);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Echocasting Symposium");
        addTarget(playerA, playerA); // target player to create token
        addTarget(playerA, "Grizzly Bears"); // target creature to copy
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerB, "Murder", "Grizzly Bears");

        // Turn 3: playerA remained a legal target so Echocasting Symposium resolved, exiled itself, and triggers Paradigm
        setChoice(playerA, true); // cast copy of Echocasting Symposium
        addTarget(playerA, playerA); // target player for turn 3 copy
        addTarget(playerA, "Hill Giant"); // target creature to copy

        setStrictChooseMode(true);
        setStopAt(3, PhaseStep.BEGIN_COMBAT);
        execute();

        assertExileCount(playerA, "Echocasting Symposium", 1);
        assertPermanentCount(playerA, "Grizzly Bears", 0);
        assertPermanentCount(playerA, "Hill Giant", 1 + 1); // original + token copy from turn 3 Paradigm
    }

    @Test
    public void test_SecondCopySameName_DoesNotCreateSecondTrigger() {
        // Target player draws two cards and loses 2 life. Paradigm
        addCard(Zone.HAND, playerA, "Decorum Dissertation", 2); // {3}{B}{B} each
        addCard(Zone.BATTLEFIELD, playerA, "Swamp", 10);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Decorum Dissertation", playerB);
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Decorum Dissertation", playerB);

        // Turn 3: only one Paradigm trigger fires (strict mode fails if a second trigger prompts)
        setChoice(playerA, true); // cast single copy of Decorum Dissertation
        addTarget(playerA, playerB); // target player for turn 3 copy

        setStrictChooseMode(true);
        setStopAt(3, PhaseStep.BEGIN_COMBAT);
        execute();

        assertExileCount(playerA, "Decorum Dissertation", 2);
        assertLife(playerB, 20 - 2 - 2 - 2);
    }

    @Test
    public void test_DifferentParadigmNames_EachCreatesOwnTrigger() {
        // Target player draws two cards and loses 2 life. Paradigm
        addCard(Zone.HAND, playerA, "Decorum Dissertation"); // {3}{B}{B}
        addCard(Zone.BATTLEFIELD, playerA, "Swamp", 5);
        //
        // Put two +1/+1 counters on each creature you control. Paradigm
        addCard(Zone.HAND, playerA, "Germination Practicum"); // {3}{G}{G}
        addCard(Zone.BATTLEFIELD, playerA, "Forest", 5);
        addCard(Zone.BATTLEFIELD, playerA, "Grizzly Bears"); // bear 2/2

        activateManaAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Add {B}", 5); // pay Decorum Dissertation by Swamps only
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Decorum Dissertation", playerB);
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);

        activateManaAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Add {G}", 5); // pay Germination Practicum by Forests only
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Germination Practicum");

        // Turn 3: both Paradigm delayed triggers fire; order them and cast both copies
        setChoice(playerA, "Decorum Dissertation"); // put Decorum Dissertation trigger on stack first (resolves second)
        setChoice(playerA, true); // cast copy of Germination Practicum (resolves first)
        setChoice(playerA, true); // cast copy of Decorum Dissertation (resolves second)
        addTarget(playerA, playerB); // target player for Decorum Dissertation copy

        setStrictChooseMode(true);
        setStopAt(3, PhaseStep.BEGIN_COMBAT);
        execute();

        assertExileCount(playerA, "Decorum Dissertation", 1);
        assertExileCount(playerA, "Germination Practicum", 1);
        assertLife(playerB, 20 - 2 - 2);
        assertPowerToughness(playerA, "Grizzly Bears", 2 + 2 + 2, 2 + 2 + 2);
    }

    @Test
    public void test_OriginalLeavesExileToGraveyard_StillCopiesInExileAndTriggersCastFromExile() {
        // Decorum Dissertation ruling:
        // Once a spell with paradigm has resolved, it doesn't matter what happens to the card in
        // exile. Even if the card leaves exile, the delayed triggered ability will still trigger
        // during each of your first main phases, and the copy will still be created.
        // (2026-03-20)

        // Target player draws two cards and loses 2 life. Paradigm
        addCard(Zone.HAND, playerA, "Decorum Dissertation"); // {3}{B}{B}
        addCard(Zone.BATTLEFIELD, playerA, "Swamp", 5);
        //
        // Put target face-up exiled card into its owner's graveyard.
        addCard(Zone.HAND, playerA, "Pull from Eternity"); // {W}
        addCard(Zone.BATTLEFIELD, playerA, "Plains", 1);
        // Whenever a player plays a land from exile or casts a spell from exile, you put a +1/+1 counter on target creature and create a Food token.
        addCard(Zone.BATTLEFIELD, playerA, "Rocco, Street Chef"); // 2/4

        activateManaAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Add {B}", 5); // pay Decorum Dissertation by Swamps only
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Decorum Dissertation", playerB);
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);

        activateManaAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Add {W}", 1); // pay Pull from Eternity
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Pull from Eternity", "Decorum Dissertation");

        // Turn 3: original is in graveyard, yet Paradigm still creates copy in exile and casts it from exile
        setChoice(playerA, true); // cast copy of Decorum Dissertation from exile
        addTarget(playerA, playerB); // target player for Decorum Dissertation copy
        addTarget(playerA, "Rocco, Street Chef"); // target creature for Rocco's cast-from-exile trigger

        setStrictChooseMode(true);
        setStopAt(3, PhaseStep.BEGIN_COMBAT);
        execute();

        assertGraveyardCount(playerA, "Decorum Dissertation", 1);
        assertExileCount(playerA, "Decorum Dissertation", 0);
        assertLife(playerB, 20 - 2 - 2);
        assertCounterCount(playerA, "Rocco, Street Chef", CounterType.P1P1, 1);
        assertPermanentCount(playerA, "Food Token", 1);
    }

    @Test
    public void test_OriginalManifestedOnBattlefield_StillCopiesInExile() {
        // Decorum Dissertation ruling:
        // Once a spell with paradigm has resolved, it doesn't matter what happens to the card in
        // exile. Even if the card leaves exile, the delayed triggered ability will still trigger
        // during each of your first main phases, and the copy will still be created.
        // (2026-03-20)

        // Target player draws two cards and loses 2 life. Paradigm
        addCard(Zone.HAND, playerA, "Decorum Dissertation"); // {3}{B}{B}
        addCard(Zone.BATTLEFIELD, playerA, "Swamp", 5);
        //
        // Put target face-up exiled card into its owner's graveyard.
        addCard(Zone.HAND, playerA, "Pull from Eternity"); // {W}
        addCard(Zone.BATTLEFIELD, playerA, "Plains", 1);
        // Put target card from your graveyard on top of your library.
        addCard(Zone.HAND, playerA, "Reclaim"); // {G}
        addCard(Zone.BATTLEFIELD, playerA, "Forest", 1);
        // Manifest the top card of your library.
        addCard(Zone.HAND, playerA, "Soul Summons"); // {1}{W}
        addCard(Zone.BATTLEFIELD, playerA, "Plains", 2);
        // Whenever a player plays a land from exile or casts a spell from exile, you put a +1/+1 counter on target creature and create a Food token.
        addCard(Zone.BATTLEFIELD, playerA, "Rocco, Street Chef"); // 2/4

        activateManaAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Add {B}", 5); // pay Decorum Dissertation
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Decorum Dissertation", playerB);
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);

        activateManaAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Add {W}", 1); // pay Pull from Eternity
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Pull from Eternity", "Decorum Dissertation");
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);

        activateManaAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Add {G}", 1); // pay Reclaim
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Reclaim", "Decorum Dissertation");
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);

        activateManaAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Add {W}", 2); // pay Soul Summons
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Soul Summons");

        // Turn 3: original Decorum Dissertation is manifested face-down on the battlefield;
        // Paradigm still creates the copy in exile and casts it from exile
        setChoice(playerA, true); // cast copy of Decorum Dissertation from exile
        addTarget(playerA, playerB); // target player for Decorum Dissertation copy
        addTarget(playerA, "Rocco, Street Chef"); // target creature for Rocco's cast-from-exile trigger

        setStrictChooseMode(true);
        setStopAt(3, PhaseStep.BEGIN_COMBAT);
        execute();

        assertPermanentCount(playerA, EmptyNames.FACE_DOWN_CREATURE.getTestCommand(), 1); // face-down manifested Decorum Dissertation
        assertExileCount(playerA, "Decorum Dissertation", 0);
        assertLife(playerB, 20 - 2 - 2);
        assertCounterCount(playerA, "Rocco, Street Chef", CounterType.P1P1, 1);
        assertPermanentCount(playerA, "Food Token", 1);
    }

    @Test
    public void test_CopiedSpellResolves_DoesNotTriggerExileCardEffects() {
        // Target player draws two cards and loses 2 life. Paradigm
        addCard(Zone.HAND, playerA, "Decorum Dissertation"); // {3}{B}{B}
        addCard(Zone.BATTLEFIELD, playerA, "Swamp", 5);
        //
        // At the beginning of your end step, if one or more cards were put into exile this turn, put a +1/+1 counter on Ennis.
        addCard(Zone.BATTLEFIELD, playerA, "Ennis, Debate Moderator"); // 1/1
        // Whenever one or more cards are put into exile during your turn, put a +1/+1 counter on this creature. This ability triggers only once each turn.
        addCard(Zone.BATTLEFIELD, playerA, "Stonebinder's Familiar"); // 1/1

        // Turn 1: real card is exiled, so both Stonebinder's Familiar and Ennis trigger
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Decorum Dissertation", playerB);
        checkPermanentCounters("Stonebinder triggered from real card exile on T1", 2, PhaseStep.PRECOMBAT_MAIN, playerA, "Stonebinder's Familiar", CounterType.P1P1, 1);
        checkPermanentCounters("Ennis triggered from real card exile on T1", 2, PhaseStep.PRECOMBAT_MAIN, playerA, "Ennis, Debate Moderator", CounterType.P1P1, 1);

        // Turn 3: Paradigm copy resolves; spell copies are not cards and do not trigger Stonebinder or Ennis
        setChoice(playerA, true); // cast copy of Decorum Dissertation
        addTarget(playerA, playerB); // target player for turn 3 copy

        setStrictChooseMode(true);
        setStopAt(4, PhaseStep.PRECOMBAT_MAIN);
        execute();

        assertExileCount(playerA, "Decorum Dissertation", 1);
        assertLife(playerB, 20 - 2 - 2);
        assertCounterCount(playerA, "Stonebinder's Familiar", CounterType.P1P1, 1);
        assertCounterCount(playerA, "Ennis, Debate Moderator", CounterType.P1P1, 1);
    }

    @Test
    public void test_CopiedSpellResolves_BellBorcaDoesNotNoteCopyManaValue() {
        skipInitShuffling();

        // Target player draws two cards and loses 2 life. Paradigm
        addCard(Zone.HAND, playerA, "Decorum Dissertation"); // {3}{B}{B}, MV 5
        addCard(Zone.BATTLEFIELD, playerA, "Swamp", 5);
        //
        // Note the mana value of each card as it's put into exile. Bell Borca's power is equal to the greatest number noted for it this turn.
        addCard(Zone.BATTLEFIELD, playerA, "Bell Borca, Spectral Sergeant"); // */5
        addCard(Zone.LIBRARY, playerA, "Plains", 5); // MV 0 cards for upkeep exile and draws

        // Turn 1: real Decorum Dissertation (MV 5) is exiled, so Bell Borca becomes 5/5
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Decorum Dissertation", playerB);
        checkPT("Bell Borca notes MV 5 on T1 real card exile", 1, PhaseStep.BEGIN_COMBAT, playerA, "Bell Borca, Spectral Sergeant", 5, 5);

        // Turn 3: Bell Borca exiles Plains (MV 0) on upkeep; Paradigm copy is not a card so Bell Borca stays 0/5
        setChoice(playerA, true); // cast copy of Decorum Dissertation
        addTarget(playerA, playerB); // target player for turn 3 copy

        setStrictChooseMode(true);
        setStopAt(3, PhaseStep.BEGIN_COMBAT);
        execute();

        assertLife(playerB, 20 - 2 - 2);
        assertPowerToughness(playerA, "Bell Borca, Spectral Sergeant", 0, 5);
    }

    @Test
    public void test_ReverberateCopy_GivesTriggerToCopyControllerWithoutExilingCopyCard() {
        // Target player draws two cards and loses 2 life. Paradigm
        addCard(Zone.HAND, playerA, "Decorum Dissertation"); // {3}{B}{B}
        addCard(Zone.BATTLEFIELD, playerA, "Swamp", 5);
        //
        // Whenever one or more cards are put into exile during your turn, put a +1/+1 counter on this creature. This ability triggers only once each turn.
        addCard(Zone.BATTLEFIELD, playerA, "Stonebinder's Familiar"); // 1/1
        // Copy target instant or sorcery spell. You may choose new targets for the copy.
        addCard(Zone.HAND, playerB, "Reverberate"); // {R}{R}
        addCard(Zone.BATTLEFIELD, playerB, "Mountain", 2);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Decorum Dissertation", playerB);
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerB, "Reverberate", "Decorum Dissertation");
        setChoice(playerB, true); // choose new targets for the copy
        addTarget(playerB, playerA); // target playerA with playerB's copy

        // Turn 2: playerB's Paradigm triggers from the resolved copy
        setChoice(playerB, true); // cast copy of Decorum Dissertation
        addTarget(playerB, playerA); // target playerA for turn 2 copy

        // Turn 3: playerA's Paradigm triggers from the resolved original
        setChoice(playerA, true); // cast copy of Decorum Dissertation
        addTarget(playerA, playerB); // target playerB for turn 3 copy

        setStrictChooseMode(true);
        setStopAt(3, PhaseStep.BEGIN_COMBAT);
        execute();

        assertExileCount(playerA, "Decorum Dissertation", 1); // original only
        assertExileCount(playerB, "Decorum Dissertation", 0);
        assertLife(playerA, 20 - 2 - 2); // turn 1 copy + turn 2 copy
        assertLife(playerB, 20 - 2 - 2); // turn 1 original + turn 3 copy
        assertCounterCount(playerA, "Stonebinder's Familiar", CounterType.P1P1, 1); // turn 1 original only
    }

    @Test
    public void test_Aethersnatch_GivesTriggerToNewControllerOnly() {
        // Target player draws two cards and loses 2 life. Paradigm
        addCard(Zone.HAND, playerA, "Decorum Dissertation"); // {3}{B}{B}
        addCard(Zone.BATTLEFIELD, playerA, "Swamp", 5);
        //
        // Gain control of target spell. You may choose new targets for it.
        addCard(Zone.HAND, playerB, "Aethersnatch"); // {4}{U}{U}
        addCard(Zone.BATTLEFIELD, playerB, "Island", 6);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Decorum Dissertation", playerB);
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerB, "Aethersnatch", "Decorum Dissertation");
        setChoice(playerB, true); // choose new targets
        addTarget(playerB, playerA); // redirect Decorum Dissertation to playerA

        // Turn 2: playerB resolved the spell, so playerB gets the Paradigm trigger
        setChoice(playerB, true); // cast copy of Decorum Dissertation
        addTarget(playerB, playerA); // target playerA for turn 2 copy

        // Turn 3: playerA never resolved a spell with this name, so no Paradigm trigger for playerA
        setStrictChooseMode(true);
        setStopAt(3, PhaseStep.BEGIN_COMBAT);
        execute();

        assertExileCount(playerA, "Decorum Dissertation", 1); // exiled in owner's exile
        assertLife(playerA, 20 - 2 - 2);
        assertLife(playerB, 20);
    }

    @Test
    public void test_AdditionalMainPhase_DoesNotTriggerAgain() {
        // Target player draws two cards and loses 2 life. Paradigm
        addCard(Zone.HAND, playerA, "Decorum Dissertation"); // {3}{B}{B}
        addCard(Zone.BATTLEFIELD, playerA, "Swamp", 5);
        //
        // Untap all creatures that attacked this turn. After this main phase, there is an additional combat phase followed by an additional main phase.
        addCard(Zone.HAND, playerA, "Relentless Assault"); // {2}{R}{R}
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 4);

        activateManaAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Add {B}", 5); // pay Decorum Dissertation by Swamps only
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Decorum Dissertation", playerB);

        // Turn 3: Paradigm triggers once on precombat main phase
        setChoice(playerA, true); // cast copy of Decorum Dissertation
        addTarget(playerA, playerB); // target player for turn 3 copy

        // Additional main phase created by Relentless Assault must not trigger Paradigm again
        activateManaAbility(3, PhaseStep.POSTCOMBAT_MAIN, playerA, "{T}: Add {R}", 4); // pay Relentless Assault by Mountains only
        castSpell(3, PhaseStep.POSTCOMBAT_MAIN, playerA, "Relentless Assault");

        setStrictChooseMode(true);
        setStopAt(3, PhaseStep.END_TURN);
        execute();

        assertLife(playerB, 20 - 2 - 2); // turn 1 original + turn 3 precombat main only
    }

    @Test
    public void test_CounterDelayedTrigger_StifleStillTriggersNextTurn() {
        // Target player draws two cards and loses 2 life. Paradigm
        addCard(Zone.HAND, playerA, "Decorum Dissertation"); // {3}{B}{B}
        addCard(Zone.BATTLEFIELD, playerA, "Swamp", 5);
        //
        // Counter target activated or triggered ability.
        addCard(Zone.HAND, playerB, "Stifle"); // {U}
        addCard(Zone.BATTLEFIELD, playerB, "Island", 1);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Decorum Dissertation", playerB);

        // Turn 3: playerB counters the Paradigm delayed trigger with Stifle
        castSpell(3, PhaseStep.PRECOMBAT_MAIN, playerB, "Stifle", "stack ability (Paradigm");

        // Turn 5: delayed trigger still fires on the next precombat main phase
        setChoice(playerA, true); // cast copy of Decorum Dissertation on turn 5
        addTarget(playerA, playerB); // target player for turn 5 copy

        setStrictChooseMode(true);
        setStopAt(5, PhaseStep.BEGIN_COMBAT);
        execute();

        assertLife(playerB, 20 - 2 - 2); // turn 1 original + turn 5 copy (turn 3 countered)
    }

    @Test
    public void test_CopyDelayedTrigger_StrionicResonatorCastsTwoCopies() {
        // Target player draws two cards and loses 2 life. Paradigm
        addCard(Zone.HAND, playerA, "Decorum Dissertation"); // {3}{B}{B}
        addCard(Zone.BATTLEFIELD, playerA, "Swamp", 5);
        //
        // {2}, {T}: Copy target triggered ability you control.
        addCard(Zone.BATTLEFIELD, playerA, "Strionic Resonator");
        addCard(Zone.BATTLEFIELD, playerA, "Wastes", 2);

        activateManaAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Add {B}", 5); // pay Decorum Dissertation by Swamps only
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Decorum Dissertation", playerB);

        // Turn 3: copy the Paradigm delayed trigger with Strionic Resonator to cast two copies
        activateManaAbility(3, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Add {C}", 2); // pay Strionic Resonator by Wastes only
        activateAbility(3, PhaseStep.PRECOMBAT_MAIN, playerA, "{2}, {T}: Copy target triggered ability", "stack ability (Paradigm");
        setChoice(playerA, true); // cast copy from Strionic Resonator's copied trigger
        addTarget(playerA, playerB); // target player for copied trigger
        setChoice(playerA, true); // cast copy from original Paradigm trigger
        addTarget(playerA, playerB); // target player for original trigger

        setStrictChooseMode(true);
        setStopAt(3, PhaseStep.BEGIN_COMBAT);
        execute();

        assertLife(playerB, 20 - 2 - 2 - 2); // turn 1 original + two copies on turn 3
    }

    @Test
    public void test_CostIncrease_ThaliaStillAppliesToFreeCopy() {
        // Target player draws two cards and loses 2 life. Paradigm
        addCard(Zone.HAND, playerA, "Decorum Dissertation"); // {3}{B}{B}
        addCard(Zone.BATTLEFIELD, playerA, "Swamp", 5);
        //
        // Noncreature spells cost {1} more to cast.
        addCard(Zone.HAND, playerB, "Thalia, Guardian of Thraben"); // {1}{W}, 2/1
        addCard(Zone.BATTLEFIELD, playerB, "Plains", 2);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Decorum Dissertation", playerB);

        castSpell(2, PhaseStep.PRECOMBAT_MAIN, playerB, "Thalia, Guardian of Thraben");

        // Turn 3: tap all Swamps during upkeep (mana empties before main phase) -> 0 mana available,
        // so trying to cast the Paradigm copy fails to pay Thalia's {1} tax and the copy ceases to exist
        activateManaAbility(3, PhaseStep.UPKEEP, playerA, "{T}: Add {B}", 5); // empty mana before main phase
        setChoice(playerA, true); // attempt to cast copy with 0 mana
        addTarget(playerA, playerB); // target chosen before mana payment fails and rolls back
        checkLife("Thalia {1} tax prevented T3 copy with 0 mana", 3, PhaseStep.BEGIN_COMBAT, playerB, 20 - 2);
        checkExileCount("uncast copy ceases to exist in exile", 3, PhaseStep.BEGIN_COMBAT, playerA, "Decorum Dissertation", 1);

        // Turn 5: Swamps untap and Paradigm copy pays Thalia's {1} tax
        setChoice(playerA, true); // cast copy of Decorum Dissertation
        addTarget(playerA, playerB); // target player for turn 5 copy

        setStrictChooseMode(true);
        setStopAt(5, PhaseStep.BEGIN_COMBAT);
        execute();

        assertLife(playerB, 20 - 2 - 2);
        assertTappedCount("Swamp", true, 1); // paid Thalia's {1} tax
    }

    @Test
    public void test_AlternativeCost_FistOfSunsCannotBeAppliedToFreeCopy() {
        // Target player draws two cards and loses 2 life. Paradigm
        addCard(Zone.HAND, playerA, "Decorum Dissertation"); // {3}{B}{B}
        addCard(Zone.BATTLEFIELD, playerA, "Swamp", 5);
        //
        // You may pay {W}{U}{B}{R}{G} rather than pay the mana cost for spells you cast.
        addCard(Zone.HAND, playerA, "Fist of Suns"); // {3}
        addCard(Zone.BATTLEFIELD, playerA, "Plains", 1); // {3} for Fist of Suns + {W}{U}{R}{G} with Swamp for WUBRG
        addCard(Zone.BATTLEFIELD, playerA, "Island", 1);
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 1);
        addCard(Zone.BATTLEFIELD, playerA, "Forest", 1);

        activateManaAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Add {B}", 5); // pay Decorum Dissertation by Swamps only
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Decorum Dissertation", playerB);
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Fist of Suns");

        // Turn 3: Paradigm copy is cast without paying its mana cost, so Fist of Suns cannot be chosen
        setChoice(playerA, true); // cast copy of Decorum Dissertation for free
        addTarget(playerA, playerB); // target player for turn 3 copy

        setStrictChooseMode(true);
        setStopAt(3, PhaseStep.BEGIN_COMBAT);
        execute();

        assertLife(playerB, 20 - 2 - 2);
        assertTappedCount("Swamp", true, 0);
        assertTappedCount("Plains", true, 0);
        assertTappedCount("Island", true, 0);
        assertTappedCount("Mountain", true, 0);
        assertTappedCount("Forest", true, 0);
    }

    @Test
    public void test_CastRestriction_DrannithMagistrateBlocksCopyThenSucceedsAfterRemoval() {
        // Target player draws two cards and loses 2 life. Paradigm
        addCard(Zone.HAND, playerA, "Decorum Dissertation"); // {3}{B}{B}
        addCard(Zone.BATTLEFIELD, playerA, "Swamp", 5);
        //
        // Destroy target creature.
        addCard(Zone.HAND, playerA, "Murder"); // {1}{B}{B}
        // Your opponents can't cast spells from anywhere other than their hands.
        addCard(Zone.BATTLEFIELD, playerB, "Drannith Magistrate"); // 1/3

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Decorum Dissertation", playerB);

        // Turn 3: Drannith Magistrate prevents casting the Paradigm copy from exile
        setChoice(playerA, true); // attempt to cast copy (blocked by Drannith Magistrate)
        checkLife("Drannith Magistrate blocked T3 copy", 3, PhaseStep.BEGIN_COMBAT, playerB, 20 - 2);
        checkExileCount("blocked copy ceases to exist in exile", 3, PhaseStep.BEGIN_COMBAT, playerA, "Decorum Dissertation", 1);

        castSpell(3, PhaseStep.POSTCOMBAT_MAIN, playerA, "Murder", "Drannith Magistrate");

        // Turn 5: with Drannith Magistrate gone, Paradigm copy casts normally
        setChoice(playerA, true); // cast copy of Decorum Dissertation
        addTarget(playerA, playerB); // target player for turn 5 copy

        setStrictChooseMode(true);
        setStopAt(5, PhaseStep.BEGIN_COMBAT);
        execute();

        assertLife(playerB, 20 - 2 - 2);
        assertExileCount(playerA, "Decorum Dissertation", 1);
    }

    @Test
    public void test_CastRestriction_TeferiTimeRavelerBlocksCopyThenSucceedsAfterRemoval() {
        // Target player draws two cards and loses 2 life. Paradigm
        addCard(Zone.HAND, playerA, "Decorum Dissertation"); // {3}{B}{B}
        addCard(Zone.BATTLEFIELD, playerA, "Swamp", 5);
        //
        // Destroy target planeswalker.
        addCard(Zone.HAND, playerA, "Hero's Downfall"); // {1}{B}{B}
        // Each opponent can cast spells only any time they could cast a sorcery.
        addCard(Zone.BATTLEFIELD, playerB, "Teferi, Time Raveler"); // planeswalker, loyalty 4

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Decorum Dissertation", playerB);

        // Turn 3: Paradigm trigger is on the stack while resolving, so Teferi blocks casting the copy
        setChoice(playerA, true); // attempt to cast copy (blocked by Teferi)
        checkLife("Teferi blocked T3 copy during trigger resolution", 3, PhaseStep.BEGIN_COMBAT, playerB, 20 - 2);
        checkExileCount("blocked copy ceases to exist in exile", 3, PhaseStep.BEGIN_COMBAT, playerA, "Decorum Dissertation", 1);

        castSpell(3, PhaseStep.POSTCOMBAT_MAIN, playerA, "Hero's Downfall", "Teferi, Time Raveler");

        // Turn 5: with Teferi gone, Paradigm copy casts normally
        setChoice(playerA, true); // cast copy of Decorum Dissertation
        addTarget(playerA, playerB); // target player for turn 5 copy

        setStrictChooseMode(true);
        setStopAt(5, PhaseStep.BEGIN_COMBAT);
        execute();

        assertLife(playerB, 20 - 2 - 2);
        assertExileCount(playerA, "Decorum Dissertation", 1);
    }

    @Test
    public void test_CastWithFlashback_StillExilesAndTriggersParadigm() {
        // Target player draws two cards and loses 2 life. Paradigm
        addCard(Zone.GRAVEYARD, playerA, "Decorum Dissertation"); // {3}{B}{B}
        addCard(Zone.BATTLEFIELD, playerA, "Swamp", 5);
        //
        // Flash; When this creature enters, target instant or sorcery card in your graveyard gains flashback until end of turn.
        addCard(Zone.HAND, playerA, "Snapcaster Mage"); // {1}{U}, 2/1
        addCard(Zone.BATTLEFIELD, playerA, "Island", 2);

        activateManaAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Add {U}", 2); // pay Snapcaster Mage by Islands only
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Snapcaster Mage");
        addTarget(playerA, "Decorum Dissertation"); // give Decorum Dissertation flashback
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);

        activateManaAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Add {B}", 5); // pay Flashback {3}{B}{B}
        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Flashback {3}{B}{B}", playerB);

        // Turn 3: Paradigm triggers normally after casting via Flashback
        setChoice(playerA, true); // cast copy of Decorum Dissertation
        addTarget(playerA, playerB); // target player for turn 3 copy

        setStrictChooseMode(true);
        setStopAt(3, PhaseStep.BEGIN_COMBAT);
        execute();

        assertExileCount(playerA, "Decorum Dissertation", 1);
        assertLife(playerB, 20 - 2 - 2);
    }

    @Test
    public void test_ImprovisationCapstone_ExilesAndCastsFreeSpellsIncludingXZero() {
        // Improvisation Capstone ruling:
        // If an exiled card has {X} in its mana cost, X is 0 for the purpose of determining its
        // mana value and you must choose 0 as the value of X when casting it without paying its
        // mana cost.
        // (2026-03-20)

        skipInitShuffling();

        // Exile cards from the top of your library until you exile cards with total mana value 4 or greater.
        // You may cast any number of spells from among them without paying their mana costs. Paradigm
        addCard(Zone.HAND, playerA, "Improvisation Capstone"); // {5}{R}{R}
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 7);
        //
        addCard(Zone.LIBRARY, playerA, "Hill Giant"); // {3}{R}, MV 4, giant 3/3 (exiled on turn 3 Paradigm copy)
        addCard(Zone.LIBRARY, playerA, "Mountain"); // drawn on turn 3 draw step
        // Lightning Bolt deals 3 damage to any target.
        addCard(Zone.LIBRARY, playerA, "Lightning Bolt"); // {R}, MV 1 (3rd exiled on turn 1 -> total MV 4)
        addCard(Zone.LIBRARY, playerA, "Grizzly Bears"); // {1}{G}, MV 2, bear 2/2 (2nd exiled on turn 1)
        // Blaze deals X damage to any target.
        addCard(Zone.LIBRARY, playerA, "Blaze"); // {X}{R}, MV 1 (1st exiled on turn 1)

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Improvisation Capstone");
        setChoice(playerA, "Blaze"); // choose Blaze from the 3 exiled spells
        setChoice(playerA, true); // confirm free cast of Blaze
        addTarget(playerA, playerB); // target playerB (X is forced to 0)
        setChoice(playerA, "Grizzly Bears"); // choose Grizzly Bears from remaining 2 exiled spells
        setChoice(playerA, true); // confirm free cast of Grizzly Bears
        setChoice(playerA, true); // confirm free cast of last remaining spell (Lightning Bolt)
        addTarget(playerA, playerB); // target playerB for 3 damage

        // Turn 3: Paradigm triggers for Improvisation Capstone, exiles Hill Giant (MV 4), casts it free
        setChoice(playerA, true); // cast copy of Improvisation Capstone
        setChoice(playerA, true); // confirm free cast of Hill Giant

        setStrictChooseMode(true);
        setStopAt(3, PhaseStep.BEGIN_COMBAT);
        execute();

        assertExileCount(playerA, "Improvisation Capstone", 1);
        assertPermanentCount(playerA, "Grizzly Bears", 1);
        assertPermanentCount(playerA, "Hill Giant", 1);
        assertLife(playerB, 20 - 3); // Blaze deals 0 (X = 0) + Lightning Bolt deals 3
    }

    @Test
    public void test_RestorationSeminar_ReturnsPermanentAndHandlesEmptyGraveyard() {
        // Return target nonland permanent card from your graveyard to the battlefield. Paradigm
        addCard(Zone.HAND, playerA, "Restoration Seminar"); // {5}{W}{W}
        addCard(Zone.BATTLEFIELD, playerA, "Plains", 7);
        //
        addCard(Zone.GRAVEYARD, playerA, "Grizzly Bears"); // bear 2/2, turn 1 return target
        // Destroy target creature.
        addCard(Zone.HAND, playerB, "Murder"); // {1}{B}{B}
        addCard(Zone.BATTLEFIELD, playerB, "Swamp", 3);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Restoration Seminar", "Grizzly Bears");

        // Turn 3: graveyard is empty (Restoration Seminar was exiled), so decline copy cleanly
        setChoice(playerA, false); // decline casting copy with no graveyard targets

        castSpell(3, PhaseStep.POSTCOMBAT_MAIN, playerB, "Murder", "Grizzly Bears");

        // Turn 5: Paradigm triggers again and returns Grizzly Bears from graveyard
        setChoice(playerA, true); // cast copy of Restoration Seminar
        addTarget(playerA, "Grizzly Bears"); // return Grizzly Bears to battlefield

        setStrictChooseMode(true);
        setStopAt(5, PhaseStep.BEGIN_COMBAT);
        execute();

        assertExileCount(playerA, "Restoration Seminar", 1);
        assertPermanentCount(playerA, "Grizzly Bears", 1);
    }

    @Test
    public void test_CardHint_ShowsActiveParadigmCountAndSortedNames() {
        // Put two +1/+1 counters on each creature you control. Paradigm
        addCard(Zone.HAND, playerA, "Germination Practicum"); // {3}{G}{G}
        addCard(Zone.BATTLEFIELD, playerA, "Forest", 5);
        //
        // Target player draws two cards and loses 2 life. Paradigm
        addCard(Zone.HAND, playerA, "Decorum Dissertation"); // {3}{B}{B}
        addCard(Zone.BATTLEFIELD, playerA, "Swamp", 5);
        addCard(Zone.HAND, playerB, "Restoration Seminar"); // opponent's Paradigm card

        // Before any Paradigm resolves: active count is 0
        runCode("check initial hint", 1, PhaseStep.PRECOMBAT_MAIN, playerA, (info, player, game) -> {
            Card germ = playerA.getHand().getCards(game).stream()
                    .filter(c -> c.getName().equals("Germination Practicum")).findFirst().orElse(null);
            Assert.assertNotNull(germ);
            Assert.assertTrue("Expected 'Active paradigms: 0' in " + germ.getRules(game),
                    germ.getRules(game).stream().anyMatch(r -> r.contains("Active paradigms: 0")));
        });

        activateManaAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Add {G}", 5); // pay Germination Practicum by Forests only
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Germination Practicum");
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);

        runCode("check hint after first paradigm", 1, PhaseStep.PRECOMBAT_MAIN, playerA, (info, player, game) -> {
            Card dec = playerA.getHand().getCards(game).stream()
                    .filter(c -> c.getName().equals("Decorum Dissertation")).findFirst().orElse(null);
            Assert.assertNotNull(dec);
            Assert.assertTrue("Expected 'Active paradigms: 1 (Germination Practicum)' in " + dec.getRules(game),
                    dec.getRules(game).stream().anyMatch(r -> r.contains("Active paradigms: 1 (Germination Practicum)")));
        });

        activateManaAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Add {B}", 5); // pay Decorum Dissertation by Swamps only
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Decorum Dissertation", playerB);
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);

        runCode("check hint after second paradigm and opponent isolation", 1, PhaseStep.POSTCOMBAT_MAIN, playerA, (info, player, game) -> {
            Card exiledDec = game.getExile().getAllCards(game).stream()
                    .filter(c -> c.getName().equals("Decorum Dissertation")).findFirst().orElse(null);
            Assert.assertNotNull(exiledDec);
            List<String> rulesA = exiledDec.getRules(game);
            Assert.assertTrue("Expected sorted active paradigms in " + rulesA,
                    rulesA.stream().anyMatch(r -> r.contains("Active paradigms: 2 (Decorum Dissertation, Germination Practicum)")));

            Card oppCard = playerB.getHand().getCards(game).stream()
                    .filter(c -> c.getName().equals("Restoration Seminar")).findFirst().orElse(null);
            Assert.assertNotNull(oppCard);
            List<String> rulesB = oppCard.getRules(game);
            Assert.assertTrue("Expected opponent to have 0 active paradigms in " + rulesB,
                    rulesB.stream().anyMatch(r -> r.contains("Active paradigms: 0")));
        });

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();
    }

    @Test
    public void test_CanceledCast_RollsBackWithoutCreatingParadigmTrigger() {
        // Target player draws two cards and loses 2 life. Paradigm
        addCard(Zone.HAND, playerA, "Decorum Dissertation"); // {3}{B}{B}
        addCard(Zone.BATTLEFIELD, playerA, "Swamp", 4);
        addCard(Zone.HAND, playerA, "Swamp", 1); // 5th Swamp played on turn 3
        //
        // Custom mana source whose payment cancels to trigger real cast rollback
        addCustomCardWithAbility("Canceled Mana", playerA,
                new SimpleManaAbility(Zone.BATTLEFIELD, Mana.BlackMana(1), new CanceledCost()));

        // Turn 1: try to cast using the canceled mana source -> rolls back cleanly, no Paradigm registered
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Decorum Dissertation", playerB);
        setChoice(playerA, TestPlayer.SKIP_FAILED_COMMAND); // consume rolled-back cast command

        // Turn 3: no Paradigm trigger fires; play 5th Swamp and cast Decorum Dissertation normally
        playLand(3, PhaseStep.PRECOMBAT_MAIN, playerA, "Swamp");
        activateManaAbility(3, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Add {B}", 5); // pay by real Swamps only
        castSpell(3, PhaseStep.PRECOMBAT_MAIN, playerA, "Decorum Dissertation", playerB);

        // Turn 5: Paradigm triggers normally from the turn 3 resolution
        setChoice(playerA, true); // cast copy of Decorum Dissertation on turn 5
        addTarget(playerA, playerB); // target player for turn 5 copy

        setStrictChooseMode(true);
        setStopAt(5, PhaseStep.BEGIN_COMBAT);
        execute();

        assertExileCount(playerA, "Decorum Dissertation", 1);
        assertLife(playerB, 20 - 2 - 2);
    }
}
