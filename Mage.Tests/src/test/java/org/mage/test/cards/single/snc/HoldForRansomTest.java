package org.mage.test.cards.single.snc;

import mage.constants.PhaseStep;
import mage.constants.Zone;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestPlayerBase;

public class HoldForRansomTest extends CardTestPlayerBase {

    @Test
    public void testTargetOwnCreature() {
        addCard(Zone.BATTLEFIELD, playerA, "Grizzly Bears");
        addCard(Zone.HAND, playerA, "Hold for Ransom");
        addCard(Zone.BATTLEFIELD, playerA, "Plains", 9);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Hold for Ransom", "Grizzly Bears");

        activateAbility(3, PhaseStep.PRECOMBAT_MAIN, playerA,
                "{7}: Hold for Ransom's controller sacrifices");

        setStrictChooseMode(true);
        setStopAt(3, PhaseStep.END_TURN);
        execute();

        assertGraveyardCount(playerA, "Hold for Ransom", 1);
        assertGraveyardCount(playerA, "Grizzly Bears", 0);
        assertHandCount(playerA, 2);
        assertHandCount(playerB, 1);
    }

    @Test
    public void testTargetOpponentCreature() {
        addCard(Zone.BATTLEFIELD, playerB, "Grizzly Bears");
        addCard(Zone.HAND, playerA, "Hold for Ransom");
        addCard(Zone.BATTLEFIELD, playerA, "Plains", 2);
        addCard(Zone.BATTLEFIELD, playerB, "Plains", 7);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Hold for Ransom", "Grizzly Bears");
        activateAbility(2, PhaseStep.PRECOMBAT_MAIN, playerB,
                "{7}: Hold for Ransom's controller sacrifices");

        setStrictChooseMode(true);
        setStopAt(2, PhaseStep.END_TURN);
        execute();

        assertGraveyardCount(playerA, "Hold for Ransom", 1);
        assertGraveyardCount(playerB, "Grizzly Bears", 0);
        assertHandCount(playerA, 1);
        assertHandCount(playerB, 1);
    }
}
