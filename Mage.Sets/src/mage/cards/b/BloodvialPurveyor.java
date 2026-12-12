package mage.cards.b;

import java.util.UUID;
import mage.MageInt;
import mage.abilities.Ability;
import mage.abilities.common.AttacksTriggeredAbility;
import mage.abilities.common.SpellCastOpponentTriggeredAbility;
import mage.abilities.dynamicvalue.DynamicValue;
import mage.abilities.dynamicvalue.common.PermanentsTargetOpponentControlsCount;
import mage.abilities.dynamicvalue.common.StaticValue;
import mage.abilities.effects.Effect;
import mage.abilities.effects.common.CreateTokenTargetEffect;
import mage.abilities.effects.common.continuous.BoostSourceEffect;
import mage.abilities.keyword.FlyingAbility;
import mage.abilities.keyword.TrampleAbility;
import mage.cards.CardImpl;
import mage.cards.CardSetInfo;
import mage.constants.*;
import mage.filter.FilterPermanent;
import mage.filter.StaticFilters;
import mage.filter.predicate.permanent.TokenPredicate;
import mage.game.Game;
import mage.game.permanent.token.BloodToken;

/**
 *
 * @author weirddan455, JayDi85
 */
public final class BloodvialPurveyor extends CardImpl {

    public BloodvialPurveyor(UUID ownerId, CardSetInfo setInfo) {
        super(ownerId, setInfo, new CardType[]{CardType.CREATURE}, "{2}{B}{B}");

        this.subtype.add(SubType.VAMPIRE);
        this.power = new MageInt(5);
        this.toughness = new MageInt(6);

        // Flying
        this.addAbility(FlyingAbility.getInstance());

        // Trample
        this.addAbility(TrampleAbility.getInstance());

        // Whenever an opponent casts a spell, that player creates a Blood token.
        this.addAbility(new SpellCastOpponentTriggeredAbility(
                Zone.BATTLEFIELD, new CreateTokenTargetEffect(new BloodToken()),
                StaticFilters.FILTER_SPELL_A, false,
                SetTargetPointer.PLAYER
        ));

        // Whenever Bloodvial Purveyor attacks, it gets +1/+0 until end of turn for each Blood token defending player controls.
        this.addAbility(new AttacksTriggeredAbility(
                new BoostSourceEffect(BloodvialPurveyorCount.instance, StaticValue.get(0), Duration.EndOfTurn)
                        .setText("it gets +1/+0 until end of turn for each Blood token defending player controls"),
                false, null, SetTargetPointer.PLAYER
        ));
    }

    private BloodvialPurveyor(final BloodvialPurveyor card) {
        super(card);
    }

    @Override
    public BloodvialPurveyor copy() {
        return new BloodvialPurveyor(this);
    }
}

enum BloodvialPurveyorCount implements DynamicValue {
    instance;

    private static final FilterPermanent filter = new FilterPermanent("Blood token");

    static {
        filter.add(SubType.BLOOD.getPredicate());
        filter.add(TokenPredicate.TRUE);
    }

    private static final DynamicValue xValue = new PermanentsTargetOpponentControlsCount(filter);

    @Override
    public int calculate(Game game, Ability sourceAbility, Effect effect) {
        // use LKI on lookup info from leave player due 800.4i
        Game lkiGame = game.getGameOrLKI(effect.getTargetPointer().getFirst(game, sourceAbility));
        return xValue.calculate(lkiGame, sourceAbility, effect);
    }

    @Override
    public BloodvialPurveyorCount copy() {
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
