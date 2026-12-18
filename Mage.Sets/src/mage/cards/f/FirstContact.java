package mage.cards.f;

import mage.MageObjectReference;
import mage.abilities.Ability;
import mage.abilities.condition.Condition;
import mage.abilities.decorator.ConditionalOneShotEffect;
import mage.abilities.effects.common.GainLifeEffect;
import mage.abilities.effects.common.MillThenPutInHandEffect;
import mage.abilities.hint.ConditionHint;
import mage.abilities.hint.Hint;
import mage.cards.CardImpl;
import mage.cards.CardSetInfo;
import mage.constants.CardType;
import mage.constants.WatcherScope;
import mage.filter.StaticFilters;
import mage.game.Game;
import mage.game.events.GameEvent;
import mage.game.stack.Spell;
import mage.watchers.Watcher;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * @author muz, JayDi85
 */
public final class FirstContact extends CardImpl {

    private static final Hint hint = new ConditionHint(
            FirstContactCondition.instance, "This spell is the first spell you've cast this game"
    );

    public FirstContact(UUID ownerId, CardSetInfo setInfo) {
        super(ownerId, setInfo, new CardType[]{CardType.INSTANT}, "{1}{G}");

        // Mill four cards. You may put a permanent card from among them into your hand. If this spell is the first spell you've cast this game, you gain 2 life.
        this.getSpellAbility().addEffect(
                new MillThenPutInHandEffect(4, StaticFilters.FILTER_CARD_PERMANENT).withTextOptions("them")
        );
        this.getSpellAbility().addEffect(new ConditionalOneShotEffect(
                new GainLifeEffect(2), FirstContactCondition.instance
        ));
        this.getSpellAbility().addHint(hint);
        this.getSpellAbility().addWatcher(new FirstContactWatcher());
    }

    private FirstContact(final FirstContact card) {
        super(card);
    }

    @Override
    public FirstContact copy() {
        return new FirstContact(this);
    }
}

enum FirstContactCondition implements Condition {
    instance;

    @Override
    public boolean apply(Game game, Ability source) {
        FirstContactWatcher watcher = game.getState().getWatcher(FirstContactWatcher.class);
        if (watcher == null) {
            return false;
        }
        Spell spell = game.getStack().getSpell(source.getId());
        if (spell != null) {
            return watcher.wasFirstSpell(source.getControllerId(), spell, game);
        }
        return !watcher.hasCastSpell(source.getControllerId());
    }

    @Override
    public String toString() {
        return "this spell is the first spell you've cast this game";
    }
}

class FirstContactWatcher extends Watcher {

    private final Map<UUID, MageObjectReference> firstSpellByPlayer = new HashMap<>();

    FirstContactWatcher() {
        super(WatcherScope.GAME);
    }

    @Override
    public void watch(GameEvent event, Game game) {
        if (event.getType() == GameEvent.EventType.SPELL_CAST) {
            Spell spell = game.getSpellOrLKIStack(event.getTargetId());
            if (spell != null) {
                firstSpellByPlayer.putIfAbsent(
                        spell.getControllerId(),
                        new MageObjectReference(spell.getCard(), game)
                );
            }
        }
    }

    boolean hasCastSpell(UUID playerId) {
        return firstSpellByPlayer.containsKey(playerId);
    }

    boolean wasFirstSpell(UUID playerId, Spell spell, Game game) {
        MageObjectReference mor = firstSpellByPlayer.get(playerId);
        return mor != null && mor.refersTo(spell.getCard(), game);
    }
}
