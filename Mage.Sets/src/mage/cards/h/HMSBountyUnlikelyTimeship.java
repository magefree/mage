package mage.cards.h;

import mage.abilities.Ability;
import mage.abilities.common.DealsCombatDamageToAPlayerTriggeredAbility;
import mage.abilities.common.EntersBattlefieldTriggeredAbility;
import mage.abilities.condition.Condition;
import mage.abilities.decorator.ConditionalOneShotEffect;
import mage.abilities.effects.common.DrawCardSourceControllerEffect;
import mage.abilities.effects.common.search.SearchLibraryPutInHandEffect;
import mage.abilities.effects.common.turn.AddExtraTurnControllerEffect;
import mage.abilities.keyword.FlyingAbility;
import mage.abilities.keyword.StationAbility;
import mage.abilities.keyword.StationLevelAbility;
import mage.cards.CardImpl;
import mage.cards.CardSetInfo;
import mage.constants.CardType;
import mage.constants.SubType;
import mage.constants.SuperType;
import mage.constants.WatcherScope;
import mage.filter.FilterCard;
import mage.filter.common.FilterControlledPermanent;
import mage.game.Game;
import mage.game.events.GameEvent;
import mage.target.common.TargetCardInLibrary;
import mage.watchers.Watcher;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

public final class HMSBountyUnlikelyTimeship extends CardImpl {

    public HMSBountyUnlikelyTimeship(UUID ownerId, CardSetInfo setInfo) {
        super(ownerId, setInfo, new CardType[]{CardType.ARTIFACT}, "{4}{U}");
        this.supertype.add(SuperType.LEGENDARY);
        this.subtype.add(SubType.SPACECRAFT);

        // When H.M.S. Bounty enters, you may search your library for a Whale card, reveal it, put it into your hand, then shuffle.
        // Station
        // 8+ | Flying
        // Whenever H.M.S. Bounty deals combat damage to a player, draw a card. If you control a Whale and haven't begun an extra turn this game, take an extra turn after this one.
        this.addAbility(new EntersBattlefieldTriggeredAbility(new SearchLibraryPutInHandEffect(
                new TargetCardInLibrary(new FilterCard(SubType.WHALE)), true
        ), true));
        this.addAbility(new StationAbility(), new HMSBountyExtraTurnWatcher());
        Ability damage = new DealsCombatDamageToAPlayerTriggeredAbility(new DrawCardSourceControllerEffect(1), false);
        damage.addEffect(new ConditionalOneShotEffect(
                new AddExtraTurnControllerEffect(), new HMSBountyExtraTurnCondition(),
                "If you control a Whale and haven't begun an extra turn this game, take an extra turn after this one"
        ));
        this.addAbility(new StationLevelAbility(8).withLevelAbility(FlyingAbility.getInstance())
                .withLevelAbility(damage).withPT(3, 4));
    }

    private HMSBountyUnlikelyTimeship(final HMSBountyUnlikelyTimeship card) {
        super(card);
    }

    @Override
    public HMSBountyUnlikelyTimeship copy() {
        return new HMSBountyUnlikelyTimeship(this);
    }
}

class HMSBountyExtraTurnCondition implements Condition {

    @Override
    public boolean apply(Game game, Ability source) {
        HMSBountyExtraTurnWatcher watcher = game.getState().getWatcher(HMSBountyExtraTurnWatcher.class);
        return watcher != null && !watcher.players.contains(source.getControllerId())
                && game.getBattlefield().contains(
                        new FilterControlledPermanent(SubType.WHALE), source.getControllerId(), source, game, 1
                );
    }
}

class HMSBountyExtraTurnWatcher extends Watcher {

    final Set<UUID> players = new HashSet<>();

    HMSBountyExtraTurnWatcher() {
        super(WatcherScope.GAME);
    }

    @Override
    public void watch(GameEvent event, Game game) {
        if (event.getType() == GameEvent.EventType.BEGINNING_PHASE_PRE && game.getState().isExtraTurn()) {
            players.add(event.getPlayerId());
        }
    }
}
