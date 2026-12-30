package org.mage.test.cards.single.trk;

import mage.constants.PhaseStep;
import mage.constants.Zone;
import org.junit.Assert;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestPlayerBase;

/**
 * @author BrandonPurvis
 */
public class MaroonedTest extends CardTestPlayerBase {

    @Test
    public void test_EntersTrigger_Pay_Taps() {
        // When this Aura enters, you may pay {3}. If you do, tap enchanted permanent.
        addCard(Zone.HAND, playerA, "Marooned"); // {U}
        addCard(Zone.BATTLEFIELD, playerA, "Island", 4);
        addCard(Zone.BATTLEFIELD, playerB, "Grizzly Bears");

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Marooned", "Grizzly Bears");
        setChoice(playerA, true); // pay

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertPermanentCount(playerA, "Marooned", 1);
        assertTapped("Grizzly Bears", true);
        assertTappedCount("Island", true, 4);
    }

    @Test
    public void test_EntersTrigger_Decline_DoesNotTap() {
        // When this Aura enters, you may pay {3}. If you do, tap enchanted permanent.
        addCard(Zone.HAND, playerA, "Marooned"); // {U}
        addCard(Zone.BATTLEFIELD, playerA, "Island", 4);
        addCard(Zone.BATTLEFIELD, playerB, "Grizzly Bears");

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Marooned", "Grizzly Bears");
        setChoice(playerA, false); // do not pay

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertPermanentCount(playerA, "Marooned", 1);
        assertTapped("Grizzly Bears", false);
    }

    @Test
    public void test_EntersTrigger_CantPay_DoesNotTap() {
        // When this Aura enters, you may pay {3}. If you do, tap enchanted permanent.
        addCard(Zone.HAND, playerA, "Marooned"); // {U}
        addCard(Zone.BATTLEFIELD, playerA, "Island", 3); // {U} for the Aura, not enough left for {3}
        addCard(Zone.BATTLEFIELD, playerB, "Grizzly Bears");

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Marooned", "Grizzly Bears");
        setChoice(playerA, true); // try to pay

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertPermanentCount(playerA, "Marooned", 1);
        assertTapped("Grizzly Bears", false);
    }

    @Test
    public void test_DoesNotUntap_Creature() {
        // When this Aura enters, you may pay {3}. If you do, tap enchanted permanent.
        // Enchanted permanent doesn't untap during its controller's untap step and can't be beamed up.
        addCard(Zone.HAND, playerA, "Marooned"); // {U}
        addCard(Zone.BATTLEFIELD, playerA, "Island", 4);
        addCard(Zone.BATTLEFIELD, playerB, "Grizzly Bears");
        addCard(Zone.BATTLEFIELD, playerB, "Silvercoat Lion", 1, true);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Marooned", "Grizzly Bears");
        setChoice(playerA, true); // pay

        setStrictChooseMode(true);
        setStopAt(2, PhaseStep.PRECOMBAT_MAIN);
        execute();

        assertTapped("Grizzly Bears", true);
        assertTapped("Silvercoat Lion", false);
    }

    @Test
    public void test_DoesNotUntap_Artifact() {
        // Enchant artifact or creature
        // When this Aura enters, you may pay {3}. If you do, tap enchanted permanent.
        // Enchanted permanent doesn't untap during its controller's untap step and can't be beamed up.
        addCard(Zone.HAND, playerA, "Marooned"); // {U}
        addCard(Zone.HAND, playerA, "Darksteel Relic"); // {0}
        addCard(Zone.BATTLEFIELD, playerA, "Island", 4);

        // lands can't be enchanted
        checkPlayableAbility("only lands", 1, PhaseStep.PRECOMBAT_MAIN, playerA, "Cast Marooned", false);
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Darksteel Relic");
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);
        checkPlayableAbility("artifact", 1, PhaseStep.PRECOMBAT_MAIN, playerA, "Cast Marooned", true);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Marooned", "Darksteel Relic");
        setChoice(playerA, true); // pay

        setStrictChooseMode(true);
        setStopAt(3, PhaseStep.PRECOMBAT_MAIN);
        execute();

        assertTapped("Darksteel Relic", true);
        assertTappedCount("Island", false, 4);
    }

    @Test
    public void test_MaroonedLeaves_UntapsDuringNextUntapStep() {
        // When this Aura enters, you may pay {3}. If you do, tap enchanted permanent.
        // Enchanted permanent doesn't untap during its controller's untap step and can't be beamed up.
        addCard(Zone.HAND, playerA, "Marooned"); // {U}
        addCard(Zone.BATTLEFIELD, playerA, "Island", 4);
        addCard(Zone.BATTLEFIELD, playerB, "Grizzly Bears");
        // Destroy target enchantment.
        addCard(Zone.HAND, playerB, "Demystify"); // {W}
        addCard(Zone.BATTLEFIELD, playerB, "Plains");

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Marooned", "Grizzly Bears");
        setChoice(playerA, true); // pay

        castSpell(2, PhaseStep.PRECOMBAT_MAIN, playerB, "Demystify", "Marooned");
        checkPermanentTapped("still tapped", 2, PhaseStep.POSTCOMBAT_MAIN, playerB, "Grizzly Bears", true, 1);

        setStrictChooseMode(true);
        setStopAt(4, PhaseStep.PRECOMBAT_MAIN);
        execute();

        assertGraveyardCount(playerA, "Marooned", 1);
        assertTapped("Grizzly Bears", false);
    }

    @Test
    public void test_MaroonedLeavesWithTriggerOnStack_Pay_Taps() {
        // When this Aura enters, you may pay {3}. If you do, tap enchanted permanent.
        // Enchanted permanent doesn't untap during its controller's untap step and can't be beamed up.
        addCard(Zone.HAND, playerA, "Marooned"); // {U}
        addCard(Zone.BATTLEFIELD, playerA, "Island", 4);
        addCard(Zone.BATTLEFIELD, playerB, "Grizzly Bears");
        // Destroy target enchantment.
        addCard(Zone.HAND, playerB, "Demystify"); // {W}
        addCard(Zone.BATTLEFIELD, playerB, "Plains");

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Marooned", "Grizzly Bears");
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN, true); // only the Aura, its trigger stays on the stack
        checkStackSize("enters trigger", 1, PhaseStep.PRECOMBAT_MAIN, playerB, 1);
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerB, "Demystify", "Marooned");
        setChoice(playerA, true); // pay

        checkGraveyardCount("destroyed", 1, PhaseStep.POSTCOMBAT_MAIN, playerA, "Marooned", 1);
        checkPermanentTapped("tapped", 1, PhaseStep.POSTCOMBAT_MAIN, playerB, "Grizzly Bears", true, 1);

        setStrictChooseMode(true);
        setStopAt(2, PhaseStep.PRECOMBAT_MAIN);
        execute();

        assertTapped("Grizzly Bears", false);
    }

    @Test
    public void test_BeamMeUp_OnlyMaroonedCreature_CantCast() {
        // Enchanted permanent doesn't untap during its controller's untap step and can't be beamed up.
        addCard(Zone.HAND, playerA, "Marooned"); // {U}
        addCard(Zone.BATTLEFIELD, playerA, "Island");
        addCard(Zone.BATTLEFIELD, playerA, "Hill Giant");
        // Return target creature an opponent controls to its owner's hand.
        // Beam me up {3}{U}
        addCard(Zone.GRAVEYARD, playerB, "Energize");
        addCard(Zone.BATTLEFIELD, playerB, "Island", 4);
        addCard(Zone.BATTLEFIELD, playerB, "Grizzly Bears");

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Marooned", "Grizzly Bears");
        setChoice(playerA, false); // do not pay

        checkPlayableAbility("only a marooned creature", 2, PhaseStep.PRECOMBAT_MAIN, playerB, "Beam me up", false);

        setStrictChooseMode(true);
        setStopAt(2, PhaseStep.BEGIN_COMBAT);
        execute();

        assertPermanentCount(playerA, "Marooned", 1);
    }

    @Test
    public void test_BeamMeUp_OwnMarooned_CantCast() {
        // Enchanted permanent doesn't untap during its controller's untap step and can't be beamed up.
        addCard(Zone.HAND, playerA, "Marooned"); // {U}
        // Return target creature an opponent controls to its owner's hand.
        // Beam me up {3}{U}
        addCard(Zone.GRAVEYARD, playerA, "Energize");
        addCard(Zone.BATTLEFIELD, playerA, "Island", 5);
        addCard(Zone.BATTLEFIELD, playerA, "Grizzly Bears");
        addCard(Zone.BATTLEFIELD, playerB, "Hill Giant");

        checkPlayableAbility("before", 1, PhaseStep.PRECOMBAT_MAIN, playerA, "Beam me up", true);
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Marooned", "Grizzly Bears");
        setChoice(playerA, false); // do not pay
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);
        checkPlayableAbility("after", 1, PhaseStep.PRECOMBAT_MAIN, playerA, "Beam me up", false);

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertPermanentCount(playerA, "Marooned", 1);
    }

    @Test
    public void test_BeamMeUp_OtherCreature_CanBeReturned() {
        // Enchanted permanent doesn't untap during its controller's untap step and can't be beamed up.
        addCard(Zone.HAND, playerA, "Marooned"); // {U}
        addCard(Zone.BATTLEFIELD, playerA, "Island");
        addCard(Zone.BATTLEFIELD, playerA, "Hill Giant");
        // Return target creature an opponent controls to its owner's hand.
        // Beam me up {3}{U}
        addCard(Zone.GRAVEYARD, playerB, "Energize");
        addCard(Zone.BATTLEFIELD, playerB, "Island", 4);
        addCard(Zone.BATTLEFIELD, playerB, "Grizzly Bears");
        addCard(Zone.BATTLEFIELD, playerB, "Silvercoat Lion");

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Marooned", "Grizzly Bears");
        setChoice(playerA, false); // do not pay

        activateAbility(2, PhaseStep.PRECOMBAT_MAIN, playerB, "Beam me up");
        addTarget(playerB, "Hill Giant");
        setChoice(playerB, "Silvercoat Lion");

        setStrictChooseMode(true);
        setStopAt(2, PhaseStep.BEGIN_COMBAT);
        execute();

        assertPermanentCount(playerB, "Grizzly Bears", 1);
        assertHandCount(playerB, "Silvercoat Lion", 1);
        assertHandCount(playerA, "Hill Giant", 1);
        assertExileCount(playerB, "Energize", 1);
    }

    @Test
    public void test_BeamMeUp_MaroonedCreature_CantBeReturned() {
        // Enchanted permanent doesn't untap during its controller's untap step and can't be beamed up.
        addCard(Zone.HAND, playerA, "Marooned"); // {U}
        addCard(Zone.BATTLEFIELD, playerA, "Island");
        addCard(Zone.BATTLEFIELD, playerA, "Hill Giant");
        // Return target creature an opponent controls to its owner's hand.
        // Beam me up {3}{U}
        addCard(Zone.GRAVEYARD, playerB, "Energize");
        addCard(Zone.BATTLEFIELD, playerB, "Island", 4);
        addCard(Zone.BATTLEFIELD, playerB, "Grizzly Bears");
        addCard(Zone.BATTLEFIELD, playerB, "Silvercoat Lion");

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Marooned", "Grizzly Bears");
        setChoice(playerA, false); // do not pay

        activateAbility(2, PhaseStep.PRECOMBAT_MAIN, playerB, "Beam me up");
        addTarget(playerB, "Hill Giant");
        setChoice(playerB, "Grizzly Bears"); // to return (try to choose a wrong creature, so game must not allow to choose it)

        setStrictChooseMode(true);
        setStopAt(2, PhaseStep.BEGIN_COMBAT);
        // TODO: test framework must have tools to check targeting (as workaround try to check it by look at test command error)
        String foundError = "";
        try {
            execute();
        } catch (AssertionError e) {
            foundError = e.getMessage();
        }
        Assert.assertTrue("Grizzly Bears can't be returned, but catch another error:\n" + foundError,
                foundError.contains("Grizzly Bears\nTarget: selected 0, more possible 1"));
    }

    @Test
    public void test_BeamMeUp_MaroonedLeaves_CanBeReturned() {
        // Enchanted permanent doesn't untap during its controller's untap step and can't be beamed up.
        addCard(Zone.HAND, playerA, "Marooned"); // {U}
        addCard(Zone.BATTLEFIELD, playerA, "Island");
        addCard(Zone.BATTLEFIELD, playerA, "Hill Giant");
        // Return target creature an opponent controls to its owner's hand.
        // Beam me up {3}{U}
        addCard(Zone.GRAVEYARD, playerB, "Energize");
        addCard(Zone.BATTLEFIELD, playerB, "Island", 4);
        addCard(Zone.BATTLEFIELD, playerB, "Grizzly Bears");
        // Destroy target enchantment.
        addCard(Zone.HAND, playerB, "Demystify"); // {W}
        addCard(Zone.BATTLEFIELD, playerB, "Plains");

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Marooned", "Grizzly Bears");
        setChoice(playerA, false); // do not pay

        checkPlayableAbility("marooned", 2, PhaseStep.PRECOMBAT_MAIN, playerB, "Beam me up", false);
        castSpell(2, PhaseStep.PRECOMBAT_MAIN, playerB, "Demystify", "Marooned");
        waitStackResolved(2, PhaseStep.PRECOMBAT_MAIN);
        activateAbility(2, PhaseStep.PRECOMBAT_MAIN, playerB, "Beam me up");
        addTarget(playerB, "Hill Giant");
        setChoice(playerB, "Grizzly Bears");

        setStrictChooseMode(true);
        setStopAt(2, PhaseStep.BEGIN_COMBAT);
        execute();

        assertHandCount(playerB, "Grizzly Bears", 1);
        assertHandCount(playerA, "Hill Giant", 1);
        assertExileCount(playerB, "Energize", 1);
    }

    @Test
    public void test_BeamMeUp_MaroonedCreature_CanBeTargeted() {
        // Enchanted permanent doesn't untap during its controller's untap step and can't be beamed up.
        addCard(Zone.HAND, playerA, "Marooned"); // {U}
        // Return target creature an opponent controls to its owner's hand.
        // Beam me up {3}{U}
        addCard(Zone.GRAVEYARD, playerA, "Energize");
        addCard(Zone.BATTLEFIELD, playerA, "Island", 5);
        addCard(Zone.BATTLEFIELD, playerA, "Silvercoat Lion");
        addCard(Zone.BATTLEFIELD, playerB, "Grizzly Bears");

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Marooned", "Grizzly Bears");
        setChoice(playerA, false); // do not pay
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);
        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Beam me up");
        addTarget(playerA, "Grizzly Bears");
        setChoice(playerA, "Silvercoat Lion");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertHandCount(playerA, "Silvercoat Lion", 1);
        assertHandCount(playerB, "Grizzly Bears", 1);
        assertGraveyardCount(playerA, "Marooned", 1);
    }

    @Test
    public void test_ReturnEffect_StillReturns() {
        // Enchanted permanent doesn't untap during its controller's untap step and can't be beamed up.
        addCard(Zone.HAND, playerA, "Marooned"); // {U}
        // Return target creature to its owner's hand.
        addCard(Zone.HAND, playerA, "Unsummon"); // {U}
        addCard(Zone.BATTLEFIELD, playerA, "Island", 2);
        addCard(Zone.BATTLEFIELD, playerB, "Grizzly Bears");

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Marooned", "Grizzly Bears");
        setChoice(playerA, false); // do not pay
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Unsummon", "Grizzly Bears");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertHandCount(playerB, "Grizzly Bears", 1);
        assertGraveyardCount(playerA, "Marooned", 1);
    }

    @Test
    public void test_OtherReturnCost_CanBeReturned() {
        // Enchanted permanent doesn't untap during its controller's untap step and can't be beamed up.
        addCard(Zone.HAND, playerA, "Marooned"); // {U}
        addCard(Zone.BATTLEFIELD, playerA, "Island");
        addCard(Zone.BATTLEFIELD, playerB, "Island", 2);
        addCard(Zone.BATTLEFIELD, playerB, "Grizzly Bears");
        // Kicker - Return a creature you control to its owner's hand.
        // If Arctic Merfolk was kicked, it enters with a +1/+1 counter on it.
        addCard(Zone.HAND, playerB, "Arctic Merfolk"); // {1}{U}

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Marooned", "Grizzly Bears");
        setChoice(playerA, false); // do not pay

        castSpell(2, PhaseStep.PRECOMBAT_MAIN, playerB, "Arctic Merfolk");
        setChoice(playerB, true); // use kicker
        setChoice(playerB, "Grizzly Bears");

        setStrictChooseMode(true);
        setStopAt(2, PhaseStep.BEGIN_COMBAT);
        execute();

        assertHandCount(playerB, "Grizzly Bears", 1);
        assertGraveyardCount(playerA, "Marooned", 1);
        assertPowerToughness(playerB, "Arctic Merfolk", 2, 2);
    }
}
