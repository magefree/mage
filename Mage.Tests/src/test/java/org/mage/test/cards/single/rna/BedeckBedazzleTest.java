package org.mage.test.cards.single.rna;

import mage.constants.PhaseStep;
import mage.constants.Zone;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestPlayerBase;

public class BedeckBedazzleTest extends CardTestPlayerBase {

    // Bedazzle {4}{B}{R}: Destroy target nonbasic land. Bedazzle deals 2 damage to target opponent or planeswalker.
    private static final String bedazzle = "Bedeck // Bedazzle";

    // Per the ruling, if one target is illegal as the spell resolves, the other is still affected.
    @Test
    public void testDamageWhenLandTargetIsGone() {
        addCard(Zone.HAND, playerA, bedazzle);
        addCard(Zone.BATTLEFIELD, playerA, "Badlands", 6);
        addCard(Zone.BATTLEFIELD, playerB, "Tropical Island");
        addCard(Zone.BATTLEFIELD, playerB, "Island", 2);
        addCard(Zone.HAND, playerB, "Boomerang"); // {U}{U}: return target permanent to its owner's hand

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Bedazzle", "Tropical Island");
        addTarget(playerA, playerB);
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerB, "Boomerang", "Tropical Island", "Bedazzle");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertHandCount(playerB, "Tropical Island", 1);
        assertLife(playerB, 20 - 2);
    }
}
