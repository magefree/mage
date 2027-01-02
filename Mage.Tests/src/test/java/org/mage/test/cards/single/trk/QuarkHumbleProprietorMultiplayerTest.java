package org.mage.test.cards.single.trk;

import mage.constants.PhaseStep;
import mage.constants.Zone;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestCommander4Players;

/**
 * Quark, Humble Proprietor {2}{R}
 * <p>
 * You can't sacrifice Treasure tokens.
 * At the beginning of each upkeep, create a Treasure token. (It's an artifact with "{T}, Sacrifice this token: Add one mana of any color.")
 */
public class QuarkHumbleProprietorMultiplayerTest extends CardTestCommander4Players {

    @Test
    public void test_FourPlayers() {
        addCard(Zone.BATTLEFIELD, playerA, "Quark, Humble Proprietor");

        setStrictChooseMode(true);
        setStopAt(4, PhaseStep.DRAW);
        execute();

        assertPermanentCount(playerA, "Treasure Token", 4);
    }
}
