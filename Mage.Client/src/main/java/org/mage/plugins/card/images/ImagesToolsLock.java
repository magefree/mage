package org.mage.plugins.card.images;

import mage.client.MageFrame;
import org.apache.log4j.Logger;

import javax.swing.JInternalFrame;
import javax.swing.SwingUtilities;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * Images: process-wide single-window UI lock shared across all image download, wizard, and deck-check dialogs
 * <p>
 * Responsibilities:
 * - ensures at most one images tool window is open at a time across Download Card Images, Download Mana Symbols,
 *   Image Collection Storage & Diagnostics wizard, and Check Decks & Missing Card Images
 * - focuses the already-open window when the user clicks the same tool again (without disrupting running work)
 * - focuses the active window and shows a clear message when the user tries to open a different images tool
 * - auto-releases stale locks via per-window liveness checks so unexpected closes or errors never leave the UI stuck
 * - provides a shared JInternalFrame focus/de-iconify helper used by all desktop images dialogs
 *
 * @author JayDi85
 */
public final class ImagesToolsLock {

    private static final Logger LOGGER = Logger.getLogger(ImagesToolsLock.class);

    public enum Tool {
        DOWNLOAD_IMAGES("Download Card Images"),
        DOWNLOAD_SYMBOLS("Download Mana Symbols"),
        STORAGE_WIZARD("Image Collection Storage & Diagnostics"),
        CHECK_DECK_IMAGES("Check Decks & Missing Card Images");

        private final String displayName;

        Tool(String displayName) {
            this.displayName = displayName;
        }

        public String getDisplayName() {
            return displayName;
        }
    }

    /**
     * Images: ownership token returned when a window acquires the global images UI lock
     */
    public static final class LockHandle implements AutoCloseable {
        private final Object ownerToken;
        private final AtomicBoolean released = new AtomicBoolean(false);

        private LockHandle(Object ownerToken) {
            this.ownerToken = ownerToken;
        }

        public void release() {
            if (released.compareAndSet(false, true)) {
                releaseByToken(ownerToken);
            }
        }

        @Override
        public void close() {
            release();
        }
    }

    private static final class ActiveEntry {
        final Tool tool;
        final Object ownerToken;
        final BooleanSupplier aliveCheck;
        final Runnable focusAction;
        final Supplier<String> descriptionSupplier;

        ActiveEntry(Tool tool,
                    Object ownerToken,
                    BooleanSupplier aliveCheck,
                    Runnable focusAction,
                    Supplier<String> descriptionSupplier) {
            this.tool = tool;
            this.ownerToken = ownerToken;
            this.aliveCheck = aliveCheck;
            this.focusAction = focusAction;
            this.descriptionSupplier = descriptionSupplier;
        }

        String describeSafely() {
            if (descriptionSupplier != null) {
                try {
                    String text = descriptionSupplier.get();
                    if (text != null && !text.trim().isEmpty()) {
                        return text.trim();
                    }
                } catch (Throwable ignored) {
                    // fall back to enum display name
                }
            }
            return tool.getDisplayName();
        }
    }

    private static final Object LOCK = new Object();
    private static ActiveEntry activeEntry;
    private static volatile Consumer<String> testBusyMessageHandler;

    private ImagesToolsLock() {
    }

    /**
     * Check whether the requested images tool can be opened right now without acquiring the lock yet.
     * If the same tool is already open, focuses it and returns false.
     * If a different tool is open, focuses that window, notifies the user, and returns false.
     */
    public static boolean checkAvailableOrNotify(Tool requestedTool) {
        if (requestedTool == null) {
            throw new IllegalArgumentException("Images tool must not be null");
        }
        Runnable focusAction = null;
        String busyDescription = null;
        boolean sameTool = false;

        synchronized (LOCK) {
            ActiveEntry current = getActiveEntryLocked();
            if (current == null) {
                return true;
            }
            focusAction = current.focusAction;
            if (current.tool == requestedTool) {
                sameTool = true;
            } else {
                busyDescription = current.describeSafely();
            }
        }

        runFocusSafely(focusAction);
        if (!sameTool && busyDescription != null) {
            notifyBusy(busyDescription);
        }
        return false;
    }

    /**
     * Atomically acquire the global images UI lock for the given tool.
     * Returns a LockHandle on success, or null if another (or the same) images window is already active.
     */
    public static LockHandle tryAcquireOrNotify(Tool tool, BooleanSupplier aliveCheck, Runnable focusAction) {
        return tryAcquireOrNotify(tool, aliveCheck, focusAction, null);
    }

    /**
     * Atomically acquire the global images UI lock with an optional dynamic description (e.g. finishing background save).
     */
    public static LockHandle tryAcquireOrNotify(Tool tool,
                                                BooleanSupplier aliveCheck,
                                                Runnable focusAction,
                                                Supplier<String> descriptionSupplier) {
        if (tool == null) {
            throw new IllegalArgumentException("Images tool must not be null");
        }
        Runnable existingFocus = null;
        String busyDescription = null;
        boolean sameTool = false;

        synchronized (LOCK) {
            ActiveEntry current = getActiveEntryLocked();
            if (current == null) {
                Object token = new Object();
                activeEntry = new ActiveEntry(tool, token, aliveCheck, focusAction, descriptionSupplier);
                return new LockHandle(token);
            }
            existingFocus = current.focusAction;
            if (current.tool == tool) {
                sameTool = true;
            } else {
                busyDescription = current.describeSafely();
            }
        }

        runFocusSafely(existingFocus);
        if (!sameTool && busyDescription != null) {
            notifyBusy(busyDescription);
        }
        return null;
    }

    public static boolean isAnyToolActive() {
        synchronized (LOCK) {
            return getActiveEntryLocked() != null;
        }
    }

    public static Tool getActiveTool() {
        synchronized (LOCK) {
            ActiveEntry current = getActiveEntryLocked();
            return current == null ? null : current.tool;
        }
    }

    public static String getActiveToolDescription() {
        synchronized (LOCK) {
            ActiveEntry current = getActiveEntryLocked();
            return current == null ? null : current.describeSafely();
        }
    }

    public static String formatBusyMessage(String activeWindowTitle) {
        String title = (activeWindowTitle == null || activeWindowTitle.trim().isEmpty())
                ? "Images"
                : activeWindowTitle.trim();
        return "Another images window is currently open (" + title + "). Please close it first to continue.";
    }

    /**
     * Restore from iconified state (if needed), select, and bring a desktop JInternalFrame to front on the Swing EDT.
     */
    public static void focusInternalFrame(JInternalFrame frame) {
        if (frame == null) {
            return;
        }
        Runnable focus = () -> {
            try {
                if (frame.isIcon()) {
                    frame.setIcon(false);
                }
                frame.setSelected(true);
            } catch (Exception ignored) {
                // ignore veto when restoring focus
            }
            frame.toFront();
        };
        if (SwingUtilities.isEventDispatchThread()) {
            focus.run();
        } else {
            SwingUtilities.invokeLater(focus);
        }
    }

    private static void releaseByToken(Object ownerToken) {
        synchronized (LOCK) {
            if (activeEntry != null && activeEntry.ownerToken == ownerToken) {
                activeEntry = null;
            }
        }
    }

    private static ActiveEntry getActiveEntryLocked() {
        if (activeEntry == null) {
            return null;
        }
        if (!isAliveSafely(activeEntry.aliveCheck)) {
            LOGGER.info("Images UI lock: auto-releasing closed window (" + activeEntry.tool.getDisplayName() + ")");
            activeEntry = null;
            return null;
        }
        return activeEntry;
    }

    private static boolean isAliveSafely(BooleanSupplier aliveCheck) {
        if (aliveCheck == null) {
            return true;
        }
        try {
            return aliveCheck.getAsBoolean();
        } catch (Throwable t) {
            LOGGER.warn("Images UI lock: liveness check failed, releasing stale lock - " + t.getMessage());
            return false;
        }
    }

    private static void runFocusSafely(Runnable focusAction) {
        if (focusAction == null) {
            return;
        }
        try {
            focusAction.run();
        } catch (Throwable t) {
            LOGGER.warn("Images UI lock: failed to focus active images window - " + t.getMessage());
        }
    }

    private static void notifyBusy(String activeWindowTitle) {
        String message = formatBusyMessage(activeWindowTitle);
        LOGGER.info("Images UI lock: " + message);

        Consumer<String> testHandler = testBusyMessageHandler;
        if (testHandler != null) {
            testHandler.accept(message);
            return;
        }

        MageFrame frame = MageFrame.getInstance();
        if (frame != null) {
            Runnable show = () -> frame.showMessage(message);
            if (SwingUtilities.isEventDispatchThread()) {
                show.run();
            } else {
                SwingUtilities.invokeLater(show);
            }
        }
    }

    static void setBusyMessageHandlerForTests(Consumer<String> handler) {
        testBusyMessageHandler = handler;
    }

    static void resetForTests() {
        synchronized (LOCK) {
            activeEntry = null;
        }
        testBusyMessageHandler = null;
    }
}
