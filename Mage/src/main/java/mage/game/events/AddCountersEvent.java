package mage.game.events;

import mage.abilities.Ability;
import mage.counters.Counter;
import mage.counters.CounterType;
import mage.util.CardUtil;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

/**
 * Composite event for putting one or more counters (potentially of multiple kinds
 * and/or from multiple players) on a permanent or player in a single game event.
 *
 * @author JayDi85
 */
public class AddCountersEvent extends GameEvent {

    public static final class CounterEntry implements Serializable {
        private final Counter counter;
        private final UUID playerId;
        private final Ability source;
        private boolean isEffect;

        public CounterEntry(Counter counter, UUID playerId, Ability source, boolean isEffect) {
            this.counter = counter.copy();
            this.playerId = playerId;
            this.source = source;
            this.isEffect = isEffect;
        }

        public Counter getCounter() {
            return counter;
        }

        public String getCounterName() {
            return counter.getName();
        }

        public int getCount() {
            return counter.getCount();
        }

        public void setCount(int count) {
            counter.setCount(count);
        }

        public UUID getPlayerId() {
            return playerId;
        }

        public Ability getSource() {
            return source;
        }

        public UUID getSourceId() {
            return source != null ? source.getId() : null;
        }

        public boolean isEffect() {
            return isEffect;
        }

        public void setAmountForCounters(int amount, boolean isEffect) {
            this.counter.setCount(amount);

            // cost event must be "transformed" to effect event, as example:
            // planeswalker's +1 cost will be affected by Pir, Imaginative Rascal (1 + 1) and applied as effect by Doubling Season (2 * 2)
            // https://github.com/magefree/mage/issues/5802
            if (isEffect) {
                this.isEffect = true;
            }
        }
    }

    private final List<CounterEntry> counters = new ArrayList<>();

    public AddCountersEvent(UUID targetId, UUID affectedPlayerId, List<UUID> appliedEffects) {
        super(EventType.ADD_COUNTERS, targetId, null, affectedPlayerId);
        addAppliedEffects(appliedEffects);
    }

    public void addCounters(Counter counter, UUID playerId, Ability source, boolean isEffect) {
        if (counter == null || counter.getCount() <= 0) {
            return;
        }
        for (CounterEntry existing : counters) {
            if (existing.getCounterName().equals(counter.getName())
                    && Objects.equals(existing.playerId, playerId)
                    && existing.isEffect == isEffect) {
                existing.setCount(CardUtil.overflowInc(existing.getCount(), counter.getCount()));
                return;
            }
        }
        counters.add(new CounterEntry(counter, playerId, source, isEffect));
    }

    public List<CounterEntry> getCounters() {
        return counters;
    }

    public boolean hasCounters() {
        return hasCounters(null, null);
    }

    public boolean hasCounters(CounterType counterType) {
        return hasCounters(counterType, null);
    }

    public boolean hasCounters(CounterType counterType, UUID playerId) {
        for (CounterEntry entry : counters) {
            if (matches(entry, counterType, playerId)) {
                return true;
            }
        }
        return false;
    }

    public void addPerCounterType(CounterType counterType, UUID playerId, int amount) {
        if (amount <= 0) {
            return;
        }
        Map<String, List<CounterEntry>> byKind = groupMatchingByKind(counterType, playerId);
        for (List<CounterEntry> kindEntries : byKind.values()) {
            CounterEntry chosen = choosePreferredEntry(kindEntries);
            chosen.setAmountForCounters(CardUtil.overflowInc(chosen.getCount(), amount), true);
        }
    }

    public void removePerCounterType(CounterType counterType, UUID playerId, int amount) {
        if (amount <= 0) {
            return;
        }
        Map<String, List<CounterEntry>> byKind = groupMatchingByKind(counterType, playerId);
        for (List<CounterEntry> kindEntries : byKind.values()) {
            int remaining = amount;
            CounterEntry preferred = choosePreferredEntry(kindEntries);
            int removeFromPreferred = Math.min(remaining, preferred.getCount());
            preferred.setAmountForCounters(preferred.getCount() - removeFromPreferred, true);
            remaining -= removeFromPreferred;
            for (CounterEntry entry : kindEntries) {
                if (remaining <= 0) {
                    break;
                }
                if (entry == preferred) {
                    continue;
                }
                int remove = Math.min(remaining, entry.getCount());
                entry.setAmountForCounters(entry.getCount() - remove, true);
                remaining -= remove;
            }
        }
    }

    public void multiply(CounterType counterType, UUID playerId, int factor) {
        for (CounterEntry entry : counters) {
            if (matches(entry, counterType, playerId)) {
                entry.setAmountForCounters(CardUtil.overflowMultiply(entry.getCount(), factor), true);
            }
        }
    }

    @Override
    public int getAmount() {
        int total = 0;
        for (CounterEntry entry : counters) {
            total = CardUtil.overflowInc(total, entry.getCount());
        }
        return total;
    }

    @Override
    public void setAmount(int amount) {
        throw new UnsupportedOperationException("Do not use event.setAmount for AddCountersEvent. Modify entries via AddCountersEvent methods.");
    }

    @Override
    public void setAmountForCounters(int amount, boolean isEffect) {
        throw new UnsupportedOperationException("Do not use event.setAmountForCounters for AddCountersEvent. Modify entries via AddCountersEvent methods.");
    }

    private boolean matches(CounterEntry entry, CounterType counterType, UUID playerId) {
        return entry.getCount() > 0
                && (counterType == null || entry.getCounterName().equals(counterType.getName()))
                && (playerId == null || Objects.equals(entry.playerId, playerId));
    }

    private Map<String, List<CounterEntry>> groupMatchingByKind(CounterType counterType, UUID playerId) {
        Map<String, List<CounterEntry>> byKind = new LinkedHashMap<>();
        for (CounterEntry entry : counters) {
            if (matches(entry, counterType, playerId)) {
                byKind.computeIfAbsent(entry.getCounterName(), k -> new ArrayList<>()).add(entry);
            }
        }
        return byKind;
    }

    private CounterEntry choosePreferredEntry(List<CounterEntry> kindEntries) {
        for (CounterEntry entry : kindEntries) {
            if (Objects.equals(entry.playerId, this.playerId)) {
                return entry;
            }
        }
        return kindEntries.get(0);
    }
}
