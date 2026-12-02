package mage.cards.h;

import mage.abilities.Ability;
import mage.abilities.condition.Condition;
import mage.abilities.decorator.ConditionalOneShotEffect;
import mage.abilities.effects.common.DestroyTargetEffect;
import mage.abilities.effects.common.TargetsDamageTargetsEffect;
import mage.abilities.keyword.BeholdAbility;
import mage.cards.CardImpl;
import mage.cards.CardSetInfo;
import mage.constants.CardType;
import mage.constants.SubType;
import mage.filter.FilterPermanent;
import mage.filter.common.FilterArtifactOrEnchantmentPermanent;
import mage.filter.common.FilterControlledCreaturePermanent;
import mage.filter.common.FilterCreaturePermanent;
import mage.filter.predicate.Predicates;
import mage.filter.predicate.other.AnotherTargetPredicate;
import mage.game.Game;
import mage.target.TargetPermanent;
import mage.target.targetadjustment.TargetAdjuster;
import mage.target.targetpointer.ThirdTargetPointer;
import mage.util.CardUtil;

import java.util.UUID;

/**
 * @author DarioBarrabinoDev
 */
public final class HulksThunderclap extends CardImpl {

    private static final FilterPermanent filterDealer = new FilterControlledCreaturePermanent("creature you control");
    private static final FilterPermanent filter = new FilterCreaturePermanent("another target creature");

    static {
        filterDealer.add(new AnotherTargetPredicate(1));
        filter.add(new AnotherTargetPredicate(3));
    }

    public HulksThunderclap(UUID ownerId, CardSetInfo setInfo) {
        super(ownerId, setInfo, new CardType[]{CardType.SORCERY}, "{1}{G}");

        // As an additional cost to cast this spell, you may behold a Gamma creature.
        this.addAbility(new BeholdAbility(SubType.GAMMA, true));

        // Target creature you control deals damage equal to its power to another target creature.
        this.getSpellAbility().addEffect(new TargetsDamageTargetsEffect(true)
                .setText("target creature you control deals damage equal to its power to another target creature"));
        this.getSpellAbility().addTarget(new TargetPermanent(filterDealer).setTargetTag(1));
        this.getSpellAbility().addTarget(new TargetPermanent(filter).setTargetTag(3));

        // If this spell's additional cost was paid, destroy target noncreature artifact or noncreature enchantment.
        this.getSpellAbility().addEffect(new ConditionalOneShotEffect(
                new DestroyTargetEffect(), BeheldGammaCreatureCondition.instance,
                "If this spell's additional cost was paid, " +
                        "destroy target noncreature artifact or noncreature enchantment"
        ).setTargetPointer(new ThirdTargetPointer()));
        this.getSpellAbility().setTargetAdjuster(HulksThunderclapAdjuster.instance);
    }

    private HulksThunderclap(final HulksThunderclap card) {
        super(card);
    }

    @Override
    public HulksThunderclap copy() {
        return new HulksThunderclap(this);
    }
}

enum BeheldGammaCreatureCondition implements Condition {
    instance;

    @Override
    public boolean apply(Game game, Ability source) {
        return CardUtil.checkSourceCostsTagExists(game, source, BeholdAbility.BEHOLD_ACTIVATION_VALUE_KEY);
    }

    @Override
    public String toString() {
        return "a Gamma creature was beheld";
    }
}

enum HulksThunderclapAdjuster implements TargetAdjuster {
    instance;

    private static final FilterPermanent filter
            = new FilterArtifactOrEnchantmentPermanent("noncreature artifact or noncreature enchantment");

    static {
        filter.add(Predicates.not(CardType.CREATURE.getPredicate()));
    }

    @Override
    public void adjustTargets(Ability ability, Game game) {
        if (BeheldGammaCreatureCondition.instance.apply(game, ability)) {
            ability.addTarget(new TargetPermanent(filter));
        }
    }
}
