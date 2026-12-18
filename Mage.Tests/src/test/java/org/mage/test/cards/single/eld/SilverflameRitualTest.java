package org.mage.test.cards.single.eld;

import mage.abilities.keyword.VigilanceAbility;
import mage.constants.PhaseStep;
import mage.constants.Zone;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestPlayerBase;

public class SilverflameRitualTest extends CardTestPlayerBase {

    // Put a +1/+1 counter on each creature you control.
    // Adamant — If at least three white mana was spent to cast this spell, creatures you control gain vigilance
    // until end of turn.
    private static final String ritual = "Silverflame Ritual"; // {3}{W}

    @Test
    public void testAdamant() {
        addCard(Zone.HAND, playerA, ritual);
        addCard(Zone.BATTLEFIELD, playerA, "Plains", 4);
        addCard(Zone.BATTLEFIELD, playerA, "Grizzly Bears");
        addCard(Zone.BATTLEFIELD, playerB, "Silvercoat Lion");

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, ritual);

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertPowerToughness(playerA, "Grizzly Bears", 3, 3);
        assertAbility(playerA, "Grizzly Bears", VigilanceAbility.getInstance(), true);
        assertAbility(playerB, "Silvercoat Lion", VigilanceAbility.getInstance(), false);
    }
}
