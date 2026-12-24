package org.mage.test.cards.single.mbc;

import mage.constants.PhaseStep;
import mage.constants.Zone;
import mage.counters.CounterType;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestPlayerBase;

/**
 * Kuroki, Thief of Talents {4}{B}
 * <p>
 * Menace
 * At the beginning of your end step, target opponent may draw four cards. If they do, look at that player's hand and you may cast a spell from their hand without paying its mana cost. If they don't, put two +1/+1 counters on Kuroki.
 */
public class KurokiThiefOfTalentsTest extends CardTestPlayerBase {

    private static final String KUROKI = "Kuroki, Thief of Talents";

    @Test
    public void test_OpponentDraws_CastFromHand() {
        skipInitShuffling();
        removeAllCardsFromLibrary(playerB);
        addCard(Zone.LIBRARY, playerB, "Forest", 7);
        addCard(Zone.HAND, playerB, "Lightning Bolt"); // {R} {this} deals 3 damage to any target
        addCard(Zone.BATTLEFIELD, playerA, KUROKI);

        addTarget(playerA, playerB);
        setChoice(playerB, true);
        setChoice(playerA, true);
        addTarget(playerA, playerB);

        setStrictChooseMode(true);
        setStopAt(2, PhaseStep.UPKEEP);
        execute();

        assertHandCount(playerB, "Forest", 4);
        assertGraveyardCount(playerB, "Lightning Bolt", 1);
        assertLife(playerB, 17);
        assertCounterCount(playerA, KUROKI, CounterType.P1P1, 0);
    }

    @Test
    public void test_OpponentDeclines_Counters() {
        addCard(Zone.HAND, playerB, "Lightning Bolt"); // {R} {this} deals 3 damage to any target
        addCard(Zone.BATTLEFIELD, playerA, KUROKI);

        addTarget(playerA, playerB);
        setChoice(playerB, false);

        setStrictChooseMode(true);
        setStopAt(2, PhaseStep.UPKEEP);
        execute();

        assertHandCount(playerB, 1);
        assertCounterCount(playerA, KUROKI, CounterType.P1P1, 2);
    }

    @Test
    public void test_CantDraw_Counters() {
        addCard(Zone.BATTLEFIELD, playerA, KUROKI);
        addCard(Zone.BATTLEFIELD, playerB, "Maralen of the Mornsong"); // 2/3

        addTarget(playerA, playerB);

        setStrictChooseMode(true);
        setStopAt(2, PhaseStep.UPKEEP);
        execute();

        assertHandCount(playerB, 0);
        assertCounterCount(playerA, KUROKI, CounterType.P1P1, 2);
    }
}
