package org.mage.test.cards.planes;

import mage.constants.PhaseStep;
import mage.constants.Planes;
import mage.constants.Zone;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestPlayerBase;

/**
 * Truga Jungle: whenever chaos ensues, reveal the top three cards of your library, put the land cards into
 * your hand and the rest on the bottom
 *
 * @author DarioBarrabinoDev
 */
public class TrugaJunglePlaneTest extends CardTestPlayerBase {

    @Test
    public void test_ChaosPutsRevealedLandsIntoHand() {
        addPlane(playerA, Planes.PLANE_TRUGA_JUNGLE);

        removeAllCardsFromLibrary(playerA);
        addCard(Zone.LIBRARY, playerA, "Forest", 3);

        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{0}: Roll the planar");
        setDieRollResult(playerA, 1); // chaos

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.PRECOMBAT_MAIN);
        execute();

        assertHandCount(playerA, "Forest", 3);
    }
}
