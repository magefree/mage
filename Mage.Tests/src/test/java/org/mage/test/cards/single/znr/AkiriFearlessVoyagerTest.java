package org.mage.test.cards.single.znr;

import mage.constants.PhaseStep;
import mage.constants.Zone;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestPlayerBase;

public class AkiriFearlessVoyagerTest extends CardTestPlayerBase {

    @Test
    public void testDrawsOnlyWhenAnAttackerIsEquipped() {
        // Whenever you attack a player with one or more equipped creatures, draw a card.
        addCard(Zone.BATTLEFIELD, playerA, "Akiri, Fearless Voyager");
        addCard(Zone.BATTLEFIELD, playerA, "Grizzly Bears");
        addCard(Zone.BATTLEFIELD, playerA, "Bonesplitter"); // equipped creature gets +2/+0, equip {1}
        addCard(Zone.BATTLEFIELD, playerA, "Mountain");

        attack(1, playerA, "Grizzly Bears");

        activateAbility(3, PhaseStep.PRECOMBAT_MAIN, playerA, "Equip", "Grizzly Bears");
        attack(3, playerA, "Grizzly Bears");

        setStrictChooseMode(true);
        setStopAt(3, PhaseStep.END_COMBAT);
        execute();

        assertLife(playerB, 20 - 2 - 4);
        // One card from turn 3's draw step, one from the equipped attack.
        assertHandCount(playerA, 2);
    }
}
