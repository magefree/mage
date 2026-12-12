package org.mage.test.cards.single.jmp;

import mage.constants.PhaseStep;
import mage.constants.Zone;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestPlayerBase;

/**
 * @author Susucr, JayDi85
 */
public class ScholarOfTheLostTroveTest extends CardTestPlayerBase {

    /**
     * {@link mage.cards.s.ScholarOfTheLostTrove Scholar of the Lost Trove} {5}{U}{U}
     * Creature — Sphinx
     * Flying
     * When Scholar of the Lost Trove enters the battlefield, you may cast target instant, sorcery, or artifact card from your graveyard without paying its mana cost. If an instant or sorcery spell cast this way would be put into your graveyard, exile it instead.
     * 5/5
     */
    private static final String scholar = "Scholar of the Lost Trove";

    @Test
    public void test_Target_Artifact() {
        setStrictChooseMode(true);

        addCard(Zone.BATTLEFIELD, playerA, "Island", 7);
        addCard(Zone.HAND, playerA, scholar);
        addCard(Zone.GRAVEYARD, playerA, "Orzhov Signet");

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, scholar);
        addTarget(playerA, "Orzhov Signet");
        setChoice(playerA, true); // yes to "you may cast"

        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertPermanentCount(playerA, "Orzhov Signet", 1);
    }

    @Test
    public void test_Target_Artifact_ChooseNotToCast() {
        setStrictChooseMode(true);

        addCard(Zone.BATTLEFIELD, playerA, "Island", 7);
        addCard(Zone.HAND, playerA, scholar);
        addCard(Zone.GRAVEYARD, playerA, "Orzhov Signet");

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, scholar);
        addTarget(playerA, "Orzhov Signet");
        setChoice(playerA, false); // No to "you may cast"

        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertGraveyardCount(playerA, "Orzhov Signet", 1);
    }

    @Test
    public void test_Target_Sorcery() {
        setStrictChooseMode(true);

        addCard(Zone.BATTLEFIELD, playerA, "Island", 7);
        addCard(Zone.HAND, playerA, scholar);
        addCard(Zone.GRAVEYARD, playerA, "Divination");

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, scholar);
        addTarget(playerA, "Divination");
        setChoice(playerA, true); // yes to "you may cast"

        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertExileCount(playerA, "Divination", 1);
        assertHandCount(playerA, 2);
    }

    @Test
    public void test_Target_Split() {
        setStrictChooseMode(true);

        addCard(Zone.BATTLEFIELD, playerA, "Island", 7);
        addCard(Zone.HAND, playerA, scholar);
        addCard(Zone.GRAVEYARD, playerA, "Fire // Ice");

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, scholar);
        addTarget(playerA, "Fire // Ice");
        setChoice(playerA, true); // yes to "you may cast"
        setChoice(playerA, "Cast Ice");
        addTarget(playerA, scholar);

        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertExileCount(playerA, "Fire // Ice", 1);
        assertHandCount(playerA, 1);
        assertTappedCount(scholar, true, 1);
    }

    @Test
    public void test_CastAdventureSide_TwiceUponATime() {
        // Twice Upon a Time ruling:
        // Casting a card as an Adventure isn't casting it for an alternative cost. Effects that allow
        // you to cast a spell for an alternative cost or without paying its mana cost may allow you to
        // apply those to the Adventure.
        // (2023-10-13)
        addCard(Zone.BATTLEFIELD, playerA, "Island", 7);
        // When Scholar of the Lost Trove enters, you may cast target instant, sorcery, or artifact card
        // from your graveyard without paying its mana cost. If an instant or sorcery spell cast this way
        // would be put into your graveyard, exile it instead.
        addCard(Zone.HAND, playerA, scholar);
        // Twice Upon a Time {4}{U}{U} Sorcery // Unlikely Meeting {2}{U} Sorcery — Adventure:
        // Search your library for a Doctor card, reveal it, put it into your hand, then shuffle.
        addCard(Zone.GRAVEYARD, playerA, "Twice Upon a Time");
        // Legendary Creature — Time Lord Doctor
        addCard(Zone.LIBRARY, playerA, "The First Doctor");

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, scholar);
        addTarget(playerA, "Twice Upon a Time");
        setChoice(playerA, true); // yes to "Cast Twice Upon a Time?"
        setChoice(playerA, "Cast Unlikely Meeting");
        addTarget(playerA, "The First Doctor");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertPermanentCount(playerA, scholar, 1);
        assertHandCount(playerA, "The First Doctor", 1);
        assertExileCount(playerA, "Twice Upon a Time", 1);
        assertGraveyardCount(playerA, "Twice Upon a Time", 0);
    }

    @Test
    public void test_CastAdventureSideCountered_ExiledInsteadOfGraveyard() {
        addCard(Zone.BATTLEFIELD, playerA, "Island", 7);
        addCard(Zone.BATTLEFIELD, playerB, "Island", 2);
        // When Scholar of the Lost Trove enters, you may cast target instant, sorcery, or artifact card
        // from your graveyard without paying its mana cost. If an instant or sorcery spell cast this way
        // would be put into your graveyard, exile it instead.
        addCard(Zone.HAND, playerA, scholar);
        // Twice Upon a Time {4}{U}{U} Sorcery // Unlikely Meeting {2}{U} Sorcery — Adventure:
        // Search your library for a Doctor card, reveal it, put it into your hand, then shuffle.
        addCard(Zone.GRAVEYARD, playerA, "Twice Upon a Time");
        // Legendary Creature — Time Lord Doctor
        addCard(Zone.LIBRARY, playerA, "The First Doctor");
        // Counter target spell.
        addCard(Zone.HAND, playerB, "Counterspell");

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, scholar);
        addTarget(playerA, "Twice Upon a Time");
        setChoice(playerA, true); // yes to "Cast Twice Upon a Time?"
        setChoice(playerA, "Cast Unlikely Meeting");
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerB, "Counterspell", "Unlikely Meeting", "Unlikely Meeting", StackClause.WHILE_ON_STACK);

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertPermanentCount(playerA, scholar, 1);
        assertHandCount(playerA, "The First Doctor", 0);
        assertExileCount(playerA, "Twice Upon a Time", 1);
        assertGraveyardCount(playerA, "Twice Upon a Time", 0);
    }

    @Test
    public void test_CastAdventureSide_PermanentCastFromExileDiesSameTurnGoesToGraveyard() {
        addCard(Zone.BATTLEFIELD, playerA, "Island", 7);
        // When Scholar of the Lost Trove enters, you may cast target instant, sorcery, or artifact card
        // from your graveyard without paying its mana cost. If an instant or sorcery spell cast this way
        // would be put into your graveyard, exile it instead.
        addCard(Zone.HAND, playerA, scholar);
        // Two-Handed Axe {2}{R} Artifact — Equipment // Sweeping Cleave {1}{R} Instant — Adventure:
        // Target creature you control gains double strike until end of turn.
        addCard(Zone.GRAVEYARD, playerA, "Two-Handed Axe");
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 3); // pays Two-Handed Axe ({2}{R}) from exile
        addCustomEffect_TargetDestroy(playerA);

        activateManaAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Add {U}", 7);
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, scholar);
        addTarget(playerA, "Two-Handed Axe");
        setChoice(playerA, true); // yes to "Cast Two-Handed Axe?"
        setChoice(playerA, "Cast Sweeping Cleave");
        addTarget(playerA, scholar);
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Two-Handed Axe");
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);
        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "target destroy", "Two-Handed Axe");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertPermanentCount(playerA, scholar, 1);
        assertPermanentCount(playerA, "Two-Handed Axe", 0);
        assertGraveyardCount(playerA, "Two-Handed Axe", 1);
        assertExileCount(playerA, "Two-Handed Axe", 0);
    }
}
