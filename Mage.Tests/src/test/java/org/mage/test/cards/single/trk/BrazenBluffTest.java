package org.mage.test.cards.single.trk;

import mage.constants.PhaseStep;
import mage.constants.Zone;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestPlayerBase;

/**
 * Brazen Bluff {R}{R}
 * <p>
 * Choose target noncreature spell an opponent controls. That player may exile it. If they don't, you may cast a noncreature spell from your hand without paying its mana cost.
 */
public class BrazenBluffTest extends CardTestPlayerBase {

    @Test
    public void test_OpponentExilesSpell() {
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 2);
        addCard(Zone.BATTLEFIELD, playerB, "Mountain");
        addCard(Zone.HAND, playerB, "Shock"); // {R} {this} deals 2 damage to any target
        addCard(Zone.HAND, playerA, "Brazen Bluff");

        castSpell(2, PhaseStep.PRECOMBAT_MAIN, playerB, "Shock", playerA);
        castSpell(2, PhaseStep.PRECOMBAT_MAIN, playerA, "Brazen Bluff", "Shock");
        setChoice(playerB, true);

        setStrictChooseMode(true);
        setStopAt(2, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        assertExileCount(playerB, "Shock", 1);
        assertLife(playerA, 20);
    }

    @Test
    public void test_OpponentDeclines_CastFromHand() {
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 2);
        addCard(Zone.BATTLEFIELD, playerB, "Mountain");
        addCard(Zone.HAND, playerB, "Shock"); // {R} {this} deals 2 damage to any target
        addCard(Zone.HAND, playerA, "Brazen Bluff");
        addCard(Zone.HAND, playerA, "Lava Axe"); // {4}{R} {this} deals 5 damage to target player or planeswalker

        castSpell(2, PhaseStep.PRECOMBAT_MAIN, playerB, "Shock", playerA);
        castSpell(2, PhaseStep.PRECOMBAT_MAIN, playerA, "Brazen Bluff", "Shock");
        setChoice(playerB, false);
        setChoice(playerA, true);
        addTarget(playerA, playerB);

        setStrictChooseMode(true);
        setStopAt(2, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        assertGraveyardCount(playerA, "Lava Axe", 1);
        assertLife(playerA, 18);
        assertLife(playerB, 15);
    }

    @Test
    public void test_AdventureSpell() {
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 2);
        addCard(Zone.BATTLEFIELD, playerB, "Mountain");
        addCard(Zone.HAND, playerB, "Shock"); // {R} {this} deals 2 damage to any target
        addCard(Zone.HAND, playerA, "Brazen Bluff");
        addCard(Zone.HAND, playerA, "Bonecrusher Giant");

        castSpell(2, PhaseStep.PRECOMBAT_MAIN, playerB, "Shock", playerA);
        castSpell(2, PhaseStep.PRECOMBAT_MAIN, playerA, "Brazen Bluff", "Shock");
        setChoice(playerB, false);
        setChoice(playerA, true);
        addTarget(playerA, playerB);

        setStrictChooseMode(true);
        setStopAt(2, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        assertLife(playerB, 18);
        assertPermanentCount(playerA, "Bonecrusher Giant", 0);
    }
}
