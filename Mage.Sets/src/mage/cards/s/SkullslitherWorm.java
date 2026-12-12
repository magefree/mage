package mage.cards.s;

import mage.MageInt;
import mage.abilities.Ability;
import mage.abilities.common.EntersBattlefieldTriggeredAbility;
import mage.abilities.effects.OneShotEffect;
import mage.abilities.effects.common.discard.DiscardEachPlayerEffect;
import mage.cards.CardImpl;
import mage.cards.CardSetInfo;
import mage.cards.Cards;
import mage.constants.CardType;
import mage.constants.Outcome;
import mage.constants.SubType;
import mage.constants.TargetController;
import mage.counters.CounterType;
import mage.game.Game;
import mage.game.permanent.Permanent;

import java.util.Map;
import java.util.UUID;

/**
 * @author PurpleCrowbar, JayDi85
 */
public final class SkullslitherWorm extends CardImpl {

    public SkullslitherWorm(UUID ownerId, CardSetInfo setInfo) {
        super(ownerId, setInfo, new CardType[]{CardType.CREATURE}, "{3}{B}");
        this.subtype.add(SubType.WORM);
        this.power = new MageInt(3);
        this.toughness = new MageInt(3);

        // When Skullslither Worm enters the battlefield, each opponent discards a card.
        // For each opponent who can't, put two +1/+1 counters on Skullslither Worm.
        this.addAbility(new EntersBattlefieldTriggeredAbility(new SkullslitherWormEffect()));
    }

    private SkullslitherWorm(final SkullslitherWorm card) {
        super(card);
    }

    @Override
    public SkullslitherWorm copy() {
        return new SkullslitherWorm(this);
    }
}

class SkullslitherWormEffect extends OneShotEffect {

    SkullslitherWormEffect() {
        super(Outcome.Benefit);
        this.staticText = "each opponent discards a card. For each opponent who can't, put two +1/+1 counters on {this}";
    }

    private SkullslitherWormEffect(final SkullslitherWormEffect effect) {
        super(effect);
    }

    @Override
    public SkullslitherWormEffect copy() {
        return new SkullslitherWormEffect(this);
    }

    @Override
    public boolean apply(Game game, Ability source) {
        Permanent permanent = game.getPermanent(source.getSourceId());
        Map<UUID, Cards> discarded = DiscardEachPlayerEffect.doDiscard(game, source, TargetController.OPPONENT, 1);
        if (permanent != null) {
            for (Cards cards : discarded.values()) {
                if (cards.isEmpty()) {
                    permanent.addCounters(CounterType.P1P1.createInstance(2), source, game);
                }
            }
        }
        return true;
    }
}
