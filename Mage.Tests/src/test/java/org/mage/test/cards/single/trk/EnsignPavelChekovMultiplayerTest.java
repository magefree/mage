package org.mage.test.cards.single.trk;

import mage.constants.PhaseStep;
import mage.constants.Zone;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestCommander4Players;

/**
 * Ensign Pavel Chekov {3}{U}
 * <p>
 * Strange new worlds — When Ensign Chekov enters, each opponent exiles the top X cards of their library, where X is the number of differently named lands you control. For each opponent, choose a land card that player owns exiled this way. You may play the chosen cards for as long as they remain exiled.
 */
public class EnsignPavelChekovMultiplayerTest extends CardTestCommander4Players {

    @Test
    public void test_EachOpponent() {
        addCard(Zone.HAND, playerA, "Ensign Pavel Chekov");
        addCard(Zone.BATTLEFIELD, playerA, "Island", 4);
        addCard(Zone.BATTLEFIELD, playerA, "Forest");
        addCard(Zone.BATTLEFIELD, playerA, "Exploration"); // You may play an additional land on each of your turns
        skipInitShuffling();
        addCard(Zone.LIBRARY, playerB, "Rugged Highlands");
        addCard(Zone.LIBRARY, playerB, "Swiftwater Cliffs");
        addCard(Zone.LIBRARY, playerC, "Memnite"); // 1/1
        addCard(Zone.LIBRARY, playerC, "Shock"); // {this} deals 2 damage to any target
        addCard(Zone.LIBRARY, playerD, "Jungle Hollow");
        addCard(Zone.LIBRARY, playerD, "Grizzly Bears"); // 2/2

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Ensign Pavel Chekov");
        setChoice(playerA, "Swiftwater Cliffs");
        setChoice(playerA, "Jungle Hollow");
        checkPlayableAbility("playable", 1, PhaseStep.POSTCOMBAT_MAIN, playerA, "Play Swiftwater", true);
        checkPlayableAbility("not playable", 1, PhaseStep.POSTCOMBAT_MAIN, playerA, "Play Rugged", false);
        checkPlayableAbility("not playable", 1, PhaseStep.POSTCOMBAT_MAIN, playerA, "Cast Memnite", false);
        playLand(5, PhaseStep.PRECOMBAT_MAIN, playerA, "Jungle Hollow");

        setStrictChooseMode(true);
        setStopAt(5, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        assertPermanentCount(playerA, "Jungle Hollow", 1);
        assertExileCount(playerB, 2);
        assertExileCount(playerC, 2);
    }
}
