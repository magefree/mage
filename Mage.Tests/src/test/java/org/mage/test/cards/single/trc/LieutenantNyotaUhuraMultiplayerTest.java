package org.mage.test.cards.single.trc;

import mage.constants.PhaseStep;
import mage.constants.Zone;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestCommander4Players;

/**
 * Lieutenant Nyota Uhura {2}{U}
 * <p>
 * Strange new worlds — {4}, {T}: Target opponent exiles the top X cards of their library, where X is the number of differently named lands you control. You may cast an instant or sorcery spell from among them without paying its mana cost. Then that player puts the rest on the bottom of their library in a random order.
 */
public class LieutenantNyotaUhuraMultiplayerTest extends CardTestCommander4Players {

    @Test
    public void test_CastAndRestOnBottom() {
        addCard(Zone.BATTLEFIELD, playerA, "Lieutenant Nyota Uhura");
        addCard(Zone.BATTLEFIELD, playerA, "Island", 3);
        addCard(Zone.BATTLEFIELD, playerA, "Swamp");
        skipInitShuffling();
        addCard(Zone.LIBRARY, playerB, "Forest");
        addCard(Zone.LIBRARY, playerB, "Shock"); // {this} deals 2 damage to any target

        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "<i>Strange new worlds</i>", playerB);
        setChoice(playerA, true);
        addTarget(playerA, playerC);

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        assertLife(playerC, 18);
        assertGraveyardCount(playerB, "Shock", 1);
        assertLibraryCount(playerB, "Forest", 1);
    }
}
