package org.mage.test.cards.single.wth;

import mage.constants.PhaseStep;
import mage.constants.Zone;
import org.junit.Test;
import org.mage.test.player.TestPlayer;
import org.mage.test.serverside.base.CardTestPlayerBase;

/**
 * @author JayDi85
 */
public class FluxTest extends CardTestPlayerBase {

    @Test
    public void test_EachPlayerDiscardsAnyNumberAndDraws() {
        // Each player discards any number of cards, then draws that many cards.
        // Draw a card.
        addCard(Zone.HAND, playerA, "Flux"); // {2}{U}
        addCard(Zone.BATTLEFIELD, playerA, "Island", 3);
        //
        addCard(Zone.HAND, playerA, "Forest");
        addCard(Zone.HAND, playerA, "Mountain");
        addCard(Zone.HAND, playerA, "Plains");
        addCard(Zone.HAND, playerB, "Forest");
        addCard(Zone.HAND, playerB, "Mountain");

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Flux");
        addTarget(playerA, "Forest^Mountain"); // playerA chooses 2 cards to discard
        addTarget(playerB, "Forest"); // playerB chooses 1 card before discards happen

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertGraveyardCount(playerA, "Forest", 1);
        assertGraveyardCount(playerA, "Mountain", 1);
        assertGraveyardCount(playerB, "Forest", 1);
        assertHandCount(playerA, 3 - 2 + 2 + 1); // 3 - 2 discarded + 2 drawn + 1 extra draw
        assertHandCount(playerB, 2 - 1 + 1); // 2 - 1 discarded + 1 drawn
    }

    @Test
    public void test_PlayerDiscardsZero() {
        // Flux ruling:
        // Each player chooses how many cards they would like to discard. That number may be 0.
        // (2008-04-01)

        // Each player discards any number of cards, then draws that many cards.
        // Draw a card.
        addCard(Zone.HAND, playerA, "Flux"); // {2}{U}
        addCard(Zone.BATTLEFIELD, playerA, "Island", 3);
        //
        addCard(Zone.HAND, playerA, "Forest");
        addCard(Zone.HAND, playerB, "Forest");
        addCard(Zone.HAND, playerB, "Mountain");

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Flux");
        addTarget(playerA, TestPlayer.TARGET_SKIP); // playerA discards 0
        addTarget(playerB, "Forest"); // playerB discards 1

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertGraveyardCount(playerA, "Forest", 0);
        assertGraveyardCount(playerB, "Forest", 1);
        assertHandCount(playerA, 1 + 1); // kept Forest + 1 extra draw
        assertHandCount(playerB, 2 - 1 + 1); // 2 - 1 discarded + 1 drawn
    }
}
