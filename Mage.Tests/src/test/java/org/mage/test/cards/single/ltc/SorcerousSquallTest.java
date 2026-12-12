package org.mage.test.cards.single.ltc;

import mage.constants.PhaseStep;
import mage.constants.Zone;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestPlayerBase;

/**
 * @author JayDi85
 */
public class SorcerousSquallTest extends CardTestPlayerBase {

    @Test
    public void test_CastAdventureFromOpponentsGraveyard_ResolvesToExileThenPermanentDiesToGraveyard() {
        // Target opponent mills nine cards, then you may cast an instant or sorcery spell from that player's
        // graveyard without paying its mana cost. If that spell would be put into a graveyard, exile it instead.
        addCard(Zone.HAND, playerA, "Sorcerous Squall"); // {6}{U}{U}{U}
        addCard(Zone.BATTLEFIELD, playerA, "Island", 9);
        addCard(Zone.BATTLEFIELD, playerA, "Island", 3); // pays Brazen Borrower ({1}{U}{U}) from exile
        //
        // Brazen Borrower {1}{U}{U} Creature 3/1 // Petty Theft {1}{U} Instant — Adventure:
        // Return target nonland permanent an opponent controls to its owner's hand.
        addCard(Zone.GRAVEYARD, playerB, "Brazen Borrower");
        addCard(Zone.BATTLEFIELD, playerB, "Grizzly Bears"); // 2/2 bounce target
        addCustomEffect_TargetDestroy(playerA);

        activateManaAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Add {U}", 9);
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Sorcerous Squall", playerB);
        setChoice(playerA, true); // Cast spell without paying its mana cost (Petty Theft)?
        addTarget(playerA, "Grizzly Bears"); // target for Petty Theft
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Brazen Borrower");
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);
        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "target destroy", "Brazen Borrower");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertHandCount(playerB, "Grizzly Bears", 1);
        assertPermanentCount(playerA, "Brazen Borrower", 0);
        assertGraveyardCount(playerB, "Brazen Borrower", 1);
        assertExileCount(playerB, "Brazen Borrower", 0);
    }

    @Test
    public void test_CastAdventureFromOpponentsGraveyard_CounteredExiledCannotCastPermanent() {
        // Target opponent mills nine cards, then you may cast an instant or sorcery spell from that player's
        // graveyard without paying its mana cost. If that spell would be put into a graveyard, exile it instead.
        addCard(Zone.HAND, playerA, "Sorcerous Squall"); // {6}{U}{U}{U}
        addCard(Zone.BATTLEFIELD, playerA, "Island", 9);
        addCard(Zone.BATTLEFIELD, playerA, "Island", 3); // would pay Brazen Borrower if castable from exile
        //
        // Brazen Borrower {1}{U}{U} Creature 3/1 // Petty Theft {1}{U} Instant — Adventure:
        // Return target nonland permanent an opponent controls to its owner's hand.
        addCard(Zone.GRAVEYARD, playerB, "Brazen Borrower");
        addCard(Zone.BATTLEFIELD, playerB, "Grizzly Bears"); // 2/2 bounce target
        // Counter target spell.
        addCard(Zone.HAND, playerB, "Counterspell"); // {U}{U}
        addCard(Zone.BATTLEFIELD, playerB, "Island", 2);

        activateManaAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Add {U}", 9);
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Sorcerous Squall", playerB);
        setChoice(playerA, true); // Cast spell without paying its mana cost (Petty Theft)?
        addTarget(playerA, "Grizzly Bears");
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerB, "Counterspell", "Petty Theft", "Petty Theft", StackClause.WHILE_ON_STACK);

        checkPlayableAbility("cannot cast creature from exile", 1, PhaseStep.POSTCOMBAT_MAIN, playerA, "Cast Brazen Borrower", false);

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertPermanentCount(playerB, "Grizzly Bears", 1);
        assertExileCount(playerB, "Brazen Borrower", 1);
        assertGraveyardCount(playerB, "Brazen Borrower", 0);
    }

    @Test
    public void test_VengeanceInOpponentsGraveyard_CannotCast() {
        removeAllCardsFromLibrary(playerB);
        // Target opponent mills nine cards, then you may cast an instant or sorcery spell from that player's
        // graveyard without paying its mana cost. If that spell would be put into a graveyard, exile it instead.
        addCard(Zone.HAND, playerA, "Sorcerous Squall"); // {6}{U}{U}{U}
        addCard(Zone.BATTLEFIELD, playerA, "Island", 9);
        //
        // Hela, Mistress of Darkness {4}{B}{B} Creature // Dark Tutor {1}{B}{B} Sorcery — Vengeance:
        // (Cast only from your graveyard. Then exile it.)
        addCard(Zone.GRAVEYARD, playerB, "Hela, Mistress of Darkness");

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Sorcerous Squall", playerB);
        // No cast prompt expected in strict mode: Vengeance can only be cast from its owner's graveyard

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertGraveyardCount(playerB, "Hela, Mistress of Darkness", 1);
        assertExileCount(playerB, "Hela, Mistress of Darkness", 0);
    }
}
