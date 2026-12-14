package org.mage.test.cards.rules;

import mage.constants.PhaseStep;
import mage.constants.Zone;
import mage.counters.CounterType;
import org.junit.Assert;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestPlayerBase;

/**
 * 301.5e
 * If an effect attempts to put an Equipment that isn’t also an Aura (see rule 303.4i) onto the
 * battlefield attached to either an object it can’t legally equip or an object that is undefined,
 * the Equipment enters the battlefield unattached. If the Equipment is a token, it’s created and
 * enters the battlefield unattached.
 * <p>
 * 303.4h
 * If an effect attempts to put a permanent that isn’t an Aura, Equipment, or Fortification onto
 * the battlefield attached to an object or player, it enters the battlefield unattached.
 * <p>
 * 303.4i
 * If an effect attempts to put an Aura onto the battlefield attached to either an object or
 * player it can’t legally enchant or an object or player that is undefined, the Aura remains in
 * its current zone, unless that zone is the stack. In that case, the Aura is put into its owner’s
 * graveyard instead of entering the battlefield. If the Aura is a token, it isn’t created.
 * <p>
 * 400.7
 * An object that moves from one zone to another becomes a new object with no memory of, or
 * relation to, its previous existence. This rule has the following exceptions.
 * <p>
 * 712.11a
 * If a spell or ability puts a double-faced card onto the battlefield “transformed” or
 * “converted,” it enters the battlefield with its back face up. If a player is instructed to put
 * a card that isn’t a double-faced card onto the battlefield transformed or converted, that card
 * stays in its current zone.
 * <p>
 * 712.11b
 * If a player is instructed to put a double-faced card onto the battlefield with an instant or
 * sorcery face up, that card stays in its current zone. If that zone is the stack, that card is
 * put into its owner’s graveyard instead.
 * <p>
 * 731.3c
 * If an effect can find the new object that a merged permanent becomes as it leaves the
 * battlefield, it finds all of those objects. (See rule 400.7.) If that effect causes actions to
 * be taken upon those objects, the same actions are taken upon each of them.
 *
 * @author JayDi85
 */
public class DiesReturnTransformedMutateTest extends CardTestPlayerBase {

    @Test
    public void test_MutatedDiesReturnsTransformed_AclazotzDeepestBetrayal() {
        // When Aclazotz dies, return it to the battlefield tapped and transformed under its owner's control.
        addCard(Zone.BATTLEFIELD, playerA, "Aclazotz, Deepest Betrayal"); // 4/4 Bat God, back face Temple of the Dead
        // Mutate {1}{U}
        addCard(Zone.HAND, playerA, "Sea-Dasher Octopus"); // {1}{U}
        addCard(Zone.BATTLEFIELD, playerA, "Island", 2);
        // Put target creature card from a graveyard onto the battlefield under your control. You lose life equal to its mana value.
        addCard(Zone.HAND, playerA, "Reanimate"); // {B}
        addCard(Zone.BATTLEFIELD, playerA, "Swamp", 1);
        addCustomEffect_TargetDestroy(playerA);

        activateManaAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Add {U}", 2);
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Sea-Dasher Octopus using Mutate", "Aclazotz, Deepest Betrayal");
        setChoice(playerA, false); // put Sea-Dasher Octopus on top
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);

        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "target destroy", "Sea-Dasher Octopus");
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);
        checkPermanentCount("transformed land returned", 1, PhaseStep.PRECOMBAT_MAIN, playerA, "Temple of the Dead", 1);
        checkGraveyardCount("non-DFC mutated component stays in graveyard", 1, PhaseStep.PRECOMBAT_MAIN, playerA, "Sea-Dasher Octopus", 1);

        // Subsequent reanimation of the non-DFC card returns it normally
        castSpell(1, PhaseStep.POSTCOMBAT_MAIN, playerA, "Reanimate", "Sea-Dasher Octopus");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertPermanentCount(playerA, "Temple of the Dead", 1);
        assertTapped("Temple of the Dead", true);
        assertPermanentCount(playerA, "Sea-Dasher Octopus", 1);
        assertGraveyardCount(playerA, "Sea-Dasher Octopus", 0);
    }

    @Test
    public void test_MutatedDiesReturnsTransformed_OjerAxonilDeepestMight() {
        // When Ojer Axonil dies, return it to the battlefield tapped and transformed under its owner's control.
        addCard(Zone.BATTLEFIELD, playerA, "Ojer Axonil, Deepest Might"); // 4/4 God, back face Temple of Power
        // Mutate {1}{U}
        addCard(Zone.HAND, playerA, "Sea-Dasher Octopus"); // {1}{U}
        addCard(Zone.BATTLEFIELD, playerA, "Island", 2);
        addCustomEffect_TargetDestroy(playerA);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Sea-Dasher Octopus using Mutate", "Ojer Axonil, Deepest Might");
        setChoice(playerA, false); // put Sea-Dasher Octopus on top
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);

        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "target destroy", "Sea-Dasher Octopus");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertPermanentCount(playerA, "Temple of Power", 1);
        assertTapped("Temple of Power", true);
        assertGraveyardCount(playerA, "Sea-Dasher Octopus", 1);
    }

    @Test
    public void test_MutatedDiesReturnsTransformed_OjerKaslemDeepestGrowth() {
        // When Ojer Kaslem dies, return it to the battlefield tapped and transformed under its owner's control.
        addCard(Zone.BATTLEFIELD, playerA, "Ojer Kaslem, Deepest Growth"); // 6/5 God, back face Temple of Cultivation
        // Mutate {1}{U}
        addCard(Zone.HAND, playerA, "Sea-Dasher Octopus"); // {1}{U}
        addCard(Zone.BATTLEFIELD, playerA, "Island", 2);
        addCustomEffect_TargetDestroy(playerA);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Sea-Dasher Octopus using Mutate", "Ojer Kaslem, Deepest Growth");
        setChoice(playerA, false); // put Sea-Dasher Octopus on top
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);

        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "target destroy", "Sea-Dasher Octopus");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertPermanentCount(playerA, "Temple of Cultivation", 1);
        assertTapped("Temple of Cultivation", true);
        assertGraveyardCount(playerA, "Sea-Dasher Octopus", 1);
    }

    @Test
    public void test_MutatedDiesReturnsTransformed_OjerTaqDeepestFoundation() {
        // When Ojer Taq dies, return it to the battlefield tapped and transformed under its owner's control.
        addCard(Zone.BATTLEFIELD, playerA, "Ojer Taq, Deepest Foundation"); // 6/6 God, back face Temple of Civilization
        // Mutate {1}{U}
        addCard(Zone.HAND, playerA, "Sea-Dasher Octopus"); // {1}{U}
        addCard(Zone.BATTLEFIELD, playerA, "Island", 2);
        addCustomEffect_TargetDestroy(playerA);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Sea-Dasher Octopus using Mutate", "Ojer Taq, Deepest Foundation");
        setChoice(playerA, false); // put Sea-Dasher Octopus on top
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);

        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "target destroy", "Sea-Dasher Octopus");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertPermanentCount(playerA, "Temple of Civilization", 1);
        assertTapped("Temple of Civilization", true);
        assertGraveyardCount(playerA, "Sea-Dasher Octopus", 1);
    }

    @Test
    public void test_MutatedDiesReturnsTransformedWithCounters_OjerPakpatiqDeepestEpoch() {
        // When Ojer Pakpatiq dies, return it to the battlefield tapped and transformed under its owner's control with three time counters on it.
        addCard(Zone.BATTLEFIELD, playerA, "Ojer Pakpatiq, Deepest Epoch"); // 4/3 God, back face Temple of Cyclical Time
        // Mutate {1}{U}
        addCard(Zone.HAND, playerA, "Sea-Dasher Octopus"); // {1}{U}
        addCard(Zone.BATTLEFIELD, playerA, "Island", 2);
        // Put target creature card from a graveyard onto the battlefield under your control. You lose life equal to its mana value.
        addCard(Zone.HAND, playerA, "Reanimate"); // {B}
        addCard(Zone.BATTLEFIELD, playerA, "Swamp", 1);
        addCustomEffect_TargetDestroy(playerA);

        activateManaAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Add {U}", 2);
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Sea-Dasher Octopus using Mutate", "Ojer Pakpatiq, Deepest Epoch");
        setChoice(playerA, false); // put Sea-Dasher Octopus on top
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);

        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "target destroy", "Sea-Dasher Octopus");
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);
        checkPermanentCount("transformed land returned", 1, PhaseStep.PRECOMBAT_MAIN, playerA, "Temple of Cyclical Time", 1);
        checkGraveyardCount("non-DFC stays in graveyard", 1, PhaseStep.PRECOMBAT_MAIN, playerA, "Sea-Dasher Octopus", 1);

        // Subsequent reanimation of the non-DFC card must enter with no time counters
        castSpell(1, PhaseStep.POSTCOMBAT_MAIN, playerA, "Reanimate", "Sea-Dasher Octopus");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertPermanentCount(playerA, "Temple of Cyclical Time", 1);
        assertTapped("Temple of Cyclical Time", true);
        assertCounterCount(playerA, "Temple of Cyclical Time", CounterType.TIME, 3);
        assertPermanentCount(playerA, "Sea-Dasher Octopus", 1);
        assertCounterCount(playerA, "Sea-Dasher Octopus", CounterType.TIME, 0);
    }

    @Test
    public void test_MutatedDiesReturnsTransformed_EdgarCharmedGroom() {
        // When Edgar dies, return it to the battlefield transformed under its owner's control.
        addCard(Zone.BATTLEFIELD, playerA, "Edgar, Charmed Groom"); // 4/4 Vampire Noble, back face Edgar Markov's Coffin
        // Mutate {1}{U}
        addCard(Zone.HAND, playerA, "Sea-Dasher Octopus"); // {1}{U}
        addCard(Zone.BATTLEFIELD, playerA, "Island", 2);
        addCustomEffect_TargetDestroy(playerA);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Sea-Dasher Octopus using Mutate", "Edgar, Charmed Groom");
        setChoice(playerA, false); // put Sea-Dasher Octopus on top
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);

        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "target destroy", "Sea-Dasher Octopus");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertPermanentCount(playerA, "Edgar Markov's Coffin", 1);
        assertTapped("Edgar Markov's Coffin", false);
        assertGraveyardCount(playerA, "Sea-Dasher Octopus", 1);
    }

    @Test
    public void test_MutatedDiesReturnsTransformed_HarvestHand() {
        // When this creature dies, return it to the battlefield transformed under your control.
        addCard(Zone.BATTLEFIELD, playerA, "Harvest Hand"); // 2/2 Scarecrow, back face Scrounged Scythe
        // Mutate {1}{U}
        addCard(Zone.HAND, playerA, "Sea-Dasher Octopus"); // {1}{U}
        addCard(Zone.BATTLEFIELD, playerA, "Island", 2);
        addCustomEffect_TargetDestroy(playerA);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Sea-Dasher Octopus using Mutate", "Harvest Hand");
        setChoice(playerA, false); // put Sea-Dasher Octopus on top
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);

        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "target destroy", "Sea-Dasher Octopus");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertPermanentCount(playerA, "Scrounged Scythe", 1);
        assertGraveyardCount(playerA, "Sea-Dasher Octopus", 1);
    }

    @Test
    public void test_MutatedDiesReturnsTransformedAtNextEndStep_LoyalCathar() {
        // When this creature dies, return it to the battlefield transformed under your control at the beginning of the next end step.
        addCard(Zone.BATTLEFIELD, playerA, "Loyal Cathar"); // 2/2 Human Soldier, back face Unhallowed Cathar
        // {1}: Choose a creature type other than Wall. Target creature becomes that type until end of turn.
        addCard(Zone.BATTLEFIELD, playerA, "Unnatural Selection");
        addCard(Zone.BATTLEFIELD, playerA, "Wastes", 1);
        // Mutate {1}{U}
        addCard(Zone.HAND, playerA, "Sea-Dasher Octopus"); // {1}{U}
        addCard(Zone.BATTLEFIELD, playerA, "Island", 2);
        addCustomEffect_TargetDestroy(playerA);

        activateManaAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Add {C}", 1);
        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{1}: Choose a creature type", "Loyal Cathar");
        setChoice(playerA, "Bear"); // make Loyal Cathar non-Human
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);

        activateManaAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Add {U}", 2);
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Sea-Dasher Octopus using Mutate", "Loyal Cathar");
        setChoice(playerA, false); // put Sea-Dasher Octopus on top
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);

        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "target destroy", "Sea-Dasher Octopus");

        setStrictChooseMode(true);
        setStopAt(2, PhaseStep.UPKEEP);
        execute();

        assertPermanentCount(playerA, "Unhallowed Cathar", 1);
        assertGraveyardCount(playerA, "Sea-Dasher Octopus", 1);
    }

    @Test
    public void test_LeavesGraveyardBeforeTriggerResolves_LoyalCathar() {
        // When this creature dies, return it to the battlefield transformed under your control at the beginning of the next end step.
        addCard(Zone.BATTLEFIELD, playerA, "Loyal Cathar"); // 2/2 Human Soldier, back face Unhallowed Cathar
        // Return target creature or land card from a graveyard to its owner's hand. You gain 6 life.
        addCard(Zone.HAND, playerA, "Pulse of Murasa"); // {2}{G}
        addCard(Zone.BATTLEFIELD, playerA, "Forest", 3);
        // Discard a card: This creature gains flying until end of turn.
        addCard(Zone.BATTLEFIELD, playerA, "Putrid Imp");
        addCustomEffect_TargetDestroy(playerA);

        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "target destroy", "Loyal Cathar");
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN, playerA, true); // resolve destroy; dies trigger is on stack

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Pulse of Murasa", "Loyal Cathar");
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN, playerA, true);

        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Discard a card");
        setChoice(playerA, "Loyal Cathar"); // discard back to graveyard as a new object

        setStrictChooseMode(true);
        setStopAt(2, PhaseStep.UPKEEP);
        execute();

        assertPermanentCount(playerA, "Unhallowed Cathar", 0);
        assertGraveyardCount(playerA, "Loyal Cathar", 1);
    }

    @Test
    public void test_StolenDiesReturnsUnderYourControl_LoyalCathar() {
        // Loyal Cathar:
        // If you gain control of a Loyal Cathar owned by another player and it dies, it will be
        // put into to its owner's graveyard and then return to the battlefield under your control.
        // (2011-01-22)

        // When this creature dies, return it to the battlefield transformed under your control at the beginning of the next end step.
        addCard(Zone.BATTLEFIELD, playerA, "Loyal Cathar"); // 2/2 Human Soldier, back face Unhallowed Cathar
        // Enchant creature. You control enchanted creature.
        addCard(Zone.HAND, playerB, "Control Magic"); // {2}{U}{U}
        addCard(Zone.BATTLEFIELD, playerB, "Island", 4);
        addCustomEffect_TargetDestroy(playerB);

        castSpell(2, PhaseStep.PRECOMBAT_MAIN, playerB, "Control Magic", "Loyal Cathar");
        waitStackResolved(2, PhaseStep.PRECOMBAT_MAIN);

        activateAbility(2, PhaseStep.PRECOMBAT_MAIN, playerB, "target destroy", "Loyal Cathar");

        setStrictChooseMode(true);
        setStopAt(3, PhaseStep.UPKEEP);
        execute();

        assertPermanentCount(playerB, "Unhallowed Cathar", 1);
        assertPermanentCount(playerA, "Unhallowed Cathar", 0);
        assertGraveyardCount(playerA, "Loyal Cathar", 0);
    }

    @Test
    public void test_MutatedDiesReturnsTransformedAttachedToOpponent_AccursedWitch() {
        // When this creature dies, return it to the battlefield transformed under your control attached to target opponent.
        addCard(Zone.BATTLEFIELD, playerA, "Accursed Witch"); // 4/2 Human Shaman, back face Infectious Curse
        // {1}: Choose a creature type other than Wall. Target creature becomes that type until end of turn.
        addCard(Zone.BATTLEFIELD, playerA, "Unnatural Selection");
        addCard(Zone.BATTLEFIELD, playerA, "Wastes", 1);
        // Mutate {1}{U}
        addCard(Zone.HAND, playerA, "Sea-Dasher Octopus"); // {1}{U}
        addCard(Zone.BATTLEFIELD, playerA, "Island", 2);
        addCustomEffect_TargetDestroy(playerA);

        activateManaAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Add {C}", 1);
        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{1}: Choose a creature type", "Accursed Witch");
        setChoice(playerA, "Bear"); // make Accursed Witch non-Human
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);

        activateManaAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Add {U}", 2);
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Sea-Dasher Octopus using Mutate", "Accursed Witch");
        setChoice(playerA, false); // put Sea-Dasher Octopus on top
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);

        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "target destroy", "Sea-Dasher Octopus");
        addTarget(playerA, playerB); // opponent for Infectious Curse

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertPermanentCount(playerA, "Infectious Curse", 1);
        Assert.assertEquals("Infectious Curse must be attached to playerB", playerB.getId(), getPermanent("Infectious Curse").getAttachedTo());
        Assert.assertTrue("playerB must be enchanted by Infectious Curse", playerB.getAttachments().contains(getPermanent("Infectious Curse").getId()));
        assertGraveyardCount(playerA, "Sea-Dasher Octopus", 1);
    }

    @Test
    public void test_NonDfcCopyDies_AccursedWitch() {
        // When this creature dies, return it to the battlefield transformed under your control attached to target opponent.
        addCard(Zone.BATTLEFIELD, playerB, "Accursed Witch"); // 4/2 Human Shaman, back face Infectious Curse
        // You may have this creature enter as a copy of any creature on the battlefield.
        addCard(Zone.HAND, playerA, "Clone"); // {3}{U}
        addCard(Zone.BATTLEFIELD, playerA, "Island", 4);
        // {T}, Sacrifice a creature: You gain 1 life.
        addCard(Zone.BATTLEFIELD, playerA, "High Market");

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Clone");
        setChoice(playerA, true); // enter as a copy
        setChoice(playerA, "Accursed Witch"); // creature to copy
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);

        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}, Sacrifice a creature");
        setChoice(playerA, "Accursed Witch"); // sacrifice the Clone copy
        addTarget(playerA, playerB); // opponent for dies trigger

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertPermanentCount(playerA, "Infectious Curse", 0);
        assertPermanentCount(playerA, "Clone", 0);
        assertGraveyardCount(playerA, "Clone", 1);
    }

    @Test
    public void test_LeavesGraveyardBeforeTriggerResolves_AccursedWitch() {
        // When this creature dies, return it to the battlefield transformed under your control attached to target opponent.
        addCard(Zone.BATTLEFIELD, playerA, "Accursed Witch"); // 4/2 Human Shaman, back face Infectious Curse
        // Return target creature or land card from a graveyard to its owner's hand. You gain 6 life.
        addCard(Zone.HAND, playerA, "Pulse of Murasa"); // {2}{G}
        addCard(Zone.BATTLEFIELD, playerA, "Forest", 3);
        // Discard a card: This creature gains flying until end of turn.
        addCard(Zone.BATTLEFIELD, playerA, "Putrid Imp");
        addCustomEffect_TargetDestroy(playerA);

        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "target destroy", "Accursed Witch");
        addTarget(playerA, playerB); // opponent for dies trigger
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN, playerA, true); // resolve destroy; dies trigger is on stack

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Pulse of Murasa", "Accursed Witch");
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN, playerA, true);

        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Discard a card");
        setChoice(playerA, "Accursed Witch"); // discard back to graveyard as a new object

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertPermanentCount(playerA, "Infectious Curse", 0);
        assertGraveyardCount(playerA, "Accursed Witch", 1);
    }

    @Test
    public void test_NonAuraDfcCopyDies_AccursedWitch() {
        // When this creature dies, return it to the battlefield transformed under your control attached to target opponent.
        addCard(Zone.BATTLEFIELD, playerB, "Accursed Witch"); // 4/2 Human Shaman, back face Infectious Curse
        // Back face Sinuous Predator is a 4/4 non-Aura creature
        addCard(Zone.BATTLEFIELD, playerA, "Kessig Prowler"); // 2/1
        // Choose a nonlegendary creature on the battlefield. Target creature becomes a copy of that creature until end of turn.
        addCard(Zone.HAND, playerA, "Cytoshape"); // {1}{G}{U}
        addCard(Zone.BATTLEFIELD, playerA, "Tropical Island", 3);
        // Sacrifice a creature: Put a +1/+1 counter on this creature.
        addCard(Zone.BATTLEFIELD, playerA, "Carrion Feeder");

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Cytoshape", "Kessig Prowler");
        setChoice(playerA, "Accursed Witch"); // become a copy of Accursed Witch
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);

        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Sacrifice a creature");
        setChoice(playerA, "Accursed Witch"); // sacrifice Kessig Prowler copying Accursed Witch
        addTarget(playerA, playerB); // opponent for dies trigger

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertPermanentCount(playerA, "Sinuous Predator", 1);
        Assert.assertNull("non-Aura must enter unattached", getPermanent("Sinuous Predator").getAttachedTo());
        Assert.assertFalse("playerB must not have creature attached", playerB.getAttachments().contains(getPermanent("Sinuous Predator").getId()));
    }

    @Test
    public void test_IllegalAuraDfcCopyDies_AccursedWitch() {
        // When this creature dies, return it to the battlefield transformed under your control attached to target opponent.
        addCard(Zone.BATTLEFIELD, playerB, "Accursed Witch"); // 4/2 Human Shaman, back face Infectious Curse
        // Back face Strangling Grasp has Enchant creature or planeswalker an opponent controls (cannot legally enchant a player)
        addCard(Zone.BATTLEFIELD, playerA, "Vengeful Strangler"); // 2/1
        // Choose a nonlegendary creature on the battlefield. Target creature becomes a copy of that creature until end of turn.
        addCard(Zone.HAND, playerA, "Cytoshape"); // {1}{G}{U}
        addCard(Zone.BATTLEFIELD, playerA, "Tropical Island", 3);
        // Sacrifice a creature: Put a +1/+1 counter on this creature.
        addCard(Zone.BATTLEFIELD, playerA, "Carrion Feeder");
        // Constellation — Whenever this creature or another enchantment you control enters, each opponent loses 1 life.
        addCard(Zone.BATTLEFIELD, playerA, "Grim Guardian");

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Cytoshape", "Vengeful Strangler");
        setChoice(playerA, "Accursed Witch"); // become a copy of Accursed Witch
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);

        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Sacrifice a creature");
        setChoice(playerA, "Accursed Witch"); // sacrifice Vengeful Strangler copying Accursed Witch
        addTarget(playerA, playerB); // opponent that Strangling Grasp cannot legally enchant

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertPermanentCount(playerA, "Strangling Grasp", 0);
        assertGraveyardCount(playerA, "Vengeful Strangler", 1);
        assertLife(playerB, 20);
    }

    @Test
    public void test_ProtectedPlayerDies_AccursedWitch() {
        // Runed Halo:
        // Some cards can have alternative names, such as split cards, adventurer cards,
        // double-faced cards, and so on. You may choose one of the two names the card can have;
        // Runed Halo won't protect you from the other name.
        // (2020-06-23)

        // When this creature dies, return it to the battlefield transformed under your control attached to target opponent.
        addCard(Zone.BATTLEFIELD, playerA, "Accursed Witch"); // 4/2 Human Shaman, back face Infectious Curse
        // Constellation — Whenever this creature or another enchantment you control enters, each opponent loses 1 life.
        addCard(Zone.BATTLEFIELD, playerA, "Grim Guardian");
        // As this enchantment enters, choose a card name. You have protection from the chosen card name.
        addCard(Zone.HAND, playerB, "Runed Halo"); // {W}{W}
        addCard(Zone.BATTLEFIELD, playerB, "Plains", 2);
        addCustomEffect_TargetDestroy(playerA);

        castSpell(2, PhaseStep.PRECOMBAT_MAIN, playerB, "Runed Halo");
        setChoice(playerB, "Infectious Curse"); // protection from back face only

        activateAbility(3, PhaseStep.PRECOMBAT_MAIN, playerA, "target destroy", "Accursed Witch");
        addTarget(playerA, playerB); // Accursed Witch can still target playerB, but Infectious Curse cannot legally enchant playerB

        setStrictChooseMode(true);
        setStopAt(3, PhaseStep.END_TURN);
        execute();

        assertPermanentCount(playerA, "Infectious Curse", 0);
        assertGraveyardCount(playerA, "Accursed Witch", 1);
        assertLife(playerB, 20);
    }

    @Test
    public void test_MutatedDiesReturnsTransformedAttachedToCreature_VengefulStrangler() {
        // When this creature dies, return it to the battlefield transformed under your control attached to target creature or planeswalker an opponent controls.
        addCard(Zone.BATTLEFIELD, playerA, "Vengeful Strangler"); // 2/1 Human Rogue, back face Strangling Grasp
        // {1}: Choose a creature type other than Wall. Target creature becomes that type until end of turn.
        addCard(Zone.BATTLEFIELD, playerA, "Unnatural Selection");
        addCard(Zone.BATTLEFIELD, playerA, "Wastes", 1);
        // Mutate {1}{U}
        addCard(Zone.HAND, playerA, "Sea-Dasher Octopus"); // {1}{U}
        addCard(Zone.BATTLEFIELD, playerA, "Island", 2);
        addCard(Zone.BATTLEFIELD, playerB, "Grizzly Bears"); // 2/2
        addCustomEffect_TargetDestroy(playerA);

        activateManaAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Add {C}", 1);
        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{1}: Choose a creature type", "Vengeful Strangler");
        setChoice(playerA, "Bear"); // make Vengeful Strangler non-Human
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);

        activateManaAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Add {U}", 2);
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Sea-Dasher Octopus using Mutate", "Vengeful Strangler");
        setChoice(playerA, false); // put Sea-Dasher Octopus on top
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);

        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "target destroy", "Sea-Dasher Octopus");
        addTarget(playerA, "Grizzly Bears"); // opponent's creature for Strangling Grasp

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertAttachedTo(playerB, "Strangling Grasp", "Grizzly Bears", true);
        assertGraveyardCount(playerA, "Sea-Dasher Octopus", 1);
    }

    @Test
    public void test_NonDfcCopyDies_VengefulStrangler() {
        // When this creature dies, return it to the battlefield transformed under your control attached to target creature or planeswalker an opponent controls.
        addCard(Zone.BATTLEFIELD, playerB, "Vengeful Strangler"); // 2/1 Human Rogue, back face Strangling Grasp
        // You may have this creature enter as a copy of any creature on the battlefield.
        addCard(Zone.HAND, playerA, "Clone"); // {3}{U}
        addCard(Zone.BATTLEFIELD, playerA, "Island", 4);
        // {T}, Sacrifice a creature: You gain 1 life.
        addCard(Zone.BATTLEFIELD, playerA, "High Market");
        addCard(Zone.BATTLEFIELD, playerB, "Grizzly Bears"); // 2/2

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Clone");
        setChoice(playerA, true); // enter as a copy
        setChoice(playerA, "Vengeful Strangler"); // creature to copy
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);

        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}, Sacrifice a creature");
        setChoice(playerA, "Vengeful Strangler"); // sacrifice the Clone copy
        addTarget(playerA, "Grizzly Bears"); // creature for dies trigger

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertPermanentCount(playerA, "Strangling Grasp", 0);
        assertPermanentCount(playerA, "Clone", 0);
        assertGraveyardCount(playerA, "Clone", 1);
    }

    @Test
    public void test_LeavesGraveyardBeforeTriggerResolves_VengefulStrangler() {
        // When this creature dies, return it to the battlefield transformed under your control attached to target creature or planeswalker an opponent controls.
        addCard(Zone.BATTLEFIELD, playerA, "Vengeful Strangler"); // 2/1 Human Rogue, back face Strangling Grasp
        // Return target creature or land card from a graveyard to its owner's hand. You gain 6 life.
        addCard(Zone.HAND, playerA, "Pulse of Murasa"); // {2}{G}
        addCard(Zone.BATTLEFIELD, playerA, "Forest", 3);
        // Discard a card: This creature gains flying until end of turn.
        addCard(Zone.BATTLEFIELD, playerA, "Putrid Imp");
        addCard(Zone.BATTLEFIELD, playerB, "Grizzly Bears"); // 2/2
        addCustomEffect_TargetDestroy(playerA);

        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "target destroy", "Vengeful Strangler");
        addTarget(playerA, "Grizzly Bears"); // opponent's creature for dies trigger
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN, playerA, true); // resolve destroy; dies trigger is on stack

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Pulse of Murasa", "Vengeful Strangler");
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN, playerA, true);

        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Discard a card");
        setChoice(playerA, "Vengeful Strangler"); // discard back to graveyard as a new object

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertPermanentCount(playerA, "Strangling Grasp", 0);
        assertGraveyardCount(playerA, "Vengeful Strangler", 1);
    }

    @Test
    public void test_IllegalAuraDfcCopyDies_VengefulStrangler() {
        // When this creature dies, return it to the battlefield transformed under your control attached to target creature or planeswalker an opponent controls.
        addCard(Zone.BATTLEFIELD, playerB, "Vengeful Strangler"); // 2/1 Human Rogue, back face Strangling Grasp
        // Back face Infectious Curse has Enchant player (cannot legally enchant a creature)
        addCard(Zone.BATTLEFIELD, playerA, "Accursed Witch"); // 4/2
        // Choose a nonlegendary creature on the battlefield. Target creature becomes a copy of that creature until end of turn.
        addCard(Zone.HAND, playerA, "Cytoshape"); // {1}{G}{U}
        addCard(Zone.BATTLEFIELD, playerA, "Tropical Island", 3);
        // Sacrifice a creature: Put a +1/+1 counter on this creature.
        addCard(Zone.BATTLEFIELD, playerA, "Carrion Feeder");
        // Constellation — Whenever this creature or another enchantment you control enters, each opponent loses 1 life.
        addCard(Zone.BATTLEFIELD, playerA, "Grim Guardian");
        addCard(Zone.BATTLEFIELD, playerB, "Grizzly Bears"); // 2/2

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Cytoshape", "Accursed Witch");
        setChoice(playerA, "Vengeful Strangler"); // become a copy of Vengeful Strangler
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);

        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Sacrifice a creature");
        setChoice(playerA, "Vengeful Strangler"); // sacrifice Accursed Witch copying Vengeful Strangler
        addTarget(playerA, "Grizzly Bears"); // creature that Infectious Curse cannot legally enchant

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertPermanentCount(playerA, "Infectious Curse", 0);
        assertGraveyardCount(playerA, "Accursed Witch", 1);
        assertLife(playerB, 20);
    }

    @Test
    public void test_NonAuraDfcCopyDies_VengefulStrangler() {
        // When this creature dies, return it to the battlefield transformed under your control attached to target creature or planeswalker an opponent controls.
        addCard(Zone.BATTLEFIELD, playerB, "Vengeful Strangler"); // 2/1 Human Rogue, back face Strangling Grasp
        // Back face Sinuous Predator is a 4/4 non-Aura creature
        addCard(Zone.BATTLEFIELD, playerA, "Kessig Prowler"); // 2/1
        // Choose a nonlegendary creature on the battlefield. Target creature becomes a copy of that creature until end of turn.
        addCard(Zone.HAND, playerA, "Cytoshape"); // {1}{G}{U}
        addCard(Zone.BATTLEFIELD, playerA, "Tropical Island", 3);
        // Sacrifice a creature: Put a +1/+1 counter on this creature.
        addCard(Zone.BATTLEFIELD, playerA, "Carrion Feeder");
        addCard(Zone.BATTLEFIELD, playerB, "Grizzly Bears"); // 2/2

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Cytoshape", "Kessig Prowler");
        setChoice(playerA, "Vengeful Strangler"); // become a copy of Vengeful Strangler
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);

        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Sacrifice a creature");
        setChoice(playerA, "Vengeful Strangler"); // sacrifice Kessig Prowler copying Vengeful Strangler
        addTarget(playerA, "Grizzly Bears"); // creature for dies trigger

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertPermanentCount(playerA, "Sinuous Predator", 1);
        Assert.assertNull("non-Aura must enter unattached", getPermanent("Sinuous Predator").getAttachedTo());
        assertAttachedTo(playerB, "Sinuous Predator", "Grizzly Bears", false);
    }

    @Test
    public void test_EquipmentDfcCopyDiesTargetingPlaneswalker_VengefulStrangler() {
        // When this creature dies, return it to the battlefield transformed under your control attached to target creature or planeswalker an opponent controls.
        addCard(Zone.BATTLEFIELD, playerB, "Vengeful Strangler"); // 2/1 Human Rogue, back face Strangling Grasp
        // Back face Scrounged Scythe is an Artifact — Equipment (cannot legally equip a planeswalker)
        addCard(Zone.BATTLEFIELD, playerA, "Harvest Hand"); // 2/2
        // Choose a nonlegendary creature on the battlefield. Target creature becomes a copy of that creature until end of turn.
        addCard(Zone.HAND, playerA, "Cytoshape"); // {1}{G}{U}
        addCard(Zone.BATTLEFIELD, playerA, "Tropical Island", 3);
        // Sacrifice a creature: Put a +1/+1 counter on this creature.
        addCard(Zone.BATTLEFIELD, playerA, "Carrion Feeder");
        addCard(Zone.BATTLEFIELD, playerB, "Jace Beleren"); // planeswalker (not a creature)

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Cytoshape", "Harvest Hand");
        setChoice(playerA, "Vengeful Strangler"); // become a copy of Vengeful Strangler
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);

        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Sacrifice a creature");
        setChoice(playerA, "Vengeful Strangler"); // sacrifice Harvest Hand copying Vengeful Strangler
        addTarget(playerA, "Jace Beleren"); // planeswalker for dies trigger

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertPermanentCount(playerA, "Scrounged Scythe", 1);
        Assert.assertNull("Equipment must enter unattached when targeting a planeswalker", getPermanent("Scrounged Scythe").getAttachedTo());
        assertAttachedTo(playerB, "Scrounged Scythe", "Jace Beleren", false);
    }

    @Test
    public void test_StolenDiesReturnsUnderOwnerControl_OptimusPrimeHero() {
        // When Optimus Prime dies, return it to the battlefield converted under its owner's control.
        addCard(Zone.BATTLEFIELD, playerA, "Optimus Prime, Hero"); // 4/8 Robot, back face Optimus Prime, Autobot Leader
        // Enchant creature. You control enchanted creature.
        addCard(Zone.HAND, playerB, "Control Magic"); // {2}{U}{U}
        addCard(Zone.BATTLEFIELD, playerB, "Island", 4);
        addCustomEffect_TargetDestroy(playerB);

        castSpell(2, PhaseStep.PRECOMBAT_MAIN, playerB, "Control Magic", "Optimus Prime, Hero");
        waitStackResolved(2, PhaseStep.PRECOMBAT_MAIN);

        activateAbility(2, PhaseStep.PRECOMBAT_MAIN, playerB, "target destroy", "Optimus Prime, Hero");

        setStrictChooseMode(true);
        setStopAt(2, PhaseStep.BEGIN_COMBAT);
        execute();

        assertPermanentCount(playerA, "Optimus Prime, Autobot Leader", 1);
        assertPermanentCount(playerB, "Optimus Prime, Autobot Leader", 0);
    }

    @Test
    public void test_MutatedDiesReturnsConverted_OptimusPrimeHero() {
        // When Optimus Prime dies, return it to the battlefield converted under its owner's control.
        addCard(Zone.BATTLEFIELD, playerA, "Optimus Prime, Hero"); // 4/8 Robot, back face Optimus Prime, Autobot Leader
        // Mutate {1}{U}
        addCard(Zone.HAND, playerA, "Sea-Dasher Octopus"); // {1}{U}
        addCard(Zone.BATTLEFIELD, playerA, "Island", 2);
        addCustomEffect_TargetDestroy(playerA);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Sea-Dasher Octopus using Mutate", "Optimus Prime, Hero");
        setChoice(playerA, false); // put Sea-Dasher Octopus on top
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);

        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "target destroy", "Sea-Dasher Octopus");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertPermanentCount(playerA, "Optimus Prime, Autobot Leader", 1);
        assertGraveyardCount(playerA, "Sea-Dasher Octopus", 1);
    }

    @Test
    public void test_NonDfcCopyDies_OptimusPrimeHero() {
        // When Optimus Prime dies, return it to the battlefield converted under its owner's control.
        addCard(Zone.BATTLEFIELD, playerB, "Optimus Prime, Hero"); // 4/8 Robot, back face Optimus Prime, Autobot Leader
        // You may have this creature enter as a copy of any creature on the battlefield.
        addCard(Zone.HAND, playerA, "Clone"); // {3}{U}
        addCard(Zone.BATTLEFIELD, playerA, "Island", 4);
        // {T}, Sacrifice a creature: You gain 1 life.
        addCard(Zone.BATTLEFIELD, playerA, "High Market");

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Clone");
        setChoice(playerA, true); // enter as a copy
        setChoice(playerA, "Optimus Prime, Hero"); // creature to copy
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);

        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}, Sacrifice a creature");
        setChoice(playerA, "Optimus Prime, Hero"); // sacrifice the Clone copy

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertPermanentCount(playerA, "Optimus Prime, Autobot Leader", 0);
        assertPermanentCount(playerA, "Clone", 0);
        assertGraveyardCount(playerA, "Clone", 1);
    }

    @Test
    public void test_MutatedSacrificedReturnsTransformedAtNextEndStep_BiolumeEgg() {
        // When you sacrifice this creature, return it to the battlefield transformed under its owner's control at the beginning of the next end step.
        addCard(Zone.BATTLEFIELD, playerA, "Biolume Egg"); // 0/4 Serpent Egg, back face Biolume Serpent
        // Mutate {1}{U}
        addCard(Zone.HAND, playerA, "Sea-Dasher Octopus"); // {1}{U}
        addCard(Zone.BATTLEFIELD, playerA, "Island", 2);
        // {T}, Sacrifice a creature: You gain 1 life.
        addCard(Zone.BATTLEFIELD, playerA, "High Market");

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Sea-Dasher Octopus using Mutate", "Biolume Egg");
        setChoice(playerA, false); // put Sea-Dasher Octopus on top
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);

        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}, Sacrifice a creature");
        setChoice(playerA, "Sea-Dasher Octopus"); // sacrifice mutated permanent

        setStrictChooseMode(true);
        setStopAt(2, PhaseStep.UPKEEP);
        execute();

        assertPermanentCount(playerA, "Biolume Serpent", 1);
        assertGraveyardCount(playerA, "Sea-Dasher Octopus", 1);
    }

    @Test
    public void test_NonDfcCopySacrificed_BiolumeEgg() {
        // Biolume Egg:
        // If a permanent that isn't a double-faced card becomes a copy of Biolume Egg and then is
        // sacrificed, that card can't be returned to the battlefield transformed. It will remain
        // in the graveyard.
        // (2021-11-19)

        // When you sacrifice this creature, return it to the battlefield transformed under its owner's control at the beginning of the next end step.
        addCard(Zone.BATTLEFIELD, playerB, "Biolume Egg"); // 0/4 Serpent Egg, back face Biolume Serpent
        addCard(Zone.BATTLEFIELD, playerA, "Grizzly Bears"); // 2/2 non-DFC creature
        // Choose a nonlegendary creature on the battlefield. Target creature becomes a copy of that creature until end of turn.
        addCard(Zone.HAND, playerA, "Cytoshape"); // {1}{G}{U}
        addCard(Zone.BATTLEFIELD, playerA, "Tropical Island", 3);
        // Sacrifice a creature: Put a +1/+1 counter on this creature.
        addCard(Zone.BATTLEFIELD, playerA, "Carrion Feeder");

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Cytoshape", "Grizzly Bears");
        setChoice(playerA, "Biolume Egg"); // become a copy of Biolume Egg
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);

        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Sacrifice a creature");
        setChoice(playerA, "Biolume Egg"); // sacrifice Grizzly Bears copying Biolume Egg

        setStrictChooseMode(true);
        setStopAt(2, PhaseStep.UPKEEP);
        execute();

        assertPermanentCount(playerA, "Biolume Serpent", 0);
        assertPermanentCount(playerA, "Grizzly Bears", 0);
        assertGraveyardCount(playerA, "Grizzly Bears", 1);
    }

    @Test
    public void test_MutatedDiesThisTurnReturnsTransformed_GoldenGuardian() {
        // {2}: This creature fights another target creature you control. When this creature dies this turn, return it to the battlefield transformed under your control.
        addCard(Zone.BATTLEFIELD, playerA, "Golden Guardian"); // 4/4 Golem, back face Gold-Forge Garrison
        addCard(Zone.BATTLEFIELD, playerA, "Wastes", 2);
        // Mutate {1}{U}
        addCard(Zone.HAND, playerA, "Sea-Dasher Octopus"); // {1}{U}, 2/2
        addCard(Zone.BATTLEFIELD, playerA, "Island", 2);
        addCard(Zone.BATTLEFIELD, playerA, "Craw Wurm"); // 6/4 creature to fight

        activateManaAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Add {U}", 2);
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Sea-Dasher Octopus using Mutate", "Golden Guardian");
        setChoice(playerA, false); // put Sea-Dasher Octopus on top
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);

        activateManaAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Add {C}", 2);
        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{2}:", "Craw Wurm");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertPermanentCount(playerA, "Gold-Forge Garrison", 1);
        assertGraveyardCount(playerA, "Sea-Dasher Octopus", 1);
    }

    @Test
    public void test_LeavesBattlefieldBeforeActivatedAbilityResolves_GoldenGuardian() {
        // Golden Guardian:
        // If Golden Guardian leaves the battlefield before its activated ability has resolved, it
        // won't be returned to the battlefield when the ability resolves.
        // (2018-01-19)

        // {2}: This creature fights another target creature you control. When this creature dies this turn, return it to the battlefield transformed under your control.
        addCard(Zone.BATTLEFIELD, playerA, "Golden Guardian"); // 4/4 Golem, back face Gold-Forge Garrison
        addCard(Zone.BATTLEFIELD, playerA, "Wastes", 2);
        // Exile target creature you control, then return that card to the battlefield under your control.
        addCard(Zone.HAND, playerA, "Cloudshift"); // {W}
        addCard(Zone.BATTLEFIELD, playerA, "Plains", 1);
        addCard(Zone.BATTLEFIELD, playerA, "Craw Wurm"); // 6/4 creature to fight
        addCustomEffect_TargetDestroy(playerA);

        activateManaAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Add {C}", 2);
        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{2}:", "Craw Wurm");

        // Flicker Golden Guardian before its activated ability resolves so it becomes a new permanent
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Cloudshift", "Golden Guardian");
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);

        activateAbility(1, PhaseStep.POSTCOMBAT_MAIN, playerA, "target destroy", "Golden Guardian");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertPermanentCount(playerA, "Gold-Forge Garrison", 0);
        assertGraveyardCount(playerA, "Golden Guardian", 1);
    }

    @Test
    public void test_LeavesGraveyardBeforeTriggerResolves_GoldenGuardian() {
        // {2}: This creature fights another target creature you control. When this creature dies this turn, return it to the battlefield transformed under your control.
        addCard(Zone.BATTLEFIELD, playerA, "Golden Guardian"); // 4/4 Golem, back face Gold-Forge Garrison
        addCard(Zone.BATTLEFIELD, playerA, "Wastes", 2);
        addCard(Zone.BATTLEFIELD, playerA, "Craw Wurm"); // 6/4 creature to fight
        // Return target creature or land card from a graveyard to its owner's hand. You gain 6 life.
        addCard(Zone.HAND, playerA, "Pulse of Murasa"); // {2}{G}
        addCard(Zone.BATTLEFIELD, playerA, "Forest", 3);
        // Discard a card: This creature gains flying until end of turn.
        addCard(Zone.BATTLEFIELD, playerA, "Putrid Imp");

        activateManaAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Add {C}", 2);
        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{2}:", "Craw Wurm");
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN, playerA, true); // resolve fight; delayed dies trigger is on stack

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Pulse of Murasa", "Golden Guardian");
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN, playerA, true);

        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Discard a card");
        setChoice(playerA, "Golden Guardian"); // discard back to graveyard as a new object

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertPermanentCount(playerA, "Gold-Forge Garrison", 0);
        assertGraveyardCount(playerA, "Golden Guardian", 1);
    }

    @Test
    public void test_NonDfcCopyDiesThenReanimated_AclazotzDeepestBetrayal() {
        // Aclazotz, Deepest Betrayal:
        // If a card that isn't a transforming double-faced card is a copy of Aclazotz, Deepest
        // Betrayal, it won't return to the battlefield when it dies.
        // (2023-11-10)

        // When Aclazotz dies, return it to the battlefield tapped and transformed under its owner's control.
        addCard(Zone.BATTLEFIELD, playerB, "Aclazotz, Deepest Betrayal"); // 4/4 Bat God
        // You may have this creature enter as a copy of any creature on the battlefield.
        addCard(Zone.HAND, playerA, "Clone"); // {3}{U}
        addCard(Zone.BATTLEFIELD, playerA, "Island", 4);
        // Sacrifice a creature: Put a +1/+1 counter on this creature.
        addCard(Zone.BATTLEFIELD, playerA, "Carrion Feeder");
        // Put target creature card from a graveyard onto the battlefield under your control. You lose life equal to its mana value.
        addCard(Zone.HAND, playerA, "Reanimate"); // {B}
        addCard(Zone.BATTLEFIELD, playerA, "Swamp", 1);

        activateManaAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Add {U}", 4);
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Clone");
        setChoice(playerA, true); // enter as a copy
        setChoice(playerA, "Aclazotz, Deepest Betrayal"); // creature to copy
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);

        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Sacrifice a creature");
        setChoice(playerA, "Aclazotz, Deepest Betrayal"); // sacrifice Clone copy
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);
        checkGraveyardCount("non-DFC Clone stays in graveyard", 1, PhaseStep.PRECOMBAT_MAIN, playerA, "Clone", 1);

        // Subsequent reanimation of Clone returns it normally
        castSpell(1, PhaseStep.POSTCOMBAT_MAIN, playerA, "Reanimate", "Clone");
        setChoice(playerA, true); // enter as a copy
        setChoice(playerA, "Carrion Feeder"); // copy Carrion Feeder so it survives on battlefield

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertPermanentCount(playerA, "Carrion Feeder", 2);
        assertGraveyardCount(playerA, "Clone", 0);
    }

    @Test
    public void test_NonDfcCopyDiesThenReanimated_OjerPakpatiqDeepestEpoch() {
        // Ojer Pakpatiq, Deepest Epoch:
        // If a card that isn't a transforming double-faced card is a copy of Ojer Pakpatiq,
        // Deepest Epoch, it won't return to the battlefield when it dies.
        // (2023-11-10)

        // When Ojer Pakpatiq dies, return it to the battlefield tapped and transformed under its owner's control with three time counters on it.
        addCard(Zone.BATTLEFIELD, playerB, "Ojer Pakpatiq, Deepest Epoch"); // 4/3 God
        addCard(Zone.BATTLEFIELD, playerB, "Grizzly Bears"); // 2/2 creature for Clone to copy when reanimated
        // You may have this creature enter as a copy of any creature on the battlefield.
        addCard(Zone.HAND, playerA, "Clone"); // {3}{U}
        addCard(Zone.BATTLEFIELD, playerA, "Island", 4);
        // Sacrifice a creature: Put a +1/+1 counter on this creature.
        addCard(Zone.BATTLEFIELD, playerA, "Carrion Feeder");
        // Put target creature card from a graveyard onto the battlefield under your control. You lose life equal to its mana value.
        addCard(Zone.HAND, playerA, "Reanimate"); // {B}
        addCard(Zone.BATTLEFIELD, playerA, "Swamp", 1);

        activateManaAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Add {U}", 4);
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Clone");
        setChoice(playerA, true); // enter as a copy
        setChoice(playerA, "Ojer Pakpatiq, Deepest Epoch"); // creature to copy
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);

        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Sacrifice a creature");
        setChoice(playerA, "Ojer Pakpatiq, Deepest Epoch"); // sacrifice Clone copy
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);
        checkGraveyardCount("non-DFC Clone stays in graveyard", 1, PhaseStep.PRECOMBAT_MAIN, playerA, "Clone", 1);

        // Subsequent reanimation of Clone must enter with no time counters
        castSpell(1, PhaseStep.POSTCOMBAT_MAIN, playerA, "Reanimate", "Clone");
        setChoice(playerA, true); // enter as a copy
        setChoice(playerA, "Grizzly Bears"); // copy Grizzly Bears so it survives on battlefield

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertPermanentCount(playerA, "Grizzly Bears", 1);
        assertCounterCount(playerA, "Grizzly Bears", CounterType.TIME, 0);
        assertGraveyardCount(playerA, "Clone", 0);
    }

    @Test
    public void test_ModalDfcCopyWithPermanentBackFaceDies_LoyalCathar() {
        // Loyal Cathar:
        // Another double-faced card that becomes a copy of Loyal Cathar and then dies will return
        // to the battlefield with its back face up.
        // (2011-01-22)

        // When this creature dies, return it to the battlefield transformed under your control at the beginning of the next end step.
        addCard(Zone.BATTLEFIELD, playerB, "Loyal Cathar"); // 2/2 Human Soldier
        // Modal double-faced: Plargg, Dean of Chaos (2/2 creature) // Augusta, Dean of Order (1/3 creature)
        addCard(Zone.BATTLEFIELD, playerA, "Plargg, Dean of Chaos");
        // Choose a nonlegendary creature on the battlefield. Target creature becomes a copy of that creature until end of turn.
        addCard(Zone.HAND, playerA, "Cytoshape"); // {1}{G}{U}
        addCard(Zone.BATTLEFIELD, playerA, "Tropical Island", 3);
        // Sacrifice a creature: Put a +1/+1 counter on this creature.
        addCard(Zone.BATTLEFIELD, playerA, "Carrion Feeder");

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Cytoshape", "Plargg, Dean of Chaos");
        setChoice(playerA, "Loyal Cathar"); // become a copy of Loyal Cathar
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);

        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Sacrifice a creature");
        setChoice(playerA, "Loyal Cathar"); // sacrifice Plargg copying Loyal Cathar

        setStrictChooseMode(true);
        setStopAt(2, PhaseStep.UPKEEP);
        execute();

        assertPermanentCount(playerA, "Augusta, Dean of Order", 1);
        assertPermanentCount(playerA, "Plargg, Dean of Chaos", 0);
    }

    @Test
    public void test_ModalDfcCopyWithInstantBackFaceDies_HarvestHand() {
        // When this creature dies, return it to the battlefield transformed under your control.
        addCard(Zone.BATTLEFIELD, playerB, "Harvest Hand"); // 2/2 Scarecrow
        // Modal double-faced: Flamescroll Celebrant (2/1 creature) // Revel in Silence (Instant)
        addCard(Zone.BATTLEFIELD, playerA, "Flamescroll Celebrant");
        // Choose a nonlegendary creature on the battlefield. Target creature becomes a copy of that creature until end of turn.
        addCard(Zone.HAND, playerA, "Cytoshape"); // {1}{G}{U}
        addCard(Zone.BATTLEFIELD, playerA, "Tropical Island", 3);
        // Sacrifice a creature: Put a +1/+1 counter on this creature.
        addCard(Zone.BATTLEFIELD, playerA, "Carrion Feeder");
        // Put target creature card from a graveyard onto the battlefield under your control. You lose life equal to its mana value.
        addCard(Zone.HAND, playerA, "Reanimate"); // {B}
        addCard(Zone.BATTLEFIELD, playerA, "Swamp", 1);

        activateManaAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Add {G}", 1);
        activateManaAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Add {U}", 2);
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Cytoshape", "Flamescroll Celebrant");
        setChoice(playerA, "Harvest Hand"); // become a copy of Harvest Hand
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);

        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Sacrifice a creature");
        setChoice(playerA, "Harvest Hand"); // sacrifice Flamescroll Celebrant copying Harvest Hand
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);
        checkGraveyardCount("instant back face stays in graveyard", 1, PhaseStep.PRECOMBAT_MAIN, playerA, "Flamescroll Celebrant", 1);

        // Subsequent reanimation returns it front-face up
        castSpell(1, PhaseStep.POSTCOMBAT_MAIN, playerA, "Reanimate", "Flamescroll Celebrant");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertPermanentCount(playerA, "Flamescroll Celebrant", 1);
        assertGraveyardCount(playerA, "Flamescroll Celebrant", 0);
    }
}
