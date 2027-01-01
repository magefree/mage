
package mage.cards.t;

import java.util.UUID;
import mage.abilities.effects.common.RevealCardsFromLibraryUntilEffect;
import mage.cards.CardImpl;
import mage.cards.CardSetInfo;
import mage.constants.CardType;
import mage.constants.PutCards;
import mage.filter.StaticFilters;

/**
 *
 * @author North
 */
public final class TreasureHunt extends CardImpl {

    public TreasureHunt(UUID ownerId, CardSetInfo setInfo) {
        super(ownerId, setInfo, new CardType[]{CardType.SORCERY}, "{1}{U}");

        // Reveal cards from the top of your library until you reveal a nonland card, then put all cards revealed this way into your hand.
        this.getSpellAbility().addEffect(new RevealCardsFromLibraryUntilEffect(
                StaticFilters.FILTER_CARD_NON_LAND, PutCards.HAND, PutCards.HAND
        ).setText("reveal cards from the top of your library until you reveal a nonland card, "
                + "then put all cards revealed this way into your hand"));
    }

    private TreasureHunt(final TreasureHunt card) {
        super(card);
    }

    @Override
    public TreasureHunt copy() {
        return new TreasureHunt(this);
    }
}
