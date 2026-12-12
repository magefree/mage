package mage.target.common;

import mage.abilities.Ability;
import mage.cards.Card;
import mage.filter.StaticFilters;
import mage.game.Game;

import java.util.Set;
import java.util.UUID;

/**
 * @author TheElk801
 */
public class TargetCardInTargetPlayersGraveyard extends TargetCardInGraveyard {

    private final int targetPlayerIndex;

    public TargetCardInTargetPlayersGraveyard(int targets) {
        this(targets, 0);
    }

    public TargetCardInTargetPlayersGraveyard(int targets, int targetPlayerIndex) {
        super(0, targets, StaticFilters.FILTER_CARD);
        this.targetPlayerIndex = targetPlayerIndex;
    }

    private TargetCardInTargetPlayersGraveyard(final TargetCardInTargetPlayersGraveyard target) {
        super(target);
        this.targetPlayerIndex = target.targetPlayerIndex;
    }

    @Override
    public boolean canTarget(UUID playerId, UUID id, Ability source, Game game) {
        if (!super.canTarget(playerId, id, source, game)) {
            return false;
        }
        UUID targetPlayerId = source == null || source.getTargets().size() <= targetPlayerIndex
                ? null
                : source.getTargets().get(targetPlayerIndex).getFirstTarget();
        if (targetPlayerId == null) {
            // playable or first target not yet selected
            // use all
            return true;
        } else {
            // real
            // filter by owner
            Card card = game.getCard(id);
            return card != null && card.isOwnedBy(targetPlayerId);
        }
    }

    @Override
    public Set<UUID> possibleTargets(UUID sourceControllerId, Ability source, Game game) {
        Set<UUID> possibleTargets = super.possibleTargets(sourceControllerId, source, game);
        UUID targetPlayerId = source == null || source.getTargets().size() <= targetPlayerIndex
                ? null
                : source.getTargets().get(targetPlayerIndex).getFirstTarget();
        if (targetPlayerId == null) {
            // playable or first target not yet selected
            // use all
        } else {
            // real
            // filter by owner
            possibleTargets.removeIf(id -> {
                Card card = game.getCard(id);
                return card == null || !card.isOwnedBy(targetPlayerId);
            });
        }
        return possibleTargets;
    }

    @Override
    public TargetCardInTargetPlayersGraveyard copy() {
        return new TargetCardInTargetPlayersGraveyard(this);
    }
}
