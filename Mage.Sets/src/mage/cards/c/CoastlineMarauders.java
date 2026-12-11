package mage.cards.c;

import mage.MageInt;
import mage.abilities.Ability;
import mage.abilities.common.AttacksTriggeredAbility;
import mage.abilities.costs.mana.ManaCostsImpl;
import mage.abilities.dynamicvalue.DynamicValue;
import mage.abilities.dynamicvalue.common.PermanentsOnBattlefieldCount;
import mage.abilities.dynamicvalue.common.StaticValue;
import mage.abilities.effects.Effect;
import mage.abilities.effects.common.continuous.BoostSourceEffect;
import mage.abilities.keyword.EncoreAbility;
import mage.abilities.keyword.TrampleAbility;
import mage.cards.CardImpl;
import mage.cards.CardSetInfo;
import mage.constants.CardType;
import mage.constants.Duration;
import mage.constants.SubType;
import mage.filter.FilterPermanent;
import mage.filter.common.FilterLandPermanent;
import mage.filter.predicate.permanent.DefendingPlayerControlsSourceAttackingPredicate;
import mage.game.Game;

import java.util.UUID;

/**
 * @author TheElk801, JayDi85
 */
public final class CoastlineMarauders extends CardImpl {

    public CoastlineMarauders(UUID ownerId, CardSetInfo setInfo) {
        super(ownerId, setInfo, new CardType[]{CardType.CREATURE}, "{2}{R}");

        this.subtype.add(SubType.HUMAN);
        this.subtype.add(SubType.PIRATE);
        this.power = new MageInt(0);
        this.toughness = new MageInt(3);

        // Trample
        this.addAbility(TrampleAbility.getInstance());

        // Whenever Coastline Marauders attacks, it gets +1/+0 until end of turn for each land defending player controls.
        this.addAbility(new AttacksTriggeredAbility(new BoostSourceEffect(
                CoastlineMaraudersValue.instance, StaticValue.get(0), Duration.EndOfTurn
        ).setText("it gets +1/+0 until end of turn for each land defending player controls"), false));

        // Encore {4}{R}{R}
        this.addAbility(new EncoreAbility(new ManaCostsImpl<>("{4}{R}{R}")));
    }

    private CoastlineMarauders(final CoastlineMarauders card) {
        super(card);
    }

    @Override
    public CoastlineMarauders copy() {
        return new CoastlineMarauders(this);
    }
}

enum CoastlineMaraudersValue implements DynamicValue {
    instance;

    private static final FilterPermanent filter = new FilterLandPermanent();

    static {
        filter.add(DefendingPlayerControlsSourceAttackingPredicate.instance);
    }

    private static final DynamicValue xValue = new PermanentsOnBattlefieldCount(filter);

    @Override
    public int calculate(Game game, Ability sourceAbility, Effect effect) {
        // use LKI on lookup info from leave player due 800.4i
        Game lkiGame = game.getGameOrLKI(game.getCombat().getDefendingPlayerId(sourceAbility.getSourceId(), game));
        return xValue.calculate(lkiGame, sourceAbility, effect);
    }

    @Override
    public CoastlineMaraudersValue copy() {
        return this;
    }

    @Override
    public String toString() {
        return xValue.toString();
    }

    @Override
    public String getMessage() {
        return xValue.getMessage();
    }
}
