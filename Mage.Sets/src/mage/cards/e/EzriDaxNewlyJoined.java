package mage.cards.e;

import mage.MageInt;
import mage.MageObject;
import mage.MageObjectReference;
import mage.abilities.Ability;
import mage.abilities.common.EntersBattlefieldAbility;
import mage.abilities.effects.OneShotEffect;
import mage.abilities.effects.common.CopyEffect;
import mage.abilities.keyword.FlashAbility;
import mage.cards.Card;
import mage.cards.CardImpl;
import mage.cards.CardSetInfo;
import mage.cards.Cards;
import mage.cards.CardsImpl;
import mage.constants.CardType;
import mage.constants.Outcome;
import mage.constants.SubType;
import mage.constants.SuperType;
import mage.constants.WatcherScope;
import mage.constants.Zone;
import mage.filter.common.FilterCreatureCard;
import mage.game.Game;
import mage.game.events.GameEvent;
import mage.game.events.ZoneChangeEvent;
import mage.game.permanent.PermanentCard;
import mage.players.Player;
import mage.target.TargetCard;
import mage.util.CardUtil;
import mage.util.functions.CopyApplier;
import mage.watchers.Watcher;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

public final class EzriDaxNewlyJoined extends CardImpl {

    public EzriDaxNewlyJoined(UUID ownerId, CardSetInfo setInfo) {
        super(ownerId, setInfo, new CardType[]{CardType.CREATURE}, "{1}{W}");
        this.supertype.add(SuperType.LEGENDARY);
        this.addSubType(SubType.TRILL, SubType.ADVISOR);
        this.power = new MageInt(2);
        this.toughness = new MageInt(2);

        // Flash
        this.addAbility(FlashAbility.getInstance());

        // You may have Ezri Dax enter as a copy of any creature card in your graveyard that was put there from the battlefield this turn, except her name is Ezri Dax, Newly Joined and she's a legendary Trill in addition to her other types.
        this.addAbility(new EntersBattlefieldAbility(new EzriDaxCopyEffect(), true), new EzriDaxDeathsWatcher());
    }

    private EzriDaxNewlyJoined(final EzriDaxNewlyJoined card) {
        super(card);
    }

    @Override
    public EzriDaxNewlyJoined copy() {
        return new EzriDaxNewlyJoined(this);
    }
}

final class EzriDaxCopyEffect extends OneShotEffect {

    EzriDaxCopyEffect() {
        super(Outcome.Copy);
        staticText = "as a copy of any creature card in your graveyard that was put there from the battlefield this turn, except her name is Ezri Dax, Newly Joined and she's a legendary Trill in addition to her other types";
    }

    private EzriDaxCopyEffect(final EzriDaxCopyEffect effect) {
        super(effect);
    }

    @Override
    public boolean apply(Game game, Ability source) {
        Player controller = game.getPlayer(source.getControllerId());
        EzriDaxDeathsWatcher watcher = game.getState().getWatcher(EzriDaxDeathsWatcher.class);
        if (controller == null || watcher == null) {
            return false;
        }
        Cards eligible = new CardsImpl();
        for (Card card : controller.getGraveyard().getCards(game)) {
            if (card.isCreature(game) && watcher.cards.contains(new MageObjectReference(card, game))) {
                eligible.add(card);
            }
        }
        TargetCard choice = new TargetCard(Zone.GRAVEYARD, new FilterCreatureCard());
        choice.withNotTarget(true);
        if (eligible.isEmpty() || !controller.choose(outcome, eligible, choice, source, game)) {
            return false;
        }
        Card selected = game.getCard(choice.getFirstTarget());
        if (selected == null) {
            return false;
        }
        Card front = CardUtil.getDefaultCardSideForBattlefield(game, selected);
        PermanentCard blueprint = new PermanentCard(front, source.getControllerId(), game);
        CopyApplier applier = new EzriDaxCopyApplier();
        applier.apply(game, blueprint, source, source.getSourceId());
        game.addEffect(new CopyEffect(blueprint, source.getSourceId()).setApplier(applier), source);
        return true;
    }

    @Override
    public EzriDaxCopyEffect copy() {
        return new EzriDaxCopyEffect(this);
    }
}

final class EzriDaxCopyApplier extends CopyApplier {

    @Override
    public boolean apply(Game game, MageObject blueprint, Ability source, UUID copyToObjectId) {
        blueprint.setName("Ezri Dax, Newly Joined");
        blueprint.addSuperType(SuperType.LEGENDARY);
        blueprint.addSubType(SubType.TRILL);
        return true;
    }
}

final class EzriDaxDeathsWatcher extends Watcher {

    final Set<MageObjectReference> cards = new HashSet<>();

    EzriDaxDeathsWatcher() {
        super(WatcherScope.GAME);
    }

    @Override
    public void watch(GameEvent event, Game game) {
        if (!(event instanceof ZoneChangeEvent)) {
            return;
        }
        ZoneChangeEvent change = (ZoneChangeEvent) event;
        if (change.getFromZone() == Zone.BATTLEFIELD && change.getToZone() == Zone.GRAVEYARD) {
            Card card = game.getCard(change.getTargetId());
            if (card != null) {
                cards.add(new MageObjectReference(card.getMainCard(), game));
            }
        }
    }

    @Override
    public void reset() {
        super.reset();
        cards.clear();
    }
}
