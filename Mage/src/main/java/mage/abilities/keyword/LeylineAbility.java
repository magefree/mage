package mage.abilities.keyword;

import mage.abilities.OpeningHandAction;
import mage.abilities.StaticAbility;
import mage.cards.Card;
import mage.constants.Outcome;
import mage.constants.Zone;
import mage.game.Game;
import mage.players.Player;

/**
 * @author BetaSteward_at_googlemail.com
 */
public class LeylineAbility extends StaticAbility implements OpeningHandAction {

    public LeylineAbility() {
        super(Zone.HAND, null);
    }

    protected LeylineAbility(final LeylineAbility ability) {
        super(ability);
    }

    @Override
    public String getRule() {
        return "If this card is in your opening hand, you may begin the game with it on the battlefield.";
    }

    @Override
    public LeylineAbility copy() {
        return new LeylineAbility(this);
    }

    @Override
    public boolean askUseOpeningHandAction(Card card, Player player, Game game) {
        return player.chooseUse(Outcome.PutCardInPlay, "Put " + card.getName() + " on the battlefield?", this, game);
    }

    @Override
    public boolean isOpeningHandActionAllowed(Card card, Player player, Game game) {
        return true;
    }

    @Override
    public void doOpeningHandAction(Card card, Player player, Game game) {
        player.moveCards(card, Zone.BATTLEFIELD, this, game);
    }
}
