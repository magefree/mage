package mage.client;

import mage.client.dialog.PreferencesDialog;
import mage.client.themes.ThemeType;
import mage.client.util.EdtCheckingRepaintManager;
import mage.client.util.GUISizeHelper;
import mage.client.util.gui.GuiDisplayUtil;
import org.junit.After;
import org.junit.Assert;
import org.junit.Before;

import javax.swing.LookAndFeel;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.Callable;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.BooleanSupplier;

/**
 * Helper class for Swing / GUI tests in Mage.Client, including combined GUI + background worker tests.
 * Do not extend this class for pure non-GUI unit tests (storage, formats, parsers, lists).
 * <p>
 * It's automaticly save and restore GUI state like theme and look and feel to make sure all tests starts
 * from same clean state (it's important cause JUnit runs in one JVM, so all swing and JVM state shared 
 * beetween them all)
 * <p>
 * Test methods run on the JUnit main thread so background workers, joins, and waits never block the EDT.
 * Wrap Swing component creation, UI mutations, and Swing reads in onSwing(...), and call background
 * services directly from the test thread as in the real client.
 * <p>
 * JUnit 4 lifecycle note: a subclass @After runs before baseTearDown(). If a subclass @After closes
 * image storage or deletes temp directories, call drainSwing() at the start of that @After first.
 *
 * @author JayDi85
 */
public abstract class ClientGuiTestBase {

    @FunctionalInterface
    public interface ThrowingRunnable {
        void run() throws Exception;
    }

    private static final String NIMBUS_LAF_CLASS = "javax.swing.plaf.nimbus.NimbusLookAndFeel";

    private ThemeType savedTheme;
    private String savedLookAndFeelClassName;
    private String savedDialogFontSize;
    private String savedChatFontSize;
    private EdtCheckingRepaintManager.Mode savedEdtCheckMode;

    /**
     * Enables the EDT RepaintManager guard in WARN mode, snapshots UI state, and initializes XMage's
     * theme / LookAndFeel synchronously on the EDT so every GUI test starts from a consistent state.
     */
    @Before
    public final void baseSetUp() throws Exception {
        savedDialogFontSize = PreferencesDialog.getCachedValue(PreferencesDialog.KEY_GUI_DIALOG_FONT_SIZE, null);
        savedChatFontSize = PreferencesDialog.getCachedValue(PreferencesDialog.KEY_GUI_CHAT_FONT_SIZE, null);
        onSwing(() -> {
            savedEdtCheckMode = EdtCheckingRepaintManager.getCurrentMode();
            EdtCheckingRepaintManager.install(EdtCheckingRepaintManager.Mode.WARN);
            EdtCheckingRepaintManager.consumeRecordedViolations();

            savedTheme = PreferencesDialog.getCurrentTheme();
            LookAndFeel laf = UIManager.getLookAndFeel();
            savedLookAndFeelClassName = laf == null ? null : laf.getClass().getName();
        });
    }

    /**
     * Drains queued EDT tasks, restores font sizes, theme, LookAndFeel, GUISizeHelper metrics, and the
     * previous EDT guard mode on the EDT, then fails if any off-EDT Swing mutations were recorded.
     * Marked final so subclass tearDown() methods cannot accidentally override it.
     */
    @After
    public final void baseTearDown() throws Exception {
        List<String> edtViolations;
        try {
            drainSwing();
            onSwing(() -> {
                restoreCachedPreference(PreferencesDialog.KEY_GUI_DIALOG_FONT_SIZE, savedDialogFontSize);
                restoreCachedPreference(PreferencesDialog.KEY_GUI_CHAT_FONT_SIZE, savedChatFontSize);

                if (savedTheme != null) {
                    PreferencesDialog.setCurrentTheme(savedTheme);
                }

                LookAndFeel currentLaf = UIManager.getLookAndFeel();
                String currentLafClassName = currentLaf == null ? null : currentLaf.getClass().getName();
                if (savedLookAndFeelClassName != null && !Objects.equals(savedLookAndFeelClassName, currentLafClassName)) {
                    if (NIMBUS_LAF_CLASS.equals(savedLookAndFeelClassName)) {
                        GuiDisplayUtil.refreshThemeSettings();
                    } else {
                        UIManager.setLookAndFeel(savedLookAndFeelClassName);
                    }
                } else if (NIMBUS_LAF_CLASS.equals(savedLookAndFeelClassName)) {
                    // Re-apply theme colors in case the test mutated UIManager defaults without changing ThemeType
                    GuiDisplayUtil.refreshThemeSettings();
                }

                GUISizeHelper.calculateGUISizes();
            });
            drainSwing();
        } finally {
            edtViolations = EdtCheckingRepaintManager.consumeRecordedViolations();
            if (savedEdtCheckMode != null) {
                EdtCheckingRepaintManager.Mode modeToRestore = savedEdtCheckMode;
                savedEdtCheckMode = null;
                onSwing(() -> EdtCheckingRepaintManager.install(modeToRestore));
            }
        }
        if (!edtViolations.isEmpty()) {
            Assert.fail("Off-EDT Swing mutation(s) detected:\n  " + String.join("\n  ", edtViolations));
        }
    }

    /**
     * Runs a Swing task synchronously on the EDT (or directly if already on the EDT) and rethrows the
     * original Exception or Error unwrapped. Do not call blocking worker waits (join/await/sleep) inside.
     */
    public static <T> T onSwing(Callable<T> task) throws Exception {
        if (SwingUtilities.isEventDispatchThread()) {
            return task.call();
        }
        AtomicReference<T> result = new AtomicReference<>();
        AtomicReference<Throwable> error = new AtomicReference<>();
        SwingUtilities.invokeAndWait(() -> {
            try {
                result.set(task.call());
            } catch (Throwable t) {
                error.set(t);
            }
        });
        Throwable thrown = error.get();
        if (thrown != null) {
            if (thrown instanceof Exception) {
                throw (Exception) thrown;
            }
            if (thrown instanceof Error) {
                throw (Error) thrown;
            }
            throw new RuntimeException(thrown);
        }
        return result.get();
    }

    /**
     * Void overload of onSwing(Callable) for Swing creation, mutations, and assertions.
     */
    public static void onSwing(ThrowingRunnable task) throws Exception {
        onSwing(() -> {
            task.run();
            return null;
        });
    }

    /**
     * Waits for all currently queued SwingUtilities.invokeLater tasks to finish on the EDT.
     * Call from a non-EDT thread after async work and at the start of a subclass @After before cleanup.
     */
    public static void drainSwing() throws Exception {
        if (SwingUtilities.isEventDispatchThread()) {
            throw new IllegalStateException("drainSwing() must be called from a non-EDT thread");
        }
        SwingUtilities.invokeAndWait(() -> {
        });
    }

    /**
     * Polls a Swing UI condition on the EDT until true or timeout (prefer over bare Thread.sleep).
     * Must be called from a non-EDT thread.
     */
    public static void waitForEdt(String description, BooleanSupplier condition, long timeoutMs) throws Exception {
        if (SwingUtilities.isEventDispatchThread()) {
            throw new IllegalStateException("waitForEdt() must be called from a non-EDT thread");
        }
        long deadline = System.currentTimeMillis() + timeoutMs;
        while (System.currentTimeMillis() < deadline) {
            AtomicBoolean matched = new AtomicBoolean(false);
            onSwing(() -> matched.set(condition.getAsBoolean()));
            if (matched.get()) {
                return;
            }
            Thread.sleep(25);
        }
        AtomicBoolean finalCheck = new AtomicBoolean(false);
        onSwing(() -> finalCheck.set(condition.getAsBoolean()));
        Assert.assertTrue(description + " (timed out after " + timeoutMs + " ms)", finalCheck.get());
    }

    /**
     * Switches the active theme synchronously on the EDT and drains queued refresh tasks.
     * Avoid calling PreferencesDialog.setCurrentTheme() off-EDT, which triggers an async LaF switch.
     */
    public static void setThemeOnSwing(ThemeType theme) throws Exception {
        onSwing(() -> PreferencesDialog.setCurrentTheme(theme));
        if (!SwingUtilities.isEventDispatchThread()) {
            drainSwing();
        }
    }

    /**
     * Recalculates GUISizeHelper fonts and scaling metrics synchronously on the EDT.
     */
    public static void calculateGuiSizesOnSwing() throws Exception {
        onSwing(GUISizeHelper::calculateGUISizes);
    }

    /**
     * Returns and clears off-EDT Swing violations recorded so far in the current test.
     * Use only in negative tests that intentionally trigger off-EDT Swing calls to verify guards.
     */
    protected final List<String> consumeEdtViolations() {
        return EdtCheckingRepaintManager.consumeRecordedViolations();
    }

    private static void restoreCachedPreference(String key, String savedValue) {
        String currentValue = PreferencesDialog.getCachedValue(key, null);
        if (Objects.equals(savedValue, currentValue)) {
            return;
        }
        if (savedValue == null) {
            PreferencesDialog.removeValue(key);
        } else {
            PreferencesDialog.saveValue(key, savedValue);
        }
    }
}
