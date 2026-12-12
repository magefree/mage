package org.mage.test.cards.abilities.keywords;

import mage.constants.PhaseStep;
import mage.constants.Zone;
import org.junit.Assert;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestPlayerBase;

/**
 * @author TheElk801, JayDi85
 */
public class MayhemTest extends CardTestPlayerBase {

    private static final String islanders = "Spider-Islanders";

    @Test
    public void testCastRegular() {
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 4);
        addCard(Zone.HAND, playerA, islanders);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, islanders);

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertPermanentCount(playerA, islanders, 1);
    }

    private static final String imp = "Putrid Imp";

    @Test
    public void testCastDiscarded() {
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 2);
        addCard(Zone.BATTLEFIELD, playerA, imp);
        addCard(Zone.HAND, playerA, islanders);

        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Discard");
        setChoice(playerA, islanders);
        castSpell(1, PhaseStep.POSTCOMBAT_MAIN, playerA, islanders + " with Mayhem");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertPermanentCount(playerA, islanders, 1);
    }

    @Test
    public void testCantCastGraveyard() {
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 2);
        addCard(Zone.GRAVEYARD, playerA, islanders);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, islanders + " with Mayhem");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        try {
            execute();
        } catch (Throwable e) {
            Assert.assertEquals(
                    "Should fail to be able to cast " + islanders + " with mayhem as it wasn't discarded this turn",
                    "Can't find ability to activate command: Cast " + islanders + " with Mayhem", e.getMessage()
            );
        }
    }

    @Test
    public void testCantCastDiscardedPreviously() {
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 2);
        addCard(Zone.BATTLEFIELD, playerA, imp);
        addCard(Zone.HAND, playerA, islanders);

        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Discard");
        setChoice(playerA, islanders);
        castSpell(3, PhaseStep.POSTCOMBAT_MAIN, playerA, islanders + " with Mayhem");

        setStrictChooseMode(true);
        setStopAt(3, PhaseStep.END_TURN);
        try {
            execute();
        } catch (Throwable e) {
            Assert.assertEquals(
                    "Should fail to be able to cast " + islanders + " with mayhem as it wasn't discarded this turn",
                    "Can't find ability to activate command: Cast " + islanders + " with Mayhem", e.getMessage()
            );
        }
    }

    // https://github.com/magefree/mage/issues/14107
    // 702.35c After resolving a madness triggered ability, if the exiled card wasn't cast and was moved to a public zone,
    // effects referencing the discarded card can find that card. See rule 400.7k.
    @Test
    public void test_Mayhem_MadnessDeclined_GreenGoblin() {
        // Spells you cast from your graveyard cost {2} less to cast.
        // Goblin Formula -- Each nonland card in your graveyard has mayhem. The mayhem cost is equal to its mana cost.
        addCard(Zone.BATTLEFIELD, playerA, "Green Goblin");
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 2); // pays Fiery Temper with Mayhem ({1}{R}{R} - {2} = {R}{R})
        // Discard a card: Putrid Imp gains flying until end of turn.
        addCard(Zone.BATTLEFIELD, playerA, "Putrid Imp");
        // Fiery Temper deals 3 damage to any target.
        // Madness {R}
        addCard(Zone.HAND, playerA, "Fiery Temper"); // {1}{R}{R}

        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Discard");
        setChoice(playerA, "Fiery Temper"); // discard into exile via madness
        setChoice(playerA, false); // decline madness -> moves to graveyard
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);
        checkGraveyardCount("in graveyard after declined madness", 1, PhaseStep.PRECOMBAT_MAIN, playerA, "Fiery Temper", 1);

        castSpell(1, PhaseStep.POSTCOMBAT_MAIN, playerA, "Fiery Temper with Mayhem", playerB);

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertLife(playerB, 20 - 3);
        assertGraveyardCount(playerA, "Fiery Temper", 1);
    }

    @Test
    public void test_Mayhem_MadnessDeclined_PrintedMayhem_SpiderIslanders() {
        // Each Vampire creature card you own that isn't on the battlefield has madness. The madness cost is equal to its mana cost.
        addCard(Zone.BATTLEFIELD, playerA, "Falkenrath Gorger");
        // Creatures you control are every creature type. The same is true for creature spells you control and creature cards you own that aren't on the battlefield.
        addCard(Zone.BATTLEFIELD, playerA, "Maskwood Nexus");
        // Discard a card: Putrid Imp gains flying until end of turn.
        addCard(Zone.BATTLEFIELD, playerA, "Putrid Imp");
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 2); // pays Mayhem {1}{R}
        // Mayhem {1}{R}
        addCard(Zone.HAND, playerA, "Spider-Islanders"); // {3}{R}

        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Discard");
        setChoice(playerA, "Spider-Islanders"); // discard into exile via Falkenrath Gorger madness
        setChoice(playerA, false); // decline madness -> moves to graveyard
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);
        checkGraveyardCount("in graveyard after declined madness", 1, PhaseStep.PRECOMBAT_MAIN, playerA, "Spider-Islanders", 1);

        castSpell(1, PhaseStep.POSTCOMBAT_MAIN, playerA, "Spider-Islanders with Mayhem");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertPermanentCount(playerA, "Spider-Islanders", 1);
        assertTappedCount("Mountain", true, 2);
    }

    @Test
    public void test_Mayhem_MadnessCast_CannotCastWithMayhem() {
        // Spells you cast from your graveyard cost {2} less to cast.
        // Goblin Formula -- Each nonland card in your graveyard has mayhem. The mayhem cost is equal to its mana cost.
        addCard(Zone.BATTLEFIELD, playerA, "Green Goblin");
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 1 + 2); // {R} for madness + {R}{R} available if mayhem were legal
        // Discard a card: Putrid Imp gains flying until end of turn.
        addCard(Zone.BATTLEFIELD, playerA, "Putrid Imp");
        // Fiery Temper deals 3 damage to any target.
        // Madness {R}
        addCard(Zone.HAND, playerA, "Fiery Temper"); // {1}{R}{R}

        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Discard");
        setChoice(playerA, "Fiery Temper"); // discard into exile via madness
        setChoice(playerA, true); // cast with madness {R}
        addTarget(playerA, playerB);
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);
        checkGraveyardCount("resolved into graveyard", 1, PhaseStep.PRECOMBAT_MAIN, playerA, "Fiery Temper", 1);

        // Card was cast (moved to stack then graveyard as a new object), so Mayhem cannot see it
        checkPlayableAbility("no mayhem after madness cast", 1, PhaseStep.POSTCOMBAT_MAIN, playerA, "Cast Fiery Temper with Mayhem", false);

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertLife(playerB, 20 - 3);
    }

    @Test
    public void test_Mayhem_MadnessDeclined_CardLeftExileBeforeResolve_CannotCastWithMayhem() {
        // Spells you cast from your graveyard cost {2} less to cast.
        // Goblin Formula -- Each nonland card in your graveyard has mayhem. The mayhem cost is equal to its mana cost.
        addCard(Zone.BATTLEFIELD, playerA, "Green Goblin");
        addCard(Zone.BATTLEFIELD, playerA, "Plains", 1); // pays Pull from Eternity {W}
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 2); // available if mayhem were legal
        // Discard a card: Putrid Imp gains flying until end of turn.
        addCard(Zone.BATTLEFIELD, playerA, "Putrid Imp");
        // Fiery Temper deals 3 damage to any target.
        // Madness {R}
        addCard(Zone.HAND, playerA, "Fiery Temper"); // {1}{R}{R}
        // Put target face-up exiled card into its owner's graveyard.
        addCard(Zone.HAND, playerA, "Pull from Eternity"); // {W}

        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Discard");
        setChoice(playerA, "Fiery Temper"); // discard into exile; madness trigger goes on stack
        // In response to madness trigger, move Fiery Temper from exile to graveyard via Pull from Eternity
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Pull from Eternity", "Fiery Temper");
        setChoice(playerA, false); // madness trigger resolves -> card is no longer in exile, does not trigger 702.35c
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);
        checkGraveyardCount("in graveyard from Pull from Eternity", 1, PhaseStep.PRECOMBAT_MAIN, playerA, "Fiery Temper", 1);

        // Moved to graveyard by Pull from Eternity, not by resolving madness trigger -> not castable with Mayhem
        checkPlayableAbility("no mayhem when moved by Pull from Eternity", 1, PhaseStep.POSTCOMBAT_MAIN, playerA, "Cast Fiery Temper with Mayhem", false);

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertGraveyardCount(playerA, "Fiery Temper", 1);
    }

    @Test
    public void test_Mayhem_MadnessDeclined_ReExiledBeforeResolve_StaysInExile() {
        // Spells you cast from your graveyard cost {2} less to cast.
        // Goblin Formula -- Each nonland card in your graveyard has mayhem. The mayhem cost is equal to its mana cost.
        addCard(Zone.BATTLEFIELD, playerA, "Green Goblin");
        addCard(Zone.BATTLEFIELD, playerA, "Plains", 1); // pays Pull from Eternity {W}
        // Discard a card: Putrid Imp gains flying until end of turn.
        addCard(Zone.BATTLEFIELD, playerA, "Putrid Imp");
        // {T}, Sacrifice Tormod's Crypt: Exile target player's graveyard.
        addCard(Zone.BATTLEFIELD, playerA, "Tormod's Crypt");
        // Fiery Temper deals 3 damage to any target.
        // Madness {R}
        addCard(Zone.HAND, playerA, "Fiery Temper"); // {1}{R}{R}
        // Put target face-up exiled card into its owner's graveyard.
        addCard(Zone.HAND, playerA, "Pull from Eternity"); // {W}

        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Discard");
        setChoice(playerA, "Fiery Temper"); // discard into exile; madness trigger on stack
        // Move to graveyard with Pull from Eternity, then re-exile with Tormod's Crypt (new object in exile with different ZCC)
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Pull from Eternity", "Fiery Temper");
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN, 1); // resolve Pull from Eternity
        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}, Sacrifice", playerA);
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN, 1); // resolve Tormod's Crypt -> Fiery Temper re-exiled
        setChoice(playerA, false); // madness trigger resolves -> new object in exile must NOT be moved to graveyard

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertExileCount(playerA, "Fiery Temper", 1);
        assertGraveyardCount(playerA, "Fiery Temper", 0);
    }

    @Test
    public void test_Mayhem_MadnessDeclined_NextTurn_CannotCastWithMayhem() {
        // Spells you cast from your graveyard cost {2} less to cast.
        // Goblin Formula -- Each nonland card in your graveyard has mayhem. The mayhem cost is equal to its mana cost.
        addCard(Zone.BATTLEFIELD, playerA, "Green Goblin");
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 2);
        // Discard a card: Putrid Imp gains flying until end of turn.
        addCard(Zone.BATTLEFIELD, playerA, "Putrid Imp");
        // Fiery Temper deals 3 damage to any target.
        // Madness {R}
        addCard(Zone.HAND, playerA, "Fiery Temper"); // {1}{R}{R}

        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Discard");
        setChoice(playerA, "Fiery Temper");
        setChoice(playerA, false); // decline madness -> moves to graveyard on turn 1

        checkPlayableAbility("no mayhem on later turn", 3, PhaseStep.PRECOMBAT_MAIN, playerA, "Cast Fiery Temper with Mayhem", false);

        setStrictChooseMode(true);
        setStopAt(3, PhaseStep.END_TURN);
        execute();

        assertGraveyardCount(playerA, "Fiery Temper", 1);
    }

    @Test
    public void test_Mayhem_MadnessDeclined_RestInPeace_StaysInExile() {
        // Spells you cast from your graveyard cost {2} less to cast.
        // Goblin Formula -- Each nonland card in your graveyard has mayhem. The mayhem cost is equal to its mana cost.
        addCard(Zone.BATTLEFIELD, playerA, "Green Goblin");
        // If a card or token would be put into a graveyard from anywhere, exile it instead.
        addCard(Zone.BATTLEFIELD, playerA, "Rest in Peace");
        // Discard a card: Putrid Imp gains flying until end of turn.
        addCard(Zone.BATTLEFIELD, playerA, "Putrid Imp");
        // Fiery Temper deals 3 damage to any target.
        // Madness {R}
        addCard(Zone.HAND, playerA, "Fiery Temper"); // {1}{R}{R}

        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Discard");
        setChoice(playerA, "Fiery Temper");
        setChoice(playerA, "Fiery Temper"); // choose Madness replacement over Rest in Peace
        setChoice(playerA, false); // decline madness -> Rest in Peace keeps it in exile

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertExileCount(playerA, "Fiery Temper", 1);
        assertGraveyardCount(playerA, "Fiery Temper", 0);
    }
}
