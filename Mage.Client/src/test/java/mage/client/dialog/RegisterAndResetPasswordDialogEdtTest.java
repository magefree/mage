package mage.client.dialog;

import mage.client.ClientGuiTestBase;
import mage.remote.Connection;
import org.junit.Assert;
import org.junit.Test;

import javax.swing.SwingUtilities;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Verifies RegisterUserDialog and ResetPasswordDialog update Swing controls on the EDT
 * rather than inside SwingWorker.doInBackground().
 *
 * @author JayDi85
 */
public class RegisterAndResetPasswordDialogEdtTest extends ClientGuiTestBase {

    @Test
    public void test_RegisterUserDialog_UpdatesStatusAndButtonOnEdtWithoutOffEdtWorkerMutations() throws Exception {
        CountDownLatch workerEntered = new CountDownLatch(1);
        CountDownLatch releaseWorker = new CountDownLatch(1);
        AtomicBoolean workerRanOffEdt = new AtomicBoolean(false);

        RegisterUserDialog dialog = onSwing(() -> new RegisterUserDialog() {
            @Override
            boolean executeRegister(Connection connection) {
                workerRanOffEdt.set(!SwingUtilities.isEventDispatchThread());
                workerEntered.countDown();
                try {
                    releaseWorker.await(5, TimeUnit.SECONDS);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
                return false;
            }

            @Override
            void finishConnecting() {
                // no server session in unit test
            }
        });

        try {
            onSwing(() -> {
                dialog.fillFieldsForTests("127.0.0.1", "17171", "testuser", "secret123", "test@example.com");
                dialog.getRegisterButtonForTests().doClick();
                Assert.assertEquals("Connecting...", dialog.getStatusLabelForTests().getText());
                Assert.assertFalse("Register button must be disabled immediately on EDT",
                        dialog.getRegisterButtonForTests().isEnabled());
            });

            Assert.assertTrue("Registration SwingWorker must start", workerEntered.await(5, TimeUnit.SECONDS));
            Assert.assertTrue("Registration network call must run off-EDT", workerRanOffEdt.get());
        } finally {
            releaseWorker.countDown();
        }

        waitForEdt("register task finishes and re-enables Register button",
                () -> dialog.getRegisterButtonForTests().isEnabled(), 5000);
        Assert.assertEquals("Could not register", onSwing(() -> dialog.getStatusLabelForTests().getText()));
    }

    @Test
    public void test_ResetPasswordDialog_AuthTokenAndResetTasksUpdateUiOnEdtOnly() throws Exception {
        CountDownLatch authEntered = new CountDownLatch(1);
        CountDownLatch releaseAuth = new CountDownLatch(1);
        CountDownLatch resetEntered = new CountDownLatch(1);
        CountDownLatch releaseReset = new CountDownLatch(1);
        AtomicBoolean authRanOffEdt = new AtomicBoolean(false);
        AtomicBoolean resetRanOffEdt = new AtomicBoolean(false);

        ResetPasswordDialog dialog = onSwing(() -> new ResetPasswordDialog() {
            @Override
            boolean executeEmailAuthToken(Connection connection) {
                authRanOffEdt.set(!SwingUtilities.isEventDispatchThread());
                authEntered.countDown();
                try {
                    releaseAuth.await(5, TimeUnit.SECONDS);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
                return false;
            }

            @Override
            boolean executeResetPassword(Connection connection) {
                resetRanOffEdt.set(!SwingUtilities.isEventDispatchThread());
                resetEntered.countDown();
                try {
                    releaseReset.await(5, TimeUnit.SECONDS);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
                return false;
            }

            @Override
            void finishConnecting() {
                // no server session in unit test
            }
        });

        try {
            onSwing(() -> {
                dialog.fillFieldsForTests("127.0.0.1", "17171", "test@example.com", "tok123", "newpass123");
                dialog.getAuthTokenButtonForTests().doClick();
                Assert.assertEquals("Connecting...", dialog.getStatusLabelForTests().getText());
                Assert.assertFalse("Auth token button must be disabled immediately on EDT",
                        dialog.getAuthTokenButtonForTests().isEnabled());
                Assert.assertFalse("Submit password button must be disabled immediately on EDT",
                        dialog.getSubmitNewPasswordButtonForTests().isEnabled());
            });
            Assert.assertTrue("GetAuthToken SwingWorker must start", authEntered.await(5, TimeUnit.SECONDS));
            Assert.assertTrue("GetAuthToken network call must run off-EDT", authRanOffEdt.get());
        } finally {
            releaseAuth.countDown();
        }

        waitForEdt("auth token task finishes and re-enables buttons",
                () -> dialog.getAuthTokenButtonForTests().isEnabled()
                        && dialog.getSubmitNewPasswordButtonForTests().isEnabled(), 5000);
        Assert.assertEquals("There was an issue while requesting an auth token.",
                onSwing(() -> dialog.getStatusLabelForTests().getText()));

        try {
            onSwing(() -> {
                dialog.getSubmitNewPasswordButtonForTests().doClick();
                Assert.assertEquals("Connecting...", dialog.getStatusLabelForTests().getText());
                Assert.assertFalse(dialog.getAuthTokenButtonForTests().isEnabled());
                Assert.assertFalse(dialog.getSubmitNewPasswordButtonForTests().isEnabled());
            });
            Assert.assertTrue("ResetPassword SwingWorker must start", resetEntered.await(5, TimeUnit.SECONDS));
            Assert.assertTrue("ResetPassword network call must run off-EDT", resetRanOffEdt.get());
        } finally {
            releaseReset.countDown();
        }

        waitForEdt("reset password task finishes and re-enables buttons",
                () -> dialog.getAuthTokenButtonForTests().isEnabled()
                        && dialog.getSubmitNewPasswordButtonForTests().isEnabled(), 5000);
        Assert.assertEquals("There was an issue while resetting password.",
                onSwing(() -> dialog.getStatusLabelForTests().getText()));
    }
}
