package mage.cards.a;

import java.util.UUID;
import mage.MageInt;
import mage.abilities.Ability;
import mage.abilities.common.SimpleActivatedAbility;
import mage.abilities.costs.common.TapSourceCost;
import mage.abilities.effects.OneShotEffect;
import mage.abilities.keyword.HasteAbility;
import mage.abilities.keyword.VigilanceAbility;
import mage.cards.Card;
import mage.cards.CardImpl;
import mage.cards.CardSetInfo;
import mage.cards.CardsImpl;
import mage.constants.CardType;
import mage.constants.Outcome;
import mage.constants.SubType;
import mage.constants.SuperType;
import mage.game.Game;
import mage.players.Player;
import mage.util.RandomUtil;

public final class AlexanderShipsFool extends CardImpl {

    public AlexanderShipsFool(UUID ownerId, CardSetInfo setInfo) {
        super(ownerId, setInfo, new CardType[]{CardType.CREATURE}, "{3}{R}{W}");
        this.supertype.add(SuperType.LEGENDARY);
        this.addSubType(SubType.KLINGON, SubType.HUMAN);
        this.power = new MageInt(3);
        this.toughness = new MageInt(5);

        // Vigilance
        this.addAbility(VigilanceAbility.getInstance());

        // Haste
        this.addAbility(HasteAbility.getInstance());

        // {T}: Each player reveals the top card of their library, then draws a card. Alexander deals X damage to a random opponent, where X is the greatest mana value among cards revealed this way.
        this.addAbility(new SimpleActivatedAbility(new AlexanderRevealEffect(), new TapSourceCost()));
    }

    private AlexanderShipsFool(final AlexanderShipsFool card) {
        super(card);
    }

    @Override
    public AlexanderShipsFool copy() {
        return new AlexanderShipsFool(this);
    }
}

final class AlexanderRevealEffect extends OneShotEffect {

    AlexanderRevealEffect() {
        super(Outcome.Damage);
        staticText = "each player reveals the top card of their library, then draws a card. {this} deals X damage to a random opponent, where X is the greatest mana value among cards revealed this way";
    }

    private AlexanderRevealEffect(final AlexanderRevealEffect effect) {
        super(effect);
    }

    @Override
    public AlexanderRevealEffect copy() {
        return new AlexanderRevealEffect(this);
    }

    @Override
    public boolean apply(Game game, Ability source) {
        int greatest = 0;
        for (UUID id : game.getState().getPlayerList(game.getActivePlayerId())) {
            Player player = game.getPlayer(id);
            if (player == null || player.hasLeft()) {
                continue;
            }
            Card top = player.getLibrary().getFromTop(game);
            if (top != null) {
                player.revealCards("Alexander, Ship's Fool", new CardsImpl(top), game);
                greatest = Math.max(greatest, top.getManaValue());
            }
        }
        for (UUID id : game.getState().getPlayerList(game.getActivePlayerId())) {
            Player player = game.getPlayer(id);
            if (player != null && !player.hasLeft()) {
                player.drawCards(1, source, game);
            }
        }
        UUID randomOpponent = RandomUtil.randomFromCollection(game.getOpponents(source.getControllerId()));
        Player opponent = randomOpponent == null ? null : game.getPlayer(randomOpponent);
        if (opponent != null && greatest > 0) {
            opponent.damage(greatest, source.getSourceId(), source, game);
        }
        return true;
    }
}
