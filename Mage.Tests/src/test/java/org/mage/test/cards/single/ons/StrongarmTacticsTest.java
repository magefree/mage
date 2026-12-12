package org.mage.test.cards.single.ons;

import mage.constants.PhaseStep;
import mage.constants.Zone;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestPlayerBase;

/**
 * @author JayDi85
 */
public class StrongarmTacticsTest extends CardTestPlayerBase {

    @Test
    public void test_DiscardCreatureSavesLife_EmptyHandOrNoncreatureLosesLife() {
        // Each player discards a card. Then each player who didn't discard a creature card this way loses 4 life.
        addCard(Zone.HAND, playerA, "Strongarm Tactics"); // {1}{B}
        addCard(Zone.BATTLEFIELD, playerA, "Swamp", 2);
        addCard(Zone.HAND, playerA, "Grizzly Bears"); // creature -> no life loss
        // playerB has empty hand -> didn't discard a creature card -> loses 4 life

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Strongarm Tactics");
        addTarget(playerA, "Grizzly Bears");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertGraveyardCount(playerA, "Grizzly Bears", 1);
        assertLife(playerA, 20);
        assertLife(playerB, 20 - 4); // empty hand still loses 4 life
    }
}
