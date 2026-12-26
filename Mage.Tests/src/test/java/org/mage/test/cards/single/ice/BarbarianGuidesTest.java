package org.mage.test.cards.single.ice;

import mage.constants.PhaseStep;
import mage.constants.Zone;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestPlayerBase;

/**
 * Barbarian Guides {2}{R}
 * <p>
 * {2}{R}, {T}: Choose a land type. Target creature you control gains snow landwalk of the chosen type until end of turn. Return that creature to its owner's hand at the beginning of the next end step. (It can't be blocked as long as defending player controls a snow land of that type.)
 */
public class BarbarianGuidesTest extends CardTestPlayerBase {

    @Test
    public void test_SnowLandwalk_ReturnsAtEndStep() {
        // Hill Giant tries to block and can't.
        addCard(Zone.BATTLEFIELD, playerA, "Barbarian Guides");
        addCard(Zone.BATTLEFIELD, playerA, "Grizzly Bears"); // 2/2
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 3);
        addCard(Zone.BATTLEFIELD, playerB, "Snow-Covered Island");
        addCard(Zone.BATTLEFIELD, playerB, "Hill Giant"); // 3/3

        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{2}{R}, {T}: Choose a land type", "Grizzly Bears");
        setChoice(playerA, "Island");
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);

        attack(1, playerA, "Grizzly Bears", playerB);
        block(1, playerB, "Hill Giant", "Grizzly Bears");

        setStrictChooseMode(true);
        setStopAt(2, PhaseStep.UPKEEP);
        execute();

        assertLife(playerB, 18);
        assertHandCount(playerA, "Grizzly Bears", 1);
    }

    @Test
    public void test_NonsnowLand_CanBeBlocked() {
        addCard(Zone.BATTLEFIELD, playerA, "Barbarian Guides");
        addCard(Zone.BATTLEFIELD, playerA, "Grizzly Bears"); // 2/2
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 3);
        addCard(Zone.BATTLEFIELD, playerB, "Island");
        addCard(Zone.BATTLEFIELD, playerB, "Hill Giant"); // 3/3

        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{2}{R}, {T}: Choose a land type", "Grizzly Bears");
        setChoice(playerA, "Island");
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);

        attack(1, playerA, "Grizzly Bears", playerB);
        block(1, playerB, "Hill Giant", "Grizzly Bears");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        assertLife(playerB, 20);
        assertGraveyardCount(playerA, "Grizzly Bears", 1);
    }
}
