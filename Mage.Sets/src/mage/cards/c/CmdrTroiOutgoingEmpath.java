package mage.cards.c;

import mage.MageInt;
import mage.abilities.Ability;
import mage.abilities.common.SimpleActivatedAbility;
import mage.abilities.costs.common.TapSourceCost;
import mage.abilities.effects.OneShotEffect;
import mage.abilities.keyword.VigilanceAbility;
import mage.cards.Card;
import mage.cards.CardImpl;
import mage.cards.CardSetInfo;
import mage.constants.CardType;
import mage.constants.Outcome;
import mage.constants.SubType;
import mage.constants.SuperType;
import mage.filter.FilterOpponent;
import mage.filter.common.FilterNonlandCard;
import mage.filter.predicate.Predicate;
import mage.game.Game;
import mage.game.stack.Spell;
import mage.players.Player;
import mage.target.TargetPlayer;
import mage.target.common.TargetCardInHand;
import mage.util.CardUtil;

import java.util.UUID;

public final class CmdrTroiOutgoingEmpath extends CardImpl {

    public CmdrTroiOutgoingEmpath(UUID ownerId, CardSetInfo setInfo) {
        super(ownerId, setInfo, new CardType[]{CardType.CREATURE}, "{2}{U}{R}");
        this.supertype.add(SuperType.LEGENDARY);
        this.addSubType(SubType.BETAZOID, SubType.HUMAN, SubType.ADVISOR);
        this.power = new MageInt(3);
        this.toughness = new MageInt(3);

        // Vigilance
        this.addAbility(VigilanceAbility.getInstance());

        // {T}: Target opponent whose turn it is may cast a spell from their hand without paying its mana cost. If they do, you copy that spell. You may choose new targets for the copy. If they don't, you draw a card.
        Ability ability = new SimpleActivatedAbility(new TroiInviteEffect(), new TapSourceCost());
        FilterOpponent active = new FilterOpponent("opponent whose turn it is");
        active.add(TroiActiveOpponent.INSTANCE);
        ability.addTarget(new TargetPlayer(active));
        this.addAbility(ability);
    }

    private CmdrTroiOutgoingEmpath(final CmdrTroiOutgoingEmpath card) {
        super(card);
    }

    @Override
    public CmdrTroiOutgoingEmpath copy() {
        return new CmdrTroiOutgoingEmpath(this);
    }
}

final class TroiInviteEffect extends OneShotEffect {

    TroiInviteEffect() {
        super(Outcome.Benefit);
        staticText = "target opponent whose turn it is may cast a spell from their hand without paying its mana cost. If they do, you copy that spell. You may choose new targets for the copy. If they don't, you draw a card";
    }

    private TroiInviteEffect(final TroiInviteEffect effect) {
        super(effect);
    }

    @Override
    public boolean apply(Game game, Ability source) {
        Player opponent = game.getPlayer(getTargetPointer().getFirst(game, source));
        Player controller = game.getPlayer(source.getControllerId());
        if (opponent == null || controller == null) {
            return false;
        }
        TargetCardInHand choice = new TargetCardInHand(0, 1, new FilterNonlandCard("spell"));
        choice.withNotTarget(true);
        if (opponent.getHand().getCards(game).stream().anyMatch(card -> !card.isLand(game))
                && opponent.chooseUse(Outcome.PlayForFree, "Cast a spell from your hand without paying its mana cost?", source, game)
                && opponent.choose(outcome, choice, source, game)) {
            Card chosen = game.getCard(choice.getFirstTarget());
            if (chosen != null && CardUtil.castSingle(opponent, source, game, chosen, true, null)) {
                if (game.getStack().peek() instanceof Spell) {
                    ((Spell) game.getStack().peek()).createSingleCopy(controller.getId(), null, null, game, source, true);
                }
                return true;
            }
        }
        controller.drawCards(1, source, game);
        return true;
    }

    @Override
    public TroiInviteEffect copy() {
        return new TroiInviteEffect(this);
    }
}

enum TroiActiveOpponent implements Predicate<Player> {
    INSTANCE;

    @Override
    public boolean apply(Player player, Game game) {
        return game.isActivePlayer(player.getId());
    }
}
