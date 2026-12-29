package org.mage.test.cards.single.trk;

import mage.constants.PhaseStep;
import mage.constants.Zone;
import mage.counters.CounterType;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestPlayerBase;

/**
 * Dr. McCoy, Surly Surgeon {2}{W}{W}
 * <p>
 * When Dr. McCoy enters, put a +1/+1 counter on another target creature you control.
 * If another creature you control with a +1/+1 counter on it would be destroyed, instead remove all +1/+1 counters from it and all damage already dealt to it is healed.
 */
public class DrMcCoySurlySurgeonTest extends CardTestPlayerBase {

    @Test
    public void test_LethalDamage() {
        addCard(Zone.HAND, playerA, "Dr. McCoy, Surly Surgeon");
        addCard(Zone.BATTLEFIELD, playerA, "Plains", 4);
        addCard(Zone.BATTLEFIELD, playerA, "Grizzly Bears"); // 2/2
        addCard(Zone.BATTLEFIELD, playerB, "Mountain");
        addCard(Zone.HAND, playerB, "Lightning Bolt"); // {R} {this} deals 3 damage to any target

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Dr. McCoy, Surly Surgeon");
        addTarget(playerA, "Grizzly Bears");
        castSpell(1, PhaseStep.POSTCOMBAT_MAIN, playerB, "Lightning Bolt", "Grizzly Bears");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertCounterCount("Grizzly Bears", CounterType.P1P1, 0);
        assertPermanentCount(playerA, "Grizzly Bears", 1);
    }

    @Test
    public void test_OtherCreaturesYouControlOnly() {
        addCard(Zone.BATTLEFIELD, playerA, "Dr. McCoy, Surly Surgeon");
        addCard(Zone.BATTLEFIELD, playerB, "Grizzly Bears"); // 2/2
        addCard(Zone.BATTLEFIELD, playerA, "Swamp", 4);
        addCard(Zone.HAND, playerA, "Doom Blade", 2); // {1}{B} Destroy target nonblack creature
        addCounters(1, PhaseStep.UPKEEP, playerA, "Dr. McCoy, Surly Surgeon", CounterType.P1P1, 1);
        addCounters(1, PhaseStep.UPKEEP, playerB, "Grizzly Bears", CounterType.P1P1, 1);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Doom Blade", "Grizzly Bears", true);
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Doom Blade", "Dr. McCoy, Surly Surgeon", true);

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        assertGraveyardCount(playerB, "Grizzly Bears", 1);
        assertGraveyardCount(playerA, "Dr. McCoy, Surly Surgeon", 1);
    }
}
