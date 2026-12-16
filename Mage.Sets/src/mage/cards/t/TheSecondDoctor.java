package mage.cards.t;

import java.util.UUID;
import mage.MageInt;
import mage.abilities.Ability;
import mage.abilities.common.SimpleStaticAbility;
import mage.abilities.effects.OneShotEffect;
import mage.abilities.effects.common.combat.CantAttackYouAllEffect;
import mage.abilities.effects.common.continuous.MaximumHandSizeControllerEffect;
import mage.abilities.triggers.BeginningOfEndStepTriggeredAbility;
import mage.cards.CardImpl;
import mage.cards.CardSetInfo;
import mage.constants.*;
import mage.filter.StaticFilters;
import mage.filter.common.FilterCreaturePermanent;
import mage.filter.predicate.permanent.ControllerIdPredicate;
import mage.game.Game;
import mage.players.Player;
import mage.target.targetpointer.FixedTarget;

/**
 * @author padfoothelix
 */
public final class TheSecondDoctor extends CardImpl {

    public TheSecondDoctor(UUID ownerId, CardSetInfo setInfo) {
        super(ownerId, setInfo, new CardType[]{CardType.CREATURE}, "{2}{W}{U}");

        this.supertype.add(SuperType.LEGENDARY);
        this.subtype.add(SubType.TIME_LORD);
        this.subtype.add(SubType.DOCTOR);
        this.power = new MageInt(2);
        this.toughness = new MageInt(4);

        // Players have no maximum hand size.
        this.addAbility(new SimpleStaticAbility(new MaximumHandSizeControllerEffect(
                Integer.MAX_VALUE, Duration.WhileOnBattlefield,
                MaximumHandSizeControllerEffect.HandSizeModification.SET, TargetController.ANY
        )));

        // How Civil of You -- At the beginning of your end step, each player may draw a card. Each opponent who does can't attack you or permanents you control during their next turn.
        this.addAbility(new BeginningOfEndStepTriggeredAbility(
                new TheSecondDoctorEffect()).withFlavorWord("How Civil of You"));
    }

    private TheSecondDoctor(final TheSecondDoctor card) {
        super(card);
    }

    @Override
    public TheSecondDoctor copy() {
        return new TheSecondDoctor(this);
    }
}

class TheSecondDoctorEffect extends OneShotEffect {
    TheSecondDoctorEffect() {
        super(Outcome.Benefit);
        this.staticText = "each player may draw a card. Each opponent who does can't attack you or permanents you control during their next turn.";
    }

    private TheSecondDoctorEffect(final TheSecondDoctorEffect effect) {
        super(effect);
    }

    @Override
    public TheSecondDoctorEffect copy() {
        return new TheSecondDoctorEffect(this);
    }

    @Override
    public boolean apply(Game game, Ability source) {
        Player controller = game.getPlayer(source.getControllerId());
        if (controller == null) {
            return false;
        }
        for (UUID playerId : game.getState().getPlayersInRange(controller.getId(), game)) {
            Player player = game.getPlayer(playerId);
            if (player != null
                    && player.chooseUse(Outcome.DrawCard, "Draw a card ?", source, game)
                    && player.drawCards(1, source, game) > 0
                    && game.getOpponents(controller.getId()).contains(playerId)) {
                FilterCreaturePermanent filter = new FilterCreaturePermanent();
                filter.add(new ControllerIdPredicate(playerId));
                game.addEffect(
                    new CantAttackYouAllEffect(
                        Duration.UntilEndOfYourNextTurn,
                        filter,
                        StaticFilters.FILTER_CONTROLLED_PERMANENTS
                    ).setTargetPointer(new FixedTarget(playerId)),
                source);
            }
        }
        return true;
    }
}
