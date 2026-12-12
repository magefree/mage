package org.mage.test.cards.single.msc;

import mage.constants.PhaseStep;
import mage.constants.Zone;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestPlayerBase;

/**
 * Reed Richards, Smartest Man
 * Reach
 * You have no maximum hand size.
 * The first time you would draw a card each turn except the first card you draw during each of your draw steps,
 * you draw four cards instead.
 * <p>
 * Scryfall lists no rulings for this card, so the expected behaviour comes from the comprehensive rules.
 * <p>
 * 121.2
 * Cards may only be drawn one at a time. If a player is instructed to draw multiple cards, that player performs
 * that many individual card draws. That is why only the first of those draws is replaced.
 * <p>
 * 504.1
 * The first card drawn in a draw step comes from a turn-based action of the active player. It is the card the
 * ability excepts, so it is drawn normally and it still leaves the once per turn replacement available.
 * <p>
 * 614.5
 * A replacement effect doesn't invoke itself repeatedly, so the four cards drawn by the replacement are not
 * replaced again.
 * <p>
 * 402.2
 * A player normally discards down to seven cards during their cleanup step. With no maximum hand size there is
 * nothing to discard.
 *
 * @author DarioBarrabinoDev
 */
public class ReedRichardsSmartestManTest extends CardTestPlayerBase {

    @Test
    public void test_DrawStep_FirstCardIsNotReplaced() {
        addCard(Zone.BATTLEFIELD, playerA, "Reed Richards, Smartest Man");

        playerA.getLibrary().clear();
        addCard(Zone.LIBRARY, playerA, "Island", 20);
        skipInitShuffling();

        setStrictChooseMode(true);
        setStopAt(3, PhaseStep.PRECOMBAT_MAIN); // playerA skips the draw on turn 1, so only turn 3 draws
        execute();

        assertHandCount(playerA, 1);
        assertLibraryCount(playerA, 20 - 1);
    }

    @Test
    public void test_MainPhase_FirstDrawBecomesFour() {
        addCard(Zone.BATTLEFIELD, playerA, "Reed Richards, Smartest Man");
        addCard(Zone.BATTLEFIELD, playerA, "Island", 2);
        //
        addCard(Zone.HAND, playerA, "Think Twice"); // {1}{U}, draw a card

        playerA.getLibrary().clear();
        addCard(Zone.LIBRARY, playerA, "Island", 20);
        skipInitShuffling();

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Think Twice");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertHandCount(playerA, 4);
        assertLibraryCount(playerA, 20 - 4);
        assertGraveyardCount(playerA, "Think Twice", 1);
    }

    @Test
    public void test_MainPhase_OnlyOnceEachTurn() {
        addCard(Zone.BATTLEFIELD, playerA, "Reed Richards, Smartest Man");
        addCard(Zone.BATTLEFIELD, playerA, "Island", 4);
        //
        addCard(Zone.HAND, playerA, "Think Twice", 2); // {1}{U}, draw a card

        playerA.getLibrary().clear();
        addCard(Zone.LIBRARY, playerA, "Island", 20);
        skipInitShuffling();

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Think Twice");
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Think Twice");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertHandCount(playerA, 4 + 1); // the second draw of the turn is a normal one
        assertLibraryCount(playerA, 20 - 5);
    }

    @Test
    public void test_DrawTwoAtOnce_OnlyFirstDrawIsReplaced() {
        addCard(Zone.BATTLEFIELD, playerA, "Reed Richards, Smartest Man");
        addCard(Zone.BATTLEFIELD, playerA, "Island", 3);
        //
        addCard(Zone.HAND, playerA, "Divination"); // {2}{U}, draw two cards

        playerA.getLibrary().clear();
        addCard(Zone.LIBRARY, playerA, "Island", 20);
        skipInitShuffling();

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Divination");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertHandCount(playerA, 4 + 1);
        assertLibraryCount(playerA, 20 - 5);
    }

    @Test
    public void test_DrawStep_SecondDrawInSameStepBecomesFour() {
        addCard(Zone.BATTLEFIELD, playerA, "Reed Richards, Smartest Man");
        addCard(Zone.BATTLEFIELD, playerA, "Island", 2);
        //
        addCard(Zone.HAND, playerA, "Think Twice"); // {1}{U}, draw a card

        playerA.getLibrary().clear();
        addCard(Zone.LIBRARY, playerA, "Island", 20);
        skipInitShuffling();

        castSpell(3, PhaseStep.DRAW, playerA, "Think Twice"); // after the excepted turn-based draw

        setStrictChooseMode(true);
        setStopAt(3, PhaseStep.PRECOMBAT_MAIN);
        execute();

        assertHandCount(playerA, 1 + 4);
        assertLibraryCount(playerA, 20 - 5);
    }

    @Test
    public void test_OpponentTurn_FirstDrawBecomesFour() {
        addCard(Zone.BATTLEFIELD, playerA, "Reed Richards, Smartest Man");
        addCard(Zone.BATTLEFIELD, playerA, "Island", 2);
        //
        addCard(Zone.HAND, playerA, "Think Twice"); // {1}{U}, draw a card

        playerA.getLibrary().clear();
        addCard(Zone.LIBRARY, playerA, "Island", 20);
        skipInitShuffling();

        castSpell(2, PhaseStep.PRECOMBAT_MAIN, playerA, "Think Twice"); // playerA has no draw step on turn 2

        setStrictChooseMode(true);
        setStopAt(2, PhaseStep.END_TURN);
        execute();

        assertHandCount(playerA, 4);
        assertLibraryCount(playerA, 20 - 4);
    }

    @Test
    public void test_OpponentDraws_AreNotReplaced() {
        addCard(Zone.BATTLEFIELD, playerA, "Reed Richards, Smartest Man");
        //
        addCard(Zone.BATTLEFIELD, playerB, "Island", 2);
        addCard(Zone.HAND, playerB, "Think Twice"); // {1}{U}, draw a card

        playerB.getLibrary().clear();
        addCard(Zone.LIBRARY, playerB, "Island", 20);
        skipInitShuffling();

        castSpell(2, PhaseStep.PRECOMBAT_MAIN, playerB, "Think Twice");

        setStrictChooseMode(true);
        setStopAt(2, PhaseStep.END_TURN);
        execute();

        assertHandCount(playerB, 1 + 1); // draw step plus Think Twice
        assertLibraryCount(playerB, 20 - 2);
    }

    @Test
    public void test_Blink_DoesNotResetTheOncePerTurn() {
        addCard(Zone.BATTLEFIELD, playerA, "Reed Richards, Smartest Man");
        addCard(Zone.BATTLEFIELD, playerA, "Island", 5);
        //
        addCard(Zone.HAND, playerA, "Think Twice", 2); // {1}{U}, draw a card
        addCard(Zone.HAND, playerA, "Essence Flux"); // {U}, exile target creature you control, then return it

        playerA.getLibrary().clear();
        addCard(Zone.LIBRARY, playerA, "Island", 20);
        skipInitShuffling();

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Think Twice");
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Essence Flux", "Reed Richards, Smartest Man");
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Think Twice");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertPermanentCount(playerA, "Reed Richards, Smartest Man", 1);
        assertHandCount(playerA, 4 + 1); // the new object still shares the draws already made this turn
        assertLibraryCount(playerA, 20 - 5);
    }

    @Test
    public void test_Copy_AppliesForTheCopyController() {
        addCard(Zone.BATTLEFIELD, playerA, "Reed Richards, Smartest Man");
        //
        addCard(Zone.BATTLEFIELD, playerB, "Island", 6);
        addCard(Zone.HAND, playerB, "Clone"); // {3}{U}, enters as a copy of any creature on the battlefield
        addCard(Zone.HAND, playerB, "Think Twice"); // {1}{U}, draw a card

        playerB.getLibrary().clear();
        addCard(Zone.LIBRARY, playerB, "Island", 20);
        skipInitShuffling();

        castSpell(2, PhaseStep.PRECOMBAT_MAIN, playerB, "Clone");
        setChoice(playerB, true); // use the copy effect
        setChoice(playerB, "Reed Richards, Smartest Man");
        castSpell(2, PhaseStep.POSTCOMBAT_MAIN, playerB, "Think Twice"); // after the copy is on the battlefield

        setStrictChooseMode(true);
        setStopAt(2, PhaseStep.END_TURN);
        execute();

        assertPermanentCount(playerB, "Reed Richards, Smartest Man", 1);
        assertGraveyardCount(playerB, "Think Twice", 1);
        assertHandCount(playerB, 1 + 4); // excepted draw step card plus the replaced Think Twice draw
        assertLibraryCount(playerB, 20 - 5);
    }

    @Test
    public void test_NoMaximumHandSize() {
        addCard(Zone.BATTLEFIELD, playerA, "Reed Richards, Smartest Man");
        addCard(Zone.HAND, playerA, "Island", 10);

        playerA.getLibrary().clear();
        addCard(Zone.LIBRARY, playerA, "Island", 20);
        skipInitShuffling();

        setStrictChooseMode(true);
        setStopAt(2, PhaseStep.UPKEEP); // after the cleanup step of turn 1
        execute();

        assertHandCount(playerA, 10);
        assertGraveyardCount(playerA, 0);
    }
}
