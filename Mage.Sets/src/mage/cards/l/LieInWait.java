package mage.cards.l;

import java.util.UUID;

import mage.abilities.Ability;
import mage.abilities.effects.OneShotEffect;
import mage.cards.Card;
import mage.cards.CardImpl;
import mage.cards.CardSetInfo;
import mage.constants.CardType;
import mage.constants.Outcome;
import mage.constants.Zone;
import mage.filter.StaticFilters;
import mage.game.Game;
import mage.game.permanent.Permanent;
import mage.players.Player;
import mage.target.TargetPermanent;
import mage.target.common.TargetCardInYourGraveyard;

/**
 *
 * @author androosss
 */
public final class LieInWait extends CardImpl {

    public LieInWait(UUID ownerId, CardSetInfo setInfo) {
        super(ownerId, setInfo, new CardType[]{CardType.SORCERY}, "{B}{G}{U}");
        

        // Return target creature card from your graveyard to your hand. Lie in Wait deals damage equal to that card's power to target creature.
        this.getSpellAbility().addEffect(new LieInWaitTargetEffect());
        this.getSpellAbility().addTarget(new TargetCardInYourGraveyard(StaticFilters.FILTER_CARD_CREATURE));
        this.getSpellAbility().addTarget(new TargetPermanent(StaticFilters.FILTER_PERMANENT_CREATURE));
    }

    private LieInWait(final LieInWait card) {
        super(card);
    }

    @Override
    public LieInWait copy() {
        return new LieInWait(this);
    }

}

class LieInWaitTargetEffect extends OneShotEffect {

    LieInWaitTargetEffect() {
        super(Outcome.Benefit);
        staticText = "Return target creature card from your graveyard to your hand. "
                + "{this} deals damage equal to that card's power to target creature";
    }

    private LieInWaitTargetEffect(final LieInWaitTargetEffect effect) {
        super(effect);
    }

    @Override
    public LieInWaitTargetEffect copy() {
        return new LieInWaitTargetEffect(this);
    }

    @Override
    public boolean apply(Game game, Ability source) {
        // Read each target separately: EachTargetPointer drops an illegal target from its
        // list, which would shift the creature into the card's place.
        Card card = game.getCard(source.getTargets().get(0).getFirstTarget());
        if (card == null) {
            return false;
        }
        Player controller = game.getPlayer(source.getControllerId());
        if (controller == null) {
            return false;
        }
        boolean result = card.moveToZone(Zone.HAND, source, game, false);
        Permanent permanent = game.getPermanent(source.getTargets().get(1).getFirstTarget());
        if (result && permanent != null) {
            permanent.damage(card.getPower().getValue(), source, game);
        }
        return result;
    }
}
