package mage.abilities.effects.common.combat;

import mage.abilities.Ability;
import mage.abilities.effects.RestrictionEffect;
import mage.constants.Duration;
import mage.constants.Outcome;
import mage.filter.FilterPermanent;
import mage.filter.StaticFilters;
import mage.filter.common.FilterControlledPlaneswalkerPermanent;
import mage.filter.common.FilterCreaturePermanent;
import mage.game.Game;
import mage.game.permanent.Permanent;

import java.util.Optional;
import java.util.UUID;

/**
 * @author LevelX2
 */
public class CantAttackYouAllEffect extends RestrictionEffect {

    private final FilterCreaturePermanent filterAttacker;
    private final FilterPermanent filterDefenders;

    public CantAttackYouAllEffect(Duration duration) {
        this(duration, StaticFilters.FILTER_PERMANENT_CREATURES);
    }

    public CantAttackYouAllEffect(Duration duration, FilterCreaturePermanent filter) {
        this(duration, filter, (FilterPermanent) null);
    }

    public CantAttackYouAllEffect(Duration duration, FilterCreaturePermanent filter, boolean alsoPlaneswalker) {
        this(
                duration,
                filter,
                alsoPlaneswalker ? new FilterControlledPlaneswalkerPermanent("planeswalkers you control") : null
        );
    }

    public CantAttackYouAllEffect(Duration duration, FilterCreaturePermanent filter, FilterPermanent filterDefenders) {
        super(duration, Outcome.Benefit);
        this.filterAttacker = filter;
        this.filterDefenders = filterDefenders;
        this.staticText = (duration == Duration.UntilYourNextTurn ? duration.toString() + ", " : "")
                + this.filterAttacker.getMessage() + " can't attack you"
                + (this.filterDefenders != null ? (" or " + this.filterDefenders.getMessage()) : "");
    }

    protected CantAttackYouAllEffect(final CantAttackYouAllEffect effect) {
        super(effect);
        this.filterAttacker = effect.filterAttacker;
        this.filterDefenders = effect.filterDefenders;
    }

    @Override
    public CantAttackYouAllEffect copy() {
        return new CantAttackYouAllEffect(this);
    }

    @Override
    public void init(Ability source, Game game) {
        super.init(source, game);
        UUID targetId = getTargetPointer().getFirst(game, source);
        if (game.getPlayer(targetId) != null) {
            this.setStartingControllerAndTurnNum(game, targetId, game.getActivePlayerId());
        }
    }

    @Override
    public boolean applies(Permanent permanent, Ability source, Game game) {
        return this.filterAttacker.match(permanent, source.getControllerId(), source, game);
    }

    @Override
    public boolean canAttack(Permanent attacker, UUID defenderId, Ability source, Game game, boolean canUseChooseDialogs) {
        UUID controllerId = source.getControllerId();
        return defenderId == null
            || Optional.ofNullable(game.getPermanent(defenderId))
                .map(defender -> this.filterDefenders == null
                    || !this.filterDefenders.match(defender, controllerId, source, game))
                .orElse(!defenderId.equals(controllerId));
    }
}
