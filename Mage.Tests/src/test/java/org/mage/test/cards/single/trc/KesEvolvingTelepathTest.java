package org.mage.test.cards.single.trc;

import mage.constants.PhaseStep;
import mage.constants.Zone;
import mage.counters.CounterType;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestPlayerBase;

public class KesEvolvingTelepathTest extends CardTestPlayerBase {

    private static final String KES = "Kes, Evolving Telepath";

    private void endStep(int initialTimeCounters, int turn) {
        addCard(Zone.BATTLEFIELD, playerA, KES);
        if (initialTimeCounters > 0) {
            addCounters(1, PhaseStep.UPKEEP, playerA, KES, CounterType.TIME, initialTimeCounters);
        }
        setStrictChooseMode(true);
        setStopAt(turn, PhaseStep.END_TURN);
        execute();
    }

    @Test
    public void countsNewCounterOnlyOnYourEndStep() {
        endStep(0, 2);
        assertCounterCount(playerA, KES, CounterType.TIME, 1);
        assertHandCount(playerA, 1);
    }

    @Test
    public void survivesWithEightTimeCounters() {
        endStep(7, 1);
        assertCounterCount(playerA, KES, CounterType.TIME, 8);
        assertHandCount(playerA, 8);
    }

    @Test
    public void drawsNineAndSacrificesAtNine() {
        endStep(8, 1);
        assertHandCount(playerA, 9);
        assertGraveyardCount(playerA, KES, 1);
    }

    @Test
    public void sacrificesAboveNineToo() {
        endStep(9, 1);
        assertHandCount(playerA, 10);
        assertGraveyardCount(playerA, KES, 1);
    }

    @Test
    public void noDrawWhenCounterIsPrevented() {
        addCard(Zone.BATTLEFIELD, playerB, "Solemnity");
        endStep(0, 1);
        assertPermanentCount(playerA, KES, 1);
        assertCounterCount(playerA, KES, CounterType.TIME, 0);
        assertHandCount(playerA, 0);
    }
}
