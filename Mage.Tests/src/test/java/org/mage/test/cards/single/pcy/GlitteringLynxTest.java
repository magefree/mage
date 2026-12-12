package org.mage.test.cards.single.pcy;

import mage.constants.PhaseStep;
import mage.constants.Zone;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestPlayerBase;

/**
 * @author JayDi85
 */
public class GlitteringLynxTest extends CardTestPlayerBase {

    @Test
    public void test_TwoCopiesPreventDamageIndependently() {
        // Prevent all damage that would be dealt to this creature.
        addCard(Zone.BATTLEFIELD, playerA, "Glittering Lynx"); // 1/1
        // Prevent all damage that would be dealt to this creature.
        addCard(Zone.BATTLEFIELD, playerB, "Glittering Lynx"); // 1/1
        // Pyroclasm deals 2 damage to each creature.
        addCard(Zone.HAND, playerA, "Pyroclasm"); // {1}{R}
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 2);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Pyroclasm");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertPermanentCount(playerA, "Glittering Lynx", 1);
        assertPermanentCount(playerB, "Glittering Lynx", 1);
    }

    @Test
    public void test_OpponentActivatingRemovesPreventionUntilEndOfTurn() {
        // Prevent all damage that would be dealt to this creature.
        // {2}: Until end of turn, this creature loses "Prevent all damage that would be dealt to this creature." Any player may activate this ability.
        addCard(Zone.BATTLEFIELD, playerA, "Glittering Lynx"); // 1/1
        // Shock deals 2 damage to any target.
        addCard(Zone.HAND, playerB, "Shock"); // {R}
        addCard(Zone.BATTLEFIELD, playerB, "Mountain", 3);

        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerB, "{2}: Until end of turn");
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerB, "Shock", "Glittering Lynx");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertGraveyardCount(playerA, "Glittering Lynx", 1);
    }

    @Test
    public void test_PreventionRestoresOnNextTurn() {
        // Prevent all damage that would be dealt to this creature.
        // {2}: Until end of turn, this creature loses "Prevent all damage that would be dealt to this creature." Any player may activate this ability.
        addCard(Zone.BATTLEFIELD, playerA, "Glittering Lynx"); // 1/1
        // Shock deals 2 damage to any target.
        addCard(Zone.HAND, playerB, "Shock"); // {R}
        addCard(Zone.BATTLEFIELD, playerB, "Mountain", 3);

        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerB, "{2}: Until end of turn");
        castSpell(2, PhaseStep.PRECOMBAT_MAIN, playerB, "Shock", "Glittering Lynx");

        setStrictChooseMode(true);
        setStopAt(2, PhaseStep.BEGIN_COMBAT);
        execute();

        assertPermanentCount(playerA, "Glittering Lynx", 1);
    }
}
