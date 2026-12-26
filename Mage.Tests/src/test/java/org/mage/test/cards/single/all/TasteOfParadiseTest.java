package org.mage.test.cards.single.all;

import mage.constants.PhaseStep;
import mage.constants.Zone;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestPlayerBase;

/**
 * Taste of Paradise {3}{G}
 * <p>
 * As an additional cost to cast this spell, you may pay {1}{G} any number of times.
 * You gain 3 life plus an additional 3 life for each additional {1}{G} you paid.
 */
public class TasteOfParadiseTest extends CardTestPlayerBase {

    @Test
    public void test_PayAdditionalCostTwice() {
        // 3 life plus 3 life for each additional {1}{G}.
        addCard(Zone.BATTLEFIELD, playerA, "Forest", 8);
        addCard(Zone.HAND, playerA, "Taste of Paradise");

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Taste of Paradise");
        setChoice(playerA, "Yes");
        setChoice(playerA, "Yes");
        setChoice(playerA, "No");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertLife(playerA, 29);
    }

    @Test
    public void test_DeclineAdditionalCost() {
        addCard(Zone.BATTLEFIELD, playerA, "Forest", 6);
        addCard(Zone.HAND, playerA, "Taste of Paradise");

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Taste of Paradise");
        setChoice(playerA, "No");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertLife(playerA, 23);
    }

    @Test
    public void test_AdditionalCostUsesMana() {
        // {3}{G} + {1}{G} = 6 lands.
        addCard(Zone.BATTLEFIELD, playerA, "Forest", 8);
        addCard(Zone.HAND, playerA, "Taste of Paradise");

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Taste of Paradise");
        setChoice(playerA, "Yes");
        setChoice(playerA, "No");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertLife(playerA, 26);
        assertTappedCount("Forest", true, 6);
    }
}
