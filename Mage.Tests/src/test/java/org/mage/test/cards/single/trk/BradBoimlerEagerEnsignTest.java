package org.mage.test.cards.single.trk;

import mage.constants.PhaseStep;
import mage.constants.Zone;
import mage.counters.CounterType;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestPlayerBase;

/**
 * Brad Boimler, Eager Ensign {1}{W}
 * <p>
 * Lifelink
 * Whenever Brad Boimler becomes tapped, until end of turn, if one or more counters would be put on a permanent you control, that many plus one of each of those kinds of counters are put on that permanent instead.
 */
public class BradBoimlerEagerEnsignTest extends CardTestPlayerBase {

    @Test
    public void test_AdditionalCounter() {
        addCard(Zone.BATTLEFIELD, playerA, "Brad Boimler, Eager Ensign");
        addCard(Zone.BATTLEFIELD, playerA, "Grizzly Bears"); // 2/2
        addCard(Zone.BATTLEFIELD, playerA, "Forest");
        addCard(Zone.HAND, playerA, "Travel Preparations"); // {1}{G} Put a +1/+1 counter on each of up to two target creatures. Flashback {1}{W}
        addCard(Zone.BATTLEFIELD, playerA, "Plains");

        attack(1, playerA, "Brad Boimler, Eager Ensign");
        castSpell(1, PhaseStep.POSTCOMBAT_MAIN, playerA, "Travel Preparations", "Grizzly Bears");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertCounterCount("Grizzly Bears", CounterType.P1P1, 2);
    }

    @Test
    public void test_OwnPermanents_UntilEndOfTurn() {
        addCard(Zone.BATTLEFIELD, playerA, "Brad Boimler, Eager Ensign");
        addCard(Zone.HAND, playerA, "Triskelion"); // {6} 1/1
        addCard(Zone.BATTLEFIELD, playerA, "Island", 6);
        addCard(Zone.HAND, playerB, "Arcbound Worker"); // {1} 0/0, Modular 1
        addCard(Zone.BATTLEFIELD, playerB, "Island", 1);

        attack(1, playerA, "Brad Boimler, Eager Ensign");
        castSpell(1, PhaseStep.POSTCOMBAT_MAIN, playerA, "Triskelion");
        castSpell(2, PhaseStep.PRECOMBAT_MAIN, playerB, "Arcbound Worker");

        setStrictChooseMode(true);
        setStopAt(2, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        assertCounterCount("Triskelion", CounterType.P1P1, 4);
        assertCounterCount("Arcbound Worker", CounterType.P1P1, 1);
    }
}
