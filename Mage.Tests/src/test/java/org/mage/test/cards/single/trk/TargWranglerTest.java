package org.mage.test.cards.single.trk;

import mage.constants.PhaseStep;
import mage.constants.Zone;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestPlayerBase;

/**
 * @author PedroSeraggi, JayDi85
 */
public class TargWranglerTest extends CardTestPlayerBase {

    @Test
    public void test_AttackedThisTurn_SacrificeNonlandPermanent() {
        // At the beginning of your end step, if this creature attacked this turn, sacrifice a nonland permanent.
        addCard(Zone.BATTLEFIELD, playerA, "Targ Wrangler"); // 5/3 menace
        //
        addCard(Zone.BATTLEFIELD, playerA, "Swamp"); // land (cannot be sacrificed)
        addCard(Zone.BATTLEFIELD, playerA, "Sol Ring"); // nonland permanent

        attack(1, playerA, "Targ Wrangler", playerB);
        setChoice(playerA, "Sol Ring"); // sacrifice Sol Ring at end step

        setStrictChooseMode(true);
        setStopAt(2, PhaseStep.UPKEEP);
        execute();

        assertLife(playerB, 20 - 5);
        assertPermanentCount(playerA, "Targ Wrangler", 1);
        assertPermanentCount(playerA, "Swamp", 1);
        assertGraveyardCount(playerA, "Sol Ring", 1);
    }

    @Test
    public void test_AttackedThisTurn_OnlyLandRemains_CannotSacrificeLand() {
        // At the beginning of your end step, if this creature attacked this turn, sacrifice a nonland permanent.
        addCard(Zone.BATTLEFIELD, playerA, "Targ Wrangler"); // 5/3 menace
        //
        addCard(Zone.BATTLEFIELD, playerA, "Swamp"); // only permanent left after Targ Wrangler dies (land cannot be sacrificed)
        // Destroy target creature.
        addCard(Zone.HAND, playerB, "Murder"); // {1}{B}{B}
        addCard(Zone.BATTLEFIELD, playerB, "Swamp", 3); // for Murder

        attack(1, playerA, "Targ Wrangler", playerB);

        // Destroy Targ Wrangler in response to its end step trigger so only Swamp remains
        castSpell(1, PhaseStep.END_TURN, playerB, "Murder", "Targ Wrangler");

        setStrictChooseMode(true);
        setStopAt(2, PhaseStep.UPKEEP);
        execute();

        assertLife(playerB, 20 - 5);
        assertGraveyardCount(playerA, "Targ Wrangler", 1);
        assertPermanentCount(playerA, "Swamp", 1);
    }

    @Test
    public void test_DidNotAttack_AnotherCreatureAttacked_NoTrigger() {
        // At the beginning of your end step, if this creature attacked this turn, sacrifice a nonland permanent.
        addCard(Zone.BATTLEFIELD, playerA, "Targ Wrangler"); // 5/3 menace (does not attack)
        //
        addCard(Zone.BATTLEFIELD, playerA, "Grizzly Bears"); // 2/2 (attacks instead)
        addCard(Zone.BATTLEFIELD, playerA, "Sol Ring");

        attack(1, playerA, "Grizzly Bears", playerB);

        setStrictChooseMode(true);
        setStopAt(2, PhaseStep.UPKEEP);
        execute();

        assertLife(playerB, 20 - 2);
        assertPermanentCount(playerA, "Targ Wrangler", 1);
        assertPermanentCount(playerA, "Grizzly Bears", 1);
        assertPermanentCount(playerA, "Sol Ring", 1);
    }

    @Test
    public void test_AttackedThenBlinked_NewObjectDidNotAttack_NoTrigger() {
        // At the beginning of your end step, if this creature attacked this turn, sacrifice a nonland permanent.
        addCard(Zone.BATTLEFIELD, playerA, "Targ Wrangler"); // 5/3 menace
        //
        addCard(Zone.BATTLEFIELD, playerA, "Sol Ring");
        // Exile target creature you control, then return that card to the battlefield under your control.
        addCard(Zone.HAND, playerA, "Cloudshift"); // {W}
        addCard(Zone.BATTLEFIELD, playerA, "Plains", 1); // for Cloudshift

        attack(1, playerA, "Targ Wrangler", playerB);

        castSpell(1, PhaseStep.POSTCOMBAT_MAIN, playerA, "Cloudshift", "Targ Wrangler");

        setStrictChooseMode(true);
        setStopAt(2, PhaseStep.UPKEEP);
        execute();

        assertLife(playerB, 20 - 5);
        assertPermanentCount(playerA, "Targ Wrangler", 1);
        assertPermanentCount(playerA, "Sol Ring", 1);
    }
}
