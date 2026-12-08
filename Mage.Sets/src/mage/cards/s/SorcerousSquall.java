package mage.cards.s;

import mage.abilities.Ability;
import mage.abilities.effects.OneShotEffect;
import mage.abilities.effects.common.MillCardsTargetEffect;
import mage.abilities.effects.common.replacement.ThatSpellGraveyardExileReplacementEffect;
import mage.abilities.keyword.DelveAbility;
import mage.cards.Card;
import mage.cards.CardImpl;
import mage.cards.CardSetInfo;
import mage.cards.CardsImpl;
import mage.constants.CardType;
import mage.constants.Outcome;
import mage.filter.StaticFilters;
import mage.game.Game;
import mage.players.Player;
import mage.target.common.TargetOpponent;
import mage.target.targetpointer.FixedTarget;
import mage.util.CardUtil;

import java.util.UUID;

/**
 * @author notgreat, JayDi85
 */
public final class SorcerousSquall extends CardImpl {

    public SorcerousSquall(UUID ownerId, CardSetInfo setInfo) {
        super(ownerId, setInfo, new CardType[]{CardType.SORCERY}, "{6}{U}{U}{U}");

        // Delve
        this.addAbility(new DelveAbility(false));

        // Target opponent mills nine cards, then you may cast an instant or sorcery spell from that player's graveyard without paying its mana cost. If that spell would be put into a graveyard, exile it instead.
        this.getSpellAbility().addEffect(new MillCardsTargetEffect(9));
        this.getSpellAbility().addEffect(new SorcerousSquallEffect().concatBy(", then"));
        this.getSpellAbility().addTarget(new TargetOpponent());

    }

    private SorcerousSquall(final SorcerousSquall card) {
        super(card);
    }

    @Override
    public SorcerousSquall copy() {
        return new SorcerousSquall(this);
    }
}


class SorcerousSquallEffect extends OneShotEffect {

    SorcerousSquallEffect() {
        super(Outcome.Detriment);
        setText("you may cast an instant or sorcery spell from that player's graveyard without paying its mana cost. " + ThatSpellGraveyardExileReplacementEffect.RULE_A);
    }

    private SorcerousSquallEffect(final SorcerousSquallEffect effect) {
        super(effect);
    }

    @Override
    public SorcerousSquallEffect copy() {
        return new SorcerousSquallEffect(this);
    }

    @Override
    public boolean apply(Game game, Ability source) {
        Player controller = game.getPlayer(source.getControllerId());
        Player opponent = game.getPlayer(getTargetPointer().getFirst(game, source));
        if (controller == null || opponent == null) {
            return false;
        }
        return CardUtil.castSpellWithAttributesForFree(
                controller, source, game, new CardsImpl(opponent.getGraveyard()),
                StaticFilters.FILTER_CARD_INSTANT_OR_SORCERY, SorcerousSquallTracker.instance
        );
    }
}

enum SorcerousSquallTracker implements CardUtil.SpellCastTracker {
    instance;

    @Override
    public boolean checkCard(Card card, Game game) {
        return true;
    }

    @Override
    public void addCard(Card card, Ability source, Game game) {
        game.addEffect(new ThatSpellGraveyardExileReplacementEffect(false)
                .setTargetPointer(new FixedTarget(card, game)), source);
    }
}
