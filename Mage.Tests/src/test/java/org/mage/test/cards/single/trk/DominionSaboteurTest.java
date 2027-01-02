package org.mage.test.cards.single.trk;

import mage.constants.PhaseStep;
import mage.constants.Zone;
import mage.counters.CounterType;
import mage.filter.Filter;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestPlayerBase;

/**
 * Dominion Saboteur {4}{U}
 * <p>
 * You may have this creature enter as a copy of any artifact or creature on the battlefield, except it isn't legendary. If you do, it enters with additional counters on it equal to the same number and kinds of counters the copied permanent has on it.
 */
public class DominionSaboteurTest extends CardTestPlayerBase {

    @Test
    public void test_CopyWithCounters() {
        addCard(Zone.BATTLEFIELD, playerB, "Tumble Magnet");
        addCard(Zone.BATTLEFIELD, playerA, "Island", 5);
        addCard(Zone.HAND, playerA, "Dominion Saboteur");
        addCounters(1, PhaseStep.UPKEEP, playerB, "Tumble Magnet", CounterType.CHARGE, 2);
        addCounters(1, PhaseStep.UPKEEP, playerB, "Tumble Magnet", CounterType.QUEST, 1);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Dominion Saboteur");
        setChoice(playerA, true);
        setChoice(playerA, "Tumble Magnet");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        assertCounterCount(playerA, "Tumble Magnet", CounterType.CHARGE, 8);
        assertCounterCount(playerA, "Tumble Magnet", CounterType.QUEST, 1);
    }

    @Test
    public void test_CopyCreatureWithZeroToughness() {
        addCard(Zone.HAND, playerB, "Walking Ballista"); // {X}{X} 0/0
        addCard(Zone.BATTLEFIELD, playerB, "Island", 6);
        addCard(Zone.BATTLEFIELD, playerA, "Island", 5);
        addCard(Zone.HAND, playerA, "Dominion Saboteur");

        castSpell(2, PhaseStep.PRECOMBAT_MAIN, playerB, "Walking Ballista");
        setChoice(playerB, "X=3");
        castSpell(3, PhaseStep.PRECOMBAT_MAIN, playerA, "Dominion Saboteur");
        setChoice(playerA, true);
        setChoice(playerA, "Walking Ballista");

        setStrictChooseMode(true);
        setStopAt(3, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        assertCounterCount(playerA, "Walking Ballista", CounterType.P1P1, 3);
    }

    @Test
    public void test_CopyLegendary() {
        addCard(Zone.BATTLEFIELD, playerA, "Isamaru, Hound of Konda"); // 2/2
        addCard(Zone.BATTLEFIELD, playerA, "Island", 5);
        addCard(Zone.HAND, playerA, "Dominion Saboteur");
        addCounters(1, PhaseStep.UPKEEP, playerA, "Isamaru, Hound of Konda", CounterType.P1P1, 2);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Dominion Saboteur");
        setChoice(playerA, true);
        setChoice(playerA, "Isamaru, Hound of Konda");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        assertPermanentCount(playerA, "Isamaru, Hound of Konda", 2);
        assertPowerToughness(playerA, "Isamaru, Hound of Konda", 4, 4, Filter.ComparisonScope.All);
    }
}
