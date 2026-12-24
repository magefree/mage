package mage.cards.m;

import java.util.UUID;
import mage.MageInt;
import mage.abilities.common.SimpleStaticAbility;
import mage.abilities.dynamicvalue.common.CardsInControllerGraveyardCount;
import mage.abilities.effects.Effect;
import mage.abilities.effects.common.continuous.SetBasePowerToughnessSourceEffect;
import mage.abilities.effects.common.cost.SpellsCostReductionControllerEffect;
import mage.cards.Card;
import mage.constants.SubType;
import mage.constants.SuperType;
import mage.cards.CardImpl;
import mage.cards.CardSetInfo;
import mage.constants.CardType;
import mage.constants.Zone;
import mage.filter.FilterCard;
import mage.filter.StaticFilters;
import mage.filter.common.FilterInstantOrSorceryCard;
import mage.filter.predicate.ObjectSourcePlayer;
import mage.filter.predicate.ObjectSourcePlayerPredicate;
import mage.game.Game;
import mage.watchers.common.SpellsCastWatcher;

/**
 *
 * @author DominionSpy
 */
public final class MelekReforgedResearcher extends CardImpl {

    private static final FilterCard filter = new FilterInstantOrSorceryCard("The first instant or sorcery spell you cast each turn");

    static {
        filter.add(MelekReforgedResearcherPredicate.instance);
    }

    public MelekReforgedResearcher(UUID ownerId, CardSetInfo setInfo) {
        super(ownerId, setInfo, new CardType[]{CardType.CREATURE}, "{3}{U}{R}");

        this.supertype.add(SuperType.LEGENDARY);
        this.subtype.add(SubType.WEIRD);
        this.subtype.add(SubType.DETECTIVE);
        this.power = new MageInt(0);
        this.toughness = new MageInt(0);

        // Melek, Reforged Researcher's power and toughness are each equal to twice the number of instant and sorcery cards in your graveyard.
        this.addAbility(new SimpleStaticAbility(
                Zone.ALL, new SetBasePowerToughnessSourceEffect(
                        new CardsInControllerGraveyardCount(StaticFilters.FILTER_CARD_INSTANT_AND_SORCERY, 2))
                .setText("{this}'s power and toughness are each equal to twice the number of instant and sorcery cards in your graveyard")));

        // The first instant or sorcery spell you cast each turn costs {3} less to cast.
        Effect effect = new SpellsCostReductionControllerEffect(filter, 3);
        this.addAbility(new SimpleStaticAbility(effect));
    }

    private MelekReforgedResearcher(final MelekReforgedResearcher card) {
        super(card);
    }

    @Override
    public MelekReforgedResearcher copy() {
        return new MelekReforgedResearcher(this);
    }
}

enum MelekReforgedResearcherPredicate implements ObjectSourcePlayerPredicate<Card> {
    instance;

    @Override
    public boolean apply(ObjectSourcePlayer<Card> input, Game game) {
        if (input.getObject() != null &&
                input.getObject().isInstantOrSorcery(game)) {
            return game.getState().getWatcher(SpellsCastWatcher.class)
                    .getSpellsCastThisTurn(input.getPlayerId())
                    .stream()
                    .noneMatch(spell -> spell.isInstantOrSorcery(game));
        }
        return false;
    }

    @Override
    public String toString() {
        return "The first instant or sorcery spell you cast each turn";
    }
}
