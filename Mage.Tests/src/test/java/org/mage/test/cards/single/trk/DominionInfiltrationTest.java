package org.mage.test.cards.single.trk;

import mage.abilities.keyword.ChangelingAbility;
import mage.abilities.keyword.HasteAbility;
import mage.constants.PhaseStep;
import mage.constants.Zone;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestPlayerBase;

/**
 * Dominion Infiltration {X}{R}{R}{R}
 * <p>
 * Choose X target creatures your opponents control. For each of them, create a token that's a copy of that creature, except it has changeling. Those tokens gain haste. Exile those tokens at the beginning of the next end step. (They're every creature type.)
 */
public class DominionInfiltrationTest extends CardTestPlayerBase {

    @Test
    public void test_TwoTargets() {
        addCard(Zone.HAND, playerA, "Dominion Infiltration");
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 5);
        addCard(Zone.BATTLEFIELD, playerB, "Grizzly Bears"); // 2/2
        addCard(Zone.BATTLEFIELD, playerB, "Hill Giant"); // 3/3

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Dominion Infiltration");
        setChoice(playerA, "X=2");

        addTarget(playerA, "Grizzly Bears^Hill Giant");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        assertPermanentCount(playerA, "Grizzly Bears", 1);
        assertPermanentCount(playerA, "Hill Giant", 1);
        assertAbility(playerA, "Hill Giant", new ChangelingAbility(), true);
        assertAbility(playerA, "Hill Giant", HasteAbility.getInstance(), true);
    }

    @Test
    public void test_XIsZero() {
        addCard(Zone.HAND, playerA, "Dominion Infiltration");
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 3);
        addCard(Zone.BATTLEFIELD, playerB, "Grizzly Bears", 2); // 2/2

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Dominion Infiltration");
        setChoice(playerA, "X=0");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertPermanentCount(playerA, "Grizzly Bears", 0);
        assertGraveyardCount(playerA, "Dominion Infiltration", 1);
    }
}
