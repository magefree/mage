package org.mage.test.cards.single.trk;

import mage.constants.PhaseStep;
import mage.constants.Zone;
import org.junit.Assert;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestCommander4Players;

/**
 * Kai Winn, Faithless Leader {1}{B}
 * <p>
 * As Kai Winn enters, choose a nonland card name.
 * Whenever an opponent casts a spell with the chosen name or activates an ability of a source with the chosen name, that player loses 3 life.
 */
public class KaiWinnFaithlessLeaderMultiplayerTest extends CardTestCommander4Players {

    @Test
    public void test_EachOpponent() {
        addCard(Zone.HAND, playerA, "Kai Winn, Faithless Leader");
        addCard(Zone.BATTLEFIELD, playerA, "Swamp", 2);
        addCard(Zone.HAND, playerC, "Memnite"); // {0} 1/1

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Kai Winn, Faithless Leader");
        setChoice(playerA, "Memnite");
        castSpell(3, PhaseStep.PRECOMBAT_MAIN, playerC, "Memnite");

        setStrictChooseMode(true);
        setStopAt(5, PhaseStep.BEGIN_COMBAT);
        execute();

        Assert.assertEquals(20, playerA.getLife());
        int tot = playerB.getLife() + playerC.getLife() + playerD.getLife();
        Assert.assertEquals(57, tot);
        Assert.assertEquals(17, playerC.getLife());
    }
}
