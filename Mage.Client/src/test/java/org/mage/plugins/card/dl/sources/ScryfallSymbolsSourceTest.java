package org.mage.plugins.card.dl.sources;

import org.junit.After;
import org.junit.Assert;
import org.junit.Before;
import org.junit.Test;
import org.mage.plugins.card.utils.CardImageUtils;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Base64;
import java.util.Comparator;

/**
 * Unit tests for Scryfall mana symbols stylesheet extraction, SVG decoding, and temp file handling.
 *
 * @author JayDi85
 */
public class ScryfallSymbolsSourceTest {

    private Path tempDir;

    @Before
    public void setUp() throws Exception {
        tempDir = Files.createTempDirectory("xmage-scryfall-symbols-test");
    }

    @After
    public void tearDown() throws Exception {
        if (tempDir != null && Files.exists(tempDir)) {
            Files.walk(tempDir)
                    .sorted(Comparator.reverseOrder())
                    .forEach(p -> p.toFile().delete());
        }
    }

    @Test
    public void test_ExtractCssUrl_FindsScryfallStylesheetWithSingleOrMultipleLinks() {
        String singleScryfall = "<html><head>"
                + "<link rel=\"stylesheet\" href=\"https://scryfall.com/assets/scryfall-abc123.css\" media=\"all\" />"
                + "</head></html>";
        Assert.assertEquals("https://scryfall.com/assets/scryfall-abc123.css",
                ScryfallSymbolsSource.extractCssUrl(singleScryfall));

        String multipleLinks = "<html><head>"
                + "<link rel=\"stylesheet\" href=\"https://fonts.example.com/fonts.css\" />"
                + "<link rel=\"stylesheet\" href=\"https://assets.scryfall.com/assets/scryfall-xyz789.css\" media=\"all\" />"
                + "</head></html>";
        Assert.assertEquals("https://assets.scryfall.com/assets/scryfall-xyz789.css",
                ScryfallSymbolsSource.extractCssUrl(multipleLinks));

        String singleRenamed = "<html><head>"
                + "<link rel=\"stylesheet\" href=\"https://cdn.example.com/theme-main.css\" />"
                + "</head></html>";
        Assert.assertEquals("https://cdn.example.com/theme-main.css",
                ScryfallSymbolsSource.extractCssUrl(singleRenamed));

        String multipleNonScryfall = "<html><head>"
                + "<link rel=\"stylesheet\" href=\"https://cdn.example.com/a.css\" />"
                + "<link rel=\"stylesheet\" href=\"https://cdn.example.com/b.css\" />"
                + "</head></html>";
        Assert.assertEquals("", ScryfallSymbolsSource.extractCssUrl(multipleNonScryfall));
        Assert.assertEquals("", ScryfallSymbolsSource.extractCssUrl(""));
        Assert.assertEquals("", ScryfallSymbolsSource.extractCssUrl(null));
    }

    @Test
    public void test_ParseData_DecodesSvgSymbolsPreservesExistingAndDeletesTempFile() throws Exception {
        String existingSvg = "<svg id=\"existing-w\"/>";
        String newWuSvg = "<svg id=\"decoded-wu\"/>";
        String encodedW = Base64.getEncoder().encodeToString("<svg id=\"replacement-w\"/>".getBytes(StandardCharsets.UTF_8));
        String encodedWu = Base64.getEncoder().encodeToString(newWuSvg.getBytes(StandardCharsets.UTF_8));

        String css = ".card-symbol-W{background-image:url(\"data:image/svg+xml;base64," + encodedW + "\")}"
                + ".card-symbol-WU{background-image:url(\"data:image/svg+xml;base64," + encodedWu + "\")}";
        Path tempCss = tempDir.resolve("scryfall-symbols-source.txt");
        Files.write(tempCss, css.getBytes(StandardCharsets.UTF_8));

        Path svgDir = tempDir.resolve("svg");
        Files.createDirectories(svgDir);
        Path existingWFile = svgDir.resolve("W.svg");
        Files.write(existingWFile, existingSvg.getBytes(StandardCharsets.UTF_8));

        ScryfallSymbolsSource source = new ScryfallSymbolsSource() {
            @Override
            File getSymbolFile(String symbolCode) {
                return svgDir.resolve(symbolCode + ".svg").toFile();
            }
        };

        source.parseData(tempCss.toString());

        Assert.assertFalse("temp CSS file must be deleted after parsing", Files.exists(tempCss));
        Assert.assertEquals("existing non-empty SVG symbol must be preserved",
                existingSvg, new String(Files.readAllBytes(existingWFile), StandardCharsets.UTF_8));
        Path decodedWuFile = svgDir.resolve("WU.svg");
        Assert.assertTrue("missing SVG symbol must be decoded and saved", Files.exists(decodedWuFile));
        Assert.assertEquals("decoded SVG content must match base64 payload",
                newWuSvg, new String(Files.readAllBytes(decodedWuFile), StandardCharsets.UTF_8));
    }

    @Test
    public void test_GetDownloadTempFile_ResolvesInsideCurrentDownloadingFolder() {
        String expected = CardImageUtils.getImagesDir()
                + File.separator + CardImageUtils.DOWNLOADING_FOLDER
                + File.separator + ScryfallSymbolsSource.DOWNLOAD_TEMP_FILE_NAME;
        Assert.assertEquals(expected, ScryfallSymbolsSource.getDownloadTempFile());
    }
}
