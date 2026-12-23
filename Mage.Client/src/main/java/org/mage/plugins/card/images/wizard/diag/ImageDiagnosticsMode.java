package org.mage.plugins.card.images.wizard.diag;

/**
 * Images: scan depth mode for collection health diagnostics
 * <p>
 * Modes:
 * - QUICK: fast structural and filesystem scan (< 1-2 s, no image byte decoding)
 * - DEEP_MAGIC: includes reading image headers/magic bytes to detect mismatched extensions and HTML/corrupt stubs
 * - DEEP_FULL_DECODE: includes full ImageFormat.decode verification of every image file/ZIP entry
 *
 * @author JayDi85
 */
public enum ImageDiagnosticsMode {

    QUICK("Quick scan (fast, no image decoding)"),
    DEEP_MAGIC("Deep scan (check image headers & extensions)"),
    DEEP_FULL_DECODE("Full decode scan (verify every image thoroughly)");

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
