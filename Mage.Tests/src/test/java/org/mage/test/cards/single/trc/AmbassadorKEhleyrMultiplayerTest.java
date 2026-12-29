package org.mage.test.cards.single.trc;

import mage.constants.PhaseStep;
import mage.constants.Zone;
import mage.counters.CounterType;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestCommander4Players;

/**
 * Ambassador K'Ehleyr {2}{W}
 * <p>
 * Vigilance
 * Parley — At the beginning of combat on your turn, each player reveals the top card of their library, then draws a card. For each nonland card revealed this way, put a +1/+1 counter on Ambassador K'Ehleyr.
 */
public class AmbassadorKEhleyrMultiplayerTest extends CardTestCommander4Players {

    @Test
    public void test_Parley_FourPlayers() {
        addCard(Zone.BATTLEFIELD, playerA, "Ambassador K'Ehleyr");
        skipInitShuffling();
        addCard(Zone.LIBRARY, playerA, "Shock", 2); // {this} deals 2 damage to any target
        addCard(Zone.LIBRARY, playerB, "Shock"); // {this} deals 2 damage to any target
        addCard(Zone.LIBRARY, playerC, "Forest");
        addCard(Zone.LIBRARY, playerD, "Shock"); // {this} deals 2 damage to any target

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        assertCounterCount("Ambassador K'Ehleyr", CounterType.P1P1, 3);
        assertHandCount(playerB, 1);
        assertHandCount(playerC, 1);
        assertHandCount(playerD, 1);
    }
}
