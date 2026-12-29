package org.mage.test.cards.single.trk;

import mage.constants.PhaseStep;
import mage.constants.Zone;
import org.junit.Test;
import org.mage.test.player.TestPlayer;
import org.mage.test.serverside.base.CardTestPlayerBase;

/**
 * The Measure of a Man {2}{W}
 * <p>
 * (As this Saga enters and after your draw step, add a lore counter. Sacrifice after III.)
 * I — Exile up to one target nontoken artifact or creature.
 * II — Investigate. (Create a Clue token. It's an artifact with "{2}, Sacrifice this token: Draw a card.")
 * III — Return the exiled card to the battlefield under its owner's control. You gain 2 life.
 */
public class TheMeasureOfAManTest extends CardTestPlayerBase {

    @Test
    public void test_ExileAndReturn() {
        addCard(Zone.HAND, playerA, "The Measure of a Man");
        addCard(Zone.BATTLEFIELD, playerA, "Plains", 3);
        addCard(Zone.BATTLEFIELD, playerB, "Grizzly Bears"); // 2/2

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "The Measure of a Man");
        addTarget(playerA, "Grizzly Bears");

        setStrictChooseMode(true);
        setStopAt(5, PhaseStep.PRECOMBAT_MAIN);
        execute();

        assertPermanentCount(playerB, "Grizzly Bears", 1);
        assertPermanentCount(playerA, "Clue Token", 1);
        assertLife(playerA, 22);
    }

    @Test
    public void test_NoTarget() {
        addCard(Zone.HAND, playerA, "The Measure of a Man");
        addCard(Zone.BATTLEFIELD, playerA, "Plains", 3);
        addCard(Zone.BATTLEFIELD, playerB, "Grizzly Bears"); // 2/2

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "The Measure of a Man");
        addTarget(playerA, TestPlayer.TARGET_SKIP);
        checkPermanentCount("permanents", 1, PhaseStep.POSTCOMBAT_MAIN,
                playerB, "Grizzly Bears", 1);

        setStrictChooseMode(true);
        setStopAt(5, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        assertPermanentCount(playerB, "Grizzly Bears", 1);
        assertPermanentCount(playerA, "Clue Token", 1);
        assertLife(playerA, 22);
    }

    @Test
    public void test_StolenCreature() {
        addCard(Zone.HAND, playerA, "The Measure of a Man");
        addCard(Zone.HAND, playerA, "Control Magic"); // {2}{U}{U} Enchant creature You control enchanted creature
        addCard(Zone.BATTLEFIELD, playerA, "Tundra", 7);
        addCard(Zone.BATTLEFIELD, playerB, "Hill Giant"); // 3/3

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Control Magic", "Hill Giant", true);
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "The Measure of a Man");
        addTarget(playerA, "Hill Giant");
        checkExileCount("exile", 3, PhaseStep.BEGIN_COMBAT, playerB, "Hill Giant", 1);

        setStrictChooseMode(true);
        setStopAt(5, PhaseStep.BEGIN_COMBAT);
        execute();

        assertPermanentCount(playerB, "Hill Giant", 1);
    }
}
