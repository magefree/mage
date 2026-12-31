package mage.client.util;

import org.apache.log4j.Logger;

import javax.swing.JComponent;
import javax.swing.RepaintManager;
import javax.swing.SwingUtilities;
import java.awt.Component;
import java.awt.Window;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/** 
 * GUI: helper class to catch all errors with wrong non-swing updates
 * - enabled in GUI tests;
 * - disabled in real client
 * <p>
 * TODO: enable Mode.ERROR, run client and fix all violations (must update GUI from swing thread only)
 * <p>
 * Optional Swing RepaintManager guard that detects off-EDT Swing mutations from any thread.
 * <p>
 * Disabled by default in production (Mode.OFF). Enable in one line via
 * EdtCheckingRepaintManager.install(Mode.WARN / Mode.ERROR) or -Dxmage.guiEdtCheck=off|warn|error.
 *
 * @author JayDi85
 */
public final class EdtCheckingRepaintManager extends RepaintManager {

    public enum Mode {
        OFF,
        WARN,
        ERROR
    }

    public static final String SYSTEM_PROPERTY = "xmage.guiEdtCheck";

    private static final Logger LOGGER = Logger.getLogger(EdtCheckingRepaintManager.class);
    private static final int MAX_RECORDED_VIOLATIONS = 500;

    private static final Object LOCK = new Object();
    private static RepaintManager previousRepaintManager = null;
    private static EdtCheckingRepaintManager activeManager = null;
    private static volatile Mode currentMode = Mode.OFF;

    private final Set<String> violations = new LinkedHashSet<>();

    private EdtCheckingRepaintManager() {
    }

    /**
     * Resolves the requested mode from -Dxmage.guiEdtCheck=off|warn|error, falling back to defaultMode.
     */
    public static Mode resolveMode(Mode defaultMode) {
        Mode fallback = defaultMode == null ? Mode.OFF : defaultMode;
        String raw = System.getProperty(SYSTEM_PROPERTY);
        if (raw == null || raw.trim().isEmpty()) {
            return fallback;
        }
        String normalized = raw.trim().toUpperCase(Locale.ENGLISH);
        try {
            return Mode.valueOf(normalized);
        } catch (IllegalArgumentException ex) {
            LOGGER.warn("Unknown value for -D" + SYSTEM_PROPERTY + "=" + raw + " (expected off|warn|error); using " + fallback);
            return fallback;
        }
    }

    /**
     * One-line startup entry point for the client: installs the guard using -Dxmage.guiEdtCheck
     * if set, or defaultMode otherwise. Does nothing when resolved to Mode.OFF.
     */
    public static void installFromSystemProperty(Mode defaultMode) {
        Mode mode = resolveMode(defaultMode);
        install(mode);
        if (mode != Mode.OFF) {
            LOGGER.info("GUI EDT RepaintManager guard enabled (mode=" + mode + ")");
        }
    }

    /**
     * Switches the global EDT RepaintManager guard mode (OFF restores the previous RepaintManager).
     */
    public static void install(Mode mode) {
        Mode targetMode = mode == null ? Mode.OFF : mode;
        synchronized (LOCK) {
            if (targetMode == Mode.OFF) {
                currentMode = Mode.OFF;
                if (activeManager != null) {
                    activeManager.clearViolations();
                    if (RepaintManager.currentManager(null) == activeManager) {
                        RepaintManager.setCurrentManager(previousRepaintManager);
                    }
                    activeManager = null;
                    previousRepaintManager = null;
                }
                return;
            }

            if (activeManager == null || RepaintManager.currentManager(null) != activeManager) {
                RepaintManager current = RepaintManager.currentManager(null);
                previousRepaintManager = (current instanceof EdtCheckingRepaintManager) ? null : current;
                activeManager = new EdtCheckingRepaintManager();
                RepaintManager.setCurrentManager(activeManager);
            }
            currentMode = targetMode;
        }
    }

    public static Mode getCurrentMode() {
        return currentMode;
    }

    /**
     * Returns and clears all off-EDT violation sites recorded since the last call.
     */
    public static List<String> consumeRecordedViolations() {
        synchronized (LOCK) {
            if (activeManager == null) {
                return Collections.emptyList();
            }
            return activeManager.drainViolations();
        }
    }

    @Override
    public synchronized void addInvalidComponent(JComponent invalidComponent) {
        checkEdt("addInvalidComponent", invalidComponent);
        super.addInvalidComponent(invalidComponent);
    }

    @Override
    public void addDirtyRegion(JComponent c, int x, int y, int w, int h) {
        checkEdt("addDirtyRegion", c);
        super.addDirtyRegion(c, x, y, w, h);
    }

    @Override
    public void addDirtyRegion(Window window, int x, int y, int w, int h) {
        checkEdt("addDirtyRegion", window);
        super.addDirtyRegion(window, x, y, w, h);
    }

    private void checkEdt(String op, Component component) {
        Mode mode = currentMode;
        if (mode == Mode.OFF || SwingUtilities.isEventDispatchThread()) {
            return;
        }

        String site = formatViolationSite(op, component);
        boolean isNewSite = recordViolation(site);
        if (mode == Mode.ERROR) {
            IllegalStateException error = new IllegalStateException("Off-EDT Swing mutation: " + site);
            LOGGER.error(error.getMessage(), error);
            throw error;
        }
        if (isNewSite) {
            LOGGER.warn("Off-EDT Swing mutation: " + site, new Throwable("Off-EDT Swing stack trace"));
        }
    }

    private boolean recordViolation(String site) {
        synchronized (violations) {
            if (violations.contains(site) || violations.size() >= MAX_RECORDED_VIOLATIONS) {
                return false;
            }
            violations.add(site);
            return true;
        }
    }

    private List<String> drainViolations() {
        synchronized (violations) {
            List<String> copy = new ArrayList<>(violations);
            violations.clear();
            return copy;
        }
    }

    private void clearViolations() {
        synchronized (violations) {
            violations.clear();
        }
    }

    private static String formatViolationSite(String op, Component component) {
        StringBuilder site = new StringBuilder();
        site.append(op)
                .append(" on [").append(Thread.currentThread().getName()).append("] for ")
                .append(component == null ? "null" : component.getClass().getSimpleName());
        for (StackTraceElement frame : Thread.currentThread().getStackTrace()) {
            String className = frame.getClassName();
            if ((className.startsWith("mage.") || className.startsWith("org.mage."))
                    && !isInternalGuardClass(className)) {
                site.append(" <- ").append(className)
                        .append('.').append(frame.getMethodName())
                        .append(':').append(frame.getLineNumber());
                break;
            }
        }
        return site.toString();
    }

    private static boolean isInternalGuardClass(String className) {
        return isSameOrInnerClass(className, EdtCheckingRepaintManager.class.getName())
                || isSameOrInnerClass(className, "mage.client.ClientGuiTestBase");
    }

    private static boolean isSameOrInnerClass(String className, String baseClassName) {
        return className.equals(baseClassName) || className.startsWith(baseClassName + "$");
    }
}
