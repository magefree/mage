package org.mage.test.cards.single.ecl;

import mage.constants.PhaseStep;
import mage.constants.Zone;
import mage.counters.CounterType;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestPlayerBase;

public class TwinflameTravelersTest extends CardTestPlayerBase {

    // Flying
    // If a triggered ability of another Elemental you control triggers, it triggers an additional time.
    private static final String twinflame = "Twinflame Travelers";

    @Test
    public void test_NoncreatureElemental() {
        addCard(Zone.BATTLEFIELD, playerA, twinflame);
        // Kindred Enchantment - Elemental
        // Whenever you draw a card, you may put a hoofprint counter on Hoofprints of the Stag.
        addCard(Zone.BATTLEFIELD, playerA, "Hoofprints of the Stag");
        //
        // Draw a card.
        addCard(Zone.HAND, playerA, "Reach Through Mists"); // {U}
        addCard(Zone.BATTLEFIELD, playerA, "Island");

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Reach Through Mists");
        setChoice(playerA, true, 2); // put counters
        checkPermanentCounters("must trigger twice", 1, PhaseStep.BEGIN_COMBAT, playerA, "Hoofprints of the Stag", CounterType.HOOFPRINT, 2);

        setStopAt(1, PhaseStep.END_COMBAT);
        execute();
    }

    @Test
    public void test_CreatureElemental() {
        addCard(Zone.BATTLEFIELD, playerA, twinflame);
        // Creature - Elemental
        // When Mulldrifter enters the battlefield, draw two cards.
        // Evoke {2}{U}
        addCard(Zone.HAND, playerA, "Mulldrifter"); // {4}{U}
        addCard(Zone.BATTLEFIELD, playerA, "Island", 5);
        //
        // Not an Elemental
        // Whenever another creature enters the battlefield, you gain 1 life.
        addCard(Zone.BATTLEFIELD, playerA, "Soul Warden");

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Mulldrifter");

        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertHandCount(playerA, 2 * 2); // additional trigger
        assertLife(playerA, 20 + 1); // normal trigger
    }
}
