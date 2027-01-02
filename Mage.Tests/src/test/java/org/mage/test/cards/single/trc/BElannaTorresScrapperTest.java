package org.mage.test.cards.single.trc;

import mage.constants.PhaseStep;
import mage.constants.Zone;
import mage.counters.CounterType;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestPlayerBase;

/**
 * B'Elanna Torres, Scrapper {1}{U}{R}
 * <p>
 * Vigilance, trample
 * {2}, {T}: Surveil 2, then you may reveal the top card of your library. If an artifact card is revealed this way, draw a card. If you don't draw a card this way, put two +1/+1 counters on B'Elanna Torres.
 */
public class BElannaTorresScrapperTest extends CardTestPlayerBase {

    @Test
    public void test_RevealArtifact() {
        setStrictChooseMode(true);
        addCard(Zone.BATTLEFIELD, playerA, "B'Elanna Torres, Scrapper");
        addCard(Zone.BATTLEFIELD, playerA, "Island", 2);
        removeAllCardsFromLibrary(playerA);
        skipInitShuffling();
        addCard(Zone.LIBRARY, playerA, "Memnite"); // 1/1
        addCard(Zone.LIBRARY, playerA, "Mountain");
        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{2}, {T}: Surveil");
        addTarget(playerA, "Mountain");
        setChoice(playerA, true);

        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertHandCount(playerA, "Memnite", 1);
        assertCounterCount("B'Elanna Torres, Scrapper", CounterType.P1P1, 0);
    }

    @Test
    public void test_NoReveal() {
        setStrictChooseMode(true);
        addCard(Zone.BATTLEFIELD, playerA, "B'Elanna Torres, Scrapper");
        addCard(Zone.BATTLEFIELD, playerA, "Island", 2);
        removeAllCardsFromLibrary(playerA);
        skipInitShuffling();
        addCard(Zone.LIBRARY, playerA, "Memnite"); // 1/1
        addCard(Zone.LIBRARY, playerA, "Mountain");
        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{2}, {T}: Surveil");
        addTarget(playerA, "Mountain");
        setChoice(playerA, false);

        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertHandCount(playerA, 0);
        assertCounterCount("B'Elanna Torres, Scrapper", CounterType.P1P1, 2);
    }

    @Test
    public void test_DoubleFacedCard() {
        addCard(Zone.BATTLEFIELD, playerA, "B'Elanna Torres, Scrapper");
        addCard(Zone.BATTLEFIELD, playerA, "Island", 2);
        skipInitShuffling();
        addCard(Zone.LIBRARY, playerA, "Reidane, God of the Worthy");
        addCard(Zone.LIBRARY, playerA, "Mountain");

        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{2}, {T}: Surveil");
        addTarget(playerA, "Mountain");
        setChoice(playerA, true);

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertCounterCount("B'Elanna Torres, Scrapper", CounterType.P1P1, 2);
        assertHandCount(playerA, 0);
    }
}
