package org.mage.test.cards.single.trk;

import mage.constants.PhaseStep;
import mage.constants.Zone;
import mage.counters.CounterType;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestPlayerBase;

/**
 * @author JayDi85
 */
public class JettRenoProblemSolverTest extends CardTestPlayerBase {

    @Test
    public void test_BecomesTapped_PowerLessThanFour_SurveilsOne() {
        // Whenever Jett Reno becomes tapped, surveil 1. If her power is 4 or greater, instead draw a card.
        // Whenever you face a dilemma, put a +1/+1 counter on Jett Reno.
        addCard(Zone.BATTLEFIELD, playerA, "Jett Reno, Problem Solver"); // 1/2
        // Choose one -- Permanents you control gain indestructible until end of turn.
        addCard(Zone.HAND, playerA, "Boros Charm", 2); // {R}{W} each
        addCard(Zone.BATTLEFIELD, playerA, "Plateau", 4);
        addCard(Zone.LIBRARY, playerA, "Grizzly Bears"); // top of library to surveil into graveyard
        skipInitShuffling();

        // Two dilemmas -> 2 counters -> power 3 (still less than 4)
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Boros Charm");
        setModeChoice(playerA, "2"); // indestructible
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Boros Charm");
        setModeChoice(playerA, "2"); // indestructible
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);

        attack(1, playerA, "Jett Reno, Problem Solver");
        addTarget(playerA, "Grizzly Bears"); // surveil 1 -> graveyard

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        assertCounterCount(playerA, "Jett Reno, Problem Solver", CounterType.P1P1, 1 + 1);
        assertGraveyardCount(playerA, "Grizzly Bears", 1); // surveiled to graveyard
        assertHandCount(playerA, 0); // did not draw
        assertLife(playerB, 20 - 3);
    }

    @Test
    public void test_BecomesTapped_PowerFourOrGreater_DrawsInsteadOfSurveil() {
        // Whenever Jett Reno becomes tapped, surveil 1. If her power is 4 or greater, instead draw a card.
        // Whenever you face a dilemma, put a +1/+1 counter on Jett Reno.
        addCard(Zone.BATTLEFIELD, playerA, "Jett Reno, Problem Solver"); // 1/2
        // Choose one -- Permanents you control gain indestructible until end of turn.
        addCard(Zone.HAND, playerA, "Boros Charm", 3); // {R}{W} each
        addCard(Zone.BATTLEFIELD, playerA, "Plateau", 6);
        addCard(Zone.LIBRARY, playerA, "Grizzly Bears"); // top card drawn instead of surveiled
        skipInitShuffling();

        // Three dilemmas -> 3 counters -> power 4
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Boros Charm");
        setModeChoice(playerA, "2"); // indestructible
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Boros Charm");
        setModeChoice(playerA, "2"); // indestructible
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Boros Charm");
        setModeChoice(playerA, "2"); // indestructible
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);

        attack(1, playerA, "Jett Reno, Problem Solver");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        assertCounterCount(playerA, "Jett Reno, Problem Solver", CounterType.P1P1, 1 + 1 + 1);
        assertHandCount(playerA, 1);
        assertHandCount(playerA, "Grizzly Bears", 1); // drew instead of surveilling
        assertGraveyardCount(playerA, "Grizzly Bears", 0);
        assertLife(playerB, 20 - 4);
    }

    @Test
    public void test_BecomesTapped_PumpedInResponse_DrawsInsteadOfSurveil() {
        // Jett Reno, Problem Solver ruling:
        // Jett Reno's first ability checks her power as it resolves. If she's not on the battlefield
        // at that time, use her power as she last existed on the battlefield to determine whether to
        // draw a card or surveil 1.
        // (2026-10-07)

        // Whenever Jett Reno becomes tapped, surveil 1. If her power is 4 or greater, instead draw a card.
        addCard(Zone.BATTLEFIELD, playerA, "Jett Reno, Problem Solver"); // 1/2
        // Target creature gets +3/+3 until end of turn.
        addCard(Zone.HAND, playerA, "Giant Growth"); // {G}
        addCard(Zone.BATTLEFIELD, playerA, "Forest", 1);
        addCard(Zone.LIBRARY, playerA, "Grizzly Bears"); // top card drawn after pump resolves
        skipInitShuffling();

        attack(1, playerA, "Jett Reno, Problem Solver");
        castSpell(1, PhaseStep.DECLARE_ATTACKERS, playerA, "Giant Growth", "Jett Reno, Problem Solver"); // becomes 4/5 before trigger resolves

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        assertHandCount(playerA, 1);
        assertHandCount(playerA, "Grizzly Bears", 1); // drew instead of surveilling
        assertGraveyardCount(playerA, "Grizzly Bears", 0);
        assertLife(playerB, 20 - 4);
    }

    @Test
    public void test_BecomesTapped_RemovedInResponse_UsesLastKnownPower() {
        // Jett Reno, Problem Solver ruling:
        // Jett Reno's first ability checks her power as it resolves. If she's not on the battlefield
        // at that time, use her power as she last existed on the battlefield to determine whether to
        // draw a card or surveil 1.
        // (2026-10-07)

        // Whenever Jett Reno becomes tapped, surveil 1. If her power is 4 or greater, instead draw a card.
        addCard(Zone.BATTLEFIELD, playerA, "Jett Reno, Problem Solver"); // 1/2
        // Target creature gets +3/+3 until end of turn.
        addCard(Zone.HAND, playerA, "Giant Growth"); // {G}
        addCard(Zone.BATTLEFIELD, playerA, "Forest", 1);
        // Destroy target creature.
        addCard(Zone.HAND, playerB, "Murder"); // {1}{B}{B}
        addCard(Zone.BATTLEFIELD, playerB, "Swamp", 3);
        addCard(Zone.LIBRARY, playerA, "Grizzly Bears"); // top card drawn via LKI power 4
        skipInitShuffling();

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Giant Growth", "Jett Reno, Problem Solver"); // becomes 4/5
        attack(1, playerA, "Jett Reno, Problem Solver");
        castSpell(1, PhaseStep.DECLARE_ATTACKERS, playerB, "Murder", "Jett Reno, Problem Solver"); // dies with power 4

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        assertGraveyardCount(playerA, "Jett Reno, Problem Solver", 1);
        assertHandCount(playerA, 1);
        assertHandCount(playerA, "Grizzly Bears", 1); // drew using LKI power 4
        assertGraveyardCount(playerA, "Grizzly Bears", 0);
    }

    @Test
    public void test_Dilemma_BlinkedInResponse_DoesNotPutCounter() {
        // Whenever you face a dilemma, put a +1/+1 counter on Jett Reno.
        addCard(Zone.BATTLEFIELD, playerA, "Jett Reno, Problem Solver");
        // Choose one -- Permanents you control gain indestructible until end of turn.
        addCard(Zone.HAND, playerA, "Boros Charm"); // {R}{W}
        addCard(Zone.BATTLEFIELD, playerA, "Plateau", 2);
        // Exile target creature you control, then return that card to the battlefield under your control.
        addCard(Zone.HAND, playerA, "Cloudshift"); // {W}
        addCard(Zone.BATTLEFIELD, playerA, "Plains", 1);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Boros Charm");
        setModeChoice(playerA, "2"); // indestructible
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Cloudshift", "Jett Reno, Problem Solver");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertPermanentCount(playerA, "Jett Reno, Problem Solver", 1);
        assertCounterCount(playerA, "Jett Reno, Problem Solver", CounterType.P1P1, 0);
    }

    @Test
    public void test_OpponentDilemma_DoesNotTrigger() {
        // Whenever you face a dilemma, put a +1/+1 counter on Jett Reno.
        addCard(Zone.BATTLEFIELD, playerA, "Jett Reno, Problem Solver");
        // Choose one -- Permanents you control gain indestructible until end of turn.
        addCard(Zone.HAND, playerB, "Boros Charm"); // {R}{W}
        addCard(Zone.BATTLEFIELD, playerB, "Plateau", 2);

        castSpell(2, PhaseStep.PRECOMBAT_MAIN, playerB, "Boros Charm");
        setModeChoice(playerB, "2"); // indestructible

        setStrictChooseMode(true);
        setStopAt(2, PhaseStep.END_TURN);
        execute();

        assertCounterCount(playerA, "Jett Reno, Problem Solver", CounterType.P1P1, 0);
    }
}
