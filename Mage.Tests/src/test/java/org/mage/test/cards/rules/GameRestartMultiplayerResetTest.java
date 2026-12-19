package org.mage.test.cards.rules;

import mage.constants.PhaseStep;
import mage.constants.Zone;
import mage.counters.CounterType;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestMultiPlayerBaseWithRangeAll;

/**
 * 728.1
 * One card (Karn Liberated) restarts the game. A game that is restarted immediately ends. No
 * players in that game win, lose, or draw that game. All players in that game when it ended then
 * start a new game following the procedures set forth in rule 103, "Starting the Game," with the
 * following exception:
 * <p>
 * 728.1a
 * The starting player in the new game is the player who controlled the spell or ability that
 * restarted the game.
 * <p>
 * 728.4
 * The effect that restarts the game finishes resolving just before the first turn's untap step.
 * If the spell or ability that generated that effect has additional instructions, those
 * instructions are followed at this time. No player has priority, and any triggered abilities
 * that trigger as a result will go on the stack the next time a player receives priority, usually
 * during the first turn's upkeep step.
 * <p>
 * 728.5
 * Effects may exempt certain cards from the procedure that restarts the game. These cards are not
 * in their owner's deck as the new game begins.
 *
 * @author JayDi85
 */
public class GameRestartMultiplayerResetTest extends CardTestMultiPlayerBaseWithRangeAll {

    @Test
    public void test_GameRestartResetsPlayerLostGame_RampantFrogantua() {
        // Karn Liberated:
        // In a multiplayer game, any player who left the game before it was restarted with Karn's
        // ability won't be involved in the new game.
        // (2020-08-07)
        //
        // Karn Liberated:
        // No actions taken in the game that was restarted apply to the new game. For example, if
        // you were dealt damage by Stigma Lasher in the original game, the effect that states you
        // can't gain life doesn't carry over to the new game.
        // (2020-08-07)

        // This creature gets +10/+10 for each player who has lost the game.
        addCard(Zone.BATTLEFIELD, playerA, "Rampant Frogantua"); // 3/3
        //
        // Fireball deals X damage divided evenly, rounded down, among any number of targets.
        addCard(Zone.HAND, playerA, "Fireball"); // {X}{R}
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 21);
        // -3: Exile target permanent.
        // -14: Restart the game, leaving in exile all non-Aura permanent cards exiled with Karn Liberated.
        // Then put those cards onto the battlefield under your control.
        addCard(Zone.BATTLEFIELD, playerA, "Karn Liberated");
        // You may activate the loyalty abilities of planeswalkers you control twice each turn rather than only once.
        addCard(Zone.BATTLEFIELD, playerA, "Oath of Teferi");

        // Game 1: defeat playerC so Rampant Frogantua gets +10/+10
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Fireball", playerC);
        setChoice(playerA, "X=20");
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN, playerA);
        checkPT("after playerC loses in game 1", 1, PhaseStep.PRECOMBAT_MAIN, playerA, "Rampant Frogantua", 3 + 10, 3 + 10);

        // Exile Rampant Frogantua and restart the game
        addCounters(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Karn Liberated", CounterType.LOYALTY, 20);
        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "-3: Exile target permanent", "Rampant Frogantua");
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN, playerA);
        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "-14: Restart");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertPermanentCount(playerA, "Rampant Frogantua", 1);
        assertPowerToughness(playerA, "Rampant Frogantua", 3, 3);
    }
}
