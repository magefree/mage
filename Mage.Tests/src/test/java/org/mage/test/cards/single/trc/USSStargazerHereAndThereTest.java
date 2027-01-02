package org.mage.test.cards.single.trc;

import mage.constants.CardType;
import mage.constants.PhaseStep;
import mage.constants.Zone;
import mage.counters.CounterType;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestPlayerBase;

/**
 * U.S.S. Stargazer, Here and There {3}
 * <p>
 * Station (Tap another creature you control: Put charge counters equal to its power on this Spacecraft. Station only as a sorcery. It's an artifact creature at 6+.)
 * 6+ | Flying
 * Picard Maneuver — Whenever U.S.S. Stargazer attacks, create a tapped and attacking 4/3 colorless Spacecraft Illusion artifact creature token with flying. Exile that token at end of combat.
 */
public class USSStargazerHereAndThereTest extends CardTestPlayerBase {

    @Test
    public void test_AttackingToken() {
        addCard(Zone.BATTLEFIELD, playerA, "U.S.S. Stargazer, Here and There");
        addCounters(1, PhaseStep.UPKEEP, playerA, "U.S.S. Stargazer, Here and There", CounterType.CHARGE, 6);

        attack(1, playerA, "U.S.S. Stargazer, Here and There");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        assertLife(playerB, 12);
        assertPermanentCount(playerA, "Spacecraft Illusion Token", 0);
    }

    @Test
    public void test_Station_NotEnoughCounters() {
        addCard(Zone.BATTLEFIELD, playerA, "U.S.S. Stargazer, Here and There");
        addCounters(1, PhaseStep.UPKEEP, playerA, "U.S.S. Stargazer, Here and There", CounterType.CHARGE, 5);

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertType("U.S.S. Stargazer, Here and There", CardType.CREATURE, false);
    }
}
