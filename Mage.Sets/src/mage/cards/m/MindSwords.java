package mage.cards.m;

import mage.abilities.Ability;
import mage.abilities.condition.Condition;
import mage.abilities.condition.common.PermanentsOnTheBattlefieldCondition;
import mage.abilities.costs.AlternativeCostSourceAbility;
import mage.abilities.costs.common.SacrificeTargetCost;
import mage.abilities.effects.OneShotEffect;
import mage.abilities.hint.ConditionHint;
import mage.cards.CardImpl;
import mage.cards.CardSetInfo;
import mage.cards.Cards;
import mage.cards.CardsImpl;
import mage.constants.CardType;
import mage.constants.Outcome;
import mage.constants.SubType;
import mage.constants.Zone;
import mage.filter.StaticFilters;
import mage.filter.common.FilterLandPermanent;
import mage.game.Game;
import mage.players.Player;
import mage.players.PlayerList;
import mage.target.Target;
import mage.target.common.TargetCardInHand;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

/**
 *
 * @author TheElk801, JayDi85
 */
public final class MindSwords extends CardImpl {

    private static final FilterLandPermanent filterSwamp = new FilterLandPermanent("you control a Swamp");

    static {
        filterSwamp.add(SubType.SWAMP.getPredicate());
    }

    public MindSwords(UUID ownerId, CardSetInfo setInfo) {
        super(ownerId, setInfo, new CardType[]{CardType.SORCERY}, "{1}{B}");

        // If you control a Swamp, you may sacrifice a creature rather than pay this spell's mana cost.
        Condition condition = new PermanentsOnTheBattlefieldCondition(filterSwamp);
        this.addAbility(new AlternativeCostSourceAbility(
                new SacrificeTargetCost(StaticFilters.FILTER_PERMANENT_CREATURE),
                condition, null
        ).addHint(new ConditionHint(condition, "You control a Swamp")));

        // Each player exiles two cards from their hand.
        this.getSpellAbility().addEffect(new MindSwordsEffect());
    }

    private MindSwords(final MindSwords card) {
        super(card);
    }

    @Override
    public MindSwords copy() {
        return new MindSwords(this);
    }
}

class MindSwordsEffect extends OneShotEffect {

    MindSwordsEffect() {
        super(Outcome.Exile);
        this.staticText = "Each player exiles two cards from their hand.";
    }

    private MindSwordsEffect(final MindSwordsEffect effect) {
        super(effect);
    }

    @Override
    public MindSwordsEffect copy() {
        return new MindSwordsEffect(this);
    }

    @Override
    public boolean apply(Game game, Ability source) {
        // Store for each player the cards to exile so all players choose in APNAP order before any card is exiled
        Map<UUID, Cards> cardsToExile = new LinkedHashMap<>();
        PlayerList players = game.getState().getPlayersInRange(source.getControllerId(), game, true);
        players.setCurrent(game.getActivePlayerId());

        // Each player chooses two cards from their hand to exile
        for (UUID playerId : players) {
            Player player = game.getPlayer(playerId);
            if (player == null || player.getHand().isEmpty()) {
                continue;
            }

            int numberOfCardsToExile = Math.min(2, player.getHand().size());
            Cards cards = new CardsImpl();
            if (player.getHand().size() <= numberOfCardsToExile) {
                cards.addAll(player.getHand());
            } else {
                Target target = new TargetCardInHand(numberOfCardsToExile, StaticFilters.FILTER_CARD);
                target.setRequired(true);
                player.chooseTarget(Outcome.Exile, target, source, game);
                cards.addAll(target.getTargets());
            }
            cardsToExile.put(playerId, cards);
        }

        // Exile all chosen cards simultaneously
        for (Map.Entry<UUID, Cards> entry : cardsToExile.entrySet()) {
            Player player = game.getPlayer(entry.getKey());
            if (player == null) {
                continue;
            }
            player.moveCards(entry.getValue(), Zone.EXILED, source, game);
        }
        return true;
    }
}
