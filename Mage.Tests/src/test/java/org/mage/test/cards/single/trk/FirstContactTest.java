package org.mage.test.cards.single.trk;

import mage.constants.PhaseStep;
import mage.constants.Zone;
import org.junit.Test;
import org.mage.test.player.TestPlayer;
import org.mage.test.serverside.base.CardTestPlayerBase;

/**
 * @author JayDi85
 */
public class FirstContactTest extends CardTestPlayerBase {

    @Test
    public void test_FirstSpell_PutPermanentInHand() {
        removeAllCardsFromLibrary(playerA);
        skipInitShuffling();

        // Mill four cards. You may put a permanent card from among them into your hand.
        // If this spell is the first spell you've cast this game, you gain 2 life.
        addCard(Zone.HAND, playerA, "First Contact"); // {1}{G}
        addCard(Zone.BATTLEFIELD, playerA, "Forest", 2);
        //
        addCard(Zone.LIBRARY, playerA, "Shock", 3); // nonpermanent cards to mill
        addCard(Zone.LIBRARY, playerA, "Silvercoat Lion"); // 2/2 permanent card to mill

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "First Contact");
        setChoice(playerA, "Silvercoat Lion"); // put permanent card into hand

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertLife(playerA, 20 + 2);
        assertHandCount(playerA, "Silvercoat Lion", 1);
        assertGraveyardCount(playerA, "Shock", 3);
        assertGraveyardCount(playerA, "First Contact", 1);
        assertLibraryCount(playerA, 0);
    }

    @Test
    public void test_NoPermanentMilled_GainsLife() {
        removeAllCardsFromLibrary(playerA);
        skipInitShuffling();

        // Mill four cards. You may put a permanent card from among them into your hand.
        // If this spell is the first spell you've cast this game, you gain 2 life.
        addCard(Zone.HAND, playerA, "First Contact"); // {1}{G}
        addCard(Zone.BATTLEFIELD, playerA, "Forest", 2);
        //
        addCard(Zone.LIBRARY, playerA, "Shock", 4); // only nonpermanent cards to mill

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "First Contact");
        // no permanent card among milled cards -> no choice dialog

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertLife(playerA, 20 + 2);
        assertHandCount(playerA, 0);
        assertGraveyardCount(playerA, "Shock", 4);
        assertGraveyardCount(playerA, "First Contact", 1);
    }

    @Test
    public void test_DeclinePermanent_GainsLife() {
        removeAllCardsFromLibrary(playerA);
        skipInitShuffling();

        // Mill four cards. You may put a permanent card from among them into your hand.
        // If this spell is the first spell you've cast this game, you gain 2 life.
        addCard(Zone.HAND, playerA, "First Contact"); // {1}{G}
        addCard(Zone.BATTLEFIELD, playerA, "Forest", 2);
        //
        addCard(Zone.LIBRARY, playerA, "Shock", 3); // nonpermanent cards to mill
        addCard(Zone.LIBRARY, playerA, "Silvercoat Lion"); // 2/2 permanent card (declined)

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "First Contact");
        setChoice(playerA, TestPlayer.CHOICE_SKIP); // decline putting Silvercoat Lion into hand

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertLife(playerA, 20 + 2);
        assertHandCount(playerA, 0);
        assertGraveyardCount(playerA, "Silvercoat Lion", 1);
        assertGraveyardCount(playerA, "Shock", 3);
        assertGraveyardCount(playerA, "First Contact", 1);
    }

    @Test
    public void test_EmptyLibrary_GainsLife() {
        removeAllCardsFromLibrary(playerA);
        skipInitShuffling();

        // Mill four cards. You may put a permanent card from among them into your hand.
        // If this spell is the first spell you've cast this game, you gain 2 life.
        addCard(Zone.HAND, playerA, "First Contact"); // {1}{G}
        addCard(Zone.BATTLEFIELD, playerA, "Forest", 2);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "First Contact");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertLife(playerA, 20 + 2);
        assertGraveyardCount(playerA, "First Contact", 1);
    }

    @Test
    public void test_PartialLibrary_PutPermanentInHand() {
        removeAllCardsFromLibrary(playerA);
        skipInitShuffling();

        // Mill four cards. You may put a permanent card from among them into your hand.
        // If this spell is the first spell you've cast this game, you gain 2 life.
        addCard(Zone.HAND, playerA, "First Contact"); // {1}{G}
        addCard(Zone.BATTLEFIELD, playerA, "Forest", 2);
        //
        addCard(Zone.LIBRARY, playerA, "Shock"); // nonpermanent card to mill
        addCard(Zone.LIBRARY, playerA, "Silvercoat Lion"); // 2/2 permanent card to mill

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "First Contact");
        setChoice(playerA, "Silvercoat Lion"); // put permanent card into hand

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertLife(playerA, 20 + 2);
        assertHandCount(playerA, "Silvercoat Lion", 1);
        assertGraveyardCount(playerA, "Shock", 1);
        assertGraveyardCount(playerA, "First Contact", 1);
        assertLibraryCount(playerA, 0);
    }

    @Test
    public void test_SecondSpell_NoLifeGain() {
        removeAllCardsFromLibrary(playerA);
        skipInitShuffling();

        // Mill four cards. You may put a permanent card from among them into your hand.
        // If this spell is the first spell you've cast this game, you gain 2 life.
        addCard(Zone.HAND, playerA, "First Contact"); // {1}{G}
        addCard(Zone.BATTLEFIELD, playerA, "Forest", 2);
        //
        addCard(Zone.HAND, playerA, "Memnite"); // {0}, artifact creature 1/1
        addCard(Zone.LIBRARY, playerA, "Shock", 5); // 1 drawn on turn 3, 4 milled

        // Turn 1: cast Memnite as playerA's first spell of the game
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Memnite");

        // Turn 3: First Contact is playerA's second spell of the game
        castSpell(3, PhaseStep.PRECOMBAT_MAIN, playerA, "First Contact");

        setStrictChooseMode(true);
        setStopAt(3, PhaseStep.BEGIN_COMBAT);
        execute();

        assertPermanentCount(playerA, "Memnite", 1);
        assertLife(playerA, 20);
        assertGraveyardCount(playerA, "Shock", 4);
        assertGraveyardCount(playerA, "First Contact", 1);
    }

    @Test
    public void test_OpponentCastFirst_GainsLife() {
        removeAllCardsFromLibrary(playerA);
        skipInitShuffling();

        // Mill four cards. You may put a permanent card from among them into your hand.
        // If this spell is the first spell you've cast this game, you gain 2 life.
        addCard(Zone.HAND, playerA, "First Contact"); // {1}{G}
        addCard(Zone.BATTLEFIELD, playerA, "Forest", 2);
        //
        addCard(Zone.HAND, playerB, "Memnite"); // {0}, artifact creature 1/1
        addCard(Zone.LIBRARY, playerA, "Shock", 5); // 1 drawn on turn 3, 4 milled

        // Turn 2: opponent casts a spell first
        castSpell(2, PhaseStep.PRECOMBAT_MAIN, playerB, "Memnite");

        // Turn 3: still playerA's first spell cast this game
        castSpell(3, PhaseStep.PRECOMBAT_MAIN, playerA, "First Contact");

        setStrictChooseMode(true);
        setStopAt(3, PhaseStep.BEGIN_COMBAT);
        execute();

        assertPermanentCount(playerB, "Memnite", 1);
        assertLife(playerA, 20 + 2);
        assertGraveyardCount(playerA, "Shock", 4);
        assertGraveyardCount(playerA, "First Contact", 1);
    }

    @Test
    public void test_SpellCastInResponse_GainsLife() {
        removeAllCardsFromLibrary(playerA);
        skipInitShuffling();

        // Mill four cards. You may put a permanent card from among them into your hand.
        // If this spell is the first spell you've cast this game, you gain 2 life.
        addCard(Zone.HAND, playerA, "First Contact"); // {1}{G}
        addCard(Zone.BATTLEFIELD, playerA, "Forest", 2);
        //
        // Shock deals 2 damage to any target.
        addCard(Zone.HAND, playerA, "Shock"); // {R}
        addCard(Zone.BATTLEFIELD, playerA, "Mountain");
        addCard(Zone.LIBRARY, playerA, "Shock", 4); // nonpermanent cards to mill

        // Cast First Contact first, then cast Shock in response before First Contact resolves
        activateManaAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Add {G}", 2); // pay First Contact with Forests only
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "First Contact");
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Shock", playerB);

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertLife(playerA, 20 + 2);
        assertLife(playerB, 20 - 2);
        assertGraveyardCount(playerA, "Shock", 1 + 4); // cast Shock + 4 milled
        assertGraveyardCount(playerA, "First Contact", 1);
    }

    @Test
    public void test_CopyOnStack_NoLifeGain() {
        removeAllCardsFromLibrary(playerA);
        skipInitShuffling();

        // Mill four cards. You may put a permanent card from among them into your hand.
        // If this spell is the first spell you've cast this game, you gain 2 life.
        addCard(Zone.HAND, playerA, "First Contact"); // {1}{G}
        addCard(Zone.BATTLEFIELD, playerA, "Forest", 2);
        //
        // {2}{U}: Copy target instant spell you control with mana value 2 or less. You may choose new targets for the copy.
        addCard(Zone.BATTLEFIELD, playerA, "Izzet Guildmage"); // 2/2
        addCard(Zone.BATTLEFIELD, playerA, "Island", 3);
        addCard(Zone.LIBRARY, playerA, "Shock", 8); // 4 milled by copy, 4 milled by original

        // Cast First Contact, then copy it on the stack (a copy is not cast)
        activateManaAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Add {G}", 2); // pay First Contact with Forests only
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "First Contact");
        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{2}{U}: Copy target instant spell", "First Contact");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertLife(playerA, 20 + 2); // only original gains life, not the copy
        assertGraveyardCount(playerA, "Shock", 4 + 4); // 4 milled by copy + 4 milled by original
        assertGraveyardCount(playerA, "First Contact", 1);
    }

    @Test
    public void test_RecastAfterRemand_NoLifeGain() {
        removeAllCardsFromLibrary(playerA);
        skipInitShuffling();

        // Mill four cards. You may put a permanent card from among them into your hand.
        // If this spell is the first spell you've cast this game, you gain 2 life.
        addCard(Zone.HAND, playerA, "First Contact"); // {1}{G}
        addCard(Zone.BATTLEFIELD, playerA, "Forest", 4); // {1}{G} x2
        //
        // Counter target spell. If that spell is countered this way, put it into its owner's hand instead of into that player's graveyard. Draw a card.
        addCard(Zone.HAND, playerB, "Remand"); // {1}{U}
        addCard(Zone.BATTLEFIELD, playerB, "Island", 2);
        addCard(Zone.LIBRARY, playerA, "Shock", 4); // nonpermanent cards to mill

        // First cast is countered back to hand by Remand
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "First Contact");
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerB, "Remand", "First Contact");
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);

        // Second cast of the same card is playerA's second spell of the game
        castSpell(1, PhaseStep.POSTCOMBAT_MAIN, playerA, "First Contact");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertLife(playerA, 20);
        assertGraveyardCount(playerA, "Shock", 4);
        assertGraveyardCount(playerA, "First Contact", 1);
    }

    @Test
    public void test_OpponentGainsControlOnStack_NoLifeGain() {
        removeAllCardsFromLibrary(playerB);
        skipInitShuffling();

        // Mill four cards. You may put a permanent card from among them into your hand.
        // If this spell is the first spell you've cast this game, you gain 2 life.
        addCard(Zone.HAND, playerA, "First Contact"); // {1}{G}
        addCard(Zone.BATTLEFIELD, playerA, "Forest", 2);
        //
        // Gain control of target spell. You may choose new targets for it.
        addCard(Zone.HAND, playerB, "Aethersnatch"); // {4}{U}{U}
        addCard(Zone.BATTLEFIELD, playerB, "Island", 6);
        addCard(Zone.LIBRARY, playerB, "Shock", 4); // nonpermanent cards to mill

        // playerA casts First Contact first; playerB gains control of it with Aethersnatch
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "First Contact");
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerB, "Aethersnatch", "First Contact");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        // First Contact resolves under playerB's control, who did not cast it
        assertLife(playerA, 20);
        assertLife(playerB, 20);
        assertGraveyardCount(playerB, "Shock", 4);
        assertGraveyardCount(playerA, "First Contact", 1);
    }
}
