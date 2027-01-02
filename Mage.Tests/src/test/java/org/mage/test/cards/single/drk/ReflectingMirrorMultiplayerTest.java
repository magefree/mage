package org.mage.test.cards.single.drk;

import mage.constants.PhaseStep;
import mage.constants.Zone;
import org.junit.Before;
import org.junit.Test;
import org.mage.test.player.TestPlayer;
import org.mage.test.serverside.base.CardTestCommander4Players;

/**
 * Reflecting Mirror {4}
 * <p>
 * {X}, {T}: Change the target of target spell with a single target if that target is you. The new target must be a player. X is twice the mana value of that spell.
 */
public class ReflectingMirrorMultiplayerTest extends CardTestCommander4Players {

    @Before
    public void setCommanderLife() {
        setLife(playerA, 40);
        setLife(playerB, 40);
        setLife(playerC, 40);
        setLife(playerD, 40);
    }

    @Test
    public void test_ChangeTargetToAnotherOpponent() {
        addCard(Zone.BATTLEFIELD, playerA, "Reflecting Mirror");
        addCard(Zone.BATTLEFIELD, playerA, "Island", 2);
        addCard(Zone.BATTLEFIELD, playerD, "Mountain", 1);
        addCard(Zone.HAND, playerD, "Lightning Bolt"); // {R} {this} deals 3 damage to any target

        castSpell(2, PhaseStep.PRECOMBAT_MAIN, playerD, "Lightning Bolt", playerA);
        activateAbility(2, PhaseStep.PRECOMBAT_MAIN, playerA, "{X}, {T}: Change", TestPlayer.NO_TARGET, "Lightning Bolt");
        addTarget(playerA, "Lightning Bolt");
        addTarget(playerA, playerC);

        setStrictChooseMode(true);
        setStopAt(2, PhaseStep.BEGIN_COMBAT);
        execute();

        assertLife(playerA, 40);
        assertLife(playerC, 37);
        assertLife(playerD, 40);
    }
}
