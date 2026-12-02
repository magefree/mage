package org.mage.test.cards.single.mbc;

import mage.constants.ManaType;
import mage.constants.PhaseStep;
import mage.constants.Zone;
import mage.counters.CounterType;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestPlayerBase;

/**
 * Rikala, Homarid King
 * {1}{G}{U} Legendary Creature - Lobster Noble 0/4
 * At the beginning of your upkeep, put a tide counter on Rikala, Homarid King. Then if there are four or more
 * tide counters on Rikala, Homarid King, remove them.
 * Creatures you control get +1/+0 for each tide counter on Rikala, Homarid King.
 * Whenever you tap an Island for mana, if there are three or more tide counters on Rikala, Homarid King,
 * add an additional {U}.
 * <p>
 * Scryfall lists no rulings for this card, so the expected behaviour comes from the comprehensive rules.
 * <p>
 * 603.3c
 * The second sentence of the upkeep ability belongs to that ability, it is not a new trigger. The counter is
 * put on first and the check for four or more happens afterwards during the same resolution, so the counters
 * are removed on the fourth upkeep and the cycle starts again.
 * <p>
 * 613.4c
 * The boost is applied in layer 7c from a count of counters, so it is recalculated whenever the number of tide
 * counters changes and it is gone as soon as Rikala leaves the battlefield.
 * <p>
 * 605.1b
 * The last ability triggers off a mana ability, needs no target and could add mana, so it is a triggered mana
 * ability and it resolves without using the stack.
 * <p>
 * 603.4
 * The three counter requirement is an intervening if clause. It is checked when the ability would trigger and
 * again when it resolves.
 *
 * @author DarioBarrabinoDev
 */
public class RikalaHomaridKingTest extends CardTestPlayerBase {

    @Test
    public void test_Upkeep_TideCountersCycle() {
        addCard(Zone.BATTLEFIELD, playerA, "Rikala, Homarid King");

        checkPermanentCounters("first upkeep", 1, PhaseStep.PRECOMBAT_MAIN, playerA, "Rikala, Homarid King", CounterType.TIDE, 1);
        checkPermanentCounters("second upkeep", 3, PhaseStep.PRECOMBAT_MAIN, playerA, "Rikala, Homarid King", CounterType.TIDE, 2);
        checkPermanentCounters("third upkeep", 5, PhaseStep.PRECOMBAT_MAIN, playerA, "Rikala, Homarid King", CounterType.TIDE, 3);
        checkPermanentCounters("fourth upkeep", 7, PhaseStep.PRECOMBAT_MAIN, playerA, "Rikala, Homarid King", CounterType.TIDE, 0);

        setStrictChooseMode(true);
        setStopAt(9, PhaseStep.PRECOMBAT_MAIN);
        execute();

        assertCounterCount(playerA, "Rikala, Homarid King", CounterType.TIDE, 1);
    }

    @Test
    public void test_Boost_ScalesWithTideCounters() {
        addCard(Zone.BATTLEFIELD, playerA, "Rikala, Homarid King");
        addCard(Zone.BATTLEFIELD, playerA, "Grizzly Bears"); // 2/2

        checkPT("one counter", 1, PhaseStep.PRECOMBAT_MAIN, playerA, "Grizzly Bears", 3, 2);
        checkPT("one counter, source", 1, PhaseStep.PRECOMBAT_MAIN, playerA, "Rikala, Homarid King", 1, 4);
        checkPT("three counters", 5, PhaseStep.PRECOMBAT_MAIN, playerA, "Grizzly Bears", 5, 2);
        checkPT("three counters, source", 5, PhaseStep.PRECOMBAT_MAIN, playerA, "Rikala, Homarid King", 3, 4);

        setStrictChooseMode(true);
        setStopAt(7, PhaseStep.PRECOMBAT_MAIN);
        execute();

        assertPowerToughness(playerA, "Grizzly Bears", 2, 2);
        assertPowerToughness(playerA, "Rikala, Homarid King", 0, 4);
    }

    @Test
    public void test_Boost_OnlyCreaturesYouControl() {
        addCard(Zone.BATTLEFIELD, playerA, "Rikala, Homarid King");
        addCard(Zone.BATTLEFIELD, playerB, "Grizzly Bears"); // 2/2

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.PRECOMBAT_MAIN);
        execute();

        assertCounterCount(playerA, "Rikala, Homarid King", CounterType.TIDE, 1);
        assertPowerToughness(playerA, "Rikala, Homarid King", 1, 4);
        assertPowerToughness(playerB, "Grizzly Bears", 2, 2);
    }

    @Test
    public void test_Boost_EndsWhenSourceLeavesBattlefield() {
        addCard(Zone.BATTLEFIELD, playerA, "Rikala, Homarid King");
        addCard(Zone.BATTLEFIELD, playerA, "Grizzly Bears"); // 2/2
        //
        addCard(Zone.BATTLEFIELD, playerB, "Swamp", 2);
        addCard(Zone.HAND, playerB, "Doom Blade"); // {1}{B}, destroy target nonblack creature

        checkPT("boosted", 1, PhaseStep.PRECOMBAT_MAIN, playerA, "Grizzly Bears", 3, 2);

        castSpell(2, PhaseStep.PRECOMBAT_MAIN, playerB, "Doom Blade", "Rikala, Homarid King");

        setStrictChooseMode(true);
        setStopAt(2, PhaseStep.END_TURN);
        execute();

        assertGraveyardCount(playerB, "Doom Blade", 1);
        assertGraveyardCount(playerA, "Rikala, Homarid King", 1);
        assertPowerToughness(playerA, "Grizzly Bears", 2, 2);
    }

    @Test
    public void test_ManaTrigger_TwoCountersAddNothing() {
        addCard(Zone.BATTLEFIELD, playerA, "Rikala, Homarid King");
        addCard(Zone.BATTLEFIELD, playerA, "Island");
        addCard(Zone.BATTLEFIELD, playerA, "Upwelling"); // mana pools don't empty as steps and phases end

        activateManaAbility(3, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Add {U}");

        setStrictChooseMode(true);
        setStopAt(3, PhaseStep.PRECOMBAT_MAIN);
        execute();

        assertCounterCount(playerA, "Rikala, Homarid King", CounterType.TIDE, 2);
        assertManaPool(playerA, ManaType.BLUE, 1);
    }

    @Test
    public void test_ManaTrigger_ThreeCountersAddAdditionalBlue() {
        addCard(Zone.BATTLEFIELD, playerA, "Rikala, Homarid King");
        addCard(Zone.BATTLEFIELD, playerA, "Island");
        addCard(Zone.BATTLEFIELD, playerA, "Upwelling"); // mana pools don't empty as steps and phases end

        activateManaAbility(5, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Add {U}");

        setStrictChooseMode(true);
        setStopAt(5, PhaseStep.PRECOMBAT_MAIN);
        execute();

        assertCounterCount(playerA, "Rikala, Homarid King", CounterType.TIDE, 3);
        assertManaPool(playerA, ManaType.BLUE, 2);
    }

    @Test
    public void test_ManaTrigger_FourCountersAddAdditionalBlue() {
        addCard(Zone.BATTLEFIELD, playerA, "Rikala, Homarid King");
        addCard(Zone.BATTLEFIELD, playerA, "Island");
        addCard(Zone.BATTLEFIELD, playerA, "Upwelling"); // mana pools don't empty as steps and phases end

        // the first upkeep puts one counter on, three more make four until the next upkeep removes them
        addCounters(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Rikala, Homarid King", CounterType.TIDE, 3);
        activateManaAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Add {U}");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.PRECOMBAT_MAIN);
        execute();

        assertCounterCount(playerA, "Rikala, Homarid King", CounterType.TIDE, 4);
        assertManaPool(playerA, ManaType.BLUE, 2);
    }

    @Test
    public void test_ManaTrigger_OnlyIslandsCount() {
        addCard(Zone.BATTLEFIELD, playerA, "Rikala, Homarid King");
        addCard(Zone.BATTLEFIELD, playerA, "Azorius Guildgate"); // a Gate, not an Island, taps for {W} or {U}
        addCard(Zone.BATTLEFIELD, playerA, "Upwelling"); // mana pools don't empty as steps and phases end

        activateManaAbility(5, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Add {U}");

        setStrictChooseMode(true);
        setStopAt(5, PhaseStep.PRECOMBAT_MAIN);
        execute();

        assertCounterCount(playerA, "Rikala, Homarid King", CounterType.TIDE, 3);
        assertManaPool(playerA, ManaType.BLUE, 1);
    }

    @Test
    public void test_ManaTrigger_OnlyYourIslandsCount() {
        addCard(Zone.BATTLEFIELD, playerA, "Rikala, Homarid King");
        addCard(Zone.BATTLEFIELD, playerA, "Upwelling"); // mana pools don't empty as steps and phases end
        //
        addCard(Zone.BATTLEFIELD, playerB, "Island");

        activateManaAbility(6, PhaseStep.PRECOMBAT_MAIN, playerB, "{T}: Add {U}");

        setStrictChooseMode(true);
        setStopAt(6, PhaseStep.PRECOMBAT_MAIN);
        execute();

        assertCounterCount(playerA, "Rikala, Homarid King", CounterType.TIDE, 3);
        assertManaPool(playerB, ManaType.BLUE, 1);
        assertManaPool(playerA, ManaType.BLUE, 0);
    }
}
