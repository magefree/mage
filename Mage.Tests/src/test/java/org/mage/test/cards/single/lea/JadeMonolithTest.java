package org.mage.test.cards.single.lea;

import mage.constants.PhaseStep;
import mage.constants.Zone;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestPlayerBase;

/**
 * @author JayDi85
 */
public class JadeMonolithTest extends CardTestPlayerBase {

    @Test
    public void test_RedirectsOnlyNextDamageThisTurn() {
        // {1}: The next time a source of your choice would deal damage to target creature this turn, that source deals
        // that damage to you instead.
        addCard(Zone.BATTLEFIELD, playerA, "Jade Monolith");
        addCard(Zone.BATTLEFIELD, playerA, "Plains");
        addCard(Zone.BATTLEFIELD, playerA, "Memnite"); // 1/1
        // {T}: This creature deals 1 damage to any target.
        addCard(Zone.BATTLEFIELD, playerB, "Prodigal Sorcerer"); // 1/1
        // Untap target permanent.
        addCard(Zone.HAND, playerB, "Burst of Energy"); // {W}
        addCard(Zone.BATTLEFIELD, playerB, "Plains");

        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{1}: The next time", "Memnite");
        setChoice(playerA, "Prodigal Sorcerer"); // choose damage source

        // First ping this turn is redirected to playerA (Memnite survives)
        activateAbility(1, PhaseStep.BEGIN_COMBAT, playerB, "{T}: {this} deals 1 damage", "Memnite");
        waitStackResolved(1, PhaseStep.BEGIN_COMBAT);
        checkLife("first ping redirected to playerA", 1, PhaseStep.POSTCOMBAT_MAIN, playerA, 20 - 1);
        checkPermanentCount("Memnite survived first ping", 1, PhaseStep.POSTCOMBAT_MAIN, playerA, "Memnite", 1);

        // Untap Prodigal Sorcerer and ping again this turn: redirection already used, so Memnite dies
        castSpell(1, PhaseStep.POSTCOMBAT_MAIN, playerB, "Burst of Energy", "Prodigal Sorcerer");
        waitStackResolved(1, PhaseStep.POSTCOMBAT_MAIN);
        activateAbility(1, PhaseStep.END_TURN, playerB, "{T}: {this} deals 1 damage", "Memnite");

        setStrictChooseMode(true);
        setStopAt(2, PhaseStep.UPKEEP);
        execute();

        assertLife(playerA, 20 - 1);
        assertGraveyardCount(playerA, "Memnite", 1);
    }

    @Test
    public void test_UnusedRedirectionExpiresAtEndOfTurn() {
        // {1}: The next time a source of your choice would deal damage to target creature this turn, that source deals
        // that damage to you instead.
        addCard(Zone.BATTLEFIELD, playerA, "Jade Monolith");
        addCard(Zone.BATTLEFIELD, playerA, "Plains");
        addCard(Zone.BATTLEFIELD, playerA, "Memnite"); // 1/1
        // {T}: This creature deals 1 damage to any target.
        addCard(Zone.BATTLEFIELD, playerB, "Prodigal Sorcerer"); // 1/1

        // Activate on turn 1, but Prodigal Sorcerer does not deal damage on turn 1
        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{1}: The next time", "Memnite");
        setChoice(playerA, "Prodigal Sorcerer"); // choose damage source

        // On turn 2, the "this turn" redirection has expired, so Memnite takes the damage and dies
        activateAbility(2, PhaseStep.PRECOMBAT_MAIN, playerB, "{T}: {this} deals 1 damage", "Memnite");

        setStrictChooseMode(true);
        setStopAt(2, PhaseStep.END_TURN);
        execute();

        assertLife(playerA, 20);
        assertGraveyardCount(playerA, "Memnite", 1);
    }
}
