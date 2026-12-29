package org.mage.test.cards.single.trk;

import mage.constants.PhaseStep;
import mage.constants.Zone;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestPlayerBase;

/**
 * Kai Winn, Faithless Leader {1}{B}
 * <p>
 * As Kai Winn enters, choose a nonland card name.
 * Whenever an opponent casts a spell with the chosen name or activates an ability of a source with the chosen name, that player loses 3 life.
 */
public class KaiWinnFaithlessLeaderTest extends CardTestPlayerBase {

    @Test
    public void test_SpellAndManaAbility() {
        addCard(Zone.HAND, playerA, "Kai Winn, Faithless Leader");
        addCard(Zone.BATTLEFIELD, playerA, "Swamp", 2);
        addCard(Zone.HAND, playerB, "Sol Ring"); // {1} {T}: Add {C}{C}
        addCard(Zone.BATTLEFIELD, playerB, "Island");

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Kai Winn, Faithless Leader");
        setChoice(playerA, "Sol Ring");
        castSpell(2, PhaseStep.PRECOMBAT_MAIN, playerB, "Sol Ring");
        waitStackResolved(2, PhaseStep.PRECOMBAT_MAIN);
        activateManaAbility(2, PhaseStep.PRECOMBAT_MAIN, playerB, "{T}: Add {C}{C}");

        setStrictChooseMode(true);
        setStopAt(2, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        assertLife(playerB, 14);
    }

    @Test
    public void test_Controller_NoTrigger() {
        addCard(Zone.HAND, playerA, "Kai Winn, Faithless Leader");
        addCard(Zone.HAND, playerA, "Sol Ring"); // {1} {T}: Add {C}{C}
        addCard(Zone.BATTLEFIELD, playerA, "Swamp", 3);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Kai Winn, Faithless Leader");
        setChoice(playerA, "Sol Ring");
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Sol Ring");
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);
        activateManaAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Add {C}{C}");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        assertLife(playerA, 20);
        assertLife(playerB, 20);
    }

    @Test
    public void test_AbilityWithSacrifice() {
        addCard(Zone.HAND, playerA, "Kai Winn, Faithless Leader");
        addCard(Zone.BATTLEFIELD, playerA, "Swamp", 2);
        addCard(Zone.BATTLEFIELD, playerB, "Wayfarer's Bauble");
        addCard(Zone.BATTLEFIELD, playerB, "Island", 2);
        addCard(Zone.LIBRARY, playerB, "Island");

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Kai Winn, Faithless Leader");
        setChoice(playerA, "Wayfarer's Bauble");
        activateAbility(2, PhaseStep.PRECOMBAT_MAIN, playerB, "{2}, {T}, Sacrifice");

        addTarget(playerB, "Island");

        setStrictChooseMode(true);
        setStopAt(2, PhaseStep.BEGIN_COMBAT);
        execute();

        assertGraveyardCount(playerB, "Wayfarer's Bauble", 1);
        assertLife(playerB, 17);
        assertLife(playerA, 20);
    }

    @Test
    public void test_Cycling() {
        addCard(Zone.HAND, playerA, "Kai Winn, Faithless Leader");
        addCard(Zone.BATTLEFIELD, playerA, "Swamp", 2);
        addCard(Zone.HAND, playerB, "Akroma's Vengeance"); // {4}{W}{W} Destroy all artifacts, creatures, and enchantments. Cycling {3}
        addCard(Zone.BATTLEFIELD, playerB, "Island", 3);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Kai Winn, Faithless Leader");
        setChoice(playerA, "Akroma's Vengeance");
        activateAbility(2, PhaseStep.PRECOMBAT_MAIN, playerB, "Cycling");

        setStrictChooseMode(true);
        setStopAt(2, PhaseStep.BEGIN_COMBAT);
        execute();

        assertLife(playerB, 17);
    }

    @Test
    public void test_SplitCard() {
        addCard(Zone.HAND, playerA, "Kai Winn, Faithless Leader");
        addCard(Zone.BATTLEFIELD, playerA, "Swamp", 2);
        addCard(Zone.HAND, playerB, "Fire // Ice"); // {1}{R} // {1}{U} Fire deals 2 damage divided as you choose among one or two targets
        addCard(Zone.BATTLEFIELD, playerB, "Island", 2);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Kai Winn, Faithless Leader");
        setChoice(playerA, "Ice");
        castSpell(2, PhaseStep.PRECOMBAT_MAIN, playerB, "Ice", "Kai Winn, Faithless Leader");

        setStrictChooseMode(true);
        setStopAt(2, PhaseStep.BEGIN_COMBAT);
        execute();

        assertTapped("Kai Winn, Faithless Leader", true);
        assertLife(playerB, 17);
    }

    @Test
    public void test_TriggeredAbility_NoTrigger() {
        addCard(Zone.HAND, playerA, "Kai Winn, Faithless Leader");
        addCard(Zone.BATTLEFIELD, playerA, "Swamp", 2);
        addCard(Zone.BATTLEFIELD, playerB, "Howling Mine");
        addCard(Zone.BATTLEFIELD, playerB, "Soul Warden"); // 1/1, Whenever another creature enters, you gain 1 life
        addCard(Zone.HAND, playerB, "Memnite"); // {0} 1/1

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Kai Winn, Faithless Leader");
        setChoice(playerA, "Soul Warden");
        castSpell(2, PhaseStep.PRECOMBAT_MAIN, playerB, "Memnite");

        setStrictChooseMode(true);
        setStopAt(2, PhaseStep.BEGIN_COMBAT);
        execute();

        assertLife(playerB, 22);
    }
}
