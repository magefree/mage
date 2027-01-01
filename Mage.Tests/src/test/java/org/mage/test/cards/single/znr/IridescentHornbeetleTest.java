package org.mage.test.cards.single.znr;

import mage.constants.PhaseStep;
import mage.constants.Zone;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestPlayerBase;

/**
 * @author JayDi85
 */
public class IridescentHornbeetleTest extends CardTestPlayerBase {

    @Test
    public void test_CreatureEntersWithCounters_CountsForEndStepTokens() {
        // Iridescent Hornbeetle
        // If a creature enters the battlefield under your control with +1/+1 counters on it,
        // Iridescent Hornbeetle's ability counts those counters.
        // (2020-09-25)

        // At the beginning of your end step, create a 1/1 green Insect creature token for each
        // +1/+1 counter you've put on creatures under your control this turn.
        addCard(Zone.BATTLEFIELD, playerA, "Iridescent Hornbeetle");
        // This creature enters with X +1/+1 counters on it.
        addCard(Zone.HAND, playerA, "Endless One"); // {X}
        addCard(Zone.BATTLEFIELD, playerA, "Forest", 3);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Endless One");
        setChoice(playerA, "X=3");

        setStrictChooseMode(true);
        setStopAt(2, PhaseStep.UPKEEP);
        execute();

        assertPermanentCount(playerA, "Endless One", 1);
        assertPermanentCount(playerA, "Insect Token", 3);
    }

    @Test
    public void test_CounterPutOnOpponentsCreature_DoesNotCountForEndStepTokens() {
        // At the beginning of your end step, create a 1/1 green Insect creature token for each
        // +1/+1 counter you've put on creatures under your control this turn.
        addCard(Zone.BATTLEFIELD, playerA, "Iridescent Hornbeetle");
        // Put a +1/+1 counter on each of up to two target creatures.
        addCard(Zone.HAND, playerA, "Travel Preparations"); // {1}{G}
        addCard(Zone.BATTLEFIELD, playerA, "Forest", 2);
        //
        addCard(Zone.BATTLEFIELD, playerB, "Grizzly Bears");

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Travel Preparations", "Grizzly Bears");

        setStrictChooseMode(true);
        setStopAt(2, PhaseStep.UPKEEP);
        execute();

        assertPermanentCount(playerA, "Insect Token", 0);
    }
}
