package org.mage.test.cards.single.inv;

import mage.constants.PhaseStep;
import mage.constants.Zone;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestPlayerBase;

/**
 * @author JayDi85
 */
public class ProtectiveSphereTest extends CardTestPlayerBase {

    @Test
    public void test_PreventDamageMatchingManaColor() {
        // {1}, Pay 1 life: Prevent all damage that would be dealt to you this turn by a source of your choice
        // that shares a color with the mana spent on this activation cost.
        addCard(Zone.BATTLEFIELD, playerA, "Protective Sphere", 1);
        // {T}: Add {R}.
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 1);

        // {T}: Prodigal Pyromancer deals 1 damage to any target. (Red)
        addCard(Zone.BATTLEFIELD, playerB, "Prodigal Pyromancer", 1);

        // Activate Protective Sphere paying {R} and choosing Prodigal Pyromancer
        activateManaAbility(2, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Add {R}");
        activateAbility(2, PhaseStep.PRECOMBAT_MAIN, playerA, "{1}, Pay 1 life:");
        setChoice(playerA, "Prodigal Pyromancer");
        waitStackResolved(2, PhaseStep.PRECOMBAT_MAIN);

        // Prodigal Pyromancer deals 1 damage to playerA, which should be prevented
        activateAbility(2, PhaseStep.PRECOMBAT_MAIN, playerB, "{T}: {this} deals 1 damage", playerA);

        setStrictChooseMode(true);
        setStopAt(2, PhaseStep.BEGIN_COMBAT);
        execute();

        assertLife(playerA, 20 - 1);
    }

    @Test
    public void test_NoPreventionWithColorlessMana() {
        // {1}, Pay 1 life: Prevent all damage that would be dealt to you this turn by a source of your choice
        // that shares a color with the mana spent on this activation cost.
        addCard(Zone.BATTLEFIELD, playerA, "Protective Sphere", 1);
        // {T}: Add {C}.
        addCard(Zone.BATTLEFIELD, playerA, "Wastes", 1);

        // {T}: Prodigal Pyromancer deals 1 damage to any target. (Red)
        addCard(Zone.BATTLEFIELD, playerB, "Prodigal Pyromancer", 1);

        // Activate Protective Sphere paying {C} and choosing Prodigal Pyromancer
        activateManaAbility(2, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Add {C}");
        activateAbility(2, PhaseStep.PRECOMBAT_MAIN, playerA, "{1}, Pay 1 life:");
        setChoice(playerA, "Prodigal Pyromancer");
        waitStackResolved(2, PhaseStep.PRECOMBAT_MAIN);

        // Colorless mana shares no color with Prodigal Pyromancer, so damage is not prevented
        activateAbility(2, PhaseStep.PRECOMBAT_MAIN, playerB, "{T}: {this} deals 1 damage", playerA);

        setStrictChooseMode(true);
        setStopAt(2, PhaseStep.BEGIN_COMBAT);
        execute();

        assertLife(playerA, 20 - 1 - 1);
    }

    @Test
    public void test_MultipleActivationsWithDifferentColors() {
        // {1}, Pay 1 life: Prevent all damage that would be dealt to you this turn by a source of your choice
        // that shares a color with the mana spent on this activation cost.
        addCard(Zone.BATTLEFIELD, playerA, "Protective Sphere", 1);
        // {T}: Add {R}.
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 1);
        // {T}: Add {G}.
        addCard(Zone.BATTLEFIELD, playerA, "Forest", 1);

        // {T}: Prodigal Pyromancer deals 1 damage to any target. (Red)
        addCard(Zone.BATTLEFIELD, playerB, "Prodigal Pyromancer", 1);
        // Vanilla 2/2 green creature
        addCard(Zone.BATTLEFIELD, playerB, "Grizzly Bears", 1);

        // First activation: pay {R} and choose Prodigal Pyromancer
        activateManaAbility(2, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Add {R}");
        activateAbility(2, PhaseStep.PRECOMBAT_MAIN, playerA, "{1}, Pay 1 life:");
        setChoice(playerA, "Prodigal Pyromancer");
        waitStackResolved(2, PhaseStep.PRECOMBAT_MAIN);

        // Second activation: pay {G} and choose Grizzly Bears (must not overwrite the red shield)
        activateManaAbility(2, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Add {G}");
        activateAbility(2, PhaseStep.PRECOMBAT_MAIN, playerA, "{1}, Pay 1 life:");
        setChoice(playerA, "Grizzly Bears");
        waitStackResolved(2, PhaseStep.PRECOMBAT_MAIN);

        // Both red and green damage occur after both activations have resolved
        activateAbility(2, PhaseStep.BEGIN_COMBAT, playerB, "{T}: {this} deals 1 damage", playerA);
        attack(2, playerB, "Grizzly Bears", playerA);

        setStrictChooseMode(true);
        setStopAt(2, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        assertLife(playerA, 20 - 2);
    }

    @Test
    public void test_PreventDamageWhenSphereDestroyedBeforeResolution() {
        // {1}, Pay 1 life: Prevent all damage that would be dealt to you this turn by a source of your choice
        // that shares a color with the mana spent on this activation cost.
        addCard(Zone.BATTLEFIELD, playerA, "Protective Sphere", 1);
        // {T}: Add {R}.
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 1);

        // {T}: Prodigal Pyromancer deals 1 damage to any target. (Red)
        addCard(Zone.BATTLEFIELD, playerB, "Prodigal Pyromancer", 1);
        // {T}: Add {W}.
        addCard(Zone.BATTLEFIELD, playerB, "Plains", 2);
        // Destroy target artifact or enchantment.
        addCard(Zone.HAND, playerB, "Disenchant", 1); // {1}{W}

        // Turn 3 (playerA's turn): playerA activates Protective Sphere paying {R}; opponent destroys it in response
        activateManaAbility(3, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Add {R}");
        activateAbility(3, PhaseStep.PRECOMBAT_MAIN, playerA, "{1}, Pay 1 life:");
        castSpell(3, PhaseStep.PRECOMBAT_MAIN, playerB, "Disenchant", "Protective Sphere");
        setChoice(playerA, "Prodigal Pyromancer");
        waitStackResolved(3, PhaseStep.PRECOMBAT_MAIN);

        // Prevention effect must still prevent damage from Prodigal Pyromancer
        activateAbility(3, PhaseStep.POSTCOMBAT_MAIN, playerB, "{T}: {this} deals 1 damage", playerA);

        setStrictChooseMode(true);
        setStopAt(3, PhaseStep.END_TURN);
        execute();

        assertPermanentCount(playerA, "Protective Sphere", 0);
        assertLife(playerA, 20 - 1);
    }
}
