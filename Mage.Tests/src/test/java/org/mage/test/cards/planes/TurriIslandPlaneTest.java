package org.mage.test.cards.planes;

import mage.constants.PhaseStep;
import mage.constants.Planes;
import mage.constants.Zone;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestPlayerBase;

/**
 * Turri Island: creature spells cost {2} less to cast
 *
 * @author DarioBarrabinoDev
 */
public class TurriIslandPlaneTest extends CardTestPlayerBase {

    @Test
    public void test_CreatureSpellsCostTwoLess() {
        addPlane(playerA, Planes.PLANE_TURRI_ISLAND);

        addCard(Zone.BATTLEFIELD, playerA, "Forest", 4);
        addCard(Zone.HAND, playerA, "Colossal Dreadmaw"); // {4}{G}{G}, so {2}{G}{G} here

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Colossal Dreadmaw");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertPermanentCount(playerA, "Colossal Dreadmaw", 1);
    }
}
