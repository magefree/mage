package mage.cards.c;

import mage.MageInt;
import mage.abilities.Ability;
import mage.abilities.common.SimpleActivatedAbility;
import mage.abilities.costs.common.TapSourceCost;
import mage.abilities.costs.mana.GenericManaCost;
import mage.abilities.dynamicvalue.common.StrangeNewWorldsValue;
import mage.abilities.effects.OneShotEffect;
import mage.abilities.effects.ReplacementEffectImpl;
import mage.cards.Card;
import mage.cards.CardImpl;
import mage.cards.CardSetInfo;
import mage.constants.AbilityWord;
import mage.constants.CardType;
import mage.constants.Duration;
import mage.constants.Outcome;
import mage.constants.SubType;
import mage.constants.SuperType;
import mage.constants.Zone;
import mage.counters.CounterType;
import mage.filter.FilterCard;
import mage.filter.predicate.Predicates;
import mage.game.Game;
import mage.game.events.EntersTheBattlefieldEvent;
import mage.game.events.GameEvent;
import mage.game.permanent.Permanent;
import mage.players.Player;
import mage.target.common.TargetCardInHand;

import mage.util.CardUtil;

import java.util.UUID;

public final class ChiefMontgomeryScott extends CardImpl {

    public ChiefMontgomeryScott(UUID ownerId, CardSetInfo setInfo) {
        super(ownerId, setInfo, new CardType[]{CardType.CREATURE}, "{2}{G}{U}");
        this.supertype.add(SuperType.LEGENDARY);
        this.addSubType(SubType.HUMAN, SubType.ARTIFICER);
        this.power = new MageInt(3);
        this.toughness = new MageInt(3);

        // Strange new worlds — {6}, {T}: You may put a creature or Spacecraft card from your hand onto the battlefield. It enters with X additional +1/+1 counters on it if it's a creature and X additional charge counters on it if it's a Spacecraft, where X is the number of differently named lands you control.
        Ability ability = new SimpleActivatedAbility(new ChiefMontgomeryScottEffect(), new GenericManaCost(6));
        ability.addCost(new TapSourceCost());
        ability.setAbilityWord(AbilityWord.STRANGE_NEW_WORLDS);
        this.addAbility(ability);
    }

    private ChiefMontgomeryScott(final ChiefMontgomeryScott card) {
        super(card);
    }

    @Override
    public ChiefMontgomeryScott copy() {
        return new ChiefMontgomeryScott(this);
    }
}

final class ChiefMontgomeryScottEffect extends OneShotEffect {

    ChiefMontgomeryScottEffect() {
        super(Outcome.PutCardInPlay);
        staticText = "You may put a creature or Spacecraft card from your hand onto the battlefield. It enters with X additional +1/+1 counters on it if it's a creature and X additional charge counters on it if it's a Spacecraft, where X is the number of differently named lands you control";
    }

    private ChiefMontgomeryScottEffect(final ChiefMontgomeryScottEffect effect) {
        super(effect);
    }

    @Override
    public boolean apply(Game game, Ability source) {
        Player controller = game.getPlayer(source.getControllerId());
        if (controller == null) {
            return false;
        }
        FilterCard filter = new FilterCard("a creature or Spacecraft card");
        filter.add(Predicates.or(CardType.CREATURE.getPredicate(), SubType.SPACECRAFT.getPredicate()));
        TargetCardInHand choice = new TargetCardInHand(0, 1, filter);
        choice.withNotTarget(true);
        if (!controller.choose(outcome, choice, source, game) || choice.getFirstTarget() == null) {
            return false;
        }
        Card card = game.getCard(choice.getFirstTarget());
        if (card == null) {
            return false;
        }
        int count = StrangeNewWorldsValue.instance.calculate(game, source, this);
        String key = "ScottEntryCounters" + UUID.randomUUID();
        if (count > 0) {
            game.getState().setValue(key, Boolean.TRUE);
            game.addEffect(new ScottEntryCounters(CardUtil.getDefaultCardSideForBattlefield(game, card).getId(), count, key), source);
        }
        try {
            return controller.moveCards(card, Zone.BATTLEFIELD, source, game);
        } finally {
            game.getState().setValue(key, null);
        }
    }

    @Override
    public ChiefMontgomeryScottEffect copy() {
        return new ChiefMontgomeryScottEffect(this);
    }
}

final class ScottEntryCounters extends ReplacementEffectImpl {

    private final UUID entering;
    private final int count;
    private final String activeKey;

    ScottEntryCounters(UUID entering, int count, String activeKey) {
        super(Duration.EndOfTurn, Outcome.Benefit);
        this.entering = entering;
        this.count = count;
        this.activeKey = activeKey;
        staticText = "it enters with additional counters";
    }

    private ScottEntryCounters(final ScottEntryCounters effect) {
        super(effect);
        this.entering = effect.entering;
        this.count = effect.count;
        this.activeKey = effect.activeKey;
    }

    @Override
    public boolean checksEventType(GameEvent event, Game game) {
        return event.getType() == GameEvent.EventType.ENTERS_THE_BATTLEFIELD;
    }

    @Override
    public boolean applies(GameEvent event, Ability source, Game game) {
        return entering.equals(event.getTargetId()) && Boolean.TRUE.equals(game.getState().getValue(activeKey));
    }

    @Override
    public boolean replaceEvent(GameEvent event, Ability source, Game game) {
        Permanent permanent = ((EntersTheBattlefieldEvent) event).getTarget();
        if (permanent.isCreature(game)) {
            permanent.addCounters(CounterType.P1P1.createInstance(count), source.getControllerId(), source, game, event.getAppliedEffects());
        }
        if (permanent.hasSubtype(SubType.SPACECRAFT, game)) {
            permanent.addCounters(CounterType.CHARGE.createInstance(count), source.getControllerId(), source, game, event.getAppliedEffects());
        }
        discard();
        return false;
    }

    @Override
    public ScottEntryCounters copy() {
        return new ScottEntryCounters(this);
    }
}
