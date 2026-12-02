package org.mage.test.cards.planes;

import mage.constants.PhaseStep;
import mage.constants.Planes;
import mage.constants.Zone;
import org.junit.Assert;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestPlayerBase;

/**
 * 311.7. A chaos ability triggers when the chaos symbol is rolled on the planar die, but also when a
 * resolving spell or ability says that chaos ensues
 *
 * @author DarioBarrabinoDev
 */
public class WillOfThePlaneswalkersTest extends CardTestPlayerBase {

    @Test
    public void test_ChaosEnsuesFromASpell() {
        // Whenever chaos ensues, create a 7/7 colorless Eldrazi creature token with annihilator 1
        addPlane(playerA, Planes.PLANE_HEDRON_FIELDS_OF_AGADEEM);

        // Target player draws four cards.
        // Will of the Planeswalkers -- Starting with you, each player votes for planeswalk or chaos.
        addCard(Zone.HAND, playerA, "Path of the Enigma"); // {4}{U}
        addCard(Zone.BATTLEFIELD, playerA, "Island", 5);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Path of the Enigma", playerA);
        setChoice(playerA, "No"); // votes for chaos
        setChoice(playerB, "No"); // votes for chaos
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertPermanentCount(playerA, "Eldrazi Token", 1);
        assertHandCount(playerA, 4);
    }

    @Test
    public void test_PlaneswalkFromASpell() {
        addPlane(playerA, Planes.PLANE_HEDRON_FIELDS_OF_AGADEEM);

        addCard(Zone.HAND, playerA, "Path of the Enigma"); // {4}{U}
        addCard(Zone.BATTLEFIELD, playerA, "Island", 5);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Path of the Enigma", playerA);
        setChoice(playerA, "Yes"); // votes for planeswalk
        setChoice(playerB, "Yes"); // votes for planeswalk
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);
        runCode("the vote planeswalked to another plane", 1, PhaseStep.PRECOMBAT_MAIN, playerA,
                (info, player, game) -> Assert.assertNotEquals(info, Planes.PLANE_HEDRON_FIELDS_OF_AGADEEM, game.getState().getCurrentPlane().getPlaneType()));

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertPermanentCount(playerA, "Eldrazi Token", 0);
    }
}
