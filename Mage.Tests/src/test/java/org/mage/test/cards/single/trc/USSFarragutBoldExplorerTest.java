package org.mage.test.cards.single.trc;

import mage.constants.PhaseStep;
import mage.constants.Zone;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestPlayerBase;

/**
 * U.S.S. Farragut, Bold Explorer {6}
 * <p>
 * Landfall — Whenever a land you control enters, you may put a creature card from your hand onto the battlefield. That creature gains haste. At the beginning of the next end step, put it on the bottom of your library. When you do, draw a card.
 * Station (Tap another creature you control: Put charge counters equal to its power on this Spacecraft. Station only as a sorcery. It's an artifact creature at 7+.)
 * 7+ | Flying
 */
public class USSFarragutBoldExplorerTest extends CardTestPlayerBase {

    @Test
    public void test_PutCreatureAndDraw() {
        addCard(Zone.BATTLEFIELD, playerA, "U.S.S. Farragut, Bold Explorer");
        addCard(Zone.HAND, playerA, "Forest");
        addCard(Zone.HAND, playerA, "Grizzly Bears"); // {1}{G} 2/2

        playLand(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Forest");
        setChoice(playerA, "Grizzly Bears");
        checkPermanentCount("permanents", 1, PhaseStep.POSTCOMBAT_MAIN,
                playerA, "Grizzly Bears", 1);

        setStrictChooseMode(true);
        setStopAt(2, PhaseStep.UPKEEP);
        execute();

        assertPermanentCount(playerA, "Grizzly Bears", 0);
        assertLibraryCount(playerA, "Grizzly Bears", 1);
        assertHandCount(playerA, 1);
    }
}
