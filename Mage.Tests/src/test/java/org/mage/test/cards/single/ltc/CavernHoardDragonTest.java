package org.mage.test.cards.single.ltc;

import mage.constants.PhaseStep;
import mage.constants.Zone;
import org.junit.Assert;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestCommander4Players;

/**
 * @author JayDi85
 */
public class CavernHoardDragonTest extends CardTestCommander4Players {

    @Test
    public void test_CostReduction_IgnoresPlayerWhoLeftGame() {
        // This spell costs {X} less to cast, where X is the greatest number of artifacts an opponent controls.
        addCard(Zone.HAND, playerA, "Cavern-Hoard Dragon"); // {7}{R}{R}
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 2);
        addCard(Zone.BATTLEFIELD, playerA, "Wastes", 5); // {5}{R}{R} = 7 mana
        //
        addCard(Zone.BATTLEFIELD, playerB, "Sol Ring", 5);
        //
        addCard(Zone.BATTLEFIELD, playerC, "Sol Ring", 2);

        // playerB leaves the game with 5 artifacts; only playerC's 2 artifacts remain
        concede(1, PhaseStep.PRECOMBAT_MAIN, playerB);

        // cost is reduced by {2} to {5}{R}{R}, not by {5} to {2}{R}{R}
        castSpell(1, PhaseStep.POSTCOMBAT_MAIN, playerA, "Cavern-Hoard Dragon");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertPermanentCount(playerA, "Cavern-Hoard Dragon", 1);
        assertTappedCount("Mountain", true, 2);
        assertTappedCount("Wastes", true, 5);
    }

    @Test
    public void test_CombatDamage_CreatesTreasuresForDefenderArtifacts() {
        // Whenever Cavern-Hoard Dragon deals combat damage to a player, you create a Treasure token for each artifact
        // that player controls.
        addCard(Zone.BATTLEFIELD, playerA, "Cavern-Hoard Dragon"); // 6/6
        //
        addCard(Zone.BATTLEFIELD, playerB, "Sol Ring", 2);

        attack(1, playerA, "Cavern-Hoard Dragon", playerB);

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        assertLife(playerB, 20 - 6);
        assertPermanentCount(playerA, "Treasure Token", 2);
    }

    @Test
    public void test_CombatDamage_ArtifactDestroyedInResponse() {
        // Cavern-Hoard Dragon ruling:
        // Cavern-Hoard Dragon's last ability cares about the number of artifacts that player controls as the ability
        // resolves.
        // (2023-06-16)

        // Whenever Cavern-Hoard Dragon deals combat damage to a player, you create a Treasure token for each artifact
        // that player controls.
        addCard(Zone.BATTLEFIELD, playerA, "Cavern-Hoard Dragon"); // 6/6
        //
        addCard(Zone.BATTLEFIELD, playerB, "Sol Ring", 2);
        //
        // Destroy target artifact or enchantment.
        addCard(Zone.HAND, playerC, "Naturalize"); // {1}{G}
        addCard(Zone.BATTLEFIELD, playerC, "Forest", 2);

        attack(1, playerA, "Cavern-Hoard Dragon", playerB);
        castSpell(1, PhaseStep.COMBAT_DAMAGE, playerC, "Naturalize", "Sol Ring");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        assertLife(playerB, 20 - 6);
        assertPermanentCount(playerB, "Sol Ring", 1);
        assertPermanentCount(playerA, "Treasure Token", 1);
    }

    @Test
    public void test_CombatDamage_ArtifactEntersInResponse() {
        // Cavern-Hoard Dragon ruling:
        // Cavern-Hoard Dragon's last ability cares about the number of artifacts that player controls as the ability
        // resolves.
        // (2023-06-16)

        // Whenever Cavern-Hoard Dragon deals combat damage to a player, you create a Treasure token for each artifact
        // that player controls.
        addCard(Zone.BATTLEFIELD, playerA, "Cavern-Hoard Dragon"); // 6/6
        //
        // Flash. You may cast artifact spells as though they had flash.
        addCard(Zone.BATTLEFIELD, playerB, "Shimmer Myr"); // artifact creature
        addCard(Zone.HAND, playerB, "Sol Ring"); // {1}
        addCard(Zone.BATTLEFIELD, playerB, "Wastes", 1);

        attack(1, playerA, "Cavern-Hoard Dragon", playerB);
        castSpell(1, PhaseStep.COMBAT_DAMAGE, playerB, "Sol Ring");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        assertLife(playerB, 20 - 6);
        assertPermanentCount(playerB, "Sol Ring", 1);
        assertPermanentCount(playerA, "Treasure Token", 2);
    }

    @Test
    public void test_LethalCombatDamage_DefenderLosesGame_UsesLastKnownArtifacts() {
        // Whenever Cavern-Hoard Dragon deals combat damage to a player, you create a Treasure token for each artifact
        // that player controls.
        addCard(Zone.BATTLEFIELD, playerA, "Cavern-Hoard Dragon"); // 6/6
        //
        addCard(Zone.BATTLEFIELD, playerB, "Sol Ring", 2);
        setLife(playerB, 5);

        attack(1, playerA, "Cavern-Hoard Dragon", playerB);

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        Assert.assertTrue("playerB should have lost the game", playerB.hasLost());
        assertPermanentCount(playerA, "Treasure Token", 2);
    }

    @Test
    public void test_NonLethalDamage_ArtifactDestroyedThenDefenderLosesInResponse() {
        // Whenever Cavern-Hoard Dragon deals combat damage to a player, you create a Treasure token for each artifact
        // that player controls.
        addCard(Zone.BATTLEFIELD, playerA, "Cavern-Hoard Dragon"); // 6/6
        //
        addCard(Zone.BATTLEFIELD, playerB, "Sol Ring", 2);
        setLife(playerB, 9);
        //
        // Destroy target artifact.
        addCard(Zone.HAND, playerC, "Shatter"); // {1}{R}
        // Lightning Bolt deals 3 damage to any target.
        addCard(Zone.HAND, playerC, "Lightning Bolt"); // {R}
        addCard(Zone.BATTLEFIELD, playerC, "Mountain", 3);

        attack(1, playerA, "Cavern-Hoard Dragon", playerB);
        // While trigger is on the stack, destroy one Sol Ring first, then deal lethal damage to playerB
        castSpell(1, PhaseStep.COMBAT_DAMAGE, playerC, "Shatter", "Sol Ring");
        waitStackResolved(1, PhaseStep.COMBAT_DAMAGE, playerC, true);
        castSpell(1, PhaseStep.COMBAT_DAMAGE, playerC, "Lightning Bolt", playerB);

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        Assert.assertTrue("playerB should have lost the game", playerB.hasLost());
        // playerB controlled 1 artifact immediately before leaving the game
        assertPermanentCount(playerA, "Treasure Token", 1);
    }

    @Test
    public void test_LethalCombatDamage_IncludesStolenArtifactOwnedByAnotherPlayer() {
        // Whenever Cavern-Hoard Dragon deals combat damage to a player, you create a Treasure token for each artifact
        // that player controls.
        addCard(Zone.BATTLEFIELD, playerA, "Cavern-Hoard Dragon"); // 6/6
        //
        addCard(Zone.BATTLEFIELD, playerB, "Sol Ring", 1);
        // Enchant artifact. You control enchanted artifact.
        addCard(Zone.HAND, playerB, "Steal Artifact"); // {2}{U}{U}
        addCard(Zone.BATTLEFIELD, playerB, "Island", 4);
        setLife(playerB, 5);
        //
        addCard(Zone.BATTLEFIELD, playerC, "Ornithopter", 1); // artifact creature

        // Turn 4 (playerB): steal playerC's Ornithopter (turn order: A -> D -> C -> B)
        castSpell(4, PhaseStep.PRECOMBAT_MAIN, playerB, "Steal Artifact", "Ornithopter");
        waitStackResolved(4, PhaseStep.PRECOMBAT_MAIN);
        checkPermanentCount("playerB controls stolen Ornithopter", 4, PhaseStep.POSTCOMBAT_MAIN, playerB, "Ornithopter", 1);

        // Turn 5 (playerA): deal lethal combat damage to playerB
        attack(5, playerA, "Cavern-Hoard Dragon", playerB);

        setStrictChooseMode(true);
        setStopAt(5, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        Assert.assertTrue("playerB should have lost the game", playerB.hasLost());
        // Ornithopter returns to playerC, but playerB controlled both Sol Ring and Ornithopter right before leaving
        assertPermanentCount(playerC, "Ornithopter", 1);
        assertPermanentCount(playerA, "Treasure Token", 2);
    }

    @Test
    public void test_LethalCombatDamage_CountsPermanentMadeArtifactByContinuousEffect() {
        // Whenever Cavern-Hoard Dragon deals combat damage to a player, you create a Treasure token for each artifact
        // that player controls.
        addCard(Zone.BATTLEFIELD, playerA, "Cavern-Hoard Dragon"); // 6/6
        //
        // {T}: Target nonland permanent becomes an artifact in addition to its other types until end of turn.
        addCard(Zone.BATTLEFIELD, playerB, "Liquimetal Torque"); // artifact
        addCard(Zone.BATTLEFIELD, playerB, "Grizzly Bears"); // 2/2 creature
        setLife(playerB, 5);

        attack(1, playerA, "Cavern-Hoard Dragon", playerB);
        activateAbility(1, PhaseStep.DECLARE_BLOCKERS, playerB, "{T}: Target nonland permanent", "Grizzly Bears");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        Assert.assertTrue("playerB should have lost the game", playerB.hasLost());
        // Liquimetal Torque + artifact Grizzly Bears
        assertPermanentCount(playerA, "Treasure Token", 2);
    }

    @Test
    public void test_LethalCombatDamage_ReturnedStolenCreatureMadeArtifactAfterLeave_NotCounted() {
        // Whenever Cavern-Hoard Dragon deals combat damage to a player, you create a Treasure token for each artifact
        // that player controls.
        addCard(Zone.BATTLEFIELD, playerA, "Cavern-Hoard Dragon"); // 6/6
        addCard(Zone.BATTLEFIELD, playerA, "Grizzly Bears"); // 2/2 creature owned by playerA
        // {T}: Target nonland permanent becomes an artifact in addition to its other types until end of turn.
        addCard(Zone.BATTLEFIELD, playerA, "Liquimetal Torque");
        //
        // Enchant creature. You control enchanted creature.
        addCard(Zone.HAND, playerB, "Control Magic"); // {2}{U}{U}
        addCard(Zone.BATTLEFIELD, playerB, "Island", 4);
        addCard(Zone.BATTLEFIELD, playerB, "Sol Ring");
        setLife(playerB, 5);

        // Turn 4 (playerB): steal playerA's Grizzly Bears (turn order: A -> D -> C -> B)
        castSpell(4, PhaseStep.PRECOMBAT_MAIN, playerB, "Control Magic", "Grizzly Bears");
        waitStackResolved(4, PhaseStep.PRECOMBAT_MAIN);
        checkPermanentCount("playerB controls stolen Grizzly Bears", 4, PhaseStep.POSTCOMBAT_MAIN, playerB, "Grizzly Bears", 1);

        // Turn 5 (playerA): lethal combat damage kills playerB; Grizzly Bears returns to playerA;
        // in response to the trigger, playerA turns Grizzly Bears into an artifact
        attack(5, playerA, "Cavern-Hoard Dragon", playerB);
        activateAbility(5, PhaseStep.COMBAT_DAMAGE, playerA, "{T}: Target nonland permanent", "Grizzly Bears");

        setStrictChooseMode(true);
        setStopAt(5, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        Assert.assertTrue("playerB should have lost the game", playerB.hasLost());
        assertPermanentCount(playerA, "Grizzly Bears", 1);
        // Grizzly Bears was NOT an artifact before playerB left, so only Sol Ring counts (1 Treasure, not 2)
        assertPermanentCount(playerA, "Treasure Token", 1);
    }

    @Test
    public void test_LethalTrampleDamage_IncludesArtifactCreatureDestroyedSimultaneously() {
        // Flying, trample
        // Whenever Cavern-Hoard Dragon deals combat damage to a player, you create a Treasure token for each artifact
        // that player controls.
        addCard(Zone.BATTLEFIELD, playerA, "Cavern-Hoard Dragon"); // 6/6
        //
        // Flying
        addCard(Zone.BATTLEFIELD, playerB, "Ornithopter"); // 0/2 artifact creature
        addCard(Zone.BATTLEFIELD, playerB, "Sol Ring");
        setLife(playerB, 4);

        // Dragon assigns 2 lethal damage to Ornithopter and 4 lethal trample damage to playerB
        attack(1, playerA, "Cavern-Hoard Dragon", playerB);
        block(1, playerB, "Ornithopter", "Cavern-Hoard Dragon");
        setChoiceAmount(playerA, 2);

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        Assert.assertTrue("playerB should have lost the game", playerB.hasLost());
        // Both Ornithopter and playerB leave during the same state-based actions check
        assertPermanentCount(playerA, "Treasure Token", 2);
    }

    @Test
    public void test_SimultaneousLethalDamageToTwoDefenders_IncludesCrossStolenArtifacts() {
        // Whenever Cavern-Hoard Dragon deals combat damage to a player, you create a Treasure token for each artifact
        // that player controls.
        addCard(Zone.BATTLEFIELD, playerA, "Cavern-Hoard Dragon", 2); // 6/6 flying
        //
        addCard(Zone.BATTLEFIELD, playerB, "Sol Ring");
        // Enchant artifact. You control enchanted artifact.
        addCard(Zone.HAND, playerB, "Steal Artifact"); // {2}{U}{U}
        addCard(Zone.BATTLEFIELD, playerB, "Island", 4);
        setLife(playerB, 5);
        //
        addCard(Zone.BATTLEFIELD, playerC, "Ornithopter");
        // Enchant artifact. You control enchanted artifact.
        addCard(Zone.HAND, playerC, "Steal Artifact"); // {2}{U}{U}
        addCard(Zone.BATTLEFIELD, playerC, "Island", 4);
        setLife(playerC, 5);

        // Turn 3 (playerC): steal playerB's Sol Ring (turn order: A -> D -> C -> B)
        castSpell(3, PhaseStep.PRECOMBAT_MAIN, playerC, "Steal Artifact", "Sol Ring");
        // Turn 4 (playerB): steal playerC's Ornithopter
        castSpell(4, PhaseStep.PRECOMBAT_MAIN, playerB, "Steal Artifact", "Ornithopter");

        // Turn 5 (playerA): deal lethal combat damage to playerB and playerC simultaneously
        attack(5, playerA, "Cavern-Hoard Dragon", playerB);
        attack(5, playerA, "Cavern-Hoard Dragon", playerC);
        setChoice(playerA, "Whenever {this} deals combat damage"); // stack trigger order

        setStrictChooseMode(true);
        setStopAt(5, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        Assert.assertTrue("playerB should have lost the game", playerB.hasLost());
        Assert.assertTrue("playerC should have lost the game", playerC.hasLost());
        // playerB controlled Ornithopter (1) and playerC controlled Sol Ring (1) right before both left simultaneously
        assertPermanentCount(playerA, "Treasure Token", 1 + 1);
    }
}
