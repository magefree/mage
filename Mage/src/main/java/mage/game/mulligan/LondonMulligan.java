package mage.game.mulligan;

import mage.cards.CardsImpl;
import mage.constants.Outcome;
import mage.filter.FilterCard;
import mage.game.Game;
import mage.players.Player;
import mage.target.Target;
import mage.target.common.TargetCardInHand;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class LondonMulligan extends Mulligan {

    private final Map<UUID, Integer> startingHandSizes = new HashMap<>();
    private final Map<UUID, Integer> openingHandSizes = new HashMap<>();

    public LondonMulligan(int freeMulligans) {
        super(freeMulligans);
    }

    LondonMulligan(final LondonMulligan mulligan) {
        super(mulligan);

        this.startingHandSizes.putAll(mulligan.startingHandSizes);
        this.openingHandSizes.putAll(mulligan.openingHandSizes);
    }

    @Override
    public void executeMulliganPhase(Game game, int startingHandSize) {
        /*
         * 103.5. Each player draws a number of cards equal to their starting hand size, which is normally
         * seven. (Some effects can modify a player's starting hand size.) A player who is dissatisfied with
         * their initial hand may take a mulligan. First, the starting player declares whether they will
         * take a mulligan. Then each other player in turn order does the same. Once each player has made a
         * declaration, all players who decided to take mulligans do so at the same time. To take a mulligan,
         * a player shuffles the cards in their hand back into their library, draws a new hand of cards equal
         * to their starting hand size, then puts a number of those cards equal to the number of times that
         * player has taken a mulligan on the bottom of their library in any order. Once a player chooses not
         * to take a mulligan, the remaining cards become that player's opening hand, and that player may not
         * take any further mulligans. This process is then repeated until no player takes a mulligan. A
         * player can take mulligans until their opening hand would be zero cards, after which they may not
         * take further mulligans.
         *
         * Note: XMage intentionally follows CR 103.5 strictly (bottoming cards inside mulligan() rather
         * than deferring bottoming to endMulligan() on keep) for engine correctness. Deferring bottoming
         * until a player keeps is a UX shortcut that breaks 3 things:
         * 1. Information leak on mutual mulligans: under CR 103.5, keep/mulligan declarations are made in
         *    turn order, while putting cards on the bottom is part of taking the mulligan (simultaneously
         *    before the next declaration round). With the keep-time shortcut, later players see earlier
         *    players' next keep/mulligan (or Serum Powder) decisions before choosing which cards to bottom.
         *    This information leak cannot be fixed as long as bottoming happens on keep.
         * 2. Serum Powder (CR 103.5b): after a mulligan, a player must put N cards on the bottom before
         *    deciding whether to use Serum Powder. With the shortcut, the player cannot save cards on the
         *    bottom before exiling, exiles and draws 7 instead of 7 - N cards, and gets an illegal extra
         *    bottom choice on keep. Per Core Set 2020 Release Notes
         *    (https://magic.wizards.com/en/news/feature/core-set-2020-release-notes-2019-06-25):
         *    "After drawing seven cards, a player may choose to shortcut the mulligan process and simply
         *    declare that they will take a mulligan before putting any cards on the bottom on their
         *    library. However, if any effects allow them to take other actions any time they could take
         *    a mulligan, they must first put the appropriate number of cards on the bottom of their
         *    library before they can take those actions."
         * 3. AI mulligan limit: ComputerPlayer.chooseMulligan checks hand.size() < 6, which relies on
         *    the hand already being reduced before the next mulligan decision (otherwise the AI can
         *    mulligan down to 0 cards).
         *
         * Reference of what other clients/play modes do:
         * - MTGA: uses the keep-time shortcut, minimally affected (no multiplayer and no Serum Powder).
         * - MTGO: uses the keep-time shortcut; players have reported the information leak / Serum Powder
         *   issues (https://forums.mtgo.com/index.php?threads/mulligans-are-bugged-this-affects-every-format.1729/),
         *   kept for UX.
         * - Forge: does not use the shortcut and implements CR 103.5 strictly.
         * - Paper play: uses the shortcut informally unless Serum Powder is involved or players want
         *   strict CR 103.5 sequencing on mutual mulligans.
         */

        for (UUID playerId : game.getState().getPlayerList(game.getStartingPlayerId())) {
            openingHandSizes.put(playerId, startingHandSize);
            startingHandSizes.put(playerId, startingHandSize);
        }

        super.executeMulliganPhase(game, startingHandSize);
    }

    @Override
    public int mulliganDownTo(Game game, UUID playerId) {
        Player player = game.getPlayer(playerId);
        int deduction = 1;
        if (freeMulligans > 0) {
            if (usedFreeMulligans.containsKey(player.getId())) {
                int used = usedFreeMulligans.get(player.getId());
                if (used < freeMulligans) {
                    deduction = 0;
                }
            } else {
                deduction = 0;
            }
        }
        return openingHandSizes.get(playerId) - deduction;
    }

    @Override
    public boolean canTakeMulligan(Game game, Player player) {
        return super.canTakeMulligan(game, player) && openingHandSizes.get(player.getId()) > 0;
    }

    @Override
    public void mulligan(Game game, UUID playerId) {
        Player player = game.getPlayer(playerId);
        int numCards = startingHandSizes.get(player.getId());
        player.getLibrary().addAll(player.getHand().getCards(game), game);
        player.getHand().clear();
        player.shuffleLibrary(null, game);
        int deduction = 1;
        if (freeMulligans > 0) {
            if (usedFreeMulligans.containsKey(player.getId())) {
                int used = usedFreeMulligans.get(player.getId());
                if (used < freeMulligans) {
                    deduction = 0;
                    usedFreeMulligans.put(player.getId(), used + 1);
                }
            } else {
                deduction = 0;
                usedFreeMulligans.put(player.getId(), 1);
            }
        }
        openingHandSizes.put(playerId, openingHandSizes.get(playerId) - deduction);
        int newHandSize = openingHandSizes.get(player.getId());
        if (deduction == 0) {
            game.informPlayers(player.getLogName() +
                    " mulligans for free.");
        } else {
            game.informPlayers(player.getLogName() +
                    " mulligans down to " +
                    newHandSize +
                    (newHandSize == 1 ? " card" : " cards"));
        }
        drawHand(numCards, player, game);

        while (player.canRespond() && player.getHand().size() > newHandSize) {
            Target target = new TargetCardInHand(new FilterCard("card (" + (player.getHand().size() - newHandSize) + " more) to put on the bottom of your library"));
            player.chooseTarget(Outcome.Discard, target, null, game);
            player.putCardsOnBottomOfLibrary(new CardsImpl(target.getTargets()), game, null, true);
        }
    }

    @Override
    public void endMulligan(Game game, UUID playerId) {
    }

    @Override
    public LondonMulligan copy() {
        return new LondonMulligan(this);
    }
}
