package org.mage.test.cards.single.trc;

import mage.constants.PhaseStep;
import mage.constants.Zone;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestPlayerBase;

/**
 * Alexander, Ship's Fool {3}{R}{W}
 * <p>
 * Vigilance, haste
 * {T}: Each player reveals the top card of their library, then draws a card. Alexander deals X damage to a random opponent, where X is the greatest mana value among cards revealed this way.
 */
public class AlexanderShipsFoolTest extends CardTestPlayerBase {

    @Test
    public void test_Damage() {
        addCard(Zone.BATTLEFIELD, playerA, "Alexander, Ship's Fool");
        skipInitShuffling();
        addCard(Zone.LIBRARY, playerA, "Emrakul, the Aeons Torn"); // 15/15 flying
        addCard(Zone.LIBRARY, playerB, "Forest");

        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Each player reveals");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertLife(playerB, 5);
        assertHandCount(playerA, "Emrakul, the Aeons Torn", 1);
        assertHandCount(playerB, "Forest", 1);
    }
}
