package org.mage.test.cards.single.trc;

import mage.abilities.keyword.FlyingAbility;
import mage.constants.PhaseStep;
import mage.constants.Zone;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestPlayerBase;

/**
 * U.S.S. Enterprise-C, Time-Tossed {5}
 * <p>
 * When U.S.S. Enterprise-C enters or dies, you may discard your hand. If you do, draw a card for each card discarded this way.
 * Station (Tap another creature you control: Put charge counters equal to its power on this Spacecraft. Station only as a sorcery. It's an artifact creature at 3+.)
 * 3+ | Flying
 */
public class USSEnterpriseCTimeTossedTest extends CardTestPlayerBase {

    @Test
    public void test_Enters_DiscardAndDraw() {
        addCard(Zone.HAND, playerA, "U.S.S. Enterprise-C, Time-Tossed");
        addCard(Zone.HAND, playerA, "Shock"); // {R} {this} deals 2 damage to any target
        addCard(Zone.HAND, playerA, "Forest");
        addCard(Zone.BATTLEFIELD, playerA, "Island", 5);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "U.S.S. Enterprise-C, Time-Tossed");
        setChoice(playerA, true);

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        assertGraveyardCount(playerA, "Shock", 1);
        assertGraveyardCount(playerA, "Forest", 1);
        assertHandCount(playerA, 2);
    }

    @Test
    public void test_Enters_Decline() {
        addCard(Zone.HAND, playerA, "U.S.S. Enterprise-C, Time-Tossed");
        addCard(Zone.HAND, playerA, "Shock"); // {R} {this} deals 2 damage to any target
        addCard(Zone.BATTLEFIELD, playerA, "Island", 5);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "U.S.S. Enterprise-C, Time-Tossed");
        setChoice(playerA, false);

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        assertHandCount(playerA, "Shock", 1);
        assertHandCount(playerA, 1);
    }

    @Test
    public void test_NoncreaturePutIntoGraveyard() {
        addCard(Zone.BATTLEFIELD, playerA, "U.S.S. Enterprise-C, Time-Tossed");
        addCard(Zone.HAND, playerA, "Shock"); // {R} {this} deals 2 damage to any target
        addCard(Zone.HAND, playerA, "Forest");
        addCard(Zone.HAND, playerA, "Island");

        addCard(Zone.HAND, playerB, "Smash to Smithereens"); // {1}{R} Destroy target artifact. {this} deals 3 damage to that artifact's controller
        addCard(Zone.BATTLEFIELD, playerB, "Mountain", 2);

        castSpell(2, PhaseStep.PRECOMBAT_MAIN, playerB, "Smash to Smithereens", "U.S.S. Enterprise-C, Time-Tossed");
        setChoice(playerA, true);

        setStrictChooseMode(true);
        setStopAt(2, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        assertGraveyardCount(playerA, "Shock", 1);
        assertGraveyardCount(playerA, "Forest", 1);
        assertHandCount(playerA, 3);
        assertGraveyardCount(playerA, 4);
    }

    @Test
    public void test_Station() {
        addCard(Zone.BATTLEFIELD, playerA, "U.S.S. Enterprise-C, Time-Tossed");
        addCard(Zone.BATTLEFIELD, playerA, "Hill Giant"); // 3/3

        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Station");
        setChoice(playerA, "Hill Giant");
        attack(1, playerA, "U.S.S. Enterprise-C, Time-Tossed");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        assertLife(playerB, 14);
        assertAbility(playerA, "U.S.S. Enterprise-C, Time-Tossed", FlyingAbility.getInstance(), true);
    }
}
