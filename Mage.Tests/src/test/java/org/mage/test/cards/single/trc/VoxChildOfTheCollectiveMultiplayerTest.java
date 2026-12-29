package org.mage.test.cards.single.trc;

import mage.constants.PhaseStep;
import mage.constants.Zone;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestCommander4Players;

/**
 * Vox, Child of the Collective {4}{U}
 * <p>
 * When Vox enters and at the beginning of your first main phase, the next artifact creature spell and the next Spacecraft spell you cast this turn have undaunted. (They cost {1} less to cast for each opponent.)
 */
public class VoxChildOfTheCollectiveMultiplayerTest extends CardTestCommander4Players {

    private static final String VOX = "Vox, Child of the Collective";

    @Test
    public void test_NextSpells() {
        addCard(Zone.BATTLEFIELD, playerA, "Vox, Child of the Collective");
        addCard(Zone.BATTLEFIELD, playerA, "Island", 2);
        addCard(Zone.HAND, playerA, "Juggernaut"); // {4} 5/3
        addCard(Zone.HAND, playerA, "Pilgrim's Eye"); // {3} 1/1 flying
        addCard(Zone.HAND, playerA, "Borg Scout Sphere"); // {2}{U}

        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Juggernaut");
        checkPlayableAbility("playable", 1, PhaseStep.POSTCOMBAT_MAIN,
                playerA, "Cast Pilgrim's Eye", false);
        checkPermanentTapped("tapped", 1, PhaseStep.BEGIN_COMBAT,
                playerA, "Island", true, 1);
        castSpell(1, PhaseStep.POSTCOMBAT_MAIN, playerA, "Borg Scout Sphere");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertPermanentCount(playerA, "Juggernaut", 1);
        assertPermanentCount(playerA, "Borg Scout Sphere", 1);
        assertTappedCount("Island", true, 2);
    }

    @Test
    public void test_Enters() {
        addCard(Zone.HAND, playerA, VOX);
        addCard(Zone.HAND, playerA, "Juggernaut"); // {4} 5/3
        addCard(Zone.HAND, playerA, "Borg Scout Sphere"); // {2}{U}
        addCard(Zone.HAND, playerA, "Pilgrim's Eye"); // {3} 1/1 flying
        addCard(Zone.BATTLEFIELD, playerA, "Island", 6);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, VOX);
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Juggernaut");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertPermanentCount(playerA, "Juggernaut", 1);
        assertTappedCount("Island", true, 6);
    }

    @Test
    public void test_OpponentsTurn() {
        addCard(Zone.BATTLEFIELD, playerA, VOX);
        addCard(Zone.HAND, playerA, "Juggernaut"); // {4} 5/3
        addCard(Zone.BATTLEFIELD, playerA, "Island", 1);
        addCard(Zone.BATTLEFIELD, playerA, "Leyline of Anticipation");

        checkPlayableAbility("not playable", 2, PhaseStep.POSTCOMBAT_MAIN, playerA, "Cast Juggernaut", false);

        setStrictChooseMode(true);
        setStopAt(2, PhaseStep.END_TURN);
        execute();
    }
}
