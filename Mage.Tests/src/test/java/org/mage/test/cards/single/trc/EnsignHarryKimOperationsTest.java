package org.mage.test.cards.single.trc;

import mage.constants.PhaseStep;
import mage.constants.Zone;
import mage.counters.CounterType;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestPlayerBase;

/**
 * Ensign Harry Kim, Operations {1}{W}
 * <p>
 * Whenever another creature you control enters, if it has greater power than Ensign Kim, put a +1/+1 counter on Ensign Kim.
 * {2}, Remove two +1/+1 counters from among creatures you control: Draw a card.
 */
public class EnsignHarryKimOperationsTest extends CardTestPlayerBase {

    @Test
    public void test_GreaterPower() {
        addCard(Zone.BATTLEFIELD, playerA, "Ensign Harry Kim, Operations");
        addCard(Zone.HAND, playerA, "Memnite"); // {0} 1/1
        addCard(Zone.HAND, playerA, "Grizzly Bears"); // {1}{G} 2/2
        addCard(Zone.BATTLEFIELD, playerA, "Forest", 2);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Memnite");
        castSpell(1, PhaseStep.POSTCOMBAT_MAIN, playerA, "Grizzly Bears");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertCounterCount("Ensign Harry Kim, Operations", CounterType.P1P1, 1);
    }
}
