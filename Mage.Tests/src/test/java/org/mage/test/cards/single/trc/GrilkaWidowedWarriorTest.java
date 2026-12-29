package org.mage.test.cards.single.trc;

import mage.abilities.keyword.TrampleAbility;
import mage.constants.PhaseStep;
import mage.constants.Zone;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestPlayerBase;

/**
 * Grilka, Widowed Warrior {5}{R}
 * <p>
 * When Grilka enters, gain control of target creature an opponent controls until end of turn. Untap it. Until end of turn, it gains trample, haste, and "Whenever this creature deals combat damage to a player, create that many tapped Treasure tokens."
 */
public class GrilkaWidowedWarriorTest extends CardTestPlayerBase {

    @Test
    public void test_StolenCreature_Treasures() {
        addCard(Zone.HAND, playerA, "Grilka, Widowed Warrior");
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 6);
        addCard(Zone.BATTLEFIELD, playerB, "Hill Giant"); // 3/3

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Grilka, Widowed Warrior");
        attack(1, playerA, "Hill Giant");

        addTarget(playerA, "Hill Giant");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        assertLife(playerB, 17);
        assertPermanentCount(playerA, "Treasure Token", 3);
        assertTappedCount("Treasure Token", true, 3);
    }

    @Test
    public void test_EndOfTurn() {
        addCard(Zone.HAND, playerA, "Grilka, Widowed Warrior");
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 6);
        addCard(Zone.BATTLEFIELD, playerB, "Hill Giant", 1, true); // 3/3

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Grilka, Widowed Warrior");
        addTarget(playerA, "Hill Giant");

        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);
        checkAbility("ability", 1, PhaseStep.BEGIN_COMBAT, playerA, "Hill Giant", TrampleAbility.class, true);

        checkPermanentTapped("tapped", 1, PhaseStep.BEGIN_COMBAT, playerA, "Hill Giant", false, 1);

        setStrictChooseMode(true);
        setStopAt(2, PhaseStep.UPKEEP);
        execute();

        assertPermanentCount(playerB, "Hill Giant", 1);
        assertAbility(playerB, "Hill Giant", TrampleAbility.getInstance(), false);
    }
}
