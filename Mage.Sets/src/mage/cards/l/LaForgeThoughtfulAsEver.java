package mage.cards.l;

import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import mage.MageInt;
import mage.MageObjectReference;
import mage.abilities.Ability;
import mage.abilities.common.SimpleActivatedAbility;
import mage.abilities.costs.common.TapSourceCost;
import mage.abilities.effects.OneShotEffect;
import mage.abilities.effects.common.CreateTokenEffect;
import mage.cards.CardImpl;
import mage.cards.CardSetInfo;
import mage.constants.CardType;
import mage.constants.Outcome;
import mage.constants.SubType;
import mage.constants.SuperType;
import mage.constants.WatcherScope;
import mage.game.Game;
import mage.game.events.AddCountersEvent;
import mage.game.events.CountersAddedEvent;
import mage.game.events.GameEvent;
import mage.game.permanent.Permanent;
import mage.game.permanent.token.FaerieToken;
import mage.watchers.Watcher;

public final class LaForgeThoughtfulAsEver extends CardImpl {

    public LaForgeThoughtfulAsEver(UUID ownerId, CardSetInfo setInfo) {
        super(ownerId, setInfo, new CardType[]{CardType.CREATURE}, "{3}{U}");
        this.supertype.add(SuperType.LEGENDARY);
        this.addSubType(SubType.HUMAN, SubType.ARTIFICER);
        this.power = new MageInt(2);
        this.toughness = new MageInt(4);

        // {T}: For each permanent you control that you've put a counter on this turn, create a 1/1 blue Faerie creature token with flying.
        this.addAbility(new SimpleActivatedAbility(new LaForgeFairiesEffect(), new TapSourceCost()),
                new LaForgeCountersWatcher());
    }

    private LaForgeThoughtfulAsEver(final LaForgeThoughtfulAsEver card) {
        super(card);
    }

    @Override
    public LaForgeThoughtfulAsEver copy() {
        return new LaForgeThoughtfulAsEver(this);
    }
}

final class LaForgeFairiesEffect extends OneShotEffect {

    LaForgeFairiesEffect() {
        super(Outcome.PutCreatureInPlay);
        staticText = "for each permanent you control that you've put a counter on this turn, create a 1/1 blue Faerie creature token with flying";
    }

    private LaForgeFairiesEffect(final LaForgeFairiesEffect effect) {
        super(effect);
    }

    @Override
    public LaForgeFairiesEffect copy() {
        return new LaForgeFairiesEffect(this);
    }

    @Override
    public boolean apply(Game game, Ability source) {
        LaForgeCountersWatcher watcher = game.getState().getWatcher(LaForgeCountersWatcher.class);
        if (watcher == null) {
            return false;
        }
        UUID playerId = source.getControllerId();
        int count = (int) watcher.counters.getOrDefault(playerId, Collections.emptySet()).stream()
                .map(ref -> ref.getPermanent(game))
                .filter(p -> p != null && p.isControlledBy(playerId))
                .count();
        return new CreateTokenEffect(new FaerieToken(), count).apply(game, source);
    }
}

final class LaForgeCountersWatcher extends Watcher {

    final Map<UUID, Set<MageObjectReference>> counters = new HashMap<>();

    LaForgeCountersWatcher() {
        super(WatcherScope.GAME);
    }

    @Override
    public void watch(GameEvent event, Game game) {
        if (event.getType() != GameEvent.EventType.COUNTERS_ADDED) {
            return;
        }
        Permanent entering = game.getPermanentEntering(event.getTargetId());
        Permanent permanent = entering == null ? game.getPermanent(event.getTargetId()) : entering;
        if (permanent != null) {
            // tokens have actual zcc already
            int offset = entering != null && !permanent.isToken() ? 1 : 0;
            MageObjectReference ref = new MageObjectReference(permanent, game, offset);
            for (AddCountersEvent.CounterEntry entry : ((CountersAddedEvent) event).getCounters()) {
                counters.computeIfAbsent(entry.getPlayerId(), player -> new HashSet<>()).add(ref);
            }
        }
    }

    @Override
    public void reset() {
        super.reset();
        counters.clear();
    }
}
