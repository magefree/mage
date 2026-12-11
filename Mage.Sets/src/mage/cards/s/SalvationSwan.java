package mage.cards.s;

import mage.MageInt;
import mage.abilities.Ability;
import mage.abilities.common.EntersBattlefieldThisOrAnotherTriggeredAbility;
import mage.abilities.effects.common.ExileReturnBattlefieldNextEndStepTargetEffect;
import mage.abilities.keyword.FlashAbility;
import mage.abilities.keyword.FlyingAbility;
import mage.cards.CardImpl;
import mage.cards.CardSetInfo;
import mage.constants.CardType;
import mage.constants.SubType;
import mage.counters.CounterType;
import mage.filter.FilterPermanent;
import mage.filter.common.FilterControlledCreaturePermanent;
import mage.filter.common.FilterControlledPermanent;
import mage.filter.predicate.Predicates;
import mage.filter.predicate.mageobject.AbilityPredicate;
import mage.target.TargetPermanent;

import java.util.UUID;

/**
 * @author Susucr
 */
public final class SalvationSwan extends CardImpl {

    private static final FilterPermanent filterBird = new FilterControlledPermanent(SubType.BIRD, "Bird you control");
    private static final FilterPermanent filterWithoutFlying = new FilterControlledCreaturePermanent("creature you control without flying");

    static {
        filterWithoutFlying.add(Predicates.not(new AbilityPredicate(FlyingAbility.class)));
    }

    public SalvationSwan(UUID ownerId, CardSetInfo setInfo) {
        super(ownerId, setInfo, new CardType[]{CardType.CREATURE}, "{3}{W}");

        this.subtype.add(SubType.BIRD);
        this.subtype.add(SubType.CLERIC);
        this.power = new MageInt(3);
        this.toughness = new MageInt(3);

        // Flash
        this.addAbility(FlashAbility.getInstance());

        // Flying
        this.addAbility(FlyingAbility.getInstance());

        // Whenever Salvation Swan or another Bird you control enters, exile up to one target creature you control without flying. Return it to the battlefield under its owner's control with a flying counter on it at the beginning of the next end step.
        Ability ability = new EntersBattlefieldThisOrAnotherTriggeredAbility(
                new ExileReturnBattlefieldNextEndStepTargetEffect()
                        .withCounter(CounterType.FLYING.createInstance())
                        .withTextThatCard(false),
                filterBird, false, false
        );
        ability.addTarget(new TargetPermanent(0, 1, filterWithoutFlying));
        this.addAbility(ability);
    }

    private SalvationSwan(final SalvationSwan card) {
        super(card);
    }

    @Override
    public SalvationSwan copy() {
        return new SalvationSwan(this);
    }
}
