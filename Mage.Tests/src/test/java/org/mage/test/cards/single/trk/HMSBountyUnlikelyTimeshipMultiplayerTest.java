package org.mage.test.cards.single.trk;

import mage.constants.PhaseStep;
import mage.constants.Zone;
import mage.counters.CounterType;
import org.junit.Assert;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestCommander4Players;

/**
 * H.M.S. Bounty, Unlikely Timeship {4}{U}
 * <p>
 * When H.M.S. Bounty enters, you may search your library for a Whale card, reveal it, put it into your hand, then shuffle.
 * Station
 * 8+ | Flying
 * Whenever H.M.S. Bounty deals combat damage to a player, draw a card. If you control a Whale and haven't begun an extra turn this game, take an extra turn after this one.
 */
public class HMSBountyUnlikelyTimeshipMultiplayerTest extends CardTestCommander4Players {

    @Test
    public void test_ExtraTurn() {
        addCard(Zone.BATTLEFIELD, playerA, "Great Whale"); // 5/5, When this creature enters, untap up to seven lands
        addCard(Zone.BATTLEFIELD, playerA, "H.M.S. Bounty, Unlikely Timeship");
        addCounters(1, PhaseStep.UPKEEP, playerA, "H.M.S. Bounty, Unlikely Timeship", CounterType.CHARGE, 8);

        attack(1, playerA, "H.M.S. Bounty, Unlikely Timeship", playerC);
        attack(2, playerA, "H.M.S. Bounty, Unlikely Timeship", playerC);

        setStrictChooseMode(true);
        setStopAt(3, PhaseStep.PRECOMBAT_MAIN);
        execute();

        Assert.assertNotEquals(playerA.getId(), currentGame.getActivePlayerId());
        assertLife(playerC, 14);
    }
}
