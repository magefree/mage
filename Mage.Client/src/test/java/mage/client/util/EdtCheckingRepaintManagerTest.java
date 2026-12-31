package mage.client.util;

import mage.client.ClientGuiTestBase;
import org.junit.After;
import org.junit.Assert;
import org.junit.Before;
import org.junit.Test;

import javax.swing.JLabel;
import javax.swing.RepaintManager;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

/**
 * Verifies EdtCheckingRepaintManager OFF/WARN/ERROR modes, RepaintManager restoration,
 * and -Dxmage.guiEdtCheck system property resolution.
 *
 * @author JayDi85
 */
public class EdtCheckingRepaintManagerTest {

    private EdtCheckingRepaintManager.Mode savedMode;
    private String savedProperty;

    @Before
    public void setUp() throws Exception {
        savedProperty = System.getProperty(EdtCheckingRepaintManager.SYSTEM_PROPERTY);
        savedMode = EdtCheckingRepaintManager.getCurrentMode();
        ClientGuiTestBase.onSwing(() -> EdtCheckingRepaintManager.install(EdtCheckingRepaintManager.Mode.OFF));
    }

    @After
    public void tearDown() throws Exception {
        if (savedProperty == null) {
            System.clearProperty(EdtCheckingRepaintManager.SYSTEM_PROPERTY);
        } else {
            System.setProperty(EdtCheckingRepaintManager.SYSTEM_PROPERTY, savedProperty);
        }
        EdtCheckingRepaintManager.consumeRecordedViolations();
        ClientGuiTestBase.onSwing(() -> EdtCheckingRepaintManager.install(savedMode));
    }

    @Test
    public void test_OffMode_DisablesGuardAndRestoresPreviousRepaintManager() throws Exception {
        RepaintManager original = ClientGuiTestBase.onSwing(() -> RepaintManager.currentManager(null));
        Assert.assertFalse("Default RepaintManager must not be EdtCheckingRepaintManager when OFF",
                original instanceof EdtCheckingRepaintManager);
        Assert.assertEquals(EdtCheckingRepaintManager.Mode.OFF, EdtCheckingRepaintManager.getCurrentMode());

        JLabel label = ClientGuiTestBase.onSwing(() -> new JLabel("init"));
        label.setText("off-edt-allowed-when-off");
        Assert.assertTrue("OFF mode must not record off-EDT mutations",
                EdtCheckingRepaintManager.consumeRecordedViolations().isEmpty());

        ClientGuiTestBase.onSwing(() -> EdtCheckingRepaintManager.install(EdtCheckingRepaintManager.Mode.WARN));
        Assert.assertTrue("WARN mode must install EdtCheckingRepaintManager",
                ClientGuiTestBase.onSwing(() -> RepaintManager.currentManager(null)) instanceof EdtCheckingRepaintManager);

        ClientGuiTestBase.onSwing(() -> EdtCheckingRepaintManager.install(EdtCheckingRepaintManager.Mode.OFF));
        Assert.assertEquals(EdtCheckingRepaintManager.Mode.OFF, EdtCheckingRepaintManager.getCurrentMode());
        Assert.assertSame("Switching back to OFF must restore the previous RepaintManager",
                original, ClientGuiTestBase.onSwing(() -> RepaintManager.currentManager(null)));
    }

    @Test
    public void test_WarnMode_RecordsAndDeduplicatesOffEdtMutationsWithoutThrowing() throws Exception {
        ClientGuiTestBase.onSwing(() -> EdtCheckingRepaintManager.install(EdtCheckingRepaintManager.Mode.WARN));
        EdtCheckingRepaintManager.consumeRecordedViolations();

        // Positive case: on-EDT mutations produce zero violations
        JLabel label = ClientGuiTestBase.onSwing(() -> {
            JLabel created = new JLabel("on-edt");
            created.setText("updated-on-edt");
            return created;
        });
        Assert.assertTrue("On-EDT mutations must not be recorded in WARN mode",
                EdtCheckingRepaintManager.consumeRecordedViolations().isEmpty());

        // Negative case 1: repeated off-EDT mutation at the same site does not throw and deduplicates to 1 entry
        for (int i = 0; i < 2; i++) {
            label.setText("off-edt-" + i);
        }
        List<String> mainViolations = EdtCheckingRepaintManager.consumeRecordedViolations();
        Assert.assertEquals("Repeated mutation at same call site must deduplicate to one entry: " + mainViolations,
                1, mainViolations.size());
        Assert.assertTrue("Violation must report JLabel and call site: " + mainViolations.get(0),
                mainViolations.get(0).contains("JLabel")
                        && mainViolations.get(0).contains("EdtCheckingRepaintManagerTest"));

        // Negative case 2: background worker thread mutation is recorded without throwing
        AtomicReference<Throwable> workerError = new AtomicReference<>();
        Thread worker = new Thread(() -> {
            try {
                label.setText("off-edt-worker");
            } catch (Throwable t) {
                workerError.set(t);
            }
        }, "test-edt-warn-worker");
        worker.start();
        worker.join(5000);
        Assert.assertNull("WARN mode must not throw on off-EDT mutations", workerError.get());

        List<String> workerViolations = EdtCheckingRepaintManager.consumeRecordedViolations();
        Assert.assertEquals(1, workerViolations.size());
        Assert.assertTrue("Worker violation must include thread name: " + workerViolations.get(0),
                workerViolations.get(0).contains("test-edt-warn-worker"));
    }

    @Test
    public void test_ErrorMode_ThrowsOnOffEdtAndAllowsEdt() throws Exception {
        ClientGuiTestBase.onSwing(() -> EdtCheckingRepaintManager.install(EdtCheckingRepaintManager.Mode.ERROR));
        EdtCheckingRepaintManager.consumeRecordedViolations();

        // Positive case: on-EDT mutations succeed without throwing
        JLabel label = ClientGuiTestBase.onSwing(() -> {
            JLabel created = new JLabel("on-edt");
            created.setText("updated-on-edt");
            return created;
        });
        Assert.assertTrue("On-EDT mutations must not record violations in ERROR mode",
                EdtCheckingRepaintManager.consumeRecordedViolations().isEmpty());

        // Negative case 1: off-EDT mutation on main thread throws IllegalStateException
        IllegalStateException mainThrown = null;
        try {
            label.setText("off-edt-main-error");
        } catch (IllegalStateException ex) {
            mainThrown = ex;
        }
        Assert.assertNotNull("ERROR mode must throw IllegalStateException on off-EDT mutation", mainThrown);
        Assert.assertTrue("Exception message must describe off-EDT JLabel mutation: " + mainThrown.getMessage(),
                mainThrown.getMessage().contains("Off-EDT Swing mutation")
                        && mainThrown.getMessage().contains("JLabel"));
        Assert.assertFalse("ERROR mode must also record the violation",
                EdtCheckingRepaintManager.consumeRecordedViolations().isEmpty());

        // Negative case 2: off-EDT mutation on a background thread throws IllegalStateException
        AtomicReference<Throwable> workerError = new AtomicReference<>();
        Thread worker = new Thread(() -> {
            try {
                label.setText("off-edt-worker-error");
            } catch (Throwable t) {
                workerError.set(t);
            }
        }, "test-edt-error-worker");
        worker.start();
        worker.join(5000);
        Assert.assertTrue("Worker thread must receive IllegalStateException in ERROR mode, got: " + workerError.get(),
                workerError.get() instanceof IllegalStateException);
        Assert.assertTrue("Worker exception message must contain thread name: " + workerError.get().getMessage(),
                workerError.get().getMessage().contains("test-edt-error-worker"));
    }

    @Test
    public void test_ResolveModeAndInstallFromSystemProperty() throws Exception {
        System.clearProperty(EdtCheckingRepaintManager.SYSTEM_PROPERTY);
        Assert.assertEquals(EdtCheckingRepaintManager.Mode.OFF,
                EdtCheckingRepaintManager.resolveMode(EdtCheckingRepaintManager.Mode.OFF));
        Assert.assertEquals(EdtCheckingRepaintManager.Mode.WARN,
                EdtCheckingRepaintManager.resolveMode(EdtCheckingRepaintManager.Mode.WARN));
        Assert.assertEquals(EdtCheckingRepaintManager.Mode.OFF,
                EdtCheckingRepaintManager.resolveMode(null));

        System.setProperty(EdtCheckingRepaintManager.SYSTEM_PROPERTY, "  WaRn  ");
        Assert.assertEquals(EdtCheckingRepaintManager.Mode.WARN,
                EdtCheckingRepaintManager.resolveMode(EdtCheckingRepaintManager.Mode.OFF));

        System.setProperty(EdtCheckingRepaintManager.SYSTEM_PROPERTY, "error");
        ClientGuiTestBase.onSwing(() -> EdtCheckingRepaintManager.installFromSystemProperty(EdtCheckingRepaintManager.Mode.OFF));
        Assert.assertEquals(EdtCheckingRepaintManager.Mode.ERROR, EdtCheckingRepaintManager.getCurrentMode());
        Assert.assertTrue(ClientGuiTestBase.onSwing(() -> RepaintManager.currentManager(null)) instanceof EdtCheckingRepaintManager);

        System.setProperty(EdtCheckingRepaintManager.SYSTEM_PROPERTY, "off");
        ClientGuiTestBase.onSwing(() -> EdtCheckingRepaintManager.installFromSystemProperty(EdtCheckingRepaintManager.Mode.ERROR));
        Assert.assertEquals(EdtCheckingRepaintManager.Mode.OFF, EdtCheckingRepaintManager.getCurrentMode());
        Assert.assertFalse(ClientGuiTestBase.onSwing(() -> RepaintManager.currentManager(null)) instanceof EdtCheckingRepaintManager);

        System.setProperty(EdtCheckingRepaintManager.SYSTEM_PROPERTY, "unknown_value");
        Assert.assertEquals("Invalid property value must fall back to default mode",
                EdtCheckingRepaintManager.Mode.WARN,
                EdtCheckingRepaintManager.resolveMode(EdtCheckingRepaintManager.Mode.WARN));
    }
}
