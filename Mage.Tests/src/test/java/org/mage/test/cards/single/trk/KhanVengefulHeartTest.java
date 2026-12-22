package org.mage.test.cards.single.trk;

import mage.constants.PhaseStep;
import mage.constants.Zone;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestPlayerBase;

/**
 * @author PedroSeraggi
 */
public class KhanVengefulHeartTest extends CardTestPlayerBase {

    private static final String khan = "Khan, Vengeful Heart";
    private static final String ring = "Sol Ring";

    @Test
    public void testSacrifice() {
        addCard(Zone.BATTLEFIELD, playerA, "Swamp", 4);
        addCard(Zone.BATTLEFIELD, playerA, ring);
        addCard(Zone.HAND, playerA, khan);
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, khan);
        setChoice(playerA, true);
        setChoice(playerA, ring);

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertGraveyardCount(playerA, ring, 1);
        assertHandCount(playerA, 2);
    }

    @Test
    public void testDecline() {
        addCard(Zone.BATTLEFIELD, playerA, "Swamp", 4);
        addCard(Zone.BATTLEFIELD, playerA, ring);
        addCard(Zone.HAND, playerA, khan);
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, khan);
        setChoice(playerA, false);

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertPermanentCount(playerA, ring, 1);
        assertHandCount(playerA, 0);
    }

    @Test
    public void testCastFromExile() {
        addCard(Zone.BATTLEFIELD, playerA, "Swamp", 4);
        addCard(Zone.EXILED, playerA, khan);
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, khan);

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertPermanentCount(playerA, khan, 1);
        assertExileCount(playerA, khan, 0);
    }
}
