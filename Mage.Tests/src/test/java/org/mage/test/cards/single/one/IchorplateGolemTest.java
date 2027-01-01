package org.mage.test.cards.single.one;

import mage.constants.PhaseStep;
import mage.constants.Zone;
import mage.counters.CounterType;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestPlayerBase;

/**
 * @author JayDi85
 */
public class IchorplateGolemTest extends CardTestPlayerBase {

    @Test
    public void test_CreatureEntersWithOilCounters_AddsOilCounter() {
        // Whenever a creature you control enters, if it has one or more oil counters on it,
        // put an oil counter on it.
        // Creatures you control with oil counters on them get +1/+1.
        addCard(Zone.BATTLEFIELD, playerA, "Ichorplate Golem");
        // This creature enters with two oil counters on it.
        addCard(Zone.HAND, playerA, "Axiom Engraver"); // {1}{R}
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 2);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Axiom Engraver");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        assertCounterCount(playerA, "Axiom Engraver", CounterType.OIL, 2 + 1);
    }

    @Test
    public void test_OilCountersRemovedInResponse_InterveningIfDoesNothing() {
        // Ichorplate Golem
        // The first ability will check to see if a creature has any oil counters on it at the
        // moment it entered the battlefield. If it doesn't, the ability won't trigger at all. This
        // means that if the creature doesn't enter the battlefield with oil counters on it, there
        // isn't an opportunity to put oil counters on it after it has already entered to get
        // Ichorplate Golem's first ability to trigger. If the ability does trigger, it will check
        // again as it tries to resolve. If the creature has no oil counters on it at that time,
        // the ability will do nothing.
        // (2023-02-04)

        // Whenever a creature you control enters, if it has one or more oil counters on it,
        // put an oil counter on it.
        addCard(Zone.BATTLEFIELD, playerA, "Ichorplate Golem");
        // This creature enters with two oil counters on it.
        addCard(Zone.HAND, playerA, "Axiom Engraver"); // {1}{R}
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 2);
        //
        // Sacrifice this creature: Remove all counters from target permanent.
        addCard(Zone.BATTLEFIELD, playerB, "Vampire Hexmage");

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Axiom Engraver");
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN, 1); // Axiom Engraver enters; Ichorplate Golem trigger on stack
        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerB, "Sacrifice {this}: Remove all counters", "Axiom Engraver");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        assertCounterCount(playerA, "Axiom Engraver", CounterType.OIL, 0);
    }
}
