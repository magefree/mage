
package mage.cards.t;

import mage.MageInt;
import mage.abilities.Ability;
import mage.abilities.common.AttacksTriggeredAbility;
import mage.abilities.dynamicvalue.DynamicValue;
import mage.abilities.dynamicvalue.common.PermanentsOnBattlefieldCount;
import mage.abilities.dynamicvalue.common.StaticValue;
import mage.abilities.effects.Effect;
import mage.abilities.effects.common.continuous.BoostSourceEffect;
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
 * @author LevelX2, JayDi85
 */
public final class TerraRavager extends CardImpl {

    public TerraRavager(UUID ownerId, CardSetInfo setInfo) {
        super(ownerId, setInfo, new CardType[]{CardType.CREATURE}, "{2}{R}{R}");
        this.subtype.add(SubType.ELEMENTAL);
        this.subtype.add(SubType.BEAST);

        this.power = new MageInt(0);
        this.toughness = new MageInt(4);

        // Whenever Terra Ravager attacks, it gets +X/+0 until end of turn, where X is the number of lands defending player controls.
        this.addAbility(new AttacksTriggeredAbility(new BoostSourceEffect(
                TerraRavagerValue.instance, StaticValue.get(0), Duration.EndOfTurn, "it"
        ), false));
    }

    private TerraRavager(final TerraRavager card) {
        super(card);
    }

    @Override
    public TerraRavager copy() {
        return new TerraRavager(this);
    }
}

enum TerraRavagerValue implements DynamicValue {
    instance;

    private static final FilterPermanent filter = new FilterLandPermanent("lands defending player controls");

    static {
        filter.add(DefendingPlayerControlsSourceAttackingPredicate.instance);
    }

    private static final DynamicValue xValue = new PermanentsOnBattlefieldCount(filter, null);

    @Override
    public int calculate(Game game, Ability sourceAbility, Effect effect) {
        // use LKI on lookup info from leave player due 800.4i
        Game lkiGame = game.getGameOrLKI(game.getCombat().getDefendingPlayerId(sourceAbility.getSourceId(), game));
        return xValue.calculate(lkiGame, sourceAbility, effect);
    }

    @Override
    public TerraRavagerValue copy() {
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
