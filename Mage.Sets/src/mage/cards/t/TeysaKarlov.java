package mage.cards.t;

import mage.MageInt;
import mage.abilities.Ability;
import mage.abilities.common.SimpleStaticAbility;
import mage.abilities.effects.ReplacementEffectImpl;
import mage.abilities.effects.common.continuous.GainAbilityControlledEffect;
import mage.abilities.keyword.LifelinkAbility;
import mage.abilities.keyword.VigilanceAbility;
import mage.cards.CardImpl;
import mage.cards.CardSetInfo;
import mage.constants.*;
import mage.filter.StaticFilters;
import mage.game.Game;
import mage.game.events.GameEvent;
import mage.game.events.NumberOfTriggersEvent;

import java.util.UUID;

/**
 * @author TheElk801
 */
public final class TeysaKarlov extends CardImpl {

    public TeysaKarlov(UUID ownerId, CardSetInfo setInfo) {
        super(ownerId, setInfo, new CardType[]{CardType.CREATURE}, "{2}{W}{B}");

        this.supertype.add(SuperType.LEGENDARY);
        this.subtype.add(SubType.HUMAN);
        this.subtype.add(SubType.ADVISOR);
        this.power = new MageInt(2);
        this.toughness = new MageInt(4);

        // If a creature dying causes a triggered ability of a permanent you control to trigger, that ability triggers an additional time.
        this.addAbility(new SimpleStaticAbility(new TeysaKarlovEffect()));

        // Creature tokens you control have vigilance and lifelink.
        Ability ability = new SimpleStaticAbility(
                new GainAbilityControlledEffect(
                        VigilanceAbility.getInstance(),
                        Duration.WhileOnBattlefield,
                        StaticFilters.FILTER_CREATURE_TOKENS
                ).setText("creature tokens you control have vigilance")
        );
        ability.addEffect(new GainAbilityControlledEffect(
                LifelinkAbility.getInstance(),
                Duration.WhileOnBattlefield,
                StaticFilters.FILTER_CREATURE_TOKENS
        ).setText("and lifelink"));
        this.addAbility(ability);
    }

    private TeysaKarlov(final TeysaKarlov card) {
        super(card);
    }

    @Override
    public TeysaKarlov copy() {
        return new TeysaKarlov(this);
    }
}

class TeysaKarlovEffect extends ReplacementEffectImpl {

    TeysaKarlovEffect() {
        super(Duration.WhileOnBattlefield, Outcome.Benefit);
        staticText = "If a creature dying causes a triggered ability of a permanent you control to trigger, " +
                "that ability triggers an additional time.";
    }

    private TeysaKarlovEffect(final TeysaKarlovEffect effect) {
        super(effect);
    }

    @Override
    public TeysaKarlovEffect copy() {
        return new TeysaKarlovEffect(this);
    }

    @Override
    public boolean checksEventType(GameEvent event, Game game) {
        return event.getType() == GameEvent.EventType.NUMBER_OF_TRIGGERS;
    }

    @Override
    public boolean applies(GameEvent event, Ability source, Game game) {
        if (event instanceof NumberOfTriggersEvent) {
            NumberOfTriggersEvent numberOfTriggersEvent = (NumberOfTriggersEvent) event;
            return source.isControlledBy(event.getPlayerId())
                    && isPermanentTrigger(numberOfTriggersEvent, game)
                    && numberOfTriggersEvent.getDiedPermanents(game)
                    .stream()
                    .anyMatch(permanent -> permanent.isCreature(game));
        }
        return false;
    }

    private static boolean isPermanentTrigger(NumberOfTriggersEvent event, Game game) {
        if (game.getPermanent(event.getSourceId()) != null) {
            return true;
        }
        // 603.6c
        // "put into a graveyard from anywhere" is a trigger of the card in graveyard, not of the died permanent
        return event.getSourceTrigger().isLeavesTheBattlefieldTrigger()
                && game.getPermanentOrLKIBattlefield(event.getSourceId()) != null;
    }

    @Override
    public boolean replaceEvent(GameEvent event, Ability source, Game game) {
        event.setAmount(event.getAmount() + 1);
        return false;
    }
}
