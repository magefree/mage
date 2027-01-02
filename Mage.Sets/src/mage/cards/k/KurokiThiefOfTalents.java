package mage.cards.k;

import mage.MageInt;
import mage.abilities.Ability;
import mage.abilities.effects.OneShotEffect;
import mage.abilities.effects.common.counter.AddCountersSourceEffect;
import mage.abilities.keyword.MenaceAbility;
import mage.abilities.triggers.BeginningOfEndStepTriggeredAbility;
import mage.cards.CardImpl;
import mage.cards.CardSetInfo;
import mage.cards.CardsImpl;
import mage.constants.CardType;
import mage.constants.Outcome;
import mage.constants.SubType;
import mage.constants.SuperType;
import mage.counters.CounterType;
import mage.filter.StaticFilters;
import mage.game.Game;
import mage.game.events.DrawCardEvent;
import mage.players.Player;
import mage.target.common.TargetOpponent;
import mage.util.CardUtil;

import java.util.UUID;

public final class KurokiThiefOfTalents extends CardImpl {

    public KurokiThiefOfTalents(UUID ownerId, CardSetInfo setInfo) {
        super(ownerId, setInfo, new CardType[]{CardType.CREATURE}, "{4}{B}");

        this.supertype.add(SuperType.LEGENDARY);
        this.subtype.add(SubType.SPIRIT);
        this.power = new MageInt(4);
        this.toughness = new MageInt(4);

        // Menace
        this.addAbility(new MenaceAbility(false));

        // At the beginning of your end step, target opponent may draw four cards. If they do, look at that player's hand and you may cast a spell from their hand without paying its mana cost. If they don't, put two +1/+1 counters on Kuroki.
        Ability ability = new BeginningOfEndStepTriggeredAbility(new KurokiThiefOfTalentsEffect());
        ability.addTarget(new TargetOpponent());
        this.addAbility(ability);
    }

    private KurokiThiefOfTalents(final KurokiThiefOfTalents card) {
        super(card);
    }

    @Override
    public KurokiThiefOfTalents copy() {
        return new KurokiThiefOfTalents(this);
    }
}

class KurokiThiefOfTalentsEffect extends OneShotEffect {

    KurokiThiefOfTalentsEffect() {
        super(Outcome.PlayForFree);
        staticText = "target opponent may draw four cards. If they do, look at that player's hand and you may cast a spell "
                + "from their hand without paying its mana cost. If they don't, put two +1/+1 counters on {this}";
    }

    private KurokiThiefOfTalentsEffect(final KurokiThiefOfTalentsEffect effect) {
        super(effect);
    }

    @Override
    public KurokiThiefOfTalentsEffect copy() {
        return new KurokiThiefOfTalentsEffect(this);
    }

    @Override
    public boolean apply(Game game, Ability source) {
        Player controller = game.getPlayer(source.getControllerId());
        Player opponent = game.getPlayer(getTargetPointer().getFirst(game, source));
        if (controller == null || opponent == null) {
            return false;
        }
        // 121.3 a player who can't draw cards can't choose to draw
        boolean canDraw = !game.getContinuousEffects().preventedByRuleModification(
                new DrawCardEvent(opponent.getId(), source, null), null, game, true
        );
        if (!canDraw || !opponent.chooseUse(
                Outcome.DrawCard, "Draw four cards?",
                "If you do, " + controller.getName() + " looks at your hand and may cast a spell from it without paying its mana cost. "
                        + "If you don't, put two +1/+1 counters on the source creature.",
                "Draw", "Don't draw", source, game
        )) {
            return new AddCountersSourceEffect(CounterType.P1P1.createInstance(2)).apply(game, source);
        }
        opponent.drawCards(4, source, game);
        controller.lookAtCards(source, opponent.getName() + "'s hand", opponent.getHand(), game);
        CardUtil.castSpellWithAttributesForFree(
                controller, source, game, new CardsImpl(opponent.getHand()), StaticFilters.FILTER_CARD
        );
        return true;
    }
}
