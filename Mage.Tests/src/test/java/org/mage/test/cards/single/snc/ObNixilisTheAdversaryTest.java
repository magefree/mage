package org.mage.test.cards.single.snc;

import mage.constants.PhaseStep;
import mage.constants.Zone;
import org.junit.Test;
import org.mage.test.player.TestPlayer;
import org.mage.test.serverside.base.CardTestCommander4Players;

/**
 * @author JayDi85
 */
public class ObNixilisTheAdversaryTest extends CardTestCommander4Players {

    @Test
    public void test_Plus1_EachOpponentDiscardsOrLosesLifeSimultaneously() {
        // +1: Each opponent loses 2 life unless they discard a card. If you control a Demon or Devil, you gain 2 life.
        addCard(Zone.BATTLEFIELD, playerA, "Ob Nixilis, the Adversary");
        addCard(Zone.BATTLEFIELD, playerA, "Forge Devil"); // Devil for +2 life
        //
        addCard(Zone.HAND, playerD, "Forest");
        addCard(Zone.HAND, playerD, "Island");
        //
        addCard(Zone.HAND, playerC, "Forest");
        addCard(Zone.HAND, playerC, "Island");
        //
        addCard(Zone.HAND, playerB, "Forest");

        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "+1:");
        // Opponents all choose before discards/life loss happen
        addTarget(playerD, "Forest"); // playerD discards
        addTarget(playerC, "Forest"); // playerC discards
        addTarget(playerB, TestPlayer.TARGET_SKIP); // playerB declines discard -> loses 2 life

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertGraveyardCount(playerD, "Forest", 1);
        assertHandCount(playerD, 2 - 1);
        assertLife(playerD, 20);
        assertGraveyardCount(playerC, "Forest", 1);
        assertHandCount(playerC, 2 - 1);
        assertLife(playerC, 20);
        assertHandCount(playerB, 1);
        assertLife(playerB, 20 - 2);
        assertLife(playerA, 20 + 2); // controls a Devil
    }
}
