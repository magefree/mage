package mage.util;

import org.junit.Assert;
import org.junit.Test;

import javax.swing.SwingUtilities;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Tests ThreadUtils Swing EDT execution helpers.
 *
 * @author JayDi85
 */
public class ThreadUtilsTest {

    @Test
    public void test_RunInSwingThread_RunsImmediatelyOnEdtAndDispatchesOffEdt() throws Exception {
        Assert.assertFalse("Test thread must not be Swing EDT", SwingUtilities.isEventDispatchThread());

        // Off-EDT call must dispatch onto the Swing EDT asynchronously
        CountDownLatch latch = new CountDownLatch(1);
        AtomicBoolean offEdtRanOnSwing = new AtomicBoolean(false);
        ThreadUtils.runInSwingThread(() -> {
            offEdtRanOnSwing.set(SwingUtilities.isEventDispatchThread());
            latch.countDown();
        });
        Assert.assertTrue("Off-EDT task must execute on Swing EDT promptly", latch.await(5, TimeUnit.SECONDS));
        Assert.assertTrue("Off-EDT task must execute on Swing EDT", offEdtRanOnSwing.get());

        // On-EDT call must run synchronously before runInSwingThread returns
        AtomicBoolean onEdtRanImmediately = new AtomicBoolean(false);
        SwingUtilities.invokeAndWait(() -> {
            AtomicBoolean ranInside = new AtomicBoolean(false);
            ThreadUtils.runInSwingThread(() -> ranInside.set(SwingUtilities.isEventDispatchThread()));
            onEdtRanImmediately.set(ranInside.get());
        });
        Assert.assertTrue("On-EDT task must run immediately without deferring via invokeLater",
                onEdtRanImmediately.get());
    }
}
