package mage.cards.d;

import mage.MageInt;
import mage.abilities.Ability;
import mage.abilities.common.ActivateAsSorceryActivatedAbility;
import mage.abilities.common.SpellCastControllerTriggeredAbility;
import mage.abilities.costs.mana.ManaCostsImpl;
import mage.abilities.effects.OneShotEffect;
import mage.abilities.effects.common.DamagePlayersEffect;
import mage.abilities.effects.common.DrawCardSourceControllerEffect;
import mage.cards.CardImpl;
import mage.cards.CardSetInfo;
import mage.choices.Choice;
import mage.choices.ChoiceImpl;
import mage.constants.CardType;
import mage.constants.Outcome;
import mage.constants.SubType;
import mage.constants.SuperType;
import mage.constants.TargetController;
import mage.counters.Counter;
import mage.filter.StaticFilters;
import mage.game.Game;
import mage.game.permanent.Permanent;
import mage.game.stack.Spell;
import mage.players.Player;
import mage.target.common.TargetControlledPermanent;

import java.util.LinkedHashSet;
import java.util.UUID;

public final class DathonHisHeartOpen extends CardImpl {

    public DathonHisHeartOpen(UUID ownerId, CardSetInfo setInfo) {
        super(ownerId, setInfo, new CardType[]{CardType.CREATURE}, "{G}{U}{R}");
        this.supertype.add(SuperType.LEGENDARY);
        this.subtype.add(SubType.TAMARIAN);
        this.subtype.add(SubType.OFFICER);
        this.power = new MageInt(3);
        this.toughness = new MageInt(3);

        // Whenever you cast an enchantment spell, draw a card. If it's a Saga spell, Dathon deals 2 damage to each opponent.
        Ability cast = new SpellCastControllerTriggeredAbility(
                new DrawCardSourceControllerEffect(1), StaticFilters.FILTER_SPELL_AN_ENCHANTMENT, false
        );
        cast.addEffect(new DathonSagaDamageEffect());
        this.addAbility(cast);

        // {2}: Choose a counter on target enchantment you control. Put another counter of that kind on it. Activate only as a sorcery.
        Ability counter = new ActivateAsSorceryActivatedAbility(new DathonCounterEffect(), new ManaCostsImpl<>("{2}"));
        counter.addTarget(new TargetControlledPermanent(StaticFilters.FILTER_CONTROLLED_PERMANENT_ENCHANTMENT));
        this.addAbility(counter);
    }

    private DathonHisHeartOpen(final DathonHisHeartOpen card) {
        super(card);
    }

    @Override
    public DathonHisHeartOpen copy() {
        return new DathonHisHeartOpen(this);
    }
}

class DathonSagaDamageEffect extends OneShotEffect {

    DathonSagaDamageEffect() {
        super(Outcome.Damage);
        staticText = "If it's a Saga spell, {this} deals 2 damage to each opponent";
    }

    private DathonSagaDamageEffect(final DathonSagaDamageEffect effect) {
        super(effect);
    }

    @Override
    public DathonSagaDamageEffect copy() {
        return new DathonSagaDamageEffect(this);
    }

    @Override
    public boolean apply(Game game, Ability source) {
        Object spell = getValue("spellCast");
        if (spell instanceof Spell && ((Spell) spell).hasSubtype(SubType.SAGA, game)) {
            return new DamagePlayersEffect(2, TargetController.OPPONENT).apply(game, source);
        }
        return true;
    }
}

class DathonCounterEffect extends OneShotEffect {

    DathonCounterEffect() {
        super(Outcome.Benefit);
        staticText = "Choose a counter on target enchantment you control. Put another counter of that kind on it";
    }

    private DathonCounterEffect(final DathonCounterEffect effect) {
        super(effect);
    }

    @Override
    public DathonCounterEffect copy() {
        return new DathonCounterEffect(this);
    }

    @Override
    public boolean apply(Game game, Ability source) {
        Player controller = game.getPlayer(source.getControllerId());
        Permanent enchantment = game.getPermanent(getTargetPointer().getFirst(game, source));
        if (controller == null || enchantment == null || enchantment.getCounters(game).isEmpty()) {
            return false;
        }
        Choice choice = new ChoiceImpl(true);
        choice.setMessage("Choose a counter on " + enchantment.getName());
        choice.setChoices(new LinkedHashSet<>(enchantment.getCounters(game).keySet()));
        if (!controller.choose(outcome, choice, game)) {
            return false;
        }
        return enchantment.addCounters(new Counter(choice.getChoice(), 1), source, game);
    }
}
