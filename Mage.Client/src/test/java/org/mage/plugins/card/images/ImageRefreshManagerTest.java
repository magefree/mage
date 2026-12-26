package org.mage.plugins.card.images;

import mage.cards.CardImpl;
import mage.cards.CardSetInfo;
import mage.client.cards.BigCard;
import mage.client.dialog.PreferencesDialog;
import mage.client.util.CardRenderMode;
import mage.client.util.GUISizeHelper;
import mage.client.util.ImageCaches;
import mage.client.util.SoftValuesLoadingCache;
import mage.constants.CardType;
import mage.constants.Rarity;
import mage.view.CardView;
import org.junit.After;
import org.junit.Assert;
import org.junit.Before;
import org.junit.Test;
import org.mage.card.arcane.CardPanel;
import org.mage.card.arcane.CardPanelRenderModeImage;
import org.mage.card.arcane.CardPanelRenderModeMTGO;
import org.mage.card.arcane.ManaSymbols;
import org.mage.card.arcane.SvgUtils;
import org.mage.plugins.card.images.storage.ImageStorageType;
import org.mage.plugins.card.info.CardInfoPaneImpl;

import javax.imageio.ImageIO;
import javax.swing.SwingUtilities;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.lang.ref.WeakReference;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.Comparator;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.BooleanSupplier;

/**
 * Images: headless Swing tests for live card image, render mode, and mana symbols refresh (IW3e-8b)
 * <p>
 * Covers user-facing scenarios:
 * - card panels missing art reload automatically after image download finishes
 * - card panels that already have an image reload unconditionally when disk files are replaced or removed
 * - changing render mode among MTGO/Forced variants in Preferences redraws existing cards live
 *   even when image files on disk did not change
 * - switching between Image and MTGO/Forced render modes flags restart required while keeping open panels intact
 * - custom-render-mode panels (such as TestCardRenderDialog) preserve their fixed render mode
 * - targeted per-card refresh invalidates and notifies only the matching card without touching other cached cards
 * - BigCard and CardInfoPaneImpl refresh live on image and symbol updates
 * - ManaSymbols.loadImages clears stale empty custom-size entries cached before symbols download
 * - weak-referenced listener registry prevents memory leaks and unregisters cleanly on cleanUp
 *
 * @author JayDi85
 */
public class ImageRefreshManagerTest {

    private Path tempDir;
    private String prevRenderMode;
    private String prevUseDefaultImages;
    private String prevImagesPath;

    @Before
    public void setUp() throws Exception {
        tempDir = Files.createTempDirectory("xmage-image-refresh-test");
        prevRenderMode = PreferencesDialog.getCachedValue(PreferencesDialog.KEY_CARD_RENDERING_IMAGE_MODE, CardRenderMode.MTGO.toString());
        prevUseDefaultImages = PreferencesDialog.getCachedValue(PreferencesDialog.KEY_CARD_IMAGES_USE_DEFAULT, "true");
        prevImagesPath = PreferencesDialog.getCachedValue(PreferencesDialog.KEY_CARD_IMAGES_PATH, "");

        GUISizeHelper.calculateGUISizes();
        ImageStorageManager.setActiveConfigOverrideForTests(tempDir, ImageStorageType.FOLDER);
        ImageCaches.clearAll();
    }

    @After
    public void tearDown() throws Exception {
        PreferencesDialog.saveValue(PreferencesDialog.KEY_CARD_RENDERING_IMAGE_MODE, prevRenderMode);
        PreferencesDialog.saveValue(PreferencesDialog.KEY_CARD_IMAGES_USE_DEFAULT, prevUseDefaultImages);
        PreferencesDialog.saveValue(PreferencesDialog.KEY_CARD_IMAGES_PATH, prevImagesPath);
        ImageStorageManager.clearActiveConfigOverrideForTests();
        ImageCaches.clearAll();
        if (tempDir != null && Files.exists(tempDir)) {
            Files.walk(tempDir)
                    .sorted(Comparator.reverseOrder())
                    .forEach(p -> {
                        try {
                            Files.deleteIfExists(p);
                        } catch (IOException ignored) {
                            // test cleanup
                        }
                    });
        }
    }

    @Test
    public void test_CardPanelImageMode_UnconditionalReloadOnMissingReplaceAndDelete() throws Exception {
        // User opens a deck/game before downloading images, downloads a card image, replaces it later,
        // and switches to a folder without that image: the panel must update every time without skipping hasImage.
        PreferencesDialog.saveValue(PreferencesDialog.KEY_CARD_RENDERING_IMAGE_MODE, CardRenderMode.IMAGE.toString());
        CardView cardView = new CardView(new DummyCard("Grizzly Bears", "SLD", "1", "{1}{G}"));
        Path cardFile = tempDir.resolve("SLD").resolve("Grizzly Bears.full.jpg");

        AtomicReference<CardPanelRenderModeImage> panelRef = new AtomicReference<>();
        SwingUtilities.invokeAndWait(() -> {
            CardPanelRenderModeImage panel = new CardPanelRenderModeImage(
                    cardView, null, true, null, false, new Dimension(120, 168), true
            );
            panelRef.set(panel);
        });
        CardPanelRenderModeImage panel = panelRef.get();
        try {
            // Initially missing on disk
            waitForEdtCondition(() -> panel.imagePanel.getSrcImage() == null && panel.getImage() == null, 5000);
            Assert.assertNull("Panel must initially have no image when file is missing", panel.getImage());

            // 1. Download finishes: red image appears on disk
            writeSolidJpg(cardFile, new Color(220, 30, 30));
            refreshGuiAndFlushEdt();
            waitForEdtCondition(() -> hasDominantChannel(panel.imagePanel.getSrcImage(), 'R'), 5000);
            Assert.assertNotNull("Panel must load newly downloaded image", panel.getImage());

            // 2. Replace existing image on disk with blue image (panel already has hasImage == true!)
            writeSolidJpg(cardFile, new Color(30, 30, 220));
            refreshGuiAndFlushEdt();
            waitForEdtCondition(() -> hasDominantChannel(panel.imagePanel.getSrcImage(), 'B'), 5000);

            // 3. Delete image on disk: panel must clear stale image instead of keeping old art
            Files.delete(cardFile);
            refreshGuiAndFlushEdt();
            waitForEdtCondition(() -> panel.imagePanel.getSrcImage() == null && panel.getImage() == null, 5000);
        } finally {
            SwingUtilities.invokeAndWait(panel::cleanUp);
        }
    }

    @Test
    public void test_CardPanelMtgoMode_RenderModeSwitchRedrawsWithoutDiskChange() throws Exception {
        // User switches Preferences render mode from Forced M15 to Forced Future Sight without changing
        // any image file on disk: normal cards redraw immediately in Future Sight frame, while custom-mode
        // cards (TestCardRenderDialog) keep their fixed render mode.
        PreferencesDialog.saveValue(PreferencesDialog.KEY_CARD_RENDERING_IMAGE_MODE, CardRenderMode.FORCED_M15.toString());
        CardView cardView = new CardView(new DummyCard("Ornithopter", "SLD", "2", ""));
        Path cardFile = tempDir.resolve("SLD").resolve("Ornithopter.full.jpg");
        writeSolidJpg(cardFile, new Color(200, 80, 40));

        AtomicReference<CardPanelRenderModeMTGO> globalPanelRef = new AtomicReference<>();
        AtomicReference<CardPanelRenderModeMTGO> fixedPanelRef = new AtomicReference<>();
        SwingUtilities.invokeAndWait(() -> {
            CardPanelRenderModeMTGO globalPanel = new CardPanelRenderModeMTGO(
                    cardView, null, true, null, false, new Dimension(180, 252), true, CardRenderMode.FORCED_M15.getId()
            );
            CardPanelRenderModeMTGO fixedPanel = new CardPanelRenderModeMTGO(
                    cardView, null, true, null, false, new Dimension(180, 252), true, CardRenderMode.FORCED_M15.getId()
            );
            fixedPanel.setFollowGlobalRenderMode(false);
            globalPanelRef.set(globalPanel);
            fixedPanelRef.set(fixedPanel);
        });
        CardPanelRenderModeMTGO globalPanel = globalPanelRef.get();
        CardPanelRenderModeMTGO fixedPanel = fixedPanelRef.get();
        try {
            waitForEdtCondition(() -> globalPanel.getImage() != null && fixedPanel.getImage() != null, 5000);
            int[] beforePixels = paintPanelToPixels(globalPanel);
            int[] fixedBeforePixels = paintPanelToPixels(fixedPanel);

            // Switch Preferences from Forced M15 -> Forced Future Sight with zero disk changes
            PreferencesDialog.saveValue(PreferencesDialog.KEY_CARD_RENDERING_IMAGE_MODE, CardRenderMode.FORCED_FUTURE.toString());
            refreshGuiAndFlushEdt();
            waitForEdtCondition(() -> globalPanel.getCardRenderMode() == CardRenderMode.FORCED_FUTURE.getId()
                    && globalPanel.getImage() != null, 5000);

            int[] afterPixels = paintPanelToPixels(globalPanel);
            int[] fixedAfterPixels = paintPanelToPixels(fixedPanel);

            Assert.assertEquals("Global-tracking card must switch to Forced Future Sight",
                    CardRenderMode.FORCED_FUTURE.getId(), globalPanel.getCardRenderMode());
            Assert.assertFalse("Rendered pixels must visibly change between Forced M15 and Forced Future Sight",
                    Arrays.equals(beforePixels, afterPixels));

            // Negative control: fixed-override panel (TestCardRenderDialog) must keep Forced M15
            Assert.assertEquals("Custom-render-mode card must keep its fixed mode",
                    CardRenderMode.FORCED_M15.getId(), fixedPanel.getCardRenderMode());
            Assert.assertTrue("Fixed-mode card must keep identical rendered frame",
                    Arrays.equals(fixedBeforePixels, fixedAfterPixels));
        } finally {
            SwingUtilities.invokeAndWait(() -> {
                globalPanel.cleanUp();
                fixedPanel.cleanUp();
            });
        }
    }

    @Test
    public void test_RenderModeChange_RequiresRestartOnlyAcrossImageAndMtgoModes() throws Exception {
        // Switching between MTGO and Forced frame styles redraws live with no restart needed.
        // Switching between Image mode and any MTGO/Forced mode requires a client restart and must leave
        // already open panels intact and able to reload art cleanly.
        CardRenderMode[] mtgoModes = {
                CardRenderMode.MTGO,
                CardRenderMode.FORCED_M15,
                CardRenderMode.FORCED_RETRO,
                CardRenderMode.FORCED_FUTURE
        };
        Assert.assertFalse("Image -> Image does not require restart",
                PreferencesDialog.requiresRestartForRenderModeChange(CardRenderMode.IMAGE.getId(), CardRenderMode.IMAGE.getId()));
        for (CardRenderMode from : mtgoModes) {
            Assert.assertTrue("Image -> " + from + " must require restart",
                    PreferencesDialog.requiresRestartForRenderModeChange(CardRenderMode.IMAGE.getId(), from.getId()));
            Assert.assertTrue(from + " -> Image must require restart",
                    PreferencesDialog.requiresRestartForRenderModeChange(from.getId(), CardRenderMode.IMAGE.getId()));
            for (CardRenderMode to : mtgoModes) {
                Assert.assertFalse(from + " -> " + to + " must redraw live without restart",
                        PreferencesDialog.requiresRestartForRenderModeChange(from.getId(), to.getId()));
            }
        }

        // Open MTGO and Image panels stay intact and still reload updated art when Preferences switches across families
        PreferencesDialog.saveValue(PreferencesDialog.KEY_CARD_RENDERING_IMAGE_MODE, CardRenderMode.FORCED_M15.toString());
        CardView cardView = new CardView(new DummyCard("Llanowar Elves", "SLD", "3", "{G}"));
        Path cardFile = tempDir.resolve("SLD").resolve("Llanowar Elves.full.jpg");
        writeSolidJpg(cardFile, new Color(220, 30, 30));

        AtomicReference<CardPanelRenderModeMTGO> mtgoPanelRef = new AtomicReference<>();
        AtomicReference<CardPanelRenderModeImage> imagePanelRef = new AtomicReference<>();
        SwingUtilities.invokeAndWait(() -> {
            mtgoPanelRef.set(new CardPanelRenderModeMTGO(
                    cardView, null, true, null, false, new Dimension(140, 196), true, CardRenderMode.FORCED_M15.getId()
            ));
            imagePanelRef.set(new CardPanelRenderModeImage(
                    cardView, null, true, null, false, new Dimension(140, 196), true
            ));
        });
        CardPanelRenderModeMTGO mtgoPanel = mtgoPanelRef.get();
        CardPanelRenderModeImage imagePanel = imagePanelRef.get();
        try {
            waitForEdtCondition(() -> hasDominantChannel(mtgoPanel.getImage(), 'R')
                    && hasDominantChannel(imagePanel.imagePanel.getSrcImage(), 'R'), 5000);

            // Switch Preferences from Forced M15 -> Image and replace art with blue
            writeSolidJpg(cardFile, new Color(30, 30, 220));
            PreferencesDialog.saveValue(PreferencesDialog.KEY_CARD_RENDERING_IMAGE_MODE, CardRenderMode.IMAGE.toString());
            refreshGuiAndFlushEdt();

            waitForEdtCondition(() -> hasDominantChannel(mtgoPanel.getImage(), 'B')
                    && hasDominantChannel(imagePanel.imagePanel.getSrcImage(), 'B'), 5000);
            Assert.assertEquals("Existing MTGO panel must keep its valid MTGO/Forced mode until restart",
                    CardRenderMode.FORCED_M15.getId(), mtgoPanel.getCardRenderMode());

            // Switch Preferences from Image -> Forced Future Sight and replace art with green
            writeSolidJpg(cardFile, new Color(30, 200, 40));
            PreferencesDialog.saveValue(PreferencesDialog.KEY_CARD_RENDERING_IMAGE_MODE, CardRenderMode.FORCED_FUTURE.toString());
            refreshGuiAndFlushEdt();

            waitForEdtCondition(() -> hasDominantChannel(mtgoPanel.getImage(), 'G')
                    && hasDominantChannel(imagePanel.imagePanel.getSrcImage(), 'G'), 5000);
            Assert.assertEquals("Existing MTGO panel still adopts live Forced Future Sight mode",
                    CardRenderMode.FORCED_FUTURE.getId(), mtgoPanel.getCardRenderMode());
        } finally {
            SwingUtilities.invokeAndWait(() -> {
                mtgoPanel.cleanUp();
                imagePanel.cleanUp();
            });
        }
    }

    @Test
    public void test_TargetedPerCardRefresh_InvalidatesAndNotifiesOnlyMatchingCard() throws Exception {
        // Future per-card download signal: updating Card A invalidates only Card A in ImageCache
        // and refreshes only Panel A, leaving Card B and tokens (collectorId 0) cached and untouched.
        PreferencesDialog.saveValue(PreferencesDialog.KEY_CARD_RENDERING_IMAGE_MODE, CardRenderMode.IMAGE.toString());
        CardView cardA = new CardView(new DummyCard("Counterspell", "SLD", "10", "{U}{U}"));
        CardView cardB = new CardView(new DummyCard("Dark Ritual", "SLD", "11", "{B}"));
        CardView token = new CardView(new DummyCard("Soldier", "SLD", "", ""));

        Path fileA = tempDir.resolve("SLD").resolve("Counterspell.full.jpg");
        Path fileB = tempDir.resolve("SLD").resolve("Dark Ritual.full.jpg");
        Path fileToken = tempDir.resolve("TOK").resolve("SLD").resolve("Soldier.full.jpg");

        writeSolidJpg(fileA, new Color(220, 30, 30));
        writeSolidJpg(fileB, new Color(220, 30, 30));
        writeSolidJpg(fileToken, new Color(220, 30, 30));

        // Prime ImageCache for all three entries (original + resized)
        Assert.assertTrue(hasDominantChannel(ImageCache.getCardImageOriginal(cardA).getImage(), 'R'));
        Assert.assertTrue(hasDominantChannel(ImageCache.getCardImageOriginal(cardB).getImage(), 'R'));
        Assert.assertTrue(hasDominantChannel(ImageCache.getCardImageOriginal(token).getImage(), 'R'));

        AtomicReference<CardPanelRenderModeImage> panelARef = new AtomicReference<>();
        AtomicReference<CardPanelRenderModeImage> panelBRef = new AtomicReference<>();
        SwingUtilities.invokeAndWait(() -> {
            panelARef.set(new CardPanelRenderModeImage(cardA, null, true, null, false, new Dimension(120, 168), true));
            panelBRef.set(new CardPanelRenderModeImage(cardB, null, true, null, false, new Dimension(120, 168), true));
        });
        CardPanelRenderModeImage panelA = panelARef.get();
        CardPanelRenderModeImage panelB = panelBRef.get();
        try {
            waitForEdtCondition(() -> hasDominantChannel(panelA.imagePanel.getSrcImage(), 'R')
                    && hasDominantChannel(panelB.imagePanel.getSrcImage(), 'R'), 5000);

            // Replace ALL THREE files on disk with blue, then notify ONLY Card A
            writeSolidJpg(fileA, new Color(30, 30, 220));
            writeSolidJpg(fileB, new Color(30, 30, 220));
            writeSolidJpg(fileToken, new Color(30, 30, 220));

            CardDownloadData dataA = new CardDownloadData("Counterspell", "SLD", "10", false, 0);
            ImageRefreshManager.notifyCardImageUpdated(dataA);
            flushEdt();

            waitForEdtCondition(() -> hasDominantChannel(panelA.imagePanel.getSrcImage(), 'B'), 5000);
            Assert.assertTrue("Card A must reload fresh blue image from ImageCache",
                    hasDominantChannel(ImageCache.getCardImageOriginal(cardA).getImage(), 'B'));
            Assert.assertTrue("Card B must remain cached with old red image (not over-invalidated)",
                    hasDominantChannel(ImageCache.getCardImageOriginal(cardB).getImage(), 'R'));
            Assert.assertTrue("Token must remain cached with old red image (no collectorId 0 collision)",
                    hasDominantChannel(ImageCache.getCardImageOriginal(token).getImage(), 'R'));
            Assert.assertTrue("Panel B must not reload when only Card A was updated",
                    hasDominantChannel(panelB.imagePanel.getSrcImage(), 'R'));

            // Verify token-specific targeted invalidation also works cleanly without affecting Card B
            CardDownloadData tokenData = new CardDownloadData("Soldier", "SLD", "0", false, 0);
            tokenData.setToken(true);
            ImageRefreshManager.notifyCardImageUpdated(tokenData);
            flushEdt();
            Assert.assertTrue("Token must reload after targeted token notification",
                    hasDominantChannel(ImageCache.getCardImageOriginal(token).getImage(), 'B'));
            Assert.assertTrue("Card B must still remain cached when only token was invalidated",
                    hasDominantChannel(ImageCache.getCardImageOriginal(cardB).getImage(), 'R'));

            // Verify double-faced alternate name matching
            CardView dfc = new CardView(new DummyCard("Delver of Secrets", "ISD", "51", "{U}"));
            dfc.setAlternateName("Insectile Aberration");
            Set<String> backFaceKeys = java.util.Collections.singleton(
                    ImageRefreshManager.buildCardKey(new CardDownloadData("Insectile Aberration", "ISD", "51", false, 0))
            );
            Assert.assertTrue("DFC CardView must match updates targeting its alternate face",
                    ImageRefreshManager.matchesCard(dfc, backFaceKeys));
        } finally {
            SwingUtilities.invokeAndWait(() -> {
                panelA.cleanUp();
                panelB.cleanUp();
            });
        }
    }

    @Test
    public void test_BigCard_RefreshesFromTextFallbackToDownloadedImageAndBack() throws Exception {
        // User hovers a card while its image is missing (BigCard shows text fallback). After image download
        // completes, BigCard switches automatically to the downloaded card image (and back to text if removed).
        CardView cardView = new CardView(new DummyCard("Swords to Plowshares", "SLD", "20", "{W}"));
        Path cardFile = tempDir.resolve("SLD").resolve("Swords to Plowshares.full.jpg");

        AtomicReference<BigCard> bigCardRef = new AtomicReference<>();
        SwingUtilities.invokeAndWait(() -> {
            BigCard bigCard = new BigCard();
            bigCard.setSize(250, 350);
            bigCard.showCard(cardView, null);
            bigCardRef.set(bigCard);
        });
        BigCard bigCard = bigCardRef.get();
        try {
            // Refresh while file is missing -> text fallback, bigImage is null
            refreshGuiAndFlushEdt();
            Assert.assertNull("BigCard must show text fallback when image is missing", bigCard.getBigImage());

            // Download finishes -> write image and refresh -> BigCard displays the image
            writeSolidJpg(cardFile, new Color(40, 200, 40));
            refreshGuiAndFlushEdt();
            Assert.assertNotNull("BigCard must refresh automatically to downloaded image", bigCard.getBigImage());

            // Image removed -> BigCard switches cleanly back to text fallback
            Files.delete(cardFile);
            refreshGuiAndFlushEdt();
            Assert.assertNull("BigCard must revert to text fallback when image is removed", bigCard.getBigImage());
        } finally {
            SwingUtilities.invokeAndWait(bigCard::clearUp);
        }
    }

    @Test
    public void test_CardInfoPane_ReRendersHtmlRulesOnRefresh() throws Exception {
        // Deck editor / tooltip CardInfoPaneImpl must re-render its HTML rules automatically on refresh
        // so freshly downloaded mana symbols and changed image roots take effect immediately.
        Path dir1 = Files.createDirectories(tempDir.resolve("root1"));
        Path dir2 = Files.createDirectories(tempDir.resolve("root2"));
        PreferencesDialog.saveValue(PreferencesDialog.KEY_CARD_IMAGES_USE_DEFAULT, "false");
        PreferencesDialog.saveValue(PreferencesDialog.KEY_CARD_IMAGES_PATH, dir1.toString());

        CardView cardView = new CardView(new DummyCard("Serra Angel", "SLD", "30", "{3}{W}{W}"));
        AtomicReference<CardInfoPaneImpl> paneRef = new AtomicReference<>();
        SwingUtilities.invokeAndWait(() -> {
            CardInfoPaneImpl pane = new CardInfoPaneImpl();
            pane.setCard(cardView, null);
            paneRef.set(pane);
        });
        flushEdt();
        CardInfoPaneImpl pane = paneRef.get();
        try {
            Assert.assertTrue("Initial HTML must point to root1 symbols folder",
                    pane.getText().contains("root1"));

            // Switch images root to root2 and refresh -> pane re-renders HTML with root2 symbol paths
            PreferencesDialog.saveValue(PreferencesDialog.KEY_CARD_IMAGES_PATH, dir2.toString());
            refreshGuiAndFlushEdt();
            Assert.assertTrue("Refreshed HTML must point to root2 symbols folder",
                    pane.getText().contains("root2"));
        } finally {
            ImageRefreshManager.unregister(pane);
        }
    }

    @Test
    public void test_ManaSymbolsLoadImages_ClearsStaleEmptyCustomSizeCacheAndNotifiesListeners() throws Exception {
        // User opens cards/tables before downloading mana symbols (caching empty maps for custom sizes like 17px),
        // then completes Download mana symbols (ManaSymbols.loadImages + GUISizeHelper.refreshGUIAndCards).
        PreferencesDialog.saveValue(PreferencesDialog.KEY_CARD_IMAGES_USE_DEFAULT, "false");
        PreferencesDialog.saveValue(PreferencesDialog.KEY_CARD_IMAGES_PATH, tempDir.toString());
        Assert.assertTrue("SVG support must be available for mana symbols test", SvgUtils.checkSvgSupport());

        // Reload against empty folder and probe non-standard size 17 (simulates table/card render before download)
        ManaSymbols.loadImages();
        Assert.assertNull("Symbol W must be absent before download", ManaSymbols.getSizedManaSymbol("W", 17));

        // Simulate symbol download completing by writing W.svg
        Path svgDir = Files.createDirectories(tempDir.resolve("symbols").resolve("svg"));
        String minimalSvg = "<svg xmlns=\"http://www.w3.org/2000/svg\" viewBox=\"0 0 100 100\">"
                + "<circle cx=\"50\" cy=\"50\" r=\"45\" fill=\"#FFFBD5\"/></svg>";
        Files.write(svgDir.resolve("W.svg"), minimalSvg.getBytes(StandardCharsets.UTF_8));

        AtomicInteger refreshCalls = new AtomicInteger();
        AtomicBoolean calledOnEdt = new AtomicBoolean(false);
        CardImageRefreshListener listener = keys -> {
            refreshCalls.incrementAndGet();
            calledOnEdt.set(SwingUtilities.isEventDispatchThread());
        };
        ImageRefreshManager.register(listener);
        try {
            // Exact sequence executed when CardPluginImpl.downloadSymbols finishes
            ManaSymbols.loadImages();
            refreshGuiAndFlushEdt();

            BufferedImage loaded = ManaSymbols.getSizedManaSymbol("W", 17);
            Assert.assertNotNull("Stale empty cache for custom size 17 must be cleared on ManaSymbols.loadImages", loaded);
            Assert.assertEquals(17, loaded.getWidth());
            Assert.assertEquals(17, loaded.getHeight());
            Assert.assertTrue("HTML PNG symbol must be generated on reload",
                    Files.exists(tempDir.resolve("symbols").resolve("png").resolve("W.png")));
            Assert.assertEquals("Global refresh must notify live listeners after symbols reload", 1, refreshCalls.get());
            Assert.assertTrue("Refresh notification must run on Swing EDT", calledOnEdt.get());
        } finally {
            ImageRefreshManager.unregister(listener);
        }
    }

    @Test
    public void test_WeakListenerRegistry_UnregistersOnCleanUpAndPreventsMemoryLeaks() throws Exception {
        // Disposing a CardPanel unregisters it immediately, discarding a listener without unregistering
        // allows garbage collection without leaks, and off-EDT triggers always dispatch on Swing EDT.
        CardView cardView = new CardView(new DummyCard("Opt", "SLD", "40", "{U}"));
        int baseCount = ImageRefreshManager.getListenerCount();

        AtomicReference<CardPanelRenderModeImage> panelRef = new AtomicReference<>();
        SwingUtilities.invokeAndWait(() -> panelRef.set(
                new CardPanelRenderModeImage(cardView, null, false, null, false, new Dimension(120, 168), true)
        ));
        Assert.assertEquals(baseCount + 1, ImageRefreshManager.getListenerCount());

        SwingUtilities.invokeAndWait(() -> panelRef.get().cleanUp());
        Assert.assertEquals("cleanUp must unregister CardPanel immediately",
                baseCount, ImageRefreshManager.getListenerCount());

        // Weak reference GC check
        int countBeforeEphemeral = ImageRefreshManager.getListenerCount();
        WeakReference<CardImageRefreshListener> weakRef = registerEphemeralListener();
        Assert.assertEquals(countBeforeEphemeral + 1, ImageRefreshManager.getListenerCount());
        for (int i = 0; i < 20 && weakRef.get() != null; i++) {
            System.gc();
            Thread.sleep(25);
        }
        Assert.assertNull("Unreferenced listener must be eligible for garbage collection", weakRef.get());
        Assert.assertTrue("Cleared weak references must be pruned cleanly",
                ImageRefreshManager.getListenerCount() <= countBeforeEphemeral);

        // Off-EDT notification must still execute listener on Swing EDT
        CountDownLatch edtLatch = new CountDownLatch(1);
        AtomicBoolean ranOnEdt = new AtomicBoolean(false);
        CardImageRefreshListener edtCheckListener = keys -> {
            ranOnEdt.set(SwingUtilities.isEventDispatchThread());
            edtLatch.countDown();
        };
        ImageRefreshManager.register(edtCheckListener);
        try {
            Assert.assertFalse("Test thread must not be EDT", SwingUtilities.isEventDispatchThread());
            ImageRefreshManager.notifyAllImagesUpdated();
            Assert.assertTrue("Listener must be invoked promptly", edtLatch.await(5, TimeUnit.SECONDS));
            Assert.assertTrue("Off-EDT refresh trigger must dispatch listener on Swing EDT", ranOnEdt.get());
        } finally {
            ImageRefreshManager.unregister(edtCheckListener);
        }
    }

    @Test
    public void test_SoftValuesLoadingCache_InvalidateAllDuringInFlightLoadDoesNotPoisonCache() throws Exception {
        // Reproduces the race where a background card loader is still inside SoftValuesLoadingCache when
        // ImageCaches.clearAll() -> invalidateAll() runs (both when the cache segment is empty and when populated).
        // The stale in-flight load must never be joined by post-invalidation readers or re-inserted into the fresh cache.
        ExecutorService executor = Executors.newSingleThreadExecutor();
        try {
            // 1. Empty cache segment (count == 0): post-invalidation read must not join stale in-flight loader
            verifyInvalidateAllIsolatesInFlightLoader(executor, false, true);

            // 2. Populated cache segment (count > 0): stale loader finishing after clear() must not re-insert stale entry
            verifyInvalidateAllIsolatesInFlightLoader(executor, true, false);
        } finally {
            executor.shutdownNow();
        }
    }

    private static void verifyInvalidateAllIsolatesInFlightLoader(ExecutorService executor,
                                                                  boolean prePopulate,
                                                                  boolean readBeforeStaleCompletes) throws Exception {
        CountDownLatch staleLoadEntered = new CountDownLatch(1);
        CountDownLatch releaseStaleLoad = new CountDownLatch(1);
        AtomicInteger targetCalls = new AtomicInteger(0);

        SoftValuesLoadingCache<String, String> cache = SoftValuesLoadingCache.from(key -> {
            if ("target".equals(key)) {
                int call = targetCalls.incrementAndGet();
                if (call == 1) {
                    staleLoadEntered.countDown();
                    try {
                        releaseStaleLoad.await(5, TimeUnit.SECONDS);
                    } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                    }
                    return "stale-missing";
                }
                return "fresh-downloaded";
            }
            return "other-value";
        });

        if (prePopulate) {
            for (int i = 0; i < 32; i++) {
                Assert.assertEquals("other-value", cache.getOrNull("other-" + i));
            }
        }

        Future<String> staleFuture = executor.submit(() -> cache.getOrNull("target"));
        Assert.assertTrue("Stale loader must enter cache loader", staleLoadEntered.await(5, TimeUnit.SECONDS));

        // Clear cache while the stale load is still in flight
        cache.invalidateAll();

        if (readBeforeStaleCompletes) {
            // A post-invalidation read while the stale loader is still blocked must load fresh immediately
            Assert.assertEquals("Post-invalidation lookup must load fresh value immediately",
                    "fresh-downloaded", cache.getOrNull("target"));
            releaseStaleLoad.countDown();
            Assert.assertEquals("stale-missing", staleFuture.get(5, TimeUnit.SECONDS));
        } else {
            // Even if the stale loader finishes after invalidateAll() and before the next read, it must not poison the cache
            releaseStaleLoad.countDown();
            Assert.assertEquals("stale-missing", staleFuture.get(5, TimeUnit.SECONDS));
        }

        Assert.assertEquals("Completed stale loader must not poison the cleared cache",
                "fresh-downloaded", cache.getOrNull("target"));
    }

    private static WeakReference<CardImageRefreshListener> registerEphemeralListener() {
        // Allocate a distinct object instance (stateless lambdas are cached as JVM singletons)
        CardImageRefreshListener ephemeral = new CardImageRefreshListener() {
            @Override
            public void onCardImagesUpdated(Set<String> keys) {
            }
        };
        ImageRefreshManager.register(ephemeral);
        return new WeakReference<>(ephemeral);
    }

    private static void refreshGuiAndFlushEdt() throws Exception {
        SwingUtilities.invokeAndWait(() -> GUISizeHelper.refreshGUIAndCards(false));
        flushEdt();
    }

    private static void flushEdt() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            // wait for queued EDT events
        });
    }

    private static void waitForEdtCondition(BooleanSupplier condition, long timeoutMs) throws Exception {
        long deadline = System.currentTimeMillis() + timeoutMs;
        while (System.currentTimeMillis() < deadline) {
            AtomicBoolean matched = new AtomicBoolean(false);
            SwingUtilities.invokeAndWait(() -> matched.set(condition.getAsBoolean()));
            if (matched.get()) {
                return;
            }
            Thread.sleep(25);
        }
        AtomicBoolean finalCheck = new AtomicBoolean(false);
        SwingUtilities.invokeAndWait(() -> finalCheck.set(condition.getAsBoolean()));
        Assert.assertTrue("Condition was not met within " + timeoutMs + " ms", finalCheck.get());
    }

    private static int[] paintPanelToPixels(CardPanel panel) throws Exception {
        AtomicReference<int[]> pixelsRef = new AtomicReference<>();
        SwingUtilities.invokeAndWait(() -> {
            int w = Math.max(1, panel.getCardWidth());
            int h = Math.max(1, panel.getCardHeight());
            BufferedImage canvas = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
            Graphics2D g2 = canvas.createGraphics();
            try {
                panel.paint(g2);
            } finally {
                g2.dispose();
            }
            pixelsRef.set(canvas.getRGB(0, 0, w, h, null, 0, w));
        });
        return pixelsRef.get();
    }

    private static boolean hasDominantChannel(Image image, char channel) {
        if (!(image instanceof BufferedImage)) {
            return false;
        }
        BufferedImage bi = (BufferedImage) image;
        Color c = new Color(bi.getRGB(bi.getWidth() / 2, bi.getHeight() / 2), true);
        switch (channel) {
            case 'R':
                return c.getRed() > 150 && c.getBlue() < 100;
            case 'B':
                return c.getBlue() > 150 && c.getRed() < 100;
            case 'G':
                return c.getGreen() > 150 && c.getRed() < 100;
            default:
                return false;
        }
    }

    private static void writeSolidJpg(Path file, Color color) throws IOException {
        Files.createDirectories(file.getParent());
        BufferedImage img = new BufferedImage(64, 90, BufferedImage.TYPE_INT_RGB);
        Graphics2D g2 = img.createGraphics();
        try {
            g2.setColor(color);
            g2.fillRect(0, 0, 64, 90);
        } finally {
            g2.dispose();
        }
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        Assert.assertTrue(ImageIO.write(img, "jpg", baos));
        Files.write(file, baos.toByteArray());
    }

    private static final class DummyCard extends CardImpl {
        DummyCard(String name, String setCode, String cardNumber, String manaCost) {
            super(UUID.randomUUID(), new CardSetInfo(name, setCode, cardNumber, Rarity.COMMON),
                    new CardType[]{CardType.CREATURE}, manaCost);
        }

        private DummyCard(DummyCard card) {
            super(card);
        }

        @Override
        public DummyCard copy() {
            return new DummyCard(this);
        }
    }
}
