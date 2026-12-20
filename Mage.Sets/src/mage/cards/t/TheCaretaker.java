package mage.cards.t;

import mage.MageInt;
import mage.abilities.Ability;
import mage.abilities.condition.common.FacedDilemmaCondition;
import mage.abilities.costs.mana.ManaCostsImpl;
import mage.abilities.effects.OneShotEffect;
import mage.abilities.keyword.VigilanceAbility;
import mage.abilities.keyword.WardAbility;
import mage.abilities.triggers.BeginningOfEndStepTriggeredAbility;
import mage.cards.*;
import mage.constants.*;
import mage.filter.StaticFilters;
import mage.game.Game;
import mage.players.Player;
import mage.target.common.TargetOpponent;
import mage.util.CardUtil;
import mage.watchers.common.FacedDilemmaWatcher;

import java.util.UUID;

/**
 * @author JayDi85
 */
public final class TheCaretaker extends CardImpl {

    public TheCaretaker(UUID ownerId, CardSetInfo setInfo) {
        super(ownerId, setInfo, new CardType[]{CardType.CREATURE}, "{5}{U}");

        this.supertype.add(SuperType.LEGENDARY);
        this.subtype.add(SubType.ELEMENTAL);
        this.power = new MageInt(5);
        this.toughness = new MageInt(6);

        // Vigilance, ward {2}
        this.addAbility(VigilanceAbility.getInstance());
        this.addAbility(new WardAbility(new ManaCostsImpl<>("{2}"), false));

        // At the beginning of each end step, if you faced a dilemma this turn, target opponent exiles cards from the top of their library until they exile a nonland card. You may cast that card without paying its mana cost.
        Ability ability = new BeginningOfEndStepTriggeredAbility(
                TargetController.ANY, new TheCaretakerEffect(), false, FacedDilemmaCondition.instance
        );
        ability.addTarget(new TargetOpponent());
        this.addAbility(ability.addHint(FacedDilemmaCondition.getHint()), new FacedDilemmaWatcher());
    }

    private TheCaretaker(final TheCaretaker card) {
        super(card);
    }

    @Override
    public TheCaretaker copy() {
        return new TheCaretaker(this);
    }
}

class TheCaretakerEffect extends OneShotEffect {

    TheCaretakerEffect() {
        super(Outcome.PlayForFree);
        staticText = "target opponent exiles cards from the top of their library until they exile a nonland card. " +
                "You may cast that card without paying its mana cost";
    }

    private TheCaretakerEffect(final TheCaretakerEffect effect) {
        super(effect);
    }

    @Override
    public TheCaretakerEffect copy() {
        return new TheCaretakerEffect(this);
    }

    @Override
    public boolean apply(Game game, Ability source) {
        Player controller = game.getPlayer(source.getControllerId());
        Player opponent = game.getPlayer(getTargetPointer().getFirst(game, source));
        if (controller == null || opponent == null) {
            return false;
        }
        Cards cards = new CardsImpl();
        for (Card card : opponent.getLibrary().getCards(game)) {
            opponent.moveCards(card, Zone.EXILED, source, game);
            if (!card.isLand(game)) {
                cards.add(card);
                break;
            }
        }
        game.processAction();
        cards.retainZone(Zone.EXILED, game);
        CardUtil.castSpellWithAttributesForFree(controller, source, game, cards, StaticFilters.FILTER_CARD);
        return true;
    }
}
