package org.mage.test.cards.single.trk;

import mage.constants.PhaseStep;
import mage.constants.Zone;
import mage.counters.CounterType;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestPlayerBase;

/**
 * Rutherford, Upgraded Ensign {2}{W}
 * <p>
 * When Rutherford enters, look at the top six cards of your library. You may reveal an artifact card from among them and put it into your hand. Put the rest on the bottom of your library in a random order.
 * Whenever you cast a Spacecraft spell, put a +1/+1 counter on target creature.
 */
public class RutherfordUpgradedEnsignTest extends CardTestPlayerBase {

    @Test
    public void test_LookAndCounter() {
        addCard(Zone.HAND, playerA, "Rutherford, Upgraded Ensign");
        addCard(Zone.BATTLEFIELD, playerA, "Plains", 3);
        addCard(Zone.BATTLEFIELD, playerA, "Forest", 3);
        addCard(Zone.BATTLEFIELD, playerA, "Memnite"); // 1/1
        skipInitShuffling();
        addCard(Zone.LIBRARY, playerA, "Exploration Broodship");

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Rutherford, Upgraded Ensign");
        setChoice(playerA, true);
        addTarget(playerA, "Exploration Broodship");
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Exploration Broodship");
        addTarget(playerA, "Memnite");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        assertPermanentCount(playerA, "Exploration Broodship", 1);
        assertCounterCount("Memnite", CounterType.P1P1, 1);
    }
}
