package org.mage.test.cards.planes;

import mage.constants.PhaseStep;
import mage.constants.Planes;
import mage.constants.Zone;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestPlayerBase;

/**
 * Akoum: players may cast enchantment spells as though they had flash
 *
 * @author DarioBarrabinoDev
 */
public class AkoumPlaneTest extends CardTestPlayerBase {

    @Test
    public void test_EnchantmentsHaveFlash() {
        addPlane(playerA, Planes.PLANE_AKOUM);

        addCard(Zone.BATTLEFIELD, playerA, "Plains", 3);
        addCard(Zone.HAND, playerA, "Ghostly Prison"); // {2}{W} enchantment

        castSpell(2, PhaseStep.UPKEEP, playerA, "Ghostly Prison");

        setStrictChooseMode(true);
        setStopAt(2, PhaseStep.END_TURN);
        execute();

        assertPermanentCount(playerA, "Ghostly Prison", 1);
    }
}
