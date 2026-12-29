package mage.cards.b;

import mage.abilities.Ability;
import mage.abilities.dynamicvalue.common.StrangeNewWorldsValue;
import mage.abilities.effects.OneShotEffect;
import mage.abilities.hint.common.StrangeNewWorldsHint;
import mage.cards.Card;
import mage.cards.CardImpl;
import mage.cards.CardSetInfo;
import mage.cards.Cards;
import mage.cards.CardsImpl;
import mage.constants.AbilityWord;
import mage.constants.CardType;
import mage.constants.Outcome;
import mage.constants.Zone;
import mage.filter.StaticFilters;
import mage.game.Game;
import mage.players.Player;

import java.util.Set;
import java.util.UUID;

public final class BranchingTimeline extends CardImpl {

    public BranchingTimeline(UUID ownerId, CardSetInfo setInfo) {
        super(ownerId, setInfo, new CardType[]{CardType.SORCERY}, "{6}{G}{G}");

        // Strange new worlds — Reveal the top X cards of your library, where X is the number of differently named lands you control. Put all permanent cards revealed this way onto the battlefield tapped and the rest on the bottom of your library in a random order.
        this.getSpellAbility().addEffect(new BranchingTimelineEffect());
        this.getSpellAbility().setAbilityWord(AbilityWord.STRANGE_NEW_WORLDS);
        this.getSpellAbility().addHint(StrangeNewWorldsHint.instance);
    }

    private BranchingTimeline(final BranchingTimeline card) {
        super(card);
    }

    @Override
    public BranchingTimeline copy() {
        return new BranchingTimeline(this);
    }
}

class BranchingTimelineEffect extends OneShotEffect {

    BranchingTimelineEffect() {
        super(Outcome.PutCreatureInPlay);
        staticText = "Reveal the top X cards of your library, where X is the number of differently named lands "
                + "you control. Put all permanent cards revealed this way onto the battlefield tapped "
                + "and the rest on the bottom of your library in a random order";
    }

    private BranchingTimelineEffect(final BranchingTimelineEffect effect) {
        super(effect);
    }

    @Override
    public BranchingTimelineEffect copy() {
        return new BranchingTimelineEffect(this);
    }

    @Override
    public boolean apply(Game game, Ability source) {
        Player controller = game.getPlayer(source.getControllerId());
        if (controller == null) {
            return false;
        }
        int count = StrangeNewWorldsValue.instance.calculate(game, source, this);
        Cards revealed = new CardsImpl(controller.getLibrary().getTopCards(game, count));
        controller.revealCards(source, revealed, game);
        Set<Card> permanents = revealed.getCards(StaticFilters.FILTER_CARD_PERMANENT, game);
        revealed.removeAll(new CardsImpl(permanents));
        controller.moveCards(permanents, Zone.BATTLEFIELD, source, game, true, false, false, null);
        controller.putCardsOnBottomOfLibrary(revealed, game, source, false);
        return true;
    }
}
