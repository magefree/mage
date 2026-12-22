package org.mage.test.cards.single.trc;

import mage.constants.PhaseStep;
import mage.constants.Zone;
import mage.counters.CounterType;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestCommanderDuelBase;

/**
 * @author PedroSeraggi
 */
public class JaniceRandEssentialAideTest extends CardTestCommanderDuelBase {

    private static final String janice = "Janice Rand, Essential Aide";
    private static final String isamaru = "Isamaru, Hound of Konda";

    private void prepare() {
        removeAllCardsFromLibrary(playerA);
        skipInitShuffling();
        addCard(Zone.LIBRARY, playerA, "Swamp", 10);
        addCard(Zone.LIBRARY, playerA, "Memnite", 2);
        addCard(Zone.COMMAND, playerA, isamaru);
        addCard(Zone.BATTLEFIELD, playerA, janice);
        addCard(Zone.BATTLEFIELD, playerA, "Balduvian Bears");
        addCard(Zone.BATTLEFIELD, playerA, "Plains");
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, isamaru);
    }

    @Test
    public void testEnters() {
        prepare();

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertCounterCount(playerA, isamaru, CounterType.P1P1, 1);
        assertPermanentCount(playerA, "Swamp", 1);
        assertTapped("Swamp", true);
        assertHandCount(playerA, 0);
    }

    @Test
    public void testAttacks() {
        prepare();
        attack(3, playerA, isamaru);
        attack(3, playerA, "Balduvian Bears");

        setStrictChooseMode(true);
        setStopAt(3, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        assertCounterCount(playerA, isamaru, CounterType.P1P1, 2);
        assertCounterCount(playerA, "Balduvian Bears", CounterType.P1P1, 0);
        assertPermanentCount(playerA, "Swamp", 2);
    }
}
