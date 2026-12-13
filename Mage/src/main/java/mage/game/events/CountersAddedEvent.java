package mage.game.events;

import mage.abilities.Ability;
import mage.counters.Counter;
import mage.counters.CounterType;
import mage.counters.Counters;
import mage.util.CardUtil;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

/**
 * Composite event fired after one or more counters (potentially of multiple kinds
 * and/or from multiple players) were put on a permanent or player.
 *
 * @author JayDi85
 */
public class CountersAddedEvent extends GameEvent {

    private final List<AddCountersEvent.CounterEntry> counters = new ArrayList<>();

    public CountersAddedEvent(UUID targetId, UUID affectedPlayerId) {
        super(EventType.COUNTERS_ADDED, targetId, null, affectedPlayerId);
    }

    public void addCounters(Counter counter, UUID playerId, Ability source, boolean isEffect) {
        if (counter == null || counter.getCount() <= 0) {
            return;
        }
        for (AddCountersEvent.CounterEntry existing : counters) {
            if (existing.getCounterName().equals(counter.getName())
                    && Objects.equals(existing.getPlayerId(), playerId)
                    && existing.isEffect() == isEffect) {
                existing.setCount(CardUtil.overflowInc(existing.getCount(), counter.getCount()));
                return;
            }
        }
        counters.add(new AddCountersEvent.CounterEntry(counter, playerId, source, isEffect));
    }

    public List<AddCountersEvent.CounterEntry> getCounters() {
        return counters;
    }

    public boolean hasCounters() {
        return getAmount() > 0;
    }

    public boolean hasCounters(CounterType counterType) {
        return getAmount(counterType, null) > 0;
    }

    public boolean hasCounters(CounterType counterType, UUID playerId) {
        return getAmount(counterType, playerId) > 0;
    }

    @Override
    public int getAmount() {
        return getAmount(null, null);
    }

    public int getAmount(CounterType counterType) {
        return getAmount(counterType, null);
    }

    public int getAmount(CounterType counterType, UUID playerId) {
        int total = 0;
        for (AddCountersEvent.CounterEntry entry : counters) {
            if ((counterType == null || entry.getCounterName().equals(counterType.getName()))
                    && (playerId == null || Objects.equals(entry.getPlayerId(), playerId))) {
                total = CardUtil.overflowInc(total, entry.getCount());
            }
        }
        return total;
    }

    public Counters getCountersForPlayer(UUID playerId) {
        Counters result = new Counters();
        for (AddCountersEvent.CounterEntry entry : counters) {
            if (entry.getCount() > 0 && (playerId == null || Objects.equals(entry.getPlayerId(), playerId))) {
                result.addCounter(entry.getCounter().copy());
            }
        }
        return result;
    }
}
