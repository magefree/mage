package mage.cards.t;

import mage.MageObjectReference;
import mage.abilities.Ability;
import mage.abilities.PlayLandAbility;
import mage.abilities.SpellAbility;
import mage.abilities.common.SimpleStaticAbility;
import mage.abilities.effects.AsThoughEffectImpl;
import mage.abilities.hint.common.OpenSideboardHint;
import mage.cards.Card;
import mage.cards.CardImpl;
import mage.cards.CardSetInfo;
import mage.constants.AsThoughEffectType;
import mage.constants.CardType;
import mage.constants.Duration;
import mage.constants.Outcome;
import mage.constants.SuperType;
import mage.constants.WatcherScope;
import mage.constants.Zone;
import mage.game.Game;
import mage.game.GameCommanderImpl;
import mage.game.events.GameEvent;
import mage.game.permanent.Permanent;
import mage.players.Player;
import mage.util.CardUtil;
import mage.watchers.Watcher;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

public final class TheHolodeck extends CardImpl {

    public TheHolodeck(UUID ownerId, CardSetInfo setInfo) {
        super(ownerId, setInfo, new CardType[]{CardType.ARTIFACT}, "{7}");
        this.supertype.add(SuperType.LEGENDARY);

        // Once during each of your turns, you may play a permanent card you own from outside the game or from your graveyard.
        this.addAbility(new HolodeckPlayPermission(), new HolodeckPlayWatcher());
    }

    private TheHolodeck(final TheHolodeck card) {
        super(card);
    }

    @Override
    public TheHolodeck copy() {
        return new TheHolodeck(this);
    }
}

class HolodeckPlayPermission extends SimpleStaticAbility {

    HolodeckPlayPermission() {
        super(new HolodeckPlayEffect());
        this.addHint(OpenSideboardHint.instance);
    }

    private HolodeckPlayPermission(final HolodeckPlayPermission ability) {
        super(ability);
    }

    @Override
    public HolodeckPlayPermission copy() {
        return new HolodeckPlayPermission(this);
    }
}

class HolodeckPlayEffect extends AsThoughEffectImpl {

    HolodeckPlayEffect() {
        super(AsThoughEffectType.PLAY_FROM_NOT_OWN_HAND_ZONE, Duration.WhileOnBattlefield, Outcome.Benefit);
        staticText = "Once during each of your turns, you may play a permanent card you own from outside the game "
                + "or from your graveyard";
    }

    private HolodeckPlayEffect(final HolodeckPlayEffect effect) {
        super(effect);
    }

    @Override
    public HolodeckPlayEffect copy() {
        return new HolodeckPlayEffect(this);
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
    public boolean applies(UUID id, Ability playing, Ability source, Game game, UUID playerId) {
        if (!source.isControlledBy(playerId) || !game.isActivePlayer(playerId)) {
            return false;
        }
        Card main = game.getCard(CardUtil.getMainCardId(game, id));
        Player player = game.getPlayer(playerId);
        Permanent permanent = source.getSourcePermanentIfItStillExists(game);
        HolodeckPlayWatcher watcher = game.getState().getWatcher(HolodeckPlayWatcher.class);
        if (main == null || player == null || permanent == null || watcher == null || !main.isOwnedBy(playerId)
                || watcher.used.contains(new MageObjectReference(permanent, game))) {
            return false;
        }
        Zone zone = game.getState().getZone(main.getId());
        boolean ownSideboard = zone == Zone.OUTSIDE && !(game instanceof GameCommanderImpl)
                && player.getSideboard().contains(main.getId());
        // sideboard contains commanders in xmage, so it can't be used in commander games
        if (zone != Zone.GRAVEYARD && !ownSideboard) {
            return false;
        }
        // front face is used in graveyard, but the chosen spell must be checked too
        if (!main.isPermanent(game)) {
            return false;
        }
        if (playing instanceof PlayLandAbility) {
            return true;
        }
        return playing instanceof SpellAbility && ((SpellAbility) playing).getCharacteristics(game).isPermanent(game);
    }
}

class HolodeckPlayWatcher extends Watcher {

    final Set<MageObjectReference> used = new HashSet<>();

    HolodeckPlayWatcher() {
        super(WatcherScope.GAME);
    }

    @Override
    public void watch(GameEvent event, Game game) {
        if ((event.getType() == GameEvent.EventType.SPELL_CAST || event.getType() == GameEvent.EventType.LAND_PLAYED)
                && event.getApprovingObject() != null
                && event.getApprovingObject().getApprovingAbility() instanceof HolodeckPlayPermission) {
            used.add(event.getApprovingObject().getApprovingMageObjectReference());
        }
    }

    @Override
    public void reset() {
        super.reset();
        used.clear();
    }
}
