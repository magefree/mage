package org.mage.plugins.card.images;

import mage.client.util.ImageCaches;
import mage.view.CardView;
import org.apache.log4j.Logger;

import javax.swing.*;
import java.lang.ref.WeakReference;
import java.util.*;

/**
 * Images: central coordinator for refreshing live card UI components when images, symbols, or render settings change
 * <p>
 * Support:
 * - weak-referenced listener registry so discarded Swing panels are garbage collected without memory leaks
 * - global refresh invalidating storage indexes and image caches before notifying all live listeners on the Swing EDT
 * - targeted per-card invalidation and notification API prepared for future on-demand downloads
 *
 * @author JayDi85
 */
public final class ImageRefreshManager {

    private static final Logger LOGGER = Logger.getLogger(ImageRefreshManager.class);

    private static final List<WeakReference<CardImageRefreshListener>> LISTENERS = new ArrayList<>();

    private ImageRefreshManager() {
    }

    public static void register(CardImageRefreshListener listener) {
        if (listener == null) {
            return;
        }
        synchronized (LISTENERS) {
            Iterator<WeakReference<CardImageRefreshListener>> it = LISTENERS.iterator();
            while (it.hasNext()) {
                CardImageRefreshListener existing = it.next().get();
                if (existing == null) {
                    it.remove();
                } else if (existing == listener) {
                    return;
                }
            }
            LISTENERS.add(new WeakReference<>(listener));
        }
    }

    public static void unregister(CardImageRefreshListener listener) {
        if (listener == null) {
            return;
        }
        synchronized (LISTENERS) {
            Iterator<WeakReference<CardImageRefreshListener>> it = LISTENERS.iterator();
            while (it.hasNext()) {
                CardImageRefreshListener existing = it.next().get();
                if (existing == null || existing == listener) {
                    it.remove();
                }
            }
        }
    }

    public static int getListenerCount() {
        synchronized (LISTENERS) {
            LISTENERS.removeIf(ref -> ref.get() == null);
            return LISTENERS.size();
        }
    }

    /**
     * Invalidate active storage index and all image caches, then notify every live listener on the Swing EDT.
     */
    public static void notifyAllImagesUpdated() {
        ImageStorageManager.invalidateActiveIndex();
        ImageCaches.clearAll();
        dispatchAllImagesUpdated();
    }

    /**
     * Notify every live listener of a global image/symbol/render-mode refresh on the Swing EDT.
     * Callers using this directly must invalidate storage indexes and caches beforehand.
     */
    public static void dispatchAllImagesUpdated() {
        dispatchOnEdt(null);
    }

    /**
     * Invalidate caches for a single card/token and notify matching listeners on the Swing EDT.
     */
    public static void notifyCardImageUpdated(CardDownloadData card) {
        if (card == null) {
            return;
        }
        notifyCardImagesUpdated(Collections.singletonList(card));
    }

    /**
     * Invalidate caches for a batch of cards/tokens and notify matching listeners on the Swing EDT.
     */
    public static void notifyCardImagesUpdated(Collection<CardDownloadData> cards) {
        if (cards == null || cards.isEmpty()) {
            return;
        }
        Set<String> keys = new LinkedHashSet<>();
        List<CardDownloadData> validCards = new ArrayList<>();
        for (CardDownloadData card : cards) {
            if (card == null) {
                continue;
            }
            validCards.add(card);
            keys.add(buildCardKey(card));
        }
        if (keys.isEmpty()) {
            return;
        }
        ImageStorageManager.invalidateActiveIndex();
        for (CardDownloadData card : validCards) {
            ImageCache.invalidateCard(card);
        }
        UsedMissingImagesTracker.markPresent(validCards);
        dispatchOnEdt(Collections.unmodifiableSet(keys));
    }

    public static String buildCardKey(CardDownloadData card) {
        if (card == null) {
            return "";
        }
        String collectorId = card.isToken() ? "0" : card.getCollectorId();
        int imageNumber = card.getImageNumber() != null ? card.getImageNumber() : 0;
        return buildCardKey(card.getName(), card.getSet(), collectorId, imageNumber);
    }

    public static String buildCardKey(CardView card, String faceName) {
        if (card == null) {
            return "";
        }
        String imageFileName = card.getImageFileName();
        if (imageFileName == null || imageFileName.isEmpty()) {
            imageFileName = faceName;
        }
        return buildCardKey(imageFileName, card.getExpansionSetCode(), card.getCardNumber(), card.getImageNumber());
    }

    static String buildCardKey(String name, String setCode, String collectorId, int imageNumber) {
        String normalizedName = name == null ? "" : name.replace(" Token", "").trim().toLowerCase(Locale.ENGLISH);
        String normalizedSet = setCode == null ? "" : setCode.trim().toUpperCase(Locale.ENGLISH);
        String normalizedCollector = normalizeCollectorId(collectorId);
        return normalizedName + '#' + normalizedSet + '#' + normalizedCollector + '#' + imageNumber;
    }

    public static boolean matchesCard(CardView card, Set<String> updatedCardKeys) {
        if (updatedCardKeys == null || updatedCardKeys.isEmpty()) {
            return true;
        }
        if (card == null) {
            return false;
        }
        if (updatedCardKeys.contains(buildCardKey(card, card.getName()))) {
            return true;
        }
        String alternateName = card.getAlternateName();
        if (alternateName != null && !alternateName.isEmpty()
                && updatedCardKeys.contains(buildCardKey(card, alternateName))) {
            return true;
        }
        CardView secondFace = card.getSecondCardFace();
        if (secondFace != null && secondFace != card) {
            return updatedCardKeys.contains(buildCardKey(secondFace, secondFace.getName()));
        }
        return false;
    }

    private static String normalizeCollectorId(String collectorId) {
        if (collectorId == null) {
            return "0";
        }
        String trimmed = collectorId.trim();
        if (trimmed.isEmpty() || "null".equalsIgnoreCase(trimmed) || "0".equals(trimmed)) {
            return "0";
        }
        return trimmed;
    }

    private static void dispatchOnEdt(Set<String> updatedCardKeys) {
        if (SwingUtilities.isEventDispatchThread()) {
            dispatchNow(updatedCardKeys);
        } else {
            SwingUtilities.invokeLater(() -> dispatchNow(updatedCardKeys));
        }
    }

    private static void dispatchNow(Set<String> updatedCardKeys) {
        List<CardImageRefreshListener> snapshot = snapshotListeners();
        for (CardImageRefreshListener listener : snapshot) {
            try {
                listener.onCardImagesUpdated(updatedCardKeys);
            } catch (Exception e) {
                LOGGER.warn("Images refresh: listener failed during card update", e);
            }
        }
    }

    private static List<CardImageRefreshListener> snapshotListeners() {
        List<CardImageRefreshListener> result = new ArrayList<>();
        synchronized (LISTENERS) {
            Iterator<WeakReference<CardImageRefreshListener>> it = LISTENERS.iterator();
            while (it.hasNext()) {
                CardImageRefreshListener listener = it.next().get();
                if (listener == null) {
                    it.remove();
                } else {
                    result.add(listener);
                }
            }
        }
        return result;
    }
}
