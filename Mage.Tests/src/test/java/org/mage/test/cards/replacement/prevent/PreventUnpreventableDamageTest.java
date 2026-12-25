package org.mage.test.cards.replacement.prevent;

import mage.constants.PhaseStep;
import mage.constants.Zone;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestPlayerBase;

public class PreventUnpreventableDamageTest extends CardTestPlayerBase {

    @Test
    public void testHallowVsUnpreventable() {
        addCard(Zone.BATTLEFIELD, playerA, "Leyline of Punishment");
        addCard(Zone.HAND, playerB, "Hallow");
        addCard(Zone.BATTLEFIELD, playerB, "Plains");
        addCard(Zone.HAND, playerA, "Lightning Bolt");
        addCard(Zone.BATTLEFIELD, playerA, "Mountain");

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Lightning Bolt", playerB);
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerB, "Hallow", "Lightning Bolt", "Lightning Bolt");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertLife(playerB, 17);
    }

    @Test
    public void testInkshieldVsUnpreventable() {
        addCard(Zone.BATTLEFIELD, playerA, "Leyline of Punishment");
        addCard(Zone.HAND, playerB, "Inkshield");
        addCard(Zone.BATTLEFIELD, playerB, "Plains", 3);
        addCard(Zone.BATTLEFIELD, playerB, "Swamp", 2);
        addCard(Zone.BATTLEFIELD, playerA, "Grizzly Bears");

        castSpell(1, PhaseStep.BEGIN_COMBAT, playerB, "Inkshield");
        attack(1, playerA, "Grizzly Bears", playerB);

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertLife(playerB, 18);
        assertPermanentCount(playerB, "Inkling", 0);
    }

    @Test
    public void testSekkiVsUnpreventable() {
        // > Damage that can't be prevented still causes counters to be removed
        // from Sekki and puts creature tokens onto the battlefield.
        // (2005-06-01)
        addCard(Zone.BATTLEFIELD, playerA, "Leyline of Punishment");
        addCard(Zone.BATTLEFIELD, playerB, "Sekki, Seasons' Guide");
        addCard(Zone.HAND, playerA, "Lightning Bolt");
        addCard(Zone.BATTLEFIELD, playerA, "Mountain");

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Lightning Bolt", "Sekki, Seasons' Guide");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertPermanentCount(playerB, "Sekki, Seasons' Guide", 1);
        assertCounterCount(playerB, "Sekki, Seasons' Guide", mage.counters.CounterType.P1P1, 5);
        assertPermanentCount(playerB, "Spirit Token", 3);
    }
}
