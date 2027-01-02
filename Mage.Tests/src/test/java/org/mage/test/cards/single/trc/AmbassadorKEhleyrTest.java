package org.mage.test.cards.single.trc;

import mage.constants.PhaseStep;
import mage.constants.Zone;
import mage.counters.CounterType;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestPlayerBase;

/**
 * Ambassador K'Ehleyr {2}{W}
 * <p>
 * Vigilance
 * Parley — At the beginning of combat on your turn, each player reveals the top card of their library, then draws a card. For each nonland card revealed this way, put a +1/+1 counter on Ambassador K'Ehleyr.
 */
public class AmbassadorKEhleyrTest extends CardTestPlayerBase {

    @Test
    public void test_Parley() {
        addCard(Zone.BATTLEFIELD, playerA, "Ambassador K'Ehleyr");
        skipInitShuffling();
        addCard(Zone.LIBRARY, playerA, "Forest");
        addCard(Zone.LIBRARY, playerB, "Shock"); // {this} deals 2 damage to any target

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        assertCounterCount("Ambassador K'Ehleyr", CounterType.P1P1, 1);
        assertHandCount(playerA, "Forest", 1);
        assertHandCount(playerB, "Shock", 1);
    }
}
