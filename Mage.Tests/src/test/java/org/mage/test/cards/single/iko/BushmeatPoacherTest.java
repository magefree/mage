package org.mage.test.cards.single.iko;

import mage.constants.PhaseStep;
import mage.constants.Zone;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestPlayerBase;

public class BushmeatPoacherTest extends CardTestPlayerBase {

    @Test
    public void testGainsToughnessAndDraws() {
        // {1}, {T}, Sacrifice another creature: You gain life equal to that creature's toughness. Draw a card.
        addCard(Zone.BATTLEFIELD, playerA, "Bushmeat Poacher");
        addCard(Zone.BATTLEFIELD, playerA, "Horned Turtle"); // 1/4
        addCard(Zone.BATTLEFIELD, playerA, "Swamp");

        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{1}, {T}, Sacrifice another creature");
        setChoice(playerA, "Horned Turtle");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertGraveyardCount(playerA, "Horned Turtle", 1);
        assertLife(playerA, 20 + 4);
        assertHandCount(playerA, 1);
    }
}
