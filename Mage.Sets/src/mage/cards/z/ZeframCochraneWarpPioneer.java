package mage.cards.z;

import mage.MageInt;
import mage.MageObjectReference;
import mage.abilities.Ability;
import mage.abilities.SpellAbility;
import mage.abilities.common.SimpleStaticAbility;
import mage.abilities.effects.ReplacementEffectImpl;
import mage.abilities.effects.common.continuous.LookAtTopCardOfLibraryAnyTimeEffect;
import mage.abilities.effects.common.continuous.PlayFromTopOfLibraryEffect;
import mage.cards.CardImpl;
import mage.cards.CardSetInfo;
import mage.constants.CardType;
import mage.constants.Duration;
import mage.constants.Outcome;
import mage.constants.SubType;
import mage.constants.SuperType;
import mage.constants.WatcherScope;
import mage.counters.CounterType;
import mage.filter.common.FilterArtifactCard;
import mage.game.Game;
import mage.game.events.EntersTheBattlefieldEvent;
import mage.game.events.GameEvent;
import mage.game.permanent.Permanent;
import mage.watchers.Watcher;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

public final class ZeframCochraneWarpPioneer extends CardImpl {

    public ZeframCochraneWarpPioneer(UUID ownerId, CardSetInfo setInfo) {
        super(ownerId, setInfo, new CardType[]{CardType.CREATURE}, "{2}{U}");
        this.supertype.add(SuperType.LEGENDARY);
        this.subtype.add(SubType.HUMAN);
        this.subtype.add(SubType.PILOT);
        this.power = new MageInt(2);
        this.toughness = new MageInt(3);

        // You may look at the top card of your library any time.
        this.addAbility(new SimpleStaticAbility(new LookAtTopCardOfLibraryAnyTimeEffect()));

        // Once during each of your turns, you may cast an artifact spell from the top of your library.
        this.addAbility(new ZeframTopPermission(), new ZeframTopWatcher());

        // Spacecraft you control enter with two additional charge counters on them.
        this.addAbility(new SimpleStaticAbility(new ZeframSpacecraftCounters()));
    }

    private ZeframCochraneWarpPioneer(final ZeframCochraneWarpPioneer card) {
        super(card);
    }

    @Override
    public ZeframCochraneWarpPioneer copy() {
        return new ZeframCochraneWarpPioneer(this);
    }
}

class ZeframTopPermission extends SimpleStaticAbility {

    ZeframTopPermission() {
        super(new ZeframTopEffect());
    }

    private ZeframTopPermission(final ZeframTopPermission ability) {
        super(ability);
    }

    @Override
    public ZeframTopPermission copy() {
        return new ZeframTopPermission(this);
    }
}

class ZeframTopEffect extends PlayFromTopOfLibraryEffect {

    ZeframTopEffect() {
        super(new FilterArtifactCard("cast an artifact spell"));
        staticText = "Once during each of your turns, you may cast an artifact spell from the top of your library";
    }

    private ZeframTopEffect(final ZeframTopEffect effect) {
        super(effect);
    }

    @Override
    public ZeframTopEffect copy() {
        return new ZeframTopEffect(this);
    }

    @Override
    public boolean applies(UUID objectId, Ability affectedAbility, Ability source, Game game, UUID playerId) {
        Permanent permanent = source.getSourcePermanentIfItStillExists(game);
        ZeframTopWatcher watcher = game.getState().getWatcher(ZeframTopWatcher.class);
        return game.isActivePlayer(playerId) && affectedAbility instanceof SpellAbility && permanent != null
                && watcher != null && !watcher.used.contains(new MageObjectReference(permanent, game))
                && super.applies(objectId, affectedAbility, source, game, playerId);
    }
}

class ZeframTopWatcher extends Watcher {

    final Set<MageObjectReference> used = new HashSet<>();

    ZeframTopWatcher() {
        super(WatcherScope.GAME);
    }

    @Override
    public void watch(GameEvent event, Game game) {
        if (event.getType() == GameEvent.EventType.SPELL_CAST && event.getApprovingObject() != null
                && event.getApprovingObject().getApprovingAbility() instanceof ZeframTopPermission) {
            used.add(event.getApprovingObject().getApprovingMageObjectReference());
        }
    }

    @Override
    public void reset() {
        super.reset();
        used.clear();
    }
}

class ZeframSpacecraftCounters extends ReplacementEffectImpl {

    ZeframSpacecraftCounters() {
        super(Duration.WhileOnBattlefield, Outcome.Benefit);
        staticText = "Spacecraft you control enter with two additional charge counters on them";
    }

    private ZeframSpacecraftCounters(final ZeframSpacecraftCounters effect) {
        super(effect);
    }

    @Override
    public ZeframSpacecraftCounters copy() {
        return new ZeframSpacecraftCounters(this);
    }

    @Override
    public boolean checksEventType(GameEvent event, Game game) {
        return event.getType() == GameEvent.EventType.ENTERS_THE_BATTLEFIELD;
    }

    @Override
    public boolean applies(GameEvent event, Ability source, Game game) {
        Permanent spacecraft = ((EntersTheBattlefieldEvent) event).getTarget();
        return spacecraft != null && spacecraft.isControlledBy(source.getControllerId())
                && spacecraft.hasSubtype(SubType.SPACECRAFT, game);
    }

    @Override
    public boolean replaceEvent(GameEvent event, Ability source, Game game) {
        Permanent spacecraft = ((EntersTheBattlefieldEvent) event).getTarget();
        spacecraft.addCounters(CounterType.CHARGE.createInstance(2),
                source.getControllerId(), source, game, event.getAppliedEffects());
        return false;
    }
}
