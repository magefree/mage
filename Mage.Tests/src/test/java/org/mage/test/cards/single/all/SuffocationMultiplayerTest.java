package org.mage.test.cards.single.all;

import mage.constants.PhaseStep;
import mage.constants.Zone;
import org.junit.Before;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestCommander4Players;

/**
 * Suffocation {1}{U}
 * <p>
 * Cast this spell only if you were dealt damage this turn by a red instant or sorcery spell.
 * Suffocation deals 4 damage to the controller of the last red instant or sorcery spell that dealt damage to you this turn.
 * Draw a card at the beginning of the next turn's upkeep.
 */
public class SuffocationMultiplayerTest extends CardTestCommander4Players {

    @Before
    public void setCommanderLife() {
        setLife(playerA, 40);
        setLife(playerB, 40);
        setLife(playerC, 40);
        setLife(playerD, 40);
    }

    @Test
    public void test_DamagesControllerOfLastRedSpell() {
        // Two opponents deal damage with red spells, only the last one takes 4 damage.
        addCard(Zone.BATTLEFIELD, playerA, "Island", 2);
        addCard(Zone.HAND, playerA, "Suffocation");
        addCard(Zone.BATTLEFIELD, playerD, "Mountain", 1);
        addCard(Zone.HAND, playerD, "Lightning Bolt"); // {R} {this} deals 3 damage to any target
        addCard(Zone.BATTLEFIELD, playerC, "Mountain", 1);
        addCard(Zone.HAND, playerC, "Shock"); // {R} {this} deals 2 damage to any target

        castSpell(2, PhaseStep.PRECOMBAT_MAIN, playerD, "Lightning Bolt", playerA);
        waitStackResolved(2, PhaseStep.PRECOMBAT_MAIN);
        castSpell(2, PhaseStep.PRECOMBAT_MAIN, playerC, "Shock", playerA);
        waitStackResolved(2, PhaseStep.PRECOMBAT_MAIN);
        castSpell(2, PhaseStep.PRECOMBAT_MAIN, playerA, "Suffocation");

        setStrictChooseMode(true);
        setStopAt(2, PhaseStep.BEGIN_COMBAT);
        execute();

        assertLife(playerA, 35);
        assertLife(playerD, 40);
        assertLife(playerC, 36);
    }
}
