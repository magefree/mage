package org.mage.test.AI.basic;

import mage.cards.Card;
import mage.constants.PhaseStep;
import mage.constants.Zone;
import mage.counters.CounterType;
import mage.game.Game;
import mage.game.permanent.Permanent;
import mage.player.ai.MCTSPlayer;
import mage.player.ai.SimulatedPlayer2;
import mage.player.ai.SimulatedPlayerMCTS;
import mage.players.Player;
import mage.players.PlayerImpl;
import org.junit.Assert;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestPlayerBaseWithAIHelps;

/**
 * Verifies that rollback bookmarks work cleanly inside AI simulations without leaking bookmarks
 * or copying stale storedBookmark pointers from the parent game (issue #16799).
 *
 * @author JayDi85
 */
public class SimulationRollbackAITest extends CardTestPlayerBaseWithAIHelps {

    @Test
    public void test_FailedManaAbilityRollback_EvendoWakingHaven_CastArtifact() {
        // {T}: Add {G}.
        // STATION 12+ {G}, {T}: Add {G} for each creature you control.
        addCard(Zone.BATTLEFIELD, playerA, "Evendo, Waking Haven");
        addCard(Zone.BATTLEFIELD, playerA, "Grizzly Bears", 2);
        // {1} Artifact
        addCard(Zone.HAND, playerA, "Fountainport Bell");

        addCounters(1, PhaseStep.UPKEEP, playerA, "Evendo, Waking Haven", CounterType.CHARGE, 12);
        aiPlayPriority(1, PhaseStep.PRECOMBAT_MAIN, playerA);

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertTapped("Evendo, Waking Haven", true);
        assertPermanentCount(playerA, "Fountainport Bell", 1);
    }

    @Test
    public void test_FailedManaAbilityRollback_EvendoWakingHaven_ActivateAbility() {
        // {T}: Add {G}.
        // STATION 12+ {G}, {T}: Add {G} for each creature you control.
        addCard(Zone.BATTLEFIELD, playerA, "Evendo, Waking Haven");
        // {1}, Sacrifice this artifact: Draw a card.
        addCard(Zone.BATTLEFIELD, playerA, "Fountainport Bell");
        // Whenever you draw a card, create a 1/1 blue and red Insect creature token with flying and haste.
        addCard(Zone.BATTLEFIELD, playerA, "The Locust God");
        addCard(Zone.BATTLEFIELD, playerA, "Grizzly Bears", 1);

        addCounters(1, PhaseStep.UPKEEP, playerA, "Evendo, Waking Haven", CounterType.CHARGE, 12);
        aiPlayPriority(1, PhaseStep.PRECOMBAT_MAIN, playerA);

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertTapped("Evendo, Waking Haven", true);
        assertGraveyardCount(playerA, "Fountainport Bell", 1);
        assertPermanentCount(playerA, "Insect Token", 1);
    }

    @Test
    public void test_FailedManaAbilityRollback_SunkenRuins() {
        // {T}: Add {C}.
        // {U/B}, {T}: Add {U}{U}, {U}{B}, or {B}{B}.
        addCard(Zone.BATTLEFIELD, playerA, "Sunken Ruins");
        // {1} Artifact
        addCard(Zone.HAND, playerA, "Sol Ring");

        aiPlayPriority(1, PhaseStep.PRECOMBAT_MAIN, playerA);

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertTapped("Sunken Ruins", true);
        assertPermanentCount(playerA, "Sol Ring", 1);
    }

    @Test
    public void test_FailedManaAbilityRollback_NykthosShrineToNyx() {
        // {T}: Add {C}.
        // {2}, {T}: Choose a color. Add an amount of mana of that color equal to your devotion to that color.
        addCard(Zone.BATTLEFIELD, playerA, "Nykthos, Shrine to Nyx");
        addCard(Zone.BATTLEFIELD, playerA, "Grizzly Bears", 2);
        // {1} Artifact
        addCard(Zone.HAND, playerA, "Sol Ring");

        aiPlayPriority(1, PhaseStep.PRECOMBAT_MAIN, playerA);

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertTapped("Nykthos, Shrine to Nyx", true);
        assertPermanentCount(playerA, "Sol Ring", 1);
    }

    @Test
    public void test_FailedManaAbilityRollback_CastleGarenbrig() {
        // {T}: Add {G}.
        // {2}{G}{G}, {T}: Add six {G}. Spend this mana only to cast creature spells or activate abilities of creatures.
        addCard(Zone.BATTLEFIELD, playerA, "Castle Garenbrig");
        // {1} Artifact Creature
        addCard(Zone.HAND, playerA, "Signal Pest");

        aiPlayPriority(1, PhaseStep.PRECOMBAT_MAIN, playerA);

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertTapped("Castle Garenbrig", true);
        assertPermanentCount(playerA, "Signal Pest", 1);
    }

    @Test
    public void test_SimulationCopy_ResetsStaleStoredBookmark() {
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 1);

        runCode("copied simulation must reset player storedBookmark because bookmark buffer is empty",
                1, PhaseStep.PRECOMBAT_MAIN, playerA, (info, player, game) -> {
                    Permanent mountain = game.getBattlefield().getAllActivePermanents(player.getId()).get(0);
                    Assert.assertTrue(player.activateAbility(mountain.getAbilities().getActivatedManaAbilities(Zone.BATTLEFIELD).get(0), game));
                    Assert.assertTrue("parent player must have storedBookmark > 0", player.getStoredBookmark() > 0);

                    Game sim = game.createSimulationForAI();
                    Player simPlayer = sim.getPlayer(player.getId());
                    Assert.assertEquals("simulation starts with empty bookmark buffer", 0, sim.getSavedStateSize());
                    Assert.assertEquals("simulation player must not inherit stale storedBookmark from parent", -1, simPlayer.getStoredBookmark());
                });

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();
    }

    @Test
    public void test_Simulation_DoesNotLeakBookmarksAfterActionsAndRollbacks() {
        // {T}: Add {C}.
        // {U/B}, {T}: Add {U}{U}, {U}{B}, or {B}{B}.
        addCard(Zone.BATTLEFIELD, playerA, "Sunken Ruins");
        addCard(Zone.BATTLEFIELD, playerA, "Forest", 1);
        // {1} Artifact
        addCard(Zone.HAND, playerA, "Sol Ring");
        // {G} Creature
        addCard(Zone.HAND, playerA, "Llanowar Elves");

        runCode("simulation must clean up all bookmarks after both failed and successful payments",
                1, PhaseStep.PRECOMBAT_MAIN, playerA, (info, player, game) -> {
                    // Case 1: cast Llanowar Elves using simple Forest ({T}: Add {G})
                    Game sim1 = game.createSimulationForAI();
                    Player simPlayer1 = sim1.getPlayer(player.getId());
                    Assert.assertEquals(0, sim1.getSavedStateSize());
                    Card elves = simPlayer1.getHand().getCards(sim1).stream()
                            .filter(c -> c.getName().equals("Llanowar Elves"))
                            .findFirst().orElseThrow(AssertionError::new);
                    Assert.assertTrue("cast Llanowar Elves in simulation", simPlayer1.activateAbility(elves.getSpellAbility(), sim1));
                    Assert.assertEquals("no bookmarks leaked after simple mana cast", 0, sim1.getSavedStateSize());

                    // Case 2: cast Sol Ring using Sunken Ruins (tries {U/B},{T}, fails & rolls back, falls back to {T}: Add {C})
                    Game sim2 = game.createSimulationForAI();
                    Player simPlayer2 = sim2.getPlayer(player.getId());
                    Assert.assertEquals(0, sim2.getSavedStateSize());
                    Card solRing = simPlayer2.getHand().getCards(sim2).stream()
                            .filter(c -> c.getName().equals("Sol Ring"))
                            .findFirst().orElseThrow(AssertionError::new);
                    Assert.assertTrue("cast Sol Ring in simulation after Sunken Ruins rollback", simPlayer2.activateAbility(solRing.getSpellAbility(), sim2));
                    Assert.assertEquals("no bookmarks leaked after rollback + fallback cast", 0, sim2.getSavedStateSize());
                });

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();
    }

    @Test
    public void test_SimulatedPlayer2_RollbackRestoresOwnStateAndOriginalPlayer() {
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 1);

        // Set up two rigged coin flips so we can verify originalPlayer's choice queue rolls back with SimulatedPlayer2
        setFlipCoinResult(playerA, true);
        setFlipCoinResult(playerA, false);

        runCode("SimulatedPlayer2 rollback must restore both PlayerImpl fields and originalPlayer state",
                1, PhaseStep.PRECOMBAT_MAIN, playerA, (info, player, game) -> {
                    Game sim = game.createSimulationForAI();
                    Player origGamePlayer = sim.getPlayer(player.getId());
                    SimulatedPlayer2 simPlayer = new SimulatedPlayer2(origGamePlayer, true);
                    sim.getState().getPlayers().put(player.getId(), simPlayer);

                    int bookmark = sim.bookmarkState();
                    simPlayer.setLife(13, sim, null);
                    // Consume the first rigged coin flip (true) on originalPlayer before rolling back
                    Assert.assertTrue("first flip before rollback must be true", simPlayer.flipCoinResult(sim));

                    Assert.assertNotNull("rollback must succeed on SimulatedPlayer2", sim.restoreState(bookmark, "test SimulatedPlayer2 restore"));
                    Player afterRollback = sim.getPlayer(player.getId());
                    Assert.assertTrue("player must remain SimulatedPlayer2", afterRollback instanceof SimulatedPlayer2);
                    Assert.assertEquals("life must be restored", 20, afterRollback.getLife());
                    Assert.assertTrue("restored originalPlayer must still return true for the first flip", afterRollback.flipCoinResult(sim));
                    Assert.assertFalse("second flip must return false", afterRollback.flipCoinResult(sim));

                    // restore() must reject incompatible player classes instead of converting across classes
                    try {
                        afterRollback.restore(origGamePlayer);
                        Assert.fail("SimulatedPlayer2.restore must reject non-SimulatedPlayer2");
                    } catch (IllegalArgumentException expected) {
                        Assert.assertTrue(expected.getMessage().contains("can't restore from player class"));
                    }
                });

        // Consume the two test choices on the real player so strict mode is clean
        runCode("consume rigged coin flips on real player",
                1, PhaseStep.PRECOMBAT_MAIN, playerA, (info, player, game) -> {
                    Assert.assertTrue(player.flipCoinResult(game));
                    Assert.assertFalse(player.flipCoinResult(game));
                });

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();
    }

    @Test
    public void test_SimulatedPlayerMCTS_RollbackRestoresOwnState() {
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 1);

        runCode("MCTSPlayer and SimulatedPlayerMCTS must initialize via constructor and restore strictly from own class",
                1, PhaseStep.PRECOMBAT_MAIN, playerA, (info, player, game) -> {
                    Game sim = game.createSimulationForAI();
                    Player origSimPlayer = sim.getPlayer(player.getId());

                    // Verify MCTSPlayer copy-conversion constructor and rollback of nextAction
                    MCTSPlayer mctsPlayer = new MCTSPlayer((PlayerImpl) origSimPlayer.getRealPlayer());
                    mctsPlayer.setMatchPlayer(origSimPlayer.getMatchPlayer());
                    mctsPlayer.setNextAction(MCTSPlayer.NextAction.PRIORITY);
                    sim.getState().getPlayers().put(player.getId(), mctsPlayer);

                    int mctsBookmark = sim.bookmarkState();
                    mctsPlayer.setLife(11, sim, null);
                    mctsPlayer.setNextAction(MCTSPlayer.NextAction.SELECT_ATTACKERS);
                    Assert.assertNotNull(sim.restoreState(mctsBookmark, "test MCTSPlayer restore"));
                    MCTSPlayer restoredMcts = (MCTSPlayer) sim.getPlayer(player.getId());
                    Assert.assertEquals(20, restoredMcts.getLife());
                    Assert.assertEquals(MCTSPlayer.NextAction.PRIORITY, restoredMcts.getNextAction());

                    // Verify SimulatedPlayerMCTS constructor, rollback, and strict restore type check
                    SimulatedPlayerMCTS simMcts = new SimulatedPlayerMCTS(origSimPlayer, true);
                    sim.getState().getPlayers().put(player.getId(), simMcts);

                    int simBookmark = sim.bookmarkState();
                    simMcts.setLife(9, sim, null);
                    Assert.assertNotNull(sim.restoreState(simBookmark, "test SimulatedPlayerMCTS restore"));
                    Player afterRollback = sim.getPlayer(player.getId());
                    Assert.assertTrue(afterRollback instanceof SimulatedPlayerMCTS);
                    Assert.assertEquals(20, afterRollback.getLife());

                    try {
                        afterRollback.restore(origSimPlayer);
                        Assert.fail("SimulatedPlayerMCTS.restore must reject non-SimulatedPlayerMCTS");
                    } catch (IllegalArgumentException expected) {
                        Assert.assertTrue(expected.getMessage().contains("can't restore from player class"));
                    }
                });

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();
    }
}
