package org.mage.test.cards.single.trc;

import mage.constants.PhaseStep;
import mage.constants.Zone;
import mage.counters.CounterType;
import org.junit.Test;
import org.mage.test.player.TestPlayer;
import org.mage.test.serverside.base.CardTestCommander4Players;

/**
 * Unification {3}{W}{U}
 * <p>
 * (As this Saga enters and after your draw step, add a lore counter. Sacrifice after III.)
 * I — The owner of up to one target creature draws two cards, then shuffles that creature into their library.
 * II — You may put a Spacecraft card from your hand or graveyard onto the battlefield.
 * III — You and target opponent each draw two cards.
 */
public class UnificationMultiplayerTest extends CardTestCommander4Players {

    @Test
    public void test_ThirdChapter() {
        addCard(Zone.BATTLEFIELD, playerA, "Unification");
        addCounters(1, PhaseStep.UPKEEP, playerA, "Unification", CounterType.LORE, 1);
        addCard(Zone.BATTLEFIELD, playerD, "Hill Giant"); // 3/3

        addTarget(playerA, TestPlayer.TARGET_SKIP);
        addTarget(playerA, playerC);

        setStrictChooseMode(true);
        setStopAt(5, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        assertHandCount(playerA, 4);
        assertHandCount(playerC, 3);
        assertHandCount(playerB, 1);
        assertHandCount(playerD, 1);
    }
}
