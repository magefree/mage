package org.mage.test.cards.abilities.keywords;

import mage.constants.PhaseStep;
import mage.constants.Zone;
import mage.counters.CounterType;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestPlayerBase;

/**
 * Tests for Paradigm (Secrets of Strixhaven).
 *
 * @author arcanite24
 */
public class ParadigmTest extends CardTestPlayerBase {

    @Test
    public void testParadigmExilesAndCastsCopyEachFirstMain() {
        addCard(Zone.BATTLEFIELD, playerA, "Forest", 5);
        addCard(Zone.BATTLEFIELD, playerA, "Grizzly Bears", 1);
        addCard(Zone.HAND, playerA, "Germination Practicum", 1);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Germination Practicum");

        // Turn 3: first main phase trigger casts a copy from exile without paying its mana cost
        setChoice(playerA, true);

        // Turn 5: trigger fires again in the next first main phase
        setChoice(playerA, true);

        setStrictChooseMode(true);
        setStopAt(5, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        // Exiled card remains in exile
        assertExileCount(playerA, "Germination Practicum", 1);
        assertGraveyardCount(playerA, "Germination Practicum", 0);
        // Resolved once on turn 1, copied on turn 3, copied on turn 5 -> 6 +1/+1 counters
        assertCounterCount(playerA, "Grizzly Bears", CounterType.P1P1, 6);
    }

    @Test
    public void testParadigmCounteredDoesNotExileOrTrigger() {
        addCard(Zone.BATTLEFIELD, playerA, "Forest", 5);
        addCard(Zone.BATTLEFIELD, playerA, "Grizzly Bears", 1);
        addCard(Zone.HAND, playerA, "Germination Practicum", 1);
        addCard(Zone.BATTLEFIELD, playerB, "Island", 2);
        addCard(Zone.HAND, playerB, "Counterspell", 1);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Germination Practicum");
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerB, "Counterspell", "Germination Practicum");

        setStrictChooseMode(true);
        setStopAt(3, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        assertGraveyardCount(playerA, "Germination Practicum", 1);
        assertExileCount(playerA, "Germination Practicum", 0);
        assertCounterCount(playerA, "Grizzly Bears", CounterType.P1P1, 0);
    }

    @Test
    public void testParadigmSecondCopyOnlyTriggersOncePerName() {
        addCard(Zone.BATTLEFIELD, playerA, "Forest", 10);
        addCard(Zone.BATTLEFIELD, playerA, "Grizzly Bears", 1);
        addCard(Zone.HAND, playerA, "Germination Practicum", 2);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Germination Practicum");
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Germination Practicum");

        // Turn 3: only one delayed trigger should fire for Germination Practicum
        setChoice(playerA, true);

        setStrictChooseMode(true);
        setStopAt(3, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        assertExileCount(playerA, "Germination Practicum", 2);
        assertGraveyardCount(playerA, "Germination Practicum", 0);
        // 2 casts on turn 1 (4 counters) + 1 copy on turn 3 (2 counters) = 6 counters
        assertCounterCount(playerA, "Grizzly Bears", CounterType.P1P1, 6);
    }
}
