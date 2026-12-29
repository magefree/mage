package org.mage.test.cards.single.trk;

import mage.constants.PhaseStep;
import mage.constants.Zone;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestCommander4Players;

/**
 * The Wrath of Khan {2}{R}
 * <p>
 * (As this Saga enters and after your draw step, add a lore counter. Sacrifice after III.)
 * I — This Saga deals 4 damage to target creature an opponent controls. At the beginning of the next combat this turn, gain control of that creature until end of turn. Untap it. It gains haste until end of turn.
 * II — You may exile a card from your hand. If you do, draw a card.
 * III — Each opponent sacrifices a nontoken permanent of their choice.
 */
public class TheWrathOfKhanMultiplayerTest extends CardTestCommander4Players {

    @Test
    public void test_ThirdChapter_EachOpponent() {
        addCard(Zone.HAND, playerA, "The Wrath of Khan");
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 3);
        addCard(Zone.BATTLEFIELD, playerB, "Colossal Dreadmaw"); // 6/6 trample
        addCard(Zone.BATTLEFIELD, playerC, "Memnite"); // 1/1
        addCard(Zone.BATTLEFIELD, playerD, "Sol Ring"); // {T}: Add {C}{C}
        addCard(Zone.BATTLEFIELD, playerA, "Grizzly Bears"); // 2/2

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "The Wrath of Khan");
        addTarget(playerA, "Colossal Dreadmaw");

        setChoice(playerA, false); // II chapter
        setChoice(playerB, "Colossal Dreadmaw");
        setChoice(playerC, "Memnite");
        setChoice(playerD, "Sol Ring");

        setStrictChooseMode(true);
        setStopAt(9, PhaseStep.BEGIN_COMBAT);
        execute();

        assertGraveyardCount(playerB, "Colossal Dreadmaw", 1);
        assertGraveyardCount(playerC, "Memnite", 1);
        assertGraveyardCount(playerD, "Sol Ring", 1);
        assertPermanentCount(playerA, "Grizzly Bears", 1);
    }
}
