package mage.cards.r;

import mage.abilities.Ability;
import mage.abilities.Mode;
import mage.abilities.effects.OneShotEffect;
import mage.abilities.effects.common.continuous.GainControlTargetEffect;
import mage.cards.CardImpl;
import mage.cards.CardSetInfo;
import mage.constants.CardType;
import mage.constants.Duration;
import mage.constants.Outcome;
import mage.constants.TargetController;
import mage.filter.FilterPermanent;
import mage.filter.StaticFilters;
import mage.filter.common.FilterNonlandPermanent;
import mage.game.Game;
import mage.game.permanent.Permanent;
import mage.players.Player;
import mage.target.TargetPermanent;
import mage.target.common.TargetOpponent;
import mage.target.targetpointer.FixedTarget;

import java.util.UUID;

/**
 * @author PedroSeraggi
 */
public final class RulesOfAcquisition extends CardImpl {

    private static final FilterPermanent filter = new FilterNonlandPermanent("nonland permanent an opponent controls");

    static {
        filter.add(TargetController.OPPONENT.getControllerPredicate());
    }

    public RulesOfAcquisition(UUID ownerId, CardSetInfo setInfo) {
        super(ownerId, setInfo, new CardType[]{CardType.SORCERY}, "{3}{U}{U}");

        // Choose one --
        // * Follow the 3rd Rule -- Gain control of target nonland permanent an opponent controls. That opponent draws three cards.
        this.getSpellAbility().addEffect(new RulesOfAcquisitionGainEffect());
        this.getSpellAbility().addTarget(new TargetPermanent(filter));
        this.getSpellAbility().withFirstModeFlavorWord("Follow the 3rd Rule");

        // * Follow the 98th Rule -- Target opponent gains control of target nonland permanent you control. If they do, you draw three cards.
        this.getSpellAbility().addMode(new Mode(new RulesOfAcquisitionGiveEffect())
                .addTarget(new TargetOpponent())
                .addTarget(new TargetPermanent(StaticFilters.FILTER_CONTROLLED_PERMANENT_NON_LAND))
                .withFlavorWord("Follow the 98th Rule"));
    }

    private RulesOfAcquisition(final RulesOfAcquisition card) {
        super(card);
    }

    @Override
    public RulesOfAcquisition copy() {
        return new RulesOfAcquisition(this);
    }
}

class RulesOfAcquisitionGainEffect extends OneShotEffect {

    RulesOfAcquisitionGainEffect() {
        super(Outcome.GainControl);
        staticText = "gain control of target nonland permanent an opponent controls. That opponent draws three cards";
    }

    private RulesOfAcquisitionGainEffect(final RulesOfAcquisitionGainEffect effect) {
        super(effect);
    }

    @Override
    public RulesOfAcquisitionGainEffect copy() {
        return new RulesOfAcquisitionGainEffect(this);
    }

    @Override
    public boolean apply(Game game, Ability source) {
        Permanent permanent = game.getPermanent(getTargetPointer().getFirst(game, source));
        if (permanent == null) {
            return false;
        }
        Player opponent = game.getPlayer(permanent.getControllerId());
        game.addEffect(new GainControlTargetEffect(Duration.Custom, true)
                .setTargetPointer(new FixedTarget(permanent, game)), source);
        game.processAction();
        if (opponent != null) {
            opponent.drawCards(3, source, game);
        }
        return true;
    }
}

class RulesOfAcquisitionGiveEffect extends OneShotEffect {

    RulesOfAcquisitionGiveEffect() {
        super(Outcome.DrawCard);
        staticText = "target opponent gains control of target nonland permanent you control. If they do, you draw three cards";
    }

    private RulesOfAcquisitionGiveEffect(final RulesOfAcquisitionGiveEffect effect) {
        super(effect);
    }

    @Override
    public RulesOfAcquisitionGiveEffect copy() {
        return new RulesOfAcquisitionGiveEffect(this);
    }

    @Override
    public boolean apply(Game game, Ability source) {
        Player player = game.getPlayer(source.getControllerId());
        Player opponent = game.getPlayer(getTargetPointer().getFirst(game, source));
        Permanent permanent = game.getPermanent(source.getTargets().get(1).getFirstTarget());
        if (player == null || opponent == null || permanent == null) {
            return false;
        }
        game.addEffect(new GainControlTargetEffect(Duration.Custom, true, opponent.getId())
                .setTargetPointer(new FixedTarget(permanent, game)), source);
        game.processAction();
        if (permanent.isControlledBy(opponent.getId())) {
            player.drawCards(3, source, game);
        }
        return true;
    }
}
