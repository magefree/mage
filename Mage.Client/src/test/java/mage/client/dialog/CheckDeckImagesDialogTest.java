package mage.client.dialog;

import mage.cards.Card;
import mage.cards.CardGraphicInfo;
import mage.cards.CardImpl;
import mage.cards.CardSetInfo;
import mage.cards.decks.DeckCardInfo;
import mage.cards.decks.DeckCardLists;
import mage.cards.repository.CardInfo;
import mage.client.ClientGuiTestBase;
import mage.constants.CardType;
import mage.constants.Rarity;
import org.junit.After;
import org.junit.Assert;
import org.junit.Before;
import org.junit.Test;
import org.mage.plugins.card.images.CardDownloadData;
import org.mage.plugins.card.images.ImageFormat;
import org.mage.plugins.card.images.storage.FolderImageStorage;
import org.mage.plugins.card.images.wizard.diag.DeckImagesChecker;

import javax.swing.JDesktopPane;
import javax.swing.JTable;
import javax.swing.SwingUtilities;
import java.awt.Rectangle;
import java.awt.event.MouseEvent;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Base64;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

/**
 * Images: headless Swing tests for CheckDeckImagesDialog filtering, MageTable tooltips, and Download handoff (IW3e-1)
 * <p>
 * Covers user-facing scenarios:
 * - loading a deck shows only missing/broken/not-in-DB/deck-error rows by default and reveals OK cards when filter is unchecked
 * - hovering over a table row shows a full HTML-escaped tooltip with card, set/number, decks, and local details
 * - incremental live case-insensitive search filters rows across card name, set code, collector number, status, and deck name
 * - unrecognized deck files appear directly as DECK ERR rows with tooltips and cannot be selected for download
 * - unchecking a card or selecting visible rows updates the download count and hands only checked cards to DownloadPicturesService
 * - single-instance desktop lookup prevents opening duplicate CheckDeckImagesDialog windows
 *
 * @author JayDi85
 */
public class CheckDeckImagesDialogTest extends ClientGuiTestBase {

    private static final byte[] VALID_WEBP = Base64.getDecoder().decode(
            "UklGRloAAABXRUJQVlA4IE4AAACwAwCdASoIAAgAAMASJagCdLoB+AEsA/gH4AXf/dgH8ABq5xdmgAD++b/32dNH/z1OHRTMxpcE3/dAn/ugT/6tWKrS/y1YqtL/GkfKaAA="
    );

    private Path tempDir;

    @Before
    public void setUp() throws Exception {
        tempDir = Files.createTempDirectory("xmage-check-deck-dialog-test");
    }

    @After
    public void tearDown() throws Exception {
        drainSwing();
        deleteRecursively(tempDir);
    }

    @Test
    public void test_DeckCheckDialog_FiltersProblemsShowsTooltipsAndHandsSelectedCardsToDownload() throws Exception {
        // User scenario: a player opens CheckDeckImagesDialog for a deck containing 1 OK card, 1 missing card,
        // 1 broken card, and 1 not-in-DB card. Only the 3 problem rows are shown initially, hovering displays a full
        // HTML-escaped tooltip, unchecking 1 downloadable row updates the button count, and clicking Download passes
        // only the remaining checked card directly to the Download Images handoff callback.
        Path imagesRoot = Files.createDirectories(tempDir.resolve("images"));
        FolderImageStorage storage = new FolderImageStorage(imagesRoot);
        storage.write(new CardDownloadData("Forest", "M21", "272", false, 0), VALID_WEBP, ImageFormat.WEBP);
        Path sldDir = Files.createDirectories(imagesRoot.resolve("SLD"));
        Files.write(sldDir.resolve("Broken Bolt.full.jpg"), "<html>500</html>".getBytes(StandardCharsets.UTF_8));

        Map<String, CardInfo> db = new LinkedHashMap<>();
        db.put("M21|272", new CardInfo(new TestCard("Forest", "M21", "272")));
        db.put("SLD|10", new CardInfo(new TestCard("Broken Bolt", "SLD", "10")));
        db.put("MH3|55", new CardInfo(new TestCard("Missing & <Special> Card", "MH3", "55")));

        DeckImagesChecker checker = new DeckImagesChecker(new DeckImagesChecker.CardInfoResolver() {
            @Override
            public CardInfo findCard(String setCode, String cardNumber, String cardName) {
                return db.get(setCode + "|" + cardNumber);
            }

            @Override
            public CardInfo findMeldResult(String meldCardName, String preferredSetCode) {
                return null;
            }
        });

        DeckCardLists deck = new DeckCardLists();
        deck.setName("Test Gruul");
        deck.getCards().add(new DeckCardInfo("Forest", "272", "M21"));
        deck.getCards().add(new DeckCardInfo("Broken Bolt", "10", "SLD"));
        deck.getCards().add(new DeckCardInfo("Missing & <Special> Card", "55", "MH3"));
        deck.getSideboard().add(new DeckCardInfo("Unknown Card", "999", "UNK"));

        AtomicReference<List<CardDownloadData>> handedCards = new AtomicReference<>();
        AtomicReference<String> handedTitle = new AtomicReference<>();

        CheckDeckImagesDialog.Environment env = CheckDeckImagesDialog.Environment.builder()
                .storageSupplier(() -> storage)
                .checkerSupplier(() -> checker)
                .onDownloadCards((cards, title) -> {
                    handedCards.set(new ArrayList<>(cards));
                    handedTitle.set(title);
                })
                .build();

        AtomicReference<CheckDeckImagesDialog> dialogRef = new AtomicReference<>();
        SwingUtilities.invokeAndWait(() -> {
            CheckDeckImagesDialog dialog = new CheckDeckImagesDialog(env);
            dialogRef.set(dialog);
            dialog.loadDeckListsAndCheck("Test Gruul", deck);
        });

        Assert.assertTrue(dialogRef.get().awaitActiveWorker(5000));
        flushEdt();

        SwingUtilities.invokeAndWait(() -> {
            CheckDeckImagesDialog dialog = dialogRef.get();
            JTable table = dialog.getCardsTable();
            table.setSize(860, 260);
            table.doLayout();

            // By default only problem rows (Broken, Missing, Not in DB) are visible; OK Forest is filtered out
            Assert.assertTrue(dialog.getOnlyProblemsCheckBox().isSelected());
            Assert.assertEquals(3, table.getRowCount());
            Assert.assertEquals(2, dialog.getSelectedCardsToDownload().size());
            Assert.assertEquals("Download 2 missing/broken...", dialog.getDownloadButton().getText());

            // Hover tooltip on Missing row must escape '&' and '<' and include deck name
            Rectangle row1 = table.getCellRect(1, 2, false);
            MouseEvent hover = new MouseEvent(
                    table, MouseEvent.MOUSE_MOVED, System.currentTimeMillis(), 0,
                    row1.x + 10, row1.y + 5, 0, false
            );
            String tip = table.getToolTipText(hover);
            Assert.assertNotNull("MageTable hover tooltip must be shown", tip);
            String unwrapped = tip.replace("<br>", " ");
            Assert.assertTrue("Tooltip must include escaped card name: " + tip,
                    unwrapped.contains("Missing &amp; &lt;Special&gt; Card"));
            Assert.assertTrue("Tooltip must include deck name: " + tip,
                    unwrapped.contains("Test Gruul"));

            // Unchecking filter reveals all 4 rows including OK Forest
            dialog.getOnlyProblemsCheckBox().doClick();
            Assert.assertEquals(4, table.getRowCount());

            // Uncheck the first row (Broken Bolt) -> only Missing card remains selected for download
            table.setValueAt(Boolean.FALSE, 0, 0);
            Assert.assertEquals(1, dialog.getSelectedCardsToDownload().size());
            Assert.assertEquals("Download 1 missing/broken...", dialog.getDownloadButton().getText());

            // Click Download button -> hands off only the 1 checked card + deck title hint
            dialog.getDownloadButton().doClick();
        });

        Assert.assertNotNull("Download handoff callback must be invoked", handedCards.get());
        Assert.assertEquals(1, handedCards.get().size());
        Assert.assertEquals("Missing & <Special> Card", handedCards.get().get(0).getName());
        Assert.assertEquals("Test Gruul", handedTitle.get());
    }

    @Test
    public void test_DeckCheckDialog_IncrementalLiveSearchAcrossAllColumnsAndUnrecognizedDeckRow() throws Exception {
        // User scenario: a player checks two deck files plus an unrecognized .csv file, then types into
        // the Filter box to narrow rows live (case-insensitively) by card name, set code, collector number,
        // status badge, deck name, and multi-token queries, then selects only visible missing cards for download.
        Path imagesRoot = Files.createDirectories(tempDir.resolve("images-search"));
        FolderImageStorage storage = new FolderImageStorage(imagesRoot);
        storage.write(new CardDownloadData("Forest", "M21", "272", false, 0), VALID_WEBP, ImageFormat.WEBP);
        Path chkDir = Files.createDirectories(imagesRoot.resolve("CHK"));
        Files.write(chkDir.resolve("Lava Spike.full.jpg"), "<html>502</html>".getBytes(StandardCharsets.UTF_8));

        Map<String, CardInfo> db = new LinkedHashMap<>();
        db.put("M21|272", new CardInfo(new TestCard("Forest", "M21", "272")));
        db.put("CHK|178", new CardInfo(new TestCard("Lava Spike", "CHK", "178")));
        db.put("MH3|55", new CardInfo(new TestCard("Phlage, Titan of Fire's Fury", "MH3", "55")));

        DeckImagesChecker checker = new DeckImagesChecker(new DeckImagesChecker.CardInfoResolver() {
            @Override
            public CardInfo findCard(String setCode, String cardNumber, String cardName) {
                return db.get(setCode + "|" + cardNumber);
            }

            @Override
            public CardInfo findMeldResult(String meldCardName, String preferredSetCode) {
                return null;
            }
        });

        Path burnDeck = tempDir.resolve("ModernBurn.dck");
        Files.write(burnDeck, Arrays.asList(
                "NAME:Modern Burn",
                "4 [CHK:178] Lava Spike",
                "2 [M21:272] Forest"
        ), StandardCharsets.UTF_8);

        Path borosDeck = tempDir.resolve("BorosEnergy.dck");
        Files.write(borosDeck, Arrays.asList(
                "NAME:Boros Energy",
                "4 [MH3:55] Phlage, Titan of Fire's Fury"
        ), StandardCharsets.UTF_8);

        Path invalidCsv = tempDir.resolve("random-notes.csv");
        Files.write(invalidCsv, Collections.singletonList("col1,col2"), StandardCharsets.UTF_8);

        CheckDeckImagesDialog.Environment env = CheckDeckImagesDialog.Environment.builder()
                .storageSupplier(() -> storage)
                .checkerSupplier(() -> checker)
                .build();

        AtomicReference<CheckDeckImagesDialog> dialogRef = new AtomicReference<>();
        SwingUtilities.invokeAndWait(() -> {
            CheckDeckImagesDialog dialog = new CheckDeckImagesDialog(env);
            dialogRef.set(dialog);
            dialog.addDeckFilesAndCheck(Arrays.asList(burnDeck, borosDeck, invalidCsv));
        });

        Assert.assertTrue(dialogRef.get().awaitActiveWorker(5000));
        flushEdt();

        SwingUtilities.invokeAndWait(() -> {
            CheckDeckImagesDialog dialog = dialogRef.get();
            JTable table = dialog.getCardsTable();
            table.setSize(860, 260);
            table.doLayout();

            // Initially 3 problem rows visible: DECK ERR (random-notes.csv), BROKEN (Lava Spike), MISSING (Phlage)
            Assert.assertEquals(3, table.getRowCount());
            Assert.assertEquals("DECK ERR", table.getValueAt(0, 1));
            Assert.assertEquals("Deck not recognized", table.getValueAt(0, 2));
            Assert.assertEquals("random-notes.csv", table.getValueAt(0, 5));
            Assert.assertFalse("DECK ERR row must not be downloadable", table.isCellEditable(0, 0));

            // Search by set code (case-insensitive)
            dialog.getSearchField().setText("mh3");
            Assert.assertTrue(dialog.getClearSearchButton().isEnabled());
            Assert.assertEquals(1, table.getRowCount());
            Assert.assertEquals("Phlage, Titan of Fire's Fury", table.getValueAt(0, 2));
            Assert.assertTrue(dialog.getStatusLabel().getText().contains("Showing 1 of 4 row(s) matching 'mh3'"));

            // Search by collector number
            dialog.getSearchField().setText("178");
            Assert.assertEquals(1, table.getRowCount());
            Assert.assertEquals("Lava Spike", table.getValueAt(0, 2));

            // Search by deck filename for unrecognized deck row
            dialog.getSearchField().setText("NOTES.CSV");
            Assert.assertEquals(1, table.getRowCount());
            Assert.assertEquals("DECK ERR", table.getValueAt(0, 1));

            // Multi-token search combining deck name + status
            dialog.getSearchField().setText("burn broken");
            Assert.assertEquals(1, table.getRowCount());
            Assert.assertEquals("Lava Spike", table.getValueAt(0, 2));

            // Unchecking only-problems while searching 'forest' reveals the OK row
            dialog.getSearchField().setText("forest");
            Assert.assertEquals(0, table.getRowCount());
            dialog.getOnlyProblemsCheckBox().doClick();
            Assert.assertEquals(1, table.getRowCount());
            Assert.assertEquals("Forest", table.getValueAt(0, 2));

            // Select none -> filter to Boros -> Select visible selects ONLY Boros's missing card
            dialog.getSelectNoneButton().doClick();
            Assert.assertEquals(0, dialog.getSelectedCardsToDownload().size());
            dialog.getSearchField().setText("boros");
            Assert.assertEquals("Select visible missing/broken", dialog.getSelectAllButton().getText());
            dialog.getSelectAllButton().doClick();
            Assert.assertEquals(1, dialog.getSelectedCardsToDownload().size());
            Assert.assertEquals("Phlage, Titan of Fire's Fury", dialog.getSelectedCardsToDownload().get(0).getName());

            // Clear filter restores all 4 rows (since only-problems is currently unchecked)
            dialog.getClearSearchButton().doClick();
            Assert.assertFalse(dialog.getClearSearchButton().isEnabled());
            Assert.assertEquals("Select all missing/broken", dialog.getSelectAllButton().getText());
            Assert.assertEquals(4, table.getRowCount());
        });
    }

    @Test
    public void test_DeckCheckDialog_LiveSearchIgnoresLocalDirectoryPath() throws Exception {
        // User scenario: a player's XMage install, user home, or deck folder contains digits or words
        // like "xmage-1.4.64-178-jace". Filtering by collector number "178", card name token "jace",
        // or install folder tokens ("xmage", "64") must match only table columns/details and never
        // spuriously match unrelated cards or unrecognized deck rows via their parent disk directory path.
        Path installDir = Files.createDirectories(tempDir.resolve("xmage-1.4.64-178-jace"));
        Path imagesRoot = Files.createDirectories(installDir.resolve("images"));
        FolderImageStorage storage = new FolderImageStorage(imagesRoot);
        storage.write(new CardDownloadData("Forest", "M21", "272", false, 0), VALID_WEBP, ImageFormat.WEBP);
        Path chkDir = Files.createDirectories(imagesRoot.resolve("CHK"));
        Files.write(chkDir.resolve("Lava Spike.full.jpg"), "<html>502</html>".getBytes(StandardCharsets.UTF_8));

        Map<String, CardInfo> db = new LinkedHashMap<>();
        db.put("M21|272", new CardInfo(new TestCard("Forest", "M21", "272")));
        db.put("CHK|178", new CardInfo(new TestCard("Lava Spike", "CHK", "178")));
        db.put("WWK|31", new CardInfo(new TestCard("Jace, the Mind Sculptor", "WWK", "31")));

        DeckImagesChecker checker = new DeckImagesChecker(new DeckImagesChecker.CardInfoResolver() {
            @Override
            public CardInfo findCard(String setCode, String cardNumber, String cardName) {
                return db.get(setCode + "|" + cardNumber);
            }

            @Override
            public CardInfo findMeldResult(String meldCardName, String preferredSetCode) {
                return null;
            }
        });

        Path deckFile = installDir.resolve("ModernDeck.dck");
        Files.write(deckFile, Arrays.asList(
                "NAME:Modern Deck",
                "4 [CHK:178] Lava Spike",
                "2 [WWK:31] Jace, the Mind Sculptor",
                "2 [M21:272] Forest"
        ), StandardCharsets.UTF_8);

        Path invalidCsv = installDir.resolve("random-notes.csv");
        Files.write(invalidCsv, Collections.singletonList("col1,col2"), StandardCharsets.UTF_8);

        CheckDeckImagesDialog.Environment env = CheckDeckImagesDialog.Environment.builder()
                .storageSupplier(() -> storage)
                .checkerSupplier(() -> checker)
                .build();

        AtomicReference<CheckDeckImagesDialog> dialogRef = new AtomicReference<>();
        onSwing(() -> {
            CheckDeckImagesDialog dialog = new CheckDeckImagesDialog(env);
            dialogRef.set(dialog);
            dialog.addDeckFilesAndCheck(Arrays.asList(deckFile, invalidCsv));
        });

        Assert.assertTrue(dialogRef.get().awaitActiveWorker(5000));
        drainSwing();

        onSwing(() -> {
            CheckDeckImagesDialog dialog = dialogRef.get();
            JTable table = dialog.getCardsTable();
            dialog.getOnlyProblemsCheckBox().doClick();
            Assert.assertEquals(4, table.getRowCount());

            // "178" appears in parent folder "xmage-1.4.64-178-jace", but must match only Lava Spike (CHK #178)
            dialog.getSearchField().setText("178");
            Assert.assertEquals(1, table.getRowCount());
            Assert.assertEquals("Lava Spike", table.getValueAt(0, 2));

            // "jace" appears in parent folder "xmage-1.4.64-178-jace", but must match only Jace, the Mind Sculptor
            dialog.getSearchField().setText("jace");
            Assert.assertEquals(1, table.getRowCount());
            Assert.assertEquals("Jace, the Mind Sculptor", table.getValueAt(0, 2));

            // "xmage" and "64" appear only in parent folder "xmage-1.4.64-178-jace" -> must match no rows
            dialog.getSearchField().setText("xmage");
            Assert.assertEquals(0, table.getRowCount());
            dialog.getSearchField().setText("64");
            Assert.assertEquals(0, table.getRowCount());

            // Unrecognized deck filename itself remains searchable via Deck(s) column
            dialog.getSearchField().setText("random-notes.csv");
            Assert.assertEquals(1, table.getRowCount());
            Assert.assertEquals("DECK ERR", table.getValueAt(0, 1));
        });
    }

    @Test
    public void test_FindVisibleDialog_DetectsOpenDeckCheckDialogAndIgnoresHidden() throws Exception {
        // User scenario: clicking Check Decks while the dialog is already open focuses the existing window
        // instead of opening duplicates; closing it allows opening a new one.
        CheckDeckImagesDialog.Environment env = CheckDeckImagesDialog.Environment.builder()
                .storageSupplier(() -> new FolderImageStorage(tempDir))
                .checkerSupplier(() -> new DeckImagesChecker(new DeckImagesChecker.CardInfoResolver() {
                    @Override
                    public CardInfo findCard(String setCode, String cardNumber, String cardName) {
                        return null;
                    }

                    @Override
                    public CardInfo findMeldResult(String meldCardName, String preferredSetCode) {
                        return null;
                    }
                }))
                .build();

        SwingUtilities.invokeAndWait(() -> {
            JDesktopPane desktop = new JDesktopPane();
            Assert.assertNull(CheckDeckImagesDialog.findVisibleDialog(null));
            Assert.assertNull(CheckDeckImagesDialog.findVisibleDialog(desktop));

            CheckDeckImagesDialog dialog = new CheckDeckImagesDialog(env);
            desktop.add(dialog);
            dialog.setVisible(true);
            Assert.assertSame(dialog, CheckDeckImagesDialog.findVisibleDialog(desktop));

            // Minimized (iconified) internal frame has isVisible() == false, so findVisibleDialog must still locate it
            dialog.setIconifiable(true);
            try {
                dialog.setIcon(true);
            } catch (Exception e) {
                Assert.fail("Unexpected veto when iconifying dialog: " + e.getMessage());
            }
            Assert.assertSame("Iconified dialog must still be detected by findVisibleDialog",
                    dialog, CheckDeckImagesDialog.findVisibleDialog(desktop));

            try {
                dialog.setIcon(false);
            } catch (Exception e) {
                Assert.fail("Unexpected veto when restoring dialog: " + e.getMessage());
            }
            dialog.hideDialog();
            Assert.assertNull(CheckDeckImagesDialog.findVisibleDialog(desktop));
        });
    }

    @Test
    public void test_TitleBarCloseButton_CancelsActiveScanAndHidesDialog() throws Exception {
        // User scenario: a player clicks the title-bar [X] close button while a deck check is running;
        // the dialog must lock Cancel as "Stopping...", keep waiting until the worker exits cleanly,
        // and then hide the dialog once the worker has finished.
        CountDownLatch scanStarted = new CountDownLatch(1);
        CountDownLatch allowExit = new CountDownLatch(1);

        DeckImagesChecker blockingChecker = new DeckImagesChecker(new DeckImagesChecker.CardInfoResolver() {
            @Override
            public CardInfo findCard(String setCode, String cardNumber, String cardName) {
                scanStarted.countDown();
                try {
                    allowExit.await(3, TimeUnit.SECONDS);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
                return null;
            }

            @Override
            public CardInfo findMeldResult(String meldCardName, String preferredSetCode) {
                return null;
            }
        });

        DeckCardLists deck = new DeckCardLists();
        deck.setName("Closing Test Deck");
        deck.getCards().add(new DeckCardInfo("Lightning Bolt", "149", "M11"));

        CheckDeckImagesDialog.Environment env = CheckDeckImagesDialog.Environment.builder()
                .storageSupplier(() -> new FolderImageStorage(tempDir))
                .checkerSupplier(() -> blockingChecker)
                .build();

        AtomicReference<CheckDeckImagesDialog> dialogRef = new AtomicReference<>();
        SwingUtilities.invokeAndWait(() -> {
            JDesktopPane desktop = new JDesktopPane();
            CheckDeckImagesDialog dialog = new CheckDeckImagesDialog(env);
            desktop.add(dialog);
            dialog.setVisible(true);
            dialogRef.set(dialog);
            dialog.loadDeckListsAndCheck("Closing Test Deck", deck);
        });

        Assert.assertTrue("Background check must start promptly", scanStarted.await(5, TimeUnit.SECONDS));
        flushEdt();

        SwingUtilities.invokeAndWait(() -> {
            CheckDeckImagesDialog dialog = dialogRef.get();
            Assert.assertTrue(dialog.isVisible());
            Assert.assertFalse("Close button must be locked while scan is active", dialog.getCloseButton().isEnabled());
            dialog.doDefaultCloseAction();
            Assert.assertTrue("Dialog must wait for worker stop before hiding", dialog.isVisible());
            Assert.assertFalse("Cancel button must disable while stopping", dialog.getCancelScanButton().isEnabled());
            Assert.assertEquals("Stopping...", dialog.getCancelScanButton().getText());
            Assert.assertTrue(dialog.getStatusLabel().getText().contains("Stopping"));
        });

        allowExit.countDown();
        Assert.assertTrue(dialogRef.get().awaitActiveWorker(5000));
        flushEdt();

        SwingUtilities.invokeAndWait(() -> Assert.assertFalse(
                "Dialog must hide cleanly as soon as the cancelled scan worker exits",
                dialogRef.get().isVisible()
        ));
    }

    @Test
    public void test_CloseByTitleBarAndCloseButton_DoesNotRecurseWhenRemoveDialogCallsSetClosed() throws Exception {
        // User scenario: a player opens CheckDeckImagesDialog from Deck Editor and closes it via the title-bar [X]
        // or the Close button. MageDialog.removeDialog() calls setClosed(true), which fires internalFrameClosing;
        // both paths must complete cleanly without StackOverflowError recursion.
        CheckDeckImagesDialog.Environment env = CheckDeckImagesDialog.Environment.builder()
                .storageSupplier(() -> new FolderImageStorage(tempDir))
                .checkerSupplier(() -> new DeckImagesChecker(new DeckImagesChecker.CardInfoResolver() {
                    @Override
                    public CardInfo findCard(String setCode, String cardNumber, String cardName) {
                        return null;
                    }

                    @Override
                    public CardInfo findMeldResult(String meldCardName, String preferredSetCode) {
                        return null;
                    }
                }))
                .build();

        SwingUtilities.invokeAndWait(() -> {
            JDesktopPane desktop = new JDesktopPane();

            // 1. Close via title-bar [X] with real MageDialog.removeDialog() -> setClosed(true)
            CheckDeckImagesDialog dialogByX = new CheckDeckImagesDialog(env) {
                @Override
                void removeFromDesktop() {
                    removeDialog();
                }
            };
            desktop.add(dialogByX);
            dialogByX.setVisible(true);
            dialogByX.doDefaultCloseAction();
            Assert.assertFalse("Closing via [X] must hide dialog", dialogByX.isVisible());
            Assert.assertTrue("Closing via [X] must mark internal frame closed", dialogByX.isClosed());

            // 2. Close via Close button with real MageDialog.removeDialog() -> setClosed(true)
            CheckDeckImagesDialog dialogByButton = new CheckDeckImagesDialog(env) {
                @Override
                void removeFromDesktop() {
                    removeDialog();
                }
            };
            desktop.add(dialogByButton);
            dialogByButton.setVisible(true);
            dialogByButton.getCloseButton().doClick();
            Assert.assertFalse("Closing via Close button must hide dialog", dialogByButton.isVisible());
            Assert.assertTrue("Closing via Close button must mark internal frame closed", dialogByButton.isClosed());
        });
    }

    @Test
    public void test_DeckCheckDialog_ShowsLiveProgressAndCancelButtonDuringLongCheck() throws Exception {
        // User scenario: a player checks a large batch of cube decks; while checking runs in the background,
        // the progress bar and Cancel button are visible, and clicking Cancel aborts the scan cleanly without closing the dialog.
        CountDownLatch scanStarted = new CountDownLatch(1);
        CountDownLatch allowExit = new CountDownLatch(1);

        DeckImagesChecker blockingChecker = new DeckImagesChecker(new DeckImagesChecker.CardInfoResolver() {
            @Override
            public CardInfo findCard(String setCode, String cardNumber, String cardName) {
                scanStarted.countDown();
                try {
                    allowExit.await(3, TimeUnit.SECONDS);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
                return null;
            }

            @Override
            public CardInfo findMeldResult(String meldCardName, String preferredSetCode) {
                return null;
            }
        });

        DeckCardLists cube = new DeckCardLists();
        cube.setName("Large Cube");
        cube.getCards().add(new DeckCardInfo("Lightning Bolt", "149", "M11"));

        CheckDeckImagesDialog.Environment env = CheckDeckImagesDialog.Environment.builder()
                .storageSupplier(() -> new FolderImageStorage(tempDir))
                .checkerSupplier(() -> blockingChecker)
                .build();

        AtomicReference<CheckDeckImagesDialog> dialogRef = new AtomicReference<>();
        SwingUtilities.invokeAndWait(() -> {
            CheckDeckImagesDialog dialog = new CheckDeckImagesDialog(env);
            dialogRef.set(dialog);
            Assert.assertFalse(dialog.getScanProgressBar().isVisible());
            dialog.loadDeckListsAndCheck("Large Cube", cube);
        });

        Assert.assertTrue("Background check must start promptly", scanStarted.await(5, TimeUnit.SECONDS));
        flushEdt();

        SwingUtilities.invokeAndWait(() -> {
            CheckDeckImagesDialog dialog = dialogRef.get();
            Assert.assertTrue("Progress bar must be visible during active scan", dialog.getScanProgressBar().isVisible());
            Assert.assertTrue("Cancel button must be visible during active scan", dialog.getCancelScanButton().isVisible());
            Assert.assertTrue("Cancel button must be enabled during active scan", dialog.getCancelScanButton().isEnabled());
            Assert.assertFalse(dialog.getAddDecksButton().isEnabled());
            Assert.assertFalse(dialog.getOnlyProblemsCheckBox().isEnabled());
            Assert.assertFalse(dialog.getSearchField().isEnabled());
            Assert.assertFalse(dialog.getCloseButton().isEnabled());

            // Clicking Cancel switches into guaranteed-stop state until the worker actually exits
            dialog.getCancelScanButton().doClick();
            Assert.assertTrue("Progress bar must stay visible while worker is stopping", dialog.getScanProgressBar().isVisible());
            Assert.assertFalse("Cancel button must disable while stopping", dialog.getCancelScanButton().isEnabled());
            Assert.assertEquals("Stopping...", dialog.getCancelScanButton().getText());
            Assert.assertFalse("Controls must remain locked until worker exits", dialog.getAddDecksButton().isEnabled());
            Assert.assertTrue(dialog.getStatusLabel().getText().contains("Stopping"));
        });

        allowExit.countDown();
        Assert.assertTrue(dialogRef.get().awaitActiveWorker(5000));
        flushEdt();

        SwingUtilities.invokeAndWait(() -> {
            CheckDeckImagesDialog dialog = dialogRef.get();
            Assert.assertFalse("Progress bar must hide after worker exits", dialog.getScanProgressBar().isVisible());
            Assert.assertTrue("Add decks button must re-enable after worker exits", dialog.getAddDecksButton().isEnabled());
            Assert.assertTrue("Filter checkbox must re-enable after worker exits", dialog.getOnlyProblemsCheckBox().isEnabled());
            Assert.assertTrue("Search box must re-enable after worker exits", dialog.getSearchField().isEnabled());
            Assert.assertTrue("Close button must re-enable after worker exits", dialog.getCloseButton().isEnabled());
            Assert.assertTrue(dialog.getStatusLabel().getText().contains("cancelled"));
        });
    }

    private static void flushEdt() throws Exception {
        drainSwing();
    }

    private static void deleteRecursively(Path dir) throws IOException {
        if (dir == null || !Files.exists(dir)) {
            return;
        }
        Files.walk(dir)
                .sorted(Comparator.reverseOrder())
                .forEach(p -> {
                    try {
                        Files.deleteIfExists(p);
                    } catch (IOException ignored) {
                    }
                });
    }

    private static final class TestCard extends CardImpl {
        TestCard(String name, String setCode, String cardNumber) {
            super(UUID.randomUUID(),
                    new CardSetInfo(name, setCode, cardNumber, Rarity.COMMON, new CardGraphicInfo(null, false)),
                    new CardType[]{CardType.CREATURE}, "{G}");
        }

        private TestCard(TestCard card) {
            super(card);
        }

        @Override
        public Card copy() {
            return new TestCard(this);
        }
    }
}
