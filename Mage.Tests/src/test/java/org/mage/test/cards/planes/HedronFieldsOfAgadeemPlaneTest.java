package org.mage.test.cards.planes;

import mage.constants.PhaseStep;
import mage.constants.Planes;
import mage.constants.Zone;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestPlayerBase;

/**
 * Hedron Fields of Agadeem: creatures with power 7 or greater can't attack or block
 *
 * @author DarioBarrabinoDev
 */
public class HedronFieldsOfAgadeemPlaneTest extends CardTestPlayerBase {

    @Test
    public void test_BigCreaturesCantAttack() {
        addPlane(playerA, Planes.PLANE_HEDRON_FIELDS_OF_AGADEEM);

        addCard(Zone.BATTLEFIELD, playerA, "Gigantosaurus"); // 10/10
        addCard(Zone.BATTLEFIELD, playerA, "Silvercoat Lion"); // 2/2

        checkMayAttackDefender("the big one can't attack", 1, playerA, "Gigantosaurus", playerB, false);
        checkMayAttackDefender("the small one can", 1, playerA, "Silvercoat Lion", playerB, true);

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();
    }
}
