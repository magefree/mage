package org.mage.test.cards.planes;

import mage.constants.PhaseStep;
import mage.constants.Planes;
import mage.constants.Zone;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestPlayerBase;

/**
 * Trail of the Mage-Rings: instant and sorcery spells have rebound
 *
 * @author DarioBarrabinoDev
 */
public class TrailOfTheMageRingsTest extends CardTestPlayerBase {

    @Test
    public void test_SorceriesGetRebound() {
        addPlane(playerA, Planes.PLANE_TRAIL_OF_THE_MAGE_RINGS);

        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 1);
        addCard(Zone.HAND, playerA, "Lava Spike"); // sorcery {R}, 3 damage to target player

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Lava Spike", playerB);
        // rebound: cast it again for free at the beginning of the next upkeep
        setChoice(playerA, "Yes");
        addTarget(playerA, playerB);

        setStrictChooseMode(true);
        setStopAt(3, PhaseStep.PRECOMBAT_MAIN);
        execute();

        assertLife(playerB, 20 - 3 - 3);
    }

    @Test
    public void test_InstantsGetRebound() {
        addPlane(playerA, Planes.PLANE_TRAIL_OF_THE_MAGE_RINGS);

        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 1);
        addCard(Zone.HAND, playerA, "Lightning Bolt"); // instant {R}, 3 damage

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Lightning Bolt", playerB);
        setChoice(playerA, "Yes");
        addTarget(playerA, playerB);

        setStrictChooseMode(true);
        setStopAt(3, PhaseStep.PRECOMBAT_MAIN);
        execute();

        assertLife(playerB, 20 - 3 - 3);
    }
}
