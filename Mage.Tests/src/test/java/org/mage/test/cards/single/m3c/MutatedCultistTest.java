package org.mage.test.cards.single.m3c;

import mage.constants.PhaseStep;
import mage.constants.Zone;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestPlayerBase;

/**
 * @author JayDi85
 */
public class MutatedCultistTest extends CardTestPlayerBase {

    @Test
    public void test_ReducesOnlyNextSpellThisTurn() {
        // Devoid
        // When you cast this spell, remove all counters from up to one target permanent or opponent. The next spell
        // you cast this turn costs {1} less to cast for each counter removed this way.
        // Deathtouch
        addCard(Zone.HAND, playerA, "Mutated Cultist"); // {2}{B}
        addCard(Zone.BATTLEFIELD, playerA, "Swamp", 3);
        //
        addCard(Zone.BATTLEFIELD, playerA, "Ajani Goldmane"); // planeswalker with 4 loyalty counters
        addCard(Zone.HAND, playerA, "Shivan Dragon"); // {4}{R}{R}, reduced to {R}{R}
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 2);
        addCard(Zone.HAND, playerA, "Hill Giant"); // {3}{R}, not reduced (only 2 Mountains left -> unplayable)
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 2);

        // Cast Mutated Cultist removing 4 loyalty counters from Ajani Goldmane
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Mutated Cultist");
        addTarget(playerA, "Ajani Goldmane"); // remove all 4 loyalty counters
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);

        // First spell after Mutated Cultist costs {4} less ({4}{R}{R} -> {R}{R})
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Shivan Dragon");
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);

        // Second spell in the same turn is not discounted (Hill Giant costs full {3}{R}, only 2 Mountains untapped)
        checkPlayableAbility("second spell this turn is not discounted", 1, PhaseStep.POSTCOMBAT_MAIN, playerA, "Cast Hill Giant", false);

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertGraveyardCount(playerA, "Ajani Goldmane", 1);
        assertPermanentCount(playerA, "Mutated Cultist", 1);
        assertPermanentCount(playerA, "Shivan Dragon", 1);
        assertHandCount(playerA, "Hill Giant", 1);
    }

    @Test
    public void test_UnusedCostReductionExpiresAtEndOfTurn() {
        // Devoid
        // When you cast this spell, remove all counters from up to one target permanent or opponent. The next spell
        // you cast this turn costs {1} less to cast for each counter removed this way.
        // Deathtouch
        addCard(Zone.HAND, playerA, "Mutated Cultist"); // {2}{B}
        addCard(Zone.BATTLEFIELD, playerA, "Swamp", 3);
        //
        addCard(Zone.BATTLEFIELD, playerA, "Ajani Goldmane"); // planeswalker with 4 loyalty counters
        addCard(Zone.HAND, playerA, "Shivan Dragon"); // {4}{R}{R}
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 2); // only 5 mana total on turn 3 (3 Swamp + 2 Mountain < 6)

        // Turn 1: cast Mutated Cultist removing 4 loyalty counters, but cast no further spells this turn
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Mutated Cultist");
        addTarget(playerA, "Ajani Goldmane"); // remove all 4 loyalty counters
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);

        // Turn 3: the "this turn" cost reduction must have expired (5 mana cannot cast {4}{R}{R} Shivan Dragon)
        checkPlayableAbility("cost reduction expired on later turn", 3, PhaseStep.PRECOMBAT_MAIN, playerA, "Cast Shivan Dragon", false);

        setStrictChooseMode(true);
        setStopAt(3, PhaseStep.PRECOMBAT_MAIN);
        execute();

        assertGraveyardCount(playerA, "Ajani Goldmane", 1);
        assertPermanentCount(playerA, "Mutated Cultist", 1);
        assertHandCount(playerA, "Shivan Dragon", 1);
    }
}
