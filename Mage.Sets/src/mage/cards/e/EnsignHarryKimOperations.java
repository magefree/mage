package mage.cards.e;

import mage.MageInt;
import mage.MageObjectReference;
import mage.abilities.Ability;
import mage.abilities.common.EntersBattlefieldControlledTriggeredAbility;
import mage.abilities.common.SimpleActivatedAbility;
import mage.abilities.condition.Condition;
import mage.abilities.costs.common.RemoveCounterCost;
import mage.abilities.costs.mana.GenericManaCost;
import mage.abilities.effects.common.DrawCardSourceControllerEffect;
import mage.abilities.effects.common.counter.AddCountersSourceEffect;
import mage.cards.CardImpl;
import mage.cards.CardSetInfo;
import mage.constants.CardType;
import mage.constants.SubType;
import mage.constants.SuperType;
import mage.counters.CounterType;
import mage.filter.StaticFilters;
import mage.filter.common.FilterControlledCreaturePermanent;
import mage.game.Game;
import mage.game.events.GameEvent;
import mage.game.permanent.Permanent;
import mage.target.TargetPermanent;

import java.util.UUID;

public final class EnsignHarryKimOperations extends CardImpl {

    public EnsignHarryKimOperations(UUID ownerId, CardSetInfo setInfo) {
        super(ownerId, setInfo, new CardType[]{CardType.CREATURE}, "{1}{W}");
        this.supertype.add(SuperType.LEGENDARY);
        this.addSubType(SubType.HUMAN, SubType.OFFICER);
        this.power = new MageInt(1);
        this.toughness = new MageInt(2);

        // Whenever another creature you control enters, if it has greater power than Ensign Kim, put a +1/+1 counter on Ensign Kim.
        this.addAbility(new HarryKimTriggeredAbility());

        // {2}, Remove two +1/+1 counters from among creatures you control: Draw a card.
        FilterControlledCreaturePermanent filter = new FilterControlledCreaturePermanent("among creatures you control");
        filter.add(CounterType.P1P1.getPredicate());
        Ability draw = new SimpleActivatedAbility(new DrawCardSourceControllerEffect(1), new GenericManaCost(2));
        draw.addCost(new KimCounterCost(new TargetPermanent(1, 2, filter, true), CounterType.P1P1, 2));
        this.addAbility(draw);
    }

    private EnsignHarryKimOperations(final EnsignHarryKimOperations card) {
        super(card);
    }

    @Override
    public EnsignHarryKimOperations copy() {
        return new EnsignHarryKimOperations(this);
    }
}

final class HarryKimTriggeredAbility extends EntersBattlefieldControlledTriggeredAbility {

    HarryKimTriggeredAbility() {
        super(new AddCountersSourceEffect(CounterType.P1P1.createInstance()),
                StaticFilters.FILTER_CONTROLLED_ANOTHER_CREATURE);
        withInterveningIf(HarryKimPowerCondition.INSTANCE);
        setTriggerPhrase("Whenever another creature you control enters, ");
    }

    private HarryKimTriggeredAbility(final HarryKimTriggeredAbility ability) {
        super(ability);
    }

    @Override
    public boolean checkTrigger(GameEvent event, Game game) {
        if (!super.checkTrigger(event, game)) {
            return false;
        }
        getEffects().get(0).setValue("creature", new MageObjectReference(event.getTargetId(), game));
        return true;
    }

    @Override
    public HarryKimTriggeredAbility copy() {
        return new HarryKimTriggeredAbility(this);
    }
}

enum HarryKimPowerCondition implements Condition {
    INSTANCE;

    @Override
    public boolean apply(Game game, Ability source) {
        Permanent kim = source.getSourcePermanentOrLKI(game);
        MageObjectReference ref = (MageObjectReference) source.getEffects().get(0).getValue("creature");
        Permanent creature = ref == null ? null : game.getPermanentOrLKIBattlefield(ref);
        return kim != null && creature != null && creature.getPower().getValue() > kim.getPower().getValue();
    }

    @Override
    public String toString() {
        return "it has greater power than {this}";
    }
}

final class KimCounterCost extends RemoveCounterCost {

    KimCounterCost(TargetPermanent target, CounterType type, int amount) {
        super(target, type, amount);
    }

    private KimCounterCost(final KimCounterCost cost) {
        super(cost);
    }

    @Override
    public boolean canPay(Ability ability, Ability source, UUID controllerId, Game game) {
        if (!super.canPay(ability, source, controllerId, game)) {
            return false;
        }
        int available = game.getBattlefield()
                .getActivePermanents(((TargetPermanent) target).getFilter(), controllerId, source, game).stream()
                .mapToInt(p -> p.getCounters(game).getCount(CounterType.P1P1))
                .sum();
        return available >= countersToRemove;
    }

    @Override
    public KimCounterCost copy() {
        return new KimCounterCost(this);
    }
}
