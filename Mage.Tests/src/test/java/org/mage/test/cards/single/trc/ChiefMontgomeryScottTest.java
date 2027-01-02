package org.mage.test.cards.single.trc;

import mage.constants.PhaseStep;
import mage.constants.Zone;
import mage.counters.CounterType;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestPlayerBase;

/**
 * Chief Montgomery Scott {2}{G}{U}
 * <p>
 * Strange new worlds — {6}, {T}: You may put a creature or Spacecraft card from your hand onto the battlefield. It enters with X additional +1/+1 counters on it if it's a creature and X additional charge counters on it if it's a Spacecraft, where X is the number of differently named lands you control.
 */
public class ChiefMontgomeryScottTest extends CardTestPlayerBase {

    @Test
    public void test_Creature() {
        addCard(Zone.BATTLEFIELD, playerA, "Chief Montgomery Scott");
        addCard(Zone.BATTLEFIELD, playerA, "Forest", 6);
        addCard(Zone.HAND, playerA, "Memnite"); // {0} 1/1

        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "<i>Strange new worlds</i>");
        setChoice(playerA, "Memnite");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        assertCounterCount("Memnite", CounterType.P1P1, 1);
        assertCounterCount("Memnite", CounterType.CHARGE, 0);
    }

    @Test
    public void test_Spacecraft() {
        addCard(Zone.BATTLEFIELD, playerA, "Chief Montgomery Scott");
        addCard(Zone.BATTLEFIELD, playerA, "Forest", 5);
        addCard(Zone.BATTLEFIELD, playerA, "Island");
        addCard(Zone.HAND, playerA, "Borg Scout Sphere"); // {2}{U}

        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "<i>Strange new worlds</i>");
        setChoice(playerA, "Borg Scout Sphere");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        assertCounterCount("Borg Scout Sphere", CounterType.CHARGE, 2);
        assertCounterCount("Borg Scout Sphere", CounterType.P1P1, 0);
    }
}
