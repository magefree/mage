package org.mage.card.arcane;

import mage.client.ClientGuiTestBase;
import org.junit.Assert;
import org.junit.Test;

import javax.swing.SwingUtilities;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;

/**
 * Verifies ManaSymbols class initialization off-EDT creates no Swing components,
 * while fallback text rendering in ManaSymbols.draw(...) works on the Swing EDT.
 *
 * @author JayDi85
 */
public class ManaSymbolsEdtTest extends ClientGuiTestBase {

    @Test
    public void test_ClassInitOffEdt_DoesNotCreateSwingComponents() {
        Assert.assertFalse("Test must touch ManaSymbols off-EDT", SwingUtilities.isEventDispatchThread());

        // Triggers ManaSymbols.<clinit> on a non-EDT thread (e.g. background diagnostics or download worker)
        String html = ManaSymbols.replaceSymbolsWithHTML("{W}{U}", ManaSymbols.Type.CHAT);
        Assert.assertNotNull(html);
        Assert.assertTrue("Off-EDT class initialization must not create or mutate Swing components",
                consumeEdtViolations().isEmpty());
    }

    @Test
    public void test_DrawFallbackTextOnEdt_RendersWithoutErrors() throws Exception {
        BufferedImage canvas = new BufferedImage(64, 24, BufferedImage.TYPE_INT_ARGB);
        onSwing(() -> {
            Graphics2D g = canvas.createGraphics();
            try {
                // Use an unknown symbol token so ManaSymbols.draw takes the text-fallback labelRender branch
                ManaSymbols.draw(g, "{ZZ}", 0, 0, 16, Color.BLACK, 2);
            } finally {
                g.dispose();
            }
        });
        Assert.assertTrue("On-EDT ManaSymbols.draw must not record off-EDT violations",
                consumeEdtViolations().isEmpty());
    }
}
