package mage.client.deckeditor;

import org.junit.Assert;
import org.junit.Test;

import javax.swing.*;
import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.concurrent.atomic.AtomicReference;

/**
 * @author JayDi85
 */
public class DeckImportClipboardDialogTest {

    @Test
    public void test_ClipboardWithWindowsCrlf_StripsHeaderAndDetectsMtga() throws Exception {
        String clipboard = "Deck\r\n4 Accumulated Knowledge (A25) 40\r\nCommander\r\n1 Grizzly Bears\r\n";
        String editorText = roundTripThroughEditorPane(DeckImportClipboardDialog.FORMAT_TEXT + clipboard);
        Assert.assertTrue("JEditorPane should serialize document with CRLF when input contains CRLF",
                editorText.contains("\r\n"));

        String tempPath = DeckImportClipboardDialog.writeClipboardDeckToTempFile(editorText);
        Assert.assertNotNull(tempPath);
        try {
            Assert.assertTrue("Expected .mtga temp file, got: " + tempPath, tempPath.endsWith(".mtga"));
            String saved = new String(Files.readAllBytes(new File(tempPath).toPath()), StandardCharsets.UTF_8);
            Assert.assertFalse("Format header must be stripped", saved.contains("MTGO format example"));
            Assert.assertTrue(saved.startsWith("Deck\n"));
        } finally {
            new File(tempPath).delete();
        }
    }

    @Test
    public void test_ClipboardWithWindowsCrlf_DetectsXmageDck() throws Exception {
        String clipboard = "1 [ELD:331] Arcane Signet\r\nSB: 1 [THS:213] Burnished Hart\r\n";
        String editorText = roundTripThroughEditorPane(DeckImportClipboardDialog.FORMAT_TEXT + clipboard);

        String tempPath = DeckImportClipboardDialog.writeClipboardDeckToTempFile(editorText);
        Assert.assertNotNull(tempPath);
        try {
            Assert.assertTrue("Expected .dck temp file, got: " + tempPath, tempPath.endsWith(".dck"));
            String saved = new String(Files.readAllBytes(new File(tempPath).toPath()), StandardCharsets.UTF_8);
            Assert.assertFalse("Format header must be stripped", saved.contains("XMage format example"));
            Assert.assertEquals("1 [ELD:331] Arcane Signet\nSB: 1 [THS:213] Burnished Hart", saved);
        } finally {
            new File(tempPath).delete();
        }
    }

    @Test
    public void test_ClipboardWithWindowsCrlf_DetectsMtgoXmlDek() throws Exception {
        String clipboard = "<Cards CatID=\"99353\" Quantity=\"1\" Sideboard=\"false\" Name=\"Aerial Extortionist\" Annotation=\"0\"/>\r\n";
        String editorText = roundTripThroughEditorPane(DeckImportClipboardDialog.FORMAT_TEXT + clipboard);

        String tempPath = DeckImportClipboardDialog.writeClipboardDeckToTempFile(editorText);
        Assert.assertNotNull(tempPath);
        try {
            Assert.assertTrue("Expected .dek temp file, got: " + tempPath, tempPath.endsWith(".dek"));
        } finally {
            new File(tempPath).delete();
        }
    }

    @Test
    public void test_ClipboardWithWindowsCrlf_DetectsPlainText() throws Exception {
        String clipboard = "1 [NCC] Aerial Extortionist\r\n1 Aerial Extortionist [NCC]\r\n1 Arcane Signet\r\n";
        String editorText = roundTripThroughEditorPane(DeckImportClipboardDialog.FORMAT_TEXT + clipboard);

        String tempPath = DeckImportClipboardDialog.writeClipboardDeckToTempFile(editorText);
        Assert.assertNotNull(tempPath);
        try {
            Assert.assertTrue("Expected .txt temp file, got: " + tempPath, tempPath.endsWith(".txt"));
        } finally {
            new File(tempPath).delete();
        }
    }

    @Test
    public void test_ClipboardWithEditedHeader_StillDetectsFormat() throws Exception {
        // Even if the user accidentally edited a character in FORMAT_TEXT, comment lines do not break auto-detection
        String brokenHeader = DeckImportClipboardDialog.FORMAT_TEXT.replace("MTGO format example", "MTGO example");
        String mtgaText = roundTripThroughEditorPane(brokenHeader + "Deck\r\n1 Aerial Extortionist (NCC) 11\r\n");
        String dckText = roundTripThroughEditorPane(brokenHeader + "1 [ELD:331] Arcane Signet\r\n");

        String mtgaPath = DeckImportClipboardDialog.writeClipboardDeckToTempFile(mtgaText);
        String dckPath = DeckImportClipboardDialog.writeClipboardDeckToTempFile(dckText);
        Assert.assertNotNull(mtgaPath);
        Assert.assertNotNull(dckPath);
        try {
            Assert.assertTrue("Expected .mtga temp file, got: " + mtgaPath, mtgaPath.endsWith(".mtga"));
            Assert.assertTrue("Expected .dck temp file, got: " + dckPath, dckPath.endsWith(".dck"));
        } finally {
            new File(mtgaPath).delete();
            new File(dckPath).delete();
        }
    }

    private static String roundTripThroughEditorPane(String input) throws Exception {
        AtomicReference<String> out = new AtomicReference<>();
        SwingUtilities.invokeAndWait(() -> {
            JEditorPane pane = new JEditorPane();
            pane.setText(input);
            out.set(pane.getText());
        });
        return out.get();
    }
}
