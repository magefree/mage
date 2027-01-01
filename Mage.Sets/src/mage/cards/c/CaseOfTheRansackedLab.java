package mage.cards.c;

import mage.abilities.Ability;
import mage.abilities.common.CaseAbility;
import mage.abilities.common.SimpleStaticAbility;
import mage.abilities.common.SpellCastControllerTriggeredAbility;
import mage.abilities.condition.Condition;
import mage.abilities.condition.common.SolvedSourceCondition;
import mage.abilities.effects.common.DrawCardSourceControllerEffect;
import mage.abilities.effects.common.cost.SpellsCostReductionControllerEffect;
import mage.abilities.hint.common.CaseSolvedHint;
import mage.cards.CardImpl;
import mage.cards.CardSetInfo;
import mage.constants.CardType;
import mage.constants.SubType;
import mage.filter.FilterCard;
import mage.filter.StaticFilters;
import mage.filter.predicate.Predicates;
import mage.game.Game;
import mage.watchers.common.SpellsCastWatcher;

import java.util.UUID;

/**
 * @author DominionSpy
 */
public final class CaseOfTheRansackedLab extends CardImpl {

    private static final FilterCard filter = new FilterCard("Instant and sorcery spells");

    static {
        filter.add(Predicates.or(
                CardType.INSTANT.getPredicate(),
                CardType.SORCERY.getPredicate()
        ));
    }

    public CaseOfTheRansackedLab(UUID ownerId, CardSetInfo setInfo) {
        super(ownerId, setInfo, new CardType[]{CardType.ENCHANTMENT}, "{2}{U}");

        this.subtype.add(SubType.CASE);

        // Instant and sorcery spells you cast cost {1} less to cast.
        Ability initialAbility = new SimpleStaticAbility(new SpellsCostReductionControllerEffect(filter, 1));
        // To solve -- You've cast four or more instant and sorcery spells this turn.
        // Solved -- Whenever you cast an instant or sorcery spell, draw a card.
        Ability solvedAbility = new SpellCastControllerTriggeredAbility(
                new DrawCardSourceControllerEffect(1),
                StaticFilters.FILTER_SPELL_AN_INSTANT_OR_SORCERY, false
        ).withTriggerCondition(SolvedSourceCondition.SOLVED);

        this.addAbility(new CaseAbility(initialAbility, CaseOfTheRansackedLabCondition.instance, solvedAbility)
                .addHint(new CaseOfTheRansackedLabHint(CaseOfTheRansackedLabCondition.instance)));
    }

    private CaseOfTheRansackedLab(final CaseOfTheRansackedLab card) {
        super(card);
    }

    @Override
    public CaseOfTheRansackedLab copy() {
        return new CaseOfTheRansackedLab(this);
    }
}

enum CaseOfTheRansackedLabCondition implements Condition {
    instance;

    static long getInstantSorceryCount(UUID playerId, Game game) {
        return game.getState().getWatcher(SpellsCastWatcher.class)
                .getSpellsCastThisTurn(playerId)
                .stream()
                .filter(spell -> spell.isInstantOrSorcery(game))
                .count();
    }

    @Override
    public boolean apply(Game game, Ability source) {
        return getInstantSorceryCount(source.getControllerId(), game) > 3;
    }

    @Override
    public String toString() {
        return "You've cast four or more instant and sorcery spells this turn";
    }
}

class CaseOfTheRansackedLabHint extends CaseSolvedHint {

    CaseOfTheRansackedLabHint(Condition condition) {
        super(condition);
    }

    private CaseOfTheRansackedLabHint(final CaseOfTheRansackedLabHint hint) {
        super(hint);
    }

    @Override
    public CaseOfTheRansackedLabHint copy() {
        return new CaseOfTheRansackedLabHint(this);
    }

    @Override
    public String getConditionText(Game game, Ability ability) {
        long spells = CaseOfTheRansackedLabCondition.getInstantSorceryCount(ability.getControllerId(), game);
        return "Instant and sorcery spells cast: " + spells + " (need 4).";
    }
}
