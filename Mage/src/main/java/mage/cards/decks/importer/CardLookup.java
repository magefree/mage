package mage.cards.decks.importer;

import mage.cards.repository.CardCriteria;
import mage.cards.repository.CardInfo;
import mage.cards.repository.CardRepository;
import mage.util.CardUtil;

import java.util.List;
import java.util.Locale;
import java.util.Objects;

/**
 * Deck import: helper class to mock cards repository
 *
 * @author JayDi85
 */
public class CardLookup {

    public static final CardLookup instance = new CardLookup();

    public CardInfo lookupCardInfo(String name) {
        return CardRepository.instance.findPreferredCoreExpansionCard(name);
    }

    public List<CardInfo> lookupCardInfo(CardCriteria criteria) {
        // can be override to make fake lookup, e.g. for tests
        return CardRepository.instance.findCards(criteria);
    }

    public CardInfo lookupCardInfo(String name, String set, String cardNumber) {
        String normalizedSet = (set == null || set.isEmpty()) ? null : set.toUpperCase(Locale.ENGLISH);
        String normalizedNumber = (cardNumber == null || cardNumber.isEmpty()) ? null : cardNumber;

        if (normalizedSet == null && normalizedNumber == null) {
            return lookupCardInfo(name);
        }

        // 1. Exact name + set + cardNumber (also split cards: 1 Expansion // Explosion (GRN) 224)
        CardInfo res = findCardByCriteria(name, normalizedSet, normalizedNumber);

        // 2. Multi-face / adventure / omen cards stored by front face name:
        // for deckstats / arena: 1 Emeritus of Ideation // Ancestral Recall (SOS) 306
        // for deckstats / moxfield: 1 Bloodline Recollector // Ancestral Craving (FRA) 427
        String frontName = (name != null && name.contains(" // ")) ? name.split(" // ", 2)[0].trim() : null;
        if (res == null && frontName != null) {
            res = findCardByCriteria(frontName, normalizedSet, normalizedNumber);
        }

        // 3. Same set without strict collector number (when a variant number is missing in XMage)
        if (res == null && normalizedSet != null && normalizedNumber != null) {
            res = findCardByCriteria(name, normalizedSet, null);
            if (res == null && frontName != null) {
                res = findCardByCriteria(frontName, normalizedSet, null);
            }
        }

        // 4. Fallback to any available printing by name when promo/reprint set is missing in XMage:
        // for deckstats / arena: 1 Codie, Ravenous Codex (PFRA) 168p
        if (res == null) {
            res = lookupCardInfo(name);
        }

        return res;
    }

    private CardInfo findCardByCriteria(String name, String set, String cardNumber) {
        CardCriteria cardCriteria = new CardCriteria();
        cardCriteria.name(name);
        if (set != null) {
            cardCriteria.setCodes(set);
        }
        if (cardNumber != null) {
            int intCardNumber = CardUtil.parseCardNumberAsInt(cardNumber);
            cardCriteria.minCardNumber(intCardNumber);
            cardCriteria.maxCardNumber(intCardNumber);
        }
        List<CardInfo> foundCards = lookupCardInfo(cardCriteria);

        CardInfo res = null;

        // if possible then use strict card number
        if (cardNumber != null) {
            res = foundCards.stream().filter(c -> Objects.equals(c.getCardNumber(), cardNumber)).findAny().orElse(null);
        }

        if (res == null) {
            res = foundCards.stream().findAny().orElse(null);
        }

        return res;
    }

}
