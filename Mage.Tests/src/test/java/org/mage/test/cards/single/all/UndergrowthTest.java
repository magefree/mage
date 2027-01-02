package org.mage.test.cards.single.all;

import mage.constants.PhaseStep;
import mage.constants.Zone;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestPlayerBase;

/**
 * Undergrowth {G}
 * <p>
 * As an additional cost to cast this spell, you may pay {2}{R}.
 * Prevent all combat damage that would be dealt this turn. If this spell's additional cost was paid, this effect doesn't affect combat damage that would be dealt by red creatures.
 */
public class UndergrowthTest extends CardTestPlayerBase {

    @Test
    public void test_WithoutAdditionalCost_PreventsAllCombatDamage() {
        addCard(Zone.BATTLEFIELD, playerA, "Forest", 1);
        addCard(Zone.HAND, playerA, "Undergrowth");
        addCard(Zone.BATTLEFIELD, playerB, "Hill Giant"); // 3/3
        addCard(Zone.BATTLEFIELD, playerB, "Grizzly Bears"); // 2/2

        attack(2, playerB, "Hill Giant", playerA);
        attack(2, playerB, "Grizzly Bears", playerA);
        castSpell(2, PhaseStep.DECLARE_ATTACKERS, playerA, "Undergrowth");
        setChoice(playerA, "No");

        setStrictChooseMode(true);
        setStopAt(2, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        assertLife(playerA, 20);
    }

    @Test
    public void test_WithAdditionalCost_RedCreaturesDealDamage() {
        // Damage from the red creature and from the instant is not prevented, damage from the green creature is.
        addCard(Zone.BATTLEFIELD, playerA, "Forest", 2);
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 2);
        addCard(Zone.HAND, playerA, "Undergrowth");
        addCard(Zone.BATTLEFIELD, playerB, "Hill Giant"); // 3/3
        addCard(Zone.BATTLEFIELD, playerB, "Grizzly Bears"); // 2/2
        addCard(Zone.BATTLEFIELD, playerB, "Mountain", 1);
        addCard(Zone.HAND, playerB, "Lightning Bolt"); // {R} {this} deals 3 damage to any target

        attack(2, playerB, "Hill Giant", playerA);
        attack(2, playerB, "Grizzly Bears", playerA);
        castSpell(2, PhaseStep.DECLARE_ATTACKERS, playerA, "Undergrowth");
        setChoice(playerA, "Yes");
        castSpell(2, PhaseStep.POSTCOMBAT_MAIN, playerB, "Lightning Bolt", playerA);

        setStrictChooseMode(true);
        setStopAt(2, PhaseStep.END_TURN);
        execute();

        assertLife(playerA, 14);
    }

    @Test
    public void test_NoncombatDamageIsNotPrevented() {
        addCard(Zone.BATTLEFIELD, playerA, "Forest", 1);
        addCard(Zone.HAND, playerA, "Undergrowth");
        addCard(Zone.BATTLEFIELD, playerB, "Prodigal Sorcerer"); // 1/1, {T}: This creature deals 1 damage to any target

        castSpell(2, PhaseStep.PRECOMBAT_MAIN, playerA, "Undergrowth");
        setChoice(playerA, "No");
        waitStackResolved(2, PhaseStep.PRECOMBAT_MAIN);
        activateAbility(2, PhaseStep.PRECOMBAT_MAIN, playerB, "{T}: {this} deals 1 damage", playerA);

        setStrictChooseMode(true);
        setStopAt(2, PhaseStep.BEGIN_COMBAT);
        execute();

        assertLife(playerA, 19);
    }
}
