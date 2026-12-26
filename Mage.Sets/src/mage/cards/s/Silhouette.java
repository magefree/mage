package mage.cards.s;

import mage.MageObjectReference;
import mage.abilities.Ability;
import mage.abilities.Mode;
import mage.abilities.effects.OneShotEffect;
import mage.abilities.effects.PreventionEffectImpl;
import mage.cards.CardImpl;
import mage.cards.CardSetInfo;
import mage.constants.CardType;
import mage.constants.Duration;
import mage.constants.Outcome;
import mage.game.Game;
import mage.game.events.DamageEvent;
import mage.game.events.GameEvent;
import mage.game.permanent.Permanent;
import mage.game.stack.Spell;
import mage.game.stack.StackObject;
import mage.target.Target;
import mage.target.common.TargetCreaturePermanent;

import java.util.Objects;
import java.util.UUID;
import java.util.stream.Collectors;

public final class Silhouette extends CardImpl {

    public Silhouette(UUID ownerId, CardSetInfo setInfo) {
        super(ownerId, setInfo, new CardType[]{CardType.INSTANT}, "{1}{U}");

        // Choose target creature. If a spell or ability that targets that creature would cause a source to deal damage to that creature this turn, prevent that damage.
        this.getSpellAbility().addEffect(new SilhouetteEffect());
        this.getSpellAbility().addTarget(new TargetCreaturePermanent());
    }

    private Silhouette(final Silhouette card) {
        super(card);
    }

    @Override
    public Silhouette copy() {
        return new Silhouette(this);
    }
}

class SilhouetteEffect extends OneShotEffect {

    SilhouetteEffect() {
        super(Outcome.PreventDamage);
        staticText = "Choose target creature. If a spell or ability that targets that creature would cause a source to deal damage to that creature this turn, prevent that damage";
    }

    private SilhouetteEffect(final SilhouetteEffect effect) {
        super(effect);
    }

    @Override
    public SilhouetteEffect copy() {
        return new SilhouetteEffect(this);
    }

    @Override
    public boolean apply(Game game, Ability source) {
        Permanent chosen = game.getPermanent(getTargetPointer().getFirst(game, source));
        if (chosen == null) {
            return false;
        }
        game.addEffect(new SilhouettePreventionEffect(new MageObjectReference(chosen, game)), source);
        return true;
    }
}

class SilhouettePreventionEffect extends PreventionEffectImpl {

    private final MageObjectReference mor;

    SilhouettePreventionEffect(MageObjectReference mor) {
        super(Duration.EndOfTurn, Integer.MAX_VALUE, false, false);
        this.mor = mor;
    }

    private SilhouettePreventionEffect(final SilhouettePreventionEffect effect) {
        super(effect);
        this.mor = effect.mor;
    }

    @Override
    public SilhouettePreventionEffect copy() {
        return new SilhouettePreventionEffect(this);
    }

    @Override
    public boolean checksEventType(GameEvent event, Game game) {
        return event.getType() == GameEvent.EventType.DAMAGE_PERMANENT;
    }

    @Override
    public boolean applies(GameEvent event, Ability source, Game game) {
        if (!super.applies(event, source, game)) {
            return false;
        }
        DamageEvent dEvent = (DamageEvent) event;
        if (dEvent.isCombatDamage()) {
            return false;
        }
        Permanent target = game.getPermanent(event.getTargetId());
        if (target == null || !mor.refersTo(target, game)) {
            return false;
        }
        // the resolving spell or ability is on top of the stack
        // check all spell abilities - fused halves and spliced cards
        StackObject top = game.getStack().getFirstOrNull();
        if (top == null) {
            return false;
        }
        if (top instanceof Spell) {
            for (Ability ab : ((Spell) top).getSpellAbilities()) {
                if (targetsPermanent(ab, target.getId())) {
                    return true;
                }
            }
            return false;
        }
        return targetsPermanent(top.getStackAbility(), target.getId());
    }

    private static boolean targetsPermanent(Ability ability, UUID permanentId) {
        if (ability == null || permanentId == null) {
            return false;
        }
        for (Mode mode : ability.getModes().getSelectedModes().stream()
                .map(id -> ability.getModes().get(id))
                .filter(Objects::nonNull)
                .collect(Collectors.toList())) {
            for (Target t : mode.getTargets()) {
                if (t.getTargets().contains(permanentId)) {
                    return true;
                }
            }
        }
        for (Target t : ability.getTargets()) {
            if (t.getTargets().contains(permanentId)) {
                return true;
            }
        }
        return false;
    }
}
