package mage.cards.u;

import mage.abilities.Ability;
import mage.abilities.common.SagaAbility;
import mage.abilities.effects.OneShotEffect;
import mage.cards.Card;
import mage.cards.CardImpl;
import mage.cards.CardSetInfo;
import mage.cards.Cards;
import mage.cards.CardsImpl;
import mage.constants.CardType;
import mage.constants.Outcome;
import mage.constants.SagaChapter;
import mage.constants.SubType;
import mage.constants.Zone;
import mage.filter.FilterCard;
import mage.filter.StaticFilters;
import mage.game.Game;
import mage.game.permanent.Permanent;
import mage.players.Player;
import mage.target.TargetCard;
import mage.target.TargetPermanent;
import mage.target.common.TargetOpponent;

import java.util.UUID;

public final class Unification extends CardImpl {

    public Unification(UUID ownerId, CardSetInfo setInfo) {
        super(ownerId, setInfo, new CardType[]{CardType.ENCHANTMENT}, "{3}{W}{U}");
        this.addSubType(SubType.SAGA);

        // I — The owner of up to one target creature draws two cards, then shuffles that creature into their library.
        // II — You may put a Spacecraft card from your hand or graveyard onto the battlefield.
        // III — You and target opponent each draw two cards.
        SagaAbility saga = new SagaAbility(this);
        saga.addChapterEffect(this, SagaChapter.CHAPTER_I, new UnificationFirstChapter(),
                new TargetPermanent(0, 1, StaticFilters.FILTER_PERMANENT_CREATURE));
        saga.addChapterEffect(this, SagaChapter.CHAPTER_II, new UnificationSpacecraftEffect());
        saga.addChapterEffect(this, SagaChapter.CHAPTER_III, new UnificationDrawEffect(), new TargetOpponent());
        this.addAbility(saga);
    }

    private Unification(final Unification card) {
        super(card);
    }

    @Override
    public Unification copy() {
        return new Unification(this);
    }
}

final class UnificationFirstChapter extends OneShotEffect {

    UnificationFirstChapter() {
        super(Outcome.Benefit);
        staticText = "the owner of up to one target creature draws two cards, then shuffles that creature into their library";
    }

    private UnificationFirstChapter(final UnificationFirstChapter effect) {
        super(effect);
    }

    @Override
    public boolean apply(Game game, Ability source) {
        Permanent creature = game.getPermanent(getTargetPointer().getFirst(game, source));
        if (creature == null) {
            return false;
        }
        Player owner = game.getPlayer(creature.getOwnerId());
        if (owner == null) {
            return false;
        }
        owner.drawCards(2, source, game);
        owner.moveCards(creature, Zone.LIBRARY, source, game);
        owner.shuffleLibrary(source, game);
        return true;
    }

    @Override
    public UnificationFirstChapter copy() {
        return new UnificationFirstChapter(this);
    }
}

final class UnificationSpacecraftEffect extends OneShotEffect {

    UnificationSpacecraftEffect() {
        super(Outcome.PutCardInPlay);
        staticText = "you may put a Spacecraft card from your hand or graveyard onto the battlefield";
    }

    private UnificationSpacecraftEffect(final UnificationSpacecraftEffect effect) {
        super(effect);
    }

    @Override
    public boolean apply(Game game, Ability source) {
        Player controller = game.getPlayer(source.getControllerId());
        if (controller == null) {
            return false;
        }
        FilterCard filter = new FilterCard("a Spacecraft card from your hand or graveyard");
        filter.add(SubType.SPACECRAFT.getPredicate());
        Cards candidates = new CardsImpl(controller.getHand());
        candidates.addAll(controller.getGraveyard());
        TargetCard choice = new TargetCard(0, 1, Zone.ALL, filter);
        choice.withNotTarget(true);
        if (!candidates.isEmpty() && controller.choose(outcome, candidates, choice, source, game)) {
            Card card = game.getCard(choice.getFirstTarget());
            if (card != null) {
                return controller.moveCards(card, Zone.BATTLEFIELD, source, game);
            }
        }
        return false;
    }

    @Override
    public UnificationSpacecraftEffect copy() {
        return new UnificationSpacecraftEffect(this);
    }
}

final class UnificationDrawEffect extends OneShotEffect {

    UnificationDrawEffect() {
        super(Outcome.DrawCard);
        staticText = "you and target opponent each draw two cards";
    }

    private UnificationDrawEffect(final UnificationDrawEffect effect) {
        super(effect);
    }

    @Override
    public boolean apply(Game game, Ability source) {
        Player controller = game.getPlayer(source.getControllerId());
        Player opponent = game.getPlayer(getTargetPointer().getFirst(game, source));
        if (controller == null || opponent == null) {
            return false;
        }
        for (UUID id : game.getState().getPlayerList(game.getActivePlayerId())) {
            if (id.equals(controller.getId()) || id.equals(opponent.getId())) {
                game.getPlayer(id).drawCards(2, source, game);
            }
        }
        return true;
    }

    @Override
    public UnificationDrawEffect copy() {
        return new UnificationDrawEffect(this);
    }
}
