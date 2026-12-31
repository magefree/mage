package mage.client.components.tray;

import mage.client.ClientGuiTestBase;
import org.junit.After;
import org.junit.Assert;
import org.junit.Before;
import org.junit.Test;

import javax.swing.SwingUtilities;
import java.awt.Image;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Verifies MageTray EDT-only blinking, clean restart after stop, message dispatch, and null-icon safety.
 *
 * @author JayDi85
 */
public class MageTrayTest extends ClientGuiTestBase {

    @Before
    public void setUp() throws Exception {
        onSwing(MageTray.instance::resetForTests);
    }

    @After
    public void tearDown() throws Exception {
        drainSwing();
        onSwing(MageTray.instance::resetForTests);
    }

    @Test
    public void test_NotInstalled_BlinkStopAndDisplayMessageAreNoOps() throws Exception {
        MageTray.instance.blink();
        MageTray.instance.displayMessage("Your game has started!");
        MageTray.instance.stopBlink();
        drainSwing();

        Assert.assertFalse("Blink must not start when tray icon is not installed",
                onSwing(MageTray.instance::isBlinkingForTests));
    }

    @Test
    public void test_NullImages_BlinkDoesNotStartOrThrow() throws Exception {
        Image mainImg = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
        List<Image> applied = Collections.synchronizedList(new ArrayList<>());

        onSwing(() -> MageTray.instance.installForTests(mainImg, null, 20, applied::add, null));
        MageTray.instance.blink();
        drainSwing();
        Assert.assertFalse("Blink must not start when flashedImage is null",
                onSwing(MageTray.instance::isBlinkingForTests));
        Assert.assertTrue("No image update must occur when flashedImage is null", applied.isEmpty());

        onSwing(() -> MageTray.instance.installForTests(null, mainImg, 20, applied::add, null));
        MageTray.instance.blink();
        MageTray.instance.stopBlink();
        drainSwing();
        Assert.assertFalse("Blink must not start when mainImage is null",
                onSwing(MageTray.instance::isBlinkingForTests));
        Assert.assertTrue("No image update must occur when mainImage is null", applied.isEmpty());
    }

    @Test
    public void test_BlinkAndStopBlink_RunOnEdtAlternateImagesAndRestartCleanly() throws Exception {
        Image mainImg = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
        Image flashedImg = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
        List<Image> applied = Collections.synchronizedList(new ArrayList<>());
        AtomicBoolean allOnEdt = new AtomicBoolean(true);

        onSwing(() -> MageTray.instance.installForTests(mainImg, flashedImg, 25, img -> {
            if (!SwingUtilities.isEventDispatchThread()) {
                allOnEdt.set(false);
            }
            applied.add(img);
        }, null));

        // Call blink() off-EDT (simulating background notification caller)
        MageTray.instance.blink();
        waitForEdt("tray blink toggles between flashed and main images", () -> applied.size() >= 3, 2000);

        Assert.assertTrue("All tray icon image updates must run on the Swing EDT", allOnEdt.get());
        Assert.assertTrue("Blink timer must be running", onSwing(MageTray.instance::isBlinkingForTests));
        Assert.assertSame("First blink tick must show flashed image", flashedImg, applied.get(0));
        Assert.assertSame("Second blink tick must show main image", mainImg, applied.get(1));
        Assert.assertSame("Third blink tick must show flashed image again", flashedImg, applied.get(2));

        // Stop blinking off-EDT and immediately restart (must not drop restart like old state==3 sleep loop)
        MageTray.instance.stopBlink();
        drainSwing();
        Assert.assertFalse("Blink timer must stop immediately on stopBlink()",
                onSwing(MageTray.instance::isBlinkingForTests));
        Assert.assertSame("stopBlink() must restore main image", mainImg, applied.get(applied.size() - 1));

        int countAfterStop = applied.size();
        MageTray.instance.blink();
        waitForEdt("tray blink restarts cleanly right after stopBlink()", () -> applied.size() >= countAfterStop + 2, 2000);
        Assert.assertTrue("Restarted blink updates must also run on EDT", allOnEdt.get());
        Assert.assertSame("Restarted blink must start with flashed image", flashedImg, applied.get(countAfterStop));

        MageTray.instance.stopBlink();
        drainSwing();
        Assert.assertFalse(onSwing(MageTray.instance::isBlinkingForTests));
        Assert.assertSame(mainImg, applied.get(applied.size() - 1));
    }

    @Test
    public void test_DisplayMessage_DispatchesOntoEdt() throws Exception {
        Image mainImg = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
        Image flashedImg = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
        List<String> messages = Collections.synchronizedList(new ArrayList<>());
        AtomicBoolean allOnEdt = new AtomicBoolean(true);

        onSwing(() -> MageTray.instance.installForTests(mainImg, flashedImg, 25, null, msg -> {
            if (!SwingUtilities.isEventDispatchThread()) {
                allOnEdt.set(false);
            }
            messages.add(msg);
        }));

        MageTray.instance.displayMessage("Your game has started!");
        drainSwing();

        Assert.assertEquals(Collections.singletonList("Your game has started!"), messages);
        Assert.assertTrue("Tray message delivery must run on the Swing EDT", allOnEdt.get());
    }

    @Test
    public void test_NativeTrayFailureMidSession_StopsBlinkingAndDoesNotThrow() throws Exception {
        Image mainImg = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
        Image flashedImg = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
        AtomicInteger imageAttempts = new AtomicInteger();
        AtomicInteger messageAttempts = new AtomicInteger();

        onSwing(() -> MageTray.instance.installForTests(mainImg, flashedImg, 20, img -> {
            imageAttempts.incrementAndGet();
            throw new UnsupportedOperationException("Simulated lost OS system tray");
        }, msg -> {
            messageAttempts.incrementAndGet();
            throw new UnsupportedOperationException("Simulated lost OS system tray");
        }));

        MageTray.instance.blink();
        waitForEdt("failed tray update must attempt once and stop blinking", () -> imageAttempts.get() >= 1, 2000);
        drainSwing();

        Assert.assertFalse("Blink timer must stop automatically after a native tray update failure",
                onSwing(MageTray.instance::isBlinkingForTests));
        Assert.assertEquals("Failed tray update must not keep retrying in a loop", 1, imageAttempts.get());

        MageTray.instance.displayMessage("Your game has started!");
        drainSwing();
        Assert.assertEquals("displayMessage failure must be caught without throwing", 1, messageAttempts.get());
    }
}
