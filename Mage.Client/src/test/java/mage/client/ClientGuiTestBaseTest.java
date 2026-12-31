package mage.client;

import mage.client.dialog.PreferencesDialog;
import mage.client.themes.ThemeType;
import mage.client.util.GUISizeHelper;
import org.junit.Assert;
import org.junit.Test;

import javax.swing.JLabel;
import javax.swing.SwingUtilities;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Verifies ClientGuiTestBase EDT helpers, AssertionError unwrapping, and UI state restoration.
 *
 * @author JayDi85
 */
public class ClientGuiTestBaseTest extends ClientGuiTestBase {

    @Test
    public void test_OnSwing_RunsOnEdtAndUnwrapsAssertionError() throws Exception {
        Assert.assertFalse("Test method must run on JUnit main thread, not EDT",
                SwingUtilities.isEventDispatchThread());

        boolean ranOnEdt = onSwing(SwingUtilities::isEventDispatchThread);
        Assert.assertTrue("onSwing must execute on Swing EDT", ranOnEdt);

        boolean unwrapped = false;
        try {
            onSwing(() -> Assert.fail("expected assertion failure"));
        } catch (AssertionError e) {
            unwrapped = "expected assertion failure".equals(e.getMessage());
        }
        Assert.assertTrue("onSwing must rethrow AssertionError directly without wrapping", unwrapped);
    }

    @Test
    public void test_DrainSwingAndWaitForEdt_ObserveQueuedUpdates() throws Exception {
        AtomicBoolean updated = new AtomicBoolean(false);
        SwingUtilities.invokeLater(() -> updated.set(true));

        drainSwing();
        Assert.assertTrue("drainSwing must wait for queued invokeLater work", updated.get());

        AtomicBoolean delayed = new AtomicBoolean(false);
        SwingUtilities.invokeLater(() -> SwingUtilities.invokeLater(() -> delayed.set(true)));
        waitForEdt("nested invokeLater update", delayed::get, 2000);
        Assert.assertTrue(delayed.get());
    }

    @Test
    public void test_BaseTearDown_RestoresThemeAndFontSize() throws Exception {
        ThemeType initialTheme = onSwing(PreferencesDialog::getCurrentTheme);
        String initialDialogFontSize = PreferencesDialog.getCachedValue(PreferencesDialog.KEY_GUI_DIALOG_FONT_SIZE, null);
        int initialSizePx = onSwing(() -> GUISizeHelper.dialogFont.getSize());

        ThemeType otherTheme = initialTheme == ThemeType.CARBON_FIBER ? ThemeType.DEFAULT : ThemeType.CARBON_FIBER;
        setThemeOnSwing(otherTheme);
        PreferencesDialog.saveValue(PreferencesDialog.KEY_GUI_DIALOG_FONT_SIZE, "24");
        calculateGuiSizesOnSwing();

        Assert.assertEquals(otherTheme, onSwing(PreferencesDialog::getCurrentTheme));
        Assert.assertEquals(24, (int) onSwing(() -> GUISizeHelper.dialogFont.getSize()));

        // Manually invoke lifecycle teardown to prove state is restored cleanly on EDT
        baseTearDown();

        Assert.assertEquals("Theme must be restored after baseTearDown",
                initialTheme, onSwing(PreferencesDialog::getCurrentTheme));
        Assert.assertEquals("Dialog font size preference must be restored after baseTearDown",
                initialDialogFontSize, PreferencesDialog.getCachedValue(PreferencesDialog.KEY_GUI_DIALOG_FONT_SIZE, null));
        Assert.assertEquals("GUISizeHelper font must be recalculated after baseTearDown",
                initialSizePx, (int) onSwing(() -> GUISizeHelper.dialogFont.getSize()));
    }

    @Test
    public void test_EdtGuard_DetectsOffEdtAndBackgroundThreadSwingMutations() throws Exception {
        // Positive case: Swing component creation and updates on EDT produce zero violations
        JLabel label = onSwing(() -> {
            JLabel created = new JLabel("on-edt");
            created.setText("updated-on-edt");
            return created;
        });
        Assert.assertTrue("On-EDT Swing mutations must not be flagged", consumeEdtViolations().isEmpty());

        // Negative case 1: off-EDT mutation on JUnit main thread must be recorded
        label.setText("mutated-on-main");
        List<String> mainViolations = consumeEdtViolations();
        Assert.assertFalse("Off-EDT mutation on main thread must be detected", mainViolations.isEmpty());
        Assert.assertTrue("Violation must report thread and JLabel: " + mainViolations,
                mainViolations.get(0).contains("JLabel"));

        // Negative case 2: off-EDT mutation on a background worker thread must also be recorded
        Thread worker = new Thread(() -> label.setText("mutated-on-worker"), "test-edt-guard-worker");
        worker.start();
        worker.join(5000);
        List<String> workerViolations = consumeEdtViolations();
        Assert.assertFalse("Off-EDT mutation on worker thread must be detected", workerViolations.isEmpty());
        Assert.assertTrue("Violation must include worker thread name: " + workerViolations,
                workerViolations.get(0).contains("test-edt-guard-worker"));
    }
}
