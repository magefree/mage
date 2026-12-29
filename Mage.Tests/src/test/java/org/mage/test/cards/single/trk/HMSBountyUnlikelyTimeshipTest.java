package org.mage.test.cards.single.trk;

import mage.constants.PhaseStep;
import mage.constants.Zone;
import mage.counters.CounterType;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestPlayerBase;

/**
 * H.M.S. Bounty, Unlikely Timeship {4}{U}
 * <p>
 * When H.M.S. Bounty enters, you may search your library for a Whale card, reveal it, put it into your hand, then shuffle.
 * Station
 * 8+ | Flying
 * Whenever H.M.S. Bounty deals combat damage to a player, draw a card. If you control a Whale and haven't begun an extra turn this game, take an extra turn after this one.
 */
public class HMSBountyUnlikelyTimeshipTest extends CardTestPlayerBase {

    @Test
    public void test_SearchAndStation() {
        addCard(Zone.HAND, playerA, "H.M.S. Bounty, Unlikely Timeship");
        addCard(Zone.BATTLEFIELD, playerA, "Island", 5);
        addCard(Zone.BATTLEFIELD, playerA, "Hill Giant"); // 3/3
        addCard(Zone.LIBRARY, playerA, "Great Whale"); // 5/5, When this creature enters, untap up to seven lands

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "H.M.S. Bounty, Unlikely Timeship");
        setChoice(playerA, true);
        addTarget(playerA, "Great Whale");
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);
        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Station");
        setChoice(playerA, "Hill Giant");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        assertHandCount(playerA, "Great Whale", 1);
        assertCounterCount("H.M.S. Bounty, Unlikely Timeship", CounterType.CHARGE, 3);
    }

    @Test
    public void test_OneExtraTurn() {
        addCard(Zone.BATTLEFIELD, playerA, "Great Whale"); // 5/5, When this creature enters, untap up to seven lands
        addCard(Zone.BATTLEFIELD, playerA, "H.M.S. Bounty, Unlikely Timeship");
        addCard(Zone.HAND, playerA, "Memnite"); // {0} 1/1
        addCard(Zone.HAND, playerB, "Ornithopter"); // {0} 0/2 flying
        addCounters(1, PhaseStep.UPKEEP, playerA, "H.M.S. Bounty, Unlikely Timeship", CounterType.CHARGE, 8);

        attack(1, playerA, "H.M.S. Bounty, Unlikely Timeship");
        castSpell(2, PhaseStep.PRECOMBAT_MAIN, playerA, "Memnite");
        attack(2, playerA, "H.M.S. Bounty, Unlikely Timeship");
        castSpell(3, PhaseStep.PRECOMBAT_MAIN, playerB, "Ornithopter");

        setStrictChooseMode(true);
        setStopAt(3, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        assertPermanentCount(playerA, "Memnite", 1);
        assertPermanentCount(playerB, "Ornithopter", 1);
        assertLife(playerB, 14);
        assertHandCount(playerA, 3);
    }
}
