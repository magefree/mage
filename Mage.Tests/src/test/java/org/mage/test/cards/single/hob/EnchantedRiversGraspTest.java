package org.mage.test.cards.single.hob;

import mage.counters.CounterType;
import mage.constants.PhaseStep;
import mage.constants.Zone;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestPlayerBase;

/**
 * {@link mage.cards.e.EnchantedRiversGrasp Enchanted River's Grasp} {2}{U}
 * Enchantment — Aura
 * Enchant creature
 * When this Aura enters, tap enchanted creature and remove all counters from it.
 * Enchanted creature loses all abilities and doesn't untap during its controller's untap step.
 */
public class EnchantedRiversGraspTest extends CardTestPlayerBase {

    @Test
    public void test_TapsAndRemovesAllCounters() {
        setStrictChooseMode(true);

        addCard(Zone.BATTLEFIELD, playerB, "Grizzly Bears");
        addCounters(1, PhaseStep.UPKEEP, playerB, "Grizzly Bears", CounterType.P1P1, 2);
        addCard(Zone.HAND, playerA, "Enchanted River's Grasp");
        addCard(Zone.BATTLEFIELD, playerA, "Island", 3);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Enchanted River's Grasp", "Grizzly Bears");

        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertTapped("Grizzly Bears", true);
        assertCounterCount(playerB, "Grizzly Bears", CounterType.P1P1, 0);
    }
}
