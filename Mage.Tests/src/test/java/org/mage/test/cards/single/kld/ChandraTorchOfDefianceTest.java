package org.mage.test.cards.single.kld;

import mage.constants.PhaseStep;
import mage.constants.Zone;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestPlayerBase;

/**
 * @author JayDi85
 */
public class ChandraTorchOfDefianceTest extends CardTestPlayerBase {

    @Test
    public void test_PlusOneWithEmptyLibrary_StillDealsTwoDamage() {
        // +1: Exile the top card of your library. You may cast that card. If you don't, Chandra
        // deals 2 damage to each opponent.
        addCard(Zone.BATTLEFIELD, playerA, "Chandra, Torch of Defiance");
        removeAllCardsFromLibrary(playerA);

        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "+1: Exile the top card");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        assertLife(playerB, 20 - 2);
    }
}
