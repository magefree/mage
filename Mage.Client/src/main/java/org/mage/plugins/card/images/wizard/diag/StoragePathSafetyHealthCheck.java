package org.mage.plugins.card.images.wizard.diag;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.BooleanSupplier;

/**
 * Images: quick health check detecting non-standard or risky filesystem paths for an image collection
 * <p>
 * Flags real-world Windows/cross-platform path hazards:
 * - non-ASCII characters (umlauts, Cyrillic, accented letters, CJK) that can break Java/SVG file loading
 * - special URL/URI characters (!, #, %, ;) or spaces in the collection path
 * - overly long root paths (>= 120 chars, risking Windows MAX_PATH 260-char failures on long card names)
 * - risky locations such as Downloads, Temp/Tmp, OneDrive, or Program Files
 * <p>
 * Recommendation adapts automatically: if the default ~/xmage/images folder itself contains non-ASCII
 * characters (due to the OS user account name), recommends picking a clean ASCII root folder instead.
 *
 * @author JayDi85
 */
public final class StoragePathSafetyHealthCheck implements ImageHealthCheck {

    public static final String CHECK_ID = "storage-path-safety";
    public static final int LONG_PATH_WARNING_THRESHOLD = 120;
    private static final String SPECIAL_PATH_CHARS = "!#%;";

    @Override
    public String getId() {
        return CHECK_ID;
    }

    @Override
    public String getCategory() {
        return "Path Safety";
    }

    @Override
    public List<ImageHealthIssue> check(ImageCollectionSnapshot snapshot,
                                        ImageDiagnosticsMode mode,
                                        BooleanSupplier cancelCheck) {
        List<ImageHealthIssue> issues = new ArrayList<>();
        Path root = snapshot.getRootPath();
        String pathStr = root.toString();

        List<String> warningReasons = new ArrayList<>();
        if (hasNonAscii(root)) {
            warningReasons.add("contains non-ASCII characters (such as umlauts or accented letters)");
        }
        if (hasSpecialPathChars(root)) {
            warningReasons.add("contains special characters (!, #, %, ;)");
        }
        String riskyFolder = detectRiskyLocationReason(root);
        if (riskyFolder != null) {
            warningReasons.add(riskyFolder);
        }
        if (pathStr.length() >= LONG_PATH_WARNING_THRESHOLD) {
            warningReasons.add("path is very long (" + pathStr.length() + " chars; risks Windows 260-char path limit)");
        }

        boolean hasSpaces = hasSpaces(root);
        boolean defaultHasNonAscii = hasNonAscii(snapshot.getDefaultImagesDir());
        String moveHint = defaultHasNonAscii
                ? "Consider moving the image collection to a simple ASCII folder without spaces (for example, C:\\XMage\\images)."
                : "Consider moving the image collection to a dedicated folder such as " + snapshot.getDefaultImagesDir() + ".";

        if (!warningReasons.isEmpty()) {
            if (hasSpaces) {
                warningReasons.add("contains spaces");
            }
            issues.add(ImageHealthIssue.builder(
                            CHECK_ID,
                            getCategory(),
                            ImageHealthSeverity.WARNING,
                            "Non-standard or risky image collection path"
                    )
                    .details("Current path " + pathStr + " " + String.join("; ", warningReasons) + ". " + moveHint)
                    .impactText(warningReasons.size() + " path risk(s)")
                    .affectedCount(warningReasons.size())
                    .samplePath(pathStr)
                    .plannedActionText("Move collection to a clean folder")
                    .build());
        } else if (hasSpaces) {
            issues.add(ImageHealthIssue.builder(
                            CHECK_ID + "-spaces",
                            getCategory(),
                            ImageHealthSeverity.INFO,
                            "Image collection path contains spaces"
                    )
                    .details("Current path " + pathStr + " contains spaces. Usually works, but a path without spaces avoids edge cases on some systems. " + moveHint)
                    .impactText("Advisory")
                    .affectedCount(1)
                    .samplePath(pathStr)
                    .plannedActionText("Optional: move to path without spaces")
                    .build());
        }

        return issues;
    }

    public static boolean hasNonAscii(Path path) {
        if (path == null) {
            return false;
        }
        String s = path.toString();
        for (int i = 0; i < s.length(); i++) {
            if (s.charAt(i) > 127) {
                return true;
            }
        }
        return false;
    }

    public static boolean hasSpecialPathChars(Path path) {
        if (path == null) {
            return false;
        }
        String s = path.toString();
        for (int i = 0; i < s.length(); i++) {
            if (SPECIAL_PATH_CHARS.indexOf(s.charAt(i)) >= 0) {
                return true;
            }
        }
        return false;
    }

    public static boolean hasSpaces(Path path) {
        return path != null && path.toString().indexOf(' ') >= 0;
    }

    /**
     * Inspect path segments (OS-independent, no hardcoded slashes) for risky folders like Downloads, Temp,
     * OneDrive, or Program Files.
     */
    public static String detectRiskyLocationReason(Path path) {
        if (path == null) {
            return null;
        }
        for (Path segment : path) {
            String lower = segment.toString().toLowerCase(Locale.ENGLISH);
            if ("downloads".equals(lower)) {
                return "located inside Downloads folder (files may be cleaned up or misplaced)";
            }
            if ("program files".equals(lower) || "program files (x86)".equals(lower)) {
                return "located inside Program Files (restricted write access on Windows)";
            }
            if (lower.startsWith("onedrive")) {
                return "located inside OneDrive (cloud sync conflicts with large image collections and ZIPs)";
            }
            if ("temp".equals(lower) || "tmp".equals(lower)) {
                return "located inside a temporary folder (OS cleanup may delete files)";
            }
        }
        return null;
    }
}
