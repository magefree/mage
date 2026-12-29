package org.mage.test.cards.single.trc;

import mage.constants.PhaseStep;
import mage.constants.Zone;
import org.junit.Assert;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestPlayerBase;

/**
 * Kang, Suspicious Captain {3}{R}
 * <p>
 * When Kang enters, choose target creature an opponent controls. Kang and that creature are goaded for as long as you control Kang. (They attack each combat if able and attack a player other than you if able.)
 * Whenever one or more goaded creatures attack, put a +1/+1 counter on target creature you control.
 */
public class KangSuspiciousCaptainTest extends CardTestPlayerBase {

    @Test
    public void test_GoadBoth() {
        addCard(Zone.HAND, playerA, "Kang, Suspicious Captain");
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 4);
        addCard(Zone.BATTLEFIELD, playerB, "Grizzly Bears"); // 2/2

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Kang, Suspicious Captain");
        runCode("check", 1, PhaseStep.POSTCOMBAT_MAIN, playerA, (info, player, game) -> {
            for (String name : new String[]{"Kang, Suspicious Captain", "Grizzly Bears"}) {
                Assert.assertTrue(game.getBattlefield().getAllActivePermanents().stream()
                        .anyMatch(card -> card.getName().equals(name) && card.getGoadingPlayers().contains(player.getId())));
            }
        });

        addTarget(playerA, "Grizzly Bears");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();
    }
}
