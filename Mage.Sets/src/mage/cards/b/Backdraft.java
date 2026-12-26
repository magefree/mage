package mage.cards.b;

import mage.MageObject;
import mage.abilities.Ability;
import mage.abilities.effects.OneShotEffect;
import mage.cards.CardImpl;
import mage.cards.CardSetInfo;
import mage.choices.Choice;
import mage.choices.ChoiceImpl;
import mage.constants.*;
import mage.filter.FilterPlayer;
import mage.filter.predicate.ObjectSourcePlayer;
import mage.filter.predicate.ObjectSourcePlayerPredicate;
import mage.game.Game;
import mage.game.events.DamagedEvent;
import mage.game.events.GameEvent;
import mage.game.stack.Spell;
import mage.players.Player;
import mage.target.TargetPlayer;
import mage.watchers.Watcher;

import java.util.*;

public final class Backdraft extends CardImpl {

    public Backdraft(UUID ownerId, CardSetInfo setInfo) {
        super(ownerId, setInfo, new CardType[]{CardType.INSTANT}, "{1}{R}");

        // Choose a player who cast one or more sorcery spells this turn. Backdraft deals damage to that player equal to half the damage dealt by one of those sorcery spells this turn, rounded down.
        this.getSpellAbility().addEffect(new BackdraftEffect());
        this.getSpellAbility().addWatcher(new BackdraftWatcher());
    }

    private Backdraft(final Backdraft card) {
        super(card);
    }

    @Override
    public Backdraft copy() {
        return new Backdraft(this);
    }
}

class BackdraftEffect extends OneShotEffect {

    BackdraftEffect() {
        super(Outcome.Damage);
        staticText = "Choose a player who cast one or more sorcery spells this turn. " +
                "{this} deals damage to that player equal to half the damage dealt by one of those sorcery spells this turn, rounded down";
    }

    private BackdraftEffect(final BackdraftEffect effect) {
        super(effect);
    }

    @Override
    public BackdraftEffect copy() {
        return new BackdraftEffect(this);
    }

    @Override
    public boolean apply(Game game, Ability source) {
        Player controller = game.getPlayer(source.getControllerId());
        BackdraftWatcher watcher = game.getState().getWatcher(BackdraftWatcher.class);
        if (controller == null || watcher == null) {
            return false;
        }
        FilterPlayer filter = new FilterPlayer("player who cast a sorcery spell this turn");
        filter.add(BackdraftPlayerPredicate.instance);
        TargetPlayer targetPlayer = new TargetPlayer(1, 1, true, filter);
        if (!targetPlayer.canChoose(controller.getId(), source, game)) {
            return false;
        }
        if (!controller.choose(Outcome.Damage, targetPlayer, source, game)) {
            return false;
        }
        Player chosenPlayer = game.getPlayer(targetPlayer.getFirstTarget());
        if (chosenPlayer == null) {
            return false;
        }
        List<String> keys = watcher.getSorceryKeysCastBy(chosenPlayer.getId());
        if (keys.isEmpty()) {
            return false;
        }
        String selectedKey;
        if (keys.size() == 1) {
            selectedKey = keys.get(0);
        } else {
            Map<String, String> keyByLabel = new LinkedHashMap<>();
            for (int i = 0; i < keys.size(); i++) {
                String k = keys.get(i);
                String label = (i + 1) + ": " + watcher.getSpellName(k) + " (" + watcher.getDamageDealt(k) + " damage)";
                keyByLabel.put(label, k);
            }
            Choice choice = new ChoiceImpl(true);
            choice.setMessage("Choose a sorcery spell cast by " + chosenPlayer.getName() + " this turn");
            choice.setChoices(keyByLabel.keySet());
            if (!controller.choose(Outcome.Damage, choice, game)) {
                return false;
            }
            selectedKey = keyByLabel.get(choice.getChoice());
            if (selectedKey == null) {
                return false;
            }
        }
        int damage = watcher.getDamageDealt(selectedKey) / 2;
        if (damage > 0) {
            chosenPlayer.damage(damage, source.getSourceId(), source, game);
        }
        return true;
    }
}

enum BackdraftPlayerPredicate implements ObjectSourcePlayerPredicate<Player> {
    instance;

    @Override
    public boolean apply(ObjectSourcePlayer<Player> input, Game game) {
        BackdraftWatcher watcher = game.getState().getWatcher(BackdraftWatcher.class);
        return watcher != null && !watcher.getSorceryKeysCastBy(input.getObject().getId()).isEmpty();
    }
}

class BackdraftWatcher extends Watcher {


    private final Map<UUID, List<String>> sorceryKeysByPlayer = new HashMap<>();
    private final Map<String, String> aliasToCanonicalKey = new HashMap<>();
    private final Map<String, String> nameByKey = new HashMap<>();
    private final Map<String, Integer> damageByKey = new HashMap<>();

    BackdraftWatcher() {
        super(WatcherScope.GAME);
    }

    @Override
    public void watch(GameEvent event, Game game) {
        if (event.getType() == GameEvent.EventType.SPELL_CAST) {
            Spell spell = game.getStack().getSpell(event.getTargetId());
            if (spell != null && spell.isSorcery(game)) {
                int srcZcc = game.getState().getZoneChangeCounter(spell.getSourceId());
                String canonicalKey = spell.getSourceId() + "_" + srcZcc;
                sorceryKeysByPlayer.computeIfAbsent(event.getPlayerId(), k -> new ArrayList<>()).add(canonicalKey);
                nameByKey.put(canonicalKey, spell.getName());
                damageByKey.put(canonicalKey, 0);
                aliasToCanonicalKey.put(canonicalKey, canonicalKey);
                aliasToCanonicalKey.put(spell.getId() + "_" + game.getState().getZoneChangeCounter(spell.getId()), canonicalKey);
            }
        } else if (event.getType() == GameEvent.EventType.DAMAGED_PLAYER
                || event.getType() == GameEvent.EventType.DAMAGED_PERMANENT) {
            DamagedEvent dEvent = (DamagedEvent) event;
            if (dEvent.getAmount() <= 0 || dEvent.isCombatDamage()) {
                return;
            }
            UUID srcId = dEvent.getSourceId();
            if (srcId == null) {
                return;
            }
            int zcc = game.getState().getZoneChangeCounter(srcId);
            String canonicalKey = aliasToCanonicalKey.get(srcId + "_" + zcc);
            if (canonicalKey == null) {
                Spell spell = game.getStack().getSpell(srcId);
                if (spell != null) {
                    canonicalKey = aliasToCanonicalKey.get(spell.getSourceId() + "_" + game.getState().getZoneChangeCounter(spell.getSourceId()));
                } else {
                    MageObject lki = game.getLastKnownInformation(srcId, Zone.STACK);
                    if (lki instanceof Spell) {
                        Spell lkiSpell = (Spell) lki;
                        canonicalKey = aliasToCanonicalKey.get(lkiSpell.getSourceId() + "_" + lkiSpell.getZoneChangeCounter(game));
                    }
                }
            }
            if (canonicalKey != null) {
                damageByKey.put(canonicalKey, damageByKey.getOrDefault(canonicalKey, 0) + dEvent.getAmount());
            }
        }
    }

    @Override
    public void reset() {
        super.reset();
        sorceryKeysByPlayer.clear();
        aliasToCanonicalKey.clear();
        nameByKey.clear();
        damageByKey.clear();
    }

    List<String> getSorceryKeysCastBy(UUID playerId) {
        List<String> list = sorceryKeysByPlayer.get(playerId);
        return list == null ? Collections.emptyList() : Collections.unmodifiableList(list);
    }

    String getSpellName(String canonicalKey) {
        return nameByKey.getOrDefault(canonicalKey, "");
    }

    int getDamageDealt(String canonicalKey) {
        return damageByKey.getOrDefault(canonicalKey, 0);
    }
}
