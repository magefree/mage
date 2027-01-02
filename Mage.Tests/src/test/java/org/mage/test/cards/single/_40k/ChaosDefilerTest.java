package org.mage.test.cards.single._40k;

import mage.constants.PhaseStep;
import mage.constants.Zone;
import org.junit.Assert;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestMultiPlayerBaseWithRangeAll;

/**
 * @author JayDi85
 */
public class ChaosDefilerTest extends CardTestMultiPlayerBaseWithRangeAll {

    @Test
    public void test_Enters_ChoosesOneNonlandPerOpponentAndDestroysOneAtRandom() {
        // Battle Cannon -- When this creature enters or dies, for each opponent, choose a nonland permanent
        // that player controls. Destroy one of them chosen at random.
        addCard(Zone.HAND, playerA, "Chaos Defiler"); // {3}{B}{R}, 5/4
        addCard(Zone.BATTLEFIELD, playerA, "Swamp", 1);
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 4);
        //
        addCard(Zone.BATTLEFIELD, playerB, "Grizzly Bears"); // 2/2, chosen
        addCard(Zone.BATTLEFIELD, playerB, "Ornithopter"); // 0/2, not chosen
        addCard(Zone.BATTLEFIELD, playerC, "Centaur Courser"); // 3/3, chosen
        addCard(Zone.BATTLEFIELD, playerC, "Memnite"); // 1/1, not chosen
        addCard(Zone.BATTLEFIELD, playerD, "Hill Giant"); // 3/3, chosen
        addCard(Zone.BATTLEFIELD, playerD, "Shield Sphere"); // 0/6, not chosen

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Chaos Defiler");
        setChoice(playerA, "Grizzly Bears"); // choose nonland permanent controlled by playerB
        setChoice(playerA, "Hill Giant"); // choose nonland permanent controlled by playerD
        setChoice(playerA, "Centaur Courser"); // choose nonland permanent controlled by playerC

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertPermanentCount(playerA, "Chaos Defiler", 1);
        assertPermanentCount(playerB, "Ornithopter", 1);
        assertPermanentCount(playerC, "Memnite", 1);
        assertPermanentCount(playerD, "Shield Sphere", 1);
        int destroyed = playerB.getGraveyard().size() + playerC.getGraveyard().size() + playerD.getGraveyard().size();
        Assert.assertEquals("exactly one chosen opponent permanent must be destroyed", 1, destroyed);
    }

    @Test
    public void test_OpponentsControlOnlyLands_NothingDestroyed() {
        // Battle Cannon -- When this creature enters or dies, for each opponent, choose a nonland permanent
        // that player controls. Destroy one of them chosen at random.
        addCard(Zone.HAND, playerA, "Chaos Defiler"); // {3}{B}{R}, 5/4
        addCard(Zone.BATTLEFIELD, playerA, "Swamp", 1);
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 4);
        //
        addCard(Zone.BATTLEFIELD, playerB, "Forest");
        addCard(Zone.BATTLEFIELD, playerC, "Island");
        addCard(Zone.BATTLEFIELD, playerD, "Plains");

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Chaos Defiler");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertPermanentCount(playerA, "Chaos Defiler", 1);
        assertPermanentCount(playerB, "Forest", 1);
        assertPermanentCount(playerC, "Island", 1);
        assertPermanentCount(playerD, "Plains", 1);
    }
}
