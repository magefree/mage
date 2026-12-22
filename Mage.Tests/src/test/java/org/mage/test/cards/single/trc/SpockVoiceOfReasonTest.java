package org.mage.test.cards.single.trc;

import mage.constants.PhaseStep;
import mage.constants.Zone;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestPlayerBase;

/**
 * @author PedroSeraggi
 */
public class SpockVoiceOfReasonTest extends CardTestPlayerBase {

    private static final String spock = "Spock, Voice of Reason";

    @Test
    public void testDraw() {
        addCard(Zone.BATTLEFIELD, playerA, spock);
        addCard(Zone.BATTLEFIELD, playerA, "Plains", 5);
        addCard(Zone.HAND, playerA, "Swamp");
        addCard(Zone.HAND, playerA, "Raise the Alarm");
        addCard(Zone.HAND, playerA, "Sol Ring");
        playLand(3, PhaseStep.PRECOMBAT_MAIN, playerA, "Swamp");
        castSpell(3, PhaseStep.PRECOMBAT_MAIN, playerA, "Raise the Alarm", true);
        castSpell(3, PhaseStep.PRECOMBAT_MAIN, playerA, "Sol Ring", true);
        activateAbility(3, PhaseStep.PRECOMBAT_MAIN, playerA, "{2}, {T}");

        setStrictChooseMode(true);
        setStopAt(3, PhaseStep.END_TURN);
        execute();

        assertPermanentCount(playerA, "Soldier Token", 2);
        assertHandCount(playerA, 1 + 2); // draw step, Swamp and Sol Ring, not the tokens
    }
}
