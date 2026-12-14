package mage.cards.a;

import mage.MageInt;
import mage.abilities.Ability;
import mage.abilities.TriggeredAbilityImpl;
import mage.abilities.common.TheRingTemptsYouChooseAnotherTriggeredAbility;
import mage.abilities.effects.OneShotEffect;
import mage.abilities.effects.common.counter.AddCounterChoiceSourceEffect;
import mage.cards.CardImpl;
import mage.cards.CardSetInfo;
import mage.constants.CardType;
import mage.constants.Outcome;
import mage.constants.SubType;
import mage.constants.SuperType;
import mage.constants.Zone;
import mage.counters.Counter;
import mage.counters.CounterType;
import mage.counters.Counters;
import mage.filter.StaticFilters;
import mage.game.Game;
import mage.game.events.CountersAddedEvent;
import mage.game.events.GameEvent;
import mage.game.permanent.Permanent;
import mage.target.TargetPermanent;

import java.util.UUID;

/**
 * @author TheElk801, JayDi85
 */
public final class AragornCompanyLeader extends CardImpl {

    public AragornCompanyLeader(UUID ownerId, CardSetInfo setInfo) {
        super(ownerId, setInfo, new CardType[]{CardType.CREATURE}, "{1}{G}{W}");

        this.supertype.add(SuperType.LEGENDARY);
        this.subtype.add(SubType.HUMAN);
        this.subtype.add(SubType.RANGER);
        this.power = new MageInt(3);
        this.toughness = new MageInt(3);

        // Whenever the Ring tempts you, if you chose a creature other than Aragorn, Company Leader as your Ring-bearer, put your choice of a counter from among first strike, vigilance, deathtouch, and lifelink on Aragorn.
        this.addAbility(new TheRingTemptsYouChooseAnotherTriggeredAbility(new AddCounterChoiceSourceEffect(
                CounterType.FIRST_STRIKE, CounterType.VIGILANCE, CounterType.DEATHTOUCH, CounterType.LIFELINK
        ).setText("put your choice of a counter from among first strike, vigilance, deathtouch, and lifelink on {this}")));

        // Whenever you put one or more counters on Aragorn, put one of each of those kinds of counters on up to one other target creature.
        this.addAbility(new AragornCompanyLeaderTriggeredAbility());
    }

    private AragornCompanyLeader(final AragornCompanyLeader card) {
        super(card);
    }

    @Override
    public AragornCompanyLeader copy() {
        return new AragornCompanyLeader(this);
    }
}

class AragornCompanyLeaderTriggeredAbility extends TriggeredAbilityImpl {

    AragornCompanyLeaderTriggeredAbility() {
        super(Zone.BATTLEFIELD, new AragornCompanyLeaderEffect());
        this.addTarget(new TargetPermanent(0, 1, StaticFilters.FILTER_ANOTHER_TARGET_CREATURE));
    }

    private AragornCompanyLeaderTriggeredAbility(final AragornCompanyLeaderTriggeredAbility ability) {
        super(ability);
    }

    @Override
    public AragornCompanyLeaderTriggeredAbility copy() {
        return new AragornCompanyLeaderTriggeredAbility(this);
    }

    @Override
    public boolean checkEventType(GameEvent event, Game game) {
        return event.getType() == GameEvent.EventType.COUNTERS_ADDED;
    }

    @Override
    public boolean checkTrigger(GameEvent event, Game game) {
        if (!event.getTargetId().equals(getSourceId())) {
            return false;
        }
        Counters added = ((CountersAddedEvent) event).getCountersForPlayer(getControllerId());
        if (added.isEmpty()) {
            return false;
        }
        getEffects().setValue("counters", added);
        return true;
    }

    @Override
    public String getRule() {
        return "Whenever you put one or more counters on {this}, " +
                "put one of each of those kinds of counters on up to one other target creature.";
    }
}

class AragornCompanyLeaderEffect extends OneShotEffect {

    AragornCompanyLeaderEffect() {
        super(Outcome.BoostCreature);
    }

    private AragornCompanyLeaderEffect(final AragornCompanyLeaderEffect effect) {
        super(effect);
    }

    @Override
    public AragornCompanyLeaderEffect copy() {
        return new AragornCompanyLeaderEffect(this);
    }

    @Override
    public boolean apply(Game game, Ability source) {
        Permanent target = game.getPermanent(getTargetPointer().getFirst(game, source));
        Counters added = (Counters) getValue("counters");
        if (target == null || added == null || added.isEmpty()) {
            return false;
        }
        Counters oneOfEach = new Counters();
        for (Counter counter : added.values()) {
            Counter one = counter.copy();
            one.setCount(1);
            oneOfEach.addCounter(one);
        }
        return target.addCounters(oneOfEach, source.getControllerId(), source, game);
    }
}
