package org.mage.test.cards.single.m20;

import mage.constants.PhaseStep;
import mage.constants.Zone;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestPlayerBase;

public class CavalcadeOfCalamityTest extends CardTestPlayerBase {

    /**
     * Per the ruling, the damage still goes to the defender if the creature
     * has left combat by the time the ability resolves.
     */
    @Test
    public void testDamageAfterAttackerLeavesCombat() {
        // Whenever a creature you control with power 1 or less attacks, Cavalcade of Calamity deals
        // 1 damage to the player or planeswalker that creature is attacking.
        addCard(Zone.BATTLEFIELD, playerA, "Cavalcade of Calamity");
        addCard(Zone.BATTLEFIELD, playerA, "Memnite"); // 1/1
        addCard(Zone.BATTLEFIELD, playerA, "Island");
        addCard(Zone.HAND, playerA, "Unsummon");

        attack(1, playerA, "Memnite");
        // In response to the trigger.
        castSpell(1, PhaseStep.DECLARE_ATTACKERS, playerA, "Unsummon", "Memnite");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertHandCount(playerA, "Memnite", 1);
        assertLife(playerB, 19);
    }
}
