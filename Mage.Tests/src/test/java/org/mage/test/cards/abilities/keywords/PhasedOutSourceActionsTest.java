package org.mage.test.cards.abilities.keywords;

import mage.constants.PhaseStep;
import mage.constants.Zone;
import mage.counters.CounterType;
import mage.game.permanent.Permanent;
import org.junit.Assert;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestPlayerBase;

/**
 * @author DarioBarrabinoDev
 */
public class PhasedOutSourceActionsTest extends CardTestPlayerBase {

    @Test
    public void test_RemoveCounters() {
        // Vanishing 2 (This creature enters with two time counters on it. At the beginning of your upkeep, remove a
        // time counter from it. When the last is removed, sacrifice it.)
        addCard(Zone.BATTLEFIELD, playerA, "Keldon Marauders"); // 3/3
        // Target artifact, creature, or land phases out.
        addCard(Zone.HAND, playerA, "Reality Ripple"); // {1}{U}
        addCard(Zone.BATTLEFIELD, playerA, "Island", 2);

        addCounters(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Keldon Marauders", CounterType.TIME, 3); // 1 + 3 counters
        castSpell(3, PhaseStep.UPKEEP, playerA, "Reality Ripple", "Keldon Marauders");

        setStrictChooseMode(true);
        setStopAt(5, PhaseStep.PRECOMBAT_MAIN);
        execute();

        // removed on turn 5 only
        assertCounterCount(playerA, "Keldon Marauders", CounterType.TIME, 3);
    }

    @Test
    public void test_MoveCountersFromSource() {
        // {1}{U}, {T}: Move a +1/+1 counter from this creature onto target creature.
        addCard(Zone.BATTLEFIELD, playerA, "Simic Fluxmage"); // 1/2
        addCard(Zone.BATTLEFIELD, playerA, "Island", 2);
        addCard(Zone.BATTLEFIELD, playerA, "Grizzly Bears"); // 2/2
        // Target artifact, creature, or land phases out.
        addCard(Zone.HAND, playerB, "Reality Ripple"); // {1}{U}
        addCard(Zone.BATTLEFIELD, playerB, "Island", 2);

        addCounters(1, PhaseStep.UPKEEP, playerA, "Simic Fluxmage", CounterType.P1P1, 1);
        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{1}{U}, {T}: Move", "Grizzly Bears");
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerB, "Reality Ripple", "Simic Fluxmage");

        setStrictChooseMode(true);
        setStopAt(3, PhaseStep.PRECOMBAT_MAIN);
        execute();

        assertCounterCount(playerA, "Simic Fluxmage", CounterType.P1P1, 1);
        assertCounterCount(playerA, "Grizzly Bears", CounterType.P1P1, 0);
    }

    @Test
    public void test_Tap() {
        // Discard a card: This creature gains hexproof until end of turn. Tap it.
        addCard(Zone.BATTLEFIELD, playerA, "Dream Trawler"); // 3/5
        addCard(Zone.HAND, playerA, "Swamp");
        // Target artifact, creature, or land phases out.
        addCard(Zone.HAND, playerA, "Reality Ripple"); // {1}{U}
        addCard(Zone.BATTLEFIELD, playerA, "Island", 2);

        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Discard a card");
        setChoice(playerA, "Swamp");
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Reality Ripple", "Dream Trawler");
        runCode("tapped state", 1, PhaseStep.END_TURN, playerA, (info, player, game) -> {
            Permanent permanent = game.getBattlefield().getPhasedOut(playerA.getId()).get(0);
            Assert.assertEquals("Dream Trawler", permanent.getName());
            Assert.assertFalse(permanent.isTapped());
        });

        setStrictChooseMode(true);
        setStopAt(3, PhaseStep.PRECOMBAT_MAIN);
        execute();
    }

    @Test
    public void test_Untap() {
        // {U}: Untap this creature.
        addCard(Zone.BATTLEFIELD, playerA, "Horseshoe Crab"); // 1/3
        addCard(Zone.BATTLEFIELD, playerA, "Island", 1);
        // Target artifact, creature, or land phases out.
        addCard(Zone.HAND, playerA, "Reality Ripple"); // {1}{U}
        addCard(Zone.BATTLEFIELD, playerA, "Island", 2);

        attack(1, playerA, "Horseshoe Crab");
        activateAbility(1, PhaseStep.POSTCOMBAT_MAIN, playerA, "{U}: Untap");
        castSpell(1, PhaseStep.POSTCOMBAT_MAIN, playerA, "Reality Ripple", "Horseshoe Crab");
        runCode("tapped state", 1, PhaseStep.END_TURN, playerA, (info, player, game) -> {
            Permanent permanent = game.getBattlefield().getPhasedOut(playerA.getId()).get(0);
            Assert.assertEquals("Horseshoe Crab", permanent.getName());
            Assert.assertTrue(permanent.isTapped());
        });

        setStrictChooseMode(true);
        setStopAt(3, PhaseStep.PRECOMBAT_MAIN);
        execute();

        assertLife(playerB, 20 - 1);
    }

    @Test
    public void test_Damage() {
        // Indestructible
        // As this creature enters, choose a player.
        // Whenever this creature is dealt damage, it deals that much damage to the chosen player.
        // {T}: This creature deals 1 damage to itself.
        addCard(Zone.HAND, playerA, "Stuffy Doll"); // {5}, 0/1
        addCard(Zone.BATTLEFIELD, playerA, "Island", 5);
        // Target artifact, creature, or land phases out.
        addCard(Zone.HAND, playerA, "Reality Ripple"); // {1}{U}
        addCard(Zone.BATTLEFIELD, playerA, "Island", 2);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Stuffy Doll");
        setChoice(playerA, "PlayerB");
        activateAbility(3, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: ");
        castSpell(3, PhaseStep.PRECOMBAT_MAIN, playerA, "Reality Ripple", "Stuffy Doll");

        setStrictChooseMode(true);
        setStopAt(5, PhaseStep.PRECOMBAT_MAIN);
        execute();

        assertPermanentCount(playerA, "Stuffy Doll", 1);
        assertLife(playerB, 20);
    }

    @Test
    public void test_Fight() {
        // 701.14b
        // If one or both creatures instructed to fight are no longer on the battlefield or are no longer creatures,
        // neither of them fights or deals damage. If one or both creatures are illegal targets for a resolving spell or
        // ability that instructs them to fight, neither of them fights or deals damage.

        // When this creature enters, you may have it fight target creature you don't control.
        addCard(Zone.HAND, playerA, "Affectionate Indrik"); // {5}{G}, 4/4
        addCard(Zone.BATTLEFIELD, playerA, "Forest", 6);
        addCard(Zone.BATTLEFIELD, playerB, "Hill Giant"); // 3/3
        // Target artifact, creature, or land phases out.
        addCard(Zone.HAND, playerB, "Reality Ripple"); // {1}{U}
        addCard(Zone.BATTLEFIELD, playerB, "Island", 2);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Affectionate Indrik");
        addTarget(playerA, "Hill Giant");
        setChoice(playerA, true); // fight
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN, 1); // resolve the creature, keep the trigger
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerB, "Reality Ripple", "Affectionate Indrik");

        setStrictChooseMode(true);
        setStopAt(3, PhaseStep.PRECOMBAT_MAIN);
        execute();

        assertPermanentCount(playerA, "Affectionate Indrik", 1);
        assertPermanentCount(playerB, "Hill Giant", 1);
    }

    @Test
    public void test_Destroy() {
        // Whenever this creature blocks or becomes blocked by a creature with power 1 or less, destroy this creature at
        // end of combat.
        addCard(Zone.BATTLEFIELD, playerA, "Arrogant Bloodlord"); // 4/4
        addCard(Zone.BATTLEFIELD, playerB, "Memnite"); // 1/1
        // Target artifact, creature, or land phases out.
        addCard(Zone.HAND, playerA, "Reality Ripple"); // {1}{U}
        addCard(Zone.BATTLEFIELD, playerA, "Island", 2);

        attack(1, playerA, "Arrogant Bloodlord");
        block(1, playerB, "Memnite", "Arrogant Bloodlord");
        castSpell(1, PhaseStep.DECLARE_BLOCKERS, playerA, "Reality Ripple", "Arrogant Bloodlord");

        setStrictChooseMode(true);
        setStopAt(3, PhaseStep.PRECOMBAT_MAIN);
        execute();

        assertPermanentCount(playerA, "Arrogant Bloodlord", 1);
    }

    @Test
    public void test_Sacrifice() {
        // At the beginning of the end step, sacrifice this creature.
        addCard(Zone.BATTLEFIELD, playerA, "Ball Lightning"); // 6/1
        // Target artifact, creature, or land phases out.
        addCard(Zone.HAND, playerA, "Reality Ripple"); // {1}{U}
        addCard(Zone.BATTLEFIELD, playerA, "Island", 2);

        castSpell(1, PhaseStep.END_TURN, playerA, "Reality Ripple", "Ball Lightning");

        setStrictChooseMode(true);
        setStopAt(3, PhaseStep.PRECOMBAT_MAIN);
        execute();

        assertPermanentCount(playerA, "Ball Lightning", 1);
    }

    @Test
    public void test_Sacrifice_Token() {
        // {T}: Create a token that's a copy of target nonlegendary creature you control, except it has haste. Sacrifice it
        // at the beginning of the next end step.
        addCard(Zone.BATTLEFIELD, playerA, "Kiki-Jiki, Mirror Breaker"); // 2/2
        addCard(Zone.BATTLEFIELD, playerA, "Grizzly Bears"); // 2/2
        // Target artifact, creature, or land phases out.
        addCard(Zone.HAND, playerA, "Reality Ripple"); // {1}{U}
        addCard(Zone.BATTLEFIELD, playerA, "Island", 2);

        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Create", "Grizzly Bears");
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Reality Ripple", "Grizzly Bears[only copy]");

        setStrictChooseMode(true);
        setStopAt(3, PhaseStep.PRECOMBAT_MAIN);
        execute();

        assertTokenCount(playerA, "Grizzly Bears", 1);
    }

    @Test
    public void test_Exile_Token() {
        // Create a token that's a copy of target creature, except it has haste and "At the beginning of the end step, exile
        // this token."
        addCard(Zone.HAND, playerA, "Heat Shimmer"); // {2}{R}
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 3);
        addCard(Zone.BATTLEFIELD, playerA, "Grizzly Bears"); // 2/2
        // Target artifact, creature, or land phases out.
        addCard(Zone.HAND, playerB, "Reality Ripple"); // {1}{U}
        addCard(Zone.BATTLEFIELD, playerB, "Island", 2);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Heat Shimmer", "Grizzly Bears");
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerB, "Reality Ripple", "Grizzly Bears[only copy]");

        setStrictChooseMode(true);
        setStopAt(3, PhaseStep.PRECOMBAT_MAIN);
        execute();

        assertTokenCount(playerA, "Grizzly Bears", 1);
    }

    @Test
    public void test_ReturnToHand_Mutated() {
        // At the beginning of the end step, return this creature to its owner's hand.
        addCard(Zone.BATTLEFIELD, playerA, "Viashino Sandstalker"); // 4/2
        // Mutate {3}{R}
        addCard(Zone.HAND, playerA, "Cloudpiercer"); // {4}{R}, 5/4
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 4);
        // Target artifact, creature, or land phases out.
        addCard(Zone.HAND, playerB, "Reality Ripple"); // {1}{U}
        addCard(Zone.BATTLEFIELD, playerB, "Island", 2);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Cloudpiercer using Mutate", "Viashino Sandstalker");
        setChoice(playerA, false); // on top
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);
        castSpell(1, PhaseStep.END_TURN, playerB, "Reality Ripple", "Cloudpiercer");

        setStrictChooseMode(true);
        setStopAt(3, PhaseStep.PRECOMBAT_MAIN);
        execute();

        assertPermanentCount(playerA, "Cloudpiercer", 1);
        assertHandCount(playerA, "Cloudpiercer", 0);
        assertHandCount(playerA, "Viashino Sandstalker", 0);
    }

    @Test
    public void test_ExileAndReturn_NextEndStep() {
        // {U}: Exile this creature. Return it to the battlefield under its owner's control at the beginning of the next end
        // step.
        addCard(Zone.BATTLEFIELD, playerA, "Aetherling"); // 4/5
        addCard(Zone.BATTLEFIELD, playerA, "Island", 1);
        // Target artifact, creature, or land phases out.
        addCard(Zone.HAND, playerA, "Reality Ripple"); // {1}{U}
        addCard(Zone.BATTLEFIELD, playerA, "Island", 2);

        addCounters(1, PhaseStep.UPKEEP, playerA, "Aetherling", CounterType.P1P1, 1);
        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{U}: Exile");
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Reality Ripple", "Aetherling");

        setStrictChooseMode(true);
        setStopAt(3, PhaseStep.PRECOMBAT_MAIN);
        execute();

        // same object, so it keeps the counter
        assertCounterCount(playerA, "Aetherling", CounterType.P1P1, 1);
    }

    @Test
    public void test_ExileAndReturn_DoubleFacedCard() {
        // Whenever a land you control enters, if you control seven or more lands, exile Nissa, then return her to the
        // battlefield transformed under her owner's control.
        addCard(Zone.BATTLEFIELD, playerA, "Nissa, Vastwood Seer"); // 2/2
        addCard(Zone.HAND, playerA, "Forest");
        addCard(Zone.BATTLEFIELD, playerA, "Forest", 4);
        // Target artifact, creature, or land phases out.
        addCard(Zone.HAND, playerA, "Reality Ripple"); // {1}{U}
        addCard(Zone.BATTLEFIELD, playerA, "Island", 2);

        playLand(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Forest");
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Reality Ripple", "Nissa, Vastwood Seer");

        setStrictChooseMode(true);
        setStopAt(3, PhaseStep.PRECOMBAT_MAIN);
        execute();

        assertPermanentCount(playerA, "Nissa, Vastwood Seer", 1);
        assertPermanentCount(playerA, "Nissa, Sage Animist", 0);
    }

    @Test
    public void test_Meld() {
        // At the beginning of your end step, if you both own and control Gisela and a creature named Bruna, the Fading
        // Light, exile them, then meld them into Brisela, Voice of Nightmares.
        addCard(Zone.BATTLEFIELD, playerA, "Gisela, the Broken Blade"); // 4/3
        addCard(Zone.BATTLEFIELD, playerA, "Bruna, the Fading Light"); // 5/7
        // Target artifact, creature, or land phases out.
        addCard(Zone.HAND, playerA, "Reality Ripple"); // {1}{U}
        addCard(Zone.BATTLEFIELD, playerA, "Island", 2);

        castSpell(1, PhaseStep.END_TURN, playerA, "Reality Ripple", "Gisela, the Broken Blade");

        setStrictChooseMode(true);
        setStopAt(3, PhaseStep.PRECOMBAT_MAIN);
        execute();

        assertPermanentCount(playerA, "Gisela, the Broken Blade", 1);
        assertPermanentCount(playerA, "Bruna, the Fading Light", 1);
    }
}
