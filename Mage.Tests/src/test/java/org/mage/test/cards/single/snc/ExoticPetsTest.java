package org.mage.test.cards.single.snc;

import mage.constants.PhaseStep;
import mage.constants.Zone;
import mage.counters.CounterType;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestPlayerBase;

/**
 * @author JayDi85
 */
public class ExoticPetsTest extends CardTestPlayerBase {

    @Test
    public void test_MultipleCounterKinds_DistributesCounters() {
        // Create two 1/1 blue Fish creature tokens with "This token can't be blocked." Then for each kind
        // of counter among creatures you control, put a counter of that kind on either of those tokens.
        addCard(Zone.HAND, playerA, "Exotic Pets"); // {1}{W}{U}
        addCard(Zone.BATTLEFIELD, playerA, "Plains", 2);
        addCard(Zone.BATTLEFIELD, playerA, "Island", 1);
        //
        // If one or more creature tokens would be created under your control, those tokens plus a 1/1 white
        // Soldier creature token are created instead.
        addCard(Zone.BATTLEFIELD, playerA, "Queen Allenal of Ruadach");
        addCard(Zone.BATTLEFIELD, playerA, "Grizzly Bears"); // 2/2

        addCounters(1, PhaseStep.UPKEEP, playerA, "Grizzly Bears", CounterType.SHIELD, 2);
        addCounters(1, PhaseStep.UPKEEP, playerA, "Grizzly Bears", CounterType.VIGILANCE, 1);
        addCounters(1, PhaseStep.UPKEEP, playerA, "Grizzly Bears", CounterType.DEATHTOUCH, 1);
        addCounters(1, PhaseStep.UPKEEP, playerA, "Grizzly Bears", CounterType.FLYING, 1);
        addCounters(1, PhaseStep.UPKEEP, playerA, "Grizzly Bears", CounterType.LIFELINK, 1);
        addCounters(1, PhaseStep.UPKEEP, playerA, "Grizzly Bears", CounterType.P1P1, 1);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Exotic Pets");
        setChoice(playerA, "Soldier Token"); // deathtouch counter
        setChoice(playerA, "Fish Token"); // flying counter
        setChoice(playerA, "Soldier Token"); // lifelink counter
        setChoice(playerA, "Soldier Token"); // +1/+1 counter
        setChoice(playerA, "Fish Token"); // shield counter (only once despite two shield counters)
        setChoice(playerA, "Fish Token"); // vigilance counter

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertPermanentCount(playerA, "Fish Token", 2);
        assertPermanentCount(playerA, "Soldier Token", 1);
        assertCounterCount(playerA, "Soldier Token", CounterType.DEATHTOUCH, 1);
        assertCounterCount(playerA, "Soldier Token", CounterType.LIFELINK, 1);
        assertCounterCount(playerA, "Soldier Token", CounterType.P1P1, 1);
        assertCounterCount(playerA, "Soldier Token", CounterType.FLYING, 0);
        assertCounterCount(playerA, "Soldier Token", CounterType.SHIELD, 0);
        assertCounterCount(playerA, "Soldier Token", CounterType.VIGILANCE, 0);
        assertPowerToughness(playerA, "Soldier Token", 1 + 1, 1 + 1);
    }

    @Test
    public void test_NoCountersOnCreatures_CreatesFishTokens() {
        // Create two 1/1 blue Fish creature tokens with "This token can't be blocked." Then for each kind
        // of counter among creatures you control, put a counter of that kind on either of those tokens.
        addCard(Zone.HAND, playerA, "Exotic Pets"); // {1}{W}{U}
        addCard(Zone.BATTLEFIELD, playerA, "Plains", 2);
        addCard(Zone.BATTLEFIELD, playerA, "Island", 1);
        //
        addCard(Zone.BATTLEFIELD, playerA, "Grizzly Bears"); // 2/2

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Exotic Pets");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertPermanentCount(playerA, "Fish Token", 2);
        assertCounterCount(playerA, "Fish Token", CounterType.P1P1, 0);
    }
}
