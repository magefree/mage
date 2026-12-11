package mage.abilities.effects.common;

import mage.abilities.Ability;
import mage.abilities.Mode;
import mage.abilities.common.delayed.AtTheBeginOfNextEndStepDelayedTriggeredAbility;
import mage.abilities.effects.Effect;
import mage.abilities.effects.OneShotEffect;
import mage.cards.Card;
import mage.constants.Outcome;
import mage.counters.Counter;
import mage.game.Game;
import mage.game.permanent.Permanent;
import mage.players.Player;
import mage.target.targetpointer.FixedTargets;
import mage.util.CardUtil;

import java.util.LinkedHashSet;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * @author xenohedron
 */
public class ExileReturnBattlefieldNextEndStepTargetEffect extends OneShotEffect {

    private boolean yourControl;
    private boolean textThatCard;
    private boolean exiledOnly;
    private boolean tapped;
    private Counter counter;

    public ExileReturnBattlefieldNextEndStepTargetEffect() {
        super(Outcome.Neutral);
        this.yourControl = false;
        this.textThatCard = true;
        this.exiledOnly = false;
        this.tapped = false;
        this.counter = null;
    }

    protected ExileReturnBattlefieldNextEndStepTargetEffect(final ExileReturnBattlefieldNextEndStepTargetEffect effect) {
        super(effect);
        this.yourControl = effect.yourControl;
        this.textThatCard = effect.textThatCard;
        this.exiledOnly = effect.exiledOnly;
        this.tapped = effect.tapped;
        this.counter = effect.counter == null ? null : effect.counter.copy();
    }

    public ExileReturnBattlefieldNextEndStepTargetEffect underYourControl(boolean yourControl) {
        if (yourControl && this.counter != null) {
            throw new IllegalArgumentException("Wrong code usage: underYourControl with counter is not supported");
        }
        this.yourControl = yourControl;
        return this;
    }

    public ExileReturnBattlefieldNextEndStepTargetEffect withTextThatCard(boolean textThatCard) {
        this.textThatCard = textThatCard;
        return this;
    }

    public ExileReturnBattlefieldNextEndStepTargetEffect returnExiledOnly(boolean exiledOnly) {
        this.exiledOnly = exiledOnly;
        return this;
    }

    public ExileReturnBattlefieldNextEndStepTargetEffect withTapped(boolean tapped) {
        this.tapped = tapped;
        return this;
    }

    public ExileReturnBattlefieldNextEndStepTargetEffect withCounter(Counter counter) {
        if (this.yourControl && counter != null) {
            throw new IllegalArgumentException("Wrong code usage: underYourControl with counter is not supported");
        }
        this.counter = counter;
        return this;
    }

    @Override
    public boolean apply(Game game, Ability source) {
        Player controller = game.getPlayer(source.getControllerId());
        if (controller == null) {
            return false;
        }
        Set<Permanent> toExile = getTargetPointer().getTargets(game, source)
                .stream()
                .map(game::getPermanent)
                .filter(Objects::nonNull)
                .collect(Collectors.toCollection(LinkedHashSet::new));
        if (toExile.isEmpty()) {
            return false;
        }
        controller.moveCardsToExile(toExile, source, game, true, CardUtil.getExileZoneId(game, source), CardUtil.getSourceName(game, source));
        Effect effect;
        if (yourControl) {
            if (counter != null) {
                throw new IllegalArgumentException("Wrong code usage: underYourControl with counter is not supported");
            }
            effect = new ReturnToBattlefieldUnderYourControlTargetEffect(exiledOnly, tapped);
        } else if (counter != null) {
            effect = new ReturnToBattlefieldUnderOwnerControlWithCounterTargetEffect(counter.copy(), false, tapped, exiledOnly);
        } else {
            effect = new ReturnToBattlefieldUnderOwnerControlTargetEffect(tapped, exiledOnly);
        }
        effect.setTargetPointer(new FixedTargets(CardUtil.getAllCardsFromPermanentsLeftBattlefield(toExile, game), game));
        game.addDelayedTriggeredAbility(new AtTheBeginOfNextEndStepDelayedTriggeredAbility(effect), source);
        return true;
    }

    @Override
    public ExileReturnBattlefieldNextEndStepTargetEffect copy() {
        return new ExileReturnBattlefieldNextEndStepTargetEffect(this);
    }

    @Override
    public String getText(Mode mode) {
        if (staticText != null && !staticText.isEmpty()) {
            return staticText;
        }
        String text = "exile " + getTargetPointer().describeTargets(mode.getTargets(), "that creature") + ". Return ";
        boolean plural = getTargetPointer().isPlural(mode.getTargets());
        if (exiledOnly) {
            text += plural ? "the exiled cards" : "the exiled card";
        } else if (textThatCard) {
            text += plural ? "those cards" : "that card";
        } else {
            text += plural ? "them" : "it";
        }
        text += " to the battlefield";
        if (tapped) {
            text += " tapped";
        }
        if (yourControl) {
            text += " under your control";
        } else {
            text += " under " + (plural ? "their" : "its") + " owner's control";
        }
        if (counter != null) {
            text += " with " + counter.getDescription() + (plural ? " on them" : " on it");
        }
        return text + " at the beginning of the next end step";
    }

}
