package org.mage.test.cards.single.trk;

import mage.constants.PhaseStep;
import mage.constants.Zone;
import mage.counters.CounterType;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestMultiPlayerBaseWithRangeAll;

/**
 * @author BrandonPurvis, JayDi85
 */
public class GulDukatColonialPrefectMultiplayerTest extends CardTestMultiPlayerBaseWithRangeAll {

    /**
     * {@link mage.cards.g.GulDukatColonialPrefect Gul Dukat, Colonial Prefect} {4}{B}{B}{B}
     * Legendary Creature — Cardassian Rogue
     * Menace
     * At the beginning of each end step, each opponent loses life equal to the life that player lost this turn. You gain life equal to the life lost this way. (Damage causes loss of life.)
     * 6/6
     */
    private static final String dukat = "Gul Dukat, Colonial Prefect";

    @Test
    public void test_EachOpponentLosesOwnAmount_GainTotal() {
        // Player order: A -> D -> C -> B
        addCard(Zone.BATTLEFIELD, playerA, dukat);
        //
        addCard(Zone.HAND, playerA, "Lightning Bolt"); // {R}, 3 damage to any target
        addCard(Zone.HAND, playerA, "Shock"); // {R}, 2 damage to any target
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 2);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Lightning Bolt", playerB);
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Shock", playerC);

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.CLEANUP);
        execute();

        assertLife(playerB, 20 - 3 - 3);
        assertLife(playerC, 20 - 2 - 2);
        assertLife(playerD, 20);
        assertLife(playerA, 20 + 3 + 2);
    }

    @Test
    public void test_MultipleOpponents_SingleLifeGainEvent() {
        // Player order: A -> D -> C -> B
        // At the beginning of each end step, each opponent loses life equal to the life that
        // player lost this turn. You gain life equal to the life lost this way.
        addCard(Zone.BATTLEFIELD, playerA, dukat);
        // Whenever you gain life, put a +1/+1 counter on Ajani's Pridemate.
        addCard(Zone.BATTLEFIELD, playerA, "Ajani's Pridemate");
        // Lightning Bolt deals 3 damage to any target.
        addCard(Zone.HAND, playerA, "Lightning Bolt"); // {R}
        // Shock deals 2 damage to any target.
        addCard(Zone.HAND, playerA, "Shock"); // {R}
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 2);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Lightning Bolt", playerB);
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Shock", playerC);

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.CLEANUP);
        execute();

        assertLife(playerB, 20 - 3 - 3);
        assertLife(playerC, 20 - 2 - 2);
        assertLife(playerD, 20);
        assertLife(playerA, 20 + 3 + 2);
        // Combined life gain is a single event -> 1 counter on Ajani's Pridemate (not 2)
        assertCounterCount(playerA, "Ajani's Pridemate", CounterType.P1P1, 1);
    }
}
