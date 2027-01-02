package org.mage.test.cards.single.trc;

import mage.constants.PhaseStep;
import mage.constants.Zone;
import org.junit.Test;
import org.mage.test.player.TestPlayer;
import org.mage.test.serverside.base.CardTestPlayerBase;

/**
 * Unification {3}{W}{U}
 * <p>
 * (As this Saga enters and after your draw step, add a lore counter. Sacrifice after III.)
 * I — The owner of up to one target creature draws two cards, then shuffles that creature into their library.
 * II — You may put a Spacecraft card from your hand or graveyard onto the battlefield.
 * III — You and target opponent each draw two cards.
 */
public class UnificationTest extends CardTestPlayerBase {

    @Test
    public void test_AllChapters() {
        addCard(Zone.HAND, playerA, "Unification");
        addCard(Zone.BATTLEFIELD, playerA, "Plains", 4);
        addCard(Zone.BATTLEFIELD, playerA, "Island");
        addCard(Zone.BATTLEFIELD, playerB, "Grizzly Bears"); // 2/2
        addCard(Zone.GRAVEYARD, playerA, "Borg Scout Sphere");

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Unification");
        addTarget(playerA, "Grizzly Bears");
        setChoice(playerA, "Borg Scout Sphere");
        checkHandCount("hand", 1, PhaseStep.POSTCOMBAT_MAIN, playerB, 2);

        addTarget(playerA, playerB); // III chapter

        setStrictChooseMode(true);
        setStopAt(5, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        assertPermanentCount(playerA, "Borg Scout Sphere", 1);
        assertPermanentCount(playerB, "Grizzly Bears", 0);
        assertGraveyardCount(playerA, "Unification", 1);
        assertHandCount(playerA, 5);
        assertHandCount(playerB, 6);
    }

    @Test
    public void test_NoTarget_SpacecraftFromHand() {
        addCard(Zone.HAND, playerA, "Unification");
        addCard(Zone.HAND, playerA, "Borg Scout Sphere"); // {2}{U}
        addCard(Zone.BATTLEFIELD, playerA, "Plains", 4);
        addCard(Zone.BATTLEFIELD, playerA, "Island");
        addCard(Zone.BATTLEFIELD, playerB, "Grizzly Bears"); // 2/2

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Unification");
        setChoice(playerA, "Borg Scout Sphere");
        checkHandCount("hand", 1, PhaseStep.POSTCOMBAT_MAIN, playerB, 0);

        addTarget(playerA, TestPlayer.TARGET_SKIP); // I chapter

        setStrictChooseMode(true);
        setStopAt(3, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        assertPermanentCount(playerA, "Borg Scout Sphere", 1);
        assertPermanentCount(playerB, "Grizzly Bears", 1);
    }

    @Test
    public void test_StolenCreature_OwnerDraws() {
        addCard(Zone.HAND, playerA, "Unification");
        addCard(Zone.HAND, playerA, "Act of Treason"); // {2}{R}
        addCard(Zone.BATTLEFIELD, playerA, "Plains", 6);
        addCard(Zone.BATTLEFIELD, playerA, "Island", 6);
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 3);
        addCard(Zone.BATTLEFIELD, playerB, "Grizzly Bears"); // 2/2

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Act of Treason", "Grizzly Bears");
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Unification");
        addTarget(playerA, "Grizzly Bears");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        assertHandCount(playerB, 2);
        assertHandCount(playerA, 0);
        assertPermanentCount(playerA, "Grizzly Bears", 0);
    }
}
