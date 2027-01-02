package org.mage.test.cards.single.trc;

import mage.constants.PhaseStep;
import mage.constants.Zone;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestCommander4Players;

/**
 * U.S.S. Farragut, Bold Explorer {6}
 * <p>
 * Landfall — Whenever a land you control enters, you may put a creature card from your hand onto the battlefield. That creature gains haste. At the beginning of the next end step, put it on the bottom of your library. When you do, draw a card.
 * Station (Tap another creature you control: Put charge counters equal to its power on this Spacecraft. Station only as a sorcery. It's an artifact creature at 7+.)
 * 7+ | Flying
 */
public class USSFarragutBoldExplorerMultiplayerTest extends CardTestCommander4Players {

    @Test
    public void test_Commander() {
        addCard(Zone.BATTLEFIELD, playerA, "U.S.S. Farragut, Bold Explorer");
        addCard(Zone.HAND, playerA, "Hill Giant"); // {3}{R} 3/3
        addCard(Zone.HAND, playerA, "Forest");
        addCard(Zone.HAND, playerD, "Act of Treason"); // {2}{R}

        playLand(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Forest");
        setChoice(playerA, "Hill Giant");
        attack(1, playerA, "Hill Giant", playerB);

        setStrictChooseMode(true);
        setStopAt(2, PhaseStep.UPKEEP);
        execute();

        assertLife(playerB, 17);
        assertLibraryCount(playerA, "Hill Giant", 1);
        assertHandCount(playerA, 2);
    }
}
