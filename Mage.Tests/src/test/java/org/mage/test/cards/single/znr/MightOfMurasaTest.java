package org.mage.test.cards.single.znr;

import mage.constants.PhaseStep;
import mage.constants.Zone;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestPlayerBase;

public class MightOfMurasaTest extends CardTestPlayerBase {

    // Per the ruling, a copy of a kicked spell is also kicked.
    @Test
    public void testCopyOfKickedSpellIsKicked() {
        // Kicker {2}{G}
        // Target creature gets +3/+3 until end of turn. If this spell was kicked, that creature gets +5/+5 until end of turn instead.
        addCard(Zone.HAND, playerA, "Might of Murasa"); // {1}{G}
        addCard(Zone.HAND, playerA, "Twincast"); // {U}{U}: copy target instant or sorcery spell
        addCard(Zone.BATTLEFIELD, playerA, "Tropical Island", 7);
        addCard(Zone.BATTLEFIELD, playerA, "Grizzly Bears");

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Might of Murasa", "Grizzly Bears");
        setChoice(playerA, true); // use kicker
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Twincast", "Might of Murasa", "Might of Murasa");
        setChoice(playerA, false); // keep the copy's target

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertPowerToughness(playerA, "Grizzly Bears", 2 + 5 + 5, 2 + 5 + 5);
    }
}
