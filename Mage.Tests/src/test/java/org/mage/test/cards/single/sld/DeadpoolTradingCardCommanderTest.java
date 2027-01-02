package org.mage.test.cards.single.sld;

import mage.constants.PhaseStep;
import mage.constants.Zone;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestCommanderDuelBase;

/**
 * Deadpool, Trading Card {2}{B}{R} 5/3 as a commander
 */
public class DeadpoolTradingCardCommanderTest extends CardTestCommanderDuelBase {

    private static final String DEADPOOL = "Deadpool, Trading Card";

    @Test
    public void test_Recast() {
        addCard(Zone.COMMAND, playerA, DEADPOOL);
        addCard(Zone.HAND, playerA, "Lightning Bolt");
        addCard(Zone.BATTLEFIELD, playerA, "Swamp", 6);
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 7);
        addCard(Zone.BATTLEFIELD, playerB, "Prodigal Sorcerer"); // {T}: {this} deals 1 damage to any target
        addCard(Zone.BATTLEFIELD, playerB, "Mulldrifter"); // when enters, draw two cards

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, DEADPOOL);
        setChoice(playerA, true); // exchange
        setChoice(playerA, "Prodigal Sorcerer");
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Lightning Bolt", DEADPOOL);
        setChoice(playerA, true); // move to command zone
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);

        // new object with the printed text, so it can be exchanged again
        castSpell(1, PhaseStep.POSTCOMBAT_MAIN, playerA, DEADPOOL);
        setChoice(playerA, true); // exchange
        setChoice(playerA, "Mulldrifter");

        // both creatures have the upkeep trigger
        setChoice(playerB, "At the beginning of your upkeep");

        setStrictChooseMode(true);
        setStopAt(2, PhaseStep.PRECOMBAT_MAIN);
        execute();

        assertPermanentCount(playerA, DEADPOOL, 1);
        assertHandCount(playerA, 2);
        assertLife(playerA, 40);
        assertLife(playerB, 40 - 3 - 3);
    }
}
