package org.mage.test.cards.single.thb;

import mage.constants.PhaseStep;
import mage.constants.Zone;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestPlayerBase;

public class UnderworldSentinelTest extends CardTestPlayerBase {

    /**
     * Underworld Sentinel {3}{B}
     * Creature — Skeleton Soldier 3/5
     * Whenever this creature attacks, exile target creature card from your graveyard.
     * When this creature dies, put all cards exiled with it onto the battlefield.
     */
    private static final String sentinel = "Underworld Sentinel";

    // The dies trigger looked for the exiled cards under the graveyard zone change count, so it found none.
    @Test
    public void test_ReturnsExiledCardsOnDeath() {
        addCard(Zone.BATTLEFIELD, playerA, sentinel);
        addCard(Zone.GRAVEYARD, playerA, "Grizzly Bears");
        addCard(Zone.BATTLEFIELD, playerB, "Mountain", 2);
        addCard(Zone.HAND, playerB, "Lightning Bolt", 2);

        attack(1, playerA, sentinel);
        addTarget(playerA, "Grizzly Bears");
        castSpell(1, PhaseStep.POSTCOMBAT_MAIN, playerB, "Lightning Bolt", sentinel);
        castSpell(1, PhaseStep.POSTCOMBAT_MAIN, playerB, "Lightning Bolt", sentinel, "Lightning Bolt", StackClause.WHILE_NOT_ON_STACK);

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertGraveyardCount(playerA, sentinel, 1);
        assertPermanentCount(playerA, "Grizzly Bears", 1);
    }
}
