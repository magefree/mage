package org.mage.test.cards.single.trc;

import mage.constants.PhaseStep;
import mage.constants.Zone;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestCommander4Players;

/**
 * Sins of the Father {3}{B}{R}
 * <p>
 * (As this Saga enters and after your draw step, add a lore counter. Sacrifice after III.)
 * I — Each opponent sacrifices a nontoken creature of their choice.
 * II — For each opponent, you create a 2/1 red Klingon Warrior creature token with haste.
 * III — Exile target player's graveyard. Each opponent loses life equal to the number of creature cards exiled this way.
 */
public class SinsOfTheFatherMultiplayerTest extends CardTestCommander4Players {

    @Test
    public void test_OwnGraveyard_EachOpponent() {
        addCard(Zone.BATTLEFIELD, playerA, "Badlands", 5);
        addCard(Zone.HAND, playerA, "Sins of the Father");
        addCard(Zone.GRAVEYARD, playerA, "Delver of Secrets");
        addCard(Zone.GRAVEYARD, playerA, "Bonecrusher Giant");
        addCard(Zone.GRAVEYARD, playerA, "Forest");
        addCard(Zone.BATTLEFIELD, playerB, "Grizzly Bears"); // 2/2
        addCard(Zone.BATTLEFIELD, playerC, "Runeclaw Bear"); // 2/2
        addCard(Zone.BATTLEFIELD, playerD, "Hill Giant"); // 3/3

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Sins of the Father");
        setChoice(playerB, "Grizzly Bears");
        setChoice(playerC, "Runeclaw Bear");
        setChoice(playerD, "Hill Giant");
        addTarget(playerA, playerA);

        setStrictChooseMode(true);
        setStopAt(9, PhaseStep.BEGIN_COMBAT);
        execute();

        assertGraveyardCount(playerB, "Grizzly Bears", 1);
        assertGraveyardCount(playerC, "Runeclaw Bear", 1);
        assertGraveyardCount(playerD, "Hill Giant", 1);
        assertPermanentCount(playerA, "Klingon Warrior Token", 3);
        assertExileCount(playerA, "Delver of Secrets", 1);
        assertExileCount(playerA, "Bonecrusher Giant", 1);
        assertExileCount(playerA, "Forest", 1);
        assertLife(playerA, 20);
        assertLife(playerB, 18);
        assertLife(playerC, 18);
        assertLife(playerD, 18);
    }
}
