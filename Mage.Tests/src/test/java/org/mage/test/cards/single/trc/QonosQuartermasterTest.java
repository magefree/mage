package org.mage.test.cards.single.trc;

import mage.constants.PhaseStep;
import mage.constants.Zone;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestPlayerBase;

/**
 * Qo'noS Quartermaster {1}{R}
 * <p>
 * Menace
 * Whenever this creature attacks, add one mana of any color. Until end of turn, you don't lose this mana as steps and phases end.
 */
public class QonosQuartermasterTest extends CardTestPlayerBase {

    @Test
    public void test_ManaAfterCombat() {
        addCard(Zone.BATTLEFIELD, playerA, "Qo'noS Quartermaster");
        addCard(Zone.HAND, playerA, "Shock"); // {R} {this} deals 2 damage to any target

        attack(1, playerA, "Qo'noS Quartermaster");
        setChoice(playerA, "Red");
        castSpell(1, PhaseStep.POSTCOMBAT_MAIN, playerA, "Shock", playerB);

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertLife(playerB, 16);
    }

    @Test
    public void test_NoManaNextTurn() {
        addCard(Zone.BATTLEFIELD, playerA, "Qo'noS Quartermaster");
        addCard(Zone.HAND, playerA, "Shock"); // {R} {this} deals 2 damage to any target

        attack(1, playerA, "Qo'noS Quartermaster");
        setChoice(playerA, "Red");
        checkPlayableAbility("playable", 2, PhaseStep.PRECOMBAT_MAIN,
                playerA, "Cast Shock", false);

        setStrictChooseMode(true);
        setStopAt(2, PhaseStep.POSTCOMBAT_MAIN);
        execute();
    }
}
