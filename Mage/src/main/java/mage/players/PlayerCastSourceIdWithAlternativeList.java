package mage.players;

import mage.MageIdentifier;
import mage.util.Copyable;

import java.io.Serializable;
import java.util.HashMap;
import java.util.Map;

/**
 * Stores dynamic alternative casting cost items per MageIdentifier for a card.
 *
 * @author JayDi85
 */
public class PlayerCastSourceIdWithAlternativeList extends HashMap<MageIdentifier, PlayerCastSourceIdWithAlternativeItem>
        implements Serializable, Copyable<PlayerCastSourceIdWithAlternativeList> {

    public PlayerCastSourceIdWithAlternativeList() {
    }

    protected PlayerCastSourceIdWithAlternativeList(final PlayerCastSourceIdWithAlternativeList source) {
        for (Map.Entry<MageIdentifier, PlayerCastSourceIdWithAlternativeItem> entry : source.entrySet()) {
            this.put(entry.getKey(), entry.getValue() == null ? null : entry.getValue().copy());
        }
    }

    @Override
    public PlayerCastSourceIdWithAlternativeList copy() {
        return new PlayerCastSourceIdWithAlternativeList(this);
    }
}
