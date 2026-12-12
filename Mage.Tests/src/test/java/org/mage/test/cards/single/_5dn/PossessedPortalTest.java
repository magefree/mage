package org.mage.test.cards.single._5dn;

import mage.constants.PhaseStep;
import mage.constants.Zone;
import org.junit.Test;
import org.mage.test.player.TestPlayer;
import org.mage.test.serverside.base.CardTestPlayerBase;

/**
 * @author JayDi85
 */
public class PossessedPortalTest extends CardTestPlayerBase {

    @Test
    public void test_EndStep_EachPlayerDiscardsSimultaneously() {
        // If a player would draw a card, that player skips that draw instead.
        // At the beginning of each end step, each player sacrifices a permanent of their choice unless they discard a card.
        addCard(Zone.BATTLEFIELD, playerA, "Possessed Portal");
        addCard(Zone.HAND, playerA, "Forest");
        addCard(Zone.HAND, playerA, "Island");
        //
        addCard(Zone.HAND, playerB, "Forest");
        addCard(Zone.HAND, playerB, "Island");

        addTarget(playerA, "Forest"); // playerA discards
        addTarget(playerB, "Forest"); // playerB discards before discards happen

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.CLEANUP);
        execute();

        assertPermanentCount(playerA, "Possessed Portal", 1);
        assertGraveyardCount(playerA, "Forest", 1);
        assertGraveyardCount(playerB, "Forest", 1);
        assertHandCount(playerA, 2 - 1);
        assertHandCount(playerB, 2 - 1);
    }

    @Test
    public void test_EndStep_SacrificeWhenNotDiscarding() {
        // If a player would draw a card, that player skips that draw instead.
        // At the beginning of each end step, each player sacrifices a permanent of their choice unless they discard a card.
        addCard(Zone.BATTLEFIELD, playerA, "Possessed Portal");
        addCard(Zone.HAND, playerA, "Forest");
        //
        addCard(Zone.BATTLEFIELD, playerB, "Grizzly Bears");
        addCard(Zone.HAND, playerB, "Forest");

        addTarget(playerA, "Forest"); // playerA discards
        addTarget(playerB, TestPlayer.TARGET_SKIP); // playerB declines discard
        addTarget(playerB, "Grizzly Bears"); // playerB sacrifices instead

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.CLEANUP);
        execute();

        assertGraveyardCount(playerA, "Forest", 1);
        assertHandCount(playerA, 1 - 1);
        assertPermanentCount(playerB, "Grizzly Bears", 0);
        assertGraveyardCount(playerB, "Grizzly Bears", 1);
        assertHandCount(playerB, 1);
    }
}
