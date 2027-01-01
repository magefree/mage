package mage.cards.r;

import mage.abilities.effects.common.continuous.BoostTargetEffect;
import mage.cards.CardImpl;
import mage.cards.CardSetInfo;
import mage.constants.CardType;
import mage.constants.Duration;
import mage.filter.FilterPermanent;
import mage.filter.common.FilterCreaturePermanent;
import mage.filter.predicate.other.AnotherTargetPredicate;
import mage.target.TargetPermanent;
import mage.target.common.TargetCreaturePermanent;
import mage.target.targetpointer.SecondTargetPointer;

import java.util.UUID;

/**
 * @author TheElk801
 */
public final class RookieMistake extends CardImpl {

    private static final FilterPermanent filter = new FilterCreaturePermanent();

    static {
        filter.add(new AnotherTargetPredicate(2));
    }

    public RookieMistake(UUID ownerId, CardSetInfo setInfo) {
        super(ownerId, setInfo, new CardType[]{CardType.INSTANT}, "{U}");

        // Until end of turn, target creature gets +0/+2 and another target creature gets -2/-0.
        this.getSpellAbility().addEffect(new BoostTargetEffect(0, 2, Duration.EndOfTurn)
                .setText("until end of turn, target creature gets +0/+2"));
        this.getSpellAbility().addEffect(new BoostTargetEffect(-2, 0, Duration.EndOfTurn)
                .setTargetPointer(new SecondTargetPointer())
                .setText("another target creature gets -2/-0").concatBy("and"));
        TargetPermanent target = new TargetCreaturePermanent();
        target.setTargetTag(1);
        this.getSpellAbility().addTarget(target.withChooseHint("+0/+2"));
        target = new TargetPermanent(filter);
        target.setTargetTag(2);
        this.getSpellAbility().addTarget(target.withChooseHint("-2/-0"));
    }

    private RookieMistake(final RookieMistake card) {
        super(card);
    }

    @Override
    public RookieMistake copy() {
        return new RookieMistake(this);
    }
}
