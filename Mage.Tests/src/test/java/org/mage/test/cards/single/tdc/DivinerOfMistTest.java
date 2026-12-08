package org.mage.test.cards.single.tdc;

import mage.constants.PhaseStep;
import mage.constants.Zone;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestPlayerBase;

/**
 * @author JayDi85
 */
public class DivinerOfMistTest extends CardTestPlayerBase {

    @Test
    public void test_CastAdventureFromGraveyard_ResolvesToExileThenCastPermanent() {
        removeAllCardsFromLibrary(playerA);
        // Whenever this creature attacks, mill four cards. You may cast an instant or sorcery spell from
        // your graveyard with mana value 4 or less without paying its mana cost. If that spell would be put
        // into your graveyard, exile it instead.
        addCard(Zone.BATTLEFIELD, playerA, "Diviner of Mist"); // 4/5
        //
        // Brazen Borrower {1}{U}{U} Creature 3/1 // Petty Theft {1}{U} (MV 2) Instant — Adventure:
        // Return target nonland permanent an opponent controls to its owner's hand.
        addCard(Zone.GRAVEYARD, playerA, "Brazen Borrower");
        addCard(Zone.BATTLEFIELD, playerA, "Island", 3); // pays Brazen Borrower from exile
        //
        addCard(Zone.BATTLEFIELD, playerB, "Grizzly Bears"); // 2/2 bounce target
        addCustomEffect_TargetDestroy(playerA);

        attack(1, playerA, "Diviner of Mist", playerB);
        setChoice(playerA, true); // Cast spell without paying its mana cost (Petty Theft)?
        addTarget(playerA, "Grizzly Bears");

        castSpell(1, PhaseStep.POSTCOMBAT_MAIN, playerA, "Brazen Borrower");
        waitStackResolved(1, PhaseStep.POSTCOMBAT_MAIN);
        activateAbility(1, PhaseStep.POSTCOMBAT_MAIN, playerA, "target destroy", "Brazen Borrower");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertHandCount(playerB, "Grizzly Bears", 1);
        assertPermanentCount(playerA, "Brazen Borrower", 0);
        assertGraveyardCount(playerA, "Brazen Borrower", 1);
        assertExileCount(playerA, "Brazen Borrower", 0);
    }

    @Test
    public void test_CastAdventureFromGraveyard_CounteredExiledCannotCastPermanent() {
        removeAllCardsFromLibrary(playerA);
        // Whenever this creature attacks, mill four cards. You may cast an instant or sorcery spell from
        // your graveyard with mana value 4 or less without paying its mana cost. If that spell would be put
        // into your graveyard, exile it instead.
        addCard(Zone.BATTLEFIELD, playerA, "Diviner of Mist"); // 4/5
        //
        // Brazen Borrower {1}{U}{U} Creature 3/1 // Petty Theft {1}{U} (MV 2) Instant — Adventure:
        // Return target nonland permanent an opponent controls to its owner's hand.
        addCard(Zone.GRAVEYARD, playerA, "Brazen Borrower");
        addCard(Zone.BATTLEFIELD, playerA, "Island", 3); // would pay Brazen Borrower if castable from exile
        //
        addCard(Zone.BATTLEFIELD, playerB, "Grizzly Bears"); // 2/2 bounce target
        // Counter target spell.
        addCard(Zone.HAND, playerB, "Counterspell"); // {U}{U}
        addCard(Zone.BATTLEFIELD, playerB, "Island", 2);

        attack(1, playerA, "Diviner of Mist", playerB);
        setChoice(playerA, true); // Cast spell without paying its mana cost (Petty Theft)?
        addTarget(playerA, "Grizzly Bears");
        castSpell(1, PhaseStep.DECLARE_ATTACKERS, playerB, "Counterspell", "Petty Theft", "Petty Theft", StackClause.WHILE_ON_STACK);

        checkPlayableAbility("cannot cast creature from exile", 1, PhaseStep.POSTCOMBAT_MAIN, playerA, "Cast Brazen Borrower", false);

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertPermanentCount(playerB, "Grizzly Bears", 1);
        assertExileCount(playerA, "Brazen Borrower", 1);
        assertGraveyardCount(playerA, "Brazen Borrower", 0);
    }

    @Test
    public void test_CastSplitHalfManaValue4OrLess_CannotCastHigherHalf() {
        removeAllCardsFromLibrary(playerA);
        // Whenever this creature attacks, mill four cards. You may cast an instant or sorcery spell from
        // your graveyard with mana value 4 or less without paying its mana cost. If that spell would be put
        // into your graveyard, exile it instead.
        addCard(Zone.BATTLEFIELD, playerA, "Diviner of Mist");
        //
        // Boom {1}{R} (MV 2) Sorcery: Destroy target land you control and target land you don't control. //
        // Bust {5}{R} (MV 6) Sorcery: Destroy all lands.
        addCard(Zone.GRAVEYARD, playerA, "Boom // Bust");
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 1);
        addCard(Zone.BATTLEFIELD, playerB, "Plains", 1);

        attack(1, playerA, "Diviner of Mist", playerB);
        setChoice(playerA, true); // Cast spell without paying its mana cost (Boom)? (only Boom MV <= 4)
        addTarget(playerA, "Mountain");
        addTarget(playerA, "Plains");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        assertPermanentCount(playerA, "Mountain", 0);
        assertPermanentCount(playerB, "Plains", 0);
        assertExileCount(playerA, "Boom // Bust", 1);
        assertGraveyardCount(playerA, "Boom // Bust", 0);
    }

    @Test
    public void test_AdventureManaValueGreaterThan4_CannotCast() {
        removeAllCardsFromLibrary(playerA);
        // Whenever this creature attacks, mill four cards. You may cast an instant or sorcery spell from
        // your graveyard with mana value 4 or less without paying its mana cost.
        addCard(Zone.BATTLEFIELD, playerA, "Diviner of Mist");
        //
        // Bramble Familiar {1}{G} (MV 2) Creature // Fetch Quest {5}{G}{G} (MV 7) Sorcery — Adventure
        addCard(Zone.GRAVEYARD, playerA, "Bramble Familiar");

        attack(1, playerA, "Diviner of Mist", playerB);
        // No cast prompt expected in strict mode: Fetch Quest has MV 7 > 4

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        assertGraveyardCount(playerA, "Bramble Familiar", 1);
        assertExileCount(playerA, "Bramble Familiar", 0);
    }

    @Test
    public void test_SplitInstantHalfManaValueGreaterThan4_CannotCast() {
        removeAllCardsFromLibrary(playerA);
        // Whenever this creature attacks, mill four cards. You may cast an instant or sorcery spell from
        // your graveyard with mana value 4 or less without paying its mana cost.
        addCard(Zone.BATTLEFIELD, playerA, "Diviner of Mist");
        //
        // Odds {U}{R} (MV 2) Instant: Flip a coin. If it comes up heads, counter target instant or sorcery spell... //
        // Ends {3}{R}{W} (MV 5) Instant: Target player sacrifices two attacking creatures of their choice.
        // No instant or sorcery spell is on the stack for Odds, while Ends has legal targets (playerA).
        addCard(Zone.GRAVEYARD, playerA, "Odds // Ends");

        attack(1, playerA, "Diviner of Mist", playerB);
        setChoice(playerA, true); // Cast spell without paying its mana cost (Odds)? -> only Odds allowed, fails for lack of target

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        assertPermanentCount(playerA, "Diviner of Mist", 1);
        assertGraveyardCount(playerA, "Odds // Ends", 1);
        assertExileCount(playerA, "Odds // Ends", 0);
    }
}
