package org.mage.plugins.card.images.wizard.diag;

import org.mage.plugins.card.images.CardDownloadData;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Images: immutable summary report produced by DeckImagesChecker across one or more decks
 * <p>
 * Provides:
 * - checked deck names and any non-fatal deck-file import warnings
 * - sorted DeckImageCheckEntry rows (deck error -> broken -> missing -> not in DB -> OK)
 * - counts and helper returning downloadable CardDownloadData items for DownloadPicturesService
 *
 * @author JayDi85
 */
public final class DeckImageCheckReport {

    private final List<String> deckNames;
    private final List<String> importWarnings;
    private final List<DeckImageCheckEntry> entries;
    private final int unrecognizedDeckCount;
    private final int missingCount;
    private final int brokenCount;
    private final int notInDbCount;
    private final int okCount;
    private final long elapsedMillis;

    public DeckImageCheckReport(List<String> deckNames,
                                List<String> importWarnings,
                                List<DeckImageCheckEntry> entries,
                                long elapsedMillis) {
        this.deckNames = deckNames == null
                ? Collections.emptyList()
                : Collections.unmodifiableList(new ArrayList<>(deckNames));
        this.importWarnings = importWarnings == null
                ? Collections.emptyList()
                : Collections.unmodifiableList(new ArrayList<>(importWarnings));
        this.entries = entries == null
                ? Collections.emptyList()
                : Collections.unmodifiableList(new ArrayList<>(entries));
        this.elapsedMillis = Math.max(0L, elapsedMillis);

        int unrecognizedDecks = 0;
        int missing = 0;
        int broken = 0;
        int notInDb = 0;
        int ok = 0;
        for (DeckImageCheckEntry entry : this.entries) {
            switch (entry.getStatus()) {
                case UNRECOGNIZED_DECK:
                    unrecognizedDecks++;
                    break;
                case MISSING_IMAGE:
                    missing++;
                    break;
                case BROKEN_IMAGE:
                    broken++;
                    break;
                case MISSING_IN_DB:
                    notInDb++;
                    break;
                case OK:
                default:
                    ok++;
                    break;
            }
        }
        this.unrecognizedDeckCount = unrecognizedDecks;
        this.missingCount = missing;
        this.brokenCount = broken;
        this.notInDbCount = notInDb;
        this.okCount = ok;
    }

    public List<String> getDeckNames() {
        return deckNames;
    }

    public List<String> getImportWarnings() {
        return importWarnings;
    }

    public List<DeckImageCheckEntry> getEntries() {
        return entries;
    }

    public int getTotalUniqueImages() {
        return missingCount + brokenCount + notInDbCount + okCount;
    }

    public int getUnrecognizedDeckCount() {
        return unrecognizedDeckCount;
    }

    public boolean hasProblems() {
        return unrecognizedDeckCount > 0 || brokenCount > 0 || missingCount > 0 || notInDbCount > 0;
    }

    public int getMissingCount() {
        return missingCount;
    }

    public int getBrokenCount() {
        return brokenCount;
    }

    public int getNotInDbCount() {
        return notInDbCount;
    }

    public int getOkCount() {
        return okCount;
    }

    public int getDownloadableCount() {
        return missingCount + brokenCount;
    }

    public long getElapsedMillis() {
        return elapsedMillis;
    }

    public List<CardDownloadData> getDownloadableCards() {
        List<CardDownloadData> result = new ArrayList<>();
        for (DeckImageCheckEntry entry : entries) {
            if (entry.isDownloadable()) {
                CardDownloadData data = entry.getDownloadData();
                if (data != null) {
                    result.add(data);
                }
            }
        }
        return result;
    }
}
