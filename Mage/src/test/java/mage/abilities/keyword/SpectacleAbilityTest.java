package mage.abilities.keyword;

import mage.abilities.costs.mana.ManaCostsImpl;
import mage.abilities.effects.common.AttachEffect;
import mage.abilities.effects.common.DamageTargetEffect;
import mage.cards.CardImpl;
import mage.cards.CardSetInfo;
import mage.constants.CardType;
import mage.constants.Outcome;
import mage.constants.Rarity;
import mage.constants.SubType;
import mage.target.common.TargetAnyTarget;
import mage.target.common.TargetCreaturePermanent;
import org.junit.Test;

import java.util.UUID;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * @author JayDi85
 */
public class SpectacleAbilityTest {

    private static final class TestCard extends CardImpl {

        TestCard(String name, CardType cardType, SubType subType) {
            super(UUID.randomUUID(), new CardSetInfo(name, "TST", "1", Rarity.COMMON), new CardType[]{cardType}, "{2}{R}");
            if (subType != null) {
                this.subtype.add(subType);
            }
        }

        private TestCard(final TestCard card) {
            super(card);
        }

        @Override
        public TestCard copy() {
            return new TestCard(this);
        }
    }

    @Test
    public void test_InstantWithoutEffectsThrows() {
        TestCard card = new TestCard("Test Instant", CardType.INSTANT, null);
        IllegalArgumentException e = assertThrows(
                IllegalArgumentException.class,
                () -> new SpectacleAbility(card, new ManaCostsImpl<>("{R}"))
        );
        assertTrue(e.getMessage().contains("Wrong code usage"));
    }

    @Test
    public void test_SorceryWithoutEffectsThrows() {
        TestCard card = new TestCard("Test Sorcery", CardType.SORCERY, null);
        IllegalArgumentException e = assertThrows(
                IllegalArgumentException.class,
                () -> new SpectacleAbility(card, new ManaCostsImpl<>("{R}"))
        );
        assertTrue(e.getMessage().contains("Wrong code usage"));
    }

    @Test
    public void test_InstantAndSorceryWithEffectsSucceed() {
        TestCard instant = new TestCard("Test Instant", CardType.INSTANT, null);
        instant.getSpellAbility().addEffect(new DamageTargetEffect(3));
        instant.getSpellAbility().addTarget(new TargetAnyTarget());
        SpectacleAbility instantSpectacle = new SpectacleAbility(instant, new ManaCostsImpl<>("{R}"));
        assertEquals(1, instantSpectacle.getEffects().size());
        assertEquals(1, instantSpectacle.getTargets().size());

        TestCard sorcery = new TestCard("Test Sorcery", CardType.SORCERY, null);
        sorcery.getSpellAbility().addEffect(new DamageTargetEffect(3));
        sorcery.getSpellAbility().addTarget(new TargetAnyTarget());
        SpectacleAbility sorcerySpectacle = new SpectacleAbility(sorcery, new ManaCostsImpl<>("{R}"));
        assertEquals(1, sorcerySpectacle.getEffects().size());
        assertEquals(1, sorcerySpectacle.getTargets().size());
    }

    @Test
    public void test_AuraWithoutTargetOrEffectsThrows() {
        TestCard auraEmpty = new TestCard("Test Aura Empty", CardType.ENCHANTMENT, SubType.AURA);
        IllegalArgumentException e1 = assertThrows(
                IllegalArgumentException.class,
                () -> new SpectacleAbility(auraEmpty, new ManaCostsImpl<>("{R}"))
        );
        assertTrue(e1.getMessage().contains("Wrong code usage"));

        TestCard auraNoEffect = new TestCard("Test Aura No Effect", CardType.ENCHANTMENT, SubType.AURA);
        auraNoEffect.getSpellAbility().addTarget(new TargetCreaturePermanent());
        IllegalArgumentException e2 = assertThrows(
                IllegalArgumentException.class,
                () -> new SpectacleAbility(auraNoEffect, new ManaCostsImpl<>("{R}"))
        );
        assertTrue(e2.getMessage().contains("Wrong code usage"));

        TestCard auraNoTarget = new TestCard("Test Aura No Target", CardType.ENCHANTMENT, SubType.AURA);
        auraNoTarget.getSpellAbility().addEffect(new AttachEffect(Outcome.BoostCreature));
        IllegalArgumentException e3 = assertThrows(
                IllegalArgumentException.class,
                () -> new SpectacleAbility(auraNoTarget, new ManaCostsImpl<>("{R}"))
        );
        assertTrue(e3.getMessage().contains("Wrong code usage"));
    }

    @Test
    public void test_AuraWithTargetAndEffectsSucceeds() {
        TestCard aura = new TestCard("Test Aura", CardType.ENCHANTMENT, SubType.AURA);
        aura.getSpellAbility().addTarget(new TargetCreaturePermanent());
        aura.getSpellAbility().addEffect(new AttachEffect(Outcome.BoostCreature));
        SpectacleAbility spectacle = new SpectacleAbility(aura, new ManaCostsImpl<>("{R}"));
        assertEquals(1, spectacle.getTargets().size());
        assertEquals(1, spectacle.getEffects().size());
    }

    @Test
    public void test_CreatureWithoutSpellEffectsSucceeds() {
        TestCard creature = new TestCard("Test Creature", CardType.CREATURE, null);
        SpectacleAbility spectacle = new SpectacleAbility(creature, new ManaCostsImpl<>("{R}"));
        assertEquals(0, spectacle.getEffects().size());
        assertEquals(0, spectacle.getTargets().size());
    }
}
