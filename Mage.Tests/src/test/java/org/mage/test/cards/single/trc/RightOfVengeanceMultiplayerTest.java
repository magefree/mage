package org.mage.test.cards.single.trc;

import mage.constants.PhaseStep;
import mage.constants.Zone;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestCommander4Players;

/**
 * Right of Vengeance {3}{W}
 * <p>
 * Until end of turn, whenever a creature deals combat damage to you, destroy that creature and create a 2/1 red Klingon Warrior creature token with haste.
 */
public class RightOfVengeanceMultiplayerTest extends CardTestCommander4Players {

    @Test
    public void test_DamageToOtherPlayer() {
        addCard(Zone.BATTLEFIELD, playerA, "Plains", 4);
        addCard(Zone.HAND, playerA, "Right of Vengeance");
        addCard(Zone.BATTLEFIELD, playerD, "Hill Giant"); // 3/3

        castSpell(2, PhaseStep.BEGIN_COMBAT, playerA, "Right of Vengeance");
        attack(2, playerD, "Hill Giant", playerB);

        setStrictChooseMode(true);
        setStopAt(2, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        assertLife(playerB, 17);
        assertPermanentCount(playerD, "Hill Giant", 1);
        assertPermanentCount(playerA, "Klingon Warrior Token", 0);
    }
}
