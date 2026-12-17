package mage.watchers.common;

import mage.MageObject;
import mage.cards.Card;
import mage.constants.WatcherScope;
import mage.game.Game;
import mage.game.events.DamagedPlayerEvent;
import mage.game.events.GameEvent;
import mage.game.permanent.Permanent;
import mage.players.Player;
import mage.util.CardUtil;
import mage.watchers.Watcher;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/* 20130711
 *903.14a A player that's been dealt 21 or more combat damage by the same commander
 * over the course of the game loses the game. (This is a state-based action. See rule 704.)
 *
 *
 * @author Plopman, JayDi85
 */
public class CommanderInfoWatcher extends Watcher {

    private final Map<UUID, Integer> damageToPlayer = new HashMap<>();
    private final boolean checkCommanderDamage;
    private final String commanderTypeName;

    public CommanderInfoWatcher(String commanderTypeName, UUID commander, boolean checkCommanderDamage) {
        super(WatcherScope.CARD);
        this.sourceId = commander;
        this.checkCommanderDamage = checkCommanderDamage;
        this.commanderTypeName = commanderTypeName;
    }

    private boolean isCommanderPermanent(Permanent permanent, Game game) {
        return permanent != null && CardUtil.getObjectParts(permanent, game).contains(sourceId);
    }

    @Override
    public void watch(GameEvent event, Game game) {
        if (checkCommanderDamage && event.getType() == GameEvent.EventType.DAMAGED_PLAYER && event instanceof DamagedPlayerEvent) {
            Permanent commander = game.getPermanent(event.getSourceId());
            Player player = game.getPlayer(event.getTargetId());
            DamagedPlayerEvent damageEvent = (DamagedPlayerEvent) event;
            if (commander == null || player == null || !damageEvent.isCombatDamage()) {
                return;
            }
            if (isCommanderPermanent(commander, game)) {
                Integer damage = damageToPlayer.getOrDefault(player.getId(), 0);
                damage += damageEvent.getAmount();
                damageToPlayer.put(player.getId(), damage);
                game.informPlayers(commander.getLogName() + " did " + damage + " combat damage to " + player.getLogName() + " during the game.");
                this.addCardInfoToCommander(game);
            }
        }
        // add card info to the commander (including DFC halves, melded, and mutated permanents)
        if (event.getType() == GameEvent.EventType.ZONE_CHANGE
                && (event.getTargetId().equals(sourceId) || isCommanderPermanent(game.getPermanent(event.getTargetId()), game))) {
            this.addCardInfoToCommander(game);
        }
    }

    public void addCardInfoToCommander(Game game) {
        List<MageObject> objects = new ArrayList<>();
        Permanent directPermanent = game.getPermanent(sourceId);
        if (directPermanent != null) {
            objects.add(directPermanent);
        } else {
            Card card = game.getCard(sourceId);
            if (card != null) {
                objects.add(card);
            }
            for (Permanent permanent : game.getBattlefield().getAllActivePermanents()) {
                if (isCommanderPermanent(permanent, game)) {
                    objects.add(permanent);
                }
            }
        }
        if (!objects.isEmpty()) {
            StringBuilder sb = new StringBuilder();
            sb.append("<b>").append(commanderTypeName).append("</b>");
            CommanderPlaysCountWatcher watcher = game.getState().getWatcher(CommanderPlaysCountWatcher.class);
            int playsCount = watcher.getPlaysCount(sourceId);
            if (playsCount > 0) {
                sb.append(' ').append(playsCount).append(playsCount == 1 ? " time" : " times").append(" played from the command zone.");
            }
            String commanderInfo = sb.toString();
            for (MageObject object : objects) {
                this.addInfoToObject(object, "Commander", commanderInfo, game);
            }

            if (checkCommanderDamage) {
                for (Map.Entry<UUID, Integer> entry : damageToPlayer.entrySet()) {
                    Player damagedPlayer = game.getPlayer(entry.getKey());
                    String damageInfo = "<b>" + commanderTypeName + "</b> did " + entry.getValue()
                            + " combat damage to player " + damagedPlayer.getLogName() + '.';
                    for (MageObject object : objects) {
                        this.addInfoToObject(object, "Commander" + entry.getKey(), damageInfo, game);
                    }
                }
            }
        }
    }

    private void addInfoToObject(MageObject object, String key, String value, Game game) {
        ((Card) object).addInfo(key, value, game);
        if (object instanceof Permanent) {
            ((Permanent) object).addInfo(key, value, game);
        }
    }

    public Map<UUID, Integer> getDamageToPlayer() {
        return damageToPlayer;
    }

}
