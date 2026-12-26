package org.mage.test.cards.single.all;

import mage.constants.PhaseStep;
import mage.constants.Zone;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestPlayerBaseWithAIHelps;

/**
 * Taste of Paradise {3}{G}
 * <p>
 * As an additional cost to cast this spell, you may pay {1}{G} any number of times.
 * You gain 3 life plus an additional 3 life for each additional {1}{G} you paid.
 */
public class TasteOfParadiseAITest extends CardTestPlayerBaseWithAIHelps {

    @Test
    public void test_CastByAI() {
        // AI must not pay the repeatable cost in an infinite loop.
        addCard(Zone.BATTLEFIELD, playerA, "Forest", 6);
        addCard(Zone.HAND, playerA, "Taste of Paradise");

        aiPlayPriority(1, PhaseStep.PRECOMBAT_MAIN, playerA);

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertGraveyardCount(playerA, "Taste of Paradise", 1);
        assertLife(playerA, 23);
    }
}
