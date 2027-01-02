package org.mage.test.cards.single.mbc;

import mage.constants.EmptyNames;
import mage.constants.PhaseStep;
import mage.constants.Zone;
import mage.game.permanent.Permanent;
import org.junit.Assert;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestPlayerBase;

/**
 * Sash and Waistcoat, Unmen {1}{U}
 * <p>
 * Whenever a face-down creature attacks one of your opponents, it can't be blocked this combat.
 * {3}: Manifest the top card of your library. Any player may activate this ability but only as a sorcery. (To manifest a card, put it onto the battlefield face down as a 2/2 creature. Turn it face up any time for its mana cost if it's a creature card.)
 */
public class SashAndWaistcoatUnmenTest extends CardTestPlayerBase {

    private static final String SASH = "Sash and Waistcoat, Unmen";

    private static final String MANIFESTA = "{3}: Manifest";

    @Test
    public void test_FaceDownAttacker_CantBeBlocked() {
        addCard(Zone.BATTLEFIELD, playerA, SASH);
        addCard(Zone.BATTLEFIELD, playerA, "Hill Giant"); // 3/3
        addCard(Zone.BATTLEFIELD, playerA, "Island", 3);
        addCard(Zone.BATTLEFIELD, playerB, "Wall of Stone"); // 0/8 defender

        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, MANIFESTA);
        attack(3, playerA, EmptyNames.FACE_DOWN_CREATURE.getTestCommand(), playerB);
        attack(3, playerA, "Hill Giant", playerB);
        waitStackResolved(3, PhaseStep.DECLARE_ATTACKERS);
        runCode("check", 3, PhaseStep.DECLARE_ATTACKERS, playerA, (info, player, game) -> {
            Permanent wall = game.getBattlefield().getAllActivePermanents(playerB.getId()).stream()
                    .filter(permanent -> permanent.getName().equals("Wall of Stone")).findFirst().get();
            game.getCombat().getAttackers().forEach(id ->
                    Assert.assertEquals(info, !game.getPermanent(id).isFaceDown(game), wall.canBlock(id, game)));
        });
        block(3, playerB, "Wall of Stone", "Hill Giant");

        setStrictChooseMode(true);
        setStopAt(3, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        assertLife(playerB, 18);
    }

    @Test
    public void test_OpponentActivates_SorceryTiming() {
        addCard(Zone.BATTLEFIELD, playerA, SASH);
        addCard(Zone.BATTLEFIELD, playerB, "Island", 3);
        addCard(Zone.BATTLEFIELD, playerA, "Island", 3);

        checkPlayableAbility("not playable", 1, PhaseStep.PRECOMBAT_MAIN, playerB, MANIFESTA, false);
        checkPlayableAbility("playable", 1, PhaseStep.PRECOMBAT_MAIN, playerA, MANIFESTA, true);
        checkPlayableAbility("not playable", 2, PhaseStep.UPKEEP, playerB, MANIFESTA, false);
        activateAbility(2, PhaseStep.PRECOMBAT_MAIN, playerB, MANIFESTA);

        setStrictChooseMode(true);
        setStopAt(2, PhaseStep.BEGIN_COMBAT);
        execute();

        assertPermanentCount(playerB, EmptyNames.FACE_DOWN_CREATURE.getTestCommand(), 1);
        assertPermanentCount(playerA, EmptyNames.FACE_DOWN_CREATURE.getTestCommand(), 0);
        assertPowerToughness(playerB, EmptyNames.FACE_DOWN_CREATURE.getTestCommand(), 2, 2);
    }
}
