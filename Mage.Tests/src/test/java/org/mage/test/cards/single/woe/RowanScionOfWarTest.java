package org.mage.test.cards.single.woe;

import mage.constants.PhaseStep;
import mage.constants.Zone;
import org.junit.Test;
import org.mage.test.player.TestPlayer;
import org.mage.test.serverside.base.CardTestPlayerBase;

/**
 * @author JayDi85
 */
public class RowanScionOfWarTest extends CardTestPlayerBase {

    @Test
    public void test_ReducesBlackSpellCost() {
        // {T}: Spells you cast this turn that are black and/or red cost {X} less to cast, where X is the amount
        // of life you lost this turn. Activate only as a sorcery.
        addCard(Zone.BATTLEFIELD, playerA, "Rowan, Scion of War");
        // Lightning Bolt deals 3 damage to any target.
        addCard(Zone.HAND, playerA, "Lightning Bolt"); // {R}
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 1);
        //
        addCard(Zone.HAND, playerA, "Bog Wraith"); // {3}{B}, reduced by {3} to {B}
        addCard(Zone.BATTLEFIELD, playerA, "Swamp", 1);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Lightning Bolt", playerA);
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);
        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Spells you cast this turn");
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Bog Wraith");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertLife(playerA, 20 - 3);
        assertPermanentCount(playerA, "Bog Wraith", 1);
        assertTappedCount("Swamp", true, 1);
    }

    @Test
    public void test_ReducesRedSpellCost() {
        // {T}: Spells you cast this turn that are black and/or red cost {X} less to cast, where X is the amount
        // of life you lost this turn. Activate only as a sorcery.
        addCard(Zone.BATTLEFIELD, playerA, "Rowan, Scion of War");
        // Lightning Bolt deals 3 damage to any target.
        addCard(Zone.HAND, playerA, "Lightning Bolt"); // {R}
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 1);
        //
        addCard(Zone.HAND, playerA, "Hill Giant"); // {3}{R}, reduced by {3} to {R}
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 1);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Lightning Bolt", playerA);
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);
        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Spells you cast this turn");
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Hill Giant");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertLife(playerA, 20 - 3);
        assertPermanentCount(playerA, "Hill Giant", 1);
        assertTappedCount("Mountain", true, 1 + 1);
    }

    @Test
    public void test_BlackAndRedSpell_ReducedOnce() {
        // {T}: Spells you cast this turn that are black and/or red cost {X} less to cast, where X is the amount
        // of life you lost this turn. Activate only as a sorcery.
        addCard(Zone.BATTLEFIELD, playerA, "Rowan, Scion of War");
        // Shock deals 2 damage to any target.
        addCard(Zone.HAND, playerA, "Shock"); // {R}
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 1);
        //
        addCard(Zone.HAND, playerA, "Rakdos Ragemutt"); // {3}{B}{R}, reduced once by {2} to {1}{B}{R}
        addCard(Zone.BATTLEFIELD, playerA, "Swamp", 1);
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 1);
        addCard(Zone.HAND, playerA, "Wastes"); // remaining {1}

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Shock", playerA);
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);
        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Spells you cast this turn");
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);
        checkPlayableAbility(
                "black and red spell reduced once, still needs {1}{B}{R}",
                1, PhaseStep.PRECOMBAT_MAIN, playerA, "Cast Rakdos Ragemutt", false
        );
        playLand(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Wastes");
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Rakdos Ragemutt");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertLife(playerA, 20 - 2);
        assertPermanentCount(playerA, "Rakdos Ragemutt", 1);
        assertTapped("Wastes", true);
    }

    @Test
    public void test_DoesNotReduceNonBlackNonRedSpell() {
        // {T}: Spells you cast this turn that are black and/or red cost {X} less to cast, where X is the amount
        // of life you lost this turn. Activate only as a sorcery.
        addCard(Zone.BATTLEFIELD, playerA, "Rowan, Scion of War");
        // Lightning Bolt deals 3 damage to any target.
        addCard(Zone.HAND, playerA, "Lightning Bolt"); // {R}
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 1);
        //
        addCard(Zone.HAND, playerA, "Air Elemental"); // {3}{U}{U} blue spell
        addCard(Zone.BATTLEFIELD, playerA, "Island", 2);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Lightning Bolt", playerA);
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);
        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Spells you cast this turn");
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);
        checkPlayableAbility(
                "blue spell not reduced by Rowan",
                1, PhaseStep.PRECOMBAT_MAIN, playerA, "Cast Air Elemental", false
        );

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertLife(playerA, 20 - 3);
        assertHandCount(playerA, "Air Elemental", 1);
    }

    @Test
    public void test_DoesNotReduceColorlessSpell() {
        // {T}: Spells you cast this turn that are black and/or red cost {X} less to cast, where X is the amount
        // of life you lost this turn. Activate only as a sorcery.
        addCard(Zone.BATTLEFIELD, playerA, "Rowan, Scion of War");
        // Lightning Bolt deals 3 damage to any target.
        addCard(Zone.HAND, playerA, "Lightning Bolt"); // {R}
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 1);
        //
        addCard(Zone.HAND, playerA, "Juggernaut"); // {4} colorless artifact creature
        addCard(Zone.BATTLEFIELD, playerA, "Wastes", 1);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Lightning Bolt", playerA);
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);
        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Spells you cast this turn");
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);
        checkPlayableAbility(
                "colorless spell not reduced by Rowan",
                1, PhaseStep.PRECOMBAT_MAIN, playerA, "Cast Juggernaut", false
        );

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertLife(playerA, 20 - 3);
        assertHandCount(playerA, "Juggernaut", 1);
    }

    @Test
    public void test_DoesNotReduceDevoidRedSpell() {
        // {T}: Spells you cast this turn that are black and/or red cost {X} less to cast, where X is the amount
        // of life you lost this turn. Activate only as a sorcery.
        addCard(Zone.BATTLEFIELD, playerA, "Rowan, Scion of War");
        // Shock deals 2 damage to any target.
        addCard(Zone.HAND, playerA, "Shock"); // {R}
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 1);
        //
        // Devoid (This card has no color.)
        addCard(Zone.HAND, playerA, "Vile Aggregate"); // {2}{R} colorless due to devoid
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 1);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Shock", playerA);
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);
        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Spells you cast this turn");
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);
        checkPlayableAbility(
                "devoid spell with {R} in mana cost is colorless and not reduced",
                1, PhaseStep.PRECOMBAT_MAIN, playerA, "Cast Vile Aggregate", false
        );

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertLife(playerA, 20 - 2);
        assertHandCount(playerA, "Vile Aggregate", 1);
    }

    @Test
    public void test_SplitCard_ReducesOnlyRedHalf() {
        // {T}: Spells you cast this turn that are black and/or red cost {X} less to cast, where X is the amount
        // of life you lost this turn. Activate only as a sorcery.
        addCard(Zone.BATTLEFIELD, playerA, "Rowan, Scion of War");
        // Shock deals 2 damage to any target.
        addCard(Zone.HAND, playerA, "Shock"); // {R}
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 1);
        //
        // Fire {1}{R}: Fire deals 2 damage divided as you choose among one or two targets.
        // Ice {1}{U}: Tap target permanent. Draw a card.
        addCard(Zone.HAND, playerA, "Fire // Ice");
        addCard(Zone.BATTLEFIELD, playerA, "Island", 1); // only {U} — not enough for Ice ({1}{U})
        addCard(Zone.HAND, playerA, "Mountain"); // played after checking Ice; {R} is enough for Fire

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Shock", playerA);
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);
        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Spells you cast this turn");
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);
        checkPlayableAbility(
                "blue half Ice not reduced by Rowan",
                1, PhaseStep.PRECOMBAT_MAIN, playerA, "Cast Ice", false
        );
        playLand(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Mountain");
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Fire");
        addTargetAmount(playerA, playerB, 2); // deal 2 damage to playerB

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertLife(playerA, 20 - 2);
        assertLife(playerB, 20 - 2);
        assertTappedCount("Island", true, 0);
        assertTappedCount("Mountain", true, 1 + 1);
    }

    @Test
    public void test_DoesNotReduceColoredMana() {
        // Rowan, Scion of War:
        // Rowan's activated ability can't reduce the amount of colored mana you pay for a spell. It
        // reduces only the generic mana component of that cost.
        // (2023-09-01)

        // {T}: Spells you cast this turn that are black and/or red cost {X} less to cast, where X is the amount
        // of life you lost this turn. Activate only as a sorcery.
        addCard(Zone.BATTLEFIELD, playerA, "Rowan, Scion of War");
        // Lightning Bolt deals 3 damage to any target.
        addCard(Zone.HAND, playerA, "Lightning Bolt", 2); // {R} each, 6 life lost total
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 2);
        //
        addCard(Zone.HAND, playerA, "Hill Giant"); // {3}{R}, colored {R} still required
        addCard(Zone.HAND, playerA, "Mountain"); // played after playable check

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Lightning Bolt", playerA);
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Lightning Bolt", playerA);
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);
        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Spells you cast this turn");
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);
        checkPlayableAbility(
                "colored mana {R} cannot be reduced even with {6} discount",
                1, PhaseStep.PRECOMBAT_MAIN, playerA, "Cast Hill Giant", false
        );
        playLand(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Mountain");
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Hill Giant");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertLife(playerA, 20 - 3 - 3);
        assertPermanentCount(playerA, "Hill Giant", 1);
    }

    @Test
    public void test_LifeGainedDoesNotOffsetLifeLost() {
        // Rowan, Scion of War:
        // Rowan's activated ability counts the total amount of life you lost without taking into account
        // any life you gained during that turn. For example, if you gained 3 life and lost 3 life
        // earlier in the turn, the cost of black and/or red spells you cast this turn will be reduced
        // by {3}.
        // (2023-09-01)

        // {T}: Spells you cast this turn that are black and/or red cost {X} less to cast, where X is the amount
        // of life you lost this turn. Activate only as a sorcery.
        addCard(Zone.BATTLEFIELD, playerA, "Rowan, Scion of War");
        // You gain 5 life.
        addCard(Zone.HAND, playerA, "Chaplain's Blessing"); // {W}
        addCard(Zone.BATTLEFIELD, playerA, "Plains", 1);
        // Lightning Bolt deals 3 damage to any target.
        addCard(Zone.HAND, playerA, "Lightning Bolt"); // {R}
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 1);
        //
        addCard(Zone.HAND, playerA, "Hill Giant"); // {3}{R}, still reduced by {3} despite net life gain
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 1);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Chaplain's Blessing");
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Lightning Bolt", playerA);
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);
        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Spells you cast this turn");
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Hill Giant");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertLife(playerA, 20 + 5 - 3);
        assertPermanentCount(playerA, "Hill Giant", 1);
    }

    @Test
    public void test_LifeLossFromNonDamageEffect() {
        // {T}: Spells you cast this turn that are black and/or red cost {X} less to cast, where X is the amount
        // of life you lost this turn. Activate only as a sorcery.
        addCard(Zone.BATTLEFIELD, playerA, "Rowan, Scion of War");
        // Target player draws two cards and loses 2 life.
        addCard(Zone.HAND, playerA, "Sign in Blood"); // {B}{B}
        addCard(Zone.BATTLEFIELD, playerA, "Swamp", 2);
        //
        addCard(Zone.HAND, playerA, "Scathe Zombies"); // {2}{B}, reduced by {2} to {B}
        addCard(Zone.BATTLEFIELD, playerA, "Swamp", 1);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Sign in Blood", playerA);
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);
        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Spells you cast this turn");
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Scathe Zombies");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertLife(playerA, 20 - 2);
        assertPermanentCount(playerA, "Scathe Zombies", 1);
    }

    @Test
    public void test_DoesNotChangeManaValue() {
        // Rowan, Scion of War:
        // Rowan's activated ability doesn't change the mana cost or mana value of any spell. It changes
        // only the total cost you pay.
        // (2023-09-01)

        // {T}: Spells you cast this turn that are black and/or red cost {X} less to cast, where X is the amount
        // of life you lost this turn. Activate only as a sorcery.
        addCard(Zone.BATTLEFIELD, playerA, "Rowan, Scion of War");
        // Lightning Bolt deals 3 damage to any target.
        addCard(Zone.HAND, playerA, "Lightning Bolt"); // {R}
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 1);
        addCard(Zone.HAND, playerA, "Hill Giant"); // {3}{R}, mana value 4 even when cast for {R}
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 1);
        //
        // Counter target spell with mana value 4 or greater.
        addCard(Zone.HAND, playerB, "Disdainful Stroke"); // {1}{U}
        addCard(Zone.BATTLEFIELD, playerB, "Island", 2);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Lightning Bolt", playerA);
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);
        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Spells you cast this turn");
        castSpell(1, PhaseStep.POSTCOMBAT_MAIN, playerA, "Hill Giant");
        castSpell(1, PhaseStep.POSTCOMBAT_MAIN, playerB, "Disdainful Stroke", "Hill Giant", "Hill Giant");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertPermanentCount(playerA, "Hill Giant", 0);
        assertGraveyardCount(playerA, "Hill Giant", 1);
    }

    @Test
    public void test_OpponentLifeLostDoesNotCount() {
        // {T}: Spells you cast this turn that are black and/or red cost {X} less to cast, where X is the amount
        // of life you lost this turn. Activate only as a sorcery.
        addCard(Zone.BATTLEFIELD, playerA, "Rowan, Scion of War");
        // Lightning Bolt deals 3 damage to any target.
        addCard(Zone.HAND, playerA, "Lightning Bolt"); // {R}
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 1);
        //
        addCard(Zone.HAND, playerA, "Hill Giant"); // {3}{R}
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 1);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Lightning Bolt", playerB);
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);
        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Spells you cast this turn");
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);
        checkPlayableAbility(
                "opponent's life loss gives no discount",
                1, PhaseStep.PRECOMBAT_MAIN, playerA, "Cast Hill Giant", false
        );

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertLife(playerA, 20);
        assertLife(playerB, 20 - 3);
        assertHandCount(playerA, "Hill Giant", 1);
    }

    @Test
    public void test_DoesNotReduceOpponentSpells() {
        // {T}: Spells you cast this turn that are black and/or red cost {X} less to cast, where X is the amount
        // of life you lost this turn. Activate only as a sorcery.
        addCard(Zone.BATTLEFIELD, playerA, "Rowan, Scion of War");
        // Lightning Bolt deals 3 damage to any target.
        addCard(Zone.HAND, playerA, "Lightning Bolt"); // {R}
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 1);
        //
        // Searing Spear deals 3 damage to any target.
        addCard(Zone.HAND, playerB, "Searing Spear"); // {1}{R}
        addCard(Zone.BATTLEFIELD, playerB, "Mountain", 1); // only {R}, not enough without discount

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Lightning Bolt", playerA);
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);
        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Spells you cast this turn");
        checkPlayableAbility(
                "opponent's red spell not reduced by Rowan",
                1, PhaseStep.BEGIN_COMBAT, playerB, "Cast Searing Spear", false
        );

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        assertLife(playerA, 20 - 3);
        assertHandCount(playerB, "Searing Spear", 1);
    }

    @Test
    public void test_DoesNotReduceActivatedAbilityCost() {
        // {T}: Spells you cast this turn that are black and/or red cost {X} less to cast, where X is the amount
        // of life you lost this turn. Activate only as a sorcery.
        addCard(Zone.BATTLEFIELD, playerA, "Rowan, Scion of War");
        // Lightning Bolt deals 3 damage to any target.
        addCard(Zone.HAND, playerA, "Lightning Bolt"); // {R}
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 1);
        //
        // {1}{R}: Shivan Hellkite deals 1 damage to any target.
        addCard(Zone.BATTLEFIELD, playerA, "Shivan Hellkite");
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 1); // only {R}, not enough for {1}{R}

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Lightning Bolt", playerA);
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);
        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Spells you cast this turn");
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);
        checkPlayableAbility(
                "activated ability of red creature not reduced by Rowan",
                1, PhaseStep.PRECOMBAT_MAIN, playerA, "{1}{R}:", false
        );

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertLife(playerA, 20 - 3);
        assertLife(playerB, 20);
    }

    @Test
    public void test_AppliesToMultipleSpellsSameTurn() {
        // {T}: Spells you cast this turn that are black and/or red cost {X} less to cast, where X is the amount
        // of life you lost this turn. Activate only as a sorcery.
        addCard(Zone.BATTLEFIELD, playerA, "Rowan, Scion of War");
        // Lightning Bolt deals 3 damage to any target.
        addCard(Zone.HAND, playerA, "Lightning Bolt"); // {R}
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 1);
        //
        addCard(Zone.HAND, playerA, "Hill Giant"); // {3}{R}, reduced to {R}
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 1);
        addCard(Zone.HAND, playerA, "Bog Wraith"); // {3}{B}, also reduced to {B}
        addCard(Zone.BATTLEFIELD, playerA, "Swamp", 1);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Lightning Bolt", playerA);
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);
        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Spells you cast this turn");
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Hill Giant");
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Bog Wraith");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertLife(playerA, 20 - 3);
        assertPermanentCount(playerA, "Hill Giant", 1);
        assertPermanentCount(playerA, "Bog Wraith", 1);
    }

    @Test
    public void test_EndsAtEndOfTurn() {
        // {T}: Spells you cast this turn that are black and/or red cost {X} less to cast, where X is the amount
        // of life you lost this turn. Activate only as a sorcery.
        addCard(Zone.BATTLEFIELD, playerA, "Rowan, Scion of War");
        // Lightning Bolt deals 3 damage to any target.
        addCard(Zone.HAND, playerA, "Lightning Bolt"); // {R}
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 1);
        //
        addCard(Zone.HAND, playerA, "Hill Giant"); // {3}{R}

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Lightning Bolt", playerA);
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);
        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Spells you cast this turn");

        checkPlayableAbility(
                "cost reduction ended at end of turn 1",
                3, PhaseStep.PRECOMBAT_MAIN, playerA, "Cast Hill Giant", false
        );

        setStrictChooseMode(true);
        setStopAt(3, PhaseStep.BEGIN_COMBAT);
        execute();

        assertLife(playerA, 20 - 3);
        assertHandCount(playerA, "Hill Giant", 1);
    }

    @Test
    public void test_PersistsAfterRowanLeavesBattlefield() {
        // {T}: Spells you cast this turn that are black and/or red cost {X} less to cast, where X is the amount
        // of life you lost this turn. Activate only as a sorcery.
        addCard(Zone.BATTLEFIELD, playerA, "Rowan, Scion of War"); // 4/2
        // Lightning Bolt deals 3 damage to any target.
        addCard(Zone.HAND, playerA, "Lightning Bolt"); // {R}
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 1);
        addCard(Zone.HAND, playerA, "Hill Giant"); // {3}{R}, reduced to {R}
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 1);
        //
        // Lightning Bolt deals 3 damage to any target.
        addCard(Zone.HAND, playerB, "Lightning Bolt"); // {R}, destroys Rowan
        addCard(Zone.BATTLEFIELD, playerB, "Mountain", 1);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Lightning Bolt", playerA);
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);
        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Spells you cast this turn");
        castSpell(1, PhaseStep.BEGIN_COMBAT, playerB, "Lightning Bolt", "Rowan, Scion of War");
        checkPermanentCount(
                "Rowan already left battlefield",
                1, PhaseStep.POSTCOMBAT_MAIN, playerA, "Rowan, Scion of War", 0
        );
        castSpell(1, PhaseStep.POSTCOMBAT_MAIN, playerA, "Hill Giant");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertGraveyardCount(playerA, "Rowan, Scion of War", 1);
        assertPermanentCount(playerA, "Hill Giant", 1);
    }

    @Test
    public void test_ActivateOnlyAsSorcery() {
        // {T}: Spells you cast this turn that are black and/or red cost {X} less to cast, where X is the amount
        // of life you lost this turn. Activate only as a sorcery.
        addCard(Zone.BATTLEFIELD, playerA, "Rowan, Scion of War");
        // Lightning Bolt deals 3 damage to any target.
        addCard(Zone.HAND, playerA, "Lightning Bolt"); // {R}
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 1);

        checkPlayableAbility(
                "cannot activate during upkeep",
                1, PhaseStep.UPKEEP, playerA, "{T}: Spells you cast this turn", false
        );
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Lightning Bolt", playerA);
        checkPlayableAbility(
                "cannot activate with spell on stack",
                1, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Spells you cast this turn", false
        );
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);
        checkPlayableAbility(
                "can activate during own main phase with empty stack",
                1, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Spells you cast this turn", true
        );
        checkPlayableAbility(
                "cannot activate during opponent's main phase",
                2, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Spells you cast this turn", false
        );

        setStrictChooseMode(true);
        setStopAt(2, PhaseStep.BEGIN_COMBAT);
        execute();

        assertLife(playerA, 20 - 3);
    }

    @Test
    public void test_MultipleActivationsStack() {
        // {T}: Spells you cast this turn that are black and/or red cost {X} less to cast, where X is the amount
        // of life you lost this turn. Activate only as a sorcery.
        addCard(Zone.BATTLEFIELD, playerA, "Rowan, Scion of War");
        // Lightning Bolt deals 3 damage to any target.
        addCard(Zone.HAND, playerA, "Lightning Bolt"); // {R}
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 1);
        // Untap target permanent.
        addCard(Zone.HAND, playerA, "Burst of Energy"); // {W}
        addCard(Zone.BATTLEFIELD, playerA, "Plains", 1);
        //
        // Each opponent loses X life. You gain life equal to the life lost this way.
        addCard(Zone.HAND, playerA, "Exsanguinate"); // {X}{B}{B}, {3} + {3} = {6} discount
        addCard(Zone.BATTLEFIELD, playerA, "Swamp", 2);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Lightning Bolt", playerA);
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);
        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Spells you cast this turn");
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Burst of Energy", "Rowan, Scion of War");
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);
        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Spells you cast this turn");
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Exsanguinate");
        setChoice(playerA, "X=6"); // {6}{B}{B} reduced by {3} + {3} to {B}{B}

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertLife(playerB, 20 - 6);
        assertLife(playerA, 20 - 3 + 6);
    }

    @Test
    public void test_ReducesCostIncrease() {
        // {T}: Spells you cast this turn that are black and/or red cost {X} less to cast, where X is the amount
        // of life you lost this turn. Activate only as a sorcery.
        addCard(Zone.BATTLEFIELD, playerA, "Rowan, Scion of War");
        // Lightning Bolt deals 3 damage to any target.
        addCard(Zone.HAND, playerA, "Lightning Bolt"); // {R} + {1} from Thalia
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 2);
        // Blaze deals X damage to any target.
        addCard(Zone.HAND, playerA, "Blaze"); // {X}{R} + {1} from Thalia, X=2 -> {3}{R} reduced by {3} to {R}
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 1);
        //
        // Noncreature spells cost {1} more to cast.
        addCard(Zone.BATTLEFIELD, playerB, "Thalia, Guardian of Thraben");

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Lightning Bolt", playerA);
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);
        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Spells you cast this turn");
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Blaze", playerB);
        setChoice(playerA, "X=2"); // {2}{R} + {1} tax - {3} discount = {R}

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertLife(playerA, 20 - 3);
        assertLife(playerB, 20 - 2);
        assertTappedCount("Mountain", true, 2 + 1);
    }

    @Test
    public void test_XSpell_Black_Exsanguinate() {
        // {T}: Spells you cast this turn that are black and/or red cost {X} less to cast, where X is the amount
        // of life you lost this turn. Activate only as a sorcery.
        addCard(Zone.BATTLEFIELD, playerA, "Rowan, Scion of War");
        // Lightning Bolt deals 3 damage to any target.
        addCard(Zone.HAND, playerA, "Lightning Bolt"); // {R}
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 1);
        // Shock deals 2 damage to any target.
        addCard(Zone.HAND, playerA, "Shock"); // {R}
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 1);
        //
        // Each opponent loses X life. You gain life equal to the life lost this way.
        addCard(Zone.HAND, playerA, "Exsanguinate"); // {X}{B}{B}
        addCard(Zone.BATTLEFIELD, playerA, "Swamp", 2); // only {B}{B}

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Lightning Bolt", playerA);
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Shock", playerA);
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);
        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Spells you cast this turn");
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Exsanguinate");
        setChoice(playerA, "X=5"); // {5}{B}{B} reduced by {5} to {B}{B}

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertLife(playerB, 20 - 5);
        assertLife(playerA, 20 - 3 - 2 + 5);
    }

    @Test
    public void test_XSpell_Red_Blaze_DiscountPlusMana() {
        // {T}: Spells you cast this turn that are black and/or red cost {X} less to cast, where X is the amount
        // of life you lost this turn. Activate only as a sorcery.
        addCard(Zone.BATTLEFIELD, playerA, "Rowan, Scion of War");
        // Lightning Bolt deals 3 damage to any target.
        addCard(Zone.HAND, playerA, "Lightning Bolt"); // {R}
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 1);
        //
        // Blaze deals X damage to any target.
        addCard(Zone.HAND, playerA, "Blaze"); // {X}{R}
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 3); // {2}{R} remaining after {3} discount for X=5

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Lightning Bolt", playerA);
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);
        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Spells you cast this turn");
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Blaze", playerB);
        setChoice(playerA, "X=5"); // {5}{R} reduced by {3} to {2}{R}

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertLife(playerA, 20 - 3);
        assertLife(playerB, 20 - 5);
        assertTappedCount("Mountain", true, 1 + 3);
    }

    @Test
    public void test_XSpell_MultipleX_CrackleWithPower() {
        // {T}: Spells you cast this turn that are black and/or red cost {X} less to cast, where X is the amount
        // of life you lost this turn. Activate only as a sorcery.
        addCard(Zone.BATTLEFIELD, playerA, "Rowan, Scion of War");
        // Lightning Bolt deals 3 damage to any target.
        addCard(Zone.HAND, playerA, "Lightning Bolt", 2); // {R} each, 6 life lost total
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 2);
        //
        // Crackle with Power deals five times X damage to each of up to X targets.
        addCard(Zone.HAND, playerA, "Crackle with Power"); // {X}{X}{X}{R}{R}
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 2); // only {R}{R}

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Lightning Bolt", playerA);
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Lightning Bolt", playerA);
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);
        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Spells you cast this turn");
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Crackle with Power");
        setChoice(playerA, "X=2"); // {2}{2}{2}{R}{R} = {6}{R}{R}, reduced by {6} to {R}{R}
        addTarget(playerA, playerB); // 1st target
        addTarget(playerA, TestPlayer.TARGET_SKIP); // stop at 1 of up to 2 targets

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertLife(playerA, 20 - 3 - 3);
        assertLife(playerB, 20 - 5 * 2);
    }

    @Test
    public void test_XSpell_FixedGenericAndX_DiabolicRevelation() {
        // {T}: Spells you cast this turn that are black and/or red cost {X} less to cast, where X is the amount
        // of life you lost this turn. Activate only as a sorcery.
        addCard(Zone.BATTLEFIELD, playerA, "Rowan, Scion of War");
        // Lightning Bolt deals 3 damage to any target.
        addCard(Zone.HAND, playerA, "Lightning Bolt", 2); // {R} each, 6 life lost total
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 2);
        //
        // Search your library for up to X cards, put those cards into your hand, then shuffle.
        addCard(Zone.HAND, playerA, "Diabolic Revelation"); // {X}{3}{B}{B}
        addCard(Zone.BATTLEFIELD, playerA, "Swamp", 2); // only {B}{B}
        //
        addCard(Zone.LIBRARY, playerA, "Grizzly Bears");
        addCard(Zone.LIBRARY, playerA, "Hill Giant");
        addCard(Zone.LIBRARY, playerA, "Bog Wraith");

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Lightning Bolt", playerA);
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Lightning Bolt", playerA);
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);
        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Spells you cast this turn");
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Diabolic Revelation");
        setChoice(playerA, "X=3"); // {3}{3}{B}{B} = {6}{B}{B}, reduced by {6} to {B}{B}
        addTarget(playerA, "Grizzly Bears^Hill Giant^Bog Wraith"); // 3 searched cards

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertLife(playerA, 20 - 3 - 3);
        assertHandCount(playerA, "Grizzly Bears", 1);
        assertHandCount(playerA, "Hill Giant", 1);
        assertHandCount(playerA, "Bog Wraith", 1);
    }

    @Test
    public void test_XSpell_MinXOne_MulticolorBlackBlue_MindGrind() {
        skipInitShuffling();

        // {T}: Spells you cast this turn that are black and/or red cost {X} less to cast, where X is the amount
        // of life you lost this turn. Activate only as a sorcery.
        addCard(Zone.BATTLEFIELD, playerA, "Rowan, Scion of War");
        // Lightning Bolt deals 3 damage to any target.
        addCard(Zone.HAND, playerA, "Lightning Bolt"); // {R}
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 1);
        //
        // Each opponent reveals cards from the top of their library until they reveal X land cards,
        // then puts all cards revealed this way into their graveyard. X can't be 0.
        addCard(Zone.HAND, playerA, "Mind Grind"); // {X}{U}{B}, black and blue, min X = 1
        addCard(Zone.BATTLEFIELD, playerA, "Island", 1);
        addCard(Zone.BATTLEFIELD, playerA, "Swamp", 1);
        //
        addCard(Zone.LIBRARY, playerB, "Plains", 3); // top 3 lands to reveal

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Lightning Bolt", playerA);
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);
        checkPlayableAbility(
                "Mind Grind not playable with only {U}{B} before discount (X can't be 0)",
                1, PhaseStep.PRECOMBAT_MAIN, playerA, "Cast Mind Grind", false
        );
        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Spells you cast this turn");
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Mind Grind");
        setChoice(playerA, "X=3"); // {3}{U}{B} reduced by {3} to {U}{B}

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertLife(playerA, 20 - 3);
        assertGraveyardCount(playerB, "Plains", 3);
    }

    @Test
    public void test_XSpell_FromGraveyard_Aftermath_Ribbons() {
        // {T}: Spells you cast this turn that are black and/or red cost {X} less to cast, where X is the amount
        // of life you lost this turn. Activate only as a sorcery.
        addCard(Zone.BATTLEFIELD, playerA, "Rowan, Scion of War");
        // Lightning Bolt deals 3 damage to any target.
        addCard(Zone.HAND, playerA, "Lightning Bolt"); // {R}
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 1);
        //
        // Ribbons {X}{B}{B}: Aftermath. Each opponent loses X life.
        addCard(Zone.GRAVEYARD, playerA, "Cut // Ribbons");
        addCard(Zone.BATTLEFIELD, playerA, "Swamp", 2); // only {B}{B}

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Lightning Bolt", playerA);
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);
        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Spells you cast this turn");
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Ribbons");
        setChoice(playerA, "X=3"); // {3}{B}{B} reduced by {3} to {B}{B}

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertLife(playerA, 20 - 3);
        assertLife(playerB, 20 - 3);
        assertExileCount(playerA, "Cut // Ribbons", 1);
    }

    @Test
    public void test_LifeLostAfterActivationDoesNotIncreaseDiscount() {
        // Rowan, Scion of War:
        // The value of X is determined only once, at the time Rowan, Scion of War's activated ability
        // resolves.
        // (2023-09-01)

        // {T}: Spells you cast this turn that are black and/or red cost {X} less to cast, where X is the amount
        // of life you lost this turn. Activate only as a sorcery.
        addCard(Zone.BATTLEFIELD, playerA, "Rowan, Scion of War");
        // Shock deals 2 damage to any target.
        addCard(Zone.HAND, playerA, "Shock"); // {R}, 2 life lost before Rowan resolves
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 1);
        // Lightning Bolt deals 3 damage to any target.
        addCard(Zone.HAND, playerA, "Lightning Bolt"); // {R}, 3 more life lost after Rowan resolves
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 1);
        //
        addCard(Zone.HAND, playerA, "Hill Giant"); // {3}{R}, reduced only by {2} to {1}{R}
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 1);
        addCard(Zone.HAND, playerA, "Wastes"); // remaining {1}, played after playable check

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Shock", playerA);
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);
        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Spells you cast this turn");
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Lightning Bolt", playerA);
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);
        checkPlayableAbility(
                "life lost after Rowan resolves must not increase discount beyond {2}",
                1, PhaseStep.PRECOMBAT_MAIN, playerA, "Cast Hill Giant", false
        );
        playLand(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Wastes");
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Hill Giant");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertLife(playerA, 20 - 2 - 3);
        assertPermanentCount(playerA, "Hill Giant", 1);
        assertTapped("Wastes", true);
    }

    @Test
    public void test_ZeroLifeLostAtActivation_LaterLifeLossGivesNoDiscount() {
        // {T}: Spells you cast this turn that are black and/or red cost {X} less to cast, where X is the amount
        // of life you lost this turn. Activate only as a sorcery.
        addCard(Zone.BATTLEFIELD, playerA, "Rowan, Scion of War");
        // Lightning Bolt deals 3 damage to any target.
        addCard(Zone.HAND, playerA, "Lightning Bolt"); // {R}, cast after Rowan resolves
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 1);
        //
        addCard(Zone.HAND, playerA, "Hill Giant"); // {3}{R}, no reduction (X was 0 on resolution)
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 1);

        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Spells you cast this turn");
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Lightning Bolt", playerA);
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);
        checkPlayableAbility(
                "Rowan resolved with 0 life lost, so later life loss gives no discount",
                1, PhaseStep.PRECOMBAT_MAIN, playerA, "Cast Hill Giant", false
        );

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertLife(playerA, 20 - 3);
        assertHandCount(playerA, "Hill Giant", 1);
    }

    @Test
    public void test_MultipleActivations_EachLocksLifeLostAtResolution() {
        // {T}: Spells you cast this turn that are black and/or red cost {X} less to cast, where X is the amount
        // of life you lost this turn. Activate only as a sorcery.
        addCard(Zone.BATTLEFIELD, playerA, "Rowan, Scion of War");
        // Shock deals 2 damage to any target.
        addCard(Zone.HAND, playerA, "Shock"); // {R}, 2 life lost before 1st activation
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 1);
        // Lightning Bolt deals 3 damage to any target.
        addCard(Zone.HAND, playerA, "Lightning Bolt"); // {R}, 3 more life lost before 2nd activation (5 total)
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 1);
        // Untap target permanent.
        addCard(Zone.HAND, playerA, "Burst of Energy"); // {W}
        addCard(Zone.BATTLEFIELD, playerA, "Plains", 1);
        //
        // Searing Wind deals 10 damage to any target.
        addCard(Zone.HAND, playerA, "Searing Wind"); // {8}{R}, reduced by {2} + {5} = {7} to {1}{R}
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 1);
        addCard(Zone.HAND, playerA, "Wastes"); // remaining {1}, played after playable check

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Shock", playerA);
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);
        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Spells you cast this turn");
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Lightning Bolt", playerA);
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Burst of Energy", "Rowan, Scion of War");
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);
        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Spells you cast this turn");
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);
        checkPlayableAbility(
                "total discount must be {2} + {5} = {7}, not {5} + {5} = {10}",
                1, PhaseStep.PRECOMBAT_MAIN, playerA, "Cast Searing Wind", false
        );
        playLand(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Wastes");
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Searing Wind", playerB);

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertLife(playerA, 20 - 2 - 3);
        assertLife(playerB, 20 - 10);
        assertTapped("Wastes", true);
    }
}
