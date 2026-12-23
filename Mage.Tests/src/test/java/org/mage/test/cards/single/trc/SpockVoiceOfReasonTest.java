package org.mage.test.cards.single.trc;

import mage.constants.PhaseStep;
import mage.constants.Zone;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestPlayerBase;

/**
 * @author PedroSeraggi, JayDi85
 */
public class SpockVoiceOfReasonTest extends CardTestPlayerBase {

    @Test
    public void test_CountsNontokenPermanentsEnteredThisTurn_ExcludesTokensAndEarlierTurns() {
        // {2}, {T}: Draw a card for each nontoken permanent you control that entered this turn.
        addCard(Zone.BATTLEFIELD, playerA, "Spock, Voice of Reason");
        addCard(Zone.BATTLEFIELD, playerA, "Plains", 2); // for Spock's ability
        //
        addCard(Zone.HAND, playerA, "Swamp"); // land entered this turn
        addCard(Zone.HAND, playerA, "Sol Ring"); // {1} artifact entered this turn
        addCard(Zone.BATTLEFIELD, playerA, "Plains", 1); // for Sol Ring
        // Create two 1/1 white Soldier creature tokens.
        addCard(Zone.HAND, playerA, "Raise the Alarm"); // {1}{W}
        addCard(Zone.BATTLEFIELD, playerA, "Plains", 2); // for Raise the Alarm

        playLand(3, PhaseStep.PRECOMBAT_MAIN, playerA, "Swamp");

        castSpell(3, PhaseStep.PRECOMBAT_MAIN, playerA, "Raise the Alarm", true);

        castSpell(3, PhaseStep.PRECOMBAT_MAIN, playerA, "Sol Ring", true);

        activateAbility(3, PhaseStep.PRECOMBAT_MAIN, playerA, "{2}, {T}");

        setStrictChooseMode(true);
        setStopAt(3, PhaseStep.END_TURN);
        execute();

        assertPermanentCount(playerA, "Soldier Token", 2);
        assertHandCount(playerA, 1 + 2); // turn 3 draw step + Swamp and Sol Ring (not tokens or earlier-turn permanents)
    }

    @Test
    public void test_PermanentLeavesBeforeResolve_NotCounted() {
        // Spock, Voice of Reason ruling:
        // Spock's ability considers only nontoken permanents you control as his ability resolves. If a nontoken
        // permanent you controlled entered earlier in the turn but leaves the battlefield before that ability
        // resolves, it won't count.
        // (2026-10-07)

        // {2}, {T}: Draw a card for each nontoken permanent you control that entered this turn.
        addCard(Zone.BATTLEFIELD, playerA, "Spock, Voice of Reason");
        addCard(Zone.BATTLEFIELD, playerA, "Island", 2); // for Spock's ability
        //
        addCard(Zone.HAND, playerA, "Grizzly Bears"); // {1}{G} 2/2
        addCard(Zone.BATTLEFIELD, playerA, "Forest", 2); // for Grizzly Bears
        addCard(Zone.HAND, playerA, "Swamp"); // stays on battlefield
        // Destroy target creature.
        addCard(Zone.HAND, playerB, "Murder"); // {1}{B}{B}
        addCard(Zone.BATTLEFIELD, playerB, "Swamp", 3); // for Murder

        playLand(3, PhaseStep.PRECOMBAT_MAIN, playerA, "Swamp");

        castSpell(3, PhaseStep.PRECOMBAT_MAIN, playerA, "Grizzly Bears", true);

        activateAbility(3, PhaseStep.BEGIN_COMBAT, playerA, "{2}, {T}");
        castSpell(3, PhaseStep.BEGIN_COMBAT, playerB, "Murder", "Grizzly Bears");

        setStrictChooseMode(true);
        setStopAt(3, PhaseStep.END_TURN);
        execute();

        assertGraveyardCount(playerA, "Grizzly Bears", 1);
        assertHandCount(playerA, 1 + 1); // turn 3 draw step + Swamp only (Grizzly Bears left before resolve)
    }

    @Test
    public void test_OpponentPermanentEnteredThisTurn_NotCounted() {
        // {2}, {T}: Draw a card for each nontoken permanent you control that entered this turn.
        addCard(Zone.BATTLEFIELD, playerA, "Spock, Voice of Reason");
        addCard(Zone.BATTLEFIELD, playerA, "Island", 2); // for Spock's ability
        //
        addCard(Zone.HAND, playerB, "Grizzly Bears"); // {1}{G} opponent's nontoken permanent entered this turn
        addCard(Zone.BATTLEFIELD, playerB, "Forest", 2); // for Grizzly Bears

        castSpell(2, PhaseStep.PRECOMBAT_MAIN, playerB, "Grizzly Bears", true);

        activateAbility(2, PhaseStep.BEGIN_COMBAT, playerA, "{2}, {T}");

        setStrictChooseMode(true);
        setStopAt(2, PhaseStep.END_TURN);
        execute();

        assertPermanentCount(playerB, "Grizzly Bears", 1);
        assertHandCount(playerA, 0); // opponent's permanent must not be counted
    }

    @Test
    public void test_BlinkedPermanent_CountedAsEnteredThisTurn() {
        // {2}, {T}: Draw a card for each nontoken permanent you control that entered this turn.
        addCard(Zone.BATTLEFIELD, playerA, "Spock, Voice of Reason");
        addCard(Zone.BATTLEFIELD, playerA, "Island", 2); // for Spock's ability
        //
        addCard(Zone.BATTLEFIELD, playerA, "Grizzly Bears"); // entered on turn 1
        // Exile target creature you control, then return that card to the battlefield under your control.
        addCard(Zone.HAND, playerA, "Cloudshift"); // {W}
        addCard(Zone.BATTLEFIELD, playerA, "Plains", 1); // for Cloudshift

        castSpell(3, PhaseStep.PRECOMBAT_MAIN, playerA, "Cloudshift", "Grizzly Bears");
        waitStackResolved(3, PhaseStep.PRECOMBAT_MAIN);

        activateAbility(3, PhaseStep.PRECOMBAT_MAIN, playerA, "{2}, {T}");

        setStrictChooseMode(true);
        setStopAt(3, PhaseStep.END_TURN);
        execute();

        assertPermanentCount(playerA, "Grizzly Bears", 1);
        assertHandCount(playerA, 1 + 1); // turn 3 draw step + blinked Grizzly Bears (new object entered this turn)
    }
}
