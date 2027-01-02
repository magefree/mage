package mage.cards.q;

import mage.ApprovingObject;
import mage.MageInt;
import mage.MageObjectReference;
import mage.abilities.Ability;
import mage.abilities.SpellAbility;
import mage.abilities.common.EntersBattlefieldTriggeredAbility;
import mage.abilities.common.SimpleActivatedAbility;
import mage.abilities.costs.common.ExileFromHandCost;
import mage.abilities.effects.ContinuousEffectImpl;
import mage.abilities.effects.OneShotEffect;
import mage.cards.Card;
import mage.cards.CardImpl;
import mage.cards.CardSetInfo;
import mage.constants.CardType;
import mage.constants.Duration;
import mage.constants.Layer;
import mage.constants.Outcome;
import mage.constants.SubLayer;
import mage.constants.SubType;
import mage.constants.SuperType;
import mage.constants.Zone;
import mage.game.Game;
import mage.players.Player;
import mage.target.common.TargetCardInHand;

import java.util.UUID;

public final class QStackingTheDeck extends CardImpl {

    public QStackingTheDeck(UUID ownerId, CardSetInfo setInfo) {
        super(ownerId, setInfo, new CardType[]{CardType.CREATURE}, "{2}{R}{R}");
        this.supertype.add(SuperType.LEGENDARY);
        this.subtype.add(SubType.Q);
        this.power = new MageInt(4);
        this.toughness = new MageInt(4);

        // When Q enters, shuffle your library, then exile cards from the top of your library until you exile a nonland card. That nonland card gains "Exile a card from your hand: Create a copy of this card. You may cast the copy. Activate only during your turn and only if this card is exiled."
        this.addAbility(new EntersBattlefieldTriggeredAbility(new QStackingTheDeckEffect()));
    }

    private QStackingTheDeck(final QStackingTheDeck card) {
        super(card);
    }

    @Override
    public QStackingTheDeck copy() {
        return new QStackingTheDeck(this);
    }
}

class QStackingTheDeckEffect extends OneShotEffect {

    QStackingTheDeckEffect() {
        super(Outcome.Benefit);
        staticText = "shuffle your library, then exile cards from the top of your library until you exile a nonland "
                + "card. That nonland card gains \"Exile a card from your hand: Create a copy of this card. "
                + "You may cast the copy. Activate only during your turn and only if this card is exiled.\"";
    }

    private QStackingTheDeckEffect(final QStackingTheDeckEffect effect) {
        super(effect);
    }

    @Override
    public QStackingTheDeckEffect copy() {
        return new QStackingTheDeckEffect(this);
    }

    @Override
    public boolean apply(Game game, Ability source) {
        Player controller = game.getPlayer(source.getControllerId());
        if (controller == null) {
            return false;
        }
        controller.shuffleLibrary(source, game);
        for (Card card : controller.getLibrary().getCards(game)) {
            boolean land = card.isLand(game);
            if (controller.moveCards(card, Zone.EXILED, source, game) && !land
                    && game.getState().getZone(card.getId()) == Zone.EXILED) {
                game.addEffect(new QGrantExileAbility(new MageObjectReference(card, game)), source);
                break;
            }
        }
        return true;
    }
}

class QGrantExileAbility extends ContinuousEffectImpl {

    private final MageObjectReference reference;
    private final Ability ability;

    QGrantExileAbility(MageObjectReference reference) {
        super(Duration.Custom, Layer.AbilityAddingRemovingEffects_6, SubLayer.NA, Outcome.AddAbility);
        this.reference = reference;
        this.ability = new QExileCopyAbility();
    }

    private QGrantExileAbility(final QGrantExileAbility effect) {
        super(effect);
        this.reference = effect.reference;
        this.ability = effect.ability.copy();
    }

    @Override
    public QGrantExileAbility copy() {
        return new QGrantExileAbility(this);
    }

    @Override
    public boolean apply(Game game, Ability source) {
        Card card = reference.getCard(game);
        if (card == null || game.getState().getZone(card.getId()) != Zone.EXILED) {
            discard();
            return false;
        }
        game.getState().addOtherAbility(card, ability);
        return true;
    }
}

class QExileCopyAbility extends SimpleActivatedAbility {

    QExileCopyAbility() {
        super(Zone.EXILED, new QExileCopyEffect(), new ExileFromHandCost(new TargetCardInHand()));
    }

    private QExileCopyAbility(final QExileCopyAbility ability) {
        super(ability);
    }

    @Override
    public QExileCopyAbility copy() {
        return new QExileCopyAbility(this);
    }

    @Override
    public ActivationStatus canActivate(UUID playerId, Game game) {
        return game.isActivePlayer(playerId) ? super.canActivate(playerId, game) : ActivationStatus.getFalse();
    }

    @Override
    public String getRule() {
        return super.getRule() + " Activate only during your turn and only if this card is exiled.";
    }
}

class QExileCopyEffect extends OneShotEffect {

    QExileCopyEffect() {
        super(Outcome.Benefit);
        staticText = "Create a copy of this card. You may cast the copy";
    }

    private QExileCopyEffect(final QExileCopyEffect effect) {
        super(effect);
    }

    @Override
    public QExileCopyEffect copy() {
        return new QExileCopyEffect(this);
    }

    @Override
    public boolean apply(Game game, Ability source) {
        Player controller = game.getPlayer(source.getControllerId());
        Card original = game.getCard(source.getSourceId());
        if (controller == null || original == null) {
            return false;
        }
        Card copy = game.copyCard(original, source, controller.getId());
        copy.setZone(Zone.EXILED, game);
        if (!controller.chooseUse(Outcome.Benefit, "Cast the copy of " + copy.getLogName() + '?', source, game)) {
            return true;
        }
        game.getState().setValue("PlayFromNotOwnHandZone" + copy.getId(), Boolean.TRUE);
        try {
            SpellAbility spell = controller.chooseAbilityForCast(copy, game, false);
            if (spell != null) {
                controller.cast(spell, game, false, new ApprovingObject(source, game));
            }
        } finally {
            game.getState().setValue("PlayFromNotOwnHandZone" + copy.getId(), null);
        }
        return true;
    }
}
