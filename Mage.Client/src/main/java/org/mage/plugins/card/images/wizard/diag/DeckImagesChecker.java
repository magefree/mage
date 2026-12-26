package org.mage.plugins.card.images.wizard.diag;

import mage.cards.decks.CardNameUtil;
import mage.cards.decks.Deck;
import mage.cards.decks.DeckCardInfo;
import mage.cards.decks.DeckCardLists;
import mage.cards.decks.importer.DeckImporter;
import mage.cards.decks.importer.MtgaImporter;
import mage.cards.repository.CardCriteria;
import mage.cards.repository.CardInfo;
import mage.cards.repository.CardRepository;
import org.apache.log4j.Logger;
import org.mage.plugins.card.images.CardDownloadData;
import org.mage.plugins.card.images.DownloadPicturesService;
import org.mage.plugins.card.images.ImageFormat;
import org.mage.plugins.card.images.storage.ImageStorage;
import org.mage.plugins.card.images.wizard.plans.ImageCollectionUtilityFiles;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.BooleanSupplier;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Images: checks one or more XMage decks against CardRepository and the active ImageStorage
 * <p>
 * Support:
 * - accepts all Deck Editor deck formats (.dck, .dck_info, .txt, .dec, .mwdeck, .dek, .cod, .o8d, .json, .draft, .mtga),
 *   in-memory Deck objects, or DeckCardLists maps (including MTGA/Moxfield text lists saved as .txt)
 * - reports unrecognized, unreadable, or empty deck files directly as UNRECOGNIZED_DECK table rows
 * - checks both mainboard and sideboard, expanding DFC back faces, flip faces, and meld results via DownloadPicturesService.buildDownloadCatalog
 * - deduplicates raw deck cards across decks before querying CardRepository
 * - inspects local ImageStorage for missing files, 0-byte files, and corrupt/truncated payloads (ImageFormat.hasValidStructure + full decode under 5 KB)
 * - emits throttled live progress callbacks across file loading, DB resolution, and image inspection
 * - mirrors a concise summary (counts + at most 1 example missing/broken/unrecognized item) to client LOGGER
 *
 * @author JayDi85
 */
public final class DeckImagesChecker {

    public static final String[] SUPPORTED_DECK_EXTENSIONS = {
            "dck", "dck_info", "txt", "dec", "mwdeck", "dek", "cod", "o8d", "json", "draft", "mtga"
    };

    private static final Logger LOGGER = Logger.getLogger(DeckImagesChecker.class);
    private static final long SMALL_FILE_DECODE_THRESHOLD_BYTES = 5L * 1024L;
    private static final long PROGRESS_THROTTLE_MS = 100L;
    private static final int MTGA_DETECT_MAX_BYTES = 64 * 1024;
    private static final Pattern DCK_CARD_LINE_PATTERN = Pattern.compile("(SB:)?\\s*(\\d+)\\s*\\[([^]:]+):([^]:]+)\\]\\s*(.*)\\s*$");

    /**
     * Images: injectable CardInfo resolver allowing offline unit tests without the H2 card database
     */
    public interface CardInfoResolver {
        CardInfo findCard(String setCode, String cardNumber, String cardName);

        CardInfo findMeldResult(String meldCardName, String preferredSetCode);
    }

    /**
     * Images: live progress callback during deck loading, DB resolution, and local image inspection
     */
    @FunctionalInterface
    public interface ProgressListener {
        void onProgress(int percent, String statusText);
    }

    /**
     * Images: injectable deck file importer allowing offline tests of non-.dck DeckImporter formats
     */
    @FunctionalInterface
    public interface DeckFileImporter {
        DeckCardLists importFile(Path file, StringBuilder errors) throws IOException;
    }

    private final CardInfoResolver cardResolver;
    private final DeckFileImporter deckFileImporter;

    public DeckImagesChecker() {
        this(createRepositoryResolver(), createDefaultDeckFileImporter());
    }

    public DeckImagesChecker(CardInfoResolver cardResolver) {
        this(cardResolver, createDefaultDeckFileImporter());
    }

    public DeckImagesChecker(CardInfoResolver cardResolver, DeckFileImporter deckFileImporter) {
        this.cardResolver = cardResolver != null ? cardResolver : createRepositoryResolver();
        this.deckFileImporter = deckFileImporter != null ? deckFileImporter : createDefaultDeckFileImporter();
    }

    public static String getSupportedFormatsDisplay() {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < SUPPORTED_DECK_EXTENSIONS.length; i++) {
            if (i > 0) {
                sb.append(", ");
            }
            sb.append("*.").append(SUPPORTED_DECK_EXTENSIONS[i]);
        }
        return sb.toString();
    }

    public static boolean isSupportedDeckExtension(String fileName) {
        String ext = extractExtension(fileName);
        if (ext.isEmpty()) {
            return false;
        }
        for (String supported : SUPPORTED_DECK_EXTENSIONS) {
            if (supported.equalsIgnoreCase(ext)) {
                return true;
            }
        }
        return false;
    }

    public static DeckFileImporter createDefaultDeckFileImporter() {
        return (file, errors) -> {
            String displayName = file.getFileName() != null ? file.getFileName().toString() : file.toString();
            String ext = extractExtension(displayName);
            if ("dck".equals(ext) || "dck_info".equals(ext)) {
                return parseDckRaw(file);
            }
            if (!isSupportedDeckExtension(displayName)) {
                if (errors != null) {
                    errors.append("Unsupported deck file format (supported: ")
                            .append(getSupportedFormatsDisplay())
                            .append(").");
                }
                return null;
            }

            String absPath = file.toAbsolutePath().toString();
            if ("txt".equals(ext)) {
                // Auto-detect MTGA/Moxfield text exports saved with .txt extension (matching DeckImportClipboardDialog)
                String sample = readTextPrefixSafely(file, MTGA_DETECT_MAX_BYTES);
                if (sample != null && MtgaImporter.isMTGA(sample)) {
                    StringBuilder mtgaErrors = new StringBuilder();
                    DeckCardLists mtgaLists = new MtgaImporter().importDeck(absPath, mtgaErrors, false);
                    if (mtgaLists != null && (!mtgaLists.getCards().isEmpty() || !mtgaLists.getSideboard().isEmpty())) {
                        if (errors != null && mtgaErrors.length() > 0) {
                            errors.append(mtgaErrors);
                        }
                        return mtgaLists;
                    }
                }
            }

            DeckImporter importer = DeckImporter.getDeckImporter(absPath);
            if (importer == null) {
                if (errors != null) {
                    errors.append("Unsupported deck file format (supported: ")
                            .append(getSupportedFormatsDisplay())
                            .append(").");
                }
                return null;
            }
            return importer.importDeck(absPath, errors, false);
        };
    }

    public static CardInfoResolver createRepositoryResolver() {
        return new CardInfoResolver() {
            @Override
            public CardInfo findCard(String setCode, String cardNumber, String cardName) {
                CardInfo found = null;
                if (setCode != null && !setCode.isEmpty() && cardNumber != null && !cardNumber.isEmpty()) {
                    found = CardRepository.instance.findCard(setCode, cardNumber, true);
                    if (found != null && cardName != null && !cardName.isEmpty()
                            && !found.getName().equalsIgnoreCase(cardName)) {
                        // Outdated collector number pointing to a different card: fall back to name lookup
                        found = null;
                    }
                }
                if (found == null && cardName != null && !cardName.isEmpty()) {
                    found = CardRepository.instance.findPreferredCoreExpansionCard(
                            cardName, setCode == null ? "" : setCode
                    );
                }
                return found;
            }

            @Override
            public CardInfo findMeldResult(String meldCardName, String preferredSetCode) {
                if (meldCardName == null || meldCardName.trim().isEmpty()) {
                    return null;
                }
                if (preferredSetCode != null && !preferredSetCode.isEmpty()) {
                    List<CardInfo> sameSet = CardRepository.instance.findCards(
                            new CardCriteria().name(meldCardName).setCodes(preferredSetCode).nightCard(null)
                    );
                    if (!sameSet.isEmpty()) {
                        return sameSet.get(0);
                    }
                }
                List<CardInfo> anySet = CardRepository.instance.findCards(
                        new CardCriteria().name(meldCardName).nightCard(null)
                );
                return anySet.isEmpty() ? null : anySet.get(0);
            }
        };
    }

    public DeckImageCheckReport checkDeckFiles(List<Path> deckFiles, ImageStorage storage) {
        return checkDeckFiles(deckFiles, storage, () -> false);
    }

    public DeckImageCheckReport checkDeckFiles(List<Path> deckFiles,
                                               ImageStorage storage,
                                               BooleanSupplier cancelCheck) {
        return checkDecks(deckFiles, Collections.emptyMap(), storage, cancelCheck, null);
    }

    public DeckImageCheckReport checkDecks(List<Path> deckFiles,
                                           Map<String, DeckCardLists> inMemoryDecks,
                                           ImageStorage storage,
                                           BooleanSupplier cancelCheck) {
        return checkDecks(deckFiles, inMemoryDecks, storage, cancelCheck, null);
    }

    public DeckImageCheckReport checkDecks(List<Path> deckFiles,
                                           Map<String, DeckCardLists> inMemoryDecks,
                                           ImageStorage storage,
                                           BooleanSupplier cancelCheck,
                                           ProgressListener progressListener) {
        long start = System.currentTimeMillis();
        BooleanSupplier effectiveCancel = cancelCheck == null ? () -> false : cancelCheck;
        ProgressEmitter progress = new ProgressEmitter(progressListener);

        Map<String, DeckCardLists> loaded = new LinkedHashMap<>();
        if (inMemoryDecks != null) {
            loaded.putAll(inMemoryDecks);
        }
        List<String> importWarnings = new ArrayList<>();
        List<String> unrecognizedDeckNames = new ArrayList<>();
        List<DeckImageCheckEntry> unrecognizedDeckEntries = new ArrayList<>();

        if (deckFiles != null && !deckFiles.isEmpty()) {
            int totalFiles = deckFiles.size();
            int fileIdx = 0;
            for (Path file : deckFiles) {
                if (effectiveCancel.getAsBoolean() || Thread.currentThread().isInterrupted()) {
                    break;
                }
                fileIdx++;
                if (file == null) {
                    continue;
                }
                String displayName = file.getFileName() != null ? file.getFileName().toString() : file.toString();
                int pct = totalFiles > 0 ? Math.min(30, (int) ((fileIdx - 1) * 30L / totalFiles)) : 0;
                progress.emit(pct, "Reading deck files: " + fileIdx + " / " + totalFiles + " (" + displayName + ")...", fileIdx == 1);

                String absPath = file.toAbsolutePath().normalize().toString();
                if (!Files.isRegularFile(file)) {
                    unrecognizedDeckNames.add(displayName);
                    unrecognizedDeckEntries.add(createUnrecognizedDeckEntry(
                            displayName,
                            "Deck file not found",
                            "Deck file was not found or is not a readable regular file.",
                            absPath
                    ));
                    continue;
                }
                StringBuilder errors = new StringBuilder();
                DeckCardLists lists;
                try {
                    lists = deckFileImporter.importFile(file, errors);
                } catch (Exception e) {
                    String errDetail = safeTrim(e.getMessage());
                    String reason = errDetail.isEmpty()
                            ? "Deck file could not be recognized or read."
                            : "Deck file could not be recognized or read: " + errDetail;
                    unrecognizedDeckNames.add(displayName);
                    unrecognizedDeckEntries.add(createUnrecognizedDeckEntry(
                            displayName,
                            "Deck not recognized",
                            reason,
                            absPath
                    ));
                    continue;
                }
                String collapsedErr = collapseErrorText(errors);
                if (lists == null || (lists.getCards().isEmpty() && lists.getSideboard().isEmpty())) {
                    String reason = collapsedErr.isEmpty()
                            ? "Deck file format was not recognized or contained no valid cards (supported: "
                            + getSupportedFormatsDisplay() + ")."
                            : collapsedErr;
                    unrecognizedDeckNames.add(displayName);
                    unrecognizedDeckEntries.add(createUnrecognizedDeckEntry(
                            displayName,
                            "Deck not recognized",
                            reason,
                            absPath
                    ));
                    continue;
                }
                if (!collapsedErr.isEmpty()) {
                    importWarnings.add(displayName + ": " + collapsedErr);
                }
                String deckLabel = (lists.getName() != null && !lists.getName().trim().isEmpty())
                        ? lists.getName().trim() + " (" + displayName + ")"
                        : displayName;
                loaded.put(deckLabel, lists);
            }
        }
        return checkDeckListsInternal(
                loaded, unrecognizedDeckNames, unrecognizedDeckEntries, importWarnings,
                storage, effectiveCancel, progress, start
        );
    }

    public DeckImageCheckReport checkDeck(Deck deck, ImageStorage storage) {
        return checkDeck(deck, storage, () -> false);
    }

    public DeckImageCheckReport checkDeck(Deck deck, ImageStorage storage, BooleanSupplier cancelCheck) {
        if (deck == null) {
            return new DeckImageCheckReport(Collections.emptyList(), Collections.emptyList(), Collections.emptyList(), 0L);
        }
        String label = (deck.getName() != null && !deck.getName().trim().isEmpty())
                ? deck.getName().trim()
                : "Current Deck";
        Map<String, DeckCardLists> single = new LinkedHashMap<>();
        single.put(label, deck.prepareCardsOnlyDeck());
        return checkDeckLists(single, Collections.emptyList(), storage, cancelCheck);
    }

    public DeckImageCheckReport checkDeckLists(Map<String, DeckCardLists> namedDecks,
                                               List<String> importWarnings,
                                               ImageStorage storage,
                                               BooleanSupplier cancelCheck) {
        return checkDeckListsInternal(
                namedDecks,
                Collections.emptyList(),
                Collections.emptyList(),
                importWarnings,
                storage,
                cancelCheck == null ? () -> false : cancelCheck,
                new ProgressEmitter(null),
                System.currentTimeMillis()
        );
    }

    private DeckImageCheckReport checkDeckListsInternal(Map<String, DeckCardLists> namedDecks,
                                                        List<String> unrecognizedDeckNames,
                                                        List<DeckImageCheckEntry> unrecognizedDeckEntries,
                                                        List<String> importWarnings,
                                                        ImageStorage storage,
                                                        BooleanSupplier effectiveCancel,
                                                        ProgressEmitter progress,
                                                        long startMillis) {
        List<String> deckNames = new ArrayList<>();
        Map<String, RawCardRef> rawCardsByKey = new LinkedHashMap<>();

        // Phase 1: pre-deduplicate raw (set, number, name) slots across all decks before querying CardRepository
        if (namedDecks != null) {
            for (Map.Entry<String, DeckCardLists> deckEntry : namedDecks.entrySet()) {
                if (effectiveCancel.getAsBoolean() || Thread.currentThread().isInterrupted()) {
                    break;
                }
                String deckName = deckEntry.getKey() == null ? "Deck" : deckEntry.getKey();
                DeckCardLists lists = deckEntry.getValue();
                if (lists == null) {
                    continue;
                }
                deckNames.add(deckName);

                collectRawCards(lists.getCards(), deckName, rawCardsByKey);
                collectRawCards(lists.getSideboard(), deckName, rawCardsByKey);
            }
        }
        if (unrecognizedDeckNames != null) {
            deckNames.addAll(unrecognizedDeckNames);
        }

        // Phase 2: resolve unique cards against CardRepository
        Map<String, ResolvedItem> resolvedByKey = new LinkedHashMap<>();
        Map<String, MissingDbItem> missingDbByKey = new LinkedHashMap<>();
        int totalRawUnique = rawCardsByKey.size();
        if (totalRawUnique > 0 && !effectiveCancel.getAsBoolean() && !Thread.currentThread().isInterrupted()) {
            progress.emit(32, "Resolving " + totalRawUnique + " unique card(s) against card database...", true);
            int resolvedCount = 0;
            for (RawCardRef raw : rawCardsByKey.values()) {
                if (effectiveCancel.getAsBoolean() || Thread.currentThread().isInterrupted()) {
                    break;
                }
                resolvedCount++;
                if (totalRawUnique >= 100 && (resolvedCount % 100 == 0 || resolvedCount == totalRawUnique)) {
                    int pct = 32 + (int) (resolvedCount * 23L / totalRawUnique);
                    progress.emit(pct, "Resolving cards: " + resolvedCount + " / " + totalRawUnique + "...", false);
                }

                CardInfo cardInfo = cardResolver.findCard(raw.setCode, raw.cardNumber, raw.cardName);
                if (cardInfo == null) {
                    String missingKey = (raw.cardName + "|" + raw.setCode + "|" + raw.cardNumber).toLowerCase(Locale.ENGLISH);
                    MissingDbItem item = missingDbByKey.computeIfAbsent(
                            missingKey, k -> new MissingDbItem(raw.cardName, raw.setCode, raw.cardNumber)
                    );
                    item.deckNames.addAll(raw.deckNames);
                    continue;
                }

                // Expand main, flip, and DFC back faces via the shared DownloadPicturesService catalog builder
                List<CardInfo> toExpand = new ArrayList<>(2);
                toExpand.add(cardInfo);
                String meldTarget = safeTrim(cardInfo.getMeldsToCardName());
                CardInfo meldCard = null;
                if (!meldTarget.isEmpty()) {
                    meldCard = cardResolver.findMeldResult(meldTarget, cardInfo.getSetCode());
                    if (meldCard != null) {
                        toExpand.add(meldCard);
                    }
                }

                List<CardDownloadData> expanded = DownloadPicturesService.buildDownloadCatalog(toExpand, false);
                for (CardDownloadData data : expanded) {
                    String faceLabel = resolveFaceLabel(data, meldCard);
                    String key = buildDownloadKey(data);
                    ResolvedItem item = resolvedByKey.computeIfAbsent(
                            key, k -> new ResolvedItem(data, faceLabel)
                    );
                    item.deckNames.addAll(raw.deckNames);
                }
            }
        }

        // Phase 3: inspect local ImageStorage
        if (storage != null && !effectiveCancel.getAsBoolean() && !Thread.currentThread().isInterrupted()) {
            storage.invalidateIndex();
        }

        int unrecognizedSize = unrecognizedDeckEntries == null ? 0 : unrecognizedDeckEntries.size();
        List<DeckImageCheckEntry> entries = new ArrayList<>(unrecognizedSize + resolvedByKey.size() + missingDbByKey.size());
        if (unrecognizedDeckEntries != null) {
            entries.addAll(unrecognizedDeckEntries);
        }
        for (MissingDbItem missing : missingDbByKey.values()) {
            entries.add(new DeckImageCheckEntry(
                    missing.cardName.isEmpty() ? "(Unknown card)" : missing.cardName,
                    missing.setCode,
                    missing.cardNumber,
                    "",
                    DeckImageCheckEntry.Status.MISSING_IN_DB,
                    "Card or printing was not found in the local XMage database.",
                    "",
                    missing.deckNames,
                    null
            ));
        }

        int totalImages = resolvedByKey.size();
        if (totalImages > 0 && !effectiveCancel.getAsBoolean() && !Thread.currentThread().isInterrupted()) {
            progress.emit(55, "Checking images: 0 / " + totalImages + "...", true);
            int checked = 0;
            int missingCount = 0;
            int brokenCount = 0;
            for (ResolvedItem item : resolvedByKey.values()) {
                if (effectiveCancel.getAsBoolean() || Thread.currentThread().isInterrupted()) {
                    break;
                }
                DeckImageCheckEntry entry = inspectCardImage(item, storage);
                entries.add(entry);
                checked++;
                if (entry.getStatus() == DeckImageCheckEntry.Status.MISSING_IMAGE) {
                    missingCount++;
                } else if (entry.getStatus() == DeckImageCheckEntry.Status.BROKEN_IMAGE) {
                    brokenCount++;
                }
                if (checked == totalImages || checked % 32 == 0) {
                    int pct = 55 + (int) (checked * 44L / totalImages);
                    String setPart = safeTrim(item.data.getSet());
                    String text = "Checking images: " + checked + " / " + totalImages
                            + " (missing: " + missingCount + ", broken: " + brokenCount + ")"
                            + (setPart.isEmpty() ? "" : " - " + setPart);
                    progress.emit(pct, text, checked == totalImages);
                }
            }
        }

        entries.sort(Comparator
                .comparingInt((DeckImageCheckEntry e) -> e.getStatus().getSortPriority())
                .thenComparing(DeckImageCheckEntry::getCardName, String.CASE_INSENSITIVE_ORDER)
                .thenComparing(DeckImageCheckEntry::getDeckNamesDisplay, String.CASE_INSENSITIVE_ORDER)
                .thenComparing(DeckImageCheckEntry::getSetCode, String.CASE_INSENSITIVE_ORDER)
                .thenComparing(DeckImageCheckEntry::getCardNumber, String.CASE_INSENSITIVE_ORDER));

        if (!effectiveCancel.getAsBoolean()) {
            progress.emit(100, "Finalizing deck image report...", true);
        }

        long elapsed = System.currentTimeMillis() - startMillis;
        DeckImageCheckReport report = new DeckImageCheckReport(deckNames, importWarnings, entries, elapsed);
        logSummary(report);
        return report;
    }

    private static void collectRawCards(List<DeckCardInfo> cards,
                                        String deckName,
                                        Map<String, RawCardRef> rawCardsByKey) {
        if (cards == null) {
            return;
        }
        for (DeckCardInfo info : cards) {
            if (info == null) {
                continue;
            }
            String rawName = safeTrim(info.getCardName());
            String rawSet = safeTrim(info.getSetCode());
            String rawNum = safeTrim(info.getCardNumber());
            if (rawName.isEmpty() && (rawSet.isEmpty() || rawNum.isEmpty())) {
                continue;
            }
            String rawKey = (rawSet + "|" + rawNum + "|" + rawName).toLowerCase(Locale.ENGLISH);
            RawCardRef ref = rawCardsByKey.computeIfAbsent(rawKey, k -> new RawCardRef(rawName, rawSet, rawNum));
            ref.deckNames.add(deckName);
        }
    }

    private static DeckImageCheckEntry inspectCardImage(ResolvedItem item, ImageStorage storage) {
        CardDownloadData data = item.data;
        if (storage == null) {
            return new DeckImageCheckEntry(
                    data.getName(),
                    data.getSet(),
                    data.getCollectorId(),
                    item.faceLabel,
                    DeckImageCheckEntry.Status.MISSING_IMAGE,
                    "Active image storage is unavailable.",
                    "",
                    item.deckNames,
                    data
            );
        }

        long size = storage.getEntrySize(data);
        if (size < 0L) {
            return new DeckImageCheckEntry(
                    data.getName(),
                    data.getSet(),
                    data.getCollectorId(),
                    item.faceLabel,
                    DeckImageCheckEntry.Status.MISSING_IMAGE,
                    "Image file not found in the active local collection.",
                    "",
                    item.deckNames,
                    data
            );
        }
        String resolvedPath = storage.resolveExistingPath(data);
        String safePath = resolvedPath == null ? "" : resolvedPath;
        if (size == 0L) {
            return new DeckImageCheckEntry(
                    data.getName(),
                    data.getSet(),
                    data.getCollectorId(),
                    item.faceLabel,
                    DeckImageCheckEntry.Status.BROKEN_IMAGE,
                    "Local image file is 0 bytes and should be re-downloaded.",
                    safePath,
                    item.deckNames,
                    data
            );
        }

        byte[] bytes;
        try {
            bytes = storage.readBytes(data);
        } catch (Exception e) {
            return new DeckImageCheckEntry(
                    data.getName(),
                    data.getSet(),
                    data.getCollectorId(),
                    item.faceLabel,
                    DeckImageCheckEntry.Status.BROKEN_IMAGE,
                    "Failed to read local image file: " + e.getMessage(),
                    safePath,
                    item.deckNames,
                    data
            );
        }
        if (bytes == null || bytes.length == 0) {
            return new DeckImageCheckEntry(
                    data.getName(),
                    data.getSet(),
                    data.getCollectorId(),
                    item.faceLabel,
                    DeckImageCheckEntry.Status.BROKEN_IMAGE,
                    "Local image file could not be read or is empty.",
                    safePath,
                    item.deckNames,
                    data
            );
        }

        ImageFormat detected = ImageFormat.detect(bytes);
        boolean valid = detected != null && ImageFormat.hasValidStructure(bytes);
        if (valid && bytes.length < SMALL_FILE_DECODE_THRESHOLD_BYTES) {
            valid = ImageFormat.isValidImage(bytes);
        }
        if (!valid) {
            return new DeckImageCheckEntry(
                    data.getName(),
                    data.getSet(),
                    data.getCollectorId(),
                    item.faceLabel,
                    DeckImageCheckEntry.Status.BROKEN_IMAGE,
                    "Local image file is corrupt or truncated (" + ImageCollectionUtilityFiles.formatBytes(bytes.length) + ").",
                    safePath,
                    item.deckNames,
                    data
            );
        }

        String okDetails = "Valid " + detected.name() + " image (" + ImageCollectionUtilityFiles.formatBytes(bytes.length) + ").";
        return new DeckImageCheckEntry(
                data.getName(),
                data.getSet(),
                data.getCollectorId(),
                item.faceLabel,
                DeckImageCheckEntry.Status.OK,
                okDetails,
                safePath,
                item.deckNames,
                data
        );
    }

    private static String resolveFaceLabel(CardDownloadData data, CardInfo meldCard) {
        if (meldCard != null && meldCard.getName().equals(data.getName())) {
            return "Meld";
        }
        if (data.isFlippedSide()) {
            return "Flip";
        }
        if (data.isSecondSide()) {
            return "Back";
        }
        return "";
    }

    private static String buildDownloadKey(CardDownloadData data) {
        return (safeTrim(data.getSet()) + "|"
                + safeTrim(data.getCollectorId()) + "|"
                + safeTrim(data.getName()) + "|"
                + data.isSecondSide() + "|"
                + data.isFlippedSide() + "|"
                + data.isToken()).toLowerCase(Locale.ENGLISH);
    }

    private static DeckCardLists parseDckRaw(Path file) throws IOException {
        // Parse native XMage .dck syntax directly so cards missing from CardRepository are preserved as MISSING_IN_DB rows
        DeckCardLists lists = new DeckCardLists();
        for (String rawLine : Files.readAllLines(file, StandardCharsets.UTF_8)) {
            String line = rawLine.trim();
            if (line.isEmpty() || line.startsWith("#") || line.startsWith("LAYOUT")) {
                continue;
            }
            if (line.startsWith("NAME:")) {
                lists.setName(line.substring(5).trim());
                continue;
            }
            if (line.startsWith("AUTHOR:")) {
                lists.setAuthor(line.substring(7).trim());
                continue;
            }
            line = CardNameUtil.normalizeCardName(line);
            Matcher m = DCK_CARD_LINE_PATTERN.matcher(line);
            if (!m.matches()) {
                continue;
            }
            boolean sideboard = "SB:".equals(m.group(1));
            String setCode = safeTrim(m.group(3));
            String cardNum = safeTrim(m.group(4));
            String cardName = safeTrim(m.group(5));
            // Strip optional .dck_info metadata columns (" ;; Color ;; Types ;; MV")
            int infoSep = cardName.indexOf(";;");
            if (infoSep >= 0) {
                cardName = cardName.substring(0, infoSep).trim();
            }
            DeckCardInfo info = new DeckCardInfo(cardName, cardNum, setCode, 1);
            if (sideboard) {
                lists.getSideboard().add(info);
            } else {
                lists.getCards().add(info);
            }
        }
        return lists;
    }

    private static DeckImageCheckEntry createUnrecognizedDeckEntry(String displayName,
                                                                   String rowTitle,
                                                                   String reason,
                                                                   String filePath) {
        return new DeckImageCheckEntry(
                rowTitle,
                "",
                "",
                "",
                DeckImageCheckEntry.Status.UNRECOGNIZED_DECK,
                reason,
                filePath,
                Collections.singleton(displayName),
                null
        );
    }

    private static String extractExtension(String fileName) {
        if (fileName == null) {
            return "";
        }
        int dot = fileName.lastIndexOf('.');
        if (dot <= 0 || dot >= fileName.length() - 1) {
            return "";
        }
        return fileName.substring(dot + 1).toLowerCase(Locale.ENGLISH);
    }

    private static String readTextPrefixSafely(Path file, int maxBytes) {
        try (InputStream in = Files.newInputStream(file)) {
            ByteArrayOutputStream baos = new ByteArrayOutputStream();
            byte[] buf = new byte[4096];
            int remaining = maxBytes;
            while (remaining > 0) {
                int read = in.read(buf, 0, Math.min(buf.length, remaining));
                if (read < 0) {
                    break;
                }
                baos.write(buf, 0, read);
                remaining -= read;
            }
            return new String(baos.toByteArray(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            return null;
        }
    }

    private static String collapseErrorText(StringBuilder errors) {
        if (errors == null || errors.length() == 0) {
            return "";
        }
        String collapsed = errors.toString().trim().replace('\r', ' ').replace('\n', ' ').replaceAll("\\s+", " ");
        if (collapsed.length() > 200) {
            collapsed = collapsed.substring(0, 197) + "...";
        }
        return collapsed;
    }

    private static String safeTrim(String s) {
        return s == null ? "" : s.trim();
    }

    private static void logSummary(DeckImageCheckReport report) {
        String sampleProblem = null;
        for (DeckImageCheckEntry entry : report.getEntries()) {
            if (entry.isProblem()) {
                if (entry.getStatus() == DeckImageCheckEntry.Status.UNRECOGNIZED_DECK) {
                    sampleProblem = entry.getDeckNamesDisplay() + " [" + entry.getStatus().getDisplayName() + "]";
                } else {
                    sampleProblem = entry.getCardName() + " (" + entry.getSetAndNumberDisplay() + ") [" + entry.getStatus().getDisplayName() + "]";
                }
                break;
            }
        }
        String sampleSuffix = sampleProblem != null ? " [example: " + sampleProblem + "]" : "";
        String unrecognizedPart = report.getUnrecognizedDeckCount() > 0
                ? report.getUnrecognizedDeckCount() + " unrecognized deck(s), "
                : "";
        String msg = "Images deck check: checked " + report.getDeckNames().size() + " deck(s), "
                + report.getTotalUniqueImages() + " unique image(s) in " + report.getElapsedMillis() + " ms - "
                + unrecognizedPart
                + report.getMissingCount() + " missing, "
                + report.getBrokenCount() + " broken, "
                + report.getNotInDbCount() + " not in DB, "
                + report.getOkCount() + " OK" + sampleSuffix;
        if (report.hasProblems()) {
            LOGGER.warn(msg);
        } else {
            LOGGER.info(msg);
        }
    }

    private static final class RawCardRef {
        private final String cardName;
        private final String setCode;
        private final String cardNumber;
        private final Set<String> deckNames = new LinkedHashSet<>();

        RawCardRef(String cardName, String setCode, String cardNumber) {
            this.cardName = cardName;
            this.setCode = setCode;
            this.cardNumber = cardNumber;
        }
    }

    private static final class ProgressEmitter {
        private final ProgressListener listener;
        private final AtomicLong lastEmitMs = new AtomicLong(0L);

        ProgressEmitter(ProgressListener listener) {
            this.listener = listener;
        }

        void emit(int percent, String text, boolean force) {
            if (listener == null) {
                return;
            }
            long now = System.currentTimeMillis();
            if (!force) {
                long prev = lastEmitMs.get();
                if (now - prev < PROGRESS_THROTTLE_MS || !lastEmitMs.compareAndSet(prev, now)) {
                    return;
                }
            } else {
                lastEmitMs.set(now);
            }
            listener.onProgress(Math.max(0, Math.min(100, percent)), text);
        }
    }

    private static final class ResolvedItem {
        private final CardDownloadData data;
        private final String faceLabel;
        private final Set<String> deckNames = new LinkedHashSet<>();

        ResolvedItem(CardDownloadData data, String faceLabel) {
            this.data = data;
            this.faceLabel = faceLabel;
        }
    }

    private static final class MissingDbItem {
        private final String cardName;
        private final String setCode;
        private final String cardNumber;
        private final Set<String> deckNames = new LinkedHashSet<>();

        MissingDbItem(String cardName, String setCode, String cardNumber) {
            this.cardName = cardName;
            this.setCode = setCode;
            this.cardNumber = cardNumber;
        }
    }
}
