package mage.cards.s;

import mage.MageInt;
import mage.abilities.Ability;
import mage.abilities.common.SimpleActivatedAbility;
import mage.abilities.common.delayed.ReflexiveTriggeredAbility;
import mage.abilities.costs.common.TapSourceCost;
import mage.abilities.effects.OneShotEffect;
import mage.abilities.effects.common.counter.AddCountersTargetEffect;
import mage.cards.CardImpl;
import mage.cards.CardSetInfo;
import mage.cards.Cards;
import mage.constants.CardType;
import mage.constants.Outcome;
import mage.constants.SubType;
import mage.constants.SuperType;
import mage.counters.CounterType;
import mage.filter.common.FilterArtifactPermanent;
import mage.game.Game;
import mage.players.Player;
import mage.target.TargetPermanent;

import java.util.UUID;

public final class SevenOfNineTertiaryAdjunct extends CardImpl {

    public SevenOfNineTertiaryAdjunct(UUID ownerId, CardSetInfo setInfo) {
        super(ownerId, setInfo, new CardType[]{CardType.ARTIFACT, CardType.CREATURE}, "{2}{U}");
        this.supertype.add(SuperType.LEGENDARY);
        this.addSubType(SubType.BORG);
        this.power = new MageInt(1);
        this.toughness = new MageInt(4);

        // That Is Irrelevant — {T}: Draw a card, then discard a card. When you discard a nonland card this way, put two charge counters on up to one target artifact.
        Ability ability = new SimpleActivatedAbility(new SevenOfNineLootEffect(), new TapSourceCost());
        this.addAbility(ability.withFlavorWord("That Is Irrelevant"));
    }

    private SevenOfNineTertiaryAdjunct(final SevenOfNineTertiaryAdjunct card) {
        super(card);
    }

    @Override
    public SevenOfNineTertiaryAdjunct copy() {
        return new SevenOfNineTertiaryAdjunct(this);
    }
}

final class SevenOfNineLootEffect extends OneShotEffect {

    SevenOfNineLootEffect() {
        super(Outcome.DrawCard);
        staticText = "Draw a card, then discard a card. When you discard a nonland card this way, put two charge counters on up to one target artifact";
    }

    private SevenOfNineLootEffect(final SevenOfNineLootEffect effect) {
        super(effect);
    }

    @Override
    public boolean apply(Game game, Ability source) {
        Player controller = game.getPlayer(source.getControllerId());
        if (controller == null) {
            return false;
        }
        controller.drawCards(1, source, game);
        Cards discarded = controller.discard(1, false, false, source, game);
        if (discarded.getCards(game).stream().anyMatch(card -> !card.isLand(game))) {
            ReflexiveTriggeredAbility reflexive = new ReflexiveTriggeredAbility(
                    new AddCountersTargetEffect(CounterType.CHARGE.createInstance(2)), false);
            reflexive.addTarget(new TargetPermanent(0, 1, new FilterArtifactPermanent()));
            game.fireReflexiveTriggeredAbility(reflexive, source);
        }
        return true;
    }

    @Override
    public SevenOfNineLootEffect copy() {
        return new SevenOfNineLootEffect(this);
    }
}
