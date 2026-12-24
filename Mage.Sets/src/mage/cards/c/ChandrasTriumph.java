package mage.cards.c;

import mage.abilities.condition.Condition;
import mage.abilities.condition.common.PermanentsOnTheBattlefieldCondition;
import mage.abilities.decorator.ConditionalOneShotEffect;
import mage.abilities.effects.common.DamageTargetEffect;
import mage.cards.CardImpl;
import mage.cards.CardSetInfo;
import mage.constants.CardType;
import mage.constants.SubType;
import mage.constants.TargetController;
import mage.filter.FilterPermanent;
import mage.filter.common.FilterControlledPlaneswalkerPermanent;
import mage.filter.common.FilterCreatureOrPlaneswalkerPermanent;
import mage.target.TargetPermanent;

import java.util.UUID;

/**
 * @author TheElk801
 */
public final class ChandrasTriumph extends CardImpl {

    private static final FilterPermanent filter
            = new FilterCreatureOrPlaneswalkerPermanent("creature or planeswalker an opponent controls");
    private static final FilterPermanent chandraFilter = new FilterControlledPlaneswalkerPermanent(SubType.CHANDRA);
    private static final Condition condition = new PermanentsOnTheBattlefieldCondition(chandraFilter);

    static {
        filter.add(TargetController.OPPONENT.getControllerPredicate());
    }

    public ChandrasTriumph(UUID ownerId, CardSetInfo setInfo) {
        super(ownerId, setInfo, new CardType[]{CardType.INSTANT}, "{1}{R}");

        // Chandra's Triumph deals 3 damage to target creature or planeswalker an opponent controls. Chandra's Triumph deals 5 damage to that permanent instead
        // if you control a Chandra planeswalker.
        this.getSpellAbility().addEffect(new ConditionalOneShotEffect(
                new DamageTargetEffect(5), new DamageTargetEffect(3), condition,
                "{this} deals 3 damage to target creature or planeswalker an opponent controls. " +
                        "{this} deals 5 damage to that permanent instead if you control a Chandra planeswalker."
        ));
        this.getSpellAbility().addTarget(new TargetPermanent(filter));
    }

    private ChandrasTriumph(final ChandrasTriumph card) {
        super(card);
    }

    @Override
    public ChandrasTriumph copy() {
        return new ChandrasTriumph(this);
    }
}
