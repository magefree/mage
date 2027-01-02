package org.mage.test.cards.single.sld;

import mage.constants.PhaseStep;
import mage.constants.Zone;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestPlayerBaseWithAIHelps;

/**
 * Deadpool, Trading Card {2}{B}{R} 5/3
 * <p>
 * As Deadpool enters, you may exchange his text box and another creature's.
 */
public class DeadpoolTradingCardAITest extends CardTestPlayerBaseWithAIHelps {

    @Test
    public void test_ExchangeWithAnotherDeadpool() {
        // each exchange gives one more "as enters" ability, possible bug: AI exchanges the same text boxes forever
        addCard(Zone.HAND, playerA, "Deadpool, Trading Card");
        addCard(Zone.BATTLEFIELD, playerA, "Swamp", 2);
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 2);
        addCard(Zone.BATTLEFIELD, playerB, "Deadpool, Trading Card");

        aiPlayPriority(1, PhaseStep.PRECOMBAT_MAIN, playerA);

        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertPermanentCount(playerA, "Deadpool, Trading Card", 1);
    }
}
