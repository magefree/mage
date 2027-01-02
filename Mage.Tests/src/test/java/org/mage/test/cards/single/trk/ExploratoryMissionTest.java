package org.mage.test.cards.single.trk;

import mage.constants.PhaseStep;
import mage.constants.Zone;
import mage.counters.CounterType;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestPlayerBase;

/**
 * Exploratory Mission {2}{R}{R}
 * <p>
 * Landfall — Whenever a land you control enters, put a quest counter on this enchantment. Then exile cards from the top of your library until you exile a nonland card. You may play that card this turn. If this enchantment has five or more quest counters on it, add {R}{R}.
 */
public class ExploratoryMissionTest extends CardTestPlayerBase {

    @Test
    public void test_ExileAndPlay() {
        addCard(Zone.BATTLEFIELD, playerA, "Exploratory Mission");
        addCard(Zone.HAND, playerA, "Mountain");
        skipInitShuffling();
        addCard(Zone.LIBRARY, playerA, "Grizzly Bears"); // 2/2
        addCard(Zone.LIBRARY, playerA, "Memnite"); // 1/1
        addCard(Zone.LIBRARY, playerA, "Swamp");

        playLand(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Mountain");
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Memnite");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        assertCounterCount("Exploratory Mission", CounterType.QUEST, 1);
        assertExileCount(playerA, "Swamp", 1);
        assertPermanentCount(playerA, "Memnite", 1);
        assertLibraryCount(playerA, "Grizzly Bears", 1);
    }

    @Test
    public void test_UntilEndOfTurn() {
        addCard(Zone.BATTLEFIELD, playerA, "Exploratory Mission");
        addCard(Zone.HAND, playerA, "Mountain");
        skipInitShuffling();
        addCard(Zone.LIBRARY, playerA, "Memnite"); // 1/1

        playLand(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Mountain");
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);
        checkManaPool("mana pool", 1, PhaseStep.PRECOMBAT_MAIN, playerA, "R", 0);
        checkPlayableAbility("playable", 1, PhaseStep.POSTCOMBAT_MAIN, playerA, "Cast Memnite", true);
        checkPlayableAbility("not playable", 3, PhaseStep.PRECOMBAT_MAIN, playerA, "Cast Memnite", false);

        setStrictChooseMode(true);
        setStopAt(3, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        assertCounterCount("Exploratory Mission", CounterType.QUEST, 1);
    }

    @Test
    public void test_FiveCounters_AddMana() {
        addCard(Zone.BATTLEFIELD, playerA, "Exploratory Mission");
        addCard(Zone.HAND, playerA, "Mountain");
        addCounters(1, PhaseStep.UPKEEP, playerA, "Exploratory Mission", CounterType.QUEST, 4);

        playLand(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Mountain");
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);
        checkManaPool("mana pool", 1, PhaseStep.PRECOMBAT_MAIN, playerA, "R", 2);

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        assertCounterCount("Exploratory Mission", CounterType.QUEST, 5);
    }
}
