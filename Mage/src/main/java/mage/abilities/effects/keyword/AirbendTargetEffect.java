package mage.abilities.effects.keyword;

import mage.MageIdentifier;
import mage.abilities.Ability;
import mage.abilities.Mode;
import mage.abilities.costs.mana.ManaCostsImpl;
import mage.abilities.effects.AsThoughEffectImpl;
import mage.abilities.effects.OneShotEffect;
import mage.cards.Card;
import mage.cards.Cards;
import mage.cards.CardsImpl;
import mage.constants.AsThoughEffectType;
import mage.constants.Duration;
import mage.constants.Outcome;
import mage.constants.Zone;
import mage.game.Game;
import mage.game.events.GameEvent;
import mage.game.permanent.Permanent;
import mage.game.stack.Spell;
import mage.players.Player;
import mage.target.targetpointer.FixedTarget;
import mage.util.CardUtil;

import java.util.*;

/**
 * 701.65a
 * Certain spells and abilities instruct a player to airbend one or more permanents and/or spells.
 * To do so, that player exiles those objects. For each card exiled this way, for as long as it
 * remains exiled, its owner may cast it by paying {2} rather than paying its mana cost.
 * <p>
 * 701.65b
 * An ability that triggers whenever a player airbends triggers when that player exiles one or
 * more objects as a result of an instruction to airbend.
 *
 * @author TheElk801, JayDi85
 */
public class AirbendTargetEffect extends OneShotEffect {

    public AirbendTargetEffect() {
        super(Outcome.Benefit);
    }

    private AirbendTargetEffect(final AirbendTargetEffect effect) {
        super(effect);
    }

    @Override
    public AirbendTargetEffect copy() {
        return new AirbendTargetEffect(this);
    }

    @Override
    public boolean apply(Game game, Ability source) {
        Player player = game.getPlayer(source.getControllerId());
        if (player == null) {
            return false;
        }

        // track exiling permanents and spells
        Set<Card> cardsToExile = new LinkedHashSet<>();
        List<Permanent> permanents = new ArrayList<>();
        Cards cardsFromExile = new CardsImpl();

        for (UUID targetId : this.getTargetPointer().getTargets(game, source)) {
            Permanent permanent = game.getPermanent(targetId);
            if (permanent != null) {
                cardsToExile.add(permanent);
                permanents.add(permanent);
                continue;
            }
            Spell spell = game.getSpell(targetId);
            if (spell != null) {
                cardsToExile.add(spell);
                if (!spell.isCopy()) {
                    cardsFromExile.add(spell.getMainCard());
                }
            }
        }

        if (cardsToExile.isEmpty()) {
            return false;
        }

        if (!player.moveCards(cardsToExile, Zone.EXILED, source, game)) {
            return false;
        }

        game.processAction();

        // found really exiled cards (spells already in cardsFromExile)
        cardsFromExile.addAllCards(CardUtil.getAllCardsFromPermanentsLeftBattlefield(permanents, game));
        cardsFromExile.retainZone(Zone.EXILED, game);

        Set<Card> exiledCards = cardsFromExile.getCards(game);
        if (!exiledCards.isEmpty()) {
            // split airbending cost from other card costs and effects
            Ability castEffectSource = source.copy();
            castEffectSource.setIdentifier(MageIdentifier.AirbendingAlternateCast);
            for (Card card : exiledCards) {
                game.addEffect(new AirbendingCastEffect(card, game), castEffectSource);
            }
        }

        game.fireEvent(GameEvent.getEvent(
                GameEvent.EventType.AIRBENDED, source.getSourceId(),
                source, source.getControllerId()
        ));
        return true;
    }

    @Override
    public String getText(Mode mode) {
        if (staticText != null && !staticText.isEmpty()) {
            return staticText;
        }
        return "airbend " + getTargetPointer().describeTargets(mode.getTargets(), "");
    }
}

class AirbendingCastEffect extends AsThoughEffectImpl {

    AirbendingCastEffect(Card card, Game game) {
        super(AsThoughEffectType.CAST_FROM_NOT_OWN_HAND_ZONE, Duration.Custom, Outcome.AIDontUseIt);
        this.setTargetPointer(new FixedTarget(card, game));
    }

    private AirbendingCastEffect(final AirbendingCastEffect effect) {
        super(effect);
    }

    @Override
    public boolean apply(Game game, Ability source) {
        return true;
    }

    @Override
    public AirbendingCastEffect copy() {
        return new AirbendingCastEffect(this);
    }

    @Override
    public boolean applies(UUID objectId, Ability source, UUID affectedControllerId, Game game) {
        Card mainCard = game.getCard(getTargetPointer().getFirst(game, source));
        if (mainCard == null) {
            discard();
            return false;
        }

        Card cardToCast = game.getCard(objectId);
        if (cardToCast == null
                || cardToCast.getSpellAbility() == null
                || !mainCard.getId().equals(cardToCast.getMainCard().getId())
                || !mainCard.isOwnedBy(affectedControllerId)) {
            return false;
        }

        Player player = game.getPlayer(affectedControllerId);
        if (player == null) {
            return false;
        }

        player.setCastSourceIdWithAlternateCosts(
                cardToCast.getId(), new ManaCostsImpl<>("{2}"), cardToCast.getSpellAbility().getCosts(),
                MageIdentifier.AirbendingAlternateCast
        );
        return true;
    }
}
