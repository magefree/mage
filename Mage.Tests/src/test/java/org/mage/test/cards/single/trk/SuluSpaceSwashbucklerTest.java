package org.mage.test.cards.single.trk;

import mage.constants.PhaseStep;
import mage.constants.Zone;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestPlayerBase;

/**
 * Sulu, Space Swashbuckler {1}{W}
 * <p>
 * First strike
 * Whenever Sulu becomes tapped, if an Equipment or Spacecraft entered the battlefield under your control this turn, draw a card.
 */
public class SuluSpaceSwashbucklerTest extends CardTestPlayerBase {

    @Test
    public void test_EquipmentEntered() {
        addCard(Zone.BATTLEFIELD, playerA, "Sulu, Space Swashbuckler");
        addCard(Zone.BATTLEFIELD, playerA, "Plains");
        addCard(Zone.HAND, playerA, "Bonesplitter"); // {1} Equipped creature gets +2/+0. Equip {1}

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Bonesplitter");
        attack(1, playerA, "Sulu, Space Swashbuckler");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        assertHandCount(playerA, 1);
    }

    @Test
    public void test_NothingEntered() {
        addCard(Zone.BATTLEFIELD, playerA, "Sulu, Space Swashbuckler");
        addCard(Zone.BATTLEFIELD, playerA, "Bonesplitter"); // Equipped creature gets +2/+0. Equip {1}

        attack(1, playerA, "Sulu, Space Swashbuckler");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        assertHandCount(playerA, 0);
    }
}
