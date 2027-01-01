package org.mage.test.cards.single.eld;

import mage.constants.PhaseStep;
import mage.constants.Zone;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestPlayerBase;

public class ChulaneTellerOfTalesTest extends CardTestPlayerBase {

    // Whenever you cast a creature spell, draw a card, then you may put a land card from your hand onto the battlefield.
    private static final String chulane = "Chulane, Teller of Tales";

    // The land can be the card just drawn, so the draw must come first.
    @Test
    public void testPutDrawnLand() {
        skipInitShuffling();
        addCard(Zone.BATTLEFIELD, playerA, chulane);
        addCard(Zone.BATTLEFIELD, playerA, "Forest", 2);
        addCard(Zone.HAND, playerA, "Grizzly Bears");
        addCard(Zone.LIBRARY, playerA, "Island");

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Grizzly Bears");
        setChoice(playerA, true);
        setChoice(playerA, "Island");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertPermanentCount(playerA, "Grizzly Bears", 1);
        assertPermanentCount(playerA, "Island", 1);
        assertHandCount(playerA, 0);
    }
}
