package org.mage.test.cards.single.ala;

import mage.constants.PhaseStep;
import mage.constants.Zone;
import org.junit.Assert;
import org.junit.Test;
import org.mage.test.player.TestPlayer;
import org.mage.test.serverside.base.CardTestPlayerBase;

/**
 * @author JayDi85
 */
public class QasaliAmbusherTest extends CardTestPlayerBase {

    @Test
    public void test_AttackingYou_CastFreeWithFlash() {
        // If a creature is attacking you and you control a Forest and a Plains,
        // you may cast this creature without paying its mana cost and as though it had flash.
        addCard(Zone.HAND, playerA, "Qasali Ambusher"); // {1}{G}{W}, 2/3
        addCard(Zone.BATTLEFIELD, playerA, "Forest", 1);
        addCard(Zone.BATTLEFIELD, playerA, "Plains", 1);
        //
        addCard(Zone.BATTLEFIELD, playerB, "Grizzly Bears"); // bear 2/2

        checkPlayableAbility("not castable before combat on opponent turn", 2, PhaseStep.PRECOMBAT_MAIN, playerA, "Cast Qasali Ambusher", false);

        attack(2, playerB, "Grizzly Bears", playerA);
        checkPlayableAbility("castable while creature attacking you", 2, PhaseStep.DECLARE_ATTACKERS, playerA, "Cast Qasali Ambusher", true);
        castSpell(2, PhaseStep.DECLARE_ATTACKERS, playerA, "Qasali Ambusher");
        setChoice(playerA, "Cast without paying its mana cost (source: Qasali Ambusher"); // cast free with flash

        block(2, playerA, "Qasali Ambusher", "Grizzly Bears");

        setStrictChooseMode(true);
        setStopAt(2, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        assertPermanentCount(playerA, "Qasali Ambusher", 1);
        assertGraveyardCount(playerB, "Grizzly Bears", 1);
        assertLife(playerA, 20);
        assertTappedCount("Forest", true, 0);
        assertTappedCount("Plains", true, 0);
    }

    @Test
    public void test_AttackingYou_CannotPayNormalManaCostWithFlash() {
        // If a creature is attacking you and you control a Forest and a Plains,
        // you may cast this creature without paying its mana cost and as though it had flash.
        addCard(Zone.HAND, playerA, "Qasali Ambusher"); // {1}{G}{W}, 2/3
        addCard(Zone.BATTLEFIELD, playerA, "Forest", 2);
        addCard(Zone.BATTLEFIELD, playerA, "Plains", 1);
        //
        addCard(Zone.BATTLEFIELD, playerB, "Grizzly Bears"); // bear 2/2

        attack(2, playerB, "Grizzly Bears", playerA);
        castSpell(2, PhaseStep.DECLARE_ATTACKERS, playerA, "Qasali Ambusher");
        setChoice(playerA, TestPlayer.CHOICE_NORMAL_COST); // normal mana cost must not be available at flash timing

        setStrictChooseMode(true);
        setStopAt(2, PhaseStep.END_COMBAT);
        try {
            execute();
            Assert.fail("Qasali Ambusher must not allow paying its mana cost when cast with flash");
        } catch (Throwable e) {
            if (!e.getMessage().contains("Choice key")) {
                Assert.fail("Expected missing normal-cost choice error, got: " + e.getMessage());
            }
        }
    }

    @Test
    public void test_OwnMainPhase_CastNormally() {
        // If a creature is attacking you and you control a Forest and a Plains,
        // you may cast this creature without paying its mana cost and as though it had flash.
        addCard(Zone.HAND, playerA, "Qasali Ambusher"); // {1}{G}{W}, 2/3
        addCard(Zone.BATTLEFIELD, playerA, "Forest", 2);
        addCard(Zone.BATTLEFIELD, playerA, "Plains", 1);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Qasali Ambusher");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertPermanentCount(playerA, "Qasali Ambusher", 1);
        assertTappedCount("Forest", true, 2);
        assertTappedCount("Plains", true, 1);
    }

    @Test
    public void test_AttackingYou_CastFreeInDeclareBlockersStep() {
        // Qasali Ambusher ruling:
        // If you want to cast Qasali Ambusher by using its second ability, you don't necessarily have to
        // do it during the declare attackers step. You can do it later in combat (including all the way
        // up through the end of combat step) as long as there's still a creature attacking you. Of course,
        // if you cast Qasali Ambusher later than the declare attackers step, it won't be able to block.
        // (2008-10-01)

        // If a creature is attacking you and you control a Forest and a Plains,
        // you may cast this creature without paying its mana cost and as though it had flash.
        addCard(Zone.HAND, playerA, "Qasali Ambusher"); // {1}{G}{W}, 2/3
        addCard(Zone.BATTLEFIELD, playerA, "Forest", 1);
        addCard(Zone.BATTLEFIELD, playerA, "Plains", 1);
        //
        addCard(Zone.BATTLEFIELD, playerB, "Grizzly Bears"); // bear 2/2

        attack(2, playerB, "Grizzly Bears", playerA);

        checkPlayableAbility("still castable in declare blockers step", 2, PhaseStep.DECLARE_BLOCKERS, playerA, "Cast Qasali Ambusher", true);
        castSpell(2, PhaseStep.DECLARE_BLOCKERS, playerA, "Qasali Ambusher");
        setChoice(playerA, "Cast without paying its mana cost (source: Qasali Ambusher"); // cast free in declare blockers step

        setStrictChooseMode(true);
        setStopAt(2, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        assertPermanentCount(playerA, "Qasali Ambusher", 1);
        assertLife(playerA, 20 - 2);
        assertTappedCount("Forest", true, 0);
        assertTappedCount("Plains", true, 0);
    }

    @Test
    public void test_AttackingPlaneswalker_CannotCastFree() {
        // Qasali Ambusher ruling:
        // For you to cast Qasali Ambusher as described in its second ability, a creature has to be
        // attacking *you*. If creatures are attacking only planeswalkers, you won't be able to cast
        // Qasali Ambusher this way.
        // (2008-10-01)

        // If a creature is attacking you and you control a Forest and a Plains,
        // you may cast this creature without paying its mana cost and as though it had flash.
        addCard(Zone.HAND, playerA, "Qasali Ambusher"); // {1}{G}{W}, 2/3
        addCard(Zone.BATTLEFIELD, playerA, "Forest", 1);
        addCard(Zone.BATTLEFIELD, playerA, "Plains", 1);
        //
        addCard(Zone.BATTLEFIELD, playerA, "Jace Beleren"); // planeswalker, loyalty 3
        addCard(Zone.BATTLEFIELD, playerB, "Grizzly Bears"); // bear 2/2

        attack(2, playerB, "Grizzly Bears", "Jace Beleren");
        checkPlayableAbility("not castable when only planeswalker is attacked", 2, PhaseStep.DECLARE_ATTACKERS, playerA, "Cast Qasali Ambusher", false);

        setStrictChooseMode(true);
        setStopAt(2, PhaseStep.END_COMBAT);
        execute();

        assertHandCount(playerA, "Qasali Ambusher", 1);
    }

    @Test
    public void test_SingleLandWithBothTypes_CastFree() {
        // Qasali Ambusher ruling:
        // Qasali Ambusher's second ability is looking for lands with the subtypes Forest and Plains.
        // Those lands don't need to be named Forest and Plains. It's okay if both subtypes are from the
        // same land (such as Savannah or Temple Garden).
        // (2008-10-01)

        // If a creature is attacking you and you control a Forest and a Plains,
        // you may cast this creature without paying its mana cost and as though it had flash.
        addCard(Zone.HAND, playerA, "Qasali Ambusher"); // {1}{G}{W}, 2/3
        addCard(Zone.BATTLEFIELD, playerA, "Savannah"); // Land - Forest Plains
        //
        addCard(Zone.BATTLEFIELD, playerB, "Grizzly Bears"); // bear 2/2

        attack(2, playerB, "Grizzly Bears", playerA);
        castSpell(2, PhaseStep.DECLARE_ATTACKERS, playerA, "Qasali Ambusher");
        setChoice(playerA, "Cast without paying its mana cost (source: Qasali Ambusher"); // cast free via Savannah

        setStrictChooseMode(true);
        setStopAt(2, PhaseStep.END_COMBAT);
        execute();

        assertPermanentCount(playerA, "Qasali Ambusher", 1);
        assertTappedCount("Savannah", true, 0);
    }

    @Test
    public void test_MissingPlains_CannotCastFree() {
        // If a creature is attacking you and you control a Forest and a Plains,
        // you may cast this creature without paying its mana cost and as though it had flash.
        addCard(Zone.HAND, playerA, "Qasali Ambusher"); // {1}{G}{W}, 2/3
        addCard(Zone.BATTLEFIELD, playerA, "Forest", 2); // missing a Plains
        //
        addCard(Zone.BATTLEFIELD, playerB, "Grizzly Bears"); // bear 2/2

        attack(2, playerB, "Grizzly Bears", playerA);
        checkPlayableAbility("not castable without a Plains", 2, PhaseStep.DECLARE_ATTACKERS, playerA, "Cast Qasali Ambusher", false);

        setStrictChooseMode(true);
        setStopAt(2, PhaseStep.END_COMBAT);
        execute();

        assertHandCount(playerA, "Qasali Ambusher", 1);
    }
}
