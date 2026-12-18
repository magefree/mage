package org.mage.test.cards.single.m21;

import mage.constants.PhaseStep;
import mage.constants.Zone;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestPlayerBase;

public class UnleashFuryTest extends CardTestPlayerBase {

    // Double the power of target creature until end of turn.
    private static final String fury = "Unleash Fury"; // {1}{R}

    // The bonus is the power on resolution, so a later pump isn't doubled.
    @Test
    public void testBonusFixedOnResolution() {
        addCard(Zone.HAND, playerA, fury);
        // Red, so any land can pay for either spell.
        addCard(Zone.HAND, playerA, "Brute Force"); // {R}, +3/+3 until end of turn
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 3);
        addCard(Zone.BATTLEFIELD, playerA, "Grizzly Bears"); // 2/2

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, fury, "Grizzly Bears");
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Brute Force", "Grizzly Bears");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertPowerToughness(playerA, "Grizzly Bears", 2 + 2 + 3, 2 + 3);
    }
}
