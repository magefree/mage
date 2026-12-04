package mage.cards.c;

import mage.abilities.condition.InvertCondition;
import mage.abilities.condition.common.RaidCondition;
import mage.abilities.decorator.ConditionalOneShotEffect;
import mage.abilities.effects.common.DrawCardSourceControllerEffect;
import mage.abilities.effects.common.discard.DiscardControllerEffect;
import mage.abilities.hint.common.RaidHint;
import mage.cards.CardImpl;
import mage.cards.CardSetInfo;
import mage.constants.CardType;
import mage.watchers.common.PlayerAttackedWatcher;

import java.util.UUID;

/**
 * @author TheElk801
 */
public final class ChartACourse extends CardImpl {

    public ChartACourse(UUID ownerId, CardSetInfo setInfo) {
        super(ownerId, setInfo, new CardType[]{CardType.SORCERY}, "{1}{U}");

        // Draw two cards. Then discard a card unless you attacked with a creature this turn.
        this.getSpellAbility().addEffect(new DrawCardSourceControllerEffect(2));
        this.getSpellAbility().addEffect(new ConditionalOneShotEffect(
                new DiscardControllerEffect(1), new InvertCondition(RaidCondition.instance),
                "Then discard a card unless you attacked this turn"
        ));
        this.getSpellAbility().addWatcher(new PlayerAttackedWatcher());
        // this.getSpellAbility().setAbilityWord(AbilityWord.RAID); // no raid ability, only same conditional
        this.getSpellAbility().addHint(RaidHint.instance);
    }

    private ChartACourse(final ChartACourse card) {
        super(card);
    }

    @Override
    public ChartACourse copy() {
        return new ChartACourse(this);
    }
}
