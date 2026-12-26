package org.mage.plugins.card.images;

import mage.cards.repository.CardInfo;
import mage.cards.repository.CardRepository;
import mage.cards.repository.TokenInfo;
import mage.cards.repository.TokenRepository;
import org.apache.log4j.Logger;
import org.mage.plugins.card.images.storage.ImageStorage;

import javax.swing.SwingUtilities;
import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.BiFunction;

/**
 * Images: session tracker collecting missing base card and token images encountered during client rendering
 * <p>
 * Support:
 * - records only valid base cards (set + collectorId) and known tokens (all MTG and XMAGE custom tokens in TokenRepository)
 * - deduplicates multi-face/multi-size misses onto the base card entry; full face expansion (DFC/MDFC/Flip/Meld)
 *   happens later via CardRepository when resolving the download queue
 * - prunes downloaded or newly present images after downloads or collection switches
 * - weak-referenced listener notifications coalesced onto the Swing EDT for live menu/wizard/dialog updates
 *
 * @author JayDi85
 */
public final class UsedMissingImagesTracker {

    private static final Logger LOGGER = Logger.getLogger(UsedMissingImagesTracker.class);
    private static final int MAX_TRACKED_ENTRIES = 5000;

    /**
     * Images: listener notified on the Swing EDT whenever the count of tracked missing used images changes
     */
    @FunctionalInterface
    public interface MissingCountListener {
        void onMissingUsedImagesChanged(int missingCount);
    }

    private static final class MissingEntry {
        final String key;
        final boolean token;
        final String setCode;
        final String collectorId;
        final String name;
        final int imageNumber;
        final boolean usesVariousArt;

        MissingEntry(String key, boolean token, String setCode, String collectorId,
                     String name, int imageNumber, boolean usesVariousArt) {
            this.key = key;
            this.token = token;
            this.setCode = setCode;
            this.collectorId = collectorId;
            this.name = name;
            this.imageNumber = imageNumber;
            this.usesVariousArt = usesVariousArt;
        }
    }

    private static final class TokenCatalogIndex {
        final Map<String, TokenInfo> exactBySetNameNumber;
        final Map<String, TokenInfo> firstBySetName;

        TokenCatalogIndex(Map<String, TokenInfo> exactBySetNameNumber, Map<String, TokenInfo> firstBySetName) {
            this.exactBySetNameNumber = exactBySetNameNumber;
            this.firstBySetName = firstBySetName;
        }
    }

    private static final Map<String, MissingEntry> MISSING_ENTRIES = new LinkedHashMap<>();
    private static final List<WeakReference<MissingCountListener>> LISTENERS = new ArrayList<>();
    private static final AtomicBoolean NOTIFY_SCHEDULED = new AtomicBoolean(false);
    private static volatile TokenCatalogIndex tokenCatalogIndex;

    private UsedMissingImagesTracker() {
    }

    public static void registerListener(MissingCountListener listener) {
        if (listener == null) {
            return;
        }
        synchronized (LISTENERS) {
            Iterator<WeakReference<MissingCountListener>> it = LISTENERS.iterator();
            while (it.hasNext()) {
                MissingCountListener existing = it.next().get();
                if (existing == null) {
                    it.remove();
                } else if (existing == listener) {
                    return;
                }
            }
            LISTENERS.add(new WeakReference<>(listener));
        }
    }

    public static void unregisterListener(MissingCountListener listener) {
        if (listener == null) {
            return;
        }
        synchronized (LISTENERS) {
            Iterator<WeakReference<MissingCountListener>> it = LISTENERS.iterator();
            while (it.hasNext()) {
                MissingCountListener existing = it.next().get();
                if (existing == null || existing == listener) {
                    it.remove();
                }
            }
        }
    }

    public static int getMissingCount() {
        synchronized (MISSING_ENTRIES) {
            return MISSING_ENTRIES.size();
        }
    }

    public static void clear() {
        boolean changed;
        synchronized (MISSING_ENTRIES) {
            changed = !MISSING_ENTRIES.isEmpty();
            MISSING_ENTRIES.clear();
        }
        if (changed) {
            scheduleNotifyListeners();
        }
    }

    /**
     * Record a missing card or token encountered by ImageCache.
     * Filters out invalid, internal, or non-catalog objects so only real base cards and known tokens are tracked.
     */
    public static boolean recordMissing(CardDownloadData info) {
        if (info == null) {
            return false;
        }
        String rawName = info.getName() == null ? "" : info.getName().trim();
        String rawSet = info.getSet() == null ? "" : info.getSet().trim();
        if (rawName.isEmpty() || rawSet.isEmpty()) {
            return false;
        }

        MissingEntry entry;
        if (info.isToken()) {
            TokenInfo matchedToken = findKnownToken(rawSet, rawName, info.getImageNumber() != null ? info.getImageNumber() : 0);
            if (matchedToken == null) {
                return false;
            }
            String tokenSet = matchedToken.getSetCode().trim().toUpperCase(Locale.ENGLISH);
            String tokenName = matchedToken.getName().trim();
            int tokenNum = matchedToken.getImageNumber() != null ? matchedToken.getImageNumber() : 0;
            String key = buildTokenKey(tokenSet, tokenName, tokenNum);
            entry = new MissingEntry(key, true, tokenSet, "0", tokenName, tokenNum, false);
        } else {
            String rawCollector = info.getCollectorId() == null ? "" : info.getCollectorId().trim();
            if (rawCollector.isEmpty() || "0".equals(rawCollector) || "null".equalsIgnoreCase(rawCollector)) {
                return false;
            }
            String cardSet = rawSet.toUpperCase(Locale.ENGLISH);
            String key = buildCardKey(cardSet, rawCollector);
            entry = new MissingEntry(key, false, cardSet, rawCollector, rawName, 0, info.getUsesVariousArt());
        }

        boolean added = false;
        synchronized (MISSING_ENTRIES) {
            if (!MISSING_ENTRIES.containsKey(entry.key) && MISSING_ENTRIES.size() < MAX_TRACKED_ENTRIES) {
                MISSING_ENTRIES.put(entry.key, entry);
                added = true;
            }
        }
        if (added) {
            scheduleNotifyListeners();
        }
        return added;
    }

    /**
     * Remove entries matching explicitly downloaded/updated cards or tokens (fast in-memory update).
     */
    public static void markPresent(Collection<CardDownloadData> cards) {
        if (cards == null || cards.isEmpty()) {
            return;
        }
        boolean changed = false;
        synchronized (MISSING_ENTRIES) {
            if (MISSING_ENTRIES.isEmpty()) {
                return;
            }
            for (CardDownloadData card : cards) {
                if (card == null) {
                    continue;
                }
                String key = card.isToken()
                        ? buildTokenKey(card.getSet(), card.getName(), card.getImageNumber() != null ? card.getImageNumber() : 0)
                        : buildCardKey(card.getSet(), card.getCollectorId());
                if (MISSING_ENTRIES.remove(key) != null) {
                    changed = true;
                }
            }
        }
        if (changed) {
            scheduleNotifyListeners();
        }
    }

    /**
     * Expand all currently tracked missing base cards and tokens into downloadable CardDownloadData items
     * (including DFC/MDFC/Flip/Meld faces via CardRepository) and return only those still missing in storage.
     */
    public static List<CardDownloadData> resolveMissingDownloadData(ImageStorage storage) {
        return resolveMissingDownloadData(storage, UsedMissingImagesTracker::findCardsInRepository);
    }

    static List<CardDownloadData> resolveMissingDownloadData(ImageStorage storage,
                                                             BiFunction<String, String, List<CardInfo>> cardFinder) {
        List<MissingEntry> snapshot;
        synchronized (MISSING_ENTRIES) {
            if (MISSING_ENTRIES.isEmpty()) {
                return Collections.emptyList();
            }
            snapshot = new ArrayList<>(MISSING_ENTRIES.values());
        }

        if (storage != null) {
            storage.invalidateIndex();
        }

        Set<CardDownloadData> result = new LinkedHashSet<>();
        List<String> nowPresentKeys = new ArrayList<>();
        for (MissingEntry entry : snapshot) {
            List<CardDownloadData> candidates = expandEntry(entry, cardFinder);
            int missingForEntry = 0;
            for (CardDownloadData candidate : candidates) {
                if (storage == null || storage.getEntrySize(candidate) <= 0) {
                    result.add(candidate);
                    missingForEntry++;
                }
            }
            if (storage != null && !candidates.isEmpty() && missingForEntry == 0) {
                nowPresentKeys.add(entry.key);
            }
        }

        if (!nowPresentKeys.isEmpty()) {
            removeKeysAndNotify(nowPresentKeys);
        }
        return new ArrayList<>(result);
    }

    /**
     * Remove any tracked entries whose images are now present in the active storage and notify listeners.
     */
    public static int pruneExisting(ImageStorage storage) {
        return pruneExisting(storage, UsedMissingImagesTracker::findCardsInRepository);
    }

    static int pruneExisting(ImageStorage storage,
                             BiFunction<String, String, List<CardInfo>> cardFinder) {
        if (storage == null) {
            return 0;
        }
        List<MissingEntry> snapshot;
        synchronized (MISSING_ENTRIES) {
            if (MISSING_ENTRIES.isEmpty()) {
                return 0;
            }
            snapshot = new ArrayList<>(MISSING_ENTRIES.values());
        }

        storage.invalidateIndex();
        List<String> presentKeys = new ArrayList<>();
        for (MissingEntry entry : snapshot) {
            List<CardDownloadData> candidates = expandEntry(entry, cardFinder);
            if (candidates.isEmpty()) {
                continue;
            }
            boolean allPresent = true;
            for (CardDownloadData candidate : candidates) {
                if (storage.getEntrySize(candidate) <= 0) {
                    allPresent = false;
                    break;
                }
            }
            if (allPresent) {
                presentKeys.add(entry.key);
            }
        }
        return removeKeysAndNotify(presentKeys);
    }

    private static int removeKeysAndNotify(List<String> keysToRemove) {
        if (keysToRemove == null || keysToRemove.isEmpty()) {
            return 0;
        }
        int removed = 0;
        synchronized (MISSING_ENTRIES) {
            for (String key : keysToRemove) {
                if (MISSING_ENTRIES.remove(key) != null) {
                    removed++;
                }
            }
        }
        if (removed > 0) {
            scheduleNotifyListeners();
        }
        return removed;
    }

    private static List<CardDownloadData> expandEntry(MissingEntry entry,
                                                      BiFunction<String, String, List<CardInfo>> cardFinder) {
        if (entry.token) {
            CardDownloadData tokenData = new CardDownloadData(entry.name, entry.setCode, "0", false, entry.imageNumber);
            tokenData.setToken(true);
            return Collections.singletonList(tokenData);
        }

        List<CardInfo> foundCards = cardFinder != null ? cardFinder.apply(entry.setCode, entry.collectorId) : Collections.emptyList();
        if (foundCards != null && !foundCards.isEmpty()) {
            List<CardDownloadData> expanded = DownloadPicturesService.buildDownloadCatalog(foundCards, false);
            if (!expanded.isEmpty()) {
                return expanded;
            }
        }
        // Fallback when local CardRepository DB is empty (e.g. isolated headless tests)
        return Collections.singletonList(
                new CardDownloadData(entry.name, entry.setCode, entry.collectorId, entry.usesVariousArt, entry.imageNumber)
        );
    }

    private static List<CardInfo> findCardsInRepository(String setCode, String collectorId) {
        try {
            CardInfo found = CardRepository.instance.findCard(setCode, collectorId, true);
            if (found == null) {
                found = CardRepository.instance.findCard(setCode, collectorId, false);
            }
            if (found == null) {
                return Collections.emptyList();
            }
            return Collections.singletonList(found);
        } catch (Throwable t) {
            LOGGER.debug("Images tracker: CardRepository lookup skipped for " + setCode + " #" + collectorId + " - " + t.getMessage());
            return Collections.emptyList();
        }
    }

    private static TokenInfo findKnownToken(String setCode, String name, int imageNumber) {
        TokenCatalogIndex index = getOrBuildTokenCatalogIndex();
        if (index == null) {
            return null;
        }
        String normSet = setCode == null ? "" : setCode.trim().toUpperCase(Locale.ENGLISH);
        String normName = normalizeTokenName(name);
        if (normSet.isEmpty() || normName.isEmpty()) {
            return null;
        }
        TokenInfo exact = index.exactBySetNameNumber.get(normSet + '|' + normName + '|' + imageNumber);
        if (exact != null) {
            return exact;
        }
        if (imageNumber <= 0) {
            return index.firstBySetName.get(normSet + '|' + normName);
        }
        return null;
    }

    private static TokenCatalogIndex getOrBuildTokenCatalogIndex() {
        TokenCatalogIndex cached = tokenCatalogIndex;
        if (cached != null) {
            return cached;
        }
        try {
            List<TokenInfo> allTokens = TokenRepository.instance.getAll();
            Map<String, TokenInfo> exact = new LinkedHashMap<>();
            Map<String, TokenInfo> first = new LinkedHashMap<>();
            for (TokenInfo token : allTokens) {
                if (token == null || token.getSetCode() == null || token.getName() == null) {
                    continue;
                }
                String normSet = token.getSetCode().trim().toUpperCase(Locale.ENGLISH);
                String normName = normalizeTokenName(token.getName());
                int num = token.getImageNumber() != null ? token.getImageNumber() : 0;
                if (normSet.isEmpty() || normName.isEmpty()) {
                    continue;
                }
                exact.putIfAbsent(normSet + '|' + normName + '|' + num, token);
                first.putIfAbsent(normSet + '|' + normName, token);
            }
            TokenCatalogIndex built = new TokenCatalogIndex(exact, first);
            tokenCatalogIndex = built;
            return built;
        } catch (Throwable t) {
            LOGGER.warn("Images tracker: failed to index TokenRepository - " + t.getMessage(), t);
            return null;
        }
    }

    private static String buildCardKey(String setCode, String collectorId) {
        String normSet = setCode == null ? "" : setCode.trim().toUpperCase(Locale.ENGLISH);
        String normCollector = collectorId == null ? "" : collectorId.trim().toLowerCase(Locale.ENGLISH);
        return "C|" + normSet + '|' + normCollector;
    }

    private static String buildTokenKey(String setCode, String name, int imageNumber) {
        String normSet = setCode == null ? "" : setCode.trim().toUpperCase(Locale.ENGLISH);
        String normName = normalizeTokenName(name);
        return "T|" + normSet + '|' + normName + '|' + imageNumber;
    }

    private static String normalizeTokenName(String name) {
        if (name == null) {
            return "";
        }
        return name.replace(" Token", "").trim().toLowerCase(Locale.ENGLISH);
    }

    private static void scheduleNotifyListeners() {
        if (SwingUtilities.isEventDispatchThread()) {
            NOTIFY_SCHEDULED.set(false);
            dispatchListenersNow();
            return;
        }
        if (NOTIFY_SCHEDULED.compareAndSet(false, true)) {
            SwingUtilities.invokeLater(() -> {
                NOTIFY_SCHEDULED.set(false);
                dispatchListenersNow();
            });
        }
    }

    private static void dispatchListenersNow() {
        int count = getMissingCount();
        List<MissingCountListener> snapshot = new ArrayList<>();
        synchronized (LISTENERS) {
            Iterator<WeakReference<MissingCountListener>> it = LISTENERS.iterator();
            while (it.hasNext()) {
                MissingCountListener listener = it.next().get();
                if (listener == null) {
                    it.remove();
                } else {
                    snapshot.add(listener);
                }
            }
        }
        for (MissingCountListener listener : snapshot) {
            try {
                listener.onMissingUsedImagesChanged(count);
            } catch (Exception e) {
                LOGGER.warn("Images tracker: listener failed on missing count update", e);
            }
        }
    }
}
