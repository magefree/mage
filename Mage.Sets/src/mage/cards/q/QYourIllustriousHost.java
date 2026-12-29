package mage.cards.q;

import java.util.UUID;
import mage.MageInt;
import mage.abilities.Ability;
import mage.abilities.common.SimpleActivatedAbility;
import mage.abilities.costs.common.TapTargetCost;
import mage.abilities.effects.OneShotEffect;
import mage.cards.Card;
import mage.cards.CardImpl;
import mage.cards.CardSetInfo;
import mage.constants.CardType;
import mage.constants.Outcome;
import mage.constants.SubType;
import mage.constants.SuperType;
import mage.constants.Zone;
import mage.filter.common.FilterControlledPermanent;
import mage.filter.predicate.permanent.TappedPredicate;
import mage.game.Game;
import mage.players.Player;
import mage.util.CardUtil;

public final class QYourIllustriousHost extends CardImpl {

    private static final FilterControlledPermanent UNTAPPED_FAERIES = new FilterControlledPermanent("untapped Faeries you control");

    static {
        UNTAPPED_FAERIES.add(SubType.FAERIE.getPredicate());
        UNTAPPED_FAERIES.add(TappedPredicate.UNTAPPED);
    }

    public QYourIllustriousHost(UUID ownerId, CardSetInfo setInfo) {
        super(ownerId, setInfo, new CardType[]{CardType.CREATURE}, "{W}{U}{B}{R}{G}");
        this.supertype.add(SuperType.LEGENDARY);
        this.addSubType(SubType.Q);
        this.power = new MageInt(5);
        this.toughness = new MageInt(5);

        // Tap three untapped Faeries you control: Exile cards from the top of your library until you exile a nonland card. You may cast that card without paying its mana cost.
        this.addAbility(new SimpleActivatedAbility(new QExileUntilNonlandEffect(), new TapTargetCost(3, UNTAPPED_FAERIES)));
    }

    private QYourIllustriousHost(final QYourIllustriousHost card) {
        super(card);
    }

    @Override
    public QYourIllustriousHost copy() {
        return new QYourIllustriousHost(this);
    }
}

final class QExileUntilNonlandEffect extends OneShotEffect {

    QExileUntilNonlandEffect() {
        super(Outcome.PlayForFree);
        staticText = "exile cards from the top of your library until you exile a nonland card. You may cast that card without paying its mana cost";
    }

    private QExileUntilNonlandEffect(final QExileUntilNonlandEffect effect) {
        super(effect);
    }

    @Override
    public QExileUntilNonlandEffect copy() {
        return new QExileUntilNonlandEffect(this);
    }

    @Override
    public boolean apply(Game game, Ability source) {
        Player player = game.getPlayer(source.getControllerId());
        if (player == null) {
            return false;
        }
        for (Card card : player.getLibrary().getTopCards(game, player.getLibrary().size())) {
            if (player.moveCards(card, Zone.EXILED, source, game) && !card.isLand(game)) {
                if (player.chooseUse(Outcome.PlayForFree, "Cast " + card.getLogName() + " without paying its mana cost?", source, game)) {
                    CardUtil.castSingle(player, source, game, card, true, null);
                }
                break;
            }
        }
        return true;
    }
}
