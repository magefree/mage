package org.mage.test.cards.single.rix;

import mage.constants.PhaseStep;
import mage.constants.Zone;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestPlayerBase;

/**
 * @author JayDi85
 */
public class PathOfMettleTest extends CardTestPlayerBase {

    @Test
    public void test_AttackWithTwoKeywordCreatures_TransformsAndDestroysAttacker() {
        // Path of Mettle // Metzali, Tower of Triumph:
        // Metzali's last ability can be activated after combat damage has been dealt. You'll choose a
        // creature at random that attacked this turn and has survived combat damage.
        // (2018-01-19)

        // Whenever you attack with at least two creatures that have first strike, double strike,
        // vigilance, and/or haste, transform Path of Mettle.
        // Metzali, Tower of Triumph: {2}{W}, {T}: Choose a creature at random that attacked this turn.
        // Destroy that creature.
        addCard(Zone.BATTLEFIELD, playerA, "Path of Mettle");
        addCard(Zone.BATTLEFIELD, playerA, "Plains", 3);
        //
        addCard(Zone.BATTLEFIELD, playerA, "Serra Angel"); // 4/4, flying, vigilance
        addCard(Zone.BATTLEFIELD, playerA, "Youthful Knight"); // 2/1, first strike
        addCard(Zone.BATTLEFIELD, playerA, "Grizzly Bears"); // 2/2, does not attack

        attack(1, playerA, "Serra Angel");
        attack(1, playerA, "Youthful Knight");

        activateAbility(1, PhaseStep.POSTCOMBAT_MAIN, playerA, "{2}{W}, {T}: Choose a creature at random that attacked this turn");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertPermanentCount(playerA, "Metzali, Tower of Triumph", 1);
        assertPermanentCount(playerA, "Grizzly Bears", 1);
        assertGraveyardCount(playerA, 1);
        assertLife(playerB, 20 - 4 - 2);
    }

    @Test
    public void test_NoAttackersThisTurn_DestroysNothing() {
        // Whenever you attack with at least two creatures that have first strike, double strike,
        // vigilance, and/or haste, transform Path of Mettle.
        // Metzali, Tower of Triumph: {2}{W}, {T}: Choose a creature at random that attacked this turn.
        // Destroy that creature.
        addCard(Zone.BATTLEFIELD, playerA, "Path of Mettle");
        addCard(Zone.BATTLEFIELD, playerA, "Plains", 3);
        //
        addCard(Zone.BATTLEFIELD, playerA, "Serra Angel"); // 4/4, flying, vigilance
        addCard(Zone.BATTLEFIELD, playerA, "Youthful Knight"); // 2/1, first strike
        addCard(Zone.BATTLEFIELD, playerA, "Grizzly Bears"); // 2/2

        // Turn 1: transform Path of Mettle into Metzali, Tower of Triumph
        attack(1, playerA, "Serra Angel");
        attack(1, playerA, "Youthful Knight");

        // Turn 3: activate Metzali without any creature having attacked this turn
        activateAbility(3, PhaseStep.PRECOMBAT_MAIN, playerA, "{2}{W}, {T}: Choose a creature at random that attacked this turn");

        setStrictChooseMode(true);
        setStopAt(3, PhaseStep.BEGIN_COMBAT);
        execute();

        assertPermanentCount(playerA, "Metzali, Tower of Triumph", 1);
        assertPermanentCount(playerA, "Serra Angel", 1);
        assertPermanentCount(playerA, "Youthful Knight", 1);
        assertPermanentCount(playerA, "Grizzly Bears", 1);
        assertGraveyardCount(playerA, 0);
    }
}
