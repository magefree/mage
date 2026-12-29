package mage.cards.p;

import mage.abilities.Ability;
import mage.abilities.condition.Condition;
import mage.abilities.effects.OneShotEffect;
import mage.abilities.effects.common.WinGameSourceControllerEffect;
import mage.abilities.effects.common.combat.CantAttackAllEffect;
import mage.abilities.triggers.BeginningOfCombatTriggeredAbility;
import mage.abilities.triggers.BeginningOfUpkeepTriggeredAbility;
import mage.cards.CardImpl;
import mage.cards.CardSetInfo;
import mage.constants.CardType;
import mage.constants.Duration;
import mage.constants.Outcome;
import mage.constants.TargetController;
import mage.counters.Counter;
import mage.filter.common.FilterCreaturePermanent;
import mage.filter.predicate.permanent.ControllerIdPredicate;
import mage.game.Game;
import mage.game.events.DrawCardEvent;
import mage.game.permanent.Permanent;
import mage.players.Player;

import java.util.UUID;

public final class PeaceInOurTime extends CardImpl {

    public PeaceInOurTime(UUID ownerId, CardSetInfo setInfo) {
        super(ownerId, setInfo, new CardType[]{CardType.ENCHANTMENT}, "{3}{W}");

        // At the beginning of combat on each player's turn, that player may draw a card. If they do, they can't attack this turn and you put a peace counter on this enchantment.
        this.addAbility(new BeginningOfCombatTriggeredAbility(
                TargetController.EACH_PLAYER, new PeaceInOurTimeOfferEffect(), false
        ));

        // At the beginning of your upkeep, if this enchantment has twelve or more peace counters on it, you win the game.
        this.addAbility(new BeginningOfUpkeepTriggeredAbility(new WinGameSourceControllerEffect())
                .withInterveningIf(PeaceInOurTimeWinCondition.INSTANCE));
    }

    private PeaceInOurTime(final PeaceInOurTime card) {
        super(card);
    }

    @Override
    public PeaceInOurTime copy() {
        return new PeaceInOurTime(this);
    }
}

class PeaceInOurTimeOfferEffect extends OneShotEffect {

    PeaceInOurTimeOfferEffect() {
        super(Outcome.Benefit);
        staticText = "that player may draw a card. If they do, they can't attack this turn "
                + "and you put a peace counter on this enchantment";
    }

    private PeaceInOurTimeOfferEffect(final PeaceInOurTimeOfferEffect effect) {
        super(effect);
    }

    @Override
    public PeaceInOurTimeOfferEffect copy() {
        return new PeaceInOurTimeOfferEffect(this);
    }

    @Override
    public boolean apply(Game game, Ability source) {
        Player active = game.getPlayer(game.getActivePlayerId());
        if (active == null) {
            return false;
        }
        // 121.3: player who can't draw cards can't choose to draw, empty library is allowed
        DrawCardEvent draw = new DrawCardEvent(active.getId(), source, null);
        if (game.getContinuousEffects().preventedByRuleModification(draw, source, game, true)
                || !active.chooseUse(Outcome.DrawCard, "Draw a card and give up attacking?", source, game)) {
            return false;
        }
        active.drawCards(1, source, game);
        FilterCreaturePermanent creatures = new FilterCreaturePermanent("creatures that player controls");
        creatures.add(new ControllerIdPredicate(active.getId()));
        game.addEffect(new CantAttackAllEffect(Duration.EndOfTurn, creatures), source);
        Permanent peace = source.getSourcePermanentIfItStillExists(game);
        if (peace != null) {
            peace.addCounters(new Counter("peace"), source, game);
        }
        return true;
    }
}

enum PeaceInOurTimeWinCondition implements Condition {
    INSTANCE;

    @Override
    public String toString() {
        return "{this} has twelve or more peace counters on it";
    }

    @Override
    public boolean apply(Game game, Ability source) {
        Permanent peace = source.getSourcePermanentOrLKI(game);
        return peace != null && peace.getCounters(game).getCount("peace") >= 12;
    }
}
