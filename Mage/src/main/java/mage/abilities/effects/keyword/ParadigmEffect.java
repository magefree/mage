package mage.abilities.effects.keyword;

import mage.abilities.Ability;
import mage.abilities.DelayedTriggeredAbility;
import mage.abilities.effects.OneShotEffect;
import mage.abilities.hint.Hint;
import mage.cards.Card;
import mage.constants.Duration;
import mage.constants.Outcome;
import mage.constants.Zone;
import mage.game.Game;
import mage.game.events.GameEvent;
import mage.game.stack.Spell;
import mage.players.Player;
import mage.util.CardUtil;

import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * 702.192
 * Paradigm
 * <p>
 * 702.192a
 * Paradigm represents two spell abilities, one of which creates a delayed triggered ability.
 * Paradigm means "If this is the first time a spell you control with this spell's name has
 * resolved this game, at the beginning of each of your precombat main phases for the rest of the
 * game, create a copy of this object in exile. You may cast the copy without paying its mana
 * cost" and "Exile this spell." See rule 707.10.
 *
 * @author JayDi85
 */
public class ParadigmEffect extends OneShotEffect {

    private static final String RESOLVED_NAMES_KEY = "paradigmResolvedNames";
    private static final String RULE = "Paradigm <i>(Then exile this spell. After you first resolve a spell with "
            + "this name, you may cast a copy of it from exile without paying its mana cost "
            + "at the beginning of each of your first main phases.)</i>";

    public ParadigmEffect() {
        super(Outcome.Benefit);
        this.staticText = "<br>" + RULE;
    }

    private ParadigmEffect(final ParadigmEffect effect) {
        super(effect);
    }

    @Override
    public ParadigmEffect copy() {
        return new ParadigmEffect(this);
    }

    public static Hint getHint() {
        return ParadigmHint.instance;
    }

    public static Set<String> getResolvedSpellNames(Game game, UUID playerId) {
        if (game == null || playerId == null) {
            return Collections.emptySet();
        }
        Object value = game.getState().getValue(getResolvedNamesKey(playerId));
        if (value instanceof Set) {
            return Collections.unmodifiableSet((Set<String>) value);
        }
        return Collections.emptySet();
    }

    private static String getResolvedNamesKey(UUID playerId) {
        return RESOLVED_NAMES_KEY + "_" + playerId;
    }

    private static boolean recordFirstResolve(Game game, UUID playerId, String spellName) {
        String key = getResolvedNamesKey(playerId);
        Object value = game.getState().getValue(key);
        Set<String> resolvedNames;
        if (value instanceof LinkedHashSet) {
            resolvedNames = (LinkedHashSet<String>) value;
        } else {
            resolvedNames = new LinkedHashSet<>();
            game.getState().setValue(key, resolvedNames);
        }
        return resolvedNames.add(spellName);
    }

    @Override
    public boolean apply(Game game, Ability source) {
        Player controller = game.getPlayer(source.getControllerId());
        Spell spell = game.getStack().getSpell(source.getId());
        if (controller == null || spell == null) {
            return false;
        }

        // first spell ability (CR 702.192a) - register the delayed trigger on the first resolution
        if (recordFirstResolve(game, controller.getId(), spell.getName())) {
            Card cardBlueprint = spell.getMainCard().copy();
            game.addDelayedTriggeredAbility(new ParadigmDelayedTriggeredAbility(cardBlueprint), source);
        }

        // second spell ability - exile this spell
        controller.moveCards(spell, Zone.EXILED, source, game);
        return true;
    }
}

class ParadigmDelayedTriggeredAbility extends DelayedTriggeredAbility {

    private final String cardName;

    ParadigmDelayedTriggeredAbility(Card cardBlueprint) {
        super(new ParadigmCastCopyEffect(cardBlueprint), Duration.EndOfGame, false, false);
        this.cardName = cardBlueprint.getName();
        this.addHint(ParadigmEffect.getHint());
    }

    private ParadigmDelayedTriggeredAbility(final ParadigmDelayedTriggeredAbility ability) {
        super(ability);
        this.cardName = ability.cardName;
    }

    @Override
    public ParadigmDelayedTriggeredAbility copy() {
        return new ParadigmDelayedTriggeredAbility(this);
    }

    @Override
    public boolean checkEventType(GameEvent event, Game game) {
        return event.getType() == GameEvent.EventType.PRECOMBAT_MAIN_PHASE_PRE;
    }

    @Override
    public boolean checkTrigger(GameEvent event, Game game) {
        return game.isActivePlayer(getControllerId());
    }

    @Override
    public String getRule() {
        return "Paradigm - At the beginning of your first main phase, create a copy of " + cardName
                + " in exile. You may cast the copy without paying its mana cost.";
    }
}

class ParadigmCastCopyEffect extends OneShotEffect {

    private final Card cardBlueprint;

    ParadigmCastCopyEffect(Card cardBlueprint) {
        super(Outcome.PlayForFree);
        this.cardBlueprint = cardBlueprint;
    }

    private ParadigmCastCopyEffect(final ParadigmCastCopyEffect effect) {
        super(effect);
        this.cardBlueprint = effect.cardBlueprint.copy();
    }

    @Override
    public ParadigmCastCopyEffect copy() {
        return new ParadigmCastCopyEffect(this);
    }

    @Override
    public boolean apply(Game game, Ability source) {
        Player controller = game.getPlayer(source.getControllerId());
        if (controller == null) {
            return false;
        }

        // create the copy directly in exile (CR 702.192a), independent of where the original card moved
        // if declined or uncastable, SBA (CR 704.5e) removes the copy from exile after this ability resolves
        Card copiedCard = game.copyCard(cardBlueprint, source, controller.getId(), Zone.EXILED);
        CardUtil.castSpellWithAttributesForFree(controller, source, game, copiedCard);
        return true;
    }
}

enum ParadigmHint implements Hint {
    instance;

    @Override
    public String getText(Game game, Ability ability) {
        Set<String> names = ParadigmEffect.getResolvedSpellNames(game, ability.getControllerId());
        return "Active paradigms: " + names.size()
                + (names.isEmpty() ? "" : " (" + names.stream().sorted().collect(Collectors.joining(", ")) + ')');
    }

    @Override
    public ParadigmHint copy() {
        return this;
    }
}
