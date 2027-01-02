package mage.cards.s;

import mage.MageInt;
import mage.abilities.Ability;
import mage.abilities.common.DealsCombatDamageToAPlayerTriggeredAbility;
import mage.abilities.common.SimpleActivatedAbility;
import mage.abilities.costs.common.TapSourceCost;
import mage.abilities.effects.OneShotEffect;
import mage.abilities.keyword.FlyingAbility;
import mage.abilities.keyword.StationAbility;
import mage.abilities.keyword.StationLevelAbility;
import mage.cards.Card;
import mage.cards.CardImpl;
import mage.cards.CardSetInfo;
import mage.constants.CardType;
import mage.constants.Outcome;
import mage.constants.SubType;
import mage.constants.SuperType;
import mage.constants.Zone;
import mage.game.Exile;
import mage.game.ExileZone;
import mage.game.Game;
import mage.game.ZoneChangeInfo;
import mage.game.ZonesHandler;
import mage.game.events.ZoneChangeEvent;
import mage.players.Player;
import mage.target.common.TargetCardInGraveyard;
import mage.util.CardUtil;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

public final class SSBotanyBay extends CardImpl {

    public SSBotanyBay(UUID ownerId, CardSetInfo setInfo) {
        super(ownerId, setInfo, new CardType[]{CardType.ARTIFACT}, "{3}");
        this.supertype.add(SuperType.LEGENDARY);
        this.addSubType(SubType.SPACECRAFT);
        this.power = new MageInt(3);
        this.toughness = new MageInt(5);

        // {T}: Each opponent exiles a card from their graveyard. You may exile a card from your graveyard.
        // Station
        // 8+ | Flying
        // Whenever S.S. Botany Bay deals combat damage to a player, return each creature card you own exiled with it to the battlefield.
        this.addAbility(new SimpleActivatedAbility(new BotanyBayExileEffect(), new TapSourceCost()));
        this.addAbility(new StationAbility());
        this.addAbility(new StationLevelAbility(8).withPT(3, 5)
                .withLevelAbility(FlyingAbility.getInstance())
                .withLevelAbility(new DealsCombatDamageToAPlayerTriggeredAbility(new BotanyBayReturnEffect())));
    }

    private SSBotanyBay(final SSBotanyBay card) {
        super(card);
    }

    @Override
    public SSBotanyBay copy() {
        return new SSBotanyBay(this);
    }
}

final class BotanyBayExileEffect extends OneShotEffect {

    BotanyBayExileEffect() {
        super(Outcome.Exile);
        staticText = "each opponent exiles a card from their graveyard. You may exile a card from your graveyard";
    }

    private BotanyBayExileEffect(final BotanyBayExileEffect effect) {
        super(effect);
    }

    @Override
    public boolean apply(Game game, Ability source) {
        UUID zone = CardUtil.getExileZoneId(game, source.getSourceId(), source.getStackMomentSourceZCC());
        List<ZoneChangeInfo> moves = new ArrayList<>();
        Set<UUID> opponents = game.getOpponents(source.getControllerId());
        // opponents choose in turn order, then all cards leave graveyards at the same time
        for (UUID id : game.getState().getPlayerList(game.getActivePlayerId())) {
            Player opponent = game.getPlayer(id);
            if (!opponents.contains(id) || opponent == null || opponent.getGraveyard().isEmpty()) {
                continue;
            }
            TargetCardInGraveyard choice = new TargetCardInGraveyard();
            choice.withNotTarget(true);
            if (opponent.choose(outcome, opponent.getGraveyard(), choice, source, game)) {
                moves.add(new ZoneChangeInfo.Exile(new ZoneChangeEvent(choice.getFirstTarget(),
                        source, id, Zone.GRAVEYARD, Zone.EXILED), zone, "S.S. Botany Bay"));
            }
        }
        ZonesHandler.moveCards(moves, source, game);

        Player controller = game.getPlayer(source.getControllerId());
        if (controller != null && !controller.getGraveyard().isEmpty()) {
            TargetCardInGraveyard choice = new TargetCardInGraveyard(0, 1);
            choice.withNotTarget(true);
            if (controller.choose(outcome, controller.getGraveyard(), choice, source, game)) {
                Card card = game.getCard(choice.getFirstTarget());
                if (card != null) {
                    controller.moveCardsToExile(card, source, game, true, zone, "S.S. Botany Bay");
                }
            }
        }
        return true;
    }

    @Override
    public BotanyBayExileEffect copy() {
        return new BotanyBayExileEffect(this);
    }
}

final class BotanyBayReturnEffect extends OneShotEffect {

    BotanyBayReturnEffect() {
        super(Outcome.PutCreatureInPlay);
        staticText = "return each creature card you own exiled with it to the battlefield";
    }

    private BotanyBayReturnEffect(final BotanyBayReturnEffect effect) {
        super(effect);
    }

    @Override
    public boolean apply(Game game, Ability source) {
        Player controller = game.getPlayer(source.getControllerId());
        ExileZone exile = game.getExile().getExileZone(
                CardUtil.getExileZoneId(game, source.getSourceId(), source.getStackMomentSourceZCC()));
        if (controller == null || exile == null) {
            return false;
        }
        Set<Card> owned = exile.getCards(game).stream()
                .filter(card -> card.isOwnedBy(controller.getId()) && card.isCreature(game))
                .collect(Collectors.toSet());
        return controller.moveCards(owned, Zone.BATTLEFIELD, source, game);
    }

    @Override
    public BotanyBayReturnEffect copy() {
        return new BotanyBayReturnEffect(this);
    }
}
