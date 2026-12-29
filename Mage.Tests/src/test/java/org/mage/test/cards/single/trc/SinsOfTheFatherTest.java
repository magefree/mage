package org.mage.test.cards.single.trc;

import mage.constants.PhaseStep;
import mage.constants.Zone;
import mage.game.permanent.token.FaerieToken;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestPlayerBase;

import static org.junit.Assert.*;

/**
 * Sins of the Father {3}{B}{R}
 * <p>
 * (As this Saga enters and after your draw step, add a lore counter. Sacrifice after III.)
 * I — Each opponent sacrifices a nontoken creature of their choice.
 * II — For each opponent, you create a 2/1 red Klingon Warrior creature token with haste.
 * III — Exile target player's graveyard. Each opponent loses life equal to the number of creature cards exiled this way.
 */
public class SinsOfTheFatherTest extends CardTestPlayerBase {

    @Test
    public void test_AllChapters() {
        addCard(Zone.BATTLEFIELD, playerA, "Badlands", 5);
        addCard(Zone.BATTLEFIELD, playerB, "Grizzly Bears"); // 2/2
        addCard(Zone.GRAVEYARD, playerB, "Forest");
        addCard(Zone.HAND, playerA, "Sins of the Father");

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Sins of the Father");
        setChoice(playerB, "Grizzly Bears");
        addTarget(playerA, playerB);

        setStrictChooseMode(true);
        setStopAt(5, PhaseStep.BEGIN_COMBAT);
        execute();

        assertExileCount(playerB, "Grizzly Bears", 1);
        assertExileCount(playerB, "Forest", 1);
        assertPermanentCount(playerA, "Klingon Warrior Token", 1);
        assertLife(playerB, 19);
    }

    @Test
    public void test_OnlyTokens() {
        addCard(Zone.BATTLEFIELD, playerA, "Badlands", 5);
        addCard(Zone.HAND, playerA, "Sins of the Father");

        runCode("check", 1, PhaseStep.PRECOMBAT_MAIN, playerA, (i, p, g) -> new FaerieToken().putOntoBattlefield(1, g, null, playerB.getId()));
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Sins of the Father");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertPermanentCount(playerB, "Faerie Token", 1);
    }

    @Test
    public void test_EmptyGraveyard() {
        addCard(Zone.BATTLEFIELD, playerA, "Badlands", 5);
        addCard(Zone.HAND, playerA, "Sins of the Father");
        addCard(Zone.GRAVEYARD, playerB, "Akoum Warrior");
        addCard(Zone.GRAVEYARD, playerB, "Shatterskull Smashing");
        addCard(Zone.GRAVEYARD, playerB, "Dryad Arbor"); // 1/1

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Sins of the Father");
        addTarget(playerA, playerB);

        setStrictChooseMode(true);
        setStopAt(5, PhaseStep.BEGIN_COMBAT);
        execute();

        assertLife(playerB, 18);
        assertExileCount(playerB, "Akoum Warrior", 1);
        assertExileCount(playerB, "Shatterskull Smashing", 1);
        assertExileCount(playerB, "Dryad Arbor", 1);
        assertGraveyardCount(playerA, "Sins of the Father", 1);
    }
}
