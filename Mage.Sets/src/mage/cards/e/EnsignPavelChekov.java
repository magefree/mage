package mage.cards.e;

import mage.MageInt;
import mage.abilities.Ability;
import mage.abilities.common.EntersBattlefieldTriggeredAbility;
import mage.abilities.dynamicvalue.common.StrangeNewWorldsValue;
import mage.abilities.effects.OneShotEffect;
import mage.abilities.effects.common.asthought.PlayFromNotOwnHandZoneTargetEffect;
import mage.abilities.hint.common.StrangeNewWorldsHint;
import mage.cards.CardImpl;
import mage.cards.CardSetInfo;
import mage.cards.Cards;
import mage.cards.CardsImpl;
import mage.constants.AbilityWord;
import mage.constants.CardType;
import mage.constants.Duration;
import mage.constants.Outcome;
import mage.constants.SubType;
import mage.constants.SuperType;
import mage.constants.Zone;
import mage.filter.common.FilterLandCard;
import mage.game.Game;
import mage.players.Player;
import mage.target.TargetCard;
import mage.target.targetpointer.FixedTarget;

import java.util.UUID;
import java.util.stream.Collectors;

public final class EnsignPavelChekov extends CardImpl {

    public EnsignPavelChekov(UUID ownerId, CardSetInfo setInfo) {
        super(ownerId, setInfo, new CardType[]{CardType.CREATURE}, "{3}{U}");
        this.supertype.add(SuperType.LEGENDARY);
        this.subtype.add(SubType.HUMAN);
        this.subtype.add(SubType.PILOT);
        this.power = new MageInt(1);
        this.toughness = new MageInt(5);

        // Strange new worlds — When Ensign Chekov enters, each opponent exiles the top X cards of their library, where X is the number of differently named lands you control. For each opponent, choose a land card that player owns exiled this way. You may play the chosen cards for as long as they remain exiled.
        this.addAbility(new EntersBattlefieldTriggeredAbility(new EnsignPavelChekovEffect())
                .setAbilityWord(AbilityWord.STRANGE_NEW_WORLDS).addHint(StrangeNewWorldsHint.instance));
    }

    private EnsignPavelChekov(final EnsignPavelChekov card) {
        super(card);
    }

    @Override
    public EnsignPavelChekov copy() {
        return new EnsignPavelChekov(this);
    }
}

class EnsignPavelChekovEffect extends OneShotEffect {

    EnsignPavelChekovEffect() {
        super(Outcome.Benefit);
        staticText = "each opponent exiles the top X cards of their library, where X is the number of differently "
                + "named lands you control. For each opponent, choose a land card that player owns exiled this way. "
                + "You may play the chosen cards for as long as they remain exiled";
    }

    private EnsignPavelChekovEffect(final EnsignPavelChekovEffect effect) {
        super(effect);
    }

    @Override
    public EnsignPavelChekovEffect copy() {
        return new EnsignPavelChekovEffect(this);
    }

    @Override
    public boolean apply(Game game, Ability source) {
        Player controller = game.getPlayer(source.getControllerId());
        if (controller == null) {
            return false;
        }
        int count = StrangeNewWorldsValue.instance.calculate(game, source, this);
        Cards exiling = new CardsImpl();
        for (UUID id : game.getOpponents(controller.getId())) {
            Player opponent = game.getPlayer(id);
            if (opponent != null) {
                exiling.addAllCards(opponent.getLibrary().getTopCards(game, count));
            }
        }
        controller.moveCards(exiling, Zone.EXILED, source, game);
        exiling.retainZone(Zone.EXILED, game);
        for (UUID id : game.getOpponents(controller.getId())) {
            Cards lands = new CardsImpl(exiling.getCards(game).stream()
                    .filter(card -> card.isOwnedBy(id) && card.isLand(game)).collect(Collectors.toList()));
            if (lands.isEmpty()) {
                continue;
            }
            TargetCard choice = new TargetCard(Zone.EXILED, new FilterLandCard("land card exiled this way"));
            if (controller.choose(Outcome.Benefit, lands, choice, source, game)) {
                game.addEffect(new PlayFromNotOwnHandZoneTargetEffect(Zone.EXILED, Duration.Custom)
                        .setTargetPointer(new FixedTarget(choice.getFirstTarget(), game)), source);
            }
        }
        return true;
    }
}
