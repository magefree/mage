package org.mage.test.cards.single.mbc;

import mage.constants.PhaseStep;
import mage.constants.Zone;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestPlayerBase;

/**
 * Gustha Ebbasdotter {3}{U}{U}
 * <p>
 * Protection from red
 * Whenever you cast your first spell during each opponent's turn, draw three cards, then put two cards from your hand on top of your library in any order.
 */
public class GusthaEbbasdotterTest extends CardTestPlayerBase {

    private static final String GUSTHA = "Gustha Ebbasdotter";

    @Test
    public void test_FirstSpellOnOpponentsTurn() {
        skipInitShuffling();
        addCard(Zone.LIBRARY, playerA, "Hill Giant", 5); // 3/3
        addCard(Zone.BATTLEFIELD, playerA, GUSTHA);
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 3);
        addCard(Zone.HAND, playerA, "Lightning Bolt", 3); // {R} {this} deals 3 damage to any target
        addCard(Zone.HAND, playerA, "Forest", 2);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Lightning Bolt", playerB);
        castSpell(2, PhaseStep.UPKEEP, playerA, "Lightning Bolt", playerB);
        addTarget(playerA, "Forest");
        addTarget(playerA, "Forest");
        castSpell(2, PhaseStep.PRECOMBAT_MAIN, playerA, "Lightning Bolt", playerB);

        setStrictChooseMode(true);
        setStopAt(2, PhaseStep.BEGIN_COMBAT);
        execute();

        assertLife(playerB, 11);
        assertHandCount(playerA, "Hill Giant", 3);
        assertHandCount(playerA, "Forest", 0);
        assertLibraryCount(playerA, "Forest", 2);
    }
}
