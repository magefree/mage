package org.mage.test.cards.single.leg;

import mage.constants.PhaseStep;
import mage.constants.Zone;
import org.junit.Before;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestCommander4Players;

/**
 * Backdraft {1}{R}
 * <p>
 * Choose a player who cast one or more sorcery spells this turn. Backdraft deals damage to that player equal to half the damage dealt by one of those sorcery spells this turn, rounded down.
 */
public class BackdraftMultiplayerTest extends CardTestCommander4Players {

    @Before
    public void setCommanderLife() {
        setLife(playerA, 40);
        setLife(playerB, 40);
        setLife(playerC, 40);
        setLife(playerD, 40);
    }

    @Test
    public void test_ChoosePlayerWithHexproof() {
        // The player is chosen, not targeted.
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 2);
        addCard(Zone.HAND, playerA, "Backdraft");
        addCard(Zone.BATTLEFIELD, playerC, "Leyline of Sanctity");
        addCard(Zone.BATTLEFIELD, playerC, "Mountain", 1);
        addCard(Zone.HAND, playerC, "Lava Spike"); // {R} {this} deals 3 damage to target player or planeswalker

        castSpell(3, PhaseStep.PRECOMBAT_MAIN, playerC, "Lava Spike", playerB);
        waitStackResolved(3, PhaseStep.PRECOMBAT_MAIN);
        castSpell(3, PhaseStep.PRECOMBAT_MAIN, playerA, "Backdraft");
        setChoice(playerA, "PlayerC");

        setStrictChooseMode(true);
        setStopAt(3, PhaseStep.BEGIN_COMBAT);
        execute();

        assertLife(playerB, 37);
        assertLife(playerC, 39);
    }
}
