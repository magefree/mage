package org.mage.test.decks.importer;

import mage.cards.decks.DeckCardInfo;
import mage.cards.decks.DeckCardLists;
import mage.cards.decks.importer.TxtDeckImporter;
import mage.cards.repository.CardInfo;
import mage.cards.repository.CardRepository;
import mage.cards.repository.CardScanner;
import org.junit.Assert;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;

/**
 * @author JayDi85
 */
public class TxtDeckImporterTest {

    @Rule
    public TemporaryFolder tempFolder = new TemporaryFolder();

    @Before
    public void setUp() {
        CardScanner.scan();
    }

    @Test
    public void testImportWithBlankLineAboveSideboard() {
        TxtDeckImporter importer = new TxtDeckImporter(false);

        CardInfo card;
        DeckCardLists deck = new DeckCardLists();

        String[] cards = {"Plains", "Forest", "Island"};
        String[] sideboard = {"Swamp", "Mountain"};

        for (String c : cards) {
            card = CardRepository.instance.findPreferredCoreExpansionCard(c);
            Assert.assertNotNull(String.format("Card %s was null", c), card);
            deck.getCards().add(new DeckCardInfo(card.getName(), card.getCardNumber(), card.getSetCode()));
        }

        for (String s : sideboard) {
            card = CardRepository.instance.findPreferredCoreExpansionCard(s);
            Assert.assertNotNull(String.format("Card %s was null", s), card);
            deck.getSideboard().add(new DeckCardInfo(card.getName(), card.getCardNumber(), card.getSetCode()));
        }

        Assert.assertEquals("Deck does not contain 3 cards, found " + deck.getCards().size(), 3, deck.getCards().size());
        Assert.assertEquals("Sideboard does not contain 2 cards, found " + deck.getSideboard().size(), 2, deck.getSideboard().size());

        DeckCardLists imported = importer.importDeck("JustLands.txt", false);

        Assert.assertEquals("Imported deck does not contain 3 cards, found " + imported.getCards().size(), 3, imported.getCards().size());
        Assert.assertEquals("Imported sideboard does not contain 2 cards, found " + imported.getSideboard().size(), 2, imported.getSideboard().size());
    }

    @Test
    public void test_LeadingAndTrailingSetCodes() throws Exception {
        String deckText = ""
                + "1 [NCC] Aerial Extortionist\n"
                + "1 [NCC] Alela, Artful Provocateur\n"
                + "1 [SNC] An Offer You Can't Refuse\n"
                + "1 Aerial Extortionist [NCC]\n"
                + "1 Alela, Artful Provocateur (NCC)\n"
                + "1 (ncc) Arcane Signet\n"
                + "SB: 1 [NCC] Solemn Simulacrum\n"
                + "SB: 1 Burnished Hart [THS]\n";
        File deckFile = tempFolder.newFile("set_codes.txt");
        Files.write(deckFile.toPath(), deckText.getBytes(StandardCharsets.UTF_8));

        StringBuilder errors = new StringBuilder();
        TxtDeckImporter importer = new TxtDeckImporter(true);
        DeckCardLists imported = importer.importDeck(deckFile.getAbsolutePath(), errors, false);

        Assert.assertEquals("", errors.toString());
        Assert.assertEquals(6, imported.getCards().size());
        Assert.assertEquals(2, imported.getSideboard().size());

        Assert.assertEquals("Aerial Extortionist", imported.getCards().get(0).getCardName());
        Assert.assertEquals("NCC", imported.getCards().get(0).getSetCode());
        Assert.assertEquals("Alela, Artful Provocateur", imported.getCards().get(1).getCardName());
        Assert.assertEquals("NCC", imported.getCards().get(1).getSetCode());
        Assert.assertEquals("An Offer You Can't Refuse", imported.getCards().get(2).getCardName());
        Assert.assertEquals("SNC", imported.getCards().get(2).getSetCode());
        Assert.assertEquals("Aerial Extortionist", imported.getCards().get(3).getCardName());
        Assert.assertEquals("NCC", imported.getCards().get(3).getSetCode());
        Assert.assertEquals("Alela, Artful Provocateur", imported.getCards().get(4).getCardName());
        Assert.assertEquals("NCC", imported.getCards().get(4).getSetCode());
        Assert.assertEquals("Arcane Signet", imported.getCards().get(5).getCardName());
        Assert.assertEquals("NCC", imported.getCards().get(5).getSetCode());

        Assert.assertEquals("Solemn Simulacrum", imported.getSideboard().get(0).getCardName());
        Assert.assertEquals("NCC", imported.getSideboard().get(0).getSetCode());
        Assert.assertEquals("Burnished Hart", imported.getSideboard().get(1).getCardName());
        Assert.assertEquals("THS", imported.getSideboard().get(1).getSetCode());
    }

    @Test
    public void test_WrongSetCodeFallsBackToAvailablePrinting() throws Exception {
        // External sites sometimes attach a precon set code to a card not in that set in XMage
        String deckText = ""
                + "1 [NCC] An Offer You Can't Refuse\n"
                + "1 An Offer You Can't Refuse (PLST)\n";
        File deckFile = tempFolder.newFile("wrong_set.txt");
        Files.write(deckFile.toPath(), deckText.getBytes(StandardCharsets.UTF_8));

        StringBuilder errors = new StringBuilder();
        TxtDeckImporter importer = new TxtDeckImporter(false);
        DeckCardLists imported = importer.importDeck(deckFile.getAbsolutePath(), errors, false);

        Assert.assertEquals("", errors.toString());
        Assert.assertEquals(2, imported.getCards().size());
        Assert.assertEquals("An Offer You Can't Refuse", imported.getCards().get(0).getCardName());
        Assert.assertEquals("An Offer You Can't Refuse", imported.getCards().get(1).getCardName());
    }

    @Test
    public void test_MtggoldfishTagsAndFoilMarkers() throws Exception {
        String deckText = ""
                + "1 Adventurer's Inn [FIN] (F)\n"
                + "1 Angel of Destiny <planeswalker stamp> [ZNR] (F)\n"
                + "1 Angel of Vitality <beginner box> [FDN] (F)\n"
                + "1 Arcane Denial [MB1]\n"
                + "1 Arcane Signet <01a0ab04-25a9-797f-9b7a-4c2ae8dfb536> [FRC]\n"
                + "1 Archangel of Thune [IMA]\n"
                + "1 Avacyn, Angel of Hope [AVR]\n"
                + "1 Avengers Hangar <019ea7c9-5e5c-7f2e-8697-154442124907> [MSH]\n"
                + "1 Angel of Vitality [PLIST]\n";
        File deckFile = tempFolder.newFile("mtggoldfish.txt");
        Files.write(deckFile.toPath(), deckText.getBytes(StandardCharsets.UTF_8));

        StringBuilder errors = new StringBuilder();
        TxtDeckImporter importer = new TxtDeckImporter(false);
        DeckCardLists imported = importer.importDeck(deckFile.getAbsolutePath(), errors, false);

        Assert.assertEquals("", errors.toString());
        Assert.assertEquals(9, imported.getCards().size());

        Assert.assertEquals("Adventurer's Inn", imported.getCards().get(0).getCardName());
        Assert.assertEquals("FIN", imported.getCards().get(0).getSetCode());
        Assert.assertEquals("Angel of Destiny", imported.getCards().get(1).getCardName());
        Assert.assertEquals("ZNR", imported.getCards().get(1).getSetCode());
        Assert.assertEquals("Angel of Vitality", imported.getCards().get(2).getCardName());
        Assert.assertEquals("FDN", imported.getCards().get(2).getSetCode());
        Assert.assertEquals("Arcane Denial", imported.getCards().get(3).getCardName());
        Assert.assertEquals("Arcane Signet", imported.getCards().get(4).getCardName());
        Assert.assertEquals("FRC", imported.getCards().get(4).getSetCode());
        Assert.assertEquals("Archangel of Thune", imported.getCards().get(5).getCardName());
        Assert.assertEquals("IMA", imported.getCards().get(5).getSetCode());
        Assert.assertEquals("Avacyn, Angel of Hope", imported.getCards().get(6).getCardName());
        Assert.assertEquals("AVR", imported.getCards().get(6).getSetCode());
        Assert.assertEquals("Avengers Hangar", imported.getCards().get(7).getCardName());
        Assert.assertEquals("MSH", imported.getCards().get(7).getSetCode());
        Assert.assertEquals("Angel of Vitality", imported.getCards().get(8).getCardName());
    }
}
