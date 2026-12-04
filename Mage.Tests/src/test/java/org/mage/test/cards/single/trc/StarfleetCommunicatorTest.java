package org.mage.test.cards.single.trc;

import mage.constants.PhaseStep;
import mage.constants.Zone;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestPlayerBase;

public class StarfleetCommunicatorTest extends CardTestPlayerBase {

    /**
     * Equipped creature has "Whenever this creature attacks, draw X cards, then you may put up to X land cards
     * from your hand onto the battlefield tapped, where X is the number of other creatures you control with a
     * Communicator attached to them."
     * <p>
     * The ability belongs to the creature, so a player who steals an equipped creature and attacks with it
     * draws and counts their own Communicator creatures. It once triggered for the Equipment's controller instead.
     */
    @Test
    public void test_StolenEquippedCreatureTriggersForItsController() {
        addCard(Zone.BATTLEFIELD, playerA, "Starfleet Communicator");
        addCard(Zone.BATTLEFIELD, playerA, "Silvercoat Lion");
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 4);
        addCard(Zone.HAND, playerA, "Act of Treason"); // {2}{R}: gain control, untap, haste
        addCard(Zone.HAND, playerA, "Forest");

        addCard(Zone.BATTLEFIELD, playerB, "Starfleet Communicator");
        addCard(Zone.BATTLEFIELD, playerB, "Grizzly Bears");
        addCard(Zone.BATTLEFIELD, playerB, "Plains");

        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Equip {1}", "Silvercoat Lion");
        activateAbility(2, PhaseStep.PRECOMBAT_MAIN, playerB, "Equip {1}", "Grizzly Bears");

        castSpell(3, PhaseStep.PRECOMBAT_MAIN, playerA, "Act of Treason", "Grizzly Bears");
        attack(3, playerA, "Grizzly Bears");
        // X is 1: Silvercoat Lion counts, the attacking Grizzly Bears doesn't
        setChoice(playerA, "Forest");

        setStrictChooseMode(true);
        setStopAt(3, PhaseStep.END_COMBAT);
        execute();

        assertPermanentCount(playerA, "Forest", 1);
        assertTapped("Forest", true);
        // 2 cards in hand + turn 3 draw + trigger draw - Act of Treason - Forest
        assertHandCount(playerA, 2);
        assertLife(playerB, 20 - 2);
    }
}
