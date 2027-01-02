package org.mage.test.cards.single.trk;

import mage.constants.PhaseStep;
import mage.constants.Zone;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestCommander4Players;

/**
 * Dominion Infiltration {X}{R}{R}{R}
 * <p>
 * Choose X target creatures your opponents control. For each of them, create a token that's a copy of that creature, except it has changeling. Those tokens gain haste. Exile those tokens at the beginning of the next end step. (They're every creature type.)
 */
public class DominionInfiltrationMultiplayerTest extends CardTestCommander4Players {

    @Test
    public void test_DifferentOpponents_Exile() {
        addCard(Zone.HAND, playerA, "Dominion Infiltration");
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 5);
        addCard(Zone.BATTLEFIELD, playerB, "Grizzly Bears"); // 2/2
        addCard(Zone.BATTLEFIELD, playerC, "Hill Giant"); // 3/3

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Dominion Infiltration");
        setChoice(playerA, "X=2");
        checkPermanentCount("permanents", 1, PhaseStep.POSTCOMBAT_MAIN, playerA, "Grizzly Bears", 1);
        checkPermanentCount("permanents", 1, PhaseStep.POSTCOMBAT_MAIN, playerA, "Hill Giant", 1);

        addTarget(playerA, "Grizzly Bears^Hill Giant");

        setStrictChooseMode(true);
        setStopAt(2, PhaseStep.UPKEEP);
        execute();

        assertPermanentCount(playerA, "Grizzly Bears", 0);
        assertPermanentCount(playerA, "Hill Giant", 0);
        assertPermanentCount(playerB, "Grizzly Bears", 1);
        assertPermanentCount(playerC, "Hill Giant", 1);
    }
}
