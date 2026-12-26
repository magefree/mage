package org.mage.plugins.card.images.wizard.diag;

import mage.cards.Card;
import mage.cards.CardGraphicInfo;
import mage.cards.CardImpl;
import mage.cards.CardSetInfo;
import mage.cards.MeldCard;
import mage.cards.ModalDoubleFacedCard;
import mage.cards.decks.Deck;
import mage.cards.decks.DeckCardInfo;
import mage.cards.decks.DeckCardLists;
import mage.cards.repository.CardInfo;
import mage.constants.CardType;
import mage.constants.Rarity;
import mage.constants.SubType;
import org.junit.After;
import org.junit.Assert;
import org.junit.Before;
import org.junit.Test;
import org.mage.plugins.card.images.CardDownloadData;
import org.mage.plugins.card.images.ImageFormat;
import org.mage.plugins.card.images.storage.FolderImageStorage;
import org.mage.plugins.card.images.storage.ZipImageStorage;

import javax.imageio.ImageIO;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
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
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Images: unit tests for DeckImagesChecker across .dck files, in-memory Decks, Folder/ZIP storage, and DFC/Meld cards
 * <p>
 * Covers user-facing scenarios:
 * - checking multiple .dck files deduplicates shared cards and tracks every deck referencing each printing
 * - expanding DFC back faces and meld results so missing backs/melds are caught before a game starts
 * - distinguishing OK, missing, broken (0-byte, HTML stub, truncated JPEG), and not-in-DB cards across Folder and ZIP storage
 * - checking an in-memory Deck (as opened in Deck Editor) without requiring a saved file on disk
 * - supporting all Deck Editor formats (.dck_info, .txt, .dec, .mwdeck, .dek, .cod, .o8d, .json, .draft, .mtga)
 *   and emitting a table row with UNRECOGNIZED_DECK status for unsupported, empty, corrupt, or missing deck files
 *
 * @author JayDi85
 */
public class DeckImagesCheckerTest {

    private static final byte[] VALID_WEBP = Base64.getDecoder().decode(
            "UklGRloAAABXRUJQVlA4IE4AAACwAwCdASoIAAgAAMASJagCdLoB+AEsA/gH4AXf/dgH8ABq5xdmgAD++b/32dNH/z1OHRTMxpcE3/dAn/ugT/6tWKrS/y1YqtL/GkfKaAA="
    );

    private Path tempDir;

    @Before
    public void setUp() throws Exception {
        tempDir = Files.createTempDirectory("xmage-deck-checker-test");
    }

    @After
    public void tearDown() throws Exception {
        deleteRecursively(tempDir);
    }

    @Test
    public void test_CheckDeckFiles_DeduplicatesExpandsDfcAndMeldAndDetectsMissingBrokenNotInDb_FolderMode() throws Exception {
        // User scenario: a player selects two .dck files sharing Lightning Bolt, plus a double-faced card,
        // a meld front card, a broken truncated/HTML image, and an unimplemented card. DeckImagesChecker must
        // deduplicate shared cards, expand DFC back & meld result images, flag missing/broken/not-in-DB rows,
        // and return only downloadable missing/broken cards for DownloadImagesDialog.
        CardInfo boltInfo = new CardInfo(new TestSimpleCard("Lightning Bolt", "M11", "149"));
        CardInfo mdfcInfo = new CardInfo(new TestModalCard("Emeria's Call", "Emeria, Shattered Skyclave", "ZNR", "12"));
        TestMeldCard brisela = new TestMeldCard("Brisela, Voice of Nightmares", "EMN", "15b");
        CardInfo briselaInfo = new CardInfo(brisela);
        CardInfo giselaInfo = new CardInfo(new TestMeldFrontCard("Gisela, the Broken Blade", "EMN", "28", brisela));
        CardInfo brokenCardInfo = new CardInfo(new TestSimpleCard("Lava Spike", "CHK", "178"));

        Map<String, CardInfo> db = new LinkedHashMap<>();
        db.put("M11|149", boltInfo);
        db.put("ZNR|12", mdfcInfo);
        db.put("EMN|28", giselaInfo);
        db.put("CHK|178", brokenCardInfo);

        DeckImagesChecker checker = new DeckImagesChecker(createFakeResolver(db, Collections.singletonMap("Brisela, Voice of Nightmares", briselaInfo)));

        Path deckA = tempDir.resolve("Burn.dck");
        Files.write(deckA, Arrays.asList(
                "NAME:Modern Burn",
                "4 [M11:149] Lightning Bolt",
                "4 [CHK:178] Lava Spike",
                "SB: 2 [ZNR:12] Emeria's Call"
        ), StandardCharsets.UTF_8);

        Path deckB = tempDir.resolve("Angels.dck");
        Files.write(deckB, Arrays.asList(
                "NAME:Angels",
                "4 [M11:149] Lightning Bolt",
                "2 [EMN:28] Gisela, the Broken Blade",
                "1 [UNK:999] Future Unimplemented Card"
        ), StandardCharsets.UTF_8);

        Path imagesRoot = Files.createDirectories(tempDir.resolve("images-folder"));
        FolderImageStorage storage = new FolderImageStorage(imagesRoot);
        // Bolt is valid WEBP -> OK
        storage.write(new CardDownloadData("Lightning Bolt", "M11", "149", false, 0), VALID_WEBP, ImageFormat.WEBP);
        // Emeria's Call front is valid JPG -> OK, while back face is missing -> MISSING_IMAGE
        byte[] validJpg = createValidJpgBytes(Color.CYAN);
        storage.write(new CardDownloadData("Emeria's Call", "ZNR", "12", false, 0), validJpg, ImageFormat.JPG);
        // Lava Spike exists on disk but is a truncated JPEG -> BROKEN_IMAGE
        Path chkDir = Files.createDirectories(imagesRoot.resolve("CHK"));
        Files.write(chkDir.resolve("Lava Spike.full.jpg"), Arrays.copyOf(validJpg, Math.min(48, validJpg.length / 4)));
        // Gisela front & Brisela meld result are both missing -> MISSING_IMAGE

        DeckImageCheckReport report = checker.checkDeckFiles(Arrays.asList(deckA, deckB), storage);

        Assert.assertEquals(2, report.getDeckNames().size());
        Assert.assertTrue("Valid .dck imports must have no warnings: " + report.getImportWarnings(),
                report.getImportWarnings().isEmpty());
        // Unique images: Lightning Bolt (OK), Emeria's Call (OK), Emeria Shattered Skyclave (Missing),
        // Gisela (Missing), Brisela meld (Missing), Lava Spike (Broken), Future Unimplemented Card (Not in DB) = 7
        Assert.assertEquals(7, report.getTotalUniqueImages());
        Assert.assertEquals(1, report.getBrokenCount());
        Assert.assertEquals(3, report.getMissingCount());
        Assert.assertEquals(1, report.getNotInDbCount());
        Assert.assertEquals(2, report.getOkCount());
        Assert.assertEquals(4, report.getDownloadableCount());
        Assert.assertEquals(4, report.getDownloadableCards().size());

        // Broken must sort first
        Assert.assertEquals(DeckImageCheckEntry.Status.BROKEN_IMAGE, report.getEntries().get(0).getStatus());
        Assert.assertEquals("Lava Spike", report.getEntries().get(0).getCardName());

        // Shared Lightning Bolt must be deduplicated with both deck names listed
        DeckImageCheckEntry boltEntry = findEntry(report, "Lightning Bolt");
        Assert.assertNotNull(boltEntry);
        Assert.assertEquals(DeckImageCheckEntry.Status.OK, boltEntry.getStatus());
        Assert.assertEquals(2, boltEntry.getDeckNames().size());

        // DFC back face & meld result must carry descriptive face labels
        DeckImageCheckEntry backEntry = findEntry(report, "Emeria, Shattered Skyclave");
        Assert.assertNotNull("DFC back face must be expanded", backEntry);
        Assert.assertEquals(DeckImageCheckEntry.Status.MISSING_IMAGE, backEntry.getStatus());
        Assert.assertEquals("Back", backEntry.getFaceLabel());

        DeckImageCheckEntry meldEntry = findEntry(report, "Brisela, Voice of Nightmares");
        Assert.assertNotNull("Meld result must be expanded", meldEntry);
        Assert.assertEquals(DeckImageCheckEntry.Status.MISSING_IMAGE, meldEntry.getStatus());
        Assert.assertEquals("Meld", meldEntry.getFaceLabel());

        // Not-in-DB card must NOT be downloadable
        DeckImageCheckEntry unknownEntry = findEntry(report, "Future Unimplemented Card");
        Assert.assertNotNull(unknownEntry);
        Assert.assertEquals(DeckImageCheckEntry.Status.MISSING_IN_DB, unknownEntry.getStatus());
        Assert.assertFalse(unknownEntry.isDownloadable());
    }

    @Test
    public void test_CheckInMemoryDeck_ZipStorage_DetectsZeroByteHtmlBrokenAndValidImages() throws Exception {
        // User scenario: a player clicks 'Check deck images' from Deck Editor while using ZIP image storage.
        // The checker inspects the live Deck object directly against ZIP archives, flagging a corrupt HTML entry
        // and a missing card while marking valid ZIP images as OK.
        Card okCard = new TestSimpleCard("Counterspell", "MH2", "267");
        Card brokenCard = new TestSimpleCard("Brainstorm", "STA", "13");
        Card missingCard = new TestSimpleCard("Ponder", "M12", "73");

        Deck deck = new Deck();
        deck.setName("Legacy Blue");
        deck.getCards().add(okCard);
        deck.getCards().add(brokenCard);
        deck.getSideboard().add(missingCard);

        Map<String, CardInfo> db = new LinkedHashMap<>();
        db.put("MH2|267", new CardInfo(okCard));
        db.put("STA|13", new CardInfo(brokenCard));
        db.put("M12|73", new CardInfo(missingCard));

        Path zipRoot = Files.createDirectories(tempDir.resolve("images-zip"));
        ZipImageStorage storage = new ZipImageStorage(zipRoot);
        storage.write(new CardDownloadData("Counterspell", "MH2", "267", false, 0), VALID_WEBP, ImageFormat.WEBP);
        storage.write(new CardDownloadData("Brainstorm", "STA", "13", false, 0),
                "<html><body>502 Bad Gateway</body></html>".getBytes(StandardCharsets.UTF_8), ImageFormat.JPG);
        storage.flush();

        DeckImagesChecker checker = new DeckImagesChecker(createFakeResolver(db, Collections.emptyMap()));
        DeckImageCheckReport report = checker.checkDeck(deck, storage);

        Assert.assertEquals(Collections.singletonList("Legacy Blue"), report.getDeckNames());
        Assert.assertEquals(3, report.getTotalUniqueImages());
        Assert.assertEquals(1, report.getOkCount());
        Assert.assertEquals(1, report.getBrokenCount());
        Assert.assertEquals(1, report.getMissingCount());
        Assert.assertEquals(2, report.getDownloadableCount());
        Assert.assertEquals(DeckImageCheckEntry.Status.BROKEN_IMAGE, findEntry(report, "Brainstorm").getStatus());
        Assert.assertEquals(DeckImageCheckEntry.Status.MISSING_IMAGE, findEntry(report, "Ponder").getStatus());
        Assert.assertEquals(DeckImageCheckEntry.Status.OK, findEntry(report, "Counterspell").getStatus());
    }

    @Test
    public void test_CheckDeckFiles_SupportsDckInfoAndTextFormatsAndReportsUnrecognizedDecksAsTableRows() throws Exception {
        // User scenario: a player selects a mix of deck files: a .dck_info export (with metadata columns),
        // a .txt deck list, an unsupported .csv file, an empty .dck file, and a missing file path.
        // Supported formats must load normally, while unrecognized/empty/missing files must appear directly
        // as UNRECOGNIZED_DECK rows in the results table (never silently dropped and never marked downloadable).
        for (String ext : new String[]{"dck", "dck_info", "txt", "dec", "mwdeck", "dek", "cod", "o8d", "json", "draft", "mtga"}) {
            Assert.assertTrue("Extension must be supported: " + ext, DeckImagesChecker.isSupportedDeckExtension("sample." + ext));
        }
        Assert.assertFalse(DeckImagesChecker.isSupportedDeckExtension("notes.csv"));
        Assert.assertFalse(DeckImagesChecker.isSupportedDeckExtension("README"));

        CardInfo boltInfo = new CardInfo(new TestSimpleCard("Lightning Bolt", "M11", "149"));
        CardInfo guideInfo = new CardInfo(new TestSimpleCard("Goblin Guide", "ZEN", "126"));
        Map<String, CardInfo> db = new LinkedHashMap<>();
        db.put("M11|149", boltInfo);
        db.put("ZEN|126", guideInfo);

        // Use real default importer for .dck_info / .csv / empty .dck, plus offline stub for .txt (no H2 DB in unit tests)
        DeckImagesChecker.DeckFileImporter defaultImporter = DeckImagesChecker.createDefaultDeckFileImporter();
        DeckImagesChecker.DeckFileImporter hybridImporter = (file, errors) -> {
            if (file.getFileName().toString().endsWith(".txt")) {
                DeckCardLists parsed = new DeckCardLists();
                parsed.setName("Text Burn");
                parsed.getCards().add(new DeckCardInfo("Goblin Guide", "126", "ZEN"));
                return parsed;
            }
            return defaultImporter.importFile(file, errors);
        };

        DeckImagesChecker checker = new DeckImagesChecker(createFakeResolver(db, Collections.emptyMap()), hybridImporter);

        Path dckInfoFile = tempDir.resolve("InfoBurn.dck_info");
        Files.write(dckInfoFile, Arrays.asList(
                "NAME:Info Burn",
                "4 [M11:149] Lightning Bolt ;; Red ;; [Instant] ;; 1"
        ), StandardCharsets.UTF_8);

        Path txtDeckFile = tempDir.resolve("BurnList.txt");
        Files.write(txtDeckFile, Collections.singletonList("4 Goblin Guide"), StandardCharsets.UTF_8);

        Path unsupportedCsv = tempDir.resolve("broken-notes.csv");
        Files.write(unsupportedCsv, Collections.singletonList("not,a,deck,file"), StandardCharsets.UTF_8);

        Path emptyDck = tempDir.resolve("empty.dck");
        Files.write(emptyDck, Collections.singletonList("# empty deck with comments only"), StandardCharsets.UTF_8);

        Path missingFile = tempDir.resolve("deleted.mtga");

        Path imagesRoot = Files.createDirectories(tempDir.resolve("images-formats"));
        FolderImageStorage storage = new FolderImageStorage(imagesRoot);
        storage.write(new CardDownloadData("Lightning Bolt", "M11", "149", false, 0), VALID_WEBP, ImageFormat.WEBP);

        DeckImageCheckReport report = checker.checkDeckFiles(
                Arrays.asList(dckInfoFile, txtDeckFile, unsupportedCsv, emptyDck, missingFile),
                storage
        );

        Assert.assertEquals(5, report.getDeckNames().size());
        Assert.assertEquals(2, report.getTotalUniqueImages());
        Assert.assertEquals(3, report.getUnrecognizedDeckCount());
        Assert.assertEquals(1, report.getOkCount());
        Assert.assertEquals(1, report.getMissingCount());
        Assert.assertEquals(1, report.getDownloadableCount());
        Assert.assertTrue(report.hasProblems());

        // Valid .dck_info stripped metadata cleanly and matched local WEBP image
        DeckImageCheckEntry bolt = findEntry(report, "Lightning Bolt");
        Assert.assertNotNull(".dck_info card must be parsed without ';;' metadata", bolt);
        Assert.assertEquals(DeckImageCheckEntry.Status.OK, bolt.getStatus());

        // Valid .txt format card was detected as missing and downloadable
        DeckImageCheckEntry guide = findEntry(report, "Goblin Guide");
        Assert.assertNotNull(".txt deck card must be checked", guide);
        Assert.assertEquals(DeckImageCheckEntry.Status.MISSING_IMAGE, guide.getStatus());
        Assert.assertTrue(guide.isDownloadable());

        // First 3 rows must be UNRECOGNIZED_DECK (sorted ahead of MISSING/OK), problem=true, downloadable=false
        for (int i = 0; i < 3; i++) {
            DeckImageCheckEntry errRow = report.getEntries().get(i);
            Assert.assertEquals(DeckImageCheckEntry.Status.UNRECOGNIZED_DECK, errRow.getStatus());
            Assert.assertTrue(errRow.isProblem());
            Assert.assertFalse(errRow.isDownloadable());
            Assert.assertEquals("-", errRow.getSetAndNumberDisplay());
        }

        // Verify each unrecognized file appears with its filename in Deck(s) and non-empty reason
        Assert.assertNotNull(findEntryByDeck(report, "broken-notes.csv"));
        Assert.assertTrue(findEntryByDeck(report, "broken-notes.csv").getDetails().contains("Unsupported deck file format"));
        Assert.assertNotNull(findEntryByDeck(report, "empty.dck"));
        Assert.assertNotNull(findEntryByDeck(report, "deleted.mtga"));
        Assert.assertEquals("Deck file not found", findEntryByDeck(report, "deleted.mtga").getCardName());
    }

    @Test
    public void test_CheckDeckFiles_DeduplicatesDbLookupsReportsProgressAndSupportsCancel() throws Exception {
        // User scenario: a player selects multiple overlapping decks spanning several sets.
        // DeckImagesChecker must deduplicate raw (set, number, name) slots BEFORE querying CardRepository,
        // inspect Folder and ZIP storage cleanly, emit progress callbacks, and honor cancellation.
        byte[] validJpg = createValidJpgBytes(Color.ORANGE);
        Map<String, CardInfo> db = new LinkedHashMap<>();
        for (int s = 1; s <= 4; s++) {
            String set = "S0" + s;
            for (int c = 1; c <= 10; c++) {
                String num = String.valueOf(c);
                String name = "Cube Card " + set + " " + num;
                db.put(set + "|" + num, new CardInfo(new TestSimpleCard(name, set, num)));
            }
        }

        // 3 overlapping decks sharing all 40 unique cards (120 total card slots -> must only trigger 40 DB lookups!)
        Path d1 = tempDir.resolve("Cube1.dck");
        Path d2 = tempDir.resolve("Cube2.dck");
        Path d3 = tempDir.resolve("Cube3.dck");
        List<String> deckLines = new ArrayList<>();
        for (int s = 1; s <= 4; s++) {
            for (int c = 1; c <= 10; c++) {
                deckLines.add("1 [S0" + s + ":" + c + "] Cube Card S0" + s + " " + c);
            }
        }
        Files.write(d1, deckLines, StandardCharsets.UTF_8);
        Files.write(d2, deckLines, StandardCharsets.UTF_8);
        Files.write(d3, deckLines, StandardCharsets.UTF_8);

        Path folderRoot = Files.createDirectories(tempDir.resolve("cube-folder"));
        FolderImageStorage folderStorage = new FolderImageStorage(folderRoot);
        Path zipRoot = Files.createDirectories(tempDir.resolve("cube-zip"));
        ZipImageStorage zipStorage = new ZipImageStorage(zipRoot);
        for (int s = 1; s <= 4; s++) {
            String set = "S0" + s;
            Path setDir = Files.createDirectories(folderRoot.resolve(set));
            for (int c = 1; c <= 9; c++) { // card #10 missing in every set -> 4 missing
                String name = "Cube Card " + set + " " + c;
                byte[] payload = (s == 1 && c == 1)
                        ? Arrays.copyOf(validJpg, Math.min(48, validJpg.length / 4)) // 1 truncated broken JPG
                        : validJpg;
                Files.write(setDir.resolve(name + ".full.jpg"), payload);
                zipStorage.write(new CardDownloadData(name, set, String.valueOf(c), false, 0), payload, ImageFormat.JPG);
            }
        }
        zipStorage.flush();

        AtomicInteger findCardCalls = new AtomicInteger();
        DeckImagesChecker checker = new DeckImagesChecker(new DeckImagesChecker.CardInfoResolver() {
            @Override
            public CardInfo findCard(String setCode, String cardNumber, String cardName) {
                findCardCalls.incrementAndGet();
                return db.get(setCode + "|" + cardNumber);
            }

            @Override
            public CardInfo findMeldResult(String meldCardName, String preferredSetCode) {
                return null;
            }
        });

        AtomicInteger progressEvents = new AtomicInteger();
        DeckImageCheckReport folderReport = checker.checkDecks(
                Arrays.asList(d1, d2, d3), Collections.emptyMap(), folderStorage, () -> false,
                (pct, text) -> {
                    Assert.assertTrue(pct >= 0 && pct <= 100);
                    Assert.assertNotNull(text);
                    progressEvents.incrementAndGet();
                }
        );

        Assert.assertEquals("Raw card slots across 3 decks must deduplicate BEFORE DB lookup", 40, findCardCalls.get());
        Assert.assertTrue("Progress listener must receive updates", progressEvents.get() >= 3);
        Assert.assertEquals(40, folderReport.getTotalUniqueImages());
        Assert.assertEquals(35, folderReport.getOkCount());
        Assert.assertEquals(4, folderReport.getMissingCount());
        Assert.assertEquals(1, folderReport.getBrokenCount());

        DeckImageCheckReport zipReport = checker.checkDecks(
                Arrays.asList(d1, d2, d3), Collections.emptyMap(), zipStorage, () -> false, null
        );
        Assert.assertEquals(40, zipReport.getTotalUniqueImages());
        Assert.assertEquals(35, zipReport.getOkCount());
        Assert.assertEquals(4, zipReport.getMissingCount());
        Assert.assertEquals(1, zipReport.getBrokenCount());

        // Pre-cancelled check stops immediately without inspecting any cards
        AtomicBoolean cancelled = new AtomicBoolean(true);
        DeckImageCheckReport cancelledReport = checker.checkDecks(
                Arrays.asList(d1, d2, d3), Collections.emptyMap(), folderStorage, cancelled::get, null
        );
        Assert.assertEquals(0, cancelledReport.getTotalUniqueImages());
    }

    private static DeckImageCheckEntry findEntryByDeck(DeckImageCheckReport report, String deckName) {
        for (DeckImageCheckEntry e : report.getEntries()) {
            if (e.getDeckNames().contains(deckName)) {
                return e;
            }
        }
        return null;
    }

    private static DeckImageCheckEntry findEntry(DeckImageCheckReport report, String cardName) {
        for (DeckImageCheckEntry e : report.getEntries()) {
            if (cardName.equals(e.getCardName())) {
                return e;
            }
        }
        return null;
    }

    private static DeckImagesChecker.CardInfoResolver createFakeResolver(Map<String, CardInfo> cardsBySetNum,
                                                                         Map<String, CardInfo> meldsByName) {
        return new DeckImagesChecker.CardInfoResolver() {
            @Override
            public CardInfo findCard(String setCode, String cardNumber, String cardName) {
                CardInfo byKey = cardsBySetNum.get(setCode + "|" + cardNumber);
                if (byKey != null) {
                    return byKey;
                }
                for (CardInfo candidate : cardsBySetNum.values()) {
                    if (cardName != null && cardName.equalsIgnoreCase(candidate.getName())) {
                        return candidate;
                    }
                }
                return null;
            }

            @Override
            public CardInfo findMeldResult(String meldCardName, String preferredSetCode) {
                return meldsByName.get(meldCardName);
            }
        };
    }

    private static byte[] createValidJpgBytes(Color color) throws IOException {
        BufferedImage img = new BufferedImage(32, 32, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = img.createGraphics();
        try {
            g.setColor(color);
            g.fillRect(0, 0, 32, 32);
        } finally {
            g.dispose();
        }
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        Assert.assertTrue(ImageIO.write(img, "jpg", baos));
        return baos.toByteArray();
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

    private static final class TestSimpleCard extends CardImpl {
        TestSimpleCard(String name, String setCode, String cardNumber) {
            super(UUID.randomUUID(),
                    new CardSetInfo(name, setCode, cardNumber, Rarity.COMMON, new CardGraphicInfo(null, false)),
                    new CardType[]{CardType.INSTANT}, "{R}");
        }

        private TestSimpleCard(TestSimpleCard card) {
            super(card);
        }

        @Override
        public Card copy() {
            return new TestSimpleCard(this);
        }
    }

    private static final class TestModalCard extends ModalDoubleFacedCard {
        TestModalCard(String frontName, String backName, String setCode, String cardNumber) {
            super(UUID.randomUUID(),
                    new CardSetInfo(frontName, setCode, cardNumber, Rarity.MYTHIC, new CardGraphicInfo(null, false)),
                    new CardType[]{CardType.SORCERY}, new SubType[]{}, "{4}{W}{W}{W}",
                    backName,
                    new CardType[]{CardType.LAND}, new SubType[]{}, "");
        }

        private TestModalCard(TestModalCard card) {
            super(card);
        }

        @Override
        public TestModalCard copy() {
            return new TestModalCard(this);
        }
    }

    private static final class TestMeldCard extends MeldCard {
        TestMeldCard(String name, String setCode, String cardNumber) {
            super(UUID.randomUUID(),
                    new CardSetInfo(name, setCode, cardNumber, Rarity.MYTHIC, new CardGraphicInfo(null, false)),
                    new CardType[]{CardType.CREATURE}, "");
        }

        private TestMeldCard(TestMeldCard card) {
            super(card);
        }

        @Override
        public TestMeldCard copy() {
            return new TestMeldCard(this);
        }
    }

    private static final class TestMeldFrontCard extends CardImpl {
        TestMeldFrontCard(String name, String setCode, String cardNumber, MeldCard meldsTo) {
            super(UUID.randomUUID(),
                    new CardSetInfo(name, setCode, cardNumber, Rarity.MYTHIC, new CardGraphicInfo(null, false)),
                    new CardType[]{CardType.CREATURE}, "{2}{W}{W}");
            this.meldsToCard = meldsTo;
        }

        private TestMeldFrontCard(TestMeldFrontCard card) {
            super(card);
        }

        @Override
        public Card copy() {
            return new TestMeldFrontCard(this);
        }
    }
}
