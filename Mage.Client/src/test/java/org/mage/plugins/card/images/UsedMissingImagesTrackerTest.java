package org.mage.plugins.card.images;

import mage.cards.CardImpl;
import mage.cards.CardSetInfo;
import mage.cards.TransformingDoubleFacedCard;
import mage.cards.repository.CardInfo;
import mage.cards.repository.TokenInfo;
import mage.cards.repository.TokenRepository;
import mage.cards.repository.TokenType;
import mage.client.ClientGuiTestBase;
import mage.client.dialog.DownloadImagesDialog;
import mage.client.util.ImageCaches;
import mage.constants.CardType;
import mage.constants.Rarity;
import mage.constants.SubType;
import mage.view.CardView;
import org.junit.After;
import org.junit.Assert;
import org.junit.Before;
import org.junit.Test;
import org.mage.plugins.card.dl.DownloadServiceInfo;
import org.mage.plugins.card.dl.sources.CardImageSource;
import org.mage.plugins.card.dl.sources.CardImageUrls;
import org.mage.plugins.card.images.storage.FolderImageStorage;
import org.mage.plugins.card.images.storage.ImageStorage;
import org.mage.plugins.card.images.storage.ImageStorageType;

import javax.imageio.ImageIO;
import javax.swing.SwingUtilities;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

/**
 * Images: black-box tests for UsedMissingImagesTracker, ImageCache miss recording, DFC resolution,
 * token filtering (including XMAGE custom tokens), and DownloadPicturesService live mode switching (IW3e-14)
 *
 * @author JayDi85
 */
public class UsedMissingImagesTrackerTest extends ClientGuiTestBase {

    private Path tempDir;
    private byte[] validJpg;

    @Before
    public void setUp() throws Exception {
        tempDir = Files.createTempDirectory("xmage-used-missing-test");
        validJpg = createJpgBytes(Color.BLUE);

        UsedMissingImagesTracker.clear();
        ImageCaches.clearAll();
        ImageStorageManager.setActiveConfigOverrideForTests(tempDir, ImageStorageType.FOLDER);
    }

    @After
    public void tearDown() throws Exception {
        drainSwing();
        UsedMissingImagesTracker.clear();
        ImageCaches.clearAll();
        ImageStorageManager.clearActiveConfigOverrideForTests();
        if (tempDir != null && Files.exists(tempDir)) {
            Files.walk(tempDir).sorted(Comparator.reverseOrder()).forEach(p -> {
                try {
                    Files.deleteIfExists(p);
                } catch (IOException ignored) {
                }
            });
        }
    }

    @Test
    public void test_ImageCacheMiss_TracksBaseCardsAndKnownTokensIncludingXmageTokens_IgnoresInvalidObjects() throws Exception {
        // User scenario: while rendering cards in a game or deck editor, ImageCache misses on a base card,
        // an XMAGE custom helper token (Morph), and a regular MTG token from TokenRepository, plus encounters
        // invalid/non-catalog entries. Only the real base card and known tokens are tracked and deduplicated;
        // once the card image is written and pruned, the listener receives the decremented count.
        AtomicInteger lastNotifiedCount = new AtomicInteger(-1);
        UsedMissingImagesTracker.MissingCountListener listener = lastNotifiedCount::set;
        UsedMissingImagesTracker.registerListener(listener);
        try {
            // 1. Base card miss (and repeated miss at different render size must deduplicate to 1)
            CardView boltView = new CardView(new SimpleTestCard("Lightning Bolt", "SLD", "10"));
            Assert.assertNull(ImageCache.getCardImageOriginal(boltView).getImage());
            Assert.assertNull(ImageCache.getCardImage(boltView, 200, 280).getImage());
            Assert.assertEquals("Base card must be tracked once across sizes", 1, UsedMissingImagesTracker.getMissingCount());

            // 2. XMAGE custom helper token (Morph #1 in set XMAGE) must be recognized via TokenRepository
            CardDownloadData xmageMorph = new CardDownloadData(
                    TokenRepository.XMAGE_IMAGE_NAME_FACE_DOWN_MORPH,
                    TokenRepository.XMAGE_TOKENS_SET_CODE,
                    "0", false, 1
            );
            xmageMorph.setToken(true);
            Assert.assertTrue("XMAGE custom helper token must be tracked", UsedMissingImagesTracker.recordMissing(xmageMorph));
            Assert.assertEquals(2, UsedMissingImagesTracker.getMissingCount());

            // 3. Regular MTG token from TokenRepository must be recognized
            TokenInfo mtgToken = TokenRepository.instance.getAll().stream()
                    .filter(t -> t.getTokenType() != TokenType.XMAGE)
                    .findFirst()
                    .orElseThrow(() -> new AssertionError("Expected non-XMAGE token in TokenRepository"));
            CardDownloadData realTokenData = new CardDownloadData(
                    mtgToken.getName(), mtgToken.getSetCode(), "0", false, mtgToken.getImageNumber()
            );
            realTokenData.setToken(true);
            Assert.assertTrue("Known MTG token must be tracked", UsedMissingImagesTracker.recordMissing(realTokenData));
            Assert.assertEquals(3, UsedMissingImagesTracker.getMissingCount());

            // 4. Invalid / internal / non-catalog objects must be ignored
            CardDownloadData noSetCard = new CardDownloadData("Ability Text", "", "10", false, 0);
            CardDownloadData zeroCollectorCard = new CardDownloadData("Internal Placeholder", "SLD", "0", false, 0);
            CardDownloadData fakeToken = new CardDownloadData("NonExistent Custom Emblem XYZ", "ZZZ", "0", false, 1);
            fakeToken.setToken(true);
            Assert.assertFalse(UsedMissingImagesTracker.recordMissing(noSetCard));
            Assert.assertFalse(UsedMissingImagesTracker.recordMissing(zeroCollectorCard));
            Assert.assertFalse(UsedMissingImagesTracker.recordMissing(fakeToken));
            Assert.assertEquals("Invalid objects must not inflate missing count", 3, UsedMissingImagesTracker.getMissingCount());

            // 5. Writing Lightning Bolt to disk and pruning removes only the satisfied card and notifies listeners
            ImageStorage storage = new FolderImageStorage(tempDir);
            storage.write(new CardDownloadData("Lightning Bolt", "SLD", "10", false, 0), validJpg, ImageFormat.JPG);
            int pruned = UsedMissingImagesTracker.pruneExisting(storage);
            Assert.assertEquals(1, pruned);
            Assert.assertEquals(2, UsedMissingImagesTracker.getMissingCount());

            SwingUtilities.invokeAndWait(() -> {
            });
            Assert.assertEquals("EDT listener must receive updated count after prune", 2, lastNotifiedCount.get());
        } finally {
            UsedMissingImagesTracker.unregisterListener(listener);
        }
    }

    @Test
    public void test_ResolveMissingDownloadData_ExpandsDfcFacesViaRepositoryAndSkipsExistingFaces() throws Exception {
        // User scenario: only the base card (set + collectorId) is recorded on a DFC miss. When resolving the
        // download list, CardRepository expands both front and back faces, queues only faces missing on disk,
        // and prunes the tracked entry once both faces exist.
        ImageStorage storage = new FolderImageStorage(tempDir);
        CardDownloadData baseMiss = new CardDownloadData("Delver of Secrets", "ISD", "51", false, 0);
        Assert.assertTrue(UsedMissingImagesTracker.recordMissing(baseMiss));
        // Recording the back face under the same set + collectorId deduplicates onto the same base entry
        CardDownloadData backMiss = new CardDownloadData("Insectile Aberration", "ISD", "51", false, 0);
        Assert.assertFalse("Back face of same set/collectorId must deduplicate onto base card entry",
                UsedMissingImagesTracker.recordMissing(backMiss));
        Assert.assertEquals(1, UsedMissingImagesTracker.getMissingCount());

        CardInfo dfcInfo = new CardInfo(new SimpleDfcTestCard("ISD", "51"));

        // Neither face on disk -> both front and back faces queued (with isSecondSide properly populated!)
        List<CardDownloadData> bothMissing = UsedMissingImagesTracker.resolveMissingDownloadData(
                storage, (set, num) -> Collections.singletonList(dfcInfo)
        );
        Assert.assertEquals("Both DFC faces must be queued when neither exists", 2, bothMissing.size());
        Assert.assertFalse("Front face must have isSecondSide=false", bothMissing.get(0).isSecondSide());
        Assert.assertTrue("Back face must have isSecondSide=true", bothMissing.get(1).isSecondSide());

        // Front face present, back face still missing -> ONLY back face queued, entry remains tracked
        storage.write(bothMissing.get(0), validJpg, ImageFormat.JPG);
        List<CardDownloadData> backOnly = UsedMissingImagesTracker.resolveMissingDownloadData(
                storage, (set, num) -> Collections.singletonList(dfcInfo)
        );
        Assert.assertEquals("Only missing back face must be queued", 1, backOnly.size());
        Assert.assertTrue(backOnly.get(0).isSecondSide());
        Assert.assertEquals("Entry must stay tracked while back face is still missing", 1, UsedMissingImagesTracker.getMissingCount());

        // Both faces present -> queue empty and entry automatically pruned
        storage.write(bothMissing.get(1), validJpg, ImageFormat.JPG);
        List<CardDownloadData> noneMissing = UsedMissingImagesTracker.resolveMissingDownloadData(
                storage, (set, num) -> Collections.singletonList(dfcInfo)
        );
        Assert.assertTrue("No faces must remain when both are on disk", noneMissing.isEmpty());
        Assert.assertEquals("Entry must be pruned once all faces exist", 0, UsedMissingImagesTracker.getMissingCount());
    }

    @Test
    public void test_DownloadPicturesService_LiveSwitchToUsedMissingMode_DownloadsOnlyUsedCardsAndPrunesTracker() throws Exception {
        // User scenario: player has 2 missing used cards recorded and opens Download Images normally.
        // Clicking the amber "Download used only (2)" banner switches the open dialog in-place to
        // "- USED missing cards" mode, queues only those 2 cards, downloads them, and prunes the tracker to 0.
        Assert.assertTrue(UsedMissingImagesTracker.recordMissing(new CardDownloadData("Lightning Bolt", "TS1", "1", false, 0)));
        Assert.assertTrue(UsedMissingImagesTracker.recordMissing(new CardDownloadData("Opt", "TS1", "2", false, 0)));
        Assert.assertEquals(2, UsedMissingImagesTracker.getMissingCount());

        AtomicReference<DownloadPicturesService> serviceRef = new AtomicReference<>();
        SwingUtilities.invokeAndWait(() -> serviceRef.set(new DownloadPicturesService() {
            @Override
            DownloadImagesDialog createDialog() {
                return new DownloadImagesDialog() {
                    @Override
                    public void makeWindowCentered() {
                        // headless
                    }
                };
            }

            @Override
            InputStream openImageStream(CardDownloadData card, List<String> downloadUrls, List<String> errorsList) {
                return new ByteArrayInputStream(validJpg);
            }
        }));
        DownloadPicturesService service = serviceRef.get();

        CardImageSource fakeSource = new CardImageSource() {
            @Override
            public String getSourceName() {
                return "test-source";
            }

            @Override
            public float getAverageSizeKb() {
                return 10f;
            }

            @Override
            public CardImageUrls generateCardUrl(CardDownloadData card) {
                return new CardImageUrls("http://test.local/" + card.getSet() + "/" + card.getCollectorId());
            }

            @Override
            public CardImageUrls generateTokenUrl(CardDownloadData card) {
                return null;
            }

            @Override
            public List<String> getSupportedSets() {
                return Collections.singletonList("TS1");
            }

            @Override
            public boolean isCardSource() {
                return true;
            }

            @Override
            public boolean prepareDownloadList(DownloadServiceInfo downloadServiceInfo, List<CardDownloadData> downloadList) {
                return true;
            }

            @Override
            public boolean isCardImageProvided(String setCode, String cardName) {
                return true;
            }

            @Override
            public boolean isTokenSource() {
                return false;
            }

            @Override
            public void doPause(String httpImageUrl) {
            }
        };

        SwingUtilities.invokeAndWait(() -> {
            service.prepareDownloadForTests(fakeSource, Collections.emptyList(), 2);
            service.getDialogForTests().setUsedMissingCount(UsedMissingImagesTracker.getMissingCount(), false);
            service.getDialogForTests().showDownloadControls(true);
            service.getDialogForTests().setVisible(true);
            Assert.assertTrue("Amber used-missing banner must be visible in normal mode",
                    service.getDialogForTests().getUsedMissingBannerPanel().isVisible());
            Assert.assertEquals("Download used only (2)",
                    service.getDialogForTests().getDownloadUsedOnlyButton().getText());

            // Click amber banner button to switch in-place to used-missing-cards mode
            service.getDialogForTests().getDownloadUsedOnlyButton().doClick();
        });

        Assert.assertTrue("Switching to used-missing mode must finish loading promptly", service.awaitActiveLoadForTests(5000));
        SwingUtilities.invokeAndWait(() -> {
            Assert.assertFalse("Amber banner must hide once already in used-missing mode",
                    service.getDialogForTests().getUsedMissingBannerPanel().isVisible());
            Assert.assertEquals("- USED missing cards", service.getDialogForTests().getSetsCombo().getSelectedItem());
            Assert.assertEquals("Queue must contain only the 2 missing used cards",
                    2, service.getDownloadQueueForTests().size());
            Assert.assertTrue(service.getCurrentInfoForTests().contains("Used cards without images"));
        });

        // Execute download and verify files saved and tracker pruned to 0
        service.run();
        SwingUtilities.invokeAndWait(() -> {
        });

        Assert.assertEquals("Tracker must be pruned to 0 after downloading all missing used cards",
                0, UsedMissingImagesTracker.getMissingCount());
        Assert.assertTrue(service.getCardsMissingForTests().isEmpty());
    }

    private static byte[] createJpgBytes(Color color) throws IOException {
        BufferedImage img = new BufferedImage(16, 16, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = img.createGraphics();
        g.setColor(color);
        g.fillRect(0, 0, 16, 16);
        g.dispose();
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        ImageIO.write(img, "jpg", baos);
        return baos.toByteArray();
    }

    private static final class SimpleTestCard extends CardImpl {
        SimpleTestCard(String name, String setCode, String cardNumber) {
            super(UUID.randomUUID(), new CardSetInfo(name, setCode, cardNumber, Rarity.COMMON), new CardType[]{CardType.INSTANT}, "{R}");
        }

        private SimpleTestCard(final SimpleTestCard card) {
            super(card);
        }

        @Override
        public SimpleTestCard copy() {
            return new SimpleTestCard(this);
        }
    }

    private static final class SimpleDfcTestCard extends TransformingDoubleFacedCard {
        SimpleDfcTestCard(String setCode, String cardNumber) {
            super(UUID.randomUUID(),
                    new CardSetInfo("Delver of Secrets", setCode, cardNumber, Rarity.COMMON),
                    new CardType[]{CardType.CREATURE}, new SubType[]{SubType.HUMAN, SubType.WIZARD}, "{U}",
                    "Insectile Aberration",
                    new CardType[]{CardType.CREATURE}, new SubType[]{SubType.HUMAN, SubType.INSECT}, "U");
            this.getLeftHalfCard().setPT(1, 1);
            this.getRightHalfCard().setPT(3, 2);
        }

        private SimpleDfcTestCard(final SimpleDfcTestCard card) {
            super(card);
        }

        @Override
        public SimpleDfcTestCard copy() {
            return new SimpleDfcTestCard(this);
        }
    }
}
