
package mage.cards.c;

import mage.abilities.Ability;
import mage.abilities.common.AttacksAllTriggeredAbility;
import mage.abilities.effects.common.GainLifeEffect;
import mage.abilities.effects.common.LoseLifeTargetEffect;
import mage.cards.CardImpl;
import mage.cards.CardSetInfo;
import mage.constants.CardType;
import mage.constants.SetTargetPointer;
import mage.filter.StaticFilters;

import java.util.UUID;

/**
 *
 * @author LevelX2
 */
public final class CampaignOfVengeance extends CardImpl {

    public CampaignOfVengeance(UUID ownerId, CardSetInfo setInfo) {
        super(ownerId,setInfo,new CardType[]{CardType.ENCHANTMENT},"{3}{W}{B}");

        // Whenever a creature you control attacks, defending player loses 1 life and you gain 1 life.
        Ability ability = new AttacksAllTriggeredAbility(
                new LoseLifeTargetEffect(1).withTargetDescription("defending player"),
                false, StaticFilters.FILTER_PERMANENT_CREATURE_CONTROLLED, SetTargetPointer.PLAYER, false
        );
        ability.addEffect(new GainLifeEffect(1).concatBy("and"));
        this.addAbility(ability);
    }

    private CampaignOfVengeance(final CampaignOfVengeance card) {
        super(card);
    }

    @Override
    public CampaignOfVengeance copy() {
        return new CampaignOfVengeance(this);
    }
}
