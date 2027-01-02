package mage.cards.b;

import mage.MageInt;
import mage.abilities.Ability;
import mage.abilities.common.BecomesTappedSourceTriggeredAbility;
import mage.abilities.effects.ReplacementEffectImpl;
import mage.abilities.keyword.LifelinkAbility;
import mage.cards.CardImpl;
import mage.cards.CardSetInfo;
import mage.constants.CardType;
import mage.constants.Duration;
import mage.constants.Outcome;
import mage.constants.SubType;
import mage.constants.SuperType;
import mage.game.Game;
import mage.game.events.AddCountersEvent;
import mage.game.events.GameEvent;
import mage.game.permanent.Permanent;

import java.util.UUID;

public final class BradBoimlerEagerEnsign extends CardImpl {

    public BradBoimlerEagerEnsign(UUID ownerId, CardSetInfo setInfo) {
        super(ownerId, setInfo, new CardType[]{CardType.CREATURE}, "{1}{W}");
        this.supertype.add(SuperType.LEGENDARY);
        this.subtype.add(SubType.HUMAN);
        this.subtype.add(SubType.OFFICER);
        this.power = new MageInt(2);
        this.toughness = new MageInt(2);

        // Lifelink
        this.addAbility(LifelinkAbility.getInstance());

        // Whenever Brad Boimler becomes tapped, until end of turn, if one or more counters would be put on a permanent you control, that many plus one of each of those kinds of counters are put on that permanent instead.
        this.addAbility(new BecomesTappedSourceTriggeredAbility(new BoimlerCountersEffect()));
    }

    private BradBoimlerEagerEnsign(final BradBoimlerEagerEnsign card) {
        super(card);
    }

    @Override
    public BradBoimlerEagerEnsign copy() {
        return new BradBoimlerEagerEnsign(this);
    }
}

class BoimlerCountersEffect extends ReplacementEffectImpl {

    BoimlerCountersEffect() {
        super(Duration.EndOfTurn, Outcome.Benefit, false);
        staticText = "until end of turn, if one or more counters would be put on a permanent you control, "
                + "that many plus one of each of those kinds of counters are put on that permanent instead";
    }

    private BoimlerCountersEffect(final BoimlerCountersEffect effect) {
        super(effect);
    }

    @Override
    public BoimlerCountersEffect copy() {
        return new BoimlerCountersEffect(this);
    }

    @Override
    public boolean checksEventType(GameEvent event, Game game) {
        return event.getType() == GameEvent.EventType.ADD_COUNTERS;
    }

    @Override
    public boolean applies(GameEvent event, Ability source, Game game) {
        Permanent permanent = game.getPermanent(event.getTargetId());
        if (permanent == null) {
            permanent = game.getPermanentEntering(event.getTargetId());
        }
        return permanent != null && event.getAmount() > 0 && permanent.isControlledBy(source.getControllerId());
    }

    @Override
    public boolean replaceEvent(GameEvent event, Ability source, Game game) {
        ((AddCountersEvent) event).addPerCounterType(null, null, 1);
        return false;
    }
}
