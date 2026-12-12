package org.mage.test.cards.planes;

import mage.constants.PhaseStep;
import mage.constants.Planes;
import mage.constants.Zone;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestPlayerBase;

/**
 * Fields of Summer: whenever a player casts a spell, that player may gain 2 life
 *
 * @author DarioBarrabinoDev
 */
public class FieldsOfSummerPlaneTest extends CardTestPlayerBase {

    @Test
    public void test_CastingASpellGainsTwoLife() {
        addPlane(playerA, Planes.PLANE_FIELDS_OF_SUMMER);

        addCard(Zone.BATTLEFIELD, playerA, "Mountain");
        addCard(Zone.HAND, playerA, "Lightning Bolt"); // {R}

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Lightning Bolt", playerB);
        setChoice(playerA, "Yes"); // gain the 2 life

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertLife(playerA, 20 + 2);
        assertLife(playerB, 20 - 3);
    }
}
