package org.mage.test.cards.single.trk;

import mage.constants.PhaseStep;
import mage.constants.Zone;
import org.junit.Test;
import org.mage.test.player.TestPlayer;
import org.mage.test.serverside.base.CardTestPlayerBase;

/**
 * Those Old Scientists {2}{U}
 * <p>
 * (As this Saga enters and after your draw
 * step, add a lore counter. Sacrifice after III.)
 * I — Draw two cards, then discard two cards.
 * II — Return up to one target artifact, instant, or sorcery card from your graveyard to your hand.
 * III — Choose up to two target cards in graveyards. The owners of those cards shuffle them into their libraries.
 */
public class ThoseOldScientistsTest extends CardTestPlayerBase {

    @Test
    public void test_FirstChapter() {
        addCard(Zone.HAND, playerA, "Those Old Scientists");
        addCard(Zone.BATTLEFIELD, playerA, "Island", 3);
        skipInitShuffling();
        addCard(Zone.LIBRARY, playerA, "Forest");
        addCard(Zone.LIBRARY, playerA, "Shock"); // {this} deals 2 damage to any target

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Those Old Scientists");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        assertGraveyardCount(playerA, "Forest", 1);
        assertGraveyardCount(playerA, "Shock", 1);
        assertHandCount(playerA, 0);
    }

    @Test
    public void test_SecondAndThirdChapters() {
        addCard(Zone.HAND, playerA, "Those Old Scientists");
        addCard(Zone.BATTLEFIELD, playerA, "Island", 3);
        addCard(Zone.GRAVEYARD, playerA, "Shock"); // {this} deals 2 damage to any target
        addCard(Zone.GRAVEYARD, playerB, "Grizzly Bears"); // 2/2

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Those Old Scientists");
        addTarget(playerA, "Shock");

        addTarget(playerA, "Grizzly Bears");
        addTarget(playerA, TestPlayer.TARGET_SKIP);

        setStrictChooseMode(true);
        setStopAt(5, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        assertHandCount(playerA, "Shock", 1);
        assertGraveyardCount(playerB, "Grizzly Bears", 0);
        assertLibraryCount(playerB, "Grizzly Bears", 1);
    }

    @Test
    public void test_ThirdChapter_TwoOwners() {
        addCard(Zone.HAND, playerA, "Those Old Scientists");
        addCard(Zone.BATTLEFIELD, playerA, "Island", 3);
        addCard(Zone.GRAVEYARD, playerA, "Shock"); // {this} deals 2 damage to any target
        addCard(Zone.GRAVEYARD, playerB, "Grizzly Bears"); // 2/2
        addCard(Zone.GRAVEYARD, playerB, "Memnite"); // 1/1

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Those Old Scientists");
        addTarget(playerA, TestPlayer.TARGET_SKIP);
        addTarget(playerA, "Shock^Grizzly Bears");

        setStrictChooseMode(true);
        setStopAt(5, PhaseStep.BEGIN_COMBAT);
        execute();

        assertGraveyardCount(playerA, "Shock", 0);
        assertLibraryCount(playerA, "Shock", 1);
        assertLibraryCount(playerB, "Grizzly Bears", 1);
        assertGraveyardCount(playerB, "Memnite", 1);
    }
}
