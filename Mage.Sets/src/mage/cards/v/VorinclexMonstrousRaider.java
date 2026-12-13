package mage.cards.v;

import mage.MageInt;
import mage.abilities.Ability;
import mage.abilities.common.SimpleStaticAbility;
import mage.abilities.effects.ReplacementEffectImpl;
import mage.abilities.keyword.HasteAbility;
import mage.abilities.keyword.TrampleAbility;
import mage.cards.CardImpl;
import mage.cards.CardSetInfo;
import mage.constants.*;
import mage.game.Game;
import mage.game.events.AddCountersEvent;
import mage.game.events.GameEvent;
import mage.game.permanent.Permanent;
import mage.players.Player;

import java.util.UUID;

/**
 * @author TheElk801, JayDi85
 */
public final class VorinclexMonstrousRaider extends CardImpl {

    public VorinclexMonstrousRaider(UUID ownerId, CardSetInfo setInfo) {
        super(ownerId, setInfo, new CardType[]{CardType.CREATURE}, "{4}{G}{G}");

        this.supertype.add(SuperType.LEGENDARY);
        this.subtype.add(SubType.PHYREXIAN);
        this.subtype.add(SubType.PRAETOR);
        this.power = new MageInt(6);
        this.toughness = new MageInt(6);

        // Trample
        this.addAbility(TrampleAbility.getInstance());

        // Haste
        this.addAbility(HasteAbility.getInstance());

        // If you would put one or more counters on a permanent or player, put twice that many of each of those kinds of counters on that permanent or player instead.
        this.addAbility(new SimpleStaticAbility(new VorinclexMonstrousRaiderEffect(true)));

        // If an opponent would put one or more counters on a permanent or player, they put half that many of each of those kinds of counters on that permanent or player instead, rounded down.
        this.addAbility(new SimpleStaticAbility(new VorinclexMonstrousRaiderEffect(false)));
    }

    private VorinclexMonstrousRaider(final VorinclexMonstrousRaider card) {
        super(card);
    }

    @Override
    public VorinclexMonstrousRaider copy() {
        return new VorinclexMonstrousRaider(this);
    }
}

class VorinclexMonstrousRaiderEffect extends ReplacementEffectImpl {

    private final boolean forController;

    VorinclexMonstrousRaiderEffect(boolean forController) {
        super(Duration.WhileOnBattlefield, Outcome.BoostCreature, false);
        this.forController = forController;
        staticText = forController
                ? "if you would put one or more counters on a permanent or player, " +
                "put twice that many of each of those kinds of counters on that permanent or player instead"
                : "if an opponent would put one or more counters on a permanent or player, " +
                "they put half that many of each of those kinds of counters " +
                "on that permanent or player instead, rounded down";
    }

    private VorinclexMonstrousRaiderEffect(final VorinclexMonstrousRaiderEffect effect) {
        super(effect);
        this.forController = effect.forController;
    }

    @Override
    public boolean replaceEvent(GameEvent event, Ability source, Game game) {
        AddCountersEvent addEvent = (AddCountersEvent) event;
        if (forController) {
            addEvent.multiply(null, source.getControllerId(), 2);
        } else {
            for (AddCountersEvent.CounterEntry entry : addEvent.getCounters()) {
                if (entry.getCount() > 0
                        && entry.getPlayerId() != null
                        && game.getOpponents(entry.getPlayerId()).contains(source.getControllerId())) {
                    entry.setAmountForCounters(Math.floorDiv(entry.getCount(), 2), true);
                }
            }
        }
        return false;
    }

    @Override
    public boolean checksEventType(GameEvent event, Game game) {
        return event.getType() == GameEvent.EventType.ADD_COUNTERS;
    }

    @Override
    public boolean applies(GameEvent event, Ability source, Game game) {
        Player targetPlayer = game.getPlayer(event.getTargetId());
        Permanent targetPermanent = game.getPermanentEntering(event.getTargetId());
        if (targetPermanent == null) {
            targetPermanent = game.getPermanent(event.getTargetId());
        }

        // on a permanent or player
        if (targetPlayer == null && targetPermanent == null) {
            return false;
        }

        AddCountersEvent addEvent = (AddCountersEvent) event;
        if (forController) {
            return addEvent.hasCounters(null, source.getControllerId());
        }
        for (AddCountersEvent.CounterEntry entry : addEvent.getCounters()) {
            if (entry.getCount() > 0
                    && entry.getPlayerId() != null
                    && game.getOpponents(entry.getPlayerId()).contains(source.getControllerId())) {
                return true;
            }
        }
        return false;
    }

    @Override
    public VorinclexMonstrousRaiderEffect copy() {
        return new VorinclexMonstrousRaiderEffect(this);
    }
}
