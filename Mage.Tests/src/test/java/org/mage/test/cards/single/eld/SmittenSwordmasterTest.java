package org.mage.test.cards.single.eld;

import mage.constants.PhaseStep;
import mage.constants.Zone;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestPlayerBase;

public class SmittenSwordmasterTest extends CardTestPlayerBase {

    // Curry Favor {B}: You gain X life and each opponent loses X life, where X is the number of Knights you control.
    private static final String swordmaster = "Smitten Swordmaster";

    @Test
    public void testCurryFavorCountsYourKnights() {
        addCard(Zone.HAND, playerA, swordmaster);
        addCard(Zone.BATTLEFIELD, playerA, "Swamp", 1);
        addCard(Zone.BATTLEFIELD, playerA, swordmaster, 2);
        addCard(Zone.BATTLEFIELD, playerB, swordmaster); // an opponent's Knight doesn't count

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Curry Favor");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertLife(playerA, 20 + 2);
        assertLife(playerB, 20 - 2);
    }
}
