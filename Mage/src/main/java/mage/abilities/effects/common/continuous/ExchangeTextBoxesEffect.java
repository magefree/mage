package mage.abilities.effects.common.continuous;

import mage.MageObject;
import mage.MageObjectReference;
import mage.abilities.Ability;
import mage.abilities.PlayLandAbility;
import mage.abilities.SpellAbility;
import mage.abilities.StaticAbility;
import mage.abilities.costs.mana.ManaCostsImpl;
import mage.abilities.effects.ContinuousEffect;
import mage.abilities.effects.ContinuousEffectImpl;
import mage.abilities.effects.ContinuousEffects;
import mage.abilities.effects.Effect;
import mage.abilities.effects.common.CopyEffect;
import mage.abilities.effects.common.InfoEffect;
import mage.abilities.keyword.WardAbility;
import mage.abilities.mana.BlackManaAbility;
import mage.abilities.mana.BlueManaAbility;
import mage.abilities.mana.GreenManaAbility;
import mage.abilities.mana.RedManaAbility;
import mage.abilities.mana.WhiteManaAbility;
import mage.constants.Duration;
import mage.constants.Layer;
import mage.constants.Outcome;
import mage.constants.SpellAbilityType;
import mage.constants.SubLayer;
import mage.constants.SubType;
import mage.game.Game;
import mage.game.permanent.Permanent;
import mage.game.permanent.PermanentToken;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

/**
 * Exchange of the text boxes of two permanents (CR 612.5, 701.12h).
 * <p>
 * The rules text of each permanent becomes the previous rules text of the other: the text is captured once, when the
 * exchange happens, and keeps applying (layer 3) to each object for as long as that object exists, even if the other
 * one has left the battlefield. No duration: a new object (zone change, commander recast) is not affected.
 * <p>
 * Previous rules text = the abilities a permanent has after layers 1 and 2 and after the earlier layer 3 effects
 * (copy effects, face-down status, earlier exchanges, other text-changing effects such as Volrath's Shapeshifter).
 * The effect captures it the first time it is applied in layer 3: being the newest effect of the layer, every older
 * layer 3 effect has already been applied. Abilities granted by other effects (layer 6) are not text (CR 612.3) and
 * are applied after this effect as usual. Not text: the card's own cast ability, the play land ability, the intrinsic
 * mana abilities of basic land types (CR 305.6) and the abilities of a face-down permanent (it has no text, CR 708.2).
 */
public class ExchangeTextBoxesEffect extends ContinuousEffectImpl {

    private final MageObjectReference firstRef;
    private List<Ability> firstText; // text the first permanent gets (was the second's), null until captured
    private final MageObjectReference secondRef;
    private List<Ability> secondText; // text the second permanent gets (was the first's), null until captured
    // abilities this exchange put on each permanent in its last application, and among them the received statics that
    // replaced the text (their effect applied): identity of the abilities, recalculated at every application
    private Set<UUID> firstAdded = new HashSet<>();
    private Set<UUID> firstReplacing = new HashSet<>();
    private Set<UUID> secondAdded = new HashSet<>();
    private Set<UUID> secondReplacing = new HashSet<>();

    /**
     * @param first  permanent on the battlefield or entering it
     * @param second permanent on the battlefield or entering it
     */
    public ExchangeTextBoxesEffect(Permanent first, Permanent second, Game game) {
        super(Duration.Custom, Layer.TextChangingEffects_3, SubLayer.NA, Outcome.Neutral);
        this.firstRef = reference(first, game);
        this.secondRef = reference(second, game);
        staticText = "exchange the text boxes of two creatures";
    }

    protected ExchangeTextBoxesEffect(final ExchangeTextBoxesEffect effect) {
        super(effect);
        this.firstRef = effect.firstRef;
        this.secondRef = effect.secondRef;
        this.firstText = effect.firstText == null ? null : copyAll(effect.firstText);
        this.secondText = effect.secondText == null ? null : copyAll(effect.secondText);
        this.firstAdded = new HashSet<>(effect.firstAdded);
        this.firstReplacing = new HashSet<>(effect.firstReplacing);
        this.secondAdded = new HashSet<>(effect.secondAdded);
        this.secondReplacing = new HashSet<>(effect.secondReplacing);
    }

    @Override
    public ExchangeTextBoxesEffect copy() {
        return new ExchangeTextBoxesEffect(this);
    }

    /**
     * Apply the exchange right now, also to a permanent that is still entering the battlefield ("as ... enters"), so
     * that its triggered and replacement abilities are the exchanged ones when it enters (CR 614.12, 603.6a). Same
     * approach as CopyEffect.init for "enters as a copy". The texts should be captured first in layer 3, see
     * {@link #takeTextFrom(ExchangeTextBoxesEffect)}; otherwise they are taken from the permanents as they are now.
     */
    public void applyNow(Ability source, Game game) {
        if (!isCaptured()) {
            capture(game);
        }
        applyTo(firstRef, firstText, true, source, game, firstAdded, firstReplacing);
        applyTo(secondRef, secondText, true, source, game, secondAdded, secondReplacing);
    }

    /**
     * Takes the texts already captured by the same exchange in another game (a simulation of the game where both
     * permanents are on the battlefield)
     */
    public void takeTextFrom(ExchangeTextBoxesEffect captured) {
        if (captured != null && captured.isCaptured()) {
            this.firstText = copyAll(captured.firstText);
            this.secondText = copyAll(captured.secondText);
        }
    }

    /**
     * The exchange between these two permanents added to the game state (the state keeps a copy of the effect)
     */
    public static ExchangeTextBoxesEffect findAdded(Permanent first, Permanent second, Game game) {
        MageObjectReference firstRef = reference(first, game);
        MageObjectReference secondRef = reference(second, game);
        ExchangeTextBoxesEffect found = null;
        for (ContinuousEffect effect : game.getState().getContinuousEffects().getLayeredEffects(game)) {
            if (effect instanceof ExchangeTextBoxesEffect && !effect.isDiscarded()
                    && firstRef.equals(((ExchangeTextBoxesEffect) effect).firstRef)
                    && secondRef.equals(((ExchangeTextBoxesEffect) effect).secondRef)) {
                found = (ExchangeTextBoxesEffect) effect; // sorted by timestamp: the latest
            }
        }
        return found;
    }

    @Override
    public boolean apply(Game game, Ability source) {
        if (!isCaptured()) {
            capture(game);
        }
        boolean first = applyTo(firstRef, firstText, false, source, game, firstAdded, firstReplacing);
        boolean second = applyTo(secondRef, secondText, false, source, game, secondAdded, secondReplacing);
        if (!first && !second && !isEntering(game)) {
            discard();
        }
        return true;
    }

    @Override
    public boolean isInactive(Ability source, Game game) {
        return !isEntering(game) && firstRef.getPermanent(game) == null && secondRef.getPermanent(game) == null;
    }

    private boolean isCaptured() {
        return firstText != null && secondText != null;
    }

    /**
     * Captures the current rules text of both permanents before changing either (CR 701.12h)
     */
    private void capture(Game game) {
        List<Ability> ofFirst = currentRulesText(firstRef, game);
        List<Ability> ofSecond = currentRulesText(secondRef, game);
        firstText = ofSecond;
        secondText = ofFirst;
    }

    private List<Ability> currentRulesText(MageObjectReference ref, Game game) {
        Permanent permanent = ref.getPermanent(game);
        if (permanent == null) {
            Permanent entering = game.getPermanentEntering(ref.getSourceId());
            if (entering == null || enteringZcc(entering, game) != ref.getZoneChangeCounter()) {
                return new ArrayList<>(); // already gone: nothing to give
            }
            permanent = entering; // not yet on the battlefield: its card (or "enters as a copy") abilities
        }
        if (permanent.isFaceDown(game)) {
            // an earlier exchange gave it a text (layer 3 applies after face-down 1b)
            List<Ability> earlier = earlierExchangeText(permanent, game);
            if (earlier != null) {
                return copyAll(earlier);
            }
            // copiable values of a face-down permanent: no text (CR 708.2), but ward {2} if cast with disguise or
            // cloaked (CR 702.168b, 701.58a)
            List<Ability> text = new ArrayList<>();
            if (hasFaceDownWard(permanent)) {
                text.add(new WardAbility(new ManaCostsImpl<>("{2}")));
            }
            return text;
        }
        // received statics that replaced the text aren't part of it (they made it); recognized by identity
        Set<UUID> received = new HashSet<>();
        Set<UUID> receivedReplacing = new HashSet<>();
        collectReceived(permanent, game, received, receivedReplacing);
        Set<UUID> selfTextChanging = replacedSelfTextChangingAbilities(permanent, received, game);
        List<Ability> text = new ArrayList<>();
        for (Ability ability : permanent.getAbilities()) {
            if (isRulesText(ability, permanent, game) && !selfTextChanging.contains(ability.getId())
                    && !receivedReplacing.contains(ability.getId())) {
                text.add(ability.copy());
            }
        }
        return text;
    }

    /**
     * Abilities put on the permanent by the other exchanges in their last application, and the received statics among
     * them whose text-changing effect applied
     */
    private void collectReceived(Permanent permanent, Game game, Set<UUID> received, Set<UUID> receivedReplacing) {
        for (ContinuousEffect effect : game.getState().getContinuousEffects().getLayeredEffects(game)) {
            if (effect instanceof ExchangeTextBoxesEffect && effect != this && !effect.getId().equals(getId())) {
                ExchangeTextBoxesEffect exchange = (ExchangeTextBoxesEffect) effect;
                if (refersTo(exchange.firstRef, permanent, game)) {
                    received.addAll(exchange.firstAdded);
                    receivedReplacing.addAll(exchange.firstReplacing);
                }
                if (refersTo(exchange.secondRef, permanent, game)) {
                    received.addAll(exchange.secondAdded);
                    receivedReplacing.addAll(exchange.secondReplacing);
                }
            }
        }
    }

    /**
     * Text given to a permanent by another exchange still in effect (the latest), null if none
     */
    private List<Ability> earlierExchangeText(Permanent permanent, Game game) {
        List<Ability> found = null;
        for (ContinuousEffect effect : game.getState().getContinuousEffects().getLayeredEffects(game)) {
            if (effect instanceof ExchangeTextBoxesEffect && effect != this && !effect.isDiscarded()
                    && !effect.getId().equals(getId())) {
                ExchangeTextBoxesEffect exchange = (ExchangeTextBoxesEffect) effect;
                if (!exchange.isCaptured()) {
                    continue;
                }
                if (refersTo(exchange.firstRef, permanent, game)) {
                    found = exchange.firstText;
                } else if (refersTo(exchange.secondRef, permanent, game)) {
                    found = exchange.secondText;
                }
            }
        }
        return found;
    }

    /**
     * Static abilities of the permanent itself that replace its own text in layer 3 and are applying now (Volrath's
     * Shapeshifter: "has the full text of that card and has the text '{2}: Discard a card'"). While their effect
     * applies they aren't part of the text box. XMage keeps them on the permanent, so they are left out here. Only
     * for the permanent's own statics (copiable values): the received ones are recognized by identity, see
     * {@link #collectReceived}. XMage doesn't tell whether its own effect applied: it is applying when the permanent
     * no longer has the name of its copiable values (with the same name, the full text it took has the same static).
     */
    private static Set<UUID> replacedSelfTextChangingAbilities(Permanent permanent, Set<UUID> received, Game game) {
        Set<UUID> result = new HashSet<>();
        ContinuousEffects effects = game.getState().getContinuousEffects();
        for (ContinuousEffect effect : effects.getLayeredEffects(game)) {
            if (effect instanceof ExchangeTextBoxesEffect || !effect.hasLayer(Layer.TextChangingEffects_3)) {
                continue;
            }
            for (Ability ability : effects.getLayeredEffectAbilities(effect)) {
                if (ability instanceof StaticAbility && permanent.getId().equals(ability.getSourceId())
                        && !received.contains(ability.getId())) {
                    result.add(ability.getId());
                }
            }
        }
        if (result.isEmpty() || permanent.getName().equals(copiableName(permanent, game))) {
            return Collections.emptySet();
        }
        return result;
    }

    /**
     * Name of the copiable values (card or token, or the object it copies), same steps as GameImpl.copyPermanent
     */
    private static String copiableName(Permanent permanent, Game game) {
        for (ContinuousEffect effect : game.getState().getContinuousEffects().getLayeredEffects(game)) {
            if (effect instanceof CopyEffect && !effect.isDiscarded()
                    && permanent.getId().equals(((CopyEffect) effect).getSourceId())) {
                return ((CopyEffect) effect).getTarget().getName();
            }
        }
        Permanent from = permanent;
        if (from.isCopy() && from.getCopyFrom() instanceof Permanent) {
            from = (Permanent) from.getCopyFrom();
        }
        Permanent blueprint = from.copy();
        blueprint.resetLockedStatus();
        blueprint.reset(game);
        return blueprint.getName();
    }

    private static boolean isRulesText(Ability ability, MageObject object, Game game) {
        if (ability instanceof SpellAbility
                && ((SpellAbility) ability).getSpellAbilityType() != SpellAbilityType.BASE_ALTERNATE) {
            return false; // the card's own cast ability (Dash, Escape, Morph... are keywords, so text)
        }
        if (ability instanceof PlayLandAbility) {
            return false;
        }
        if (object instanceof Permanent && ((Permanent) object).isFaceDown(game) && ability.getWorksFaceDown()) {
            return false; // turning face up isn't text (CR 702.37e, 708)
        }
        SubType intrinsic = intrinsicLandType(ability);
        return intrinsic == null || !object.hasSubtype(intrinsic, game);
    }

    private static SubType intrinsicLandType(Ability ability) {
        if (ability instanceof WhiteManaAbility) {
            return SubType.PLAINS;
        }
        if (ability instanceof BlueManaAbility) {
            return SubType.ISLAND;
        }
        if (ability instanceof BlackManaAbility) {
            return SubType.SWAMP;
        }
        if (ability instanceof RedManaAbility) {
            return SubType.MOUNTAIN;
        }
        if (ability instanceof GreenManaAbility) {
            return SubType.FOREST;
        }
        return null;
    }

    private boolean applyTo(MageObjectReference ref, List<Ability> text, boolean alsoEntering, Ability source, Game game,
                            Set<UUID> addedIds, Set<UUID> replacingIds) {
        Permanent permanent = ref.getPermanent(game);
        if (permanent == null && alsoEntering) {
            Permanent entering = game.getPermanentEntering(ref.getSourceId());
            if (entering != null && enteringZcc(entering, game) == ref.getZoneChangeCounter()) {
                permanent = entering;
            }
        }
        if (permanent == null) {
            return false;
        }
        addedIds.clear();
        replacingIds.clear();
        Permanent target = permanent;
        target.getAbilities().removeIf(ability -> isRulesText(ability, target, game) || isFaceDownWard(ability, target, game));
        List<Ability> added = new ArrayList<>();
        for (Ability ability : text) {
            Ability addedAbility = target.addAbility(ability, source.getSourceId(), game, true);
            if (addedAbility != null) {
                added.add(addedAbility);
                addedIds.add(addedAbility.getId());
            }
        }
        if (target == ref.getPermanent(game) && isLatestExchangeFor(target, game)) {
            replacingIds.addAll(applyReceivedTextChangingEffects(added, game));
        }
        return true;
    }

    /**
     * Only the final text counts for the received text-changing abilities: a later exchange of the same permanent takes
     * them away again in layer 3, so their effect doesn't exist (CR 613.8a-b). A later exchange that hasn't captured
     * its texts yet is the one happening now: it must read the effective text, with those effects applied (701.12h)
     */
    private boolean isLatestExchangeFor(Permanent permanent, Game game) {
        for (ContinuousEffect effect : game.getState().getContinuousEffects().getLayeredEffects(game)) {
            if (effect instanceof ExchangeTextBoxesEffect && effect != this && !effect.getId().equals(getId())
                    && !effect.isDiscarded() && effect.getOrder() > getOrder()) {
                ExchangeTextBoxesEffect later = (ExchangeTextBoxesEffect) effect;
                if (later.isCaptured() && (refersTo(later.firstRef, permanent, game) || refersTo(later.secondRef, permanent, game))) {
                    return false;
                }
            }
        }
        return true;
    }

    /**
     * A received static ability that changes text (Volrath's Shapeshifter) exists only because of the exchange, so it
     * depends on it and applies right after it in layer 3 (CR 613.8a-b). XMage collects the effects of a layer before
     * applying it, so it would never apply: it is applied here.
     */
    private static Set<UUID> applyReceivedTextChangingEffects(List<Ability> added, Game game) {
        Set<UUID> applied = new HashSet<>();
        for (Ability ability : added) {
            if (!(ability instanceof StaticAbility)) {
                continue;
            }
            for (Effect effect : ability.getEffects()) {
                if (effect instanceof ContinuousEffect
                        && !(effect instanceof ExchangeTextBoxesEffect)
                        && ((ContinuousEffect) effect).hasLayer(Layer.TextChangingEffects_3)) {
                    if (((ContinuousEffect) effect).apply(Layer.TextChangingEffects_3, SubLayer.NA, ability, game)) {
                        applied.add(ability.getId()); // it replaced the text (Volrath: the top card is a creature)
                    }
                }
            }
        }
        return applied;
    }

    private static boolean hasFaceDownWard(Permanent permanent) {
        return permanent.isDisguised() || permanent.isCloaked();
    }

    /**
     * Ward {2} of a face-down permanent cast with disguise or cloaked (and its reminder) is its text: it goes to the
     * other permanent like the rest of the text
     */
    private static boolean isFaceDownWard(Ability ability, Permanent permanent, Game game) {
        if (!permanent.isFaceDown(game) || !hasFaceDownWard(permanent)) {
            return false;
        }
        if (ability instanceof WardAbility && ability.getWorksFaceDown()) {
            return true;
        }
        return ability instanceof StaticAbility
                && ability.getEffects().stream().anyMatch(InfoEffect.class::isInstance)
                && ability.getRule().toLowerCase(Locale.ENGLISH).contains("ward {2}");
    }

    private boolean isEntering(Game game) {
        return game.getPermanentEntering(firstRef.getSourceId()) != null
                || game.getPermanentEntering(secondRef.getSourceId()) != null;
    }

    private static boolean refersTo(MageObjectReference ref, Permanent permanent, Game game) {
        return ref.getSourceId().equals(permanent.getId())
                && ref.getZoneChangeCounter() == permanent.getZoneChangeCounter(game);
    }

    private static MageObjectReference reference(Permanent permanent, Game game) {
        if (game.getPermanentEntering(permanent.getId()) == permanent) {
            // the zone change counter grows when the permanent is put onto the battlefield (as in CopyEffect.init)
            return new MageObjectReference(permanent.getId(), enteringZcc(permanent, game), game);
        }
        return new MageObjectReference(permanent, game);
    }

    private static int enteringZcc(Permanent entering, Game game) {
        return game.getState().getZoneChangeCounter(entering.getId()) + (entering instanceof PermanentToken ? 0 : 1);
    }

    private static List<Ability> copyAll(List<Ability> abilities) {
        if (abilities == null) {
            return Collections.emptyList();
        }
        List<Ability> copies = new ArrayList<>();
        for (Ability ability : abilities) {
            copies.add(ability.copy());
        }
        return copies;
    }
}
