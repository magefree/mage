package org.mage.plugins.card.dl;

import mage.client.ClientGuiTestBase;
import org.junit.Assert;
import org.junit.Test;
import org.mage.plugins.card.dl.DownloadJob.Destination;
import org.mage.plugins.card.dl.DownloadJob.State;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.OutputStream;

/**
 * Verifies Downloader and DownloadGui dispatch all Swing progress bar and panel updates onto the EDT.
 *
 * @author JayDi85
 */
public class DownloadGuiEdtTest extends ClientGuiTestBase {

    private static Destination alreadyValidDestination() {
        return new Destination() {
            @Override
            public OutputStream open() {
                return new ByteArrayOutputStream();
            }

            @Override
            public boolean exists() {
                return true;
            }

            @Override
            public boolean isValid() {
                return true;
            }

            @Override
            public void delete() {
            }
        };
    }

    @Test
    public void test_DownloaderWorkers_ProgressStateAndErrorUpdatesDispatchOntoEdt() throws Exception {
        Downloader downloader = new Downloader();
        DownloadGui gui = onSwing(() -> new DownloadGui(downloader));

        DownloadJob validJob1 = new DownloadJob("symbol-W", "http://localhost/w.svg", alreadyValidDestination(), false);
        DownloadJob validJob2 = new DownloadJob("symbol-U", "http://localhost/u.svg", alreadyValidDestination(), false);
        DownloadJob failingPrepareJob = new DownloadJob("symbol-err", "http://localhost/err.svg", alreadyValidDestination(), false) {
            @Override
            public void onPreparing() throws Exception {
                setMessage("Preparing symbol-err...");
                throw new IOException("simulated prepare failure");
            }
        };

        onSwing(() -> {
            downloader.add(validJob1);
            downloader.add(validJob2);
            downloader.add(failingPrepareJob);
        });

        try {
            // Exact production worker flow from CardPluginImpl.downloadSymbols()
            downloader.publishAllJobs();
            downloader.waitFinished();
        } finally {
            downloader.cleanup();
        }
        drainSwing();

        Assert.assertEquals(State.FINISHED, validJob1.getState());
        Assert.assertEquals(State.FINISHED, validJob2.getState());
        Assert.assertEquals(State.ABORTED, failingPrepareJob.getState());
        Assert.assertEquals(1, (int) onSwing(() -> validJob1.getProgress().getValue()));
        Assert.assertEquals(1, (int) onSwing(() -> validJob2.getProgress().getValue()));
        Assert.assertEquals(3, (int) onSwing(() -> gui.getProgressBarForTests().getMaximum()));
        Assert.assertEquals("2/3", onSwing(() -> gui.getProgressBarForTests().getString()));
    }

    @Test
    public void test_OffEdtJobUpdates_DispatchOntoEdt() throws Exception {
        Downloader downloader = new Downloader();
        DownloadGui gui = onSwing(() -> new DownloadGui(downloader));
        DownloadJob job = new DownloadJob("symbol-R", "http://localhost/r.svg", alreadyValidDestination(), false);

        try {
            onSwing(() -> downloader.add(job));

            Thread worker = new Thread(() -> {
                job.setMessage("Downloading R...");
                job.setState(State.FINISHED);
            }, "test-symbols-off-edt-worker");
            worker.start();
            worker.join(5000);
            drainSwing();

            Assert.assertEquals(State.FINISHED, job.getState());
            Assert.assertEquals("1/1", onSwing(() -> gui.getProgressBarForTests().getString()));
        } finally {
            downloader.publishAllJobs();
            downloader.cleanup();
        }
    }
}
