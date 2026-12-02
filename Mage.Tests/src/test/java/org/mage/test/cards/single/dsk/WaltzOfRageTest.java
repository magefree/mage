package org.mage.test.cards.single.dsk;

import mage.constants.PhaseStep;
import mage.constants.Zone;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestPlayerBase;

/**
 * @author adamskijow, JayDi85
 */
public class WaltzOfRageTest extends CardTestPlayerBase {

    @Test
    public void test_OriginalTargetDies_ExilesAndPlayableUntilNextTurn() {
        skipInitShuffling();

        // Target creature you control deals damage equal to its power to each other creature.
        // Until end of turn, whenever a creature you control dies, exile the top card of your library.
        // You may play it until the end of your next turn.
        addCard(Zone.HAND, playerA, "Waltz of Rage"); // {3}{R}{R}
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 5);
        //
        addCard(Zone.BATTLEFIELD, playerA, "Grizzly Bears"); // 2/2
        // Lightning Bolt deals 3 damage to any target.
        addCard(Zone.HAND, playerA, "Lightning Bolt"); // {R}
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 1);
        addCard(Zone.LIBRARY, playerA, "Llanowar Elves"); // {G} 1/1, top of library to exile
        addCard(Zone.BATTLEFIELD, playerA, "Forest", 1); // to cast exiled Llanowar Elves on next turn

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Waltz of Rage", "Grizzly Bears");

        castSpell(1, PhaseStep.POSTCOMBAT_MAIN, playerA, "Lightning Bolt", "Grizzly Bears");
        waitStackResolved(1, PhaseStep.POSTCOMBAT_MAIN);
        checkExileCount("exiled top card after original target died", 1, PhaseStep.POSTCOMBAT_MAIN, playerA, "Llanowar Elves", 1);

        // playable until the end of your next turn (turn 3)
        castSpell(3, PhaseStep.PRECOMBAT_MAIN, playerA, "Llanowar Elves");

        setStrictChooseMode(true);
        setStopAt(3, PhaseStep.END_TURN);
        execute();

        assertGraveyardCount(playerA, "Grizzly Bears", 1);
        assertPermanentCount(playerA, "Llanowar Elves", 1);
        assertExileCount(playerA, "Llanowar Elves", 0);
    }

    @Test
    public void test_AnotherCreatureDiesAfterTargetBlinked_ExilesCard() {
        skipInitShuffling();

        // Target creature you control deals damage equal to its power to each other creature.
        // Until end of turn, whenever a creature you control dies, exile the top card of your library.
        addCard(Zone.HAND, playerA, "Waltz of Rage"); // {3}{R}{R}
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 5);
        //
        addCard(Zone.BATTLEFIELD, playerA, "Grizzly Bears"); // 2/2
        addCard(Zone.BATTLEFIELD, playerA, "Hill Giant"); // 3/3, survives 2 damage from Grizzly Bears
        // Exile target creature you control, then return that card to the battlefield under your control.
        addCard(Zone.HAND, playerA, "Cloudshift"); // {W}
        addCard(Zone.BATTLEFIELD, playerA, "Plains", 1);
        // Lightning Bolt deals 3 damage to any target.
        addCard(Zone.HAND, playerA, "Lightning Bolt"); // {R}
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 1);
        addCard(Zone.LIBRARY, playerA, "Llanowar Elves"); // top of library

        activateManaAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Add {R}", 5);
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Waltz of Rage", "Grizzly Bears");
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);

        // blink original target so it becomes a new object (CR 400.7) before another creature dies
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Cloudshift", "Grizzly Bears");
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);

        castSpell(1, PhaseStep.POSTCOMBAT_MAIN, playerA, "Lightning Bolt", "Hill Giant");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertPermanentCount(playerA, "Grizzly Bears", 1);
        assertGraveyardCount(playerA, "Hill Giant", 1);
        assertExileCount(playerA, "Llanowar Elves", 1);
    }

    @Test
    public void test_OpponentCreatureDies_DoesNotExile() {
        // Target creature you control deals damage equal to its power to each other creature.
        // Until end of turn, whenever a creature you control dies, exile the top card of your library.
        addCard(Zone.HAND, playerA, "Waltz of Rage"); // {3}{R}{R}
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 5);
        //
        addCard(Zone.BATTLEFIELD, playerA, "Grizzly Bears"); // 2/2
        addCard(Zone.BATTLEFIELD, playerB, "Memnite"); // 1/1 opponent's creature, dies to 2 damage

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Waltz of Rage", "Grizzly Bears");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertGraveyardCount(playerB, "Memnite", 1);
        assertExileCount(playerA, 0);
    }

    @Test
    public void test_CreatureDiesNextTurn_DoesNotExile() {
        // Until end of turn, whenever a creature you control dies, exile the top card of your library.
        addCard(Zone.HAND, playerA, "Waltz of Rage"); // {3}{R}{R}
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 5);
        //
        addCard(Zone.BATTLEFIELD, playerA, "Grizzly Bears"); // 2/2
        // Lightning Bolt deals 3 damage to any target.
        addCard(Zone.HAND, playerA, "Lightning Bolt"); // {R}
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 1);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Waltz of Rage", "Grizzly Bears");

        castSpell(2, PhaseStep.PRECOMBAT_MAIN, playerA, "Lightning Bolt", "Grizzly Bears");

        setStrictChooseMode(true);
        setStopAt(2, PhaseStep.END_TURN);
        execute();

        assertGraveyardCount(playerA, "Grizzly Bears", 1);
        assertExileCount(playerA, 0);
    }
}
