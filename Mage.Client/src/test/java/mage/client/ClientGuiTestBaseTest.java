package mage.client;

import mage.client.dialog.PreferencesDialog;
import mage.client.themes.ThemeType;
import mage.client.util.GUISizeHelper;
import org.junit.Assert;
import org.junit.Test;

import javax.swing.SwingUtilities;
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
}
