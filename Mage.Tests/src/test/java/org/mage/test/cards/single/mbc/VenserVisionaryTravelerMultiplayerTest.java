package org.mage.test.cards.single.mbc;

import mage.constants.PhaseStep;
import mage.constants.Zone;
import mage.counters.CounterType;
import org.junit.Test;
import org.mage.test.player.TestPlayer;
import org.mage.test.serverside.base.CardTestCommander4Players;

/**
 * Venser, Visionary Traveler {3}{W}{U}
 * <p>
 * Each nontoken creature you control that wasn't cast from your hand enters with two additional +1/+1 counters on it.
 * +1: Exile up to one other target permanent you control. At the beginning of the next end step, return that card to the battlefield under its owner's control.
 * −2: For each opponent, return up to one target nonland permanent that player controls to its owner's hand.
 * Venser, Visionary Traveler can be your commander.
 */
public class VenserVisionaryTravelerMultiplayerTest extends CardTestCommander4Players {

    private static final String VENSER = "Venser, Visionary Traveler";

    @Test
    public void test_Counters_NotCastFromHand() {
        addCard(Zone.BATTLEFIELD, playerA, VENSER);
        addCard(Zone.BATTLEFIELD, playerA, "Bayou", 9);
        addCard(Zone.HAND, playerA, "Grizzly Bears"); // {1}{G} 2/2
        addCard(Zone.GRAVEYARD, playerA, "Hill Giant"); // 3/3
        addCard(Zone.HAND, playerA, "Zombify"); // {3}{B} Return target creature card from your graveyard to the battlefield
        addCard(Zone.HAND, playerA, "Call of the Herd"); // {2}{G} Create a 3/3 green Elephant creature token. Flashback {3}{G}
        addCard(Zone.BATTLEFIELD, playerD, "Forest", 2);
        addCard(Zone.HAND, playerD, "Runeclaw Bear"); // {1}{G} 2/2

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Grizzly Bears");
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Zombify", "Hill Giant");
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Call of the Herd");
        castSpell(2, PhaseStep.PRECOMBAT_MAIN, playerD, "Runeclaw Bear");

        setStrictChooseMode(true);
        setStopAt(2, PhaseStep.BEGIN_COMBAT);
        execute();

        assertCounterCount(playerA, "Grizzly Bears", CounterType.P1P1, 0);
        assertPowerToughness(playerA, "Hill Giant", 5, 5);
        assertPowerToughness(playerA, "Elephant Token", 3, 3);
        assertPowerToughness(playerD, "Runeclaw Bear", 2, 2);
    }

    @Test
    public void test_Counters_CastFromGraveyard() {
        addCard(Zone.BATTLEFIELD, playerA, VENSER);
        addCard(Zone.BATTLEFIELD, playerA, "Swamp", 1);
        addCard(Zone.GRAVEYARD, playerA, "Gravecrawler"); // 2/1
        addCard(Zone.BATTLEFIELD, playerA, "Walking Corpse"); // 2/2

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Gravecrawler");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertPowerToughness(playerA, "Gravecrawler", 4, 3);
    }

    @Test
    public void test_ExileAndReturn() {
        addCard(Zone.BATTLEFIELD, playerA, VENSER);
        addCard(Zone.BATTLEFIELD, playerA, "Grizzly Bears"); // 2/2

        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "+1:", "Grizzly Bears");
        checkExileCount("exile", 1, PhaseStep.BEGIN_COMBAT, playerA, "Grizzly Bears", 1);

        setStrictChooseMode(true);
        setStopAt(2, PhaseStep.UPKEEP);
        execute();

        assertPowerToughness(playerA, "Grizzly Bears", 4, 4);
        assertCounterCount(playerA, VENSER, CounterType.LOYALTY, 5);
    }

    @Test
    public void test_ReturnToHand_EachOpponent() {
        addCard(Zone.BATTLEFIELD, playerA, VENSER);
        addCard(Zone.BATTLEFIELD, playerB, "Sol Ring"); // {T}: Add {C}{C}
        addCard(Zone.BATTLEFIELD, playerC, "Hill Giant"); // 3/3
        addCard(Zone.BATTLEFIELD, playerD, "Grizzly Bears"); // 2/2
        addCard(Zone.BATTLEFIELD, playerD, "Silvercoat Lion"); // 2/2

        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "-2:");
        addTarget(playerA, "Silvercoat Lion");
        addTarget(playerA, TestPlayer.TARGET_SKIP);
        addTarget(playerA, "Sol Ring");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertHandCount(playerD, "Silvercoat Lion", 1);
        assertHandCount(playerB, "Sol Ring", 1);
        assertPermanentCount(playerC, "Hill Giant", 1);
        assertPermanentCount(playerD, "Grizzly Bears", 1);
        assertCounterCount(playerA, VENSER, CounterType.LOYALTY, 2);
    }
}
