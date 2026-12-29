package org.mage.test.cards.single.trc;

import mage.constants.PhaseStep;
import mage.constants.Zone;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestPlayerBase;

/**
 * Right of Vengeance {3}{W}
 * <p>
 * Until end of turn, whenever a creature deals combat damage to you, destroy that creature and create a 2/1 red Klingon Warrior creature token with haste.
 */
public class RightOfVengeanceTest extends CardTestPlayerBase {

    @Test
    public void test_EachCreature() {
        addCard(Zone.BATTLEFIELD, playerA, "Plains", 4);
        addCard(Zone.BATTLEFIELD, playerB, "Grizzly Bears"); // 2/2
        addCard(Zone.BATTLEFIELD, playerB, "Runeclaw Bear"); // 2/2
        addCard(Zone.HAND, playerA, "Right of Vengeance");

        castSpell(2, PhaseStep.BEGIN_COMBAT, playerA, "Right of Vengeance");
        attack(2, playerB, "Grizzly Bears");
        attack(2, playerB, "Runeclaw Bear");

        setChoice(playerA, "Whenever a creature deals combat damage to you"); // x2 triggers

        setStrictChooseMode(true);
        setStopAt(2, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        assertLife(playerA, 16);
        assertGraveyardCount(playerB, "Grizzly Bears", 1);
        assertGraveyardCount(playerB, "Runeclaw Bear", 1);
        assertPermanentCount(playerA, "Klingon Warrior Token", 2);
    }

    @Test
    public void test_NoncombatDamage() {
        addCard(Zone.BATTLEFIELD, playerA, "Plains", 4);
        addCard(Zone.BATTLEFIELD, playerB, "Prodigal Sorcerer"); // 1/1, {T}: This creature deals 1 damage to any target
        addCard(Zone.HAND, playerA, "Right of Vengeance");

        castSpell(2, PhaseStep.PRECOMBAT_MAIN, playerA, "Right of Vengeance");
        activateAbility(2, PhaseStep.POSTCOMBAT_MAIN, playerB, "{T}: {this} deals", playerA);

        setStrictChooseMode(true);
        setStopAt(2, PhaseStep.END_TURN);
        execute();

        assertLife(playerA, 19);
        assertPermanentCount(playerB, "Prodigal Sorcerer", 1);
        assertPermanentCount(playerA, "Klingon Warrior Token", 0);
    }

    @Test
    public void test_Indestructible() {
        addCard(Zone.BATTLEFIELD, playerA, "Plains", 4);
        addCard(Zone.BATTLEFIELD, playerB, "Darksteel Sentinel"); // 3/3 indestructible, vigilance
        addCard(Zone.HAND, playerA, "Right of Vengeance");

        castSpell(2, PhaseStep.BEGIN_COMBAT, playerA, "Right of Vengeance");
        attack(2, playerB, "Darksteel Sentinel");
        attack(4, playerB, "Darksteel Sentinel");

        setStrictChooseMode(true);
        setStopAt(4, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        assertLife(playerA, 14);
        assertPermanentCount(playerB, "Darksteel Sentinel", 1);
        assertPermanentCount(playerA, "Klingon Warrior Token", 1);
    }
}
