package mage.cards.b;

import mage.MageInt;
import mage.abilities.Ability;
import mage.abilities.common.DealsCombatDamageToAPlayerTriggeredAbility;
import mage.abilities.effects.OneShotEffect;
import mage.abilities.keyword.FlyingAbility;
import mage.abilities.keyword.MyriadAbility;
import mage.cards.CardImpl;
import mage.cards.CardSetInfo;
import mage.constants.CardType;
import mage.constants.Outcome;
import mage.constants.SubType;
import mage.filter.StaticFilters;
import mage.game.Game;
import mage.game.permanent.token.TreasureToken;
import mage.players.Player;

import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * @author TheElk801, JayDi85
 */
public final class BattleAngelsOfTyr extends CardImpl {

    public BattleAngelsOfTyr(UUID ownerId, CardSetInfo setInfo) {
        super(ownerId, setInfo, new CardType[]{CardType.CREATURE}, "{2}{W}{W}");

        this.subtype.add(SubType.ANGEL);
        this.subtype.add(SubType.KNIGHT);
        this.power = new MageInt(4);
        this.toughness = new MageInt(4);

        // Flying
        this.addAbility(FlyingAbility.getInstance());

        // Myriad
        this.addAbility(new MyriadAbility(false));

        // Whenever Battle Angels of Tyr deals combat damage to a player, draw a card if that player has more cards in hand than each other player. Then you create a Treasure token if that player controls more lands than each other player. Then you gain 3 life if that player has more life than each other player.
        this.addAbility(new DealsCombatDamageToAPlayerTriggeredAbility(
                new BattleAngelsOfTyrEffect(), false, true
        ));
    }

    private BattleAngelsOfTyr(final BattleAngelsOfTyr card) {
        super(card);
    }

    @Override
    public BattleAngelsOfTyr copy() {
        return new BattleAngelsOfTyr(this);
    }
}

class BattleAngelsOfTyrEffect extends OneShotEffect {

    BattleAngelsOfTyrEffect() {
        super(Outcome.Benefit);
        staticText = "draw a card if that player has more cards in hand than each other player. " +
                "Then you create a Treasure token if that player controls more lands than each other player. " +
                "Then you gain 3 life if that player has more life than each other player";
    }

    private BattleAngelsOfTyrEffect(final BattleAngelsOfTyrEffect effect) {
        super(effect);
    }

    @Override
    public BattleAngelsOfTyrEffect copy() {
        return new BattleAngelsOfTyrEffect(this);
    }

    @Override
    public boolean apply(Game game, Ability source) {
        Player controller = game.getPlayer(source.getControllerId());
        UUID playerId = getTargetPointer().getFirst(game, source);
        // use LKI on lookup info from leave player due 800.4i
        Game lkiGame = game.getGameOrLKI(playerId);
        Player player = lkiGame.getPlayer(playerId);
        if (controller == null || player == null) {
            return false;
        }
        Set<Player> players = game
                .getState()
                .getPlayersInRange(source.getControllerId(), game, true)
                .stream()
                .filter(uuid -> !player.getId().equals(uuid))
                .map(game::getPlayer)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
        if (players
                .stream()
                .map(Player::getHand)
                .mapToInt(Set::size)
                .allMatch(x -> player.getHand().size() > x)) {
            controller.drawCards(1, source, game);
        }
        int playerLands = lkiGame.getBattlefield().countAll(StaticFilters.FILTER_LAND, player.getId(), lkiGame);
        if (players
                .stream()
                .mapToInt(p -> game.getBattlefield().countAll(StaticFilters.FILTER_LAND, p.getId(), game))
                .allMatch(x -> playerLands > x)) {
            new TreasureToken().putOntoBattlefield(1, game, source);
        }
        if (players
                .stream()
                .mapToInt(Player::getLife)
                .allMatch(x -> player.getLife() > x)) {
            controller.gainLife(3, game, source);
        }
        return true;
    }
}
