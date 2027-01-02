package org.mage.test.cards.single.trk;

import mage.constants.PhaseStep;
import mage.constants.Zone;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestPlayerBase;

/**
 * Branching Timeline {6}{G}{G}
 * <p>
 * Strange new worlds — Reveal the top X cards of your library, where X is the number of differently named lands you control. Put all permanent cards revealed this way onto the battlefield tapped and the rest on the bottom of your library in a random order.
 */
public class BranchingTimelineTest extends CardTestPlayerBase {

    @Test
    public void test_DifferentLandNames() {
        addCard(Zone.HAND, playerA, "Branching Timeline");
        addCard(Zone.BATTLEFIELD, playerA, "Forest", 8);
        addCard(Zone.BATTLEFIELD, playerA, "Mountain");
        skipInitShuffling();
        addCard(Zone.LIBRARY, playerA, "Grizzly Bears"); // 2/2
        addCard(Zone.LIBRARY, playerA, "Shock"); // {this} deals 2 damage to any target
        addCard(Zone.LIBRARY, playerA, "Hill Giant"); // 3/3

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Branching Timeline");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        assertPermanentCount(playerA, "Hill Giant", 1);
        assertTapped("Hill Giant", true);
        assertLibraryCount(playerA, "Grizzly Bears", 1);
        assertLibraryCount(playerA, "Shock", 1);
    }
}
