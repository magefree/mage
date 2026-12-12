package mage.filter.predicate.card;

import mage.cards.Card;
import mage.cards.CardWithSpellOption;
import mage.cards.DoubleFacedCard;
import mage.cards.SplitCard;
import mage.cards.mock.MockCard;
import mage.constants.SubType;
import mage.constants.SuperType;
import mage.filter.predicate.Predicate;
import mage.game.Game;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Special predicate to search cards in deck editor
 *
 * @author North, JayDi85
 */
public class CardTextPredicate implements Predicate<Card> {

    private final String text;
    private final boolean inNames;
    private final boolean inTypes;
    private final boolean inRules;
    private final boolean isUnique;
    private HashMap<String, Boolean> seenCards;
    private final Pattern pattern;
    private final Matcher matcher;
    private final List<String> textTokens;

    public CardTextPredicate(String text, boolean inNames, boolean inTypes, boolean inRules, boolean isUnique) {
        this.text = text;
        this.inNames = inNames;
        this.inTypes = inTypes;
        this.inRules = inRules;
        this.isUnique = isUnique;
        this.seenCards = new HashMap<>();

        // regexp to find texts inside "xxx" like
        // "123 345" → ["123", "345"]
        // "123 345 678" → ["123", "345", "678"]
        // "123 "345 678"" → ["123", "345 678"]
        this.textTokens = new ArrayList<>();
        this.pattern = Pattern.compile("\"([^\"]*)\"|(\\S+)");
        this.matcher = this.pattern.matcher(text.toLowerCase(Locale.ENGLISH));
        while (matcher.find()) {
            if (matcher.group(1) != null) {
                // inside "xxx"
                this.textTokens.add(matcher.group(1));
            } else {
                // normal xxx
                this.textTokens.add(matcher.group(2));
            }
        }
    }

    @Override
    public boolean apply(Card input, Game game) {
        if (this.textTokens.isEmpty()) {
            return saveAndReturnUniqueFind(input);
        }

        // name: need all tokens
        if (inNames) {
            List<String> fullNames = new ArrayList<>();

            // from main
            if (input instanceof MockCard) {
                fullNames.add(((MockCard) input).getFullName(true));
            } else if (input instanceof DoubleFacedCard) {
                fullNames.add(input.getName() + MockCard.MODAL_DOUBLE_FACES_NAME_SEPARATOR + ((DoubleFacedCard) input).getRightHalfCard().getName());
            } else if (input instanceof CardWithSpellOption) {
                fullNames.add(input.getName() + MockCard.CARD_WITH_SPELL_OPTION_NAME_SEPARATOR + ((CardWithSpellOption) input).getSpellCard().getName());
            } else {
                fullNames.add(input.getName());
            }

            // from parts
            if (input.getSecondCardFace() != null) {
                fullNames.add(input.getSecondCardFace().getName());
            }
            if (input.getFlipCardName() != null) {
                fullNames.add(input.getFlipCardName());
            }
            if (input.getMeldsToCard() != null) {
                fullNames.add(input.getMeldsToCard().getName());
            }

            // result
            if (textHasTokens(String.join("@", fullNames), true)) {
                return saveAndReturnUniqueFind(input);
            }
        }

        // rules: need all tokens
        if (inRules) {
            // from main
            List<String> fullRules = new ArrayList<>(input.getRules(game));

            // from parts
            if (input instanceof SplitCard) {
                fullRules.addAll(((SplitCard) input).getLeftHalfCard().getRules(game));
                fullRules.addAll(((SplitCard) input).getRightHalfCard().getRules(game));
            } else if (input instanceof DoubleFacedCard) {
                fullRules.addAll(((DoubleFacedCard) input).getLeftHalfCard().getRules(game));
                fullRules.addAll(((DoubleFacedCard) input).getRightHalfCard().getRules(game));
            } else if (input instanceof CardWithSpellOption) {
                fullRules.addAll(((CardWithSpellOption) input).getSpellCard().getRules(game));
            } else if (input.getSecondCardFace() != null) {
                fullRules.addAll(input.getSecondCardFace().getRules(game));
            }
            if (input.getMeldsToCard() != null) {
                fullRules.addAll(input.getMeldsToCard().getRules(game));
            }

            // result
            if (textHasTokens(String.join("@", fullRules), true)) {
                return saveAndReturnUniqueFind(input);
            }
        }

        // types: need all tokens
        if (inTypes) {
            List<String> fullTypes = new ArrayList<>();

            // from main
            addTypes(input, game, fullTypes);

            // from parts
            if (input instanceof SplitCard) {
                addTypes(((SplitCard) input).getLeftHalfCard(), game, fullTypes);
                addTypes(((SplitCard) input).getRightHalfCard(), game, fullTypes);
            } else if (input instanceof DoubleFacedCard) {
                addTypes(((DoubleFacedCard) input).getLeftHalfCard(), game, fullTypes);
                addTypes(((DoubleFacedCard) input).getRightHalfCard(), game, fullTypes);
            } else if (input instanceof CardWithSpellOption) {
                addTypes(((CardWithSpellOption) input).getSpellCard(), game, fullTypes);
            } else if (input.getSecondCardFace() != null) {
                addTypes(input.getSecondCardFace(), game, fullTypes);
            }
            if (input.getMeldsToCard() != null) {
                addTypes(input.getMeldsToCard(), game, fullTypes);
            }

            // result
            if (textHasTokens(String.join("@", fullTypes), true)) {
                return saveAndReturnUniqueFind(input);
            }
        }

        // not found
        return false;
    }

    private static void addTypes(Card card, Game game, List<String> target) {
        for (SubType subType : card.getSubtype(game)) {
            target.add(subType.toString());
        }
        for (SuperType superType : card.getSuperType(game)) {
            target.add(superType.toString());
        }
    }

    private boolean saveAndReturnUniqueFind(Card card) {
        if (isUnique) {
            boolean found = !seenCards.containsKey(card.getName());
            seenCards.put(card.getName(), true);
            return found;
        } else {
            return true;
        }
    }

    private boolean textHasTokens(String text, boolean needAllTokens) {
        String searchingText = text + "@" + text.replace(", ", " ");
        searchingText += "@" + searchingText.toLowerCase(Locale.ENGLISH);

        boolean found = false;
        for (String token : this.textTokens) {
            if (searchingText.contains(token)) {
                found = true;
                if (!needAllTokens) {
                    break;
                }
            } else {
                if (needAllTokens) {
                    found = false;
                    break;
                }
            }
        }

        return found;
    }

    @Override
    public String toString() {
        return "CardText(" + text + ')';
    }
}
