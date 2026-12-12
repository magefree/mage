package mage.abilities.effects.common.replacement;

import mage.abilities.Ability;
import mage.abilities.effects.ReplacementEffectImpl;
import mage.constants.Duration;
import mage.constants.Outcome;
import mage.constants.Zone;
import mage.game.Game;
import mage.game.events.GameEvent;
import mage.game.events.ZoneChangeEvent;
import mage.util.CardUtil;

import java.util.Objects;
import java.util.UUID;

/**
 * @author xenohedron, JayDi85
 */
public class ThatSpellGraveyardExileReplacementEffect extends ReplacementEffectImpl {

    public static final String RULE_A = "If that spell would be put into a graveyard, exile it instead.";
    public static final String RULE_YOUR = "If that spell would be put into your graveyard, exile it instead.";

    /**
     * If that spell would be put into a graveyard, exile it instead.
     * Must set target pointer to fixed target pointing to the spell on the stack
     * (use {@code new FixedTarget(card, game)} after casting, or
     * {@code new FixedTarget(new MageObjectReference(card, game, 1))} before casting).
     */
    public ThatSpellGraveyardExileReplacementEffect(boolean yourGraveyard) {
        super(Duration.EndOfTurn, Outcome.Exile);
        staticText = yourGraveyard ? RULE_YOUR : RULE_A;
    }

    protected ThatSpellGraveyardExileReplacementEffect(final ThatSpellGraveyardExileReplacementEffect effect) {
        super(effect);
    }

    @Override
    public ThatSpellGraveyardExileReplacementEffect copy() {
        return new ThatSpellGraveyardExileReplacementEffect(this);
    }

    @Override
    public boolean replaceEvent(GameEvent event, Ability source, Game game) {
        ((ZoneChangeEvent) event).setToZone(Zone.EXILED);
        return false;
    }

    @Override
    public boolean checksEventType(GameEvent event, Game game) {
        return event.getType() == GameEvent.EventType.ZONE_CHANGE;
    }

    @Override
    public boolean applies(GameEvent event, Ability source, Game game) {
        ZoneChangeEvent zEvent = (ZoneChangeEvent) event;
        if (zEvent.getFromZone() != Zone.STACK || zEvent.getToZone() != Zone.GRAVEYARD) {
            return false;
        }
        UUID targetId = getTargetPointer().getFirst(game, source);
        return targetId != null
                && Objects.equals(CardUtil.getMainCardId(game, zEvent.getTargetId()), CardUtil.getMainCardId(game, targetId));
    }
}
