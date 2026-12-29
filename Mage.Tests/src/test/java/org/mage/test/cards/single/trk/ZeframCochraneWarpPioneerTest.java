package org.mage.test.cards.single.trk;

import mage.constants.PhaseStep;
import mage.constants.Zone;
import mage.counters.CounterType;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestPlayerBase;

/**
 * Zefram Cochrane, Warp Pioneer {2}{U}
 * <p>
 * You may look at the top card of your library any time.
 * Once during each of your turns, you may cast an artifact spell from the top of your library.
 * Spacecraft you control enter with two additional charge counters on them.
 */
public class ZeframCochraneWarpPioneerTest extends CardTestPlayerBase {

    @Test
    public void test_CastFromLibrary_OncePerTurn() {
        addCard(Zone.BATTLEFIELD, playerA, "Zefram Cochrane, Warp Pioneer");
        skipInitShuffling();
        addCard(Zone.LIBRARY, playerA, "Ornithopter"); // 0/2 flying
        addCard(Zone.LIBRARY, playerA, "Memnite"); // 1/1

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Memnite");
        checkPlayableAbility("not playable", 1, PhaseStep.POSTCOMBAT_MAIN, playerA, "Cast Ornithopter", false);

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertPermanentCount(playerA, "Memnite", 1);
        assertLibraryCount(playerA, "Ornithopter", 1);
    }

    @Test
    public void test_SpacecraftCounters() {
        addCard(Zone.BATTLEFIELD, playerA, "Zefram Cochrane, Warp Pioneer");
        addCard(Zone.BATTLEFIELD, playerA, "Island", 5);
        addCard(Zone.HAND, playerA, "Borg Scout Sphere"); // {2}{U}

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Borg Scout Sphere");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        assertCounterCount("Borg Scout Sphere", CounterType.CHARGE, 2);
    }
}
