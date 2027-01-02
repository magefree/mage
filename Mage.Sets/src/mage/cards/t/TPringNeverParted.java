package mage.cards.t;

import java.util.UUID;
import mage.MageInt;
import mage.MageObjectReference;
import mage.abilities.Ability;
import mage.abilities.common.EntersBattlefieldTriggeredAbility;
import mage.abilities.common.delayed.WhenTargetDiesDelayedTriggeredAbility;
import mage.abilities.effects.OneShotEffect;
import mage.abilities.effects.common.DrawCardSourceControllerEffect;
import mage.abilities.effects.common.FightTargetsEffect;
import mage.cards.CardImpl;
import mage.cards.CardSetInfo;
import mage.constants.CardType;
import mage.constants.Outcome;
import mage.constants.SubType;
import mage.constants.SuperType;
import mage.filter.StaticFilters;
import mage.game.Game;
import mage.game.permanent.Permanent;
import mage.players.Player;
import mage.target.TargetPermanent;
import mage.target.common.TargetOpponentsCreaturePermanent;

public final class TPringNeverParted extends CardImpl {

    public TPringNeverParted(UUID ownerId, CardSetInfo setInfo) {
        super(ownerId, setInfo, new CardType[]{CardType.CREATURE}, "{3}{G}{U}");
        this.supertype.add(SuperType.LEGENDARY);
        this.addSubType(SubType.VULCAN, SubType.CITIZEN);
        this.power = new MageInt(3);
        this.toughness = new MageInt(3);

        // Kal-if-fee — When T'Pring enters, choose another target creature you control and target creature an opponent controls. You may have the chosen creatures fight each other. Whenever a creature that fought this way dies this turn, you draw a card.
        Ability ability = new EntersBattlefieldTriggeredAbility(new TPringFightEffect());
        ability.withFlavorWord("Kal-if-fee");
        ability.addTarget(new TargetPermanent(StaticFilters.FILTER_ANOTHER_TARGET_CREATURE_YOU_CONTROL));
        ability.addTarget(new TargetOpponentsCreaturePermanent());
        this.addAbility(ability);
    }

    private TPringNeverParted(final TPringNeverParted card) {
        super(card);
    }

    @Override
    public TPringNeverParted copy() {
        return new TPringNeverParted(this);
    }
}

final class TPringFightEffect extends OneShotEffect {

    TPringFightEffect() {
        super(Outcome.Benefit);
        staticText = "choose another target creature you control and target creature an opponent controls. You may have the chosen creatures fight each other. Whenever a creature that fought this way dies this turn, you draw a card";
    }

    private TPringFightEffect(final TPringFightEffect effect) {
        super(effect);
    }

    @Override
    public TPringFightEffect copy() {
        return new TPringFightEffect(this);
    }

    @Override
    public boolean apply(Game game, Ability source) {
        Player player = game.getPlayer(source.getControllerId());
        if (player == null || !source.getTargets().get(0).isLegal(source, game)
                || !source.getTargets().get(1).isLegal(source, game)
                || !player.chooseUse(Outcome.Benefit, "Have the chosen creatures fight each other?", source, game)) {
            return false;
        }
        Permanent first = game.getPermanent(source.getTargets().get(0).getFirstTarget());
        Permanent second = game.getPermanent(source.getTargets().get(1).getFirstTarget());
        if (first == null || second == null || !new FightTargetsEffect().apply(game, source)) {
            return false;
        }
        game.addDelayedTriggeredAbility(new TPringDeathTrigger(new MageObjectReference(first, game)), source);
        game.addDelayedTriggeredAbility(new TPringDeathTrigger(new MageObjectReference(second, game)), source);
        return true;
    }
}

final class TPringDeathTrigger extends WhenTargetDiesDelayedTriggeredAbility {

    TPringDeathTrigger(MageObjectReference fighter) {
        super(new DrawCardSourceControllerEffect(1));
        this.mor = fighter;
    }

    private TPringDeathTrigger(final TPringDeathTrigger ability) {
        super(ability);
    }

    @Override
    public void init(Game game) {
        // creature that fought is found by its reference already
    }

    @Override
    public TPringDeathTrigger copy() {
        return new TPringDeathTrigger(this);
    }
}
