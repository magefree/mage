package mage.abilities.effects.common.discard;

import mage.abilities.Ability;
import mage.abilities.Mode;
import mage.abilities.dynamicvalue.DynamicValue;
import mage.abilities.dynamicvalue.common.StaticValue;
import mage.abilities.effects.OneShotEffect;
import mage.cards.Cards;
import mage.cards.CardsImpl;
import mage.constants.Outcome;
import mage.constants.TargetController;
import mage.filter.StaticFilters;
import mage.game.Game;
import mage.players.Player;
import mage.target.Target;
import mage.target.common.TargetDiscard;
import mage.util.CardUtil;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

/**
 * @author JayDi85
 */
public class DiscardEachPlayerEffect extends OneShotEffect {

    protected DynamicValue amount;
    protected boolean randomDiscard;
    private TargetController targetController;

    public DiscardEachPlayerEffect() {
        this(StaticValue.get(1), false);
    }

    public DiscardEachPlayerEffect(TargetController targetController) {
        this(StaticValue.get(1), false, targetController);
    }

    public DiscardEachPlayerEffect(int amount, boolean randomDiscard) {
        this(StaticValue.get(amount), randomDiscard);
    }

    public DiscardEachPlayerEffect(DynamicValue amount, boolean randomDiscard) {
        this(amount, randomDiscard, TargetController.ANY);
    }

    public DiscardEachPlayerEffect(DynamicValue amount, boolean randomDiscard, TargetController targetController) {
        super(Outcome.Discard);
        this.randomDiscard = randomDiscard;
        this.amount = amount;
        this.targetController = targetController;
    }

    protected DiscardEachPlayerEffect(final DiscardEachPlayerEffect effect) {
        super(effect);
        this.randomDiscard = effect.randomDiscard;
        this.amount = effect.amount;
        this.targetController = effect.targetController;
    }

    @Override
    public boolean apply(Game game, Ability source) {
        int toDiscard = amount.calculate(game, source, this);
        doDiscard(game, source, targetController, toDiscard, toDiscard, randomDiscard, null);
        return true;
    }

    /**
     * Simultaneous discard of a fixed number of cards for each matching player.
     *
     * @return map of player ID to the Cards actually discarded by that player (empty Cards if none discarded)
     */
    public static Map<UUID, Cards> doDiscard(
            Game game, Ability source, TargetController targetController, int amount
    ) {
        return doDiscard(game, source, targetController, amount, amount, false, null);
    }

    /**
     * Simultaneous discard of min..max cards for each matching player.
     *
     * @return map of player ID to the Cards actually discarded by that player (empty Cards if none discarded)
     */
    public static Map<UUID, Cards> doDiscard(
            Game game, Ability source, TargetController targetController,
            int minAmount, int maxAmount, boolean randomDiscard, String chooseHint
    ) {
        Player controller = game.getPlayer(source.getControllerId());
        if (controller == null) {
            return new LinkedHashMap<>();
        }
        Map<UUID, Integer> playerMinAmounts = new LinkedHashMap<>();
        Map<UUID, Integer> playerMaxAmounts = new LinkedHashMap<>();
        for (UUID playerId : game.getState().getPlayersInRange(controller.getId(), game)) {
            switch (targetController) {
                case NOT_YOU:
                    if (playerId.equals(source.getControllerId())) {
                        continue;
                    }
                    break;
                case OPPONENT:
                    if (!game.getOpponents(source.getControllerId()).contains(playerId)) {
                        continue;
                    }
                    break;
                default:
                    break;
            }
            playerMinAmounts.put(playerId, minAmount);
            playerMaxAmounts.put(playerId, maxAmount);
        }
        return doDiscard(game, source, playerMinAmounts, playerMaxAmounts, randomDiscard, chooseHint);
    }

    /**
     * Simultaneous discard with an explicit per-player card count map (preserves map iteration order).
     *
     * @return map of player ID to the Cards actually discarded by that player (empty Cards if none discarded)
     */
    public static Map<UUID, Cards> doDiscard(
            Game game, Ability source, Map<UUID, Integer> playerAmounts, boolean randomDiscard
    ) {
        return doDiscard(game, source, playerAmounts, playerAmounts, randomDiscard, null);
    }

    private static Map<UUID, Cards> doDiscard(
            Game game, Ability source,
            Map<UUID, Integer> playerMinAmounts, Map<UUID, Integer> playerMaxAmounts,
            boolean randomDiscard, String chooseHint
    ) {
        Map<UUID, Cards> discardedMap = new LinkedHashMap<>();
        if (randomDiscard) {
            for (Map.Entry<UUID, Integer> entry : playerMaxAmounts.entrySet()) {
                Player player = game.getPlayer(entry.getKey());
                if (player == null) {
                    continue;
                }
                int toDiscard = Math.max(0, entry.getValue());
                Cards discarded = toDiscard > 0
                        ? player.discard(toDiscard, true, false, source, game)
                        : new CardsImpl();
                discardedMap.put(entry.getKey(), discarded);
            }
            return discardedMap;
        }

        // choose first then discard due rules (all discards happen at the same time)
        // example:
        // Each player discards a card.
        // When Liliana's first ability resolves, first the player whose turn it is chooses a card in hand without revealing it, then each other player in turn order does the same. Then all the chosen cards are discarded at the same time.
        // (2022-09-09)
        Map<UUID, Cards> cardsToDiscard = new LinkedHashMap<>();
        for (Map.Entry<UUID, Integer> entry : playerMaxAmounts.entrySet()) {
            UUID playerId = entry.getKey();
            Player player = game.getPlayer(playerId);
            if (player == null) {
                continue;
            }
            int handSize = player.getHand().size();
            int maxToDiscard = Math.min(Math.max(0, entry.getValue()), handSize);
            int minToDiscard = Math.min(Math.max(0, playerMinAmounts.getOrDefault(playerId, maxToDiscard)), maxToDiscard);
            Cards cards = new CardsImpl();
            if (maxToDiscard > 0) {
                Target target = new TargetDiscard(minToDiscard, maxToDiscard, StaticFilters.FILTER_CARD, playerId);
                if (chooseHint != null && !chooseHint.isEmpty()) {
                    target.withChooseHint(chooseHint);
                }
                player.chooseTarget(Outcome.Discard, target, source, game);
                cards.addAll(target.getTargets());
            }
            cardsToDiscard.put(playerId, cards);
        }

        // discard all chosen cards simultaneously
        for (Map.Entry<UUID, Cards> entry : cardsToDiscard.entrySet()) {
            Player player = game.getPlayer(entry.getKey());
            if (player == null) {
                continue;
            }
            Cards discarded = player.discard(entry.getValue(), false, source, game);
            discardedMap.put(entry.getKey(), discarded);
        }
        return discardedMap;
    }

    @Override
    public DiscardEachPlayerEffect copy() {
        return new DiscardEachPlayerEffect(this);
    }

    @Override
    public String getText(Mode mode) {
        if (staticText != null && !staticText.isEmpty()) {
            return staticText;
        }
        StringBuilder sb = new StringBuilder();
        sb.append("each ");
        switch (targetController) {
            case NOT_YOU:
                sb.append("other player");
                break;
            case OPPONENT:
                sb.append("opponent");
                break;
            case ANY:
                sb.append("player");
                break;
        }
        sb.append(" discards ");
        sb.append(CardUtil.numberToText(amount.toString(), "a")).append(" card");
        try {
            if (Integer.parseInt(amount.toString()) > 1) {
                sb.append('s');
            }
        } catch (Exception e) {
            sb.append('s');
        }
        if (randomDiscard) {
            sb.append(" at random");
        }
        return sb.toString();
    }
}
