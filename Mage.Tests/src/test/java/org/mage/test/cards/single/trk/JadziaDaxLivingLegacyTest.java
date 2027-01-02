package org.mage.test.cards.single.trk;

import mage.constants.PhaseStep;
import mage.constants.Zone;
import mage.counters.CounterType;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestPlayerBase;

/**
 * Jadzia Dax, Living Legacy {1}{G}
 * <p>
 * At the beginning of your first main phase, put a +1/+1 counter on Jadzia Dax, then add an amount of {G} equal to the number of counters on her.
 * Transfer Symbiont — {2}{G}, Discard this card: Put two +1/+1 counters on target creature.
 */
public class JadziaDaxLivingLegacyTest extends CardTestPlayerBase {

    @Test
    public void test_CountAllCounters() {
        addCard(Zone.BATTLEFIELD, playerA, "Jadzia Dax, Living Legacy");
        addCounters(1, PhaseStep.UPKEEP, playerA, "Jadzia Dax, Living Legacy", CounterType.CHARGE, 1);

        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);
        checkManaPool("mana pool", 1, PhaseStep.PRECOMBAT_MAIN, playerA, "G", 2);

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        assertCounterCount("Jadzia Dax, Living Legacy", CounterType.P1P1, 1);
    }

    @Test
    public void test_LeftBattlefield() {
        addCard(Zone.BATTLEFIELD, playerA, "Jadzia Dax, Living Legacy");
        addCard(Zone.BATTLEFIELD, playerB, "Swamp", 2);
        addCard(Zone.HAND, playerB, "Doom Blade"); // {1}{B} Destroy target nonblack creature
        addCounters(1, PhaseStep.UPKEEP, playerA, "Jadzia Dax, Living Legacy", CounterType.P1P1, 3);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerB, "Doom Blade", "Jadzia Dax, Living Legacy", "At the beginning");
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);
        checkManaPool("mana pool", 1, PhaseStep.PRECOMBAT_MAIN, playerA, "G", 3);

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        assertGraveyardCount(playerA, "Jadzia Dax, Living Legacy", 1);
    }

    @Test
    public void test_AbilityFromHand() {
        addCard(Zone.HAND, playerA, "Jadzia Dax, Living Legacy");
        addCard(Zone.BATTLEFIELD, playerA, "Forest", 3);
        addCard(Zone.BATTLEFIELD, playerB, "Grizzly Bears"); // 2/2

        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "<i>Transfer Symbiont</i>", "Grizzly Bears");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        assertGraveyardCount(playerA, "Jadzia Dax, Living Legacy", 1);
        assertCounterCount("Grizzly Bears", CounterType.P1P1, 2);
    }
}
