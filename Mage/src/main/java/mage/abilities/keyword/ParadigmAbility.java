package mage.abilities.keyword;

import mage.MageObjectReference;
import mage.abilities.Ability;
import mage.abilities.DelayedTriggeredAbility;
import mage.abilities.common.SimpleStaticAbility;
import mage.abilities.effects.OneShotEffect;
import mage.abilities.effects.ReplacementEffectImpl;
import mage.cards.Card;
import mage.constants.Duration;
import mage.constants.Outcome;
import mage.constants.Zone;
import mage.game.Game;
import mage.game.events.GameEvent;
import mage.game.events.ZoneChangeEvent;
import mage.game.stack.Spell;
import mage.players.Player;
import mage.util.CardUtil;

/**
 * Paradigm (Secrets of Strixhaven)
 * "Then exile this spell. After you first resolve a spell with this name,
 * you may cast a copy of it from exile without paying its mana cost
 * at the beginning of each of your first main phases."
 *
 * @author TheElk801
 */
public class ParadigmAbility extends SimpleStaticAbility {

    public ParadigmAbility() {
        super(Zone.STACK, new ParadigmReplacementEffect());
    }

    protected ParadigmAbility(final ParadigmAbility ability) {
        super(ability);
    }

    @Override
    public ParadigmAbility copy() {
        return new ParadigmAbility(this);
    }

    @Override
    public String getRule() {
        return "Paradigm <i>(Then exile this spell. After you first resolve a spell with this name, " +
                "you may cast a copy of it from exile without paying its mana cost " +
                "at the beginning of each of your first main phases.)</i>";
    }
}

class ParadigmReplacementEffect extends ReplacementEffectImpl {

    ParadigmReplacementEffect() {
        super(Duration.WhileOnStack, Outcome.Benefit);
    }

    private ParadigmReplacementEffect(final ParadigmReplacementEffect effect) {
        super(effect);
    }

    @Override
    public boolean checksEventType(GameEvent event, Game game) {
        return event.getType() == GameEvent.EventType.ZONE_CHANGE;
    }

    @Override
    public boolean applies(GameEvent event, Ability source, Game game) {
        ZoneChangeEvent zce = (ZoneChangeEvent) event;
        if (zce.getFromZone() != Zone.STACK
                || zce.getToZone() != Zone.GRAVEYARD
                || event.getSourceId() == null
                || !event.getSourceId().equals(source.getSourceId())) {
            return false;
        }
        Spell spell = game.getStack().getSpell(event.getTargetId());
        return spell != null && !spell.isCopy();
    }

    @Override
    public boolean replaceEvent(GameEvent event, Ability source, Game game) {
        Spell sourceSpell = game.getStack().getSpell(source.getSourceId());
        if (sourceSpell == null || sourceSpell.isCopy()) {
            return false;
        }
        Card sourceCard = game.getCard(source.getSourceId());
        if (sourceCard == null) {
            return false;
        }
        Player controller = game.getPlayer(sourceSpell.getControllerId());
        if (controller == null) {
            return false;
        }
        String key = "paradigm:" + controller.getId() + ":" + sourceCard.getName();
        boolean firstTime = !Boolean.TRUE.equals(game.getState().getValue(key));
        controller.moveCardsToExile(sourceCard, source, game, true, null, "Paradigm");
        if (firstTime) {
            game.getState().setValue(key, Boolean.TRUE);
            game.addDelayedTriggeredAbility(new ParadigmCastCopyDelayedTrigger(sourceCard, game), source);
        }
        return true;
    }

    @Override
    public ParadigmReplacementEffect copy() {
        return new ParadigmReplacementEffect(this);
    }
}

class ParadigmCastCopyDelayedTrigger extends DelayedTriggeredAbility {

    private final MageObjectReference exiledCardRef;
    private final String cardName;

    ParadigmCastCopyDelayedTrigger(Card card, Game game) {
        super(new ParadigmCastCopyEffect(card, game), Duration.EndOfGame, false, true);
        this.exiledCardRef = new MageObjectReference(card, game);
        this.cardName = card.getName();
    }

    private ParadigmCastCopyDelayedTrigger(final ParadigmCastCopyDelayedTrigger ability) {
        super(ability);
        this.exiledCardRef = ability.exiledCardRef;
        this.cardName = ability.cardName;
    }

    @Override
    public ParadigmCastCopyDelayedTrigger copy() {
        return new ParadigmCastCopyDelayedTrigger(this);
    }

    @Override
    public boolean checkEventType(GameEvent event, Game game) {
        return event.getType() == GameEvent.EventType.PRECOMBAT_MAIN_PHASE_PRE;
    }

    @Override
    public boolean checkTrigger(GameEvent event, Game game) {
        return game.isActivePlayer(getControllerId())
                && exiledCardRef.getCard(game) != null
                && game.getState().getZone(exiledCardRef.getSourceId()) == Zone.EXILED;
    }

    @Override
    public String getRule() {
        return "Paradigm - At the beginning of your first main phase, you may cast a copy of "
                + cardName + " from exile without paying its mana cost.";
    }
}

class ParadigmCastCopyEffect extends OneShotEffect {

    private final MageObjectReference exiledCardRef;

    ParadigmCastCopyEffect(Card card, Game game) {
        super(Outcome.PlayForFree);
        this.exiledCardRef = new MageObjectReference(card, game);
    }

    private ParadigmCastCopyEffect(final ParadigmCastCopyEffect effect) {
        super(effect);
        this.exiledCardRef = effect.exiledCardRef;
    }

    @Override
    public boolean apply(Game game, Ability source) {
        Player controller = game.getPlayer(source.getControllerId());
        Card exiledCard = exiledCardRef.getCard(game);
        if (controller == null
                || exiledCard == null
                || game.getState().getZone(exiledCard.getId()) != Zone.EXILED) {
            return false;
        }
        Card copiedCard = game.copyCard(exiledCard, source, controller.getId());
        return CardUtil.castSingle(controller, source, game, copiedCard, true);
    }

    @Override
    public ParadigmCastCopyEffect copy() {
        return new ParadigmCastCopyEffect(this);
    }
}
