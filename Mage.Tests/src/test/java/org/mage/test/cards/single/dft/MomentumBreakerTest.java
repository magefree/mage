package org.mage.test.cards.single.dft;

import mage.constants.PhaseStep;
import mage.constants.Zone;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestCommander4Players;

/**
 * @author JayDi85
 */
public class MomentumBreakerTest extends CardTestCommander4Players {

    @Test
    public void test_Enters_OpponentsSacrificeOrDiscardSimultaneously() {
        // When this enchantment enters, each opponent sacrifices a creature or Vehicle of their choice.
        // Each opponent who can't discards a card.
        addCard(Zone.HAND, playerA, "Momentum Breaker"); // {1}{B}
        addCard(Zone.BATTLEFIELD, playerA, "Swamp", 2);
        //
        addCard(Zone.BATTLEFIELD, playerD, "Grizzly Bears"); // sacrifices creature, does not discard
        addCard(Zone.HAND, playerD, "Forest");
        //
        addCard(Zone.HAND, playerC, "Forest"); // no creature/Vehicle -> discards
        addCard(Zone.HAND, playerC, "Island");
        //
        addCard(Zone.HAND, playerB, "Forest"); // no creature/Vehicle -> discards simultaneously with playerC
        addCard(Zone.HAND, playerB, "Island");

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Momentum Breaker");
        setChoice(playerD, "Grizzly Bears"); // playerD sacrifices
        addTarget(playerC, "Forest"); // playerC chooses discard
        addTarget(playerB, "Forest"); // playerB chooses discard before discards happen

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertPermanentCount(playerD, "Grizzly Bears", 0);
        assertGraveyardCount(playerD, "Grizzly Bears", 1);
        assertHandCount(playerD, 1); // did not discard
        assertGraveyardCount(playerC, "Forest", 1);
        assertHandCount(playerC, 2 - 1);
        assertGraveyardCount(playerB, "Forest", 1);
        assertHandCount(playerB, 2 - 1);
    }
}
