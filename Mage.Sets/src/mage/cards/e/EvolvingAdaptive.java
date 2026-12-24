package mage.cards.e;

import mage.MageInt;
import mage.abilities.common.EntersBattlefieldAllTriggeredAbility;
import mage.abilities.common.EntersBattlefieldWithCountersAbility;
import mage.abilities.common.SimpleStaticAbility;
import mage.abilities.dynamicvalue.DynamicValue;
import mage.abilities.dynamicvalue.common.CountersSourceCount;
import mage.abilities.effects.common.continuous.BoostSourceEffect;
import mage.abilities.effects.common.counter.AddCountersSourceEffect;
import mage.cards.CardImpl;
import mage.cards.CardSetInfo;
import mage.constants.CardType;
import mage.constants.Duration;
import mage.constants.SubType;
import mage.counters.CounterType;
import mage.filter.StaticFilters;
import mage.game.Game;
import mage.game.permanent.Permanent;
import mage.util.CardUtil;

import java.util.UUID;

/**
 * @author PurpleCrowbar
 */
public class EvolvingAdaptive extends CardImpl {

    public EvolvingAdaptive(UUID ownerId, CardSetInfo setInfo) {
        super(ownerId, setInfo, new CardType[]{CardType.CREATURE}, "{G}");
        this.subtype.add(SubType.PHYREXIAN, SubType.WARRIOR);
        this.power = new MageInt(0);
        this.toughness = new MageInt(0);

        // Evolving Adaptive enters the battlefield with an oil counter on it.
        this.addAbility(new EntersBattlefieldWithCountersAbility(CounterType.OIL.createInstance()));

        // Evolving Adaptive gets +1/+1 for each oil counter on it.
        DynamicValue oilCounters = new CountersSourceCount(CounterType.OIL);
        this.addAbility(new SimpleStaticAbility(new BoostSourceEffect(oilCounters, oilCounters, Duration.WhileOnBattlefield)
                .setText("{this} gets +1/+1 for each oil counter on it")));

        // Whenever another creature you control enters, if that creature has greater power or
        // toughness than Evolving Adaptive, put an oil counter on Evolving Adaptive.
        this.addAbility(new EvolvingAdaptiveTriggeredAbility());
    }

    private EvolvingAdaptive(final EvolvingAdaptive card) {
        super(card);
    }

    @Override
    public EvolvingAdaptive copy() {
        return new EvolvingAdaptive(this);
    }
}

class EvolvingAdaptiveTriggeredAbility extends EntersBattlefieldAllTriggeredAbility {

    public EvolvingAdaptiveTriggeredAbility() {
        super(new AddCountersSourceEffect(CounterType.OIL.createInstance()), StaticFilters.FILTER_ANOTHER_CREATURE_YOU_CONTROL);
        this.setTriggerPhrase("Whenever another creature enters the battlefield under your " +
                "control, if that creature has greater power or toughness than {this}, ");
    }

    private EvolvingAdaptiveTriggeredAbility(final EvolvingAdaptiveTriggeredAbility ability) {
        super(ability);
    }

    @Override
    public EvolvingAdaptiveTriggeredAbility copy() {
        return new EvolvingAdaptiveTriggeredAbility(this);
    }

    // The stored permanent keeps the entering creature's LKI if it has left.
    @Override
    public boolean checkInterveningIfClause(Game game) {
        Permanent sourcePermanent = getSourcePermanentOrLKI(game);
        return sourcePermanent != null
                && CardUtil
                .getEffectValueFromAbility(this, "permanentEnteringBattlefield", Permanent.class)
                .filter(permanent -> sourcePermanent.getPower().getValue() < permanent.getPower().getValue()
                        || sourcePermanent.getToughness().getValue() < permanent.getToughness().getValue())
                .isPresent();
    }
}
