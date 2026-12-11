package mage.cards.g;

import mage.MageInt;
import mage.abilities.Ability;
import mage.abilities.ActivatedAbility;
import mage.abilities.common.SimpleActivatedAbility;
import mage.abilities.common.delayed.AtTheBeginOfNextEndStepDelayedTriggeredAbility;
import mage.abilities.costs.common.TapSourceCost;
import mage.abilities.costs.mana.ManaCostsImpl;
import mage.abilities.effects.Effect;
import mage.abilities.effects.OneShotEffect;
import mage.abilities.effects.common.ReturnToBattlefieldUnderOwnerControlWithCounterTargetEffect;
import mage.cards.Card;
import mage.cards.CardImpl;
import mage.cards.CardSetInfo;
import mage.cards.Cards;
import mage.cards.CardsImpl;
import mage.constants.*;
import mage.counters.CounterType;
import mage.counters.Counters;
import mage.filter.StaticFilters;
import mage.game.Game;
import mage.game.permanent.Permanent;
import mage.players.Player;
import mage.target.TargetPermanent;
import mage.target.targetpointer.FixedTargets;
import mage.util.CardUtil;

import java.util.Set;
import java.util.UUID;

/**
 * @author Susucr, JayDi85
 */
public final class GilraenDunedainProtector extends CardImpl {

    public GilraenDunedainProtector(UUID ownerId, CardSetInfo setInfo) {
        super(ownerId, setInfo, new CardType[]{CardType.CREATURE}, "{2}{W}");

        this.supertype.add(SuperType.LEGENDARY);
        this.subtype.add(SubType.HUMAN);
        this.subtype.add(SubType.NOBLE);
        this.power = new MageInt(2);
        this.toughness = new MageInt(3);

        // {2}, {T}: Exile another target creature you control. You may return that card to the battlefield under its owner's control. If you don't, at the beginning of the next end step, return that card to the battlefield under its owner's control with a vigilance counter and a lifelink counter on it.
        ActivatedAbility ability = new SimpleActivatedAbility(
                new GilraenDunedainProtectorEffect(),
                new ManaCostsImpl<>("{2}")
        );
        ability.addCost(new TapSourceCost());
        ability.addTarget(new TargetPermanent(StaticFilters.FILTER_ANOTHER_TARGET_CREATURE_YOU_CONTROL));

        this.addAbility(ability);
    }

    private GilraenDunedainProtector(final GilraenDunedainProtector card) {
        super(card);
    }

    @Override
    public GilraenDunedainProtector copy() {
        return new GilraenDunedainProtector(this);
    }
}

class GilraenDunedainProtectorEffect extends OneShotEffect {

    private static final Counters counters = new Counters();

    static {
        counters.addCounter(CounterType.VIGILANCE.createInstance())
                .addCounter(CounterType.LIFELINK.createInstance());
    }

    GilraenDunedainProtectorEffect() {
        super(Outcome.Benefit);
        staticText = "Exile another target creature you control. You may return that card to the battlefield "
                + "under its owner's control. If you don't, at the beginning of the next end step, return "
                + "that card to the battlefield under its owner's control with a vigilance counter and "
                + "a lifelink counter on it.";
    }

    private GilraenDunedainProtectorEffect(final GilraenDunedainProtectorEffect effect) {
        super(effect);
    }

    @Override
    public GilraenDunedainProtectorEffect copy() {
        return new GilraenDunedainProtectorEffect(this);
    }

    @Override
    public boolean apply(Game game, Ability source) {
        Permanent permanent = game.getPermanent(source.getFirstTarget());
        Player controller = game.getPlayer(source.getControllerId());
        if (permanent == null || controller == null) {
            return false;
        }

        // Exile another target creature you control.
        controller.moveCardsToExile(permanent, source, game, true, CardUtil.getExileZoneId(game, source), CardUtil.getSourceName(game, source));
        game.processAction();

        Set<Card> exiledCards = CardUtil.getAllCardsFromPermanentLeftBattlefield(permanent, game);
        if (controller.chooseUse(Outcome.Neutral, "Return that card to the battlefield now?", source, game)) {
            // return that card to the battlefield under its owner's control.
            Cards cards = new CardsImpl(exiledCards);
            cards.retainZone(Zone.EXILED, game);
            if (!cards.isEmpty()) {
                controller.moveCards(cards.getCards(game), Zone.BATTLEFIELD, source, game, false, false, true, null);
            }
        } else {
            // at the beginning of the next end step, return that card to the battlefield under
            // its owner's control with a vigilance counter and a lifelink counter on it.
            Effect effect = new ReturnToBattlefieldUnderOwnerControlWithCounterTargetEffect(counters)
                    .withCountersText("a vigilance counter and a lifelink counter");
            effect.setTargetPointer(new FixedTargets(exiledCards, game));
            game.addDelayedTriggeredAbility(new AtTheBeginOfNextEndStepDelayedTriggeredAbility(effect), source);
        }

        return true;
    }
}
