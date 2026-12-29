package mage.cards.o;

import mage.MageInt;
import mage.MageObjectReference;
import mage.abilities.Ability;
import mage.abilities.SpellAbility;
import mage.abilities.common.SimpleStaticAbility;
import mage.abilities.effects.AsThoughEffectImpl;
import mage.abilities.effects.common.counter.AddCounterEnteringCreatureEffect;
import mage.cards.Card;
import mage.cards.CardImpl;
import mage.cards.CardSetInfo;
import mage.constants.AsThoughEffectType;
import mage.constants.CardType;
import mage.constants.Duration;
import mage.constants.Outcome;
import mage.constants.SubType;
import mage.constants.WatcherScope;
import mage.constants.Zone;
import mage.counters.CounterType;
import mage.game.Game;
import mage.game.events.GameEvent;
import mage.game.permanent.Permanent;
import mage.game.stack.Spell;
import mage.watchers.Watcher;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

public final class OverflowSubmatrix extends CardImpl {

    public OverflowSubmatrix(UUID ownerId, CardSetInfo setInfo) {
        super(ownerId, setInfo, new CardType[]{CardType.ARTIFACT, CardType.CREATURE}, "{2}{B}");
        this.subtype.add(SubType.BORG);
        this.power = new MageInt(3);
        this.toughness = new MageInt(3);

        // Once during each of your turns, you may cast an artifact creature spell from your graveyard. If you cast a spell this way, that artifact creature enters with a finality counter on it. (If a creature with a finality counter on it would die, exile it instead.)
        this.addAbility(new OverflowSubmatrixPermission(), new OverflowSubmatrixWatcher());
    }

    private OverflowSubmatrix(final OverflowSubmatrix card) {
        super(card);
    }

    @Override
    public OverflowSubmatrix copy() {
        return new OverflowSubmatrix(this);
    }
}

class OverflowSubmatrixPermission extends SimpleStaticAbility {

    OverflowSubmatrixPermission() {
        super(new OverflowSubmatrixEffect());
    }

    private OverflowSubmatrixPermission(final OverflowSubmatrixPermission ability) {
        super(ability);
    }

    @Override
    public OverflowSubmatrixPermission copy() {
        return new OverflowSubmatrixPermission(this);
    }
}

class OverflowSubmatrixEffect extends AsThoughEffectImpl {

    OverflowSubmatrixEffect() {
        super(AsThoughEffectType.CAST_FROM_NOT_OWN_HAND_ZONE, Duration.WhileOnBattlefield, Outcome.Benefit);
        staticText = "Once during each of your turns, you may cast an artifact creature spell from your graveyard. "
                + "If you cast a spell this way, that artifact creature enters with a finality counter on it";
    }

    private OverflowSubmatrixEffect(final OverflowSubmatrixEffect effect) {
        super(effect);
    }

    @Override
    public OverflowSubmatrixEffect copy() {
        return new OverflowSubmatrixEffect(this);
    }

    @Override
    public boolean apply(Game game, Ability source) {
        return true;
    }

    @Override
    public boolean applies(UUID id, Ability source, UUID playerId, Game game) {
        return false;
    }

    @Override
    public boolean applies(UUID id, Ability casting, Ability source, Game game, UUID playerId) {
        if (!source.isControlledBy(playerId) || !game.isActivePlayer(playerId)
                || game.getState().getZone(id) != Zone.GRAVEYARD || !(casting instanceof SpellAbility)) {
            return false;
        }
        SpellAbility spell = (SpellAbility) casting;
        Card card = spell.getCharacteristics(game);
        Permanent permanent = source.getSourcePermanentIfItStillExists(game);
        OverflowSubmatrixWatcher watcher = game.getState().getWatcher(OverflowSubmatrixWatcher.class);
        return card != null && card.isOwnedBy(playerId) && card.isArtifact(game) && card.isCreature(game)
                && permanent != null && watcher != null
                && !watcher.used.contains(new MageObjectReference(permanent, game));
    }
}

class OverflowSubmatrixWatcher extends Watcher {

    final Set<MageObjectReference> used = new HashSet<>();

    OverflowSubmatrixWatcher() {
        super(WatcherScope.GAME);
    }

    @Override
    public void watch(GameEvent event, Game game) {
        if (event.getType() != GameEvent.EventType.SPELL_CAST || event.getApprovingObject() == null
                || !(event.getApprovingObject().getApprovingAbility() instanceof OverflowSubmatrixPermission)) {
            return;
        }
        used.add(event.getApprovingObject().getApprovingMageObjectReference());
        Spell spell = game.getSpell(event.getTargetId());
        if (spell != null) {
            game.addEffect(new AddCounterEnteringCreatureEffect(new MageObjectReference(spell.getCard(), game),
                    CounterType.FINALITY.createInstance(), Outcome.UnboostCreature), spell.getSpellAbility());
        }
    }

    @Override
    public void reset() {
        super.reset();
        used.clear();
    }
}
