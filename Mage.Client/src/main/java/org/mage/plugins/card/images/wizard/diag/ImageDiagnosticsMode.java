package org.mage.plugins.card.images.wizard.diag;

/**
 * Images: scan depth mode for collection health diagnostics
 * <p>
 * Modes:
 * - QUICK: fast structural and filesystem scan (< 1-2 s, no image byte decoding)
 * - DEEP_MAGIC: checks image headers, extensions, and structural integrity (RIFF size / JPG EOI / PNG IEND)
 * - DEEP_FULL_DECODE: includes full multi-threaded ImageFormat.decode verification of every image file/ZIP entry
 *
 * @author JayDi85
 */
public enum ImageDiagnosticsMode {

    QUICK("Quick scan (fast, structure & metadata)"),
    DEEP_MAGIC("Deep scan (headers, extensions & file integrity)"),
    DEEP_FULL_DECODE("Full decode scan (every image - slow on large sets)");

    private final String description;

    ImageDiagnosticsMode(String description) {
        this.description = description;
    }

    public String getDescription() {
        return description;
    }

    public boolean isDeep() {
        return this != QUICK;
    }

    public boolean isFullDecode() {
        return this == DEEP_FULL_DECODE;
    }
}
