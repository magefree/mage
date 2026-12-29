package mage.cards.m;

import mage.MageInt;
import mage.abilities.Ability;
import mage.abilities.common.EntersBattlefieldTriggeredAbility;
import mage.abilities.condition.Condition;
import mage.abilities.effects.common.DrawCardSourceControllerEffect;
import mage.abilities.effects.common.ReturnToHandTargetEffect;
import mage.abilities.triggers.BeginningOfEndStepTriggeredAbility;
import mage.cards.CardImpl;
import mage.cards.CardSetInfo;
import mage.constants.CardType;
import mage.constants.SubType;
import mage.constants.SuperType;
import mage.constants.TargetController;
import mage.constants.WatcherScope;
import mage.constants.Zone;
import mage.filter.StaticFilters;
import mage.game.Game;
import mage.game.events.GameEvent;
import mage.game.events.ZoneChangeEvent;
import mage.game.permanent.Permanent;
import mage.target.TargetPermanent;
import mage.watchers.Watcher;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

public final class MilesOBrienTransporterOps extends CardImpl {

    public MilesOBrienTransporterOps(UUID ownerId, CardSetInfo setInfo) {
        super(ownerId, setInfo, new CardType[]{CardType.CREATURE}, "{2}{W}");
        this.supertype.add(SuperType.LEGENDARY);
        this.subtype.add(SubType.HUMAN);
        this.subtype.add(SubType.ARTIFICER);
        this.power = new MageInt(3);
        this.toughness = new MageInt(3);

        // When Miles O'Brien enters, return up to one other target creature or artifact you control to its owner's hand.
        Ability enters = new EntersBattlefieldTriggeredAbility(new ReturnToHandTargetEffect()
                .setText("return up to one other target creature or artifact you control to its owner's hand"));
        enters.addTarget(new TargetPermanent(0, 1, StaticFilters.FILTER_CONTROLLED_ANOTHER_CREATURE_OR_ARTIFACT));
        this.addAbility(enters);

        // At the beginning of each end step, if a permanent was returned to your hand from the battlefield this turn, draw a card.
        this.addAbility(new BeginningOfEndStepTriggeredAbility(
                TargetController.ANY, new DrawCardSourceControllerEffect(1), false
        ).withInterveningIf(MilesOBrienReturnedCondition.INSTANCE), new MilesOBrienReturnedWatcher());
    }

    private MilesOBrienTransporterOps(final MilesOBrienTransporterOps card) {
        super(card);
    }

    @Override
    public MilesOBrienTransporterOps copy() {
        return new MilesOBrienTransporterOps(this);
    }
}

enum MilesOBrienReturnedCondition implements Condition {
    INSTANCE;

    @Override
    public boolean apply(Game game, Ability source) {
        MilesOBrienReturnedWatcher watcher = game.getState().getWatcher(MilesOBrienReturnedWatcher.class);
        return watcher != null && watcher.players.contains(source.getControllerId());
    }

    @Override
    public String toString() {
        return "a permanent was returned to your hand from the battlefield this turn";
    }
}

class MilesOBrienReturnedWatcher extends Watcher {

    final Set<UUID> players = new HashSet<>();

    MilesOBrienReturnedWatcher() {
        super(WatcherScope.GAME);
    }

    @Override
    public void watch(GameEvent event, Game game) {
        if (event.getType() != GameEvent.EventType.ZONE_CHANGE) {
            return;
        }
        ZoneChangeEvent change = (ZoneChangeEvent) event;
        Permanent permanent = change.getTarget();
        if (change.getFromZone() == Zone.BATTLEFIELD && change.getToZone() == Zone.HAND
                && permanent != null && change.isPermanentMoved()) {
            players.add(permanent.getOwnerId());
        }
    }

    @Override
    public void reset() {
        super.reset();
        players.clear();
    }
}
