package org.mage.test.cards.single.trk;

import mage.constants.PhaseStep;
import mage.constants.Zone;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestPlayerBase;

/**
 * Q, Stacking the Deck {2}{R}{R}
 * <p>
 * When Q enters, shuffle your library, then exile cards from the top of your library until you exile a nonland card. That nonland card gains "Exile a card from your hand: Create a copy of this card. You may cast the copy. Activate only during your turn and only if this card is exiled."
 */
public class QStackingTheDeckTest extends CardTestPlayerBase {

    @Test
    public void test_CastCopy() {
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 5);
        addCard(Zone.HAND, playerA, "Q, Stacking the Deck");
        addCard(Zone.HAND, playerA, "Grizzly Bears"); // {1}{G} 2/2
        removeAllCardsFromLibrary(playerA);
        addCard(Zone.LIBRARY, playerA, "Shock"); // {this} deals 2 damage to any target

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Q, Stacking the Deck");
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);
        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Exile a card from your hand");
        setChoice(playerA, "Grizzly Bears");
        setChoice(playerA, true);
        addTarget(playerA, playerB);

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        assertExileCount(playerA, "Shock", 1);
        assertExileCount(playerA, "Grizzly Bears", 1);
        assertLife(playerB, 18);
    }

    @Test
    public void test_PermanentCopy_NextTurn() {
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 4);
        addCard(Zone.BATTLEFIELD, playerA, "Forest", 8);
        addCard(Zone.HAND, playerA, "Q, Stacking the Deck");
        addCard(Zone.HAND, playerA, "Swamp", 3);
        removeAllCardsFromLibrary(playerA);
        addCard(Zone.LIBRARY, playerA, "Grizzly Bears"); // 2/2

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Q, Stacking the Deck");
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);
        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Exile a card from your hand");
        setChoice(playerA, "Swamp");
        setChoice(playerA, true);
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);
        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Exile a card from your hand");
        setChoice(playerA, "Swamp");
        setChoice(playerA, true);
        checkPlayableAbility("not playable", 2, PhaseStep.PRECOMBAT_MAIN, playerA, "Exile a card from your hand", false);
        checkPlayableAbility("not playable", 2, PhaseStep.PRECOMBAT_MAIN, playerB, "Exile a card from your hand", false);

        setStrictChooseMode(true);
        setStopAt(2, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        assertPermanentCount(playerA, "Grizzly Bears", 2);
        assertTokenCount(playerA, "Grizzly Bears", 2);
        assertExileCount(playerA, "Grizzly Bears", 1);
        assertExileCount(playerA, "Swamp", 2);
    }

    @Test
    public void test_Decline() {
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 4);
        addCard(Zone.HAND, playerA, "Q, Stacking the Deck");
        addCard(Zone.HAND, playerA, "Swamp");
        removeAllCardsFromLibrary(playerA);
        addCard(Zone.LIBRARY, playerA, "Memnite"); // 1/1

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Q, Stacking the Deck");
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);
        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Exile a card from your hand");
        setChoice(playerA, "Swamp");
        setChoice(playerA, false);

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        assertExileCount(playerA, "Memnite", 1);
        assertPermanentCount(playerA, "Memnite", 0);
    }
}
