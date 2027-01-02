package org.mage.plugins.card.images.wizard.diag;

import org.mage.plugins.card.images.CardDownloadData;

import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Locale;
import java.util.Set;

/**
 * Images: single unique card/face image status entry produced by DeckImagesChecker
 * <p>
 * Maps directly to a row in CheckDeckImagesDialog:
 * - status: UNRECOGNIZED_DECK, BROKEN_IMAGE, MISSING_IMAGE, MISSING_IN_DB, or OK
 * - deduplicated card identity (name, setCode, cardNumber, optional faceLabel for back/flip/meld sides)
 * - list of deck names referencing this card printing (or the unrecognized deck filename)
 * - optional CardDownloadData ready to hand directly to DownloadPicturesService.startDownloadForCards(...)
 *
 * @author JayDi85
 */
public final class DeckImageCheckEntry {

    /**
     * Images: local image health state for a single deck card face
     */
    public enum Status {
        UNRECOGNIZED_DECK("Deck error", "DECK ERR", 0),
        BROKEN_IMAGE("Broken", "BROKEN", 1),
        MISSING_IMAGE("Missing", "MISSING", 2),
        MISSING_IN_DB("Not in DB", "NO DB", 3),
        OK("OK", "OK", 4);

        private final String displayName;
        private final String badgeText;
        private final int sortPriority;

        Status(String displayName, String badgeText, int sortPriority) {
            this.displayName = displayName;
            this.badgeText = badgeText;
            this.sortPriority = sortPriority;
        }

        public String getDisplayName() {
            return displayName;
        }

        public String getBadgeText() {
            return badgeText;
        }

        public int getSortPriority() {
            return sortPriority;
        }
    }

    private final String cardName;
    private final String setCode;
    private final String cardNumber;
    private final String faceLabel;
    private final Status status;
    private final String details;
    private final String imagePath;
    private final Set<String> deckNames;
    private final CardDownloadData downloadData;
    private String searchHaystackLower;

    public DeckImageCheckEntry(String cardName,
                               String setCode,
                               String cardNumber,
                               String faceLabel,
                               Status status,
                               String details,
                               String imagePath,
                               Set<String> deckNames,
                               CardDownloadData downloadData) {
        this.cardName = cardName == null ? "" : cardName;
        this.setCode = setCode == null ? "" : setCode;
        this.cardNumber = cardNumber == null ? "" : cardNumber;
        this.faceLabel = faceLabel == null ? "" : faceLabel;
        this.status = status == null ? Status.MISSING_IMAGE : status;
        this.details = details == null ? "" : details;
        this.imagePath = imagePath == null ? "" : imagePath;
        this.deckNames = deckNames == null
                ? Collections.emptySet()
                : Collections.unmodifiableSet(new LinkedHashSet<>(deckNames));
        this.downloadData = downloadData == null ? null : new CardDownloadData(downloadData);
    }

    public String getCardName() {
        return cardName;
    }

    public String getSetCode() {
        return setCode;
    }

    public String getCardNumber() {
        return cardNumber;
    }

    public String getSetAndNumberDisplay() {
        if (setCode.isEmpty() && cardNumber.isEmpty()) {
            return "-";
        }
        if (cardNumber.isEmpty() || "0".equals(cardNumber)) {
            return setCode;
        }
        if (setCode.isEmpty()) {
            return "#" + cardNumber;
        }
        return setCode + " #" + cardNumber;
    }

    public String getFaceLabel() {
        return faceLabel;
    }

    public Status getStatus() {
        return status;
    }

    public String getDetails() {
        return details;
    }

    public String getImagePath() {
        return imagePath;
    }

    public Set<String> getDeckNames() {
        return deckNames;
    }

    public String getDeckNamesDisplay() {
        return String.join(", ", deckNames);
    }

    public CardDownloadData getDownloadData() {
        return downloadData == null ? null : new CardDownloadData(downloadData);
    }

    public boolean isDownloadable() {
        return downloadData != null && (status == Status.MISSING_IMAGE || status == Status.BROKEN_IMAGE);
    }

    public boolean isProblem() {
        return status != Status.OK;
    }

    /**
     * Returns a lazily cached lowercase concatenation of all searchable table columns and details for fast live filtering.
     * Excludes local filesystem paths (imagePath) so queries do not spuriously match install, user, or temp directories.
     */
    public String getSearchHaystackLower() {
        String cached = this.searchHaystackLower;
        if (cached == null) {
            cached = (cardName + " "
                    + setCode + " "
                    + cardNumber + " "
                    + getSetAndNumberDisplay() + " "
                    + status.getDisplayName() + " "
                    + status.getBadgeText() + " "
                    + faceLabel + " "
                    + getDeckNamesDisplay() + " "
                    + details).toLowerCase(Locale.ENGLISH);
            this.searchHaystackLower = cached;
        }
        return cached;
    }
}
