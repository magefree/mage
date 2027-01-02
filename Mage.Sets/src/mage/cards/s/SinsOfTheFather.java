package mage.cards.s;

import java.util.Set;
import java.util.UUID;
import mage.abilities.Ability;
import mage.abilities.common.SagaAbility;
import mage.abilities.dynamicvalue.common.OpponentsCount;
import mage.abilities.effects.OneShotEffect;
import mage.abilities.effects.common.CreateTokenEffect;
import mage.abilities.effects.common.SacrificeOpponentsEffect;
import mage.cards.Card;
import mage.cards.CardImpl;
import mage.cards.CardSetInfo;
import mage.constants.CardType;
import mage.constants.Outcome;
import mage.constants.SagaChapter;
import mage.constants.SubType;
import mage.constants.Zone;
import mage.filter.common.FilterCreaturePermanent;
import mage.filter.predicate.permanent.TokenPredicate;
import mage.game.Game;
import mage.game.permanent.token.KlingonWarriorToken;
import mage.players.Player;
import mage.target.TargetPlayer;

public final class SinsOfTheFather extends CardImpl {

    public SinsOfTheFather(UUID ownerId, CardSetInfo setInfo) {
        super(ownerId, setInfo, new CardType[]{CardType.ENCHANTMENT}, "{3}{B}{R}");
        this.addSubType(SubType.SAGA);

        // I — Each opponent sacrifices a nontoken creature of their choice.
        // II — For each opponent, you create a 2/1 red Klingon Warrior creature token with haste.
        // III — Exile target player's graveyard. Each opponent loses life equal to the number of creature cards exiled this way.
        SagaAbility saga = new SagaAbility(this);
        FilterCreaturePermanent nontoken = new FilterCreaturePermanent("nontoken creature");
        nontoken.add(TokenPredicate.FALSE);
        saga.addChapterEffect(this, SagaChapter.CHAPTER_I, new SacrificeOpponentsEffect(nontoken));
        saga.addChapterEffect(this, SagaChapter.CHAPTER_II,
                new CreateTokenEffect(new KlingonWarriorToken(), OpponentsCount.instance)
                        .setText("For each opponent, you create a 2/1 red Klingon Warrior creature token with haste"));
        saga.addChapterEffect(this, SagaChapter.CHAPTER_III, new SinsExileEffect(), new TargetPlayer());
        this.addAbility(saga);
    }

    private SinsOfTheFather(final SinsOfTheFather card) {
        super(card);
    }

    @Override
    public SinsOfTheFather copy() {
        return new SinsOfTheFather(this);
    }
}

final class SinsExileEffect extends OneShotEffect {

    SinsExileEffect() {
        super(Outcome.LoseLife);
        staticText = "exile target player's graveyard. Each opponent loses life equal to the number of creature cards exiled this way";
    }

    private SinsExileEffect(final SinsExileEffect effect) {
        super(effect);
    }

    @Override
    public SinsExileEffect copy() {
        return new SinsExileEffect(this);
    }

    @Override
    public boolean apply(Game game, Ability source) {
        Player controller = game.getPlayer(source.getControllerId());
        Player owner = game.getPlayer(getTargetPointer().getFirst(game, source));
        if (controller == null || owner == null) {
            return false;
        }
        Set<Card> cards = owner.getGraveyard().getCards(game);
        controller.moveCards(cards, Zone.EXILED, source, game);
        int creatures = (int) cards.stream()
                .filter(card -> game.getState().getZone(card.getId()) == Zone.EXILED && card.isCreature(game))
                .count();
        for (UUID id : game.getOpponents(controller.getId())) {
            Player opponent = game.getPlayer(id);
            if (opponent != null) {
                opponent.loseLife(creatures, game, source, false);
            }
        }
        return true;
    }
}
