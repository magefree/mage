package mage.cards.decks.importer;

import com.google.common.collect.ImmutableMap;
import mage.cards.decks.CardNameUtil;
import mage.cards.decks.DeckCardInfo;
import mage.cards.decks.DeckCardLists;
import mage.cards.repository.CardInfo;

import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Deck import: MTGA official app
 */
public class MtgaImporter extends PlainTextDeckImporter {

    private static final Map<String, String> SET_REMAPPING = ImmutableMap.of("DAR", "DOM");

    // example:
    // 4 Accumulated Knowledge (A25) 40
    // 4 Accumulated Knowledge
    public static final Pattern MTGA_PATTERN = Pattern.compile(
            "(\\p{Digit}+)" +
                    "\\p{javaWhitespace}+" +
                    "(" + CardNameUtil.CARD_NAME_PATTERN.pattern() + ")" +
                    "(?:\\p{javaWhitespace}+\\()?" +
                    "(\\p{Alnum}+)?" +
                    "(?:\\)\\p{javaWhitespace}+)?" +
                    "(\\p{Graph}+)?");

    private final CardLookup lookup = getCardLookup();
    private boolean sideboard = false;

    @Override
    protected void readLine(String line, DeckCardLists deckList, FixedInfo fixedInfo) {

        // for moxfield: 2 Emrakul, the Exigent Doom (FRA) 403 *F*
        line = line.replace(" *F*", "").trim();

        // for deckstats: //Commander, //Main, //Sideboard, //Maybeboard
        boolean isComment = line.startsWith("//");
        String sectionLine = isComment ? line.substring(2).trim() : line;
        String lowerLine = sectionLine.toLowerCase(Locale.ENGLISH);

        // for mtga / archidekt / deckstats: Deck, Mainboard, //Main
        if (lowerLine.matches("(deck|main|mainboard)(:.*)?")) {
            sideboard = false;
            return;
        }

        // for mtga / moxfield / archidekt / deckstats: Commander, Sideboard, SIDEBOARD:, Maybeboard, //Commander
        if (lowerLine.matches("(sideboard|commander|maybeboard)(:.*)?")) {
            sideboard = true;
            return;
        }

        if (isComment) {
            return;
        }

        if (lowerLine.isEmpty()) {
            sideboard = true;
            return;
        }

        Matcher pattern = MTGA_PATTERN.matcher(CardNameUtil.normalizeCardName(line));

        if (!pattern.matches()) {
            sbMessage.append("Error reading '").append(line).append("'\n");
            return;
        }

        CardInfo found;
        int count = Integer.parseInt(pattern.group(1));
        String name = pattern.group(2);
        if (pattern.group(3) != null) {
            String set = SET_REMAPPING.getOrDefault(pattern.group(3), pattern.group(3));
            String cardNumber = pattern.groupCount() >= 4 ? pattern.group(4) : null;
            found = lookup.lookupCardInfo(name, set, cardNumber);
        } else {
            found = lookup.lookupCardInfo(name, null, null);
        }

        if (found == null) {
            sbMessage.append("Could not find card for '").append(line).append("'\n");
            return;
        }

        DeckCardInfo.makeSureCardAmountFine(count, found.getName());

        List<DeckCardInfo> zone = sideboard ? deckList.getSideboard() : deckList.getCards();
        DeckCardInfo deckCardInfo = new DeckCardInfo(found.getName(), found.getCardNumber(), found.getSetCode());
        zone.addAll(Collections.nCopies(count, deckCardInfo.copy()));
    }

    public static boolean isMTGA(String data) {
        // examples:
        // 4 Accumulated Knowledge (A25) 40
        // 4 Accumulated Knowledge
        // Deck
        // Commander
        // Mainboard - extra mark for archidekt.com
        // Sideboard - extra mark for archidekt.com
        // Maybeboard - extra mark for archidekt.com

        if (data == null || data.isEmpty()) {
            return false;
        }
        boolean checkedHeader = false;
        for (String rawLine : data.split("\\R")) {
            String line = rawLine.trim();
            if (line.isEmpty() || line.startsWith("//")) {
                continue;
            }
            if (!checkedHeader) {
                checkedHeader = true;
                String firstLineLower = line.toLowerCase(Locale.ENGLISH);
                // for mtga / archidekt / moxfield: Deck, Commander, Mainboard, Sideboard, SIDEBOARD:, Maybeboard
                // (exact section word so card names like "Commander's Sphere" stay plain text)
                if (firstLineLower.matches("(deck|mainboard|sideboard|commander|maybeboard)(:.*)?")) {
                    return true;
                }
            }
            // for moxfield / mtga: 2 Emrakul, the Exigent Doom (FRA) 403 *F*
            String normalizedLine = CardNameUtil.normalizeCardName(line.replace(" *F*", "").trim());
            Matcher pattern = MtgaImporter.MTGA_PATTERN.matcher(normalizedLine);
            if (pattern.matches()
                    && pattern.groupCount() >= 3
                    && pattern.group(3) != null) {
                return true;
            }
        }
        return false;
    }

}
