package mage.cards.s;

import mage.MageInt;
import mage.abilities.Ability;
import mage.abilities.common.EntersBattlefieldTriggeredAbility;
import mage.abilities.effects.ContinuousEffect;
import mage.abilities.effects.OneShotEffect;
import mage.abilities.effects.common.replacement.ThatSpellGraveyardExileReplacementEffect;
import mage.abilities.keyword.FlyingAbility;
import mage.cards.Card;
import mage.cards.CardImpl;
import mage.cards.CardSetInfo;
import mage.constants.CardType;
import mage.constants.Outcome;
import mage.constants.SubType;
import mage.filter.FilterCard;
import mage.filter.predicate.Predicates;
import mage.game.Game;
import mage.game.stack.Spell;
import mage.players.Player;
import mage.target.common.TargetCardInYourGraveyard;
import mage.target.targetpointer.FixedTarget;
import mage.util.CardUtil;

import java.util.UUID;

/**
 * @author TheElk801, JayDi85
 */
public final class ScholarOfTheLostTrove extends CardImpl {

    private static final FilterCard filter
            = new FilterCard("instant, sorcery, or artifact card from your graveyard");

    static {
        filter.add(Predicates.or(
                CardType.INSTANT.getPredicate(),
                CardType.SORCERY.getPredicate(),
                CardType.ARTIFACT.getPredicate()
        ));
    }

    public ScholarOfTheLostTrove(UUID ownerId, CardSetInfo setInfo) {
        super(ownerId, setInfo, new CardType[]{CardType.CREATURE}, "{5}{U}{U}");

        this.subtype.add(SubType.SPHINX);
        this.power = new MageInt(5);
        this.toughness = new MageInt(5);

        // Flying
        this.addAbility(FlyingAbility.getInstance());

        // When Scholar of the Lost Trove enters the battlefield, you may cast target instant, sorcery, or artifact card from your graveyard without paying its mana cost. If an instant or sorcery spell cast this way would be put into your graveyard this turn, exile it instead.
        Ability ability = new EntersBattlefieldTriggeredAbility(new ScholarOfTheLostTroveEffect(), false);
        ability.addTarget(new TargetCardInYourGraveyard(filter));
        this.addAbility(ability);
    }

    private ScholarOfTheLostTrove(final ScholarOfTheLostTrove card) {
        super(card);
    }

    @Override
    public ScholarOfTheLostTrove copy() {
        return new ScholarOfTheLostTrove(this);
    }
}

class ScholarOfTheLostTroveEffect extends OneShotEffect {

    ScholarOfTheLostTroveEffect() {
        super(Outcome.PlayForFree);
        this.staticText = "you may cast target instant, sorcery, or artifact card from your graveyard without paying its mana cost. " +
                "If an instant or sorcery spell cast this way would be put into your graveyard, exile it instead";
    }

    private ScholarOfTheLostTroveEffect(final ScholarOfTheLostTroveEffect effect) {
        super(effect);
    }

    @Override
    public ScholarOfTheLostTroveEffect copy() {
        return new ScholarOfTheLostTroveEffect(this);
    }

    @Override
    public boolean apply(Game game, Ability source) {
        Player controller = game.getPlayer(source.getControllerId());
        if (controller == null) {
            return false;
        }
        Card card = game.getCard(this.getTargetPointer().getFirst(game, source));
        if (card == null) {
            return true;
        }
        if (!controller.chooseUse(Outcome.PlayForFree, "Cast " + card.getLogName() + '?', source, game)) {
            return true;
        }
        boolean cardWasCast = CardUtil.castSingle(controller, source, game, card, true);
        if (!cardWasCast) {
            return true;
        }
        UUID mainCardId = card.getMainCard().getId();
        boolean isInstantOrSorcerySpell = game.getStack()
                .stream()
                .filter(Spell.class::isInstance)
                .map(Spell.class::cast)
                .filter(spell -> spell.getMainCard().getId().equals(mainCardId))
                .anyMatch(spell -> spell.isInstantOrSorcery(game));
        if (!isInstantOrSorcerySpell) {
            return true;
        }
        ContinuousEffect effect = new ThatSpellGraveyardExileReplacementEffect(true);
        effect.setTargetPointer(new FixedTarget(card, game));
        effect.setText("If an instant or sorcery spell cast this way would be put into your graveyard this turn, exile it instead");
        game.addEffect(effect, source);
        return true;
    }
}
