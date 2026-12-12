package org.mage.test.rollback;

import mage.constants.PhaseStep;
import mage.constants.Zone;
import mage.game.Game;
import mage.game.GameState;
import mage.game.combat.CombatGroup;
import mage.game.permanent.Permanent;
import mage.players.Player;
import org.junit.Assert;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestPlayerBase;

import java.util.Set;
import java.util.UUID;

/**
 * Verifies that copying and restoring combat state isolates attack limits,
 * multi-blocker groups, toughness-for-damage filters, and attack/block requirements.
 *
 * @author JayDi85
 */
public class CombatCopyIsolationTest extends CardTestPlayerBase {

    @Test
    public void test_UndoAttackLimit_Crawlspace() {
        // No more than two creatures can attack you each combat.
        addCard(Zone.BATTLEFIELD, playerB, "Crawlspace");
        addCard(Zone.BATTLEFIELD, playerA, "Grizzly Bears"); // 2/2
        addCard(Zone.BATTLEFIELD, playerA, "Silvercoat Lion"); // 2/2
        addCard(Zone.BATTLEFIELD, playerA, "Elite Vanguard"); // 2/1

        attack(1, playerA, "Grizzly Bears", playerB);

        runCode("undoing a declared attacker must free the Crawlspace slot for another attacker",
                1, PhaseStep.DECLARE_ATTACKERS, playerA, (info, player, game) -> {
                    Permanent lion = getPermanent("Silvercoat Lion", playerA);
                    Permanent vanguard = getPermanent("Elite Vanguard", playerA);

                    // Human declares a second attacker with undo enabled, then clicks UNDO
                    player.declareAttacker(lion.getId(), playerB.getId(), game, true);
                    Assert.assertTrue("second attacker should be declared",
                            game.getCombat().getAttackers().contains(lion.getId()));

                    game.undo(playerA.getId());
                    Assert.assertFalse("undo must remove the second attacker",
                            game.getCombat().getAttackers().contains(lion.getId()));

                    // Declaring a different second attacker must now succeed under Crawlspace
                    player.declareAttacker(vanguard.getId(), playerB.getId(), game, true);
                    Assert.assertTrue("undoing a declared attacker must free the Crawlspace slot for another attacker",
                            game.getCombat().getAttackers().contains(vanguard.getId()));
                });

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        assertLife(playerB, 20 - 2 - 2);
    }

    @Test
    public void test_CopyAttackLimit_Crawlspace() {
        // No more than two creatures can attack you each combat.
        addCard(Zone.BATTLEFIELD, playerB, "Crawlspace");
        addCard(Zone.BATTLEFIELD, playerA, "Grizzly Bears"); // 2/2
        addCard(Zone.BATTLEFIELD, playerA, "Silvercoat Lion"); // 2/2
        addCard(Zone.BATTLEFIELD, playerA, "Elite Vanguard"); // 2/1

        attack(1, playerA, "Grizzly Bears", playerB);

        runCode("declaring a second attacker in an AI simulation must not consume a Crawlspace slot in the live game",
                1, PhaseStep.DECLARE_ATTACKERS, playerA, (info, player, game) -> {
                    Permanent lion = getPermanent("Silvercoat Lion", playerA);
                    Permanent vanguard = getPermanent("Elite Vanguard", playerA);

                    Game sim = game.createSimulationForAI();
                    Assert.assertTrue(sim.getCombat().declareAttacker(lion.getId(), playerB.getId(), playerA.getId(), sim));

                    player.declareAttacker(vanguard.getId(), playerB.getId(), game, true);
                    Assert.assertTrue("simulated attacker must not consume Crawlspace slot in live game",
                            game.getCombat().getAttackers().contains(vanguard.getId()));
                });

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        assertLife(playerB, 20 - 2 - 2);
    }

    @Test
    public void test_UndoMultiBlockDamageAssignment_PalaceGuard() {
        // This creature can block any number of creatures.
        addCard(Zone.BATTLEFIELD, playerB, "Palace Guard"); // 1/4
        addCard(Zone.BATTLEFIELD, playerA, "Grizzly Bears"); // 2/2
        addCard(Zone.BATTLEFIELD, playerA, "Llanowar Elves"); // 1/1
        addCard(Zone.BATTLEFIELD, playerA, "Savannah Lions"); // 2/1

        attack(1, playerA, "Grizzly Bears", playerB);
        attack(1, playerA, "Llanowar Elves", playerB);
        attack(1, playerA, "Savannah Lions", playerB);
        block(1, playerB, "Palace Guard", "Grizzly Bears");
        block(1, playerB, "Palace Guard", "Llanowar Elves");

        runCode("undoing an extra block by a multi-blocker must not leave the unblocked attacker in its blocking group",
                1, PhaseStep.DECLARE_BLOCKERS, playerB, (info, player, game) -> {
                    Permanent palaceGuard = getPermanent("Palace Guard", playerB);
                    Permanent savannahLions = getPermanent("Savannah Lions", playerA);

                    int bookmark = game.bookmarkState();
                    player.declareBlocker(playerB.getId(), palaceGuard.getId(), savannahLions.getId(), game, false);
                    Assert.assertTrue(game.getCombat().findGroup(savannahLions.getId()).getBlocked());

                    Assert.assertNotNull(game.restoreState(bookmark, "undo third block"));
                    Assert.assertFalse("undone attacker must be unblocked",
                            game.getCombat().findGroup(savannahLions.getId()).getBlocked());

                    CombatGroup guardGroup = game.getCombat().getBlockingGroups().stream()
                            .filter(g -> g.getBlockers().contains(palaceGuard.getId()))
                            .findFirst()
                            .orElse(null);
                    Assert.assertNotNull(guardGroup);
                    Assert.assertFalse("undone attacker must not remain in multi-blocker damage group",
                            guardGroup.getAttackers().contains(savannahLions.getId()));
                    Assert.assertEquals(2, guardGroup.getAttackers().size());
                });

        // Palace Guard (1/4) divides 1 damage only among the 2 blocked attackers: 0 to Grizzly Bears, 1 to Llanowar Elves
        setChoiceAmount(playerB, 0, 1);

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        assertLife(playerB, 20 - 2);
        assertGraveyardCount(playerA, "Llanowar Elves", 1);
        assertPermanentCount(playerA, "Grizzly Bears", 1);
        assertPermanentCount(playerA, "Savannah Lions", 1);
        assertPermanentCount(playerB, "Palace Guard", 1);
    }

    @Test
    public void test_CopyAndRestoreToughnessCombatDamage_DoranTheSiegeTower() {
        // Each creature assigns combat damage equal to its toughness rather than its power.
        addCard(Zone.BATTLEFIELD, playerA, "Doran, the Siege Tower"); // 0/5
        addCard(Zone.BATTLEFIELD, playerB, "Grizzly Bears"); // 2/2

        attack(1, playerA, "Doran, the Siege Tower", playerB);
        block(1, playerB, "Grizzly Bears", "Doran, the Siege Tower");

        runCode("copied and restored combat states must preserve toughness-based combat damage filters",
                1, PhaseStep.DECLARE_BLOCKERS, playerA, (info, player, game) -> {
                    Permanent doran = getPermanent("Doran, the Siege Tower", playerA);
                    Permanent bears = getPermanent("Grizzly Bears", playerB);
                    Assert.assertTrue(game.getCombat().useToughnessForDamage(doran, game));

                    // Copied game (such as AI combat simulation) must keep assigning damage by toughness
                    Game sim = game.createSimulationForAI();
                    Permanent simDoran = sim.getPermanent(doran.getId());
                    Permanent simBears = sim.getPermanent(bears.getId());
                    Assert.assertTrue("copied combat must keep toughness-based combat damage active",
                            sim.getCombat().useToughnessForDamage(simDoran, sim));

                    CombatGroup simGroup = sim.getCombat().findGroup(simDoran.getId());
                    Assert.assertNotNull(simGroup);
                    simGroup.assignDamageToBlockers(false, sim);
                    simGroup.applyDamage(sim);
                    Assert.assertEquals("Doran (0/5) must deal 5 combat damage in simulated combat, not 0",
                            5, simBears.getDamage());

                    // Resetting copied combat must not affect live combat
                    sim.getCombat().reset(sim);
                    Assert.assertTrue(game.getCombat().useToughnessForDamage(doran, game));

                    // Restoring from a bookmark must immediately keep toughness-based damage active
                    int bookmark = game.bookmarkState();
                    Assert.assertNotNull(game.restoreState(bookmark, "test toughness damage restore"));
                    Assert.assertTrue("restored combat must keep toughness-based combat damage active",
                            game.getCombat().useToughnessForDamage(game.getPermanent(doran.getId()), game));
                });

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        assertGraveyardCount(playerB, "Grizzly Bears", 1);
        assertPermanentCount(playerA, "Doran, the Siege Tower", 1);
        assertDamageReceived(playerA, "Doran, the Siege Tower", 2);
    }

    @Test
    public void test_CopyMustBlockRequirement_PrizedUnicorn() {
        // All creatures able to block this creature do so.
        addCard(Zone.BATTLEFIELD, playerA, "Prized Unicorn"); // 2/2
        addCard(Zone.BATTLEFIELD, playerA, "Grizzly Bears"); // 2/2
        // All creatures able to block target creature this turn do so.
        addCard(Zone.HAND, playerA, "Bloodscent"); // {3}{G} instant
        addCard(Zone.BATTLEFIELD, playerA, "Forest", 4);
        // This creature can block any number of creatures.
        addCard(Zone.BATTLEFIELD, playerB, "Palace Guard"); // 1/4

        attack(1, playerA, "Prized Unicorn", playerB);
        attack(1, playerA, "Grizzly Bears", playerB);
        castSpell(1, PhaseStep.DECLARE_BLOCKERS, playerA, "Bloodscent", "Grizzly Bears");

        runCode("adding a must-block requirement in a copied game must not weaken live block requirements",
                1, PhaseStep.DECLARE_BLOCKERS, playerA, (info, player, game) -> {
                    Permanent bears = getPermanent("Grizzly Bears", playerA);
                    Permanent guard = getPermanent("Palace Guard", playerB);

                    // Simulate resolving Bloodscent and re-evaluating block requirements in an AI copy
                    Game sim = game.createSimulationForAI();
                    sim.getStack().resolve(sim);
                    sim.applyEffects();
                    sim.getCombat().selectBlockers(sim);

                    // Back in live game (before Bloodscent resolves), Palace Guard must still be forced to block Prized Unicorn
                    int bookmark = game.bookmarkState();
                    game.getCombat().removeBlocker(guard.getId(), game);
                    Player livePlayerB = game.getPlayer(playerB.getId());
                    livePlayerB.declareBlocker(playerB.getId(), guard.getId(), bears.getId(), game, false);
                    boolean validBlock = game.getCombat().checkBlockRequirementsAfter(livePlayerB, livePlayerB, game);
                    Assert.assertNotNull(game.restoreState(bookmark, "restore legal block"));

                    Assert.assertFalse("must-block additions in copied combat must not leak into live game", validBlock);
                });

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        assertLife(playerB, 20 - 2);
        assertPermanentCount(playerA, "Prized Unicorn", 1);
        assertDamageReceived(playerA, "Prized Unicorn", 1);
        assertPermanentCount(playerB, "Palace Guard", 1);
        assertDamageReceived(playerB, "Palace Guard", 2);
    }

    @Test
    public void test_CopyAndRestoreForcedAttackRequirement_Juggernaut() {
        // This creature attacks each combat if able.
        addCard(Zone.BATTLEFIELD, playerA, "Juggernaut"); // 5/3

        runCode("copying and restoring combat must isolate forced-attack defender sets",
                1, PhaseStep.DECLARE_ATTACKERS, playerA, (info, player, game) -> {
                    Permanent juggernaut = getPermanent("Juggernaut", playerA);
                    Set<UUID> liveForcedDefenders = game.getCombat().getCreaturesForcedToAttack().get(juggernaut.getId());
                    Assert.assertNotNull("Juggernaut must be tracked as forced to attack", liveForcedDefenders);

                    GameState copyState = game.getState().copy();
                    Set<UUID> copyForcedDefenders = copyState.getCombat().getCreaturesForcedToAttack().get(juggernaut.getId());
                    Assert.assertNotNull(copyForcedDefenders);

                    UUID extraDefenderId = UUID.randomUUID();
                    copyForcedDefenders.add(extraDefenderId);
                    Assert.assertFalse("mutating forced-attack set on copied state must not leak to live combat",
                            liveForcedDefenders.contains(extraDefenderId));

                    int bookmark = game.bookmarkState();
                    liveForcedDefenders.add(extraDefenderId);
                    Assert.assertTrue(game.getCombat().getCreaturesForcedToAttack().get(juggernaut.getId()).contains(extraDefenderId));

                    Assert.assertNotNull(game.restoreState(bookmark, "test forced-attack restore"));
                    Assert.assertFalse("restoring bookmark must roll back forced-attack set mutations",
                            game.getCombat().getCreaturesForcedToAttack().get(juggernaut.getId()).contains(extraDefenderId));
                });

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        assertLife(playerB, 20 - 5);
    }
}
