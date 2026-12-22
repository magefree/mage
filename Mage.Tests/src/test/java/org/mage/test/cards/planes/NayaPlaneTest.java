package org.mage.test.cards.planes;

import mage.constants.PhaseStep;
import mage.constants.Planes;
import mage.constants.Zone;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestPlayerBase;

/**
 * Naya: you may play any number of lands on each of your turns
 *
 * @author DarioBarrabinoDev
 */
public class NayaPlaneTest extends CardTestPlayerBase {

    @Test
    public void test_CanPlayAnyNumberOfLands() {
        addPlane(playerA, Planes.PLANE_NAYA);

        addCard(Zone.HAND, playerA, "Forest", 3);

        playLand(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Forest");
        playLand(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Forest");
        playLand(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Forest");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertPermanentCount(playerA, "Forest", 3);
    }

    @Test
    public void test_CanStillPlayLandsWithGhirapurOrrery() {
        addPlane(playerA, Planes.PLANE_NAYA);

        // Each player may play an additional land on each of their turns
        addCard(Zone.BATTLEFIELD, playerA, "Ghirapur Orrery");
        addCard(Zone.HAND, playerA, "Forest", 3);

        playLand(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Forest");
        playLand(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Forest");
        playLand(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Forest");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertPermanentCount(playerA, "Forest", 3);
    }
}
