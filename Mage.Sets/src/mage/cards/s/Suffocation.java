package mage.cards.s;

import mage.MageObject;
import mage.abilities.Ability;
import mage.abilities.common.CastOnlyIfConditionIsTrueAbility;
import mage.abilities.common.delayed.AtTheBeginOfNextUpkeepDelayedTriggeredAbility;
import mage.abilities.condition.Condition;
import mage.abilities.effects.OneShotEffect;
import mage.abilities.effects.common.CreateDelayedTriggeredAbilityEffect;
import mage.abilities.effects.common.DrawCardSourceControllerEffect;
import mage.cards.CardImpl;
import mage.cards.CardSetInfo;
import mage.constants.*;
import mage.game.Game;
import mage.game.events.DamagedPlayerEvent;
import mage.game.events.GameEvent;
import mage.game.stack.Spell;
import mage.players.Player;
import mage.watchers.Watcher;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public final class Suffocation extends CardImpl {

    public Suffocation(UUID ownerId, CardSetInfo setInfo) {
        super(ownerId, setInfo, new CardType[]{CardType.INSTANT}, "{1}{U}");

        // Cast this spell only if you were dealt damage this turn by a red instant or sorcery spell.
        this.addAbility(new CastOnlyIfConditionIsTrueAbility(
                SuffocationCondition.instance,
                "Cast this spell only if you were dealt damage this turn by a red instant or sorcery spell"
        ), new SuffocationWatcher());

        // Suffocation deals 4 damage to the controller of the last red instant or sorcery spell that dealt damage to you this turn.
        this.getSpellAbility().addEffect(new SuffocationDamageEffect());

        // Draw a card at the beginning of the next turn's upkeep.
        this.getSpellAbility().addEffect(new CreateDelayedTriggeredAbilityEffect(
                new AtTheBeginOfNextUpkeepDelayedTriggeredAbility(new DrawCardSourceControllerEffect(1))
        ).concatBy("<br>"));
    }

    private Suffocation(final Suffocation card) {
        super(card);
    }

    @Override
    public Suffocation copy() {
        return new Suffocation(this);
    }
}

enum SuffocationCondition implements Condition {
    instance;

    @Override
    public boolean apply(Game game, Ability source) {
        return SuffocationWatcher.getLastSourceController(source.getControllerId(), game) != null;
    }

    @Override
    public String toString() {
        return "you were dealt damage this turn by a red instant or sorcery spell";
    }
}

class SuffocationDamageEffect extends OneShotEffect {

    SuffocationDamageEffect() {
        super(Outcome.Damage);
        staticText = "{this} deals 4 damage to the controller of the last red instant or sorcery spell that dealt damage to you this turn";
    }

    private SuffocationDamageEffect(final SuffocationDamageEffect effect) {
        super(effect);
    }

    @Override
    public SuffocationDamageEffect copy() {
        return new SuffocationDamageEffect(this);
    }

    @Override
    public boolean apply(Game game, Ability source) {
        UUID victimId = SuffocationWatcher.getLastSourceController(source.getControllerId(), game);
        Player victim = victimId != null ? game.getPlayer(victimId) : null;
        if (victim == null) {
            return false;
        }
        victim.damage(4, source.getSourceId(), source, game);
        return true;
    }
}

class SuffocationWatcher extends Watcher {

    private final Map<UUID, UUID> lastRedSpellControllerByPlayer = new HashMap<>();

    SuffocationWatcher() {
        super(WatcherScope.GAME);
    }

    @Override
    public void watch(GameEvent event, Game game) {
        if (event.getType() != GameEvent.EventType.DAMAGED_PLAYER) {
            return;
        }
        DamagedPlayerEvent dEvent = (DamagedPlayerEvent) event;
        if (dEvent.getAmount() <= 0 || dEvent.isCombatDamage()) {
            return;
        }
        // must be a red instant or a red sorcery
        Spell spell = game.getStack().getSpell(dEvent.getSourceId());
        if (spell == null) {
            MageObject lki = game.getLastKnownInformation(dEvent.getSourceId(), Zone.STACK);
            if (lki instanceof Spell) {
                spell = (Spell) lki;
            }
        }
        if (spell != null
                && spell.getColor(game).isRed()
                && spell.isInstantOrSorcery(game)) {
            lastRedSpellControllerByPlayer.put(dEvent.getTargetId(), spell.getControllerId());
        }
    }

    @Override
    public void reset() {
        super.reset();
        lastRedSpellControllerByPlayer.clear();
    }

    static UUID getLastSourceController(UUID damagedPlayerId, Game game) {
        if (damagedPlayerId == null) {
            return null;
        }
        SuffocationWatcher watcher = game.getState().getWatcher(SuffocationWatcher.class);
        return watcher != null ? watcher.lastRedSpellControllerByPlayer.get(damagedPlayerId) : null;
    }
}
