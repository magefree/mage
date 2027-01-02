package mage.abilities.keyword;

import mage.abilities.costs.common.ReturnToHandChosenControlledPermanentCost;
import mage.abilities.costs.mana.ManaCostsImpl;
import mage.cards.Card;
import mage.constants.SpellAbilityCastMode;
import mage.filter.common.FilterControlledCreaturePermanent;
import mage.filter.common.FilterControlledPermanent;
import mage.filter.predicate.Predicate;
import mage.filter.predicate.permanent.CanBeBeamedUpPredicate;
import mage.game.permanent.Permanent;
import mage.target.common.TargetControlledPermanent;

/**
 * Cast from the graveyard for the listed mana cost and return a creature you
 * control to its owner's hand. Exile the spell when it leaves the stack.
 *
 * @author muz
 */
public class BeamMeUpAbility extends CastFromGraveyardAbility {

    private static final FilterControlledPermanent filter = new FilterControlledCreaturePermanent();

    static {
        filter.add(CanBeBeamedUpPredicate.instance);
    }

    public BeamMeUpAbility(Card card, String manaString) {
        this(card, manaString, filter);
    }

    /**
     * @param predicate additional restriction for the creature to return
     */
    public BeamMeUpAbility(Card card, String manaString, Predicate<? super Permanent> predicate) {
        this(card, manaString, makeFilter(predicate));
    }

    private BeamMeUpAbility(Card card, String manaString, FilterControlledPermanent returnFilter) {
        super(card, new ManaCostsImpl<>(manaString), SpellAbilityCastMode.BEAM_ME_UP);
        this.addCost(new ReturnToHandChosenControlledPermanentCost(new TargetControlledPermanent(returnFilter)));
    }

    private BeamMeUpAbility(final BeamMeUpAbility ability) {
        super(ability);
    }

    private static FilterControlledPermanent makeFilter(Predicate<? super Permanent> predicate) {
        FilterControlledPermanent newFilter = filter.copy();
        newFilter.add(predicate);
        return newFilter;
    }

    @Override
    public BeamMeUpAbility copy() {
        return new BeamMeUpAbility(this);
    }

    @Override
    public String getRule() {
        return name + (abilityName != null ? ". " + abilityName : "") + " <i>(You may cast this card from your graveyard for " + getManaCosts().getText()
            + " if you also return a creature you control to its owner's hand. Then exile this spell.)</i>";
    }
}
