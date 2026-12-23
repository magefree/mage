package org.mage.test.cards.single.trk;

import mage.constants.PhaseStep;
import mage.constants.Zone;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestPlayerBase;

/**
 * @author PedroSeraggi, JayDi85
 */
public class RulesOfAcquisitionTest extends CardTestPlayerBase {

    @Test
    public void test_FollowThe3rdRule_GainControlAndOpponentDrawsThree() {
        // Choose one --
        // * Follow the 3rd Rule -- Gain control of target nonland permanent an opponent controls. That opponent draws three cards.
        addCard(Zone.HAND, playerA, "Rules of Acquisition"); // {3}{U}{U}
        addCard(Zone.BATTLEFIELD, playerA, "Island", 5); // for Rules of Acquisition
        //
        addCard(Zone.BATTLEFIELD, playerB, "Grizzly Bears"); // 2/2 nonland permanent opponent controls

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Rules of Acquisition");
        setModeChoice(playerA, "1"); // Follow the 3rd Rule
        addTarget(playerA, "Grizzly Bears"); // target opponent's creature

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertPermanentCount(playerA, "Grizzly Bears", 1);
        assertPermanentCount(playerB, "Grizzly Bears", 0);
        assertHandCount(playerB, 3);
        assertHandCount(playerA, 0);
    }

    @Test
    public void test_FollowThe3rdRule_TargetBecomesIllegal_FizzlesNoDraw() {
        // Rules of Acquisition ruling:
        // If the first mode is chosen and the target permanent is an illegal target as Rules of Acquisition tries to
        // resolve, it won't resolve and none of its effects will happen. No player will draw cards.
        // (2026-10-07)

        // Choose one --
        // * Follow the 3rd Rule -- Gain control of target nonland permanent an opponent controls. That opponent draws three cards.
        addCard(Zone.HAND, playerA, "Rules of Acquisition"); // {3}{U}{U}
        addCard(Zone.BATTLEFIELD, playerA, "Island", 5); // for Rules of Acquisition
        //
        addCard(Zone.BATTLEFIELD, playerB, "Grizzly Bears"); // 2/2 target
        // Return target creature to its owner's hand.
        addCard(Zone.HAND, playerB, "Unsummon"); // {U}
        addCard(Zone.BATTLEFIELD, playerB, "Island", 1); // for Unsummon

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Rules of Acquisition");
        setModeChoice(playerA, "1"); // Follow the 3rd Rule
        addTarget(playerA, "Grizzly Bears"); // target opponent's creature
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerB, "Unsummon", "Grizzly Bears");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertPermanentCount(playerA, "Grizzly Bears", 0);
        assertHandCount(playerB, "Grizzly Bears", 1);
        assertHandCount(playerB, 1); // only bounced Grizzly Bears, no cards drawn
        assertHandCount(playerA, 0);
    }

    @Test
    public void test_FollowThe3rdRule_ControlChangesBeforeOpponentDraws_StolenNarsetLimitsDraw() {
        // Choose one --
        // * Follow the 3rd Rule -- Gain control of target nonland permanent an opponent controls. That opponent draws three cards.
        addCard(Zone.HAND, playerA, "Rules of Acquisition"); // {3}{U}{U}
        addCard(Zone.BATTLEFIELD, playerA, "Island", 5); // for Rules of Acquisition
        //
        // Each opponent can't draw more than one card each turn.
        addCard(Zone.BATTLEFIELD, playerB, "Narset, Parter of Veils"); // stolen before opponent draws

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Rules of Acquisition");
        setModeChoice(playerA, "1"); // Follow the 3rd Rule
        addTarget(playerA, "Narset, Parter of Veils");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertPermanentCount(playerA, "Narset, Parter of Veils", 1);
        assertHandCount(playerB, 1); // newly stolen Narset limits opponent to 1 card instead of 3
    }

    @Test
    public void test_FollowThe3rdRule_BlinkedStolenPermanentReturnsToOwner() {
        // Choose one --
        // * Follow the 3rd Rule -- Gain control of target nonland permanent an opponent controls. That opponent draws three cards.
        addCard(Zone.HAND, playerA, "Rules of Acquisition"); // {3}{U}{U}
        addCard(Zone.BATTLEFIELD, playerA, "Island", 5); // for Rules of Acquisition
        //
        addCard(Zone.BATTLEFIELD, playerB, "Grizzly Bears"); // 2/2 owned by playerB
        // Exile target permanent, then return it to the battlefield under its owner's control.
        addCard(Zone.HAND, playerB, "Flicker of Fate"); // {1}{W}
        addCard(Zone.BATTLEFIELD, playerB, "Plains", 2); // for Flicker of Fate

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Rules of Acquisition");
        setModeChoice(playerA, "1"); // Follow the 3rd Rule
        addTarget(playerA, "Grizzly Bears");
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);

        castSpell(1, PhaseStep.POSTCOMBAT_MAIN, playerB, "Flicker of Fate", "Grizzly Bears");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertPermanentCount(playerB, "Grizzly Bears", 1); // new object returned under owner's control
        assertPermanentCount(playerA, "Grizzly Bears", 0);
        assertHandCount(playerB, 3);
    }

    @Test
    public void test_FollowThe98thRule_OpponentGainsControlAndYouDrawThree() {
        // Choose one --
        // * Follow the 98th Rule -- Target opponent gains control of target nonland permanent you control. If they do, you draw three cards.
        addCard(Zone.HAND, playerA, "Rules of Acquisition"); // {3}{U}{U}
        addCard(Zone.BATTLEFIELD, playerA, "Island", 5); // for Rules of Acquisition
        //
        addCard(Zone.BATTLEFIELD, playerA, "Sol Ring"); // nonland permanent you control

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Rules of Acquisition");
        setModeChoice(playerA, "2"); // Follow the 98th Rule
        addTarget(playerA, playerB); // target opponent
        addTarget(playerA, "Sol Ring"); // target nonland permanent you control

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertPermanentCount(playerB, "Sol Ring", 1);
        assertPermanentCount(playerA, "Sol Ring", 0);
        assertHandCount(playerA, 3);
        assertHandCount(playerB, 0);
    }

    @Test
    public void test_FollowThe98thRule_TargetOpponentBecomesIllegal_NoControlChangeNoDraw() {
        // Rules of Acquisition ruling:
        // If the second mode is chosen and one of the targets is an illegal target as Rules of Acquisition tries to
        // resolve, the opponent won't gain control of the permanent. If both targets are illegal, the spell won't
        // resolve and none of its effects will happen. In either case, you won't draw cards.
        // (2026-10-07)

        // Choose one --
        // * Follow the 98th Rule -- Target opponent gains control of target nonland permanent you control. If they do, you draw three cards.
        addCard(Zone.HAND, playerA, "Rules of Acquisition"); // {3}{U}{U}
        addCard(Zone.BATTLEFIELD, playerA, "Island", 5); // for Rules of Acquisition
        //
        addCard(Zone.BATTLEFIELD, playerA, "Sol Ring"); // stays legal target
        // You and permanents you control gain hexproof until end of turn. Amass Zombies 1.
        addCard(Zone.HAND, playerB, "Lazotep Plating"); // {1}{U}
        addCard(Zone.BATTLEFIELD, playerB, "Island", 2); // for Lazotep Plating

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Rules of Acquisition");
        setModeChoice(playerA, "2"); // Follow the 98th Rule
        addTarget(playerA, playerB); // becomes illegal via hexproof
        addTarget(playerA, "Sol Ring");
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerB, "Lazotep Plating");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertPermanentCount(playerA, "Sol Ring", 1); // opponent did not gain control
        assertPermanentCount(playerB, "Sol Ring", 0);
        assertHandCount(playerA, 0); // no cards drawn
    }

    @Test
    public void test_FollowThe98thRule_TargetPermanentBecomesIllegal_NoControlChangeNoDraw() {
        // Rules of Acquisition ruling:
        // If the second mode is chosen and one of the targets is an illegal target as Rules of Acquisition tries to
        // resolve, the opponent won't gain control of the permanent. If both targets are illegal, the spell won't
        // resolve and none of its effects will happen. In either case, you won't draw cards.
        // (2026-10-07)

        // Choose one --
        // * Follow the 98th Rule -- Target opponent gains control of target nonland permanent you control. If they do, you draw three cards.
        addCard(Zone.HAND, playerA, "Rules of Acquisition"); // {3}{U}{U}
        addCard(Zone.BATTLEFIELD, playerA, "Island", 5); // for Rules of Acquisition
        //
        addCard(Zone.BATTLEFIELD, playerA, "Grizzly Bears"); // target permanent
        // Sacrifice Benevolent Bodyguard: Target creature you control gains protection from the color of your choice until end of turn.
        addCard(Zone.BATTLEFIELD, playerA, "Benevolent Bodyguard"); // gives protection from blue without mana conflict

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Rules of Acquisition");
        setModeChoice(playerA, "2"); // Follow the 98th Rule
        addTarget(playerA, playerB); // stays legal target
        addTarget(playerA, "Grizzly Bears"); // becomes illegal via protection from blue
        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Sacrifice", "Grizzly Bears");
        setChoice(playerA, "Blue"); // protection from blue

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertPermanentCount(playerA, "Grizzly Bears", 1); // opponent did not gain control
        assertPermanentCount(playerB, "Grizzly Bears", 0);
        assertHandCount(playerA, 0); // no cards drawn
    }

    @Test
    public void test_FollowThe98thRule_ControlChangePreventedByGuardianBeast_NoDraw() {
        // Choose one --
        // * Follow the 98th Rule -- Target opponent gains control of target nonland permanent you control. If they do, you draw three cards.
        addCard(Zone.HAND, playerA, "Rules of Acquisition"); // {3}{U}{U}
        addCard(Zone.BATTLEFIELD, playerA, "Island", 5); // for Rules of Acquisition
        //
        // As long as Guardian Beast is untapped, noncreature artifacts you control can't be enchanted,
        // they have indestructible, and other players can't gain control of them.
        addCard(Zone.BATTLEFIELD, playerA, "Guardian Beast"); // prevents opponent from gaining control of Sol Ring
        addCard(Zone.BATTLEFIELD, playerA, "Sol Ring"); // noncreature artifact you control

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Rules of Acquisition");
        setModeChoice(playerA, "2"); // Follow the 98th Rule
        addTarget(playerA, playerB); // target opponent
        addTarget(playerA, "Sol Ring"); // legal target, but control change is prevented

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertPermanentCount(playerA, "Sol Ring", 1);
        assertPermanentCount(playerB, "Sol Ring", 0);
        assertHandCount(playerA, 0); // opponent did not gain control, so "If they do" does not draw
    }

    @Test
    public void test_OnlyLandsOnBattlefield_CannotCastEitherMode() {
        // Choose one --
        // * Follow the 3rd Rule -- Gain control of target nonland permanent an opponent controls. That opponent draws three cards.
        // * Follow the 98th Rule -- Target opponent gains control of target nonland permanent you control. If they do, you draw three cards.
        addCard(Zone.HAND, playerA, "Rules of Acquisition"); // {3}{U}{U}
        addCard(Zone.BATTLEFIELD, playerA, "Island", 5); // lands only (no legal nonland target for Mode 2)
        //
        addCard(Zone.BATTLEFIELD, playerB, "Forest", 1); // land only (no legal nonland target for Mode 1)

        checkPlayableAbility("cannot cast with only lands", 1, PhaseStep.PRECOMBAT_MAIN, playerA, "Cast Rules of Acquisition", false);

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertHandCount(playerA, "Rules of Acquisition", 1);
    }

    @Test
    public void test_FollowThe3rdRule_CannotTargetYourOwnPermanent() {
        // Choose one --
        // * Follow the 3rd Rule -- Gain control of target nonland permanent an opponent controls. That opponent draws three cards.
        // * Follow the 98th Rule -- Target opponent gains control of target nonland permanent you control. If they do, you draw three cards.
        addCard(Zone.HAND, playerA, "Rules of Acquisition"); // {3}{U}{U}
        addCard(Zone.BATTLEFIELD, playerA, "Island", 5); // for Rules of Acquisition
        //
        addCard(Zone.BATTLEFIELD, playerA, "Grizzly Bears"); // nonland permanent you control (illegal for Mode 1)
        // You and permanents you control gain hexproof until end of turn. Amass Zombies 1.
        addCard(Zone.HAND, playerB, "Lazotep Plating"); // {1}{U} makes playerB and playerB's permanents untargetable
        addCard(Zone.BATTLEFIELD, playerB, "Island", 2); // for Lazotep Plating

        castSpell(1, PhaseStep.UPKEEP, playerB, "Lazotep Plating");
        checkPlayableAbility("neither mode has legal targets", 1, PhaseStep.PRECOMBAT_MAIN, playerA, "Cast Rules of Acquisition", false);

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertHandCount(playerA, "Rules of Acquisition", 1);
    }
}
