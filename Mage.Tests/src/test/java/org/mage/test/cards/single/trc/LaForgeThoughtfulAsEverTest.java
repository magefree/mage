package org.mage.test.cards.single.trc;

import mage.constants.PhaseStep;
import mage.constants.Zone;
import mage.counters.CounterType;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestPlayerBase;

import java.util.stream.*;

import static org.junit.Assert.*;

/**
 * La Forge, Thoughtful as Ever {3}{U}
 * <p>
 * {T}: For each permanent you control that you've put a counter on this turn, create a 1/1 blue Faerie creature token with flying.
 */
public class LaForgeThoughtfulAsEverTest extends CardTestPlayerBase {

    @Test
    public void test_CountPermanentOnce() {
        addCard(Zone.BATTLEFIELD, playerA, "La Forge, Thoughtful as Ever");
        addCard(Zone.BATTLEFIELD, playerA, "Grizzly Bears"); // 2/2
        addCard(Zone.BATTLEFIELD, playerA, "Forest", 8);
        addCard(Zone.HAND, playerA, "Increasing Savagery", 2); // {2}{G}{G}

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Increasing Savagery", "Grizzly Bears");
        castSpell(1, PhaseStep.POSTCOMBAT_MAIN, playerA, "Increasing Savagery", "Grizzly Bears");
        waitStackResolved(1, PhaseStep.POSTCOMBAT_MAIN);
        activateAbility(1, PhaseStep.POSTCOMBAT_MAIN, playerA, "{T}: For each permanent");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertCounterCount("Grizzly Bears", CounterType.P1P1, 10);
        assertPermanentCount(playerA, "Faerie Token", 1);
    }

    @Test
    public void test_EntersWithCounters() {
        addCard(Zone.BATTLEFIELD, playerA, "La Forge, Thoughtful as Ever");
        addCard(Zone.BATTLEFIELD, playerA, "Forest");
        addCard(Zone.HAND, playerA, "Servant of the Scale"); // {G} 0/0

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Servant of the Scale");
        activateAbility(1, PhaseStep.POSTCOMBAT_MAIN, playerA, "{T}: For each permanent");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertCounterCount("Servant of the Scale", CounterType.P1P1, 1);
        assertPermanentCount(playerA, "Faerie Token", 1);
    }

    @Test
    public void test_TokenEntersWithCounters() {
        addCard(Zone.BATTLEFIELD, playerA, "La Forge, Thoughtful as Ever");
        addCard(Zone.BATTLEFIELD, playerA, "Jean-Luc, Mon Capitaine"); // 5/3 flying
        addCard(Zone.BATTLEFIELD, playerA, "Bitterblossom");

        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: For each");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertPermanentCount(playerA, "Faerie Rogue Token", 1);
        assertCounterCount(playerA, "Faerie Rogue Token", CounterType.P1P1, 3);
        assertPermanentCount(playerA, "Faerie Token", 1);
    }

    @Test
    public void test_CountersFromOpponent() {
        addCard(Zone.BATTLEFIELD, playerA, "La Forge, Thoughtful as Ever");
        addCard(Zone.BATTLEFIELD, playerA, "Grizzly Bears"); // 2/2
        addCard(Zone.BATTLEFIELD, playerB, "Forest", 4);
        addCard(Zone.HAND, playerB, "Increasing Savagery"); // {2}{G}{G}

        castSpell(2, PhaseStep.PRECOMBAT_MAIN, playerB, "Increasing Savagery", "Grizzly Bears");
        activateAbility(2, PhaseStep.POSTCOMBAT_MAIN, playerA, "{T}: For each permanent");

        setStrictChooseMode(true);
        setStopAt(2, PhaseStep.END_TURN);
        execute();

        assertCounterCount("Grizzly Bears", CounterType.P1P1, 5);
        assertPermanentCount(playerA, "Faerie Token", 0);
    }

    @Test
    public void test_OtherPermanents() {
        addCard(Zone.BATTLEFIELD, playerA, "La Forge, Thoughtful as Ever");
        addCard(Zone.BATTLEFIELD, playerA, "Plains", 1);

        addCard(Zone.BATTLEFIELD, playerB, "Hill Giant"); // 3/3

        runCode("check", 1, PhaseStep.PRECOMBAT_MAIN, playerA, (i, p, g) -> getPermanent("Plains", playerA).addCounters(CounterType.CHARGE.createInstance(1), playerA.getId(), null, g));

        runCode("check", 1, PhaseStep.PRECOMBAT_MAIN, playerA, (i, p, g) -> getPermanent("La Forge, Thoughtful as Ever", playerA).addCounters(CounterType.P1P1.createInstance(1), playerA.getId(), null, g));

        runCode("check", 1, PhaseStep.PRECOMBAT_MAIN, playerA, (i, p, g) -> getPermanent("Hill Giant", playerB).addCounters(CounterType.M1M1.createInstance(), playerA.getId(), null, g));
        activateAbility(1, PhaseStep.POSTCOMBAT_MAIN, playerA, "{T}: For each");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertPermanentCount(playerA, "Faerie Token", 2);
    }
}
