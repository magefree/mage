package mage.cards.k;

import mage.MageInt;
import mage.MageObjectReference;
import mage.abilities.Ability;
import mage.abilities.DelayedTriggeredAbility;
import mage.abilities.condition.Condition;
import mage.abilities.effects.Effect;
import mage.abilities.effects.OneShotEffect;
import mage.abilities.effects.common.SacrificeTargetEffect;
import mage.abilities.hint.ConditionHint;
import mage.abilities.hint.Hint;
import mage.abilities.triggers.BeginningOfEndStepTriggeredAbility;
import mage.cards.Card;
import mage.cards.CardImpl;
import mage.cards.CardSetInfo;
import mage.constants.*;
import mage.game.Game;
import mage.game.events.GameEvent;
import mage.game.events.ZoneChangeEvent;
import mage.game.permanent.Permanent;
import mage.players.Player;
import mage.target.targetpointer.FixedTargets;
import mage.util.CardUtil;
import mage.watchers.Watcher;

import java.util.*;

/**
 * @author jeffwadsworth, JayDi85
 */
public final class KrovikanVampire extends CardImpl {

    private static final Hint hint = new ConditionHint(
            KrovikanVampireCondition.instance,
            "A creature dealt damage by this creature this turn died"
    );

    public KrovikanVampire(UUID ownerId, CardSetInfo setInfo) {
        super(ownerId, setInfo, new CardType[]{CardType.CREATURE}, "{3}{B}{B}");

        this.subtype.add(SubType.VAMPIRE);
        this.power = new MageInt(3);
        this.toughness = new MageInt(3);

        // At the beginning of each end step, if a creature dealt damage by this creature this turn died, put that card onto the battlefield under your control. Sacrifice it when you lose control of this creature.
        Ability ability = new BeginningOfEndStepTriggeredAbility(
                TargetController.ANY, new KrovikanVampireEffect(),
                false, KrovikanVampireCondition.instance
        );
        ability.addHint(hint);
        ability.addWatcher(new KrovikanVampireWatcher());
        this.addAbility(ability);
    }

    private KrovikanVampire(final KrovikanVampire card) {
        super(card);
    }

    @Override
    public KrovikanVampire copy() {
        return new KrovikanVampire(this);
    }
}

enum KrovikanVampireCondition implements Condition {
    instance;

    @Override
    public boolean apply(Game game, Ability source) {
        KrovikanVampireWatcher watcher = game.getState().getWatcher(KrovikanVampireWatcher.class);
        return watcher != null && watcher.hasCreatureDied(game, source);
    }

    @Override
    public String toString() {
        return "if a creature dealt damage by {this} this turn died";
    }
}

class KrovikanVampireEffect extends OneShotEffect {

    KrovikanVampireEffect() {
        super(Outcome.PutCreatureInPlay);
        staticText = "put that card onto the battlefield under your control. Sacrifice it when you lose control of {this}";
    }

    private KrovikanVampireEffect(final KrovikanVampireEffect effect) {
        super(effect);
    }

    @Override
    public KrovikanVampireEffect copy() {
        return new KrovikanVampireEffect(this);
    }

    @Override
    public boolean apply(Game game, Ability source) {
        Player controller = game.getPlayer(source.getControllerId());
        KrovikanVampireWatcher watcher = game.getState().getWatcher(KrovikanVampireWatcher.class);
        if (controller == null || watcher == null) {
            return false;
        }
        Set<Card> cardsToReturn = watcher.getCardsToReturn(game, source);
        if (cardsToReturn.isEmpty()) {
            return false;
        }
        controller.moveCards(cardsToReturn, Zone.BATTLEFIELD, source, game);
        List<Permanent> returnedPermanents = new ArrayList<>();
        for (Card card : cardsToReturn) {
            Permanent permanent = CardUtil.getPermanentFromCardPutToBattlefield(card, game);
            if (permanent != null) {
                returnedPermanents.add(permanent);
            }
        }
        if (!returnedPermanents.isEmpty()) {
            SacrificeTargetEffect sacrificeEffect = new SacrificeTargetEffect("sacrifice it", controller.getId());
            sacrificeEffect.setTargetPointer(new FixedTargets(returnedPermanents, game));
            MageObjectReference sourceMor = KrovikanVampireWatcher.getSourceReference(game, source);
            game.addDelayedTriggeredAbility(new KrovikanVampireDelayedTriggeredAbility(sacrificeEffect, sourceMor), source);
        }
        return true;
    }
}

class KrovikanVampireWatcher extends Watcher {

    private final Map<MageObjectReference, Set<MageObjectReference>> creaturesDiedBySource = new LinkedHashMap<>();
    private final Set<MageObjectReference> sourcesWithDiedCreature = new LinkedHashSet<>();

    KrovikanVampireWatcher() {
        super(WatcherScope.GAME);
    }

    @Override
    public void watch(GameEvent event, Game game) {
        if (event.getType() != GameEvent.EventType.ZONE_CHANGE) {
            return;
        }
        ZoneChangeEvent zEvent = (ZoneChangeEvent) event;
        if (!zEvent.isDiesEvent() || !zEvent.isPermanentMoved()) {
            return;
        }
        Permanent diedPermanent = zEvent.getTarget();
        if (diedPermanent == null || !diedPermanent.isCreature(game)) {
            return;
        }
        Set<MageObjectReference> damageSources = diedPermanent.getDealtDamageByThisTurn();
        if (damageSources.isEmpty()) {
            return;
        }
        Set<MageObjectReference> diedCardMors = new LinkedHashSet<>();
        for (Card card : CardUtil.getAllCardsFromPermanentLeftBattlefield(diedPermanent, game)) {
            Card realCard = game.getCard(card.getId());
            if (realCard != null && game.getState().getZone(realCard.getMainCard().getId()) == Zone.GRAVEYARD) {
                diedCardMors.add(new MageObjectReference(realCard.getMainCard(), game));
            }
        }
        for (MageObjectReference sourceMor : damageSources) {
            sourcesWithDiedCreature.add(sourceMor);
            if (!diedCardMors.isEmpty()) {
                creaturesDiedBySource
                        .computeIfAbsent(sourceMor, k -> new LinkedHashSet<>())
                        .addAll(diedCardMors);
            }
        }
    }

    @Override
    public void reset() {
        super.reset();
        creaturesDiedBySource.clear();
        sourcesWithDiedCreature.clear();
    }

    static MageObjectReference getSourceReference(Game game, Ability source) {
        int zcc = source.getStackMomentSourceZCC();
        if (zcc == 0) {
            zcc = game.getState().getZoneChangeCounter(source.getSourceId());
        }
        return new MageObjectReference(source.getSourceId(), zcc, game);
    }

    boolean hasCreatureDied(Game game, Ability source) {
        return sourcesWithDiedCreature.contains(getSourceReference(game, source));
    }

    Set<Card> getCardsToReturn(Game game, Ability source) {
        Set<MageObjectReference> diedCards = creaturesDiedBySource.get(getSourceReference(game, source));
        if (diedCards == null || diedCards.isEmpty()) {
            return Collections.emptySet();
        }
        Set<Card> cards = new LinkedHashSet<>();
        for (MageObjectReference mor : diedCards) {
            Card card = mor.getCard(game);
            if (card != null && game.getState().getZone(card.getId()) == Zone.GRAVEYARD) {
                cards.add(card);
            }
        }
        return cards;
    }
}

class KrovikanVampireDelayedTriggeredAbility extends DelayedTriggeredAbility {

    private final MageObjectReference krovikanVampire;

    KrovikanVampireDelayedTriggeredAbility(Effect effect, MageObjectReference krovikanVampire) {
        super(effect, Duration.EndOfGame, true, false);
        this.krovikanVampire = krovikanVampire;
        setTriggerPhrase("When you lose control of {this}, ");
    }

    private KrovikanVampireDelayedTriggeredAbility(final KrovikanVampireDelayedTriggeredAbility ability) {
        super(ability);
        this.krovikanVampire = ability.krovikanVampire;
    }

    @Override
    public KrovikanVampireDelayedTriggeredAbility copy() {
        return new KrovikanVampireDelayedTriggeredAbility(this);
    }

    @Override
    public boolean checkEventType(GameEvent event, Game game) {
        return event.getType() == GameEvent.EventType.LOST_CONTROL
                || event.getType() == GameEvent.EventType.ZONE_CHANGE;
    }

    @Override
    public boolean checkTrigger(GameEvent event, Game game) {
        if (event.getType() == GameEvent.EventType.LOST_CONTROL) {
            return krovikanVampire.refersTo(event.getTargetId(), game)
                    && isControlledBy(event.getPlayerId());
        }
        if (event.getType() == GameEvent.EventType.ZONE_CHANGE) {
            ZoneChangeEvent zEvent = (ZoneChangeEvent) event;
            return zEvent.getFromZone() == Zone.BATTLEFIELD
                    && zEvent.getTarget() != null
                    && krovikanVampire.refersTo(zEvent.getTarget(), game)
                    && zEvent.getTarget().isControlledBy(getControllerId());
        }
        return false;
    }
}
