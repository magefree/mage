package mage.client.components.tray;

import java.awt.*;
import java.util.function.Consumer;
import javax.swing.Timer;
import mage.client.MageFrame;
import mage.util.ThreadUtils;
import org.apache.log4j.Logger;
import org.mage.plugins.card.utils.impl.ImageManagerImpl;

/**
 * System tray integration and icon blinking (all TrayIcon access runs on the Swing EDT).
 *
 * @author noxx, JayDi85
 */
public enum MageTray {

    instance;

    private static final Logger log = Logger.getLogger(MageTray.class);
    private static final int BLINK_INTERVAL_MS = 600;

    private Image mainImage;
    private Image flashedImage;
    private TrayIcon trayIcon;
    private Timer blinkTimer;
    private boolean showingFlashedImage;
    private int blinkIntervalMs = BLINK_INTERVAL_MS;
    private Consumer<Image> imageSinkForTests;
    private Consumer<String> messageSinkForTests;

    public void install() {
        ThreadUtils.runInSwingThread(this::installOnEdt);
    }

    private void installOnEdt() {
        if (trayIcon != null) {
            return;
        }
        if (!SystemTray.isSupported()) {
            log.warn("SystemTray is not supported");
            return;
        }

        try {
            Image loadedMain = ImageManagerImpl.instance.getAppSmallImage();
            Image loadedFlashed = ImageManagerImpl.instance.getAppFlashedImage();
            if (loadedMain == null || loadedFlashed == null) {
                log.warn("SystemTray icons could not be loaded");
                return;
            }

            TrayIcon icon = new TrayIcon(loadedMain);
            icon.setImageAutoSize(true);

            icon.addActionListener(e -> {
                stopBlink();
                MageFrame frame = MageFrame.getInstance();
                frame.setVisible(true);
                frame.setState(Frame.NORMAL);
            });

            final SystemTray tray = SystemTray.getSystemTray();

            final PopupMenu popup = new PopupMenu();

            MenuItem imagesItem = new MenuItem("Download images");
            MenuItem iconsItem = new MenuItem("Download icons");
            MenuItem stopBlinkItem = new MenuItem("Stop blinking");
            MenuItem preferencesItem = new MenuItem("Preferences...");
            MenuItem aboutItem = new MenuItem("About Mage");
            MenuItem exitItem = new MenuItem("Exit");

            imagesItem.addActionListener(e -> MageFrame.getInstance().downloadImages());

            iconsItem.addActionListener(e -> MageFrame.getInstance().downloadAdditionalResources());

            stopBlinkItem.addActionListener(e -> stopBlink());

            preferencesItem.addActionListener(e -> MageFrame.getInstance().btnPreferencesActionPerformed(null));

            aboutItem.addActionListener(e -> MageFrame.getInstance().btnAboutActionPerformed(null));

            exitItem.addActionListener(e -> MageFrame.getInstance().exitApp());

            popup.add(imagesItem);
            popup.add(iconsItem);
            popup.add(stopBlinkItem);
            popup.add(preferencesItem);
            popup.addSeparator();
            popup.add(aboutItem);
            popup.addSeparator();
            popup.add(exitItem);

            icon.setPopupMenu(popup);

            try {
                tray.add(icon);
                this.mainImage = loadedMain;
                this.flashedImage = loadedFlashed;
                this.trayIcon = icon;
            } catch (AWTException e) {
                log.error("TrayIcon could not be added: ", e);
            }
        } catch (Exception e) {
            log.error(e);
        }
    }

    public void blink() {
        ThreadUtils.runInSwingThread(this::startBlinkOnEdt);
    }

    public void stopBlink() {
        ThreadUtils.runInSwingThread(this::stopBlinkOnEdt);
    }

    public void displayMessage(String message) {
        ThreadUtils.runInSwingThread(() -> displayMessageOnEdt(message));
    }

    private boolean hasTrayTargetOnEdt() {
        return trayIcon != null || imageSinkForTests != null || messageSinkForTests != null;
    }

    private void startBlinkOnEdt() {
        if (!hasTrayTargetOnEdt() || mainImage == null || flashedImage == null) {
            return;
        }
        if (blinkTimer != null && blinkTimer.isRunning()) {
            return;
        }
        showingFlashedImage = false;
        if (blinkTimer == null) {
            blinkTimer = new Timer(blinkIntervalMs, e -> toggleBlinkImageOnEdt());
            blinkTimer.setInitialDelay(0);
        } else {
            blinkTimer.setDelay(blinkIntervalMs);
        }
        blinkTimer.start();
    }

    private void toggleBlinkImageOnEdt() {
        if (!hasTrayTargetOnEdt() || mainImage == null || flashedImage == null) {
            stopBlinkOnEdt();
            return;
        }
        showingFlashedImage = !showingFlashedImage;
        applyImageOnEdt(showingFlashedImage ? flashedImage : mainImage);
    }

    private void stopBlinkOnEdt() {
        boolean wasBlinking = (blinkTimer != null && blinkTimer.isRunning()) || showingFlashedImage;
        if (blinkTimer != null) {
            blinkTimer.stop();
        }
        showingFlashedImage = false;
        if (wasBlinking && hasTrayTargetOnEdt() && mainImage != null) {
            applyImageOnEdt(mainImage);
        }
    }

    private void applyImageOnEdt(Image image) {
        if (image == null) {
            return;
        }
        try {
            if (imageSinkForTests != null) {
                imageSinkForTests.accept(image);
            }
            if (trayIcon != null) {
                trayIcon.setImage(image);
            }
        } catch (Exception e) {
            log.warn("SystemTray icon update failed, stopping blink: " + e.getMessage(), e);
            if (blinkTimer != null) {
                blinkTimer.stop();
            }
            showingFlashedImage = false;
        }
    }

    private void displayMessageOnEdt(String message) {
        try {
            if (messageSinkForTests != null) {
                messageSinkForTests.accept(message);
            }
            if (trayIcon != null) {
                trayIcon.displayMessage("Mage", message, TrayIcon.MessageType.INFO);
            }
        } catch (Exception e) {
            log.warn("SystemTray message display failed: " + e.getMessage(), e);
        }
    }

    void installForTests(Image main, Image flashed, int intervalMs,
                         Consumer<Image> imageSink, Consumer<String> messageSink) {
        ThreadUtils.ensureRunInGUISwingThread();
        stopBlinkOnEdt();
        this.blinkTimer = null;
        this.trayIcon = null;
        this.blinkIntervalMs = Math.max(1, intervalMs);
        this.mainImage = main;
        this.flashedImage = flashed;
        this.imageSinkForTests = imageSink;
        this.messageSinkForTests = messageSink;
    }

    void resetForTests() {
        ThreadUtils.ensureRunInGUISwingThread();
        stopBlinkOnEdt();
        this.blinkTimer = null;
        this.trayIcon = null;
        this.mainImage = null;
        this.flashedImage = null;
        this.blinkIntervalMs = BLINK_INTERVAL_MS;
        this.imageSinkForTests = null;
        this.messageSinkForTests = null;
    }

    boolean isBlinkingForTests() {
        ThreadUtils.ensureRunInGUISwingThread();
        return blinkTimer != null && blinkTimer.isRunning();
    }
}
