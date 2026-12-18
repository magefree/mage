package mage.cards.c;

import mage.abilities.Ability;
import mage.abilities.common.AttacksAllTriggeredAbility;
import mage.abilities.effects.OneShotEffect;
import mage.cards.CardImpl;
import mage.cards.CardSetInfo;
import mage.constants.*;
import mage.filter.common.FilterCreaturePermanent;
import mage.filter.predicate.mageobject.PowerPredicate;
import mage.game.Game;
import mage.game.events.GameEvent;

import java.util.UUID;

/**
 * @author TheElk801
 */
public final class CavalcadeOfCalamity extends CardImpl {

    private static final FilterCreaturePermanent filter
            = new FilterCreaturePermanent("creature you control with power 1 or less");

    static {
        filter.add(TargetController.YOU.getControllerPredicate());
        filter.add(new PowerPredicate(ComparisonType.FEWER_THAN, 2));
    }

    public CavalcadeOfCalamity(UUID ownerId, CardSetInfo setInfo) {
        super(ownerId, setInfo, new CardType[]{CardType.ENCHANTMENT}, "{1}{R}");

        // Whenever a creature you control with power 1 or less attacks, Cavalcade of Calamity deals 1 damage to the player or planeswalker that creature is attacking.
        this.addAbility(new CavalcadeOfCalamityTriggeredAbility(filter));
    }

    private CavalcadeOfCalamity(final CavalcadeOfCalamity card) {
        super(card);
    }

    @Override
    public CavalcadeOfCalamity copy() {
        return new CavalcadeOfCalamity(this);
    }
}

class CavalcadeOfCalamityTriggeredAbility extends AttacksAllTriggeredAbility {

    CavalcadeOfCalamityTriggeredAbility(FilterCreaturePermanent filter) {
        super(new CavalcadeOfCalamityEffect(), false, filter, SetTargetPointer.NONE, false);
    }

    private CavalcadeOfCalamityTriggeredAbility(final CavalcadeOfCalamityTriggeredAbility ability) {
        super(ability);
    }

    @Override
    public CavalcadeOfCalamityTriggeredAbility copy() {
        return new CavalcadeOfCalamityTriggeredAbility(this);
    }

    @Override
    public boolean checkTrigger(GameEvent event, Game game) {
        if (!super.checkTrigger(event, game)) {
            return false;
        }
        // The damage still goes to this defender if the creature has left combat by resolution (ruling).
        getEffects().setValue("defender", event.getTargetId());
        return true;
    }
}

class CavalcadeOfCalamityEffect extends OneShotEffect {

    CavalcadeOfCalamityEffect() {
        super(Outcome.Benefit);
        staticText = "{this} deals 1 damage to the player or planeswalker that creature is attacking.";
    }

    private CavalcadeOfCalamityEffect(final CavalcadeOfCalamityEffect effect) {
        super(effect);
    }

    @Override
    public CavalcadeOfCalamityEffect copy() {
        return new CavalcadeOfCalamityEffect(this);
    }

    @Override
    public boolean apply(Game game, Ability source) {
        UUID defenderId = (UUID) getValue("defender");
        return defenderId != null && game.damagePlayerOrPermanent(
                defenderId, 1, source.getSourceId(), source, game, false, true
        ) > 0;
    }
}
