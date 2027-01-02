package org.mage.test.cards.single.trk;

import mage.constants.PhaseStep;
import mage.constants.Zone;
import org.junit.Test;
import org.mage.test.player.TestPlayer;
import org.mage.test.serverside.base.CardTestPlayerBase;

/**
 * Genesis Device {2}{G}
 * <p>
 * When Genesis Device enters, search your library for a basic land card or Planet card, put it onto the battlefield tapped, then shuffle.
 * {3}{G}{G}, {T}, Sacrifice Genesis Device: Sacrifice any number of lands you control, then search your library for up to that many land cards, put them onto the battlefield tapped, then shuffle. Activate only as a sorcery.
 */
public class GenesisDeviceTest extends CardTestPlayerBase {

    @Test
    public void test_Enters_SearchPlanet() {
        addCard(Zone.HAND, playerA, "Genesis Device");
        addCard(Zone.BATTLEFIELD, playerA, "Forest", 3);
        addCard(Zone.LIBRARY, playerA, "Vulcan");
        addCard(Zone.LIBRARY, playerA, "Command Tower");

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Genesis Device");
        addTarget(playerA, "Vulcan");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        assertPermanentCount(playerA, "Vulcan", 1);
        assertTapped("Vulcan", true);
        assertLibraryCount(playerA, "Command Tower", 1);
    }

    @Test
    public void test_Enters_SearchBasicLand() {
        addCard(Zone.HAND, playerA, "Genesis Device");
        addCard(Zone.BATTLEFIELD, playerA, "Forest", 3);
        addCard(Zone.LIBRARY, playerA, "Mountain");

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Genesis Device");
        addTarget(playerA, "Mountain");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        assertTapped("Mountain", true);
    }

    @Test
    public void test_SacrificeAndSearch() {
        addCard(Zone.BATTLEFIELD, playerA, "Genesis Device");
        addCard(Zone.BATTLEFIELD, playerA, "Forest", 6);
        addCard(Zone.LIBRARY, playerA, "Command Tower");

        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{3}{G}{G}, {T}, Sacrifice");
        setChoice(playerA, "Forest^Forest");
        setChoice(playerA, TestPlayer.CHOICE_SKIP);
        addTarget(playerA, "Command Tower");
        addTarget(playerA, TestPlayer.TARGET_SKIP);

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        assertGraveyardCount(playerA, "Genesis Device", 1);
        assertGraveyardCount(playerA, "Forest", 2);
        assertPermanentCount(playerA, "Command Tower", 1);
        assertTapped("Command Tower", true);
    }

    @Test
    public void test_NotMoreThanSacrificed() {
        addCard(Zone.BATTLEFIELD, playerA, "Genesis Device");
        addCard(Zone.BATTLEFIELD, playerA, "Forest", 5);
        removeAllCardsFromLibrary(playerA);
        addCard(Zone.LIBRARY, playerA, "Swamp", 9);

        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{3}{G}{G}, {T}, Sacrifice");
        setChoice(playerA, "Forest^Forest");

        setChoice(playerA, TestPlayer.CHOICE_SKIP);
        addTarget(playerA, "Swamp^Swamp");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        assertPermanentCount(playerA, "Forest", 3);
        assertPermanentCount(playerA, "Swamp", 2);
        assertTappedCount("Swamp", true, 2);
    }

    @Test
    public void test_SorceryTiming() {
        addCard(Zone.BATTLEFIELD, playerA, "Genesis Device");
        addCard(Zone.BATTLEFIELD, playerA, "Forest", 5);

        checkPlayableAbility("not playable", 1, PhaseStep.BEGIN_COMBAT, playerA, "{3}{G}{G}, {T}, Sacrifice", false);
        checkPlayableAbility("not playable", 2, PhaseStep.PRECOMBAT_MAIN, playerA, "{3}{G}{G}, {T}, Sacrifice", false);
        checkPlayableAbility("playable", 1, PhaseStep.POSTCOMBAT_MAIN, playerA, "{3}{G}{G}, {T}, Sacrifice", true);

        setStrictChooseMode(true);
        setStopAt(2, PhaseStep.END_TURN);
        execute();
    }
}
