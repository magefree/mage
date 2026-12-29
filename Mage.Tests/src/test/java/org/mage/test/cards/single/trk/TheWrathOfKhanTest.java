package org.mage.test.cards.single.trk;

import mage.constants.PhaseStep;
import mage.constants.Zone;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestPlayerBase;

/**
 * The Wrath of Khan {2}{R}
 * <p>
 * (As this Saga enters and after your draw step, add a lore counter. Sacrifice after III.)
 * I — This Saga deals 4 damage to target creature an opponent controls. At the beginning of the next combat this turn, gain control of that creature until end of turn. Untap it. It gains haste until end of turn.
 * II — You may exile a card from your hand. If you do, draw a card.
 * III — Each opponent sacrifices a nontoken permanent of their choice.
 */
public class TheWrathOfKhanTest extends CardTestPlayerBase {

    @Test
    public void test_GainControl() {
        addCard(Zone.HAND, playerA, "The Wrath of Khan");
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 3);
        addCard(Zone.BATTLEFIELD, playerB, "Colossal Dreadmaw"); // 6/6 trample

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "The Wrath of Khan");
        addTarget(playerA, "Colossal Dreadmaw");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        assertPermanentCount(playerA, "Colossal Dreadmaw", 1);
    }

    @Test
    public void test_EndOfTurn() {
        addCard(Zone.HAND, playerA, "The Wrath of Khan");
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 3);
        addCard(Zone.BATTLEFIELD, playerB, "Colossal Dreadmaw"); // 6/6 trample

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "The Wrath of Khan");
        checkPermanentCount("permanents", 1, PhaseStep.POSTCOMBAT_MAIN,
                playerA, "Colossal Dreadmaw", 1);

        addTarget(playerA, "Colossal Dreadmaw");

        setStrictChooseMode(true);
        setStopAt(2, PhaseStep.UPKEEP);
        execute();

        assertPermanentCount(playerB, "Colossal Dreadmaw", 1);
    }

    @Test
    public void test_SecondAndThirdChapters() {
        setStrictChooseMode(true);
        addCard(Zone.HAND, playerA, "The Wrath of Khan");
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 3);
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "The Wrath of Khan");

        addCard(Zone.BATTLEFIELD, playerB, "Colossal Dreadmaw"); // 6/6 trample
        addCard(Zone.BATTLEFIELD, playerB, "Island");
        addCard(Zone.HAND, playerA, "Shock"); // {R} {this} deals 2 damage to any target
        addTarget(playerA, "Colossal Dreadmaw");
        setChoice(playerA, true);
        setChoice(playerA, "Shock");
        setChoice(playerB, "Island");

        setStopAt(5, PhaseStep.BEGIN_COMBAT);
        execute();

        assertExileCount(playerA, "Shock", 1);
        assertHandCount(playerA, 3);
        assertGraveyardCount(playerB, "Island", 1);
        assertPermanentCount(playerB, "Colossal Dreadmaw", 1);
        assertGraveyardCount(playerA, "The Wrath of Khan", 1);
    }

    @Test
    public void test_ThirdChapter_OnlyTokens() {
        addCard(Zone.HAND, playerA, "Hunted Phantasm"); // {1}{U}{U} 4/6
        addCard(Zone.HAND, playerA, "The Wrath of Khan");
        addCard(Zone.BATTLEFIELD, playerA, "Volcanic Island", 6);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Hunted Phantasm");
        castSpell(1, PhaseStep.POSTCOMBAT_MAIN, playerA, "The Wrath of Khan");
        addTarget(playerA, playerB); // Hunted Phantasm
        addTarget(playerA, "Goblin Token");
        setChoice(playerA, false);

        setStrictChooseMode(true);
        setStopAt(5, PhaseStep.BEGIN_COMBAT);
        execute();

        assertPermanentCount(playerB, "Goblin Token", 4);
        assertGraveyardCount(playerA, "The Wrath of Khan", 1);
    }
}
