package org.mage.test.cards.single.trk;

import mage.constants.PhaseStep;
import mage.constants.Zone;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestPlayerBase;

/**
 * Erica Ortegas, Plucky Pilot {3}{R}
 * <p>
 * Haste
 * Whenever Erica Ortegas becomes tapped, you may put a land card from your hand onto the battlefield. If you do, return a land you control to its owner's hand at the beginning of the next end step.
 */
public class EricaOrtegasPluckyPilotTest extends CardTestPlayerBase {

    @Test
    public void test_PutLandAndReturn() {
        addCard(Zone.BATTLEFIELD, playerA, "Erica Ortegas, Plucky Pilot");
        addCard(Zone.BATTLEFIELD, playerA, "Mountain");
        addCard(Zone.HAND, playerA, "Forest");

        attack(1, playerA, "Erica Ortegas, Plucky Pilot");
        setChoice(playerA, true);
        setChoice(playerA, "Forest");
        addTarget(playerA, "Mountain");

        setStrictChooseMode(true);
        setStopAt(2, PhaseStep.PRECOMBAT_MAIN);
        execute();

        assertPermanentCount(playerA, "Forest", 1);
        assertHandCount(playerA, "Mountain", 1);
    }

    @Test
    public void test_Decline() {
        addCard(Zone.BATTLEFIELD, playerA, "Erica Ortegas, Plucky Pilot");
        addCard(Zone.BATTLEFIELD, playerA, "Mountain");
        addCard(Zone.HAND, playerA, "Forest");

        attack(1, playerA, "Erica Ortegas, Plucky Pilot");
        setChoice(playerA, false);

        setStrictChooseMode(true);
        setStopAt(2, PhaseStep.UPKEEP);
        execute();

        assertPermanentCount(playerA, "Mountain", 1);
        assertHandCount(playerA, "Forest", 1);
    }

    @Test
    public void test_TappedWithoutAttack() {
        addCard(Zone.BATTLEFIELD, playerA, "Erica Ortegas, Plucky Pilot");
        addCard(Zone.BATTLEFIELD, playerA, "Island");
        addCard(Zone.HAND, playerA, "Forest");
        addCard(Zone.HAND, playerA, "Twiddle"); // {U} You may tap or untap target artifact, creature, or land

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Twiddle", "Erica Ortegas, Plucky Pilot");
        setChoice(playerA, true);
        setChoice(playerA, true);
        setChoice(playerA, "Forest");
        addTarget(playerA, "Forest");
        checkPermanentCount("permanents", 1, PhaseStep.BEGIN_COMBAT, playerA, "Forest", 1);
        checkPermanentTapped("tapped", 1, PhaseStep.BEGIN_COMBAT, playerA, "Forest", false, 1);

        setStrictChooseMode(true);
        setStopAt(2, PhaseStep.UPKEEP);
        execute();

        assertHandCount(playerA, "Forest", 1);
        assertPermanentCount(playerA, "Island", 1);
    }
}
