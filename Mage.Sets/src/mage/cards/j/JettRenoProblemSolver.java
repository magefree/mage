package mage.cards.j;

import mage.MageInt;
import mage.MageObject;
import mage.abilities.Ability;
import mage.abilities.common.BecomesTappedSourceTriggeredAbility;
import mage.abilities.common.FacedDilemmaTriggeredAbility;
import mage.abilities.condition.Condition;
import mage.abilities.decorator.ConditionalOneShotEffect;
import mage.abilities.effects.common.DrawCardSourceControllerEffect;
import mage.abilities.effects.common.counter.AddCountersSourceEffect;
import mage.abilities.effects.keyword.SurveilEffect;
import mage.abilities.hint.ConditionHint;
import mage.abilities.hint.Hint;
import mage.cards.CardImpl;
import mage.cards.CardSetInfo;
import mage.constants.CardType;
import mage.constants.SubType;
import mage.constants.SuperType;
import mage.counters.CounterType;
import mage.game.Game;

import java.util.Optional;
import java.util.UUID;

/**
 * @author JayDi85
 */
public final class JettRenoProblemSolver extends CardImpl {

    private static final Hint hint = new ConditionHint(
            JettRenoProblemSolverCondition.instance, "Power is 4 or greater"
    );

    public JettRenoProblemSolver(UUID ownerId, CardSetInfo setInfo) {
        super(ownerId, setInfo, new CardType[]{CardType.CREATURE}, "{1}{U}");

        this.supertype.add(SuperType.LEGENDARY);
        this.subtype.add(SubType.HUMAN);
        this.subtype.add(SubType.ARTIFICER);
        this.power = new MageInt(1);
        this.toughness = new MageInt(2);

        // Whenever Jett Reno becomes tapped, surveil 1. If her power is 4 or greater, instead draw a card.
        this.addAbility(new BecomesTappedSourceTriggeredAbility(new ConditionalOneShotEffect(
                new DrawCardSourceControllerEffect(1),
                new SurveilEffect(1),
                JettRenoProblemSolverCondition.instance,
                "surveil 1. If her power is 4 or greater, instead draw a card"
        )).addHint(hint));

        // Whenever you face a dilemma, put a +1/+1 counter on Jett Reno.
        this.addAbility(new FacedDilemmaTriggeredAbility(
                new AddCountersSourceEffect(CounterType.P1P1.createInstance())
        ));
    }

    private JettRenoProblemSolver(final JettRenoProblemSolver card) {
        super(card);
    }

    @Override
    public JettRenoProblemSolver copy() {
        return new JettRenoProblemSolver(this);
    }
}

enum JettRenoProblemSolverCondition implements Condition {
    instance;

    @Override
    public boolean apply(Game game, Ability source) {
        return Optional
                .ofNullable(source.getSourcePermanentOrLKI(game))
                .map(MageObject::getPower)
                .map(MageInt::getValue)
                .orElse(0) >= 4;
    }

    @Override
    public String toString() {
        return "her power is 4 or greater";
    }
}
