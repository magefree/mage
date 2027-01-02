package org.mage.test.cards.single.trc;

import mage.constants.PhaseStep;
import mage.constants.Zone;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestPlayerBase;

/**
 * Vox, Child of the Collective {4}{U}
 * <p>
 * When Vox enters and at the beginning of your first main phase, the next artifact creature spell and the next Spacecraft spell you cast this turn have undaunted. (They cost {1} less to cast for each opponent.)
 */
public class VoxChildOfTheCollectiveTest extends CardTestPlayerBase {

    @Test
    public void test_OneOpponent() {
        addCard(Zone.BATTLEFIELD, playerA, "Vox, Child of the Collective");
        addCard(Zone.BATTLEFIELD, playerA, "Island");
        addCard(Zone.HAND, playerA, "Juggernaut"); // {4} 5/3

        checkPlayableAbility("playable", 1, PhaseStep.POSTCOMBAT_MAIN,
                playerA, "Cast Juggernaut", false);

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();
    }
}
