package org.mage.test.cards.single.ice;

import mage.constants.PhaseStep;
import mage.constants.Zone;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestPlayerBase;

/**
 * @author JayDi85
 */
public class PoxTest extends CardTestPlayerBase {

    @Test
    public void test_DiscardAndSacrificeAreSeparateEvents() {
        removeAllCardsFromHand(playerB);

        // Each player loses a third of their life, then discards a third of the cards in their hand, then sacrifices
        // a third of the creatures they control, then sacrifices a third of the lands they control.
        addCard(Zone.HAND, playerA, "Pox"); // {B}{B}{B}
        addCard(Zone.BATTLEFIELD, playerA, "Swamp", 3);
        addCard(Zone.HAND, playerA, "Forest", 3);
        addCard(Zone.BATTLEFIELD, playerA, "Grizzly Bears", 2);
        //
        // Whenever one or more land cards are put into your graveyard from anywhere, you gain 2 life.
        addCard(Zone.BATTLEFIELD, playerA, "Titania, Voice of Gaea");

        // discard a land and sacrifice a land are two different events, so two triggers
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Pox");
        addTarget(playerA, "Forest"); // discard
        addTarget(playerA, "Grizzly Bears"); // sacrifice creature
        addTarget(playerA, "Swamp"); // sacrifice land
        setChoice(playerA, "Whenever one or more land cards"); // triggers order

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertGraveyardCount(playerA, "Forest", 1);
        assertGraveyardCount(playerA, "Swamp", 1);
        assertGraveyardCount(playerA, "Grizzly Bears", 1);
        assertLife(playerA, 20 - 7 + 2 + 2);
    }

    @Test
    public void test_EachPlayerDiscardsAndSacrificesSimultaneously() {
        // Pox ruling:
        // Each part of Pox's effect is processed separately. For each part, first the player whose turn it is
        // makes all necessary choices (such as which cards to discard), then each other player in turn order
        // chooses, then the actions happen at the same time. Then Pox's effect moves to the next stage.
        // (2007-09-16)

        // Each player loses a third of their life, then discards a third of the cards in their hand, then sacrifices
        // a third of the creatures they control of their choice, then sacrifices a third of the lands they control
        // of their choice. Round up each time.
        addCard(Zone.HAND, playerA, "Pox"); // {B}{B}{B}
        addCard(Zone.BATTLEFIELD, playerA, "Swamp", 3);
        addCard(Zone.HAND, playerA, "Forest", 2);
        addCard(Zone.HAND, playerA, "Island");
        addCard(Zone.BATTLEFIELD, playerA, "Grizzly Bears", 2);
        //
        addCard(Zone.HAND, playerB, "Forest", 2);
        addCard(Zone.HAND, playerB, "Island");
        addCard(Zone.BATTLEFIELD, playerB, "Grizzly Bears", 2);
        addCard(Zone.BATTLEFIELD, playerB, "Plains", 3);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Pox");
        addTarget(playerA, "Forest"); // playerA discards 1 of 3
        addTarget(playerB, "Forest"); // playerB discards 1 of 3 simultaneously
        addTarget(playerA, "Grizzly Bears"); // playerA sacrifices 1 of 2 creatures
        addTarget(playerB, "Grizzly Bears"); // playerB sacrifices 1 of 2 creatures simultaneously
        addTarget(playerA, "Swamp"); // playerA sacrifices 1 of 3 lands
        addTarget(playerB, "Plains"); // playerB sacrifices 1 of 3 lands simultaneously

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertLife(playerA, 20 - 7); // ceil(20 / 3) = 7
        assertLife(playerB, 20 - 7);
        assertGraveyardCount(playerA, "Forest", 1);
        assertGraveyardCount(playerB, "Forest", 1);
        assertHandCount(playerA, 3 - 1);
        assertHandCount(playerB, 3 - 1);
        assertPermanentCount(playerA, "Grizzly Bears", 2 - 1);
        assertPermanentCount(playerB, "Grizzly Bears", 2 - 1);
        assertPermanentCount(playerA, "Swamp", 3 - 1);
        assertPermanentCount(playerB, "Plains", 3 - 1);
    }
}
