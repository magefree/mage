
package mage.deck;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.*;

import org.apache.log4j.Logger;
import com.google.gson.Gson;

import mage.cards.repository.CardInfo;
import mage.cards.repository.CardRepository;
import mage.cards.decks.Deck;
import mage.cards.decks.DeckValidator;
import mage.cards.decks.DeckValidatorErrorType;

/**
 * @author thebear132
 *
 * WorldShaper - worldshaper.online
 */
public class WorldShaper extends DeckValidator {

    private static final Logger logger = Logger.getLogger(WorldShaper.class);
    private static final String RULES_FILE = "/WorldShaper/format-rules.json";

    private final Rules formatRules;
    private final Set<String> coreSets = new HashSet<>();
    private final Map<String, Set<String>> worldSets = new HashMap<>();

    public WorldShaper() {
        super("WorldShaper", null);
        formatRules = loadRules();

        for (CoreSet set : formatRules.core_sets) {
            coreSets.add(set.code.toUpperCase(Locale.ROOT));
        }

        for (World world : formatRules.worlds) {
            worldSets.put(world.name, getSetCodes(world.sets));
        }

        logger.debug("Loaded WorldShaper rules: " + formatRules.worlds.size()
                + " worlds, " + coreSets.size() + " core sets");
    }

    private Rules loadRules() {
        try (InputStream input = WorldShaper.class.getResourceAsStream(RULES_FILE)) {
            if (input == null) {
                throw new IllegalStateException("Could not find " + RULES_FILE);
            }

            try (InputStreamReader reader = new InputStreamReader(input, StandardCharsets.UTF_8)) {
                Rules rules = new Gson().fromJson(reader, Rules.class);

                if (rules == null || rules.core_sets == null
                        || rules.coresets_banned == null
                        || rules.worlds == null || rules.worlds.isEmpty()) {
                    throw new IllegalStateException("Invalid WorldShaper rules file");
                }

                for (World world : rules.worlds) {
                    if (world.name == null || world.sets == null
                            || world.sets.isEmpty() || world.core_set_slots < 0) {
                        throw new IllegalStateException("Invalid world definition in rules file");
                    }
                }

                return rules;
            }
        } catch (Exception e) {
            logger.error("Failed to load WorldShaper rules", e);
            throw new RuntimeException("Failed to load WorldShaper rules", e);
        }
    }

    @Override
    public int getDeckMinSize() {
        return 60;
    }

    @Override
    public int getSideboardMinSize() {
        return 0;
    }

    @Override
    public boolean validate(Deck deck) {
        errorsList.clear();

        int mainSize = deck.getMaindeckCards().size();
        int sideSize = deck.getSideboard().size();

        logger.debug("Validating WorldShaper deck: " + mainSize
                + " main deck cards, " + sideSize + " sideboard cards");

        List<String> baseErrors = new ArrayList<>();

        if (mainSize < getDeckMinSize()) {
            baseErrors.add("Main deck must contain at least 60 cards (has " + mainSize + ")");
        }
        if (sideSize > 15) {
            baseErrors.add("Sideboard must contain no more than 15 cards (has " + sideSize + ")");
        }

        // Count copies across main deck and sideboard.
        Map<String, Integer> counts = new HashMap<>();
        countCards(counts, deck.getMaindeckCards());
        countCards(counts, deck.getSideboard());

        // Look up printings once per unique non-basic card.
        Map<String, Set<String>> printingSets = new HashMap<>();
        for (String name : counts.keySet()) {
            if (!ALL_BASIC_LAND_NAMES.contains(name)) {
                printingSets.put(name, getPrintingSetCodes(name));
            }
        }

        World bestWorld = null;
        List<String> bestErrors = null;

        for (World world : formatRules.worlds) {
            List<String> errors = validateWorld(
                    world, counts, printingSets, worldSets.get(world.name)
            );

            if (errors.isEmpty()) {
                bestWorld = world;
                bestErrors = errors;
                break;
            }

            // Keep the world with the fewest rule violations.
            if (bestErrors == null || errors.size() < bestErrors.size()) {
                bestWorld = world;
                bestErrors = errors;
            }
        }

        for (String error : baseErrors) {
            addError(DeckValidatorErrorType.DECK_SIZE, "Deck", error);
        }

        if (bestErrors != null) {
            for (String error : bestErrors) {
                addError(DeckValidatorErrorType.OTHER, bestWorld.name, error);
            }
        }

        boolean valid = baseErrors.isEmpty()
                && bestErrors != null && bestErrors.isEmpty();

        if (valid) {
            logger.debug("WorldShaper deck is legal in " + bestWorld.name);
        } else {
            logger.debug("WorldShaper deck is illegal. Closest world: "
                    + (bestWorld != null ? bestWorld.name : "none")
                    + ", rule violations: " + (bestErrors != null ? bestErrors.size() : 0)
                    + ", deck-size violations: " + baseErrors.size());
        }

        return valid;
    }

    private List<String> validateWorld(
            World world,
            Map<String, Integer> counts,
            Map<String, Set<String>> printingSets,
            Set<String> allowedWorldSets) {

        List<String> errors = new ArrayList<>();
        int coreCardsUsed = 0;

        for (Map.Entry<String, Integer> entry : counts.entrySet()) {
            String name = entry.getKey();
            int quantity = entry.getValue();

            // Apply all copy limits.
            int maxCopies = getMaxCopies(name, 4);

            if (world.banned_restricted != null && world.banned_restricted.containsKey(name)) {
                maxCopies = Math.min(maxCopies, world.banned_restricted.get(name));
            }
            if (formatRules.coresets_banned.containsKey(name)) {
                maxCopies = Math.min(maxCopies, formatRules.coresets_banned.get(name));
            }

            if (quantity > maxCopies) {
                errors.add(name + ": maximum " + maxCopies + " copies, found " + quantity);
            }

            // Basic lands are always legal and use no core slots.
            if (ALL_BASIC_LAND_NAMES.contains(name)) {
                continue;
            }

            Set<String> sets = printingSets.getOrDefault(name, Collections.emptySet());

            // World cards take precedence over core-set cards.
            if (!Collections.disjoint(sets, allowedWorldSets)) {
                continue;
            }

            // Core-set cards use one slot per copy.
            if (!Collections.disjoint(sets, coreSets)) {
                coreCardsUsed += quantity;
                continue;
            }

            errors.add(name + ": not printed in this world or a core set");
        }

        if (coreCardsUsed > world.core_set_slots) {
            errors.add("Core-set slots exceeded: " + coreCardsUsed
                    + " used, maximum " + world.core_set_slots);
        }

        return errors;
    }

    private Set<String> getPrintingSetCodes(String cardName) {
        Set<String> result = new HashSet<>();
        List<CardInfo> printings = CardRepository.instance.findCards(cardName);

        if (printings != null) {
            for (CardInfo printing : printings) {
                String code = printing.getSetCode();
                if (code != null) {
                    result.add(code.toUpperCase(Locale.ROOT));
                }
            }
        }

        return result;
    }

    private Set<String> getSetCodes(List<CoreSet> sets) {
        Set<String> result = new HashSet<>();

        for (CoreSet set : sets) {
            result.add(set.code.toUpperCase(Locale.ROOT));
        }

        return result;
    }

    // JSON data classes

    private static class Rules {
        List<CoreSet> core_sets;
        Map<String, Integer> coresets_banned;
        List<World> worlds;
    }

    private static class CoreSet {
        String code;
        String name;
    }

    private static class World {
        String name;
        List<CoreSet> sets;
        int core_set_slots;
        Map<String, Integer> banned_restricted;
    }
}
