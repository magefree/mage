
package mage.game.events;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import mage.abilities.Ability;
import mage.constants.EnterEventType;
import mage.constants.Zone;
import mage.counters.Counter;
import mage.game.permanent.Permanent;

/**
 *
 * @author BetaSteward_at_googlemail.com, JayDi85
 */
public class EntersTheBattlefieldEvent extends GameEvent {

    private final Zone fromZone;
    private Permanent target;
    private final List<EnteringCounter> enteringCounters = new ArrayList<>();

    public static final class EnteringCounter implements Serializable {
        public final Counter counter;
        public final UUID playerId;
        public final Ability source;

        EnteringCounter(Counter counter, UUID playerId, Ability source) {
            this.counter = counter.copy();
            this.playerId = playerId;
            this.source = source;
        }
    }

    public EntersTheBattlefieldEvent(Permanent target, Ability source, UUID playerId, Zone fromZone) {
        this(target, source, playerId, fromZone, EnterEventType.OTHER);
    }

    /**
     *
     * @param target
     * @param source can be null for default game actions like cheats
     * @param playerId
     * @param fromZone
     * @param enterType
     */
    public EntersTheBattlefieldEvent(Permanent target, Ability source, UUID playerId, Zone fromZone, EnterEventType enterType) {
        super(GameEvent.EventType.ENTERS_THE_BATTLEFIELD, target.getId(), source, playerId);
        switch (enterType) {
            case SELF:
                type = EventType.ENTERS_THE_BATTLEFIELD_SELF;
                break;
            case CONTROL:
                type = EventType.ENTERS_THE_BATTLEFIELD_CONTROL;
                break;
            case COPY:
                type = EventType.ENTERS_THE_BATTLEFIELD_COPY;
                break;
        }
        this.fromZone = fromZone;
        this.target = target;
    }

    public Zone getFromZone() {
        return fromZone;
    }

    public Permanent getTarget() {
        return target;
    }

    public void setTarget(Permanent target) {
        this.target = target;
    }

    public boolean addEnteringCounters(Counter counter, UUID playerId, Ability source) {
        if (counter == null || counter.getCount() <= 0) {
            return false;
        }
        enteringCounters.add(new EnteringCounter(counter, playerId, source));
        return true;
    }

    public void addEnteringCountersFrom(EntersTheBattlefieldEvent other) {
        if (other != null && !other.enteringCounters.isEmpty()) {
            enteringCounters.addAll(other.enteringCounters);
            other.enteringCounters.clear();
        }
    }

    public List<EnteringCounter> getEnteringCounters() {
        return enteringCounters;
    }

}
