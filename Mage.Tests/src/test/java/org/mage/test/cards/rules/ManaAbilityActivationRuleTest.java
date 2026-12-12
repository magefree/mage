package org.mage.test.cards.rules;

import mage.Mana;
import mage.abilities.Ability;
import mage.abilities.costs.mana.GenericManaCost;
import mage.abilities.effects.mana.BasicManaEffect;
import mage.abilities.mana.ActivatedManaAbilityImpl;
import mage.abilities.mana.SimpleManaAbility;
import mage.cards.Card;
import mage.constants.PhaseStep;
import mage.constants.Zone;
import mage.counters.CounterType;
import mage.game.Game;
import mage.game.permanent.Permanent;
import org.junit.Assert;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestPlayerBaseWithAIHelps;

import java.util.Collections;
import java.util.List;

/**
 * 605.3
 * Activating an activated mana ability follows the rules for activating any other activated ability
 * (see rule 602.2), with the following exceptions:
 * <p>
 * 605.3a
 * A player may activate an activated mana ability whenever they have priority, whenever they are
 * casting a spell or activating an ability that requires a mana payment, or whenever a rule or effect
 * asks for a mana payment, even if it’s in the middle of casting or resolving a spell or activating
 * or resolving an ability.
 * <p>
 * 605.3b
 * An activated mana ability doesn’t go on the stack, so it can’t be targeted, countered, or otherwise
 * responded to. Rather, it resolves immediately after it is activated. (See rule 405.6c.)
 * <p>
 * 605.3c
 * Once a player begins to activate a mana ability, that ability can’t be activated again until it has
 * resolved.
 *
 * @author JayDi85
 */
public class ManaAbilityActivationRuleTest extends CardTestPlayerBaseWithAIHelps {

    @Test
    public void test_CannotActivateSameManaAbilityToPayForItself_EnergyRefractor() {
        // {2}: Add one mana of any color.
        addCard(Zone.BATTLEFIELD, playerA, "Energy Refractor");

        runCode("activating Energy Refractor with no other mana must fail without recursing into itself",
                1, PhaseStep.PRECOMBAT_MAIN, playerA, (info, player, game) -> {
                    Permanent refractor = getPermanent("Energy Refractor", playerA);
                    ActivatedManaAbilityImpl manaAbility = refractor.getAbilities(game)
                            .getActivatedManaAbilities(Zone.BATTLEFIELD)
                            .iterator()
                            .next();

                    Assert.assertFalse("mana ability cannot pay for itself when no other mana is available",
                            player.activateAbility(manaAbility, game));
                    Assert.assertTrue("mana pool must remain empty", player.getManaPool().isEmpty());
                    Assert.assertTrue("after reversing the illegal activation, the mana ability must be activatable again",
                            manaAbility.canActivate(playerA.getId(), game).canActivate());
                });

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();
    }

    @Test
    public void test_CanActivateSameManaAbilityAgainAfterResolution_EnergyRefractor() {
        // {2}: Add one mana of any color.
        addCard(Zone.BATTLEFIELD, playerA, "Energy Refractor");
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 4);
        //
        addCard(Zone.HAND, playerA, "Llanowar Elves"); // {G} 1/1
        addCard(Zone.HAND, playerA, "Savannah Lions"); // {W} 2/1

        activateManaAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{2}: Add one mana of any color");
        setChoice(playerA, "Green"); // first resolution adds {G}
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Llanowar Elves", true);

        activateManaAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{2}: Add one mana of any color");
        setChoice(playerA, "White"); // second resolution adds {W} after first has resolved
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Savannah Lions");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertPermanentCount(playerA, "Llanowar Elves", 1);
        assertPermanentCount(playerA, "Savannah Lions", 1);
        assertTappedCount("Mountain", true, 4);
    }

    @Test
    public void test_CannotActivateSameLimitedManaAbilityToPayForItself_ThreeTreeMascot() {
        // {1}: Add one mana of any color. Activate only once each turn.
        addCard(Zone.BATTLEFIELD, playerA, "Three Tree Mascot");
        // Marvin, Murderous Mimic has all activated abilities of creatures you control that don't have the same name as this creature.
        addCard(Zone.BATTLEFIELD, playerA, "Marvin, Murderous Mimic");
        //
        addCard(Zone.HAND, playerA, "Nettle Guard"); // {1}{W} 3/1

        runCode("trying to cast Nettle Guard with only Mascot and Marvin must fail cleanly without stack overflow",
                1, PhaseStep.PRECOMBAT_MAIN, playerA, (info, player, game) -> {
                    Card guard = player.getHand().getCards(game).iterator().next();
                    Assert.assertFalse("cannot cast Nettle Guard with no mana sources for Mascot or Marvin",
                            player.activateAbility(guard.getSpellAbility(), game));

                    Permanent mascot = getPermanent("Three Tree Mascot", playerA);
                    ActivatedManaAbilityImpl mascotAbility = mascot.getAbilities(game)
                            .getActivatedManaAbilities(Zone.BATTLEFIELD)
                            .iterator()
                            .next();
                    Assert.assertTrue("reversed activation must leave Three Tree Mascot activatable",
                            mascotAbility.canActivate(playerA.getId(), game).canActivate());
                });

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertPermanentCount(playerA, "Nettle Guard", 0);
        assertHandCount(playerA, "Nettle Guard", 1);
    }

    @Test
    public void test_CannotActivateSameGrantedManaAbilityToPayForItself_MarvinMurderousMimic() {
        // Marvin, Murderous Mimic ruling:
        // Marvin gains only activated abilities. It doesn't gain triggered abilities or static abilities.
        // Activated abilities contain a colon. They're generally written "[Cost]: [Effect]." Some keywords
        // are activated abilities and may have colons in their reminder text.
        // (2024-09-20)

        // {1}: Add one mana of any color. Activate only once each turn.
        addCard(Zone.BATTLEFIELD, playerA, "Three Tree Mascot");
        // Marvin, Murderous Mimic has all activated abilities of creatures you control that don't have the same name as this creature.
        addCard(Zone.BATTLEFIELD, playerA, "Marvin, Murderous Mimic");
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 1);
        //
        addCard(Zone.HAND, playerA, "Savannah Lions"); // {W} 2/1

        setChoice(playerA, "White"); // Three Tree Mascot adds {W}

        runCode("use Three Tree Mascot explicitly, then verify Marvin's granted mana ability cannot pay for itself",
                1, PhaseStep.PRECOMBAT_MAIN, playerA, (info, player, game) -> {
                    Permanent mascot = getPermanent("Three Tree Mascot", playerA);
                    ActivatedManaAbilityImpl mascotAbility = mascot.getAbilities(game)
                            .getActivatedManaAbilities(Zone.BATTLEFIELD)
                            .iterator()
                            .next();
                    Assert.assertTrue("Three Tree Mascot should activate using Mountain",
                            player.activateAbility(mascotAbility, game));

                    Card lions = player.getHand().getCards(game).iterator().next();
                    Assert.assertTrue("Savannah Lions should be cast using the white mana from Three Tree Mascot",
                            player.activateAbility(lions.getSpellAbility(), game));

                    Permanent marvin = getPermanent("Marvin, Murderous Mimic", playerA);
                    ActivatedManaAbilityImpl grantedAbility = marvin.getAbilities(game)
                            .getActivatedManaAbilities(Zone.BATTLEFIELD)
                            .iterator()
                            .next();
                    Assert.assertFalse("Three Tree Mascot's once-per-turn activation must now be used up",
                            mascotAbility.canActivate(playerA.getId(), game).canActivate());
                    Assert.assertTrue("Marvin's own granted activation must still be available before trying",
                            grantedAbility.canActivate(playerA.getId(), game).canActivate());
                    Assert.assertFalse("Marvin's granted mana ability cannot pay for itself",
                            player.activateAbility(grantedAbility, game));
                    Assert.assertTrue("reversed activation must leave Marvin's granted mana ability activatable",
                            grantedAbility.canActivate(playerA.getId(), game).canActivate());
                });

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertPermanentCount(playerA, "Savannah Lions", 1);
        assertTappedCount("Mountain", true, 1);
    }

    @Test
    public void test_CanActivateGrantedManaAbilityAlongsideOriginal_MarvinMurderousMimic() {
        // {1}: Add one mana of any color. Activate only once each turn.
        addCard(Zone.BATTLEFIELD, playerA, "Three Tree Mascot");
        // Marvin, Murderous Mimic has all activated abilities of creatures you control that don't have the same name as this creature.
        addCard(Zone.BATTLEFIELD, playerA, "Marvin, Murderous Mimic");
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 2);
        //
        addCard(Zone.HAND, playerA, "Savannah Lions"); // {W} 2/1
        addCard(Zone.HAND, playerA, "Llanowar Elves"); // {G} 1/1

        aiPlayPriority(1, PhaseStep.PRECOMBAT_MAIN, playerA);

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertPermanentCount(playerA, "Savannah Lions", 1);
        assertPermanentCount(playerA, "Llanowar Elves", 1);
        assertTappedCount("Mountain", true, 2);
    }

    @Test
    public void test_CannotActivateSameColoredManaAbilityToPayForItself_OrochiLeafcaller() {
        // {G}: Add one mana of any color.
        addCard(Zone.BATTLEFIELD, playerA, "Orochi Leafcaller");
        //
        addCard(Zone.HAND, playerA, "Savannah Lions"); // {W} 2/1

        runCode("Orochi Leafcaller with no green mana cannot activate itself to pay its own {G} cost",
                1, PhaseStep.PRECOMBAT_MAIN, playerA, (info, player, game) -> {
                    Card lions = player.getHand().getCards(game).iterator().next();
                    Assert.assertFalse("cannot cast Savannah Lions when Orochi Leafcaller has no other green source",
                            player.activateAbility(lions.getSpellAbility(), game));
                });

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertPermanentCount(playerA, "Savannah Lions", 0);
        assertHandCount(playerA, "Savannah Lions", 1);
    }

    @Test
    public void test_CanActivateDifferentManaAbilityOnSamePermanent_SkyshroudElf() {
        // {T}: Add {G}.
        // {1}: Add {R} or {W}.
        addCard(Zone.BATTLEFIELD, playerA, "Skyshroud Elf");
        //
        addCard(Zone.HAND, playerA, "Raging Goblin"); // {R} 1/1

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Raging Goblin");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertPermanentCount(playerA, "Raging Goblin", 1);
        assertTapped("Skyshroud Elf", true);
    }

    @Test
    public void test_CannotActivateSameManaAbilityWhenOtherAbilityUnavailable_SkyshroudElf() {
        // {T}: Add {G}.
        // {1}: Add {R} or {W}.
        addCard(Zone.BATTLEFIELD, playerA, "Skyshroud Elf");
        //
        addCard(Zone.HAND, playerA, "Llanowar Elves"); // {G} 1/1
        addCard(Zone.HAND, playerA, "Raging Goblin"); // {R} 1/1

        // Tap Skyshroud Elf for {G} and spend it on Llanowar Elves, leaving only {1}: Add {R} or {W}
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Llanowar Elves", true);

        runCode("trying to cast Raging Goblin when only Skyshroud Elf's filter abilities are available must fail cleanly",
                1, PhaseStep.PRECOMBAT_MAIN, playerA, (info, player, game) -> {
                    Card goblin = player.getHand().getCards(game).iterator().next();
                    Assert.assertFalse("cannot cast Raging Goblin without real mana",
                            player.activateAbility(goblin.getSpellAbility(), game));
                });

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertPermanentCount(playerA, "Llanowar Elves", 1);
        assertPermanentCount(playerA, "Raging Goblin", 0);
        assertHandCount(playerA, "Raging Goblin", 1);
    }

    @Test
    public void test_CanActivateManaAbilityForOwnNonManaAbility_MidnightClock() {
        // Midnight Clock ruling:
        // You can activate Midnight Clock's mana ability to pay the cost of its second ability.
        // (2019-10-04)

        // {T}: Add {U}.
        // {2}{U}: Put an hour counter on this artifact.
        // At the beginning of each upkeep, put an hour counter on this artifact.
        addCard(Zone.BATTLEFIELD, playerA, "Midnight Clock");
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 2);

        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{2}{U}: Put an hour counter");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertCounterCount(playerA, "Midnight Clock", CounterType.HOUR, 1 + 1); // upkeep trigger + activated ability
        assertTapped("Midnight Clock", true);
        assertTappedCount("Mountain", true, 2);
    }

    @Test
    public void test_CanActivateChainedManaAbilities_DimirSignetAndSunkenRuins() {
        // {1}, {T}: Add {U}{B}.
        addCard(Zone.BATTLEFIELD, playerA, "Dimir Signet");
        // {U/B}, {T}: Add {U}{U}, {U}{B}, or {B}{B}.
        addCard(Zone.BATTLEFIELD, playerA, "Sunken Ruins");
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 1);
        //
        addCard(Zone.HAND, playerA, "Lord of Atlantis"); // {U}{U} 2/2

        aiPlayPriority(1, PhaseStep.PRECOMBAT_MAIN, playerA);

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertPermanentCount(playerA, "Lord of Atlantis", 1);
        assertTapped("Dimir Signet", true);
        assertTapped("Sunken Ruins", true);
        assertTappedCount("Mountain", true, 1);
    }

    @Test
    public void test_CannotActivateSameManaAbilityWhileResolving() {
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 2);
        addCustomCardWithAbility(
                "Mana Filter",
                playerA,
                new SimpleManaAbility(Zone.BATTLEFIELD, new AssertNotActivatableWhileResolvingManaEffect(), new GenericManaCost(1))
        );
        //
        addCard(Zone.HAND, playerA, "Llanowar Elves"); // {G} 1/1
        addCard(Zone.HAND, playerA, "Elvish Mystic"); // {G} 1/1

        activateManaAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{1}: Add {G}");
        checkManaPool("first resolution added {G}", 1, PhaseStep.PRECOMBAT_MAIN, playerA, "G", 1);
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Llanowar Elves", true);

        activateManaAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{1}: Add {G}");
        checkManaPool("second resolution added {G} after first resolved", 1, PhaseStep.PRECOMBAT_MAIN, playerA, "G", 1);
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Elvish Mystic");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertPermanentCount(playerA, "Llanowar Elves", 1);
        assertPermanentCount(playerA, "Elvish Mystic", 1);
        assertTappedCount("Mountain", true, 2);
    }

    private static class AssertNotActivatableWhileResolvingManaEffect extends BasicManaEffect {

        AssertNotActivatableWhileResolvingManaEffect() {
            super(Mana.GreenMana(1));
        }

        private AssertNotActivatableWhileResolvingManaEffect(final AssertNotActivatableWhileResolvingManaEffect effect) {
            super(effect);
        }

        @Override
        public List<Mana> getNetMana(Game game, Ability source) {
            return Collections.singletonList(Mana.GreenMana(1));
        }

        @Override
        public Mana produceMana(Game game, Ability source) {
            ActivatedManaAbilityImpl manaAbility = (ActivatedManaAbilityImpl) source;
            Assert.assertFalse(
                    "mana ability must not be activatable again until it has resolved (CR 605.3c)",
                    manaAbility.canActivate(source.getControllerId(), game).canActivate()
            );
            return super.produceMana(game, source);
        }

        @Override
        public AssertNotActivatableWhileResolvingManaEffect copy() {
            return new AssertNotActivatableWhileResolvingManaEffect(this);
        }
    }
}
