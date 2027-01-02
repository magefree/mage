package org.mage.test.cards.single.trc;

import mage.constants.PhaseStep;
import mage.constants.Zone;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestPlayerBase;

/**
 * Lieutenant Nyota Uhura {2}{U}
 * <p>
 * Strange new worlds — {4}, {T}: Target opponent exiles the top X cards of their library, where X is the number of differently named lands you control. You may cast an instant or sorcery spell from among them without paying its mana cost. Then that player puts the rest on the bottom of their library in a random order.
 */
public class LieutenantNyotaUhuraTest extends CardTestPlayerBase {

    @Test
    public void test_NotEnoughMana() {
        addCard(Zone.BATTLEFIELD, playerA, "Lieutenant Nyota Uhura");
        addCard(Zone.BATTLEFIELD, playerA, "Island");

        checkPlayableAbility("playable", 1, PhaseStep.PRECOMBAT_MAIN,
                playerA, "<i>Strange new worlds</i>", false);

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();
    }
}
