package mage.cards.u;

import mage.MageInt;
import mage.abilities.Ability;
import mage.abilities.common.LandfallAbility;
import mage.abilities.common.delayed.AtTheBeginOfNextEndStepDelayedTriggeredAbility;
import mage.abilities.common.delayed.ReflexiveTriggeredAbility;
import mage.abilities.effects.OneShotEffect;
import mage.abilities.effects.common.DrawCardSourceControllerEffect;
import mage.abilities.effects.common.continuous.GainAbilityTargetEffect;
import mage.abilities.keyword.FlyingAbility;
import mage.abilities.keyword.HasteAbility;
import mage.abilities.keyword.StationAbility;
import mage.abilities.keyword.StationLevelAbility;
import mage.cards.Card;
import mage.cards.CardImpl;
import mage.cards.CardSetInfo;
import mage.constants.CardType;
import mage.constants.Duration;
import mage.constants.Outcome;
import mage.constants.SubType;
import mage.constants.SuperType;
import mage.constants.Zone;
import mage.filter.common.FilterCreatureCard;
import mage.game.Game;
import mage.game.permanent.Permanent;
import mage.players.Player;
import mage.target.common.TargetCardInHand;
import mage.target.targetpointer.FixedTarget;

import mage.util.CardUtil;

import java.util.UUID;

public final class USSFarragutBoldExplorer extends CardImpl {

    public USSFarragutBoldExplorer(UUID ownerId, CardSetInfo setInfo) {
        super(ownerId, setInfo, new CardType[]{CardType.ARTIFACT}, "{6}");
        this.supertype.add(SuperType.LEGENDARY);
        this.addSubType(SubType.SPACECRAFT);
        this.power = new MageInt(4);
        this.toughness = new MageInt(4);

        // Landfall — Whenever a land you control enters, you may put a creature card from your hand onto the battlefield. That creature gains haste. At the beginning of the next end step, put it on the bottom of your library. When you do, draw a card.
        this.addAbility(new LandfallAbility(new FarragutLandfallEffect(), false));

        // Station (Tap another creature you control: Put charge counters equal to its power on this Spacecraft. Station only as a sorcery. It's an artifact creature at 7+.)
        this.addAbility(new StationAbility());

        // 7+ | Flying
        this.addAbility(new StationLevelAbility(7).withPT(4, 4).withLevelAbility(FlyingAbility.getInstance()));
    }

    private USSFarragutBoldExplorer(final USSFarragutBoldExplorer card) {
        super(card);
    }

    @Override
    public USSFarragutBoldExplorer copy() {
        return new USSFarragutBoldExplorer(this);
    }
}

final class FarragutLandfallEffect extends OneShotEffect {

    FarragutLandfallEffect() {
        super(Outcome.PutCreatureInPlay);
        staticText = "you may put a creature card from your hand onto the battlefield. That creature gains haste. At the beginning of the next end step, put it on the bottom of your library. When you do, draw a card";
    }

    private FarragutLandfallEffect(final FarragutLandfallEffect effect) {
        super(effect);
    }

    @Override
    public boolean apply(Game game, Ability source) {
        Player controller = game.getPlayer(source.getControllerId());
        if (controller == null) {
            return false;
        }
        TargetCardInHand choice = new TargetCardInHand(0, 1, new FilterCreatureCard());
        choice.withNotTarget(true);
        if (!controller.choose(outcome, choice, source, game)) {
            return false;
        }
        Card card = game.getCard(choice.getFirstTarget());
        if (card == null || !controller.moveCards(card, Zone.BATTLEFIELD, source, game)) {
            return false;
        }
        Permanent creature = CardUtil.getPermanentFromCardPutToBattlefield(card, game);
        if (creature != null) {
            FixedTarget target = new FixedTarget(creature, game);
            game.addEffect(new GainAbilityTargetEffect(HasteAbility.getInstance(), Duration.Custom)
                    .setTargetPointer(target.copy()), source);
            game.addDelayedTriggeredAbility(new AtTheBeginOfNextEndStepDelayedTriggeredAbility(
                    new FarragutReturnEffect().setTargetPointer(target)), source);
        }
        return true;
    }

    @Override
    public FarragutLandfallEffect copy() {
        return new FarragutLandfallEffect(this);
    }
}

final class FarragutReturnEffect extends OneShotEffect {

    FarragutReturnEffect() {
        super(Outcome.DrawCard);
        staticText = "put that creature on the bottom of your library. When you do, draw a card";
    }

    private FarragutReturnEffect(final FarragutReturnEffect effect) {
        super(effect);
    }

    @Override
    public boolean apply(Game game, Ability source) {
        Permanent creature = game.getPermanent(getTargetPointer().getFirst(game, source));
        Player controller = game.getPlayer(source.getControllerId());
        if (creature == null || controller == null) {
            return false;
        }
        Player owner = game.getPlayer(creature.getOwnerId());
        if (owner == null || !owner.putCardsOnBottomOfLibrary(creature, game, source)
                || game.getState().getZone(creature.getId()) != Zone.LIBRARY) {
            return false;
        }
        game.fireReflexiveTriggeredAbility(new ReflexiveTriggeredAbility(new DrawCardSourceControllerEffect(1), false), source);
        return true;
    }

    @Override
    public FarragutReturnEffect copy() {
        return new FarragutReturnEffect(this);
    }
}
