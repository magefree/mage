package org.mage.test.cards.single.mbc;

import mage.constants.PhaseStep;
import mage.constants.Zone;
import mage.counters.CounterType;
import mage.filter.Filter;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestPlayerBase;

/**
 * Glava, Five-Advents Mage {5}{G}{G}
 * <p>
 * Whenever you cast a permanent spell with {X} in its mana cost or activate an ability with {X} in its activation cost that isn't a mana ability, you may have the value of X become 5. Do this only once each turn.
 */
public class GlavaFiveAdventsMageTest extends CardTestPlayerBase {

    private static final String GLAVA = "Glava, Five-Advents Mage";

    @Test
    public void test_PermanentSpell_OncePerTurn() {
        addCard(Zone.BATTLEFIELD, playerA, GLAVA);
        addCard(Zone.HAND, playerA, "Endless One", 2); // {X} 0/0, This creature enters with X +1/+1 counters on it
        addCard(Zone.BATTLEFIELD, playerA, "Forest", 2);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Endless One");
        setChoice(playerA, "X=0");
        setChoice(playerA, true);
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);
        checkPermanentCounters("counters", 1, PhaseStep.PRECOMBAT_MAIN, playerA, "Endless One", CounterType.P1P1, 5);
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Endless One");
        setChoice(playerA, "X=2");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertPermanentCount(playerA, "Endless One", 2);
        assertPowerToughness(playerA, "Endless One", 5, 5, Filter.ComparisonScope.Any);
        assertPowerToughness(playerA, "Endless One", 2, 2, Filter.ComparisonScope.Any);
    }

    @Test
    public void test_DeclineDoesNotCount() {
        addCard(Zone.BATTLEFIELD, playerA, GLAVA);
        addCard(Zone.HAND, playerA, "Endless One", 2); // {X} 0/0, This creature enters with X +1/+1 counters on it
        addCard(Zone.BATTLEFIELD, playerA, "Forest", 2);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Endless One");
        setChoice(playerA, "X=1");
        setChoice(playerA, false);
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Endless One");
        setChoice(playerA, "X=1");
        setChoice(playerA, true);

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertPowerToughness(playerA, "Endless One", 1, 1, Filter.ComparisonScope.Any);
        assertPowerToughness(playerA, "Endless One", 5, 5, Filter.ComparisonScope.Any);
    }

    @Test
    public void test_ActivatedAbility() {
        addCard(Zone.BATTLEFIELD, playerA, GLAVA);
        addCard(Zone.BATTLEFIELD, playerA, "Helix Pinnacle");
        addCard(Zone.BATTLEFIELD, playerA, "Forest", 1);

        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{X}:");
        setChoice(playerA, "X=1");
        setChoice(playerA, true);

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertCounterCount(playerA, "Helix Pinnacle", CounterType.TOWER, 5);
    }

    @Test
    public void test_Instant_NoTrigger() {
        addCard(Zone.BATTLEFIELD, playerA, GLAVA);
        addCard(Zone.HAND, playerA, "Blaze"); // {X}{R} {this} deals X damage to any target
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 3);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Blaze", playerB);
        setChoice(playerA, "X=2");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertLife(playerB, 18);
    }
}
