package org.mage.plugins.card.images;

import org.junit.After;
import org.junit.Assert;
import org.junit.Before;
import org.junit.Test;

import javax.swing.JDesktopPane;
import javax.swing.JInternalFrame;
import javax.swing.SwingUtilities;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Images: unit tests for the global single-window ImagesToolsLock shared across all images/download dialogs
 * <p>
 * Covers user-facing scenarios:
 * - opening another images tool while one is already open focuses the active window and shows a clear busy message
 * - clicking the same already-open tool focuses it without showing a busy popup or creating duplicates
 * - seamless handoff releases the old window lock so the target window opens immediately without warnings
 * - self-healing liveness check auto-releases stale locks if a window closes unexpectedly
 * - finishing background save reports a descriptive busy title, and stale lock handles cannot release a newer owner
 * - shared focusInternalFrame helper restores minimized (iconified) desktop frames
 *
 * @author JayDi85
 */
public class ImagesToolsLockTest {

    private final List<String> busyMessages = Collections.synchronizedList(new ArrayList<>());

    @Before
    public void setUp() {
        ImagesToolsLock.resetForTests();
        busyMessages.clear();
        ImagesToolsLock.setBusyMessageHandlerForTests(busyMessages::add);
    }

    @After
    public void tearDown() {
        ImagesToolsLock.resetForTests();
    }

    @Test
    public void test_GlobalLock_BlocksDifferentToolWithBusyMessageAndAllowsAfterRelease() {
        // User scenario: a player has Download Card Images open and clicks Download Mana Symbols,
        // Verify Collection Wizard, or Check Decks. Each attempt focuses the open window and shows a clear
        // message naming Download Card Images. After closing it, opening the wizard succeeds cleanly.
        AtomicInteger focusCount = new AtomicInteger();
        ImagesToolsLock.LockHandle downloadHandle = ImagesToolsLock.tryAcquireOrNotify(
                ImagesToolsLock.Tool.DOWNLOAD_IMAGES,
                () -> true,
                focusCount::incrementAndGet
        );
        Assert.assertNotNull("Initial lock acquisition must succeed", downloadHandle);
        Assert.assertTrue(ImagesToolsLock.isAnyToolActive());
        Assert.assertEquals(ImagesToolsLock.Tool.DOWNLOAD_IMAGES, ImagesToolsLock.getActiveTool());

        // Attempting to open other tools is blocked with focus + message
        Assert.assertFalse(ImagesToolsLock.checkAvailableOrNotify(ImagesToolsLock.Tool.DOWNLOAD_SYMBOLS));
        Assert.assertNull(ImagesToolsLock.tryAcquireOrNotify(
                ImagesToolsLock.Tool.STORAGE_WIZARD, () -> true, () -> {
                }));
        Assert.assertFalse(ImagesToolsLock.checkAvailableOrNotify(ImagesToolsLock.Tool.CHECK_DECK_IMAGES));

        Assert.assertEquals("Each blocked attempt must focus the active window", 3, focusCount.get());
        Assert.assertEquals("Each blocked cross-tool attempt must show a busy message", 3, busyMessages.size());
        for (String msg : busyMessages) {
            Assert.assertTrue("Busy message must name the active window: " + msg,
                    msg.contains("Download Card Images"));
            Assert.assertTrue("Busy message must instruct user to close it first: " + msg,
                    msg.contains("Please close it first"));
        }

        // Positive case: after releasing Download Card Images (e.g. close or internal handoff), wizard opens cleanly
        downloadHandle.release();
        Assert.assertFalse(ImagesToolsLock.isAnyToolActive());
        Assert.assertTrue(ImagesToolsLock.checkAvailableOrNotify(ImagesToolsLock.Tool.STORAGE_WIZARD));

        ImagesToolsLock.LockHandle wizardHandle = ImagesToolsLock.tryAcquireOrNotify(
                ImagesToolsLock.Tool.STORAGE_WIZARD,
                () -> true,
                () -> {
                }
        );
        Assert.assertNotNull("Wizard must acquire lock immediately after previous window released", wizardHandle);
        Assert.assertEquals(ImagesToolsLock.Tool.STORAGE_WIZARD, ImagesToolsLock.getActiveTool());
        Assert.assertEquals("Clean handoff must not show any extra busy messages", 3, busyMessages.size());
        wizardHandle.release();
    }

    @Test
    public void test_GlobalLock_SameToolReclickFocusesExistingWindowWithoutBusyMessage() {
        // User scenario: a player already has Download Card Images open and clicks Download Card Images again
        // from the menu or system tray. The existing window is focused with zero busy popup.
        AtomicInteger focusCount = new AtomicInteger();
        ImagesToolsLock.LockHandle handle = ImagesToolsLock.tryAcquireOrNotify(
                ImagesToolsLock.Tool.DOWNLOAD_IMAGES,
                () -> true,
                focusCount::incrementAndGet
        );
        Assert.assertNotNull(handle);

        Assert.assertFalse(ImagesToolsLock.checkAvailableOrNotify(ImagesToolsLock.Tool.DOWNLOAD_IMAGES));
        Assert.assertNull(ImagesToolsLock.tryAcquireOrNotify(
                ImagesToolsLock.Tool.DOWNLOAD_IMAGES, () -> true, () -> {
                }));

        Assert.assertEquals("Re-clicking the same tool must focus the existing window", 2, focusCount.get());
        Assert.assertTrue("Re-clicking the same tool must not show a busy warning message", busyMessages.isEmpty());
        handle.release();
    }

    @Test
    public void test_GlobalLock_SelfHealsWhenActiveWindowClosesUnexpectedly() {
        // User scenario: an images window closes unexpectedly without calling release(). The liveness check
        // automatically clears the stale lock so the player is never permanently locked out of images tools.
        AtomicBoolean windowAlive = new AtomicBoolean(true);
        ImagesToolsLock.LockHandle staleHandle = ImagesToolsLock.tryAcquireOrNotify(
                ImagesToolsLock.Tool.DOWNLOAD_SYMBOLS,
                windowAlive::get,
                () -> {
                }
        );
        Assert.assertNotNull(staleHandle);
        Assert.assertTrue(ImagesToolsLock.isAnyToolActive());

        // Window disappears without releasing handle
        windowAlive.set(false);
        Assert.assertFalse("Stale lock must auto-release when liveness check returns false",
                ImagesToolsLock.isAnyToolActive());
        Assert.assertNull(ImagesToolsLock.getActiveTool());

        ImagesToolsLock.LockHandle nextHandle = ImagesToolsLock.tryAcquireOrNotify(
                ImagesToolsLock.Tool.CHECK_DECK_IMAGES,
                () -> true,
                () -> {
                }
        );
        Assert.assertNotNull("Next tool must acquire cleanly after self-heal", nextHandle);
        Assert.assertTrue("Self-healed open must not trigger a busy popup", busyMessages.isEmpty());
        nextHandle.release();
    }

    @Test
    public void test_GlobalLock_ReportsFinishingSaveDescriptionAndIgnoresStaleHandleRelease() {
        // User scenario: a player cancels Download Card Images while ZIP archives are still flushing for a moment,
        // then clicks Check Decks. The message explains that Download Card Images is finishing save; once it finishes
        // and Check Decks acquires the lock, an old duplicate release call cannot clear Check Decks's lock.
        AtomicBoolean finishing = new AtomicBoolean(true);
        ImagesToolsLock.LockHandle downloadHandle = ImagesToolsLock.tryAcquireOrNotify(
                ImagesToolsLock.Tool.DOWNLOAD_IMAGES,
                finishing::get,
                () -> {
                },
                () -> ImagesToolsLock.Tool.DOWNLOAD_IMAGES.getDisplayName() + " - finishing save"
        );
        Assert.assertNotNull(downloadHandle);
        Assert.assertEquals("Download Card Images - finishing save", ImagesToolsLock.getActiveToolDescription());

        Assert.assertFalse(ImagesToolsLock.checkAvailableOrNotify(ImagesToolsLock.Tool.CHECK_DECK_IMAGES));
        Assert.assertEquals(1, busyMessages.size());
        Assert.assertTrue("Busy message must include finishing-save context: " + busyMessages.get(0),
                busyMessages.get(0).contains("finishing save"));

        // Download finishes and releases -> Check Decks acquires -> duplicate release of old handle must be a no-op
        finishing.set(false);
        downloadHandle.release();
        ImagesToolsLock.LockHandle deckHandle = ImagesToolsLock.tryAcquireOrNotify(
                ImagesToolsLock.Tool.CHECK_DECK_IMAGES,
                () -> true,
                () -> {
                }
        );
        Assert.assertNotNull(deckHandle);

        downloadHandle.release();
        Assert.assertEquals("Stale handle release must not release a newer tool's lock",
                ImagesToolsLock.Tool.CHECK_DECK_IMAGES, ImagesToolsLock.getActiveTool());
        deckHandle.release();
    }

    @Test
    public void test_FocusInternalFrame_RestoresIconifiedDesktopFrame() throws Exception {
        // User scenario: a player minimized an images dialog to the desktop taskbar while another frame is on top,
        // then clicked the images menu item again; focusInternalFrame must de-iconify, show, and bring it to front.
        SwingUtilities.invokeAndWait(() -> {
            JDesktopPane desktop = new JDesktopPane();
            JInternalFrame frame = new JInternalFrame("Test Images Frame", true, true, true, true);
            JInternalFrame otherFrame = new JInternalFrame("Other Frame", true, true, true, true);
            desktop.add(frame);
            desktop.add(otherFrame);
            frame.setVisible(true);
            otherFrame.setVisible(true);
            otherFrame.toFront();
            try {
                frame.setIcon(true);
            } catch (Exception e) {
                Assert.fail("Unexpected veto iconifying frame: " + e.getMessage());
            }
            Assert.assertTrue(frame.isIcon());
            Assert.assertNull("Iconified internal frame is detached from desktop while minimized", frame.getParent());

            ImagesToolsLock.focusInternalFrame(frame);
            Assert.assertFalse("focusInternalFrame must restore iconified frame", frame.isIcon());
            Assert.assertSame("focusInternalFrame must re-attach restored frame to desktop", desktop, frame.getParent());
            Assert.assertTrue("focusInternalFrame must make restored frame visible", frame.isVisible());
            Assert.assertEquals("focusInternalFrame must move frame to front of desktop z-order",
                    0, desktop.getComponentZOrder(frame));
        });
    }
}
