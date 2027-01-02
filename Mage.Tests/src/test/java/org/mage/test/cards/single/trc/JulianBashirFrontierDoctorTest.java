package org.mage.test.cards.single.trc;

import mage.constants.PhaseStep;
import mage.constants.Zone;
import mage.counters.CounterType;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestPlayerBase;

/**
 * Julian Bashir, Frontier Doctor {2}{W}
 * <p>
 * Seek out — Whenever you draw your second card each turn, put a +1/+1 counter on Julian Bashir.
 * Whenever Julian Bashir attacks, return target creature card with mana value X or less from your graveyard to the battlefield, where X is Julian Bashir's power.
 */
public class JulianBashirFrontierDoctorTest extends CardTestPlayerBase {

    @Test
    public void test_CounterAndReturn() {
        addCard(Zone.BATTLEFIELD, playerA, "Julian Bashir, Frontier Doctor");
        addCard(Zone.BATTLEFIELD, playerA, "Island", 3);
        addCard(Zone.HAND, playerA, "Divination"); // {2}{U} Draw two cards
        addCard(Zone.GRAVEYARD, playerA, "Grizzly Bears"); // 2/2

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Divination");
        attack(1, playerA, "Julian Bashir, Frontier Doctor");

        addTarget(playerA, "Grizzly Bears");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        assertCounterCount("Julian Bashir, Frontier Doctor", CounterType.P1P1, 1);
        assertPermanentCount(playerA, "Grizzly Bears", 1);
    }
}
