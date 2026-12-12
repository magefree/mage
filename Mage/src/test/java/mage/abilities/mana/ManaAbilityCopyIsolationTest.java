package mage.abilities.mana;

import mage.Mana;
import mage.abilities.costs.common.TapSourceCost;
import mage.abilities.effects.mana.AddConditionalManaEffect;
import mage.abilities.effects.mana.AddManaFromColorChoicesEffect;
import mage.abilities.effects.mana.AddManaOfAnyColorEffect;
import mage.abilities.effects.mana.AddManaOfTwoDifferentColorsEffect;
import mage.abilities.effects.mana.BasicManaEffect;
import mage.abilities.mana.builder.common.InstantOrSorcerySpellManaBuilder;
import mage.constants.ManaType;
import mage.constants.Zone;
import mage.game.Game;
import mage.game.events.GameEvent;
import org.junit.Assert;
import org.junit.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Unit tests verifying that mana abilities and mana effects do not leak or share
 * mutable Mana instances across getNetMana calls, constructors, or copy constructors.
 *
 * @author JayDi85
 */
public class ManaAbilityCopyIsolationTest {

    private static class TestAddManaOfAnyColorEffect extends AddManaOfAnyColorEffect {

        TestAddManaOfAnyColorEffect(int amount) {
            super(amount);
        }

        private TestAddManaOfAnyColorEffect(final TestAddManaOfAnyColorEffect effect) {
            super(effect);
        }

        @Override
        public TestAddManaOfAnyColorEffect copy() {
            return new TestAddManaOfAnyColorEffect(this);
        }

        List<Mana> getInternalNetMana() {
            return this.netMana;
        }
    }

    private static class TestActivatedManaAbility extends ActivatedManaAbilityImpl {

        TestActivatedManaAbility(Mana mana) {
            super(Zone.BATTLEFIELD, new BasicManaEffect(mana), new TapSourceCost());
            this.netMana.add(mana.copy());
        }

        private TestActivatedManaAbility(final TestActivatedManaAbility ability) {
            super(ability);
        }

        @Override
        public TestActivatedManaAbility copy() {
            return new TestActivatedManaAbility(this);
        }

        List<Mana> getInternalNetMana() {
            return this.netMana;
        }
    }

    private static class TestTriggeredManaAbility extends TriggeredManaAbility {

        TestTriggeredManaAbility(Mana mana) {
            super(Zone.BATTLEFIELD, new BasicManaEffect(mana));
            this.netMana.add(mana.copy());
        }

        private TestTriggeredManaAbility(final TestTriggeredManaAbility ability) {
            super(ability);
        }

        @Override
        public TestTriggeredManaAbility copy() {
            return new TestTriggeredManaAbility(this);
        }

        @Override
        public boolean checkEventType(GameEvent event, Game game) {
            return false;
        }

        @Override
        public boolean checkTrigger(GameEvent event, Game game) {
            return false;
        }

        List<Mana> getInternalNetMana() {
            return this.netMana;
        }
    }

    @Test
    public void test_AddManaOfTwoDifferentColorsEffect_GetNetManaReturnsCopies() {
        AddManaOfTwoDifferentColorsEffect effect = new AddManaOfTwoDifferentColorsEffect();
        List<Mana> first = effect.getNetMana(null, null);
        Assert.assertEquals(20, first.size());

        // Mutate every returned Mana and clear the returned list
        for (Mana mana : first) {
            mana.setToMana(Mana.WhiteMana(99));
        }
        first.clear();

        // Both a repeat call and a brand-new effect instance must remain intact
        List<Mana> second = effect.getNetMana(null, null);
        Assert.assertEquals(20, second.size());
        for (Mana mana : second) {
            Assert.assertEquals("Every option must still have 2 mana: " + mana, 2, mana.count());
            Assert.assertEquals("Every option must still have 2 different colors: " + mana, 2, mana.getDifferentColors());
        }

        AddManaOfTwoDifferentColorsEffect other = new AddManaOfTwoDifferentColorsEffect();
        List<Mana> otherNet = other.getNetMana(null, null);
        Assert.assertEquals(20, otherNet.size());
        for (Mana mana : otherNet) {
            Assert.assertEquals("Other instance must still have 2 mana: " + mana, 2, mana.count());
        }
    }

    @Test
    public void test_AddManaOfAnyColorEffect_GetNetManaAndCopyIsolation() {
        TestAddManaOfAnyColorEffect original = new TestAddManaOfAnyColorEffect(1);
        TestAddManaOfAnyColorEffect copied = original.copy();

        // 1. Mutating Mana returned from getNetMana must not affect the effect or its copy
        List<Mana> netMana = original.getNetMana(null, null);
        Assert.assertEquals(1, netMana.size());
        netMana.get(0).setToMana(Mana.BlackMana(1));

        Assert.assertEquals(Mana.AnyMana(1), original.getNetMana(null, null).get(0));
        Assert.assertEquals(Mana.AnyMana(1), copied.getNetMana(null, null).get(0));

        // 2. Copy constructor must deep-copy internal netMana elements
        Assert.assertNotSame(original.getInternalNetMana().get(0), copied.getInternalNetMana().get(0));
        original.getInternalNetMana().get(0).setToMana(Mana.RedMana(5));
        Assert.assertEquals(Mana.AnyMana(1), copied.getNetMana(null, null).get(0));
    }

    @Test
    public void test_AddManaFromColorChoicesEffect_GetNetManaReturnsCopies() {
        AddManaFromColorChoicesEffect effect = new AddManaFromColorChoicesEffect(ManaType.BLACK, ManaType.RED);

        List<Mana> fromGameMethod = effect.getNetMana(null, null);
        Assert.assertEquals(2, fromGameMethod.size());
        fromGameMethod.get(0).setToMana(Mana.GreenMana(5));
        fromGameMethod.clear();

        List<Mana> fromNoArgMethod = effect.getNetMana();
        Assert.assertEquals(2, fromNoArgMethod.size());
        Assert.assertEquals(Mana.BlackMana(1), fromNoArgMethod.get(0));
        Assert.assertEquals(Mana.RedMana(1), fromNoArgMethod.get(1));

        fromNoArgMethod.get(1).setToMana(Mana.WhiteMana(7));
        fromNoArgMethod.clear();

        List<Mana> afterMutation = effect.getNetMana(null, null);
        Assert.assertEquals(2, afterMutation.size());
        Assert.assertEquals(Mana.BlackMana(1), afterMutation.get(0));
        Assert.assertEquals(Mana.RedMana(1), afterMutation.get(1));
    }

    @Test
    public void test_ActivatedManaAbilityImpl_CopyDeepCopiesNetMana() {
        TestActivatedManaAbility original = new TestActivatedManaAbility(Mana.GreenMana(1));
        TestActivatedManaAbility copied = original.copy();

        Assert.assertNotSame(original.getInternalNetMana().get(0), copied.getInternalNetMana().get(0));
        original.getInternalNetMana().get(0).setToMana(Mana.BlackMana(3));

        Assert.assertEquals(Mana.GreenMana(1), copied.getNetMana(null).get(0));
    }

    @Test
    public void test_SimpleManaAbility_UnpredictableGetNetManaReturnsCopies() {
        SimpleManaAbility ability = new SimpleManaAbility(
                Zone.BATTLEFIELD, new BasicManaEffect(Mana.RedMana(1)), new TapSourceCost(), false
        );
        ability.netMana.add(Mana.RedMana(1));

        List<Mana> first = ability.getNetMana(null);
        Assert.assertEquals(1, first.size());
        first.get(0).setToMana(Mana.BlackMana(4));

        List<Mana> second = ability.getNetMana(null);
        Assert.assertEquals(1, second.size());
        Assert.assertEquals(Mana.RedMana(1), second.get(0));
    }

    @Test
    public void test_TriggeredManaAbility_CopyAndNullGameGetNetManaReturnCopies() {
        TestTriggeredManaAbility original = new TestTriggeredManaAbility(Mana.BlueMana(1));
        TestTriggeredManaAbility copied = original.copy();

        // 1. Mutating Mana returned from getNetMana(null) must not affect internal netMana
        List<Mana> first = original.getNetMana(null);
        Assert.assertEquals(1, first.size());
        first.get(0).setToMana(Mana.WhiteMana(2));
        Assert.assertEquals(Mana.BlueMana(1), original.getNetMana(null).get(0));

        // 2. Copy constructor must deep-copy internal netMana elements
        Assert.assertNotSame(original.getInternalNetMana().get(0), copied.getInternalNetMana().get(0));
        original.getInternalNetMana().get(0).setToMana(Mana.RedMana(5));
        Assert.assertEquals(Mana.BlueMana(1), copied.getNetMana(null).get(0));
    }

    @Test
    public void test_LimitedTimesPerTurnActivatedManaAbility_ConstructorDeepCopiesMana() {
        Mana input1 = Mana.BlackMana(1);
        Mana input2 = Mana.RedMana(1);
        List<Mana> inputList = new ArrayList<>(Arrays.asList(input1, input2));

        LimitedTimesPerTurnActivatedManaAbility ability = new LimitedTimesPerTurnActivatedManaAbility(
                Zone.BATTLEFIELD,
                new AddManaFromColorChoicesEffect(ManaType.BLACK, ManaType.RED),
                new TapSourceCost(),
                1,
                inputList
        );

        input1.setToMana(Mana.GreenMana(9));
        input2.setToMana(Mana.WhiteMana(9));
        inputList.clear();

        List<Mana> netMana = ability.getNetMana(null);
        Assert.assertEquals(2, netMana.size());
        Assert.assertEquals(Mana.BlackMana(1), netMana.get(0));
        Assert.assertEquals(Mana.RedMana(1), netMana.get(1));
    }

    @Test
    public void test_ConditionalColoredManaAbility_ConstructorDeepCopiesMana() {
        Mana input = Mana.GreenMana(1);
        ConditionalColoredManaAbility ability = new ConditionalColoredManaAbility(
                new TapSourceCost(), input, new InstantOrSorcerySpellManaBuilder()
        );

        input.setToMana(Mana.BlackMana(5));

        Assert.assertEquals(Mana.GreenMana(1), ability.getNetMana(null).get(0));
        AddConditionalManaEffect effect = (AddConditionalManaEffect) ability.getEffects().get(0);
        Assert.assertEquals(Mana.GreenMana(1), effect.getMana());
    }

    @Test
    public void test_AddConditionalManaEffect_ConstructorAndGetManaReturnCopies() {
        Mana input = Mana.WhiteMana(1);
        AddConditionalManaEffect effect = new AddConditionalManaEffect(input, new InstantOrSorcerySpellManaBuilder());

        input.setToMana(Mana.RedMana(3));
        Assert.assertEquals(Mana.WhiteMana(1), effect.getMana());

        Mana returned = effect.getMana();
        returned.setToMana(Mana.BlueMana(4));
        Assert.assertEquals(Mana.WhiteMana(1), effect.getMana());
    }
}
