package org.mage.test.cards.single.stx;

import mage.constants.PhaseStep;
import mage.constants.Zone;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestPlayerBase;

public class ElementalExpressionistTest extends CardTestPlayerBase {

    /**
     * Elemental Expressionist {U/R}{U/R}{U/R}{U/R}
     * Creature — Orc Wizard 4/4
     * Magecraft — Whenever you cast or copy an instant or sorcery spell, choose target creature you control.
     * Until end of turn, it gains "If this creature would leave the battlefield, exile it instead of putting it
     * anywhere else" and "When this creature is put into exile, create a 4/4 blue and red Elemental creature token."
     */
    private static final String expressionist = "Elemental Expressionist";

    // The granted trigger compared the event's permanent with an LKI copy by reference, so it never fired.
    @Test
    public void test_ExiledCreatureCreatesToken() {
        addCard(Zone.BATTLEFIELD, playerA, expressionist);
        addCard(Zone.BATTLEFIELD, playerA, "Grizzly Bears");
        addCard(Zone.BATTLEFIELD, playerA, "Mountain");
        addCard(Zone.HAND, playerA, "Lightning Bolt");

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Lightning Bolt", "Grizzly Bears");
        addTarget(playerA, "Grizzly Bears");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertExileCount(playerA, "Grizzly Bears", 1);
        assertPermanentCount(playerA, "Elemental Token", 1);
    }
}
