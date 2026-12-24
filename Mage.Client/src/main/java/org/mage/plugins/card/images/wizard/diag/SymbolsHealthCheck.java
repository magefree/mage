package org.mage.plugins.card.images.wizard.diag;

import mage.client.constants.Constants.ResourceSymbolSize;
import org.mage.card.arcane.ManaSymbols;
import org.mage.plugins.card.dl.sources.DirectLinksForDownload;
import org.mage.plugins.card.utils.CardImageUtils;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.BooleanSupplier;

/**
 * Images: quick health check verifying mana symbols (SVG/PNG) and default cardback presence on disk
 * <p>
 * Reuses ManaSymbols.getExpectedManaSymbols() and ManaSymbols.getResourceSymbolsPath() as a single source of truth.
 * Never downloads from the network; emits a WARNING with suggestsDownloadSymbols=true so the completion screen
 * reminds the user to run Download Images -> Download mana symbols.
 *
 * @author JayDi85
 */
public final class SymbolsHealthCheck implements ImageHealthCheck {

    public static final String CHECK_ID = "mana-symbols";

    @Override
    public String getId() {
        return CHECK_ID;
    }

    @Override
    public String getCategory() {
        return "Mana Symbols & Defaults";
    }

    @Override
    public List<ImageHealthIssue> check(ImageCollectionSnapshot snapshot,
                                        ImageDiagnosticsMode mode,
                                        BooleanSupplier cancelCheck) {
        Path root = snapshot.getRootPath();
        Path svgDir = ManaSymbols.getResourceSymbolsPath(root, ResourceSymbolSize.SVG);
        Path pngDir = ManaSymbols.getResourceSymbolsPath(root, ResourceSymbolSize.PNG);
        List<String> expectedSymbols = ManaSymbols.getExpectedManaSymbols();

        int missingSvg = 0;
        int missingPng = 0;
        String sampleMissing = null;
        List<String> missingItems = new ArrayList<>();

        for (String symbol : expectedSymbols) {
            if (cancelCheck.getAsBoolean()) {
                return Collections.emptyList();
            }
            Path svgFile = svgDir.resolve(symbol + ".svg");
            if (!isNonEmptyRegularFile(svgFile)) {
                missingSvg++;
                if (sampleMissing == null) {
                    sampleMissing = svgFile.toString();
                }
                missingItems.add(svgFile.toString());
            }
            Path pngFile = pngDir.resolve(symbol + ".png");
            if (!isNonEmptyRegularFile(pngFile)) {
                missingPng++;
                if (sampleMissing == null) {
                    sampleMissing = pngFile.toString();
                }
                missingItems.add(pngFile.toString());
            }
        }

        Path cardbackFile = Paths.get(CardImageUtils.buildImagePathToDefault(root, DirectLinksForDownload.cardbackFilename));
        boolean missingCardback = !isNonEmptyRegularFile(cardbackFile);
        if (missingCardback) {
            if (sampleMissing == null) {
                sampleMissing = cardbackFile.toString();
            }
            missingItems.add(cardbackFile.toString());
        }

        if (missingSvg == 0 && missingPng == 0 && !missingCardback) {
            return Collections.emptyList();
        }

        List<String> parts = new ArrayList<>();
        if (missingSvg > 0) {
            parts.add(missingSvg + "/" + expectedSymbols.size() + " SVG mana symbols");
        }
        if (missingPng > 0) {
            parts.add(missingPng + "/" + expectedSymbols.size() + " PNG mana symbols");
        }
        if (missingCardback) {
            parts.add("default cardback image");
        }

        int affected = missingSvg + (missingSvg == 0 ? missingPng : 0) + (missingCardback ? 1 : 0);
        String detailHint = missingSvg > 0 || missingCardback
                ? "Run 'Download Images -> Download mana symbols' from the main menu to download missing mana/set icons and default images."
                : "SVG symbols are present; PNG copies will regenerate automatically on next XMage startup (or run 'Download Images -> Download mana symbols').";

        return Collections.singletonList(ImageHealthIssue.builder(
                        CHECK_ID,
                        getCategory(),
                        ImageHealthSeverity.WARNING,
                        "Missing " + String.join(", ", parts)
                )
                .details(detailHint)
                .impactText(affected + " missing icon(s)")
                .affectedCount(affected)
                .samplePath(sampleMissing)
                .affectedItems(missingItems)
                .plannedActionText("Run Download Images -> Download mana symbols")
                .suggestsDownloadSymbols(true)
                .build());
    }

    private static boolean isNonEmptyRegularFile(Path file) {
        try {
            return Files.isRegularFile(file) && Files.size(file) > 0L;
        } catch (Exception e) {
            return false;
        }
    }
}
