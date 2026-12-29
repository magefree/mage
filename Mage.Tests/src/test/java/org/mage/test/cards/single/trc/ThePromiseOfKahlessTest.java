package org.mage.test.cards.single.trc;

import mage.constants.PhaseStep;
import mage.constants.Zone;
import mage.game.permanent.token.KlingonWarriorToken;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestPlayerBase;

import java.util.stream.*;

import static org.junit.Assert.*;

/**
 * The Promise of Kahless {4}{B}
 * <p>
 * You may sacrifice a Klingon or Warrior. If you do, return all other Klingon and Warrior creature cards from your graveyard to the battlefield.
 */
public class ThePromiseOfKahlessTest extends CardTestPlayerBase {

    @Test
    public void test_SacrificeAndReturn() {
        addCard(Zone.BATTLEFIELD, playerA, "Swamp", 5);
        addCard(Zone.BATTLEFIELD, playerA, "Goblin Piker"); // 2/1
        addCard(Zone.HAND, playerA, "The Promise of Kahless");
        addCard(Zone.GRAVEYARD, playerA, "Cha'DIch Investigator"); // 4/4
        addCard(Zone.GRAVEYARD, playerA, "Goblin Bushwhacker"); // 1/1
        addCard(Zone.GRAVEYARD, playerA, "Grizzly Bears"); // 2/2

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "The Promise of Kahless");
        setChoice(playerA, true);
        setChoice(playerA, "Goblin Piker");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertGraveyardCount(playerA, "Goblin Piker", 1);
        assertGraveyardCount(playerA, "Grizzly Bears", 1);
        assertPermanentCount(playerA, "Cha'DIch Investigator", 1);
        assertPermanentCount(playerA, "Goblin Bushwhacker", 1);
    }

    @Test
    public void test_Decline() {
        addCard(Zone.BATTLEFIELD, playerA, "Swamp", 5);
        addCard(Zone.HAND, playerA, "The Promise of Kahless");
        addCard(Zone.BATTLEFIELD, playerA, "Goblin Piker"); // 2/1
        addCard(Zone.GRAVEYARD, playerA, "Goblin Bushwhacker"); // 1/1

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "The Promise of Kahless");
        setChoice(playerA, false);

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertPermanentCount(playerA, "Goblin Piker", 1);
        assertPermanentCount(playerA, "Goblin Bushwhacker", 0);
    }

    @Test
    public void test_SacrificeToken() {
        addCard(Zone.BATTLEFIELD, playerA, "Swamp", 5);
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 5);
        addCard(Zone.HAND, playerA, "The Promise of Kahless");
        addCard(Zone.HAND, playerA, "Mogg War Marshal"); // {1}{R} 1/1
        addCard(Zone.GRAVEYARD, playerA, "Akoum Warrior");
        addCard(Zone.GRAVEYARD, playerA, "Duskwatch Recruiter");
        addCard(Zone.GRAVEYARD, playerA, "Garruk's Uprising");
        addCard(Zone.GRAVEYARD, playerA, "Changeling Outcast"); // 1/1, This creature can't block and can't be blocked
        addCard(Zone.GRAVEYARD, playerA, "Obsidian Battle-Axe");

        runCode("check", 1, PhaseStep.PRECOMBAT_MAIN, playerA, (i, p, g) -> new KlingonWarriorToken().putOntoBattlefield(1, g, null, playerA.getId()));
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "The Promise of Kahless");
        setChoice(playerA, true);
        setChoice(playerA, "Klingon Warrior Token");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertPermanentCount(playerA, "Klingon Warrior Token", 0);
        assertPermanentCount(playerA, "Akoum Warrior", 1);
        assertPermanentCount(playerA, "Duskwatch Recruiter", 1);
        assertPermanentCount(playerA, "Changeling Outcast", 1);
        assertGraveyardCount(playerA, "Obsidian Battle-Axe", 1);
    }

    @Test
    public void test_SacrificeModalDoubleFacedCard() {
        addCard(Zone.BATTLEFIELD, playerA, "Swamp", 5);
        addCard(Zone.HAND, playerA, "The Promise of Kahless");
        addCard(Zone.BATTLEFIELD, playerA, "Akoum Warrior");
        addCard(Zone.GRAVEYARD, playerA, "Goblin Bushwhacker"); // 1/1

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "The Promise of Kahless");
        setChoice(playerA, true);
        setChoice(playerA, "Akoum Warrior");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertPermanentCount(playerA, "Akoum Warrior", 0);
        assertGraveyardCount(playerA, "Akoum Warrior", 1);
        assertPermanentCount(playerA, "Goblin Bushwhacker", 1);
    }

    @Test
    public void test_SacrificeTransformedCard() {
        addCard(Zone.BATTLEFIELD, playerA, "Swamp", 5);
        addCard(Zone.BATTLEFIELD, playerA, "Duskwatch Recruiter");
        addCard(Zone.HAND, playerA, "The Promise of Kahless");
        addCard(Zone.GRAVEYARD, playerA, "Goblin Bushwhacker"); // 1/1

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "The Promise of Kahless");
        setChoice(playerA, true);
        setChoice(playerA, "Duskwatch Recruiter");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertGraveyardCount(playerA, "Duskwatch Recruiter", 1);
        assertPermanentCount(playerA, "Goblin Bushwhacker", 1);
    }

    @Test
    public void test_AdventureCard() {
        addCard(Zone.BATTLEFIELD, playerA, "Swamp", 5);
        addCard(Zone.BATTLEFIELD, playerA, "Goblin Piker"); // 2/1
        addCard(Zone.HAND, playerA, "The Promise of Kahless");
        addCard(Zone.GRAVEYARD, playerA, "Aarakocra Sneak"); // 1/4 flying, When this creature enters, you take the initiative
        addCard(Zone.GRAVEYARD, playerA, "Garenbrig Carver");

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "The Promise of Kahless");
        setChoice(playerA, true);
        setChoice(playerA, "Goblin Piker");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertPermanentCount(playerA, "Garenbrig Carver", 1);
        assertGraveyardCount(playerA, "Aarakocra Sneak", 1);
    }
}
