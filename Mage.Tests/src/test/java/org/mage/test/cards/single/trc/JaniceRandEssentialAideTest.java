package org.mage.test.cards.single.trc;

import mage.constants.PhaseStep;
import mage.constants.Zone;
import mage.counters.CounterType;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestCommanderDuelBase;

/**
 * @author PedroSeraggi, JayDi85
 */
public class JaniceRandEssentialAideTest extends CardTestCommanderDuelBase {

    @Test
    public void test_YourCommanderEnters_AddsCounterAndPutsLandTapped() {
        removeAllCardsFromLibrary(playerA);
        skipInitShuffling();

        // Whenever a commander you control enters or attacks, put a +1/+1 counter on it, then reveal cards
        // from the top of your library until you reveal a land card. Put that card onto the battlefield tapped
        // and the rest on the bottom of your library in a random order.
        addCard(Zone.BATTLEFIELD, playerA, "Janice Rand, Essential Aide");
        //
        addCard(Zone.COMMAND, playerA, "Isamaru, Hound of Konda"); // {W} 2/2 commander
        addCard(Zone.BATTLEFIELD, playerA, "Plains", 1); // for Isamaru
        addCard(Zone.LIBRARY, playerA, "Swamp", 1); // revealed land
        addCard(Zone.LIBRARY, playerA, "Memnite", 2); // top of library (nonland, goes to bottom)

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Isamaru, Hound of Konda");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertCounterCount(playerA, "Isamaru, Hound of Konda", CounterType.P1P1, 1);
        assertPowerToughness(playerA, "Isamaru, Hound of Konda", 2 + 1, 2 + 1);
        assertPermanentCount(playerA, "Swamp", 1);
        assertTapped("Swamp", true);
        assertLibraryCount(playerA, 2); // both Memnites returned to bottom of library
    }

    @Test
    public void test_YourCommanderAttacks_NonCommanderDoesNotTrigger() {
        removeAllCardsFromLibrary(playerA);
        skipInitShuffling();

        // Whenever a commander you control enters or attacks, put a +1/+1 counter on it, then reveal cards
        // from the top of your library until you reveal a land card. Put that card onto the battlefield tapped
        // and the rest on the bottom of your library in a random order.
        addCard(Zone.BATTLEFIELD, playerA, "Janice Rand, Essential Aide");
        //
        addCard(Zone.COMMAND, playerA, "Isamaru, Hound of Konda"); // {W} 2/2 commander
        addCard(Zone.BATTLEFIELD, playerA, "Plains", 1); // for Isamaru
        addCard(Zone.BATTLEFIELD, playerA, "Grizzly Bears"); // 2/2 non-commander
        addCard(Zone.LIBRARY, playerA, "Forest", 3); // 1 for T1 enter, 1 drawn on T3 draw step, 1 for T3 attack
        addCard(Zone.LIBRARY, playerA, "Memnite", 2); // nonlands on top (put on bottom of library on turn 1)

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Isamaru, Hound of Konda");

        attack(3, playerA, "Isamaru, Hound of Konda", playerB);
        attack(3, playerA, "Grizzly Bears", playerB);

        setStrictChooseMode(true);
        setStopAt(3, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        assertCounterCount(playerA, "Isamaru, Hound of Konda", CounterType.P1P1, 1 + 1); // enter + attack
        assertCounterCount(playerA, "Grizzly Bears", CounterType.P1P1, 0);
        assertPermanentCount(playerA, "Forest", 1 + 1); // enter + attack
        assertLife(playerB, 40 - 4 - 2); // 4/4 Isamaru + 2/2 Grizzly Bears
    }

    @Test
    public void test_StolenOpponentCommanderAttacks_TriggersAndOpponentControlledDoesNot() {
        // Janice Rand, Essential Aide ruling:
        // Janice Rand's ability considers any commander you control, not only your commander.
        // (2026-10-07)

        removeAllCardsFromLibrary(playerA);
        skipInitShuffling();

        // Whenever a commander you control enters or attacks, put a +1/+1 counter on it, then reveal cards
        // from the top of your library until you reveal a land card. Put that card onto the battlefield tapped
        // and the rest on the bottom of your library in a random order.
        addCard(Zone.BATTLEFIELD, playerA, "Janice Rand, Essential Aide");
        //
        addCard(Zone.COMMAND, playerB, "Isamaru, Hound of Konda"); // {W} opponent's commander
        addCard(Zone.BATTLEFIELD, playerB, "Plains", 1); // for opponent's Isamaru
        // Enchant creature. You control enchanted creature.
        addCard(Zone.HAND, playerA, "Control Magic"); // {2}{U}{U}
        addCard(Zone.BATTLEFIELD, playerA, "Island", 4); // for Control Magic
        addCard(Zone.LIBRARY, playerA, "Forest", 1); // land revealed when stolen commander attacks
        addCard(Zone.LIBRARY, playerA, "Memnite", 2); // top of library (one drawn on turn 3)

        // Turn 2: opponent casts their commander; Janice Rand must NOT trigger
        castSpell(2, PhaseStep.PRECOMBAT_MAIN, playerB, "Isamaru, Hound of Konda");
        checkPermanentCounters("opponent commander entering does not trigger", 2, PhaseStep.POSTCOMBAT_MAIN, playerB, "Isamaru, Hound of Konda", CounterType.P1P1, 0);
        checkPermanentCount("no land from opponent commander entering", 2, PhaseStep.POSTCOMBAT_MAIN, playerA, "Forest", 0);

        // Turn 3: playerA steals opponent's commander and attacks with it (after turn 5 untap / no summoning sickness)
        castSpell(3, PhaseStep.PRECOMBAT_MAIN, playerA, "Control Magic", "Isamaru, Hound of Konda");

        // Turn 5: attack with the stolen opponent's commander
        attack(5, playerA, "Isamaru, Hound of Konda", playerB);

        setStrictChooseMode(true);
        setStopAt(5, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        assertCounterCount(playerA, "Isamaru, Hound of Konda", CounterType.P1P1, 1);
        assertPermanentCount(playerA, "Forest", 1);
        assertTapped("Forest", true);
    }

    @Test
    public void test_JaniceRandAsCommanderEnters_TriggersOnSelf() {
        removeAllCardsFromLibrary(playerA);
        skipInitShuffling();

        // Whenever a commander you control enters or attacks, put a +1/+1 counter on it, then reveal cards
        // from the top of your library until you reveal a land card. Put that card onto the battlefield tapped
        // and the rest on the bottom of your library in a random order.
        addCard(Zone.COMMAND, playerA, "Janice Rand, Essential Aide"); // {3}{G} 3/3 as commander
        addCard(Zone.BATTLEFIELD, playerA, "Forest", 4); // for Janice Rand
        //
        addCard(Zone.LIBRARY, playerA, "Swamp", 1); // revealed land
        addCard(Zone.LIBRARY, playerA, "Memnite", 1); // nonland on top

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Janice Rand, Essential Aide");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertCounterCount(playerA, "Janice Rand, Essential Aide", CounterType.P1P1, 1);
        assertPowerToughness(playerA, "Janice Rand, Essential Aide", 3 + 1, 3 + 1);
        assertPermanentCount(playerA, "Swamp", 1);
        assertTapped("Swamp", true);
    }

    @Test
    public void test_CommanderBlinkedInResponseToAttackTrigger_OldTriggerDoesNotBuffNewObject() {
        removeAllCardsFromLibrary(playerA);
        skipInitShuffling();

        // Whenever a commander you control enters or attacks, put a +1/+1 counter on it, then reveal cards
        // from the top of your library until you reveal a land card. Put that card onto the battlefield tapped
        // and the rest on the bottom of your library in a random order.
        addCard(Zone.BATTLEFIELD, playerA, "Janice Rand, Essential Aide");
        //
        addCard(Zone.COMMAND, playerA, "Isamaru, Hound of Konda"); // {W} 2/2 commander
        addCard(Zone.BATTLEFIELD, playerA, "Plains", 1); // for Isamaru
        // Exile target creature you control, then return that card to the battlefield under your control.
        addCard(Zone.HAND, playerA, "Cloudshift"); // {W}
        addCard(Zone.BATTLEFIELD, playerA, "Plains", 1); // for Cloudshift
        addCard(Zone.LIBRARY, playerA, "Swamp", 4); // 1 for T1 enter, 1 drawn on T3 draw step, 2 for T3 blink enter + attack
        addCard(Zone.LIBRARY, playerA, "Memnite", 1); // nonland on top (put on bottom of library on turn 1)

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Isamaru, Hound of Konda");

        attack(3, playerA, "Isamaru, Hound of Konda", playerB);
        // Blink Isamaru while the attack trigger is on the stack:
        // new Isamaru enters (firing an enter trigger -> 1 counter + land), while old attack trigger cannot put a counter on the new object
        castSpell(3, PhaseStep.DECLARE_ATTACKERS, playerA, "Cloudshift", "Isamaru, Hound of Konda");

        setStrictChooseMode(true);
        setStopAt(3, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        assertCounterCount(playerA, "Isamaru, Hound of Konda", CounterType.P1P1, 1); // only from blink ETB, not from old attack trigger
        assertPermanentCount(playerA, "Swamp", 1 + 1 + 1); // T1 enter + T3 blink enter + T3 attack
    }

    @Test
    public void test_NoLandInLibrary_StillAddsCounter() {
        removeAllCardsFromLibrary(playerA);
        skipInitShuffling();

        // Whenever a commander you control enters or attacks, put a +1/+1 counter on it, then reveal cards
        // from the top of your library until you reveal a land card. Put that card onto the battlefield tapped
        // and the rest on the bottom of your library in a random order.
        addCard(Zone.BATTLEFIELD, playerA, "Janice Rand, Essential Aide");
        //
        addCard(Zone.COMMAND, playerA, "Isamaru, Hound of Konda"); // {W} 2/2 commander
        addCard(Zone.BATTLEFIELD, playerA, "Plains", 1); // for Isamaru
        addCard(Zone.LIBRARY, playerA, "Memnite", 2); // no lands in library

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Isamaru, Hound of Konda");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertCounterCount(playerA, "Isamaru, Hound of Konda", CounterType.P1P1, 1);
        assertLibraryCount(playerA, 2);
    }
}
