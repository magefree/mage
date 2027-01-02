package org.mage.test.cards.single.leg;

import mage.constants.PhaseStep;
import mage.constants.Zone;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestPlayerBase;

/**
 * Backdraft {1}{R}
 * <p>
 * Choose a player who cast one or more sorcery spells this turn. Backdraft deals damage to that player equal to half the damage dealt by one of those sorcery spells this turn, rounded down.
 */
public class BackdraftTest extends CardTestPlayerBase {

    @Test
    public void test_HalfDamageOfChosenSorcery() {
        // Pyroclasm dealt 4 damage to two creatures.
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 2);
        addCard(Zone.HAND, playerA, "Backdraft");
        addCard(Zone.BATTLEFIELD, playerB, "Mountain", 3);
        addCard(Zone.HAND, playerB, "Lava Spike"); // {R} {this} deals 3 damage to target player or planeswalker
        addCard(Zone.HAND, playerB, "Pyroclasm"); // {1}{R} {this} deals 2 damage to each creature
        addCard(Zone.BATTLEFIELD, playerA, "Grizzly Bears"); // 2/2
        addCard(Zone.BATTLEFIELD, playerB, "Savannah Lions"); // 2/1

        castSpell(2, PhaseStep.PRECOMBAT_MAIN, playerB, "Lava Spike", playerA);
        waitStackResolved(2, PhaseStep.PRECOMBAT_MAIN);
        castSpell(2, PhaseStep.PRECOMBAT_MAIN, playerB, "Pyroclasm");
        waitStackResolved(2, PhaseStep.PRECOMBAT_MAIN);

        castSpell(2, PhaseStep.PRECOMBAT_MAIN, playerA, "Backdraft");
        setChoice(playerA, "PlayerB");
        setChoice(playerA, "2: Pyroclasm (4 damage)");

        setStrictChooseMode(true);
        setStopAt(2, PhaseStep.BEGIN_COMBAT);
        execute();

        assertLife(playerA, 17);
        assertLife(playerB, 18);
    }

    @Test
    public void test_InstantDamageIsIgnored() {
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 2);
        addCard(Zone.HAND, playerA, "Backdraft");
        addCard(Zone.BATTLEFIELD, playerB, "Mountain", 1);
        addCard(Zone.HAND, playerB, "Lightning Bolt"); // {R} {this} deals 3 damage to any target

        castSpell(2, PhaseStep.PRECOMBAT_MAIN, playerB, "Lightning Bolt", playerA);
        waitStackResolved(2, PhaseStep.PRECOMBAT_MAIN);
        castSpell(2, PhaseStep.PRECOMBAT_MAIN, playerA, "Backdraft");

        setStrictChooseMode(true);
        setStopAt(2, PhaseStep.BEGIN_COMBAT);
        execute();

        assertLife(playerA, 17);
        assertLife(playerB, 20);
    }

    @Test
    public void test_CopyIsNotCast() {
        // The copy is controlled by playerA and it was not cast, so playerB is the only choice.
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 4);
        addCard(Zone.HAND, playerA, "Backdraft");
        addCard(Zone.HAND, playerA, "Reverberate"); // {R}{R} Copy target instant or sorcery spell. You may choose new targets for the copy
        addCard(Zone.BATTLEFIELD, playerB, "Mountain", 1);
        addCard(Zone.HAND, playerB, "Lava Spike"); // {R} {this} deals 3 damage to target player or planeswalker

        castSpell(2, PhaseStep.PRECOMBAT_MAIN, playerB, "Lava Spike", playerA);
        castSpell(2, PhaseStep.PRECOMBAT_MAIN, playerA, "Reverberate", "Lava Spike", "Lava Spike");
        setChoice(playerA, true);
        addTarget(playerA, playerB);
        waitStackResolved(2, PhaseStep.PRECOMBAT_MAIN);
        castSpell(2, PhaseStep.PRECOMBAT_MAIN, playerA, "Backdraft");
        setChoice(playerA, "PlayerB");

        setStrictChooseMode(true);
        setStopAt(2, PhaseStep.BEGIN_COMBAT);
        execute();

        assertLife(playerA, 17);
        assertLife(playerB, 16);
    }

    @Test
    public void test_FusedSorcery() {
        // Damage from both halves of a fused spell is counted.
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 2);
        addCard(Zone.HAND, playerA, "Backdraft");
        addCard(Zone.HAND, playerA, "Memnite", 1); // {0} 1/1
        addCard(Zone.BATTLEFIELD, playerB, "Badlands", 6);
        addCard(Zone.HAND, playerB, "Toil // Trouble"); // {2}{B} // {2}{R} Target player draws two cards and loses 2 life. Fuse

        castSpell(2, PhaseStep.PRECOMBAT_MAIN, playerB, "fused Toil // Trouble");
        addTarget(playerB, playerA);
        addTarget(playerB, playerA);
        waitStackResolved(2, PhaseStep.PRECOMBAT_MAIN);
        castSpell(2, PhaseStep.PRECOMBAT_MAIN, playerA, "Backdraft");
        setChoice(playerA, "PlayerB");

        setStrictChooseMode(true);
        setStopAt(2, PhaseStep.BEGIN_COMBAT);
        execute();

        assertLife(playerA, 14);
        assertLife(playerB, 18);
    }
}
