package mage.cards.a;

import mage.MageObject;
import mage.abilities.Ability;
import mage.abilities.common.SagaAbility;
import mage.abilities.effects.OneShotEffect;
import mage.abilities.effects.common.GainLifeEffect;
import mage.cards.Card;
import mage.cards.CardImpl;
import mage.cards.CardSetInfo;
import mage.constants.CardType;
import mage.constants.Outcome;
import mage.constants.SagaChapter;
import mage.constants.SubType;
import mage.game.ExileZone;
import mage.game.Game;
import mage.players.Player;
import mage.target.common.TargetCardInHand;
import mage.util.CardUtil;

import java.util.EnumSet;
import java.util.Set;
import java.util.UUID;

public final class AllGoodThings extends CardImpl {

    public AllGoodThings(UUID ownerId, CardSetInfo setInfo) {
        super(ownerId, setInfo, new CardType[]{CardType.ENCHANTMENT}, "{3}{G}{U}");
        this.subtype.add(SubType.SAGA);

        // I, II, III — Draw two cards, then exile a card from your hand.
        // IV — If all cards exiled with this Saga share a card type, you gain 10 life.
        SagaAbility saga = new SagaAbility(this, SagaChapter.CHAPTER_IV);
        saga.addChapterEffect(this, SagaChapter.CHAPTER_I, SagaChapter.CHAPTER_III,
                new AllGoodThingsExileEffect());
        saga.addChapterEffect(this, SagaChapter.CHAPTER_IV, new AllGoodThingsBonusEffect());
        this.addAbility(saga);
    }

    private AllGoodThings(final AllGoodThings card) {
        super(card);
    }

    @Override
    public AllGoodThings copy() {
        return new AllGoodThings(this);
    }
}

class AllGoodThingsExileEffect extends OneShotEffect {

    AllGoodThingsExileEffect() {
        super(Outcome.Benefit);
        staticText = "Draw two cards, then exile a card from your hand";
    }

    private AllGoodThingsExileEffect(final AllGoodThingsExileEffect effect) {
        super(effect);
    }

    @Override
    public AllGoodThingsExileEffect copy() {
        return new AllGoodThingsExileEffect(this);
    }

    @Override
    public boolean apply(Game game, Ability source) {
        Player controller = game.getPlayer(source.getControllerId());
        if (controller == null) {
            return false;
        }
        controller.drawCards(2, source, game);
        TargetCardInHand choice = new TargetCardInHand();
        choice.withNotTarget(true);
        if (!controller.getHand().isEmpty() && controller.choose(Outcome.Exile, choice, source, game)) {
            Card card = game.getCard(choice.getFirstTarget());
            UUID zone = CardUtil.getExileZoneId(game, source.getSourceId(), source.getStackMomentSourceZCC());
            MageObject saga = source.getSourcePermanentOrLKI(game);
            if (card != null) {
                controller.moveCardsToExile(card, source, game, true, zone, saga == null ? "All Good Things..." : saga.getIdName());
            }
        }
        return true;
    }
}

class AllGoodThingsBonusEffect extends OneShotEffect {

    AllGoodThingsBonusEffect() {
        super(Outcome.GainLife);
        staticText = "If all cards exiled with this Saga share a card type, you gain 10 life";
    }

    private AllGoodThingsBonusEffect(final AllGoodThingsBonusEffect effect) {
        super(effect);
    }

    @Override
    public AllGoodThingsBonusEffect copy() {
        return new AllGoodThingsBonusEffect(this);
    }

    @Override
    public boolean apply(Game game, Ability source) {
        UUID zone = CardUtil.getExileZoneId(game, source.getSourceId(), source.getStackMomentSourceZCC());
        ExileZone cards = game.getExile().getExileZone(zone);
        Set<CardType> shared = EnumSet.allOf(CardType.class);
        if (cards != null) {
            for (Card card : cards.getCards(game)) {
                shared.retainAll(card.getCardType(game));
            }
        }
        return !shared.isEmpty() && new GainLifeEffect(10).apply(game, source);
    }
}
