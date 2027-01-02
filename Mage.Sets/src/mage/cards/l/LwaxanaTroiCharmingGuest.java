package mage.cards.l;

import mage.MageInt;
import mage.MageObjectReference;
import mage.abilities.Ability;
import mage.abilities.common.SimpleActivatedAbility;
import mage.abilities.common.SimpleStaticAbility;
import mage.abilities.costs.common.TapSourceCost;
import mage.abilities.costs.mana.ManaCostsImpl;
import mage.abilities.effects.OneShotEffect;
import mage.abilities.effects.ReplacementEffectImpl;
import mage.abilities.effects.common.SkipUntapOptionalSourceEffect;
import mage.cards.CardImpl;
import mage.cards.CardSetInfo;
import mage.constants.CardType;
import mage.constants.Duration;
import mage.constants.Outcome;
import mage.constants.SubType;
import mage.constants.SuperType;
import mage.filter.StaticFilters;
import mage.game.Game;
import mage.game.events.GameEvent;
import mage.game.events.NumberOfTriggersEvent;
import mage.game.permanent.Permanent;
import mage.target.TargetPermanent;

import java.util.UUID;

public final class LwaxanaTroiCharmingGuest extends CardImpl {

    public LwaxanaTroiCharmingGuest(UUID ownerId, CardSetInfo setInfo) {
        super(ownerId, setInfo, new CardType[]{CardType.CREATURE}, "{1}{R}");
        this.supertype.add(SuperType.LEGENDARY);
        this.subtype.add(SubType.BETAZOID);
        this.subtype.add(SubType.ADVISOR);
        this.power = new MageInt(2);
        this.toughness = new MageInt(2);

        // You may choose not to untap Lwaxana Troi during your untap step.
        this.addAbility(new SimpleStaticAbility(new SkipUntapOptionalSourceEffect()));

        // {2}, {T}: Choose another target creature you control. For as long as Lwaxana Troi remains tapped, if a triggered ability of that creature triggers, that ability triggers an additional time.
        Ability ability = new SimpleActivatedAbility(new LwaxanaChooseCreatureEffect(), new ManaCostsImpl<>("{2}"));
        ability.addCost(new TapSourceCost());
        ability.addTarget(new TargetPermanent(StaticFilters.FILTER_CONTROLLED_ANOTHER_CREATURE));
        this.addAbility(ability);
    }

    private LwaxanaTroiCharmingGuest(final LwaxanaTroiCharmingGuest card) {
        super(card);
    }

    @Override
    public LwaxanaTroiCharmingGuest copy() {
        return new LwaxanaTroiCharmingGuest(this);
    }
}

class LwaxanaChooseCreatureEffect extends OneShotEffect {

    LwaxanaChooseCreatureEffect() {
        super(Outcome.Benefit);
        staticText = "Choose another target creature you control. For as long as {this} remains tapped, "
                + "if a triggered ability of that creature triggers, that ability triggers an additional time";
    }

    private LwaxanaChooseCreatureEffect(final LwaxanaChooseCreatureEffect effect) {
        super(effect);
    }

    @Override
    public LwaxanaChooseCreatureEffect copy() {
        return new LwaxanaChooseCreatureEffect(this);
    }

    @Override
    public boolean apply(Game game, Ability source) {
        Permanent creature = game.getPermanent(getTargetPointer().getFirst(game, source));
        Permanent lwaxana = source.getSourcePermanentIfItStillExists(game);
        if (creature == null || lwaxana == null || !lwaxana.isTapped()) {
            return false;
        }
        game.addEffect(new LwaxanaDoubleTriggerEffect(new MageObjectReference(creature, game)), source);
        return true;
    }
}

class LwaxanaDoubleTriggerEffect extends ReplacementEffectImpl {

    private final MageObjectReference creature;

    LwaxanaDoubleTriggerEffect(MageObjectReference creature) {
        super(Duration.Custom, Outcome.Benefit);
        this.creature = creature;
    }

    private LwaxanaDoubleTriggerEffect(final LwaxanaDoubleTriggerEffect effect) {
        super(effect);
        this.creature = effect.creature;
    }

    @Override
    public LwaxanaDoubleTriggerEffect copy() {
        return new LwaxanaDoubleTriggerEffect(this);
    }

    @Override
    public boolean isInactive(Ability source, Game game) {
        Permanent lwaxana = source.getSourcePermanentIfItStillExists(game);
        return lwaxana == null || !lwaxana.isTapped();
    }

    @Override
    public boolean checksEventType(GameEvent event, Game game) {
        return event.getType() == GameEvent.EventType.NUMBER_OF_TRIGGERS;
    }

    @Override
    public boolean applies(GameEvent event, Ability source, Game game) {
        NumberOfTriggersEvent trigger = (NumberOfTriggersEvent) event;
        Ability triggered = trigger.getSourceTrigger();
        if (!creature.getSourceId().equals(triggered.getSourceId())) {
            return false;
        }
        if (creature.getPermanent(game) != null) {
            return true;
        }
        return trigger.getLeftPermanents(game).stream().anyMatch(permanent -> creature.refersTo(permanent, game));
    }

    @Override
    public boolean replaceEvent(GameEvent event, Ability source, Game game) {
        event.setAmount(event.getAmount() + 1);
        return false;
    }
}
