
package mage.watchers.common;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import mage.cards.Card;
import mage.constants.WatcherScope;
import mage.constants.Zone;
import mage.game.Game;
import mage.game.events.GameEvent;
import mage.game.events.ZoneChangeEvent;
import mage.game.stack.Spell;
import mage.util.CardUtil;
import mage.watchers.Watcher;

/**
 *
 * @author LevelX2
 */
public class PermanentWasCastWatcher extends Watcher {

    private final Set<UUID> permanentsCasted = new HashSet<>();

    public PermanentWasCastWatcher() {
        super(WatcherScope.GAME);
    }

    @Override
    public void watch(GameEvent event, Game game) {
        if (event.getType() == GameEvent.EventType.SPELL_CAST) {
            Spell spell = (Spell) game.getObject(event.getTargetId());
            if (spell != null) {
                Card card = game.getCard(spell.getSourceId());
                if (card != null && card.isPermanent(game)) {
                    permanentsCasted.add(CardUtil.getMainCardId(game, card.getId()));
                }
            }
        }
        if (event.getType() == GameEvent.EventType.ZONE_CHANGE) {
            ZoneChangeEvent zEvent = (ZoneChangeEvent) event;
            if (zEvent.getFromZone() == Zone.BATTLEFIELD
                    || (zEvent.getFromZone() == Zone.STACK && zEvent.getToZone() != Zone.BATTLEFIELD)) {
                permanentsCasted.remove(CardUtil.getMainCardId(game, event.getTargetId()));
            }
        }
    }

    public boolean wasPermanentCastThisTurn(UUID permanentSourceId, Game game) {
        return permanentsCasted.contains(CardUtil.getMainCardId(game, permanentSourceId));
    }

    @Override
    public void reset() {
        super.reset();
        permanentsCasted.clear();
    }
}
