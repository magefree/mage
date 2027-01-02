package org.mage.test.cards.single.trc;

import mage.constants.PhaseStep;
import mage.constants.Zone;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestCommander4Players;

/**
 * The Guardian of Forever {3}
 * <p>
 * Defender
 * {4}, Sacrifice another nontoken creature: Return that card to the battlefield under its owner's control at the beginning of the next end step.
 */
public class TheGuardianOfForeverMultiplayerTest extends CardTestCommander4Players {

    @Test
    public void test_Commander() {
        addCard(Zone.BATTLEFIELD, playerA, "The Guardian of Forever");
        addCard(Zone.COMMAND, playerA, "Balduvian Bears"); // 2/2
        addCard(Zone.BATTLEFIELD, playerA, "Forest", 6);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Balduvian Bears");
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);
        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{4}, Sacrifice");
        setChoice(playerA, "Balduvian Bears");
        setChoice(playerA, false);

        setStrictChooseMode(true);
        setStopAt(2, PhaseStep.UPKEEP);
        execute();

        assertPermanentCount(playerA, "Balduvian Bears", 1);
    }
}
