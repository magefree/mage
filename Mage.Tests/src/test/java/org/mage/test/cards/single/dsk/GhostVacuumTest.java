package org.mage.test.cards.single.dsk;

import mage.constants.PhaseStep;
import mage.constants.Zone;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestPlayerBase;

public class GhostVacuumTest extends CardTestPlayerBase {

    @Test
    public void returnedCreatureHasOnePowerForEntryTriggers() {
        setStrictChooseMode(true);
        addCard(Zone.BATTLEFIELD, playerA, "Ghost Vacuum");
        addCard(Zone.BATTLEFIELD, playerA, "Welcoming Vampire");
        addCard(Zone.BATTLEFIELD, playerA, "Plains", 6);
        addCard(Zone.GRAVEYARD, playerB, "Spectral Snatcher");

        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Exile", "Spectral Snatcher");
        checkHandCount("Before returning Spectral Snatcher", 3, PhaseStep.UPKEEP, playerA, 0);
        activateAbility(3, PhaseStep.PRECOMBAT_MAIN, playerA, "{6}, {T}, Sacrifice");
        setStopAt(3, PhaseStep.END_TURN);
        execute();

        assertPowerToughness(playerA, "Spectral Snatcher", 1, 1);
        assertHandCount(playerA, 2); // One card from the draw step and one from Welcoming Vampire.
    }
}
