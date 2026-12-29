package mage.cards.b;

import mage.MageInt;
import mage.abilities.Ability;
import mage.abilities.common.CardsLeaveGraveyardTriggeredAbility;
import mage.abilities.common.EntersBattlefieldTriggeredAbility;
import mage.abilities.common.delayed.AtTheBeginOfNextEndStepDelayedTriggeredAbility;
import mage.abilities.effects.OneShotEffect;
import mage.abilities.effects.common.GainLifeEffect;
import mage.abilities.effects.common.LoseLifeOpponentsEffect;
import mage.abilities.effects.common.SacrificeTargetEffect;
import mage.abilities.effects.common.continuous.GainAbilityTargetEffect;
import mage.abilities.keyword.FlyingAbility;
import mage.abilities.keyword.HasteAbility;
import mage.cards.Card;
import mage.cards.CardImpl;
import mage.cards.CardSetInfo;
import mage.constants.CardType;
import mage.constants.ComparisonType;
import mage.constants.Duration;
import mage.constants.Outcome;
import mage.constants.SubType;
import mage.constants.Zone;
import mage.filter.FilterCard;
import mage.filter.common.FilterCreatureCard;
import mage.filter.predicate.mageobject.ManaValuePredicate;
import mage.game.Game;
import mage.game.permanent.token.Token;
import mage.players.Player;
import mage.target.common.TargetCardInYourGraveyard;
import mage.target.targetpointer.FixedTarget;
import mage.target.targetpointer.FixedTargets;
import mage.util.functions.CopyTokenFunction;

import java.util.UUID;

public final class Blastoneuron extends CardImpl {

    private static final FilterCard CREATURE = new FilterCreatureCard("creature card with mana value 3 or less from your graveyard");

    static {
        CREATURE.add(new ManaValuePredicate(ComparisonType.FEWER_THAN, 4));
    }

    public Blastoneuron(UUID ownerId, CardSetInfo setInfo) {
        super(ownerId, setInfo, new CardType[]{CardType.CREATURE}, "{3}{B}");
        this.subtype.add(SubType.JELLYFISH);
        this.subtype.add(SubType.LEECH);
        this.power = new MageInt(2);
        this.toughness = new MageInt(2);

        // Flying
        this.addAbility(FlyingAbility.getInstance());

        // When this creature enters, exile target creature card with mana value 3 or less from your graveyard. Create a token that's a copy of it. That token gains haste. Sacrifice it at the beginning of the next end step.
        Ability enters = new EntersBattlefieldTriggeredAbility(new BlastoneuronCopyEffect());
        enters.addTarget(new TargetCardInYourGraveyard(CREATURE));
        this.addAbility(enters);

        // Whenever one or more cards leave your graveyard, each opponent loses 1 life and you gain 1 life.
        Ability leaves = new CardsLeaveGraveyardTriggeredAbility(new LoseLifeOpponentsEffect(1));
        leaves.addEffect(new GainLifeEffect(1).setText("and you gain 1 life"));
        this.addAbility(leaves);
    }

    private Blastoneuron(final Blastoneuron card) {
        super(card);
    }

    @Override
    public Blastoneuron copy() {
        return new Blastoneuron(this);
    }
}

class BlastoneuronCopyEffect extends OneShotEffect {

    BlastoneuronCopyEffect() {
        super(Outcome.Copy);
        staticText = "exile target creature card with mana value 3 or less from your graveyard. "
                + "Create a token that's a copy of it. That token gains haste. Sacrifice it at the beginning of the next end step";
    }

    private BlastoneuronCopyEffect(final BlastoneuronCopyEffect effect) {
        super(effect);
    }

    @Override
    public BlastoneuronCopyEffect copy() {
        return new BlastoneuronCopyEffect(this);
    }

    @Override
    public boolean apply(Game game, Ability source) {
        Player controller = game.getPlayer(source.getControllerId());
        Card card = game.getCard(getTargetPointer().getFirst(game, source));
        if (controller == null || card == null) {
            return false;
        }
        controller.moveCards(card, Zone.EXILED, source, game);
        Token copy = CopyTokenFunction.createTokenCopy(card, game);
        copy.putOntoBattlefield(1, game, source, controller.getId());
        for (UUID id : copy.getLastAddedTokenIds()) {
            game.addEffect(new GainAbilityTargetEffect(HasteAbility.getInstance(), Duration.Custom)
                    .setTargetPointer(new FixedTarget(id, game)), source);
        }
        if (!copy.getLastAddedTokenIds().isEmpty()) {
            game.addDelayedTriggeredAbility(new AtTheBeginOfNextEndStepDelayedTriggeredAbility(
                    new SacrificeTargetEffect("Sacrifice that token", source.getControllerId()).setTargetPointer(new FixedTargets(copy, game))
            ), source);
        }
        return true;
    }
}
