package mage.cards.p;

import mage.MageInt;
import mage.abilities.Ability;
import mage.abilities.common.SimpleStaticAbility;
import mage.abilities.effects.ReplacementEffectImpl;
import mage.cards.Card;
import mage.cards.CardImpl;
import mage.cards.CardSetInfo;
import mage.cards.Cards;
import mage.cards.CardsImpl;
import mage.choices.Choice;
import mage.choices.ChoiceImpl;
import mage.constants.CardType;
import mage.constants.Duration;
import mage.constants.Outcome;
import mage.constants.SubType;
import mage.constants.SuperType;
import mage.constants.Zone;
import mage.game.Game;
import mage.game.events.GameEvent;
import mage.players.Player;

import java.util.Arrays;
import java.util.HashSet;
import java.util.UUID;

public final class PavelChekovFirstPosting extends CardImpl {

    public PavelChekovFirstPosting(UUID ownerId, CardSetInfo setInfo) {
        super(ownerId, setInfo, new CardType[]{CardType.CREATURE}, "{2}{G}{U}");
        this.supertype.add(SuperType.LEGENDARY);
        this.addSubType(SubType.HUMAN, SubType.PILOT);
        this.power = new MageInt(1);
        this.toughness = new MageInt(4);

        // If you would draw a card, you may instead choose land or nonland and reveal cards from the top of your library until you reveal a card of the chosen kind. Put that card into your hand and put all other cards revealed this way on the bottom of your library in a random order.
        this.addAbility(new SimpleStaticAbility(new ChekovDrawReplacement()));
    }

    private PavelChekovFirstPosting(final PavelChekovFirstPosting card) {
        super(card);
    }

    @Override
    public PavelChekovFirstPosting copy() {
        return new PavelChekovFirstPosting(this);
    }
}

final class ChekovDrawReplacement extends ReplacementEffectImpl {

    ChekovDrawReplacement() {
        super(Duration.WhileOnBattlefield, Outcome.DrawCard);
        staticText = "If you would draw a card, you may instead choose land or nonland and reveal cards from the top of "
                + "your library until you reveal a card of the chosen kind. Put that card into your hand and put all "
                + "other cards revealed this way on the bottom of your library in a random order";
    }

    private ChekovDrawReplacement(final ChekovDrawReplacement effect) {
        super(effect);
    }

    @Override
    public boolean checksEventType(GameEvent event, Game game) {
        return event.getType() == GameEvent.EventType.DRAW_CARD;
    }

    @Override
    public boolean applies(GameEvent event, Ability source, Game game) {
        return source.isControlledBy(event.getPlayerId());
    }

    @Override
    public boolean replaceEvent(GameEvent event, Ability source, Game game) {
        Player player = game.getPlayer(event.getPlayerId());
        if (player == null || !player.chooseUse(outcome, "Replace this draw with Chekov's ability?", source, game)) {
            return false;
        }
        Choice choice = new ChoiceImpl(true);
        choice.setMessage("Choose land or nonland");
        choice.setChoices(new HashSet<>(Arrays.asList("Land", "Nonland")));
        player.choose(outcome, choice, game);
        boolean land = "Land".equals(choice.getChoice());
        Cards revealed = new CardsImpl();
        Card matching = null;
        for (Card card : player.getLibrary().getCards(game)) {
            revealed.add(card);
            if (card.isLand(game) == land) {
                matching = card;
                break;
            }
        }
        player.revealCards(source, revealed, game);
        if (matching != null) {
            revealed.remove(matching);
            player.moveCards(matching, Zone.HAND, source, game);
        }
        player.putCardsOnBottomOfLibrary(revealed, game, source, false);
        return true;
    }

    @Override
    public ChekovDrawReplacement copy() {
        return new ChekovDrawReplacement(this);
    }
}
