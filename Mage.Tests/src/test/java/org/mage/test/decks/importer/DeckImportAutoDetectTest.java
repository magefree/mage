package org.mage.test.decks.importer;

import mage.cards.decks.Deck;
import mage.cards.decks.DeckCardInfo;
import mage.cards.decks.DeckCardLists;
import mage.cards.decks.DeckFormats;
import mage.cards.decks.importer.DeckImporter;
import mage.cards.repository.CardScanner;
import mage.util.DeckUtil;
import org.junit.Assert;
import org.junit.Before;
import org.junit.Test;

import java.io.ByteArrayOutputStream;
import java.io.File;

/**
 * @author JayDi85
 */
public class DeckImportAutoDetectTest {

    @Before
    public void setUp() {
        CardScanner.scan();
    }

    @Test
    public void test_AutoDetect_XmageDckSingleAndSideboard() {
        String deckText = ""
                + "1 [ELD:331] Arcane Signet\n"
                + "SB: 1 [THS:213] Burnished Hart\n"
                + "SB: 1 [MRD:245] Solemn Simulacrum\n"
                + "SB: 1 [ORI:240] Sword of the Animist\n";

        Assert.assertEquals(".dck", DeckImporter.detectDeckFileExt(deckText));

        DeckCardLists imported = importViaAutoDetect(deckText);
        Assert.assertEquals(1, imported.getCards().size());
        Assert.assertEquals(3, imported.getSideboard().size());

        Assert.assertEquals("Arcane Signet", imported.getCards().get(0).getCardName());
        Assert.assertEquals("ELD", imported.getCards().get(0).getSetCode());
        Assert.assertEquals("331", imported.getCards().get(0).getCardNumber());

        Assert.assertEquals("Burnished Hart", imported.getSideboard().get(0).getCardName());
        Assert.assertEquals("THS", imported.getSideboard().get(0).getSetCode());
        Assert.assertEquals("213", imported.getSideboard().get(0).getCardNumber());
        Assert.assertEquals("Solemn Simulacrum", imported.getSideboard().get(1).getCardName());
        Assert.assertEquals("MRD", imported.getSideboard().get(1).getSetCode());
        Assert.assertEquals("245", imported.getSideboard().get(1).getCardNumber());
        Assert.assertEquals("Sword of the Animist", imported.getSideboard().get(2).getCardName());
        Assert.assertEquals("ORI", imported.getSideboard().get(2).getSetCode());
        Assert.assertEquals("240", imported.getSideboard().get(2).getCardNumber());
    }

    @Test
    public void test_AutoDetect_XmageExportRoundTripAndAppend() throws Exception {
        DeckCardLists source = new DeckCardLists();
        source.setName("Exported Deck");
        source.getCards().add(new DeckCardInfo("Arcane Signet", "331", "ELD"));
        source.getSideboard().add(new DeckCardInfo("Burnished Hart", "213", "THS"));

        ByteArrayOutputStream out = new ByteArrayOutputStream();
        DeckFormats.writeDeck(out, source, DeckFormats.XMAGE);
        String exportedText = out.toString();

        Assert.assertEquals(".dck", DeckImporter.detectDeckFileExt(exportedText));

        DeckCardLists imported = importViaAutoDetect(exportedText);
        Assert.assertEquals("Exported Deck", imported.getName());
        Assert.assertEquals(1, imported.getCards().size());
        Assert.assertEquals(1, imported.getSideboard().size());
        Assert.assertEquals("ELD", imported.getCards().get(0).getSetCode());
        Assert.assertEquals("331", imported.getCards().get(0).getCardNumber());
        Assert.assertEquals("THS", imported.getSideboard().get(0).getSetCode());
        Assert.assertEquals("213", imported.getSideboard().get(0).getCardNumber());

        // Append exported snippet to an existing deck
        Deck baseDeck = Deck.load(importViaAutoDetect("1 [NCC:11] Aerial Extortionist\n"), true, true);
        Deck appended = Deck.append(Deck.load(imported, true, true), baseDeck);
        Assert.assertEquals(1 + 1, appended.getCards().size());
        Assert.assertEquals(1, appended.getSideboard().size());
    }

    @Test
    public void test_AutoDetect_MtgaAndMoxfield() {
        String mtgaDeck = ""
                + "// comment header\n"
                + "Deck\n"
                + "1 Aerial Extortionist (NCC) 11\n"
                + "1 Alela, Artful Provocateur (NCC) 325 *F*\n"
                + "Commander\n"
                + "1 Arcane Signet (ELD) 331\n";

        Assert.assertEquals(".mtga", DeckImporter.detectDeckFileExt(mtgaDeck));

        DeckCardLists imported = importViaAutoDetect(mtgaDeck);
        Assert.assertEquals(2, imported.getCards().size());
        Assert.assertEquals(1, imported.getSideboard().size());
        Assert.assertEquals("NCC", imported.getCards().get(0).getSetCode());
        Assert.assertEquals("11", imported.getCards().get(0).getCardNumber());
        Assert.assertEquals("NCC", imported.getCards().get(1).getSetCode());
        Assert.assertEquals("325", imported.getCards().get(1).getCardNumber());
        Assert.assertEquals("ELD", imported.getSideboard().get(0).getSetCode());
        Assert.assertEquals("331", imported.getSideboard().get(0).getCardNumber());

        // Moxfield list starting directly with a foil card line
        String foilFirst = "1 Alela, Artful Provocateur (NCC) 325 *F*\n1 Aerial Extortionist (NCC) 11\n";
        Assert.assertEquals(".mtga", DeckImporter.detectDeckFileExt(foilFirst));
        DeckCardLists foilImported = importViaAutoDetect(foilFirst);
        Assert.assertEquals(2, foilImported.getCards().size());

        // MTGA list where only a later line has (SET) NUM
        String laterSetLine = "1 Arcane Signet\n1 Aerial Extortionist (NCC) 11\n";
        Assert.assertEquals(".mtga", DeckImporter.detectDeckFileExt(laterSetLine));
        DeckCardLists laterImported = importViaAutoDetect(laterSetLine);
        Assert.assertEquals(2, laterImported.getCards().size());
        Assert.assertEquals("NCC", laterImported.getCards().get(1).getSetCode());
        Assert.assertEquals("11", laterImported.getCards().get(1).getCardNumber());
    }

    @Test
    public void test_AutoDetect_MtgoXmlDek() {
        String xmlLine = "<Cards CatID=\"99353\" Quantity=\"1\" Sideboard=\"false\" Name=\"Aerial Extortionist\" Annotation=\"0\"/>";
        Assert.assertEquals(".dek", DeckImporter.detectDeckFileExt(xmlLine));

        DeckCardLists imported = importViaAutoDetect(xmlLine);
        Assert.assertEquals(1, imported.getCards().size());
        Assert.assertEquals("Aerial Extortionist", imported.getCards().get(0).getCardName());
    }

    @Test
    public void test_AutoDetect_PlainTextAndSetTags() {
        String plain = "1 Arcane Signet\n";
        Assert.assertEquals(".txt", DeckImporter.detectDeckFileExt(plain));
        Assert.assertEquals(1, importViaAutoDetect(plain).getCards().size());

        String leadingSet = ""
                + "1 [NCC] Aerial Extortionist\n"
                + "1 [NCC] Alela, Artful Provocateur\n"
                + "1 [SNC] An Offer You Can't Refuse\n";
        Assert.assertEquals(".txt", DeckImporter.detectDeckFileExt(leadingSet));
        DeckCardLists leadingImported = importViaAutoDetect(leadingSet);
        Assert.assertEquals(3, leadingImported.getCards().size());
        Assert.assertEquals("NCC", leadingImported.getCards().get(0).getSetCode());
        Assert.assertEquals("NCC", leadingImported.getCards().get(1).getSetCode());
        Assert.assertEquals("SNC", leadingImported.getCards().get(2).getSetCode());

        String trailingSet = ""
                + "1 Aerial Extortionist [NCC]\n"
                + "1 Alela, Artful Provocateur (NCC)\n";
        Assert.assertEquals(".txt", DeckImporter.detectDeckFileExt(trailingSet));
        DeckCardLists trailingImported = importViaAutoDetect(trailingSet);
        Assert.assertEquals(2, trailingImported.getCards().size());
        Assert.assertEquals("NCC", trailingImported.getCards().get(0).getSetCode());
        Assert.assertEquals("NCC", trailingImported.getCards().get(1).getSetCode());
    }

    @Test
    public void test_AutoDetect_CommentsAndCardNamesDoNotFalseTrigger() {
        String commentedDck = "// 1 [ELD:331] Arcane Signet\n1 Arcane Signet\n";
        Assert.assertEquals(".txt", DeckImporter.detectDeckFileExt(commentedDck));

        String commentedDek = "// <Cards CatID=\"99353\" Quantity=\"1\" Sideboard=\"false\" Name=\"Aerial Extortionist\"/>\n1 Arcane Signet\n";
        Assert.assertEquals(".txt", DeckImporter.detectDeckFileExt(commentedDek));

        // Card name starting with "Commander" without count must stay .txt, not .mtga
        String commanderCard = "Commander's Sphere\n";
        Assert.assertEquals(".txt", DeckImporter.detectDeckFileExt(commanderCard));
    }

    @Test
    public void test_AutoDetect_MoxfieldMultipleArtVariants() {
        String moxfield = ""
                + "2 Emrakul, the Exigent Doom (FRA) 403 *F*\n"
                + "3 The Theorist, Jace Beleren (FRA) 363\n";
        Assert.assertEquals(".mtga", DeckImporter.detectDeckFileExt(moxfield));

        DeckCardLists imported = importViaAutoDetect(moxfield);
        Assert.assertEquals(2 + 3, imported.getCards().size());
        Assert.assertEquals("Emrakul, the Exigent Doom", imported.getCards().get(0).getCardName());
        Assert.assertEquals("FRA", imported.getCards().get(0).getSetCode());
        Assert.assertEquals("403", imported.getCards().get(0).getCardNumber());
        Assert.assertEquals("The Theorist, Jace Beleren", imported.getCards().get(2).getCardName());
        Assert.assertEquals("FRA", imported.getCards().get(2).getSetCode());
        Assert.assertEquals("363", imported.getCards().get(2).getCardNumber());
    }

    @Test
    public void test_AutoDetect_DeckstatsAndArenaSectionsPromoAndMultiFace() {
        // Deckstats "Copy for Deckstats" with //Section headers, missing promo set (PFRA), and A // B cards
        String deckstats = ""
                + "//Commander\n"
                + "1 Codie, Ravenous Codex (PFRA) 168p\n"
                + "\n"
                + "//Main\n"
                + "3 The Theorist, Jace Beleren (FRA) 443\n"
                + "1 Emeritus of Ideation // Ancestral Recall (SOS) 306\n"
                + "\n"
                + "//Sideboard\n"
                + "4 Emrakul, the Exigent Doom (FRA) 403\n"
                + "\n"
                + "//Maybeboard\n"
                + "1 Bloodline Recollector // Ancestral Craving (FRA) 427\n";
        Assert.assertEquals(".mtga", DeckImporter.detectDeckFileExt(deckstats));

        DeckCardLists dsImported = importViaAutoDetect(deckstats);
        Assert.assertEquals(3 + 1, dsImported.getCards().size());
        Assert.assertEquals(1 + 4 + 1, dsImported.getSideboard().size());

        Assert.assertEquals("The Theorist, Jace Beleren", dsImported.getCards().get(0).getCardName());
        Assert.assertEquals("FRA", dsImported.getCards().get(0).getSetCode());
        Assert.assertEquals("443", dsImported.getCards().get(0).getCardNumber());
        Assert.assertEquals("Emeritus of Ideation", dsImported.getCards().get(3).getCardName());
        Assert.assertEquals("SOS", dsImported.getCards().get(3).getSetCode());
        Assert.assertEquals("306", dsImported.getCards().get(3).getCardNumber());

        Assert.assertEquals("Codie, Ravenous Codex", dsImported.getSideboard().get(0).getCardName());
        Assert.assertEquals("Emrakul, the Exigent Doom", dsImported.getSideboard().get(1).getCardName());
        Assert.assertEquals("FRA", dsImported.getSideboard().get(1).getSetCode());
        Assert.assertEquals("403", dsImported.getSideboard().get(1).getCardNumber());
        Assert.assertEquals("Bloodline Recollector", dsImported.getSideboard().get(5).getCardName());
        Assert.assertEquals("FRA", dsImported.getSideboard().get(5).getSetCode());
        Assert.assertEquals("427", dsImported.getSideboard().get(5).getCardNumber());

        // Deckstats "Copy for Arena"
        String arena = ""
                + "Commander\n"
                + "1 Codie, Ravenous Codex (PFRA) 168p\n"
                + "\n"
                + "Deck\n"
                + "3 The Theorist, Jace Beleren (FRA) 443\n"
                + "1 Emeritus of Ideation // Ancestral Recall (SOS) 306\n"
                + "\n"
                + "Sideboard\n"
                + "4 Emrakul, the Exigent Doom (FRA) 403\n";
        Assert.assertEquals(".mtga", DeckImporter.detectDeckFileExt(arena));

        DeckCardLists arenaImported = importViaAutoDetect(arena);
        Assert.assertEquals(3 + 1, arenaImported.getCards().size());
        Assert.assertEquals(1 + 4, arenaImported.getSideboard().size());
        Assert.assertEquals("Emeritus of Ideation", arenaImported.getCards().get(3).getCardName());
        Assert.assertEquals("SOS", arenaImported.getCards().get(3).getSetCode());
        Assert.assertEquals("306", arenaImported.getCards().get(3).getCardNumber());
        Assert.assertEquals("Codie, Ravenous Codex", arenaImported.getSideboard().get(0).getCardName());

        // Negative case: genuinely unknown card name still reports an import error
        String missingCard = "1 Nonexistent Fake Card Name (FRA) 1\n";
        String ext = DeckImporter.detectDeckFileExt(missingCard);
        Assert.assertEquals(".mtga", ext);
        String tempPath = DeckUtil.writeTextToTempFile("cbimportdeck", ext, missingCard);
        Assert.assertNotNull(tempPath);
        try {
            StringBuilder errors = new StringBuilder();
            DeckCardLists missingResult = DeckImporter.importDeckFromFile(tempPath, errors, false);
            Assert.assertTrue(missingResult.getCards().isEmpty());
            Assert.assertTrue("Expected missing card error, got: " + errors,
                    errors.toString().contains("Could not find card"));
        } finally {
            new File(tempPath).delete();
        }
    }

    private static DeckCardLists importViaAutoDetect(String deckText) {
        String ext = DeckImporter.detectDeckFileExt(deckText);
        String tempPath = DeckUtil.writeTextToTempFile("cbimportdeck", ext, deckText);
        Assert.assertNotNull(tempPath);
        try {
            StringBuilder errors = new StringBuilder();
            DeckCardLists result = DeckImporter.importDeckFromFile(tempPath, errors, false);
            Assert.assertEquals("Unexpected import errors for " + ext, "", errors.toString());
            return result;
        } finally {
            new File(tempPath).delete();
        }
    }
}
