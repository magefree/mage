package mage.players;

import mage.ApprovingObject;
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

    /**
     * Finds the alternative cost entry matching the approving ability's identifier,
     * falling back to MageIdentifier.Default when no specific entry exists.
     */
    public PlayerCastSourceIdWithAlternativeItem find(ApprovingObject approvingObject) {
        MageIdentifier identifier = approvingObject == null
                ? MageIdentifier.Default
                : approvingObject.getApprovingAbility().getIdentifier();
        PlayerCastSourceIdWithAlternativeItem item = this.get(identifier);
        if (item == null) {
            item = this.get(MageIdentifier.Default);
        }
        return item;
    }
}
