package org.mage.test.cards.single.ncc;

import mage.constants.PhaseStep;
import mage.constants.Zone;
import mage.counters.CounterType;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestPlayerBase;

/**
 * @author JayDi85
 */
public class BribeTakerTest extends CardTestPlayerBase {

    @Test
    public void test_MultipleCounterKinds_ChooseCounterOrPlusOne() {
        // Bribe Taker:
        // Bribe Taker counts the number of different kinds of counters on permanents, not the total
        // number of counters. For example, if a creature has two shield counters on it as Bribe Taker's
        // triggered ability resolves, Bribe Taker's controller may put only one counter on it, either a
        // +1/+1 counter or a shield counter.
        // (2022-04-29)

        // When this creature enters, for each kind of counter on permanents you control, you may put your
        // choice of a +1/+1 counter or a counter of that kind on this creature.
        addCard(Zone.HAND, playerA, "Bribe Taker"); // {5}{G}, 6/6
        addCard(Zone.BATTLEFIELD, playerA, "Forest", 6);
        //
        addCard(Zone.BATTLEFIELD, playerA, "Grizzly Bears"); // 2/2

        addCounters(1, PhaseStep.UPKEEP, playerA, "Grizzly Bears", CounterType.SHIELD, 2);
        addCounters(1, PhaseStep.UPKEEP, playerA, "Grizzly Bears", CounterType.DEATHTOUCH, 1);
        addCounters(1, PhaseStep.UPKEEP, playerA, "Grizzly Bears", CounterType.MENACE, 1);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Bribe Taker");
        setChoice(playerA, true); // put a deathtouch or +1/+1 counter -> yes
        setChoice(playerA, true); // choose deathtouch counter
        setChoice(playerA, false); // put a menace or +1/+1 counter -> no
        setChoice(playerA, true); // put a shield or +1/+1 counter -> yes (once despite two shield counters)
        setChoice(playerA, false); // choose +1/+1 counter instead of shield

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertCounterCount(playerA, "Bribe Taker", CounterType.DEATHTOUCH, 1);
        assertCounterCount(playerA, "Bribe Taker", CounterType.MENACE, 0);
        assertCounterCount(playerA, "Bribe Taker", CounterType.SHIELD, 0);
        assertCounterCount(playerA, "Bribe Taker", CounterType.P1P1, 1);
        assertPowerToughness(playerA, "Bribe Taker", 6 + 1, 6 + 1);
    }

    @Test
    public void test_NoCountersOnPermanents_NoCountersAdded() {
        // When this creature enters, for each kind of counter on permanents you control, you may put your
        // choice of a +1/+1 counter or a counter of that kind on this creature.
        addCard(Zone.HAND, playerA, "Bribe Taker"); // {5}{G}, 6/6
        addCard(Zone.BATTLEFIELD, playerA, "Forest", 6);
        //
        addCard(Zone.BATTLEFIELD, playerA, "Grizzly Bears"); // 2/2

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Bribe Taker");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertCounterCount(playerA, "Bribe Taker", CounterType.P1P1, 0);
        assertPowerToughness(playerA, "Bribe Taker", 6, 6);
    }
}
