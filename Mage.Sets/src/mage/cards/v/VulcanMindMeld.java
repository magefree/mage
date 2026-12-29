package mage.cards.v;

import mage.Mana;
import mage.abilities.Ability;
import mage.abilities.effects.OneShotEffect;
import mage.abilities.effects.common.asthought.MayLookAtTargetCardEffect;
import mage.cards.Card;
import mage.cards.CardImpl;
import mage.cards.CardSetInfo;
import mage.cards.Cards;
import mage.cards.CardsImpl;
import mage.constants.CardType;
import mage.constants.Duration;
import mage.constants.Zone;
import mage.constants.Outcome;
import mage.game.ExileZone;
import mage.game.Game;
import mage.game.ZoneChangeInfo;
import mage.game.ZonesHandler;
import mage.game.events.ZoneChangeEvent;
import mage.players.Player;
import mage.target.common.TargetOpponent;
import mage.target.targetpointer.FixedTarget;
import mage.util.CardUtil;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public final class VulcanMindMeld extends CardImpl {

    public VulcanMindMeld(UUID ownerId, CardSetInfo setInfo) {
        super(ownerId, setInfo, new CardType[]{CardType.SORCERY}, "{U}");

        // Target opponent looks at the top card of your library, then exiles it face down. You look at the top two cards of their library, then exile them face down. For each card exiled this way, the player who exiled it may play it for as long as it remains exiled. Mana of any type can be spent to cast spells this way.
        this.getSpellAbility().addTarget(new TargetOpponent());
        this.getSpellAbility().addEffect(new VulcanMindMeldEffect());
    }

    private VulcanMindMeld(final VulcanMindMeld card) {
        super(card);
    }

    @Override
    public VulcanMindMeld copy() {
        return new VulcanMindMeld(this);
    }
}

class VulcanMindMeldEffect extends OneShotEffect {

    VulcanMindMeldEffect() {
        super(Outcome.Benefit);
        staticText = "Target opponent looks at the top card of your library, then exiles it face down. "
                + "You look at the top two cards of their library, then exile them face down. For each card exiled "
                + "this way, the player who exiled it may play it for as long as it remains exiled. "
                + "Mana of any type can be spent to cast spells this way";
    }

    private VulcanMindMeldEffect(final VulcanMindMeldEffect effect) {
        super(effect);
    }

    @Override
    public VulcanMindMeldEffect copy() {
        return new VulcanMindMeldEffect(this);
    }

    @Override
    public boolean apply(Game game, Ability source) {
        Player controller = game.getPlayer(source.getControllerId());
        Player opponent = game.getPlayer(getTargetPointer().getFirst(game, source));
        if (controller == null || opponent == null) {
            return false;
        }
        exile(game, source, opponent, controller, 1);
        exile(game, source, controller, opponent, 2);
        return true;
    }

    private void exile(Game game, Ability source, Player viewer, Player owner, int count) {
        Cards cards = new CardsImpl(owner.getLibrary().getTopCards(game, count));
        if (cards.isEmpty()) {
            return;
        }
        viewer.lookAtCards(source, "Vulcan Mind-Meld", cards, game);
        UUID exileZone = CardUtil.getExileZoneId(game, source.getSourceId(), source.getStackMomentSourceZCC());
        List<ZoneChangeInfo> moves = new ArrayList<>();
        for (Card card : cards.getCards(game)) {
            ZoneChangeEvent event = new ZoneChangeEvent(card.getId(), source, owner.getId(), Zone.LIBRARY, Zone.EXILED);
            moves.add(new ZoneChangeInfo.Exile(event, true, exileZone, "Vulcan Mind-Meld"));
        }
        ZonesHandler.moveCards(moves, source, game);
        ExileZone exiled = game.getExile().getExileZone(exileZone);
        for (Card card : cards.getCards(game)) {
            if (exiled != null && exiled.contains(card.getId())) {
                CardUtil.makeCardPlayable(game, source, card, false, Duration.Custom, true, viewer.getId(), null);
                game.addEffect(new MayLookAtTargetCardEffect(viewer.getId())
                        .setTargetPointer(new FixedTarget(card, game)), source);
            } else if (game.getState().getZone(card.getId()) == Zone.LIBRARY) {
                card.setFaceDown(false, game);
            }
        }
    }
}
