package org.mage.test.cards.single.one;

import mage.constants.PhaseStep;
import mage.constants.Zone;
import mage.counters.CounterType;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestPlayerBase;

public class EvolvingAdaptiveTest extends CardTestPlayerBase {

    /**
     * The comparison is made again as the trigger resolves. The trigger
     * once added its counter even if Evolving Adaptive had grown in response.
     */
    @Test
    public void test_ComparisonRecheckedOnResolution() {
        // Enters with an oil counter; gets +1/+1 for each oil counter on it.
        // Whenever another creature you control enters, if that creature has greater power or
        // toughness than this creature, put an oil counter on this creature.
        addCard(Zone.HAND, playerA, "Evolving Adaptive"); // {G} 0/0
        addCard(Zone.HAND, playerA, "Grizzly Bears"); // {1}{G} 2/2
        addCard(Zone.HAND, playerA, "Centaur Courser"); // {2}{G} 3/3
        addCard(Zone.HAND, playerA, "Giant Growth"); // {G} +3/+3
        addCard(Zone.BATTLEFIELD, playerA, "Forest", 7);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Evolving Adaptive");
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);
        // 2/2 against a 1/1: the counter is added.
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Grizzly Bears");
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);
        // 3/3 against a 2/2 triggers, but the Adaptive is 5/5 by the time the trigger resolves.
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Centaur Courser");
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN, true);
        checkStackSize("trigger on the stack", 1, PhaseStep.PRECOMBAT_MAIN, playerA, 1);
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Giant Growth", "Evolving Adaptive");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        assertCounterCount(playerA, "Evolving Adaptive", CounterType.OIL, 2);
    }
}
