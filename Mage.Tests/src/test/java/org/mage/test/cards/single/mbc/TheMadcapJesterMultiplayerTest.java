package org.mage.test.cards.single.mbc;

import mage.constants.PhaseStep;
import mage.constants.Zone;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestCommander4Players;

/**
 * The Madcap Jester {1}{U}{B}{R}
 * <p>
 * Whenever The Madcap Jester attacks, each opponent exiles the top card of their library.
 * Whenever a spell or ability you control causes one or more cards to be exiled from an opponent's library, you may play those cards until the end of your next turn. Mana of any type can be spent to cast spells this way.
 */
public class TheMadcapJesterMultiplayerTest extends CardTestCommander4Players {

    private static final String JESTER = "The Madcap Jester";

    @Test
    public void test_PlayExiledCards_AnyMana() {
        skipInitShuffling();
        addCard(Zone.LIBRARY, playerB, "Grizzly Bears"); // 2/2
        addCard(Zone.LIBRARY, playerC, "Hill Giant"); // 3/3
        addCard(Zone.LIBRARY, playerD, "Forest");

        addCard(Zone.BATTLEFIELD, playerA, JESTER);
        addCard(Zone.BATTLEFIELD, playerA, "Swamp", 2);

        attack(1, playerA, JESTER, playerB);
        castSpell(1, PhaseStep.POSTCOMBAT_MAIN, playerA, "Grizzly Bears");
        waitStackResolved(1, PhaseStep.POSTCOMBAT_MAIN);
        playLand(1, PhaseStep.POSTCOMBAT_MAIN, playerA, "Forest");
        checkPlayableAbility("not playable", 4, PhaseStep.PRECOMBAT_MAIN, playerB, "Cast Hill Giant", false);

        setStrictChooseMode(true);
        setStopAt(4, PhaseStep.BEGIN_COMBAT);
        execute();

        assertPermanentCount(playerA, "Grizzly Bears", 1);
        assertPermanentCount(playerA, "Forest", 1);
        assertExileCount(playerC, "Hill Giant", 1);
    }

    @Test
    public void test_UntilEndOfYourNextTurn() {
        skipInitShuffling();
        addCard(Zone.LIBRARY, playerB, "Grizzly Bears"); // 2/2
        addCard(Zone.LIBRARY, playerC, "Hill Giant"); // 3/3
        addCard(Zone.LIBRARY, playerD, "Forest");

        addCard(Zone.BATTLEFIELD, playerA, JESTER);
        addCard(Zone.BATTLEFIELD, playerA, "Swamp", 4);

        attack(1, playerA, JESTER, playerB);
        checkPlayableAbility("playable", 5, PhaseStep.PRECOMBAT_MAIN, playerA, "Cast Hill Giant", true);
        checkPlayableAbility("not playable", 9, PhaseStep.PRECOMBAT_MAIN, playerA, "Cast Hill Giant", false);

        setStrictChooseMode(true);
        setStopAt(9, PhaseStep.BEGIN_COMBAT);
        execute();
    }

    @Test
    public void test_OtherSources() {
        skipInitShuffling();
        addCard(Zone.LIBRARY, playerB, "Grizzly Bears"); // 2/2
        addCard(Zone.LIBRARY, playerC, "Hill Giant"); // 3/3
        addCard(Zone.LIBRARY, playerD, "Forest");

        addCard(Zone.BATTLEFIELD, playerA, JESTER);
        addCard(Zone.BATTLEFIELD, playerA, "Swamp", 4);

        addCard(Zone.BATTLEFIELD, playerA, "Ashiok, Nightmare Weaver");
        addCard(Zone.BATTLEFIELD, playerD, "Ashiok, Nightmare Weaver");

        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "+2:", playerB);
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Grizzly Bears");
        activateAbility(2, PhaseStep.PRECOMBAT_MAIN, playerD, "+2:", playerC);
        checkExileCount("exile", 5, PhaseStep.PRECOMBAT_MAIN, playerC, "Hill Giant", 1);
        checkPlayableAbility("not playable", 5, PhaseStep.PRECOMBAT_MAIN, playerA, "Cast Hill Giant", false);

        setStrictChooseMode(true);
        setStopAt(5, PhaseStep.BEGIN_COMBAT);
        execute();

        assertPermanentCount(playerA, "Grizzly Bears", 1);
    }
}
