package org.mage.test.cards.single.trk;

import mage.constants.PhaseStep;
import mage.constants.Zone;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestPlayerBase;

/**
 * Will Riker, First in the Field {3}{R}
 * <p>
 * At the beginning of combat on your turn, reveal cards from the top of your library until you reveal two land cards. Put those land cards onto the battlefield and the rest on the bottom of your library in a random order. Sacrifice those lands at the beginning of your next end step.
 */
public class WillRikerFirstInTheFieldTest extends CardTestPlayerBase {

    @Test
    public void test_TwoLands_Sacrifice() {
        addCard(Zone.BATTLEFIELD, playerA, "Will Riker, First in the Field");
        skipInitShuffling();
        addCard(Zone.LIBRARY, playerA, "Island");
        addCard(Zone.LIBRARY, playerA, "Grizzly Bears"); // 2/2
        addCard(Zone.LIBRARY, playerA, "Swamp");

        checkPermanentCount("permanents", 1, PhaseStep.POSTCOMBAT_MAIN, playerA, "Island", 1);

        setStrictChooseMode(true);
        setStopAt(2, PhaseStep.PRECOMBAT_MAIN);
        execute();

        assertGraveyardCount(playerA, "Island", 1);
        assertGraveyardCount(playerA, "Swamp", 1);
        assertLibraryCount(playerA, "Grizzly Bears", 1);
    }

    @Test
    public void test_OneLand() {
        addCard(Zone.BATTLEFIELD, playerA, "Will Riker, First in the Field");
        removeAllCardsFromLibrary(playerA);
        addCard(Zone.LIBRARY, playerA, "Island");
        addCard(Zone.LIBRARY, playerA, "Memnite", 3); // 1/1

        checkPermanentTapped("tapped", 1, PhaseStep.POSTCOMBAT_MAIN, playerA, "Island", false, 1);

        setStrictChooseMode(true);
        setStopAt(2, PhaseStep.UPKEEP);
        execute();

        assertGraveyardCount(playerA, "Island", 1);
        assertLibraryCount(playerA, 3);
    }

    @Test
    public void test_StopsAtSecondLand() {
        addCard(Zone.BATTLEFIELD, playerA, "Will Riker, First in the Field");
        removeAllCardsFromLibrary(playerA);
        addCard(Zone.LIBRARY, playerA, "Island", 3);

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        assertPermanentCount(playerA, "Island", 2);
        assertLibraryCount(playerA, 1);
    }
}
