package mage.cards.s;

import mage.abilities.Ability;
import mage.abilities.effects.OneShotEffect;
import mage.abilities.effects.common.ExileThenReturnTargetEffect;
import mage.cards.CardImpl;
import mage.cards.CardSetInfo;
import mage.constants.CardType;
import mage.constants.Outcome;
import mage.constants.SubType;
import mage.filter.FilterPermanent;
import mage.filter.predicate.Predicates;
import mage.game.Game;
import mage.game.permanent.Permanent;
import mage.players.Player;
import mage.target.common.TargetControlledCreaturePermanent;

import java.util.Objects;
import java.util.UUID;

/**
 * @author jimga150, JayDi85
 */
public final class SplashPortal extends CardImpl {

    public SplashPortal(UUID ownerId, CardSetInfo setInfo) {
        super(ownerId, setInfo, new CardType[]{CardType.SORCERY}, "{U}");

        // Exile target creature you control, then return it to the battlefield under its owner's control.
        // If that creature is a Bird, Frog, Otter, or Rat, draw a card.
        this.getSpellAbility().addTarget(new TargetControlledCreaturePermanent());
        this.getSpellAbility().addEffect(new ExileThenReturnTargetEffect(false, false).withAfterEffect(
                new SplashPortalDrawEffect()
        ));
    }

    private SplashPortal(final SplashPortal card) {
        super(card);
    }

    @Override
    public SplashPortal copy() {
        return new SplashPortal(this);
    }
}

class SplashPortalDrawEffect extends OneShotEffect {

    private static final FilterPermanent filter = new FilterPermanent();

    static {
        filter.add(Predicates.or(
                SubType.BIRD.getPredicate(),
                SubType.FROG.getPredicate(),
                SubType.OTTER.getPredicate(),
                SubType.RAT.getPredicate()
        ));
    }

    SplashPortalDrawEffect() {
        super(Outcome.DrawCard);
        staticText = "if that creature is a Bird, Frog, Otter, or Rat, draw a card";
    }

    private SplashPortalDrawEffect(final SplashPortalDrawEffect effect) {
        super(effect);
    }

    @Override
    public SplashPortalDrawEffect copy() {
        return new SplashPortalDrawEffect(this);
    }

    @Override
    public boolean apply(Game game, Ability source) {
        Player controller = game.getPlayer(source.getControllerId());
        if (controller == null) {
            return false;
        }
        boolean matched = getTargetPointer().getTargets(game, source)
                .stream()
                .map(game::getPermanent)
                .filter(Objects::nonNull)
                .anyMatch(permanent -> filter.match(permanent, game));
        return matched && controller.drawCards(1, source, game) > 0;
    }
}