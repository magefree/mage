package org.mage.test.cards.single.trc;

import mage.constants.PhaseStep;
import mage.constants.Zone;
import mage.game.permanent.Permanent;
import org.junit.Assert;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestPlayerBase;

/**
 * Colossal Clone Master {5}{U}
 * <p>
 * Strange new worlds — You may have this creature enter as a copy of any creature on the battlefield, except it isn't legendary and it has "This creature's power and toughness are each equal to the number of differently named lands you control."
 */
public class ColossalCloneMasterTest extends CardTestPlayerBase {

    @Test
    public void test_Copy() {
        addCard(Zone.HAND, playerA, "Colossal Clone Master");
        addCard(Zone.BATTLEFIELD, playerA, "Island", 4);
        addCard(Zone.BATTLEFIELD, playerA, "Forest");
        addCard(Zone.BATTLEFIELD, playerA, "Mountain");
        addCard(Zone.BATTLEFIELD, playerB, "Isamaru, Hound of Konda"); // 2/2

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Colossal Clone Master");
        setChoice(playerA, true);
        setChoice(playerA, "Isamaru, Hound of Konda");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        assertPermanentCount(playerA, "Isamaru, Hound of Konda", 1);
        assertPowerToughness(playerA, "Isamaru, Hound of Konda", 3, 3);
    }

    @Test
    public void test_Decline() {
        addCard(Zone.HAND, playerA, "Colossal Clone Master");
        addCard(Zone.BATTLEFIELD, playerA, "Island", 6);
        addCard(Zone.BATTLEFIELD, playerB, "Hill Giant"); // 3/3

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Colossal Clone Master");
        setChoice(playerA, false);

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        assertGraveyardCount(playerA, "Colossal Clone Master", 1);
    }

    @Test
    public void test_CopyOfCopy() {
        addCard(Zone.HAND, playerA, "Colossal Clone Master");
        addCard(Zone.HAND, playerA, "Clone"); // {3}{U} 0/0
        addCard(Zone.BATTLEFIELD, playerA, "Island", 9);
        addCard(Zone.BATTLEFIELD, playerA, "Forest");
        addCard(Zone.BATTLEFIELD, playerA, "Mountain");
        addCard(Zone.BATTLEFIELD, playerB, "Isamaru, Hound of Konda"); // 2/2

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Colossal Clone Master");
        setChoice(playerA, true);
        setChoice(playerA, "Isamaru, Hound of Konda");
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Clone");
        setChoice(playerA, true);
        setChoice(playerA, "Isamaru, Hound of Konda[only copy]");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        assertPermanentCount(playerA, "Isamaru, Hound of Konda", 2);

        for (Permanent p : currentGame.getBattlefield().getAllActivePermanents(playerA.getId())) if (p.getName().startsWith("Isamaru")) { Assert.assertEquals(3, p.getPower().getValue()); Assert.assertFalse(p.isLegendary(currentGame)); }
    }
}
