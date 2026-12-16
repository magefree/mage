package org.mage.test.cards.single.drk;

import mage.constants.PhaseStep;
import mage.constants.Zone;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestPlayerBase;

public class RuneswordTest extends CardTestPlayerBase {

    @Test
    public void testLateActivation() {
        addCard(Zone.BATTLEFIELD, playerA, "White Knight");
        addCard(Zone.BATTLEFIELD, playerA, "Runesword");
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 4);
        addCard(Zone.BATTLEFIELD, playerB, "Colossapede");
        addCard(Zone.HAND, playerA, "Lightning Bolt");

        attack(1, playerA, "White Knight", playerB);
        block(1, playerB, "Colossapede", "White Knight");

        activateAbility(1, PhaseStep.DECLARE_BLOCKERS, playerA,
                "{3}, {T}: Target attacking creature gets +2/+0 until end of turn.", "White Knight");
        waitStackResolved(1, PhaseStep.DECLARE_BLOCKERS);

        castSpell(1, PhaseStep.FIRST_COMBAT_DAMAGE, playerA, "Lightning Bolt", "Colossapede");
        waitStackResolved(1, PhaseStep.FIRST_COMBAT_DAMAGE);

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertExileCount(playerB, "Colossapede", 1);
        assertGraveyardCount(playerB, "Colossapede", 0);
    }
}
