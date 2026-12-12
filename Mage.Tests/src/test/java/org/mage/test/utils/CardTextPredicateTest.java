package org.mage.test.utils;

import mage.cards.Card;
import mage.cards.repository.CardRepository;
import mage.cards.repository.CardScanner;
import mage.filter.predicate.card.CardTextPredicate;
import org.junit.Assert;
import org.junit.Before;
import org.junit.Test;

/**
 * Tests CardTextPredicate search across names, rules, and types for MockCard (constructed deck editor)
 * and real Card instances (limited deck editor).
 *
 * @author JayDi85
 */
public class CardTextPredicateTest {

    @Before
    public void setUp() {
        CardScanner.scan();
    }

    @Test
    public void test_MockCard_TransformingDoubleFacedCard_SearchBackFace() {
        Card delver = CardRepository.instance.findCard("Delver of Secrets").createMockCard();

        Assert.assertTrue("match front name", new CardTextPredicate("Delver", true, false, false, false).apply(delver, null));
        Assert.assertTrue("match back face name", new CardTextPredicate("Insectile Aberration", true, false, false, false).apply(delver, null));
        Assert.assertTrue("match back face rules (flying)", new CardTextPredicate("flying", false, false, true, false).apply(delver, null));
        Assert.assertTrue("match back face subtype (Insect)", new CardTextPredicate("Insect", false, true, false, false).apply(delver, null));
        Assert.assertFalse("negative rules check", new CardTextPredicate("trample", false, false, true, false).apply(delver, null));
        Assert.assertFalse("negative subtype check", new CardTextPredicate("Goblin", false, true, false, false).apply(delver, null));
    }

    @Test
    public void test_MockCard_ModalDoubleFacedCard_SearchBackFace() {
        Card halvar = CardRepository.instance.findCard("Halvar, God of Battle").createMockCard();

        Assert.assertTrue("match front name", new CardTextPredicate("Halvar", true, false, false, false).apply(halvar, null));
        Assert.assertTrue("match back face name", new CardTextPredicate("Sword of the Realms", true, false, false, false).apply(halvar, null));
        Assert.assertTrue("match back face rules (vigilance)", new CardTextPredicate("vigilance", false, false, true, false).apply(halvar, null));
        Assert.assertTrue("match back face subtype (Equipment)", new CardTextPredicate("Equipment", false, true, false, false).apply(halvar, null));
        Assert.assertFalse("negative rules check", new CardTextPredicate("deathtouch", false, false, true, false).apply(halvar, null));
    }

    @Test
    public void test_MockCard_MeldCard_SearchBackFace() {
        Card grafRats = CardRepository.instance.findCard("Graf Rats").createMockCard();

        Assert.assertTrue("match front name", new CardTextPredicate("Graf Rats", true, false, false, false).apply(grafRats, null));
        Assert.assertTrue("match melded back face name", new CardTextPredicate("Chittering Host", true, false, false, false).apply(grafRats, null));
        Assert.assertTrue("match melded back face rules (haste)", new CardTextPredicate("haste", false, false, true, false).apply(grafRats, null));
        Assert.assertTrue("match melded back face subtype (Eldrazi)", new CardTextPredicate("Eldrazi", false, true, false, false).apply(grafRats, null));
        Assert.assertFalse("negative rules check", new CardTextPredicate("flying", false, false, true, false).apply(grafRats, null));
    }

    @Test
    public void test_MockCard_FlipSplitAdventureCards_Search() {
        Card flipCard = CardRepository.instance.findCard("Rune-Tail, Kitsune Ascendant").createMockCard();
        Assert.assertTrue("match flip alternate name", new CardTextPredicate("Rune-Tail's Essence", true, false, false, false).apply(flipCard, null));

        Card splitCard = CardRepository.instance.findCard("Fire // Ice").createMockCard();
        Assert.assertTrue("match split name", new CardTextPredicate("Ice", true, false, false, false).apply(splitCard, null));
        Assert.assertTrue("match split right half rules", new CardTextPredicate("Tap target permanent", false, false, true, false).apply(splitCard, null));

        Card roomCard = CardRepository.instance.findCard("Bottomless Pool // Locker Room").createMockCard();
        Assert.assertTrue("match room subtype", new CardTextPredicate("Room", false, true, false, false).apply(roomCard, null));

        Card adventureCard = CardRepository.instance.findCard("Bonecrusher Giant").createMockCard();
        Assert.assertTrue("match adventure spell name", new CardTextPredicate("Stomp", true, false, false, false).apply(adventureCard, null));
        Assert.assertTrue("match adventure spell rules", new CardTextPredicate("Damage can't be prevented", false, false, true, false).apply(adventureCard, null));
    }

    @Test
    public void test_RealCard_LimitedMode_DoubleFacedAndMeld_SearchBackFace() {
        Card delver = CardRepository.instance.findCard("Delver of Secrets").createCard();
        Assert.assertTrue("limited TDFC back face name", new CardTextPredicate("Insectile Aberration", true, false, false, false).apply(delver, null));
        Assert.assertTrue("limited TDFC back face rules", new CardTextPredicate("flying", false, false, true, false).apply(delver, null));
        Assert.assertTrue("limited TDFC back face subtype", new CardTextPredicate("Insect", false, true, false, false).apply(delver, null));

        Card halvar = CardRepository.instance.findCard("Halvar, God of Battle").createCard();
        Assert.assertTrue("limited MDFC back face name", new CardTextPredicate("Sword of the Realms", true, false, false, false).apply(halvar, null));
        Assert.assertTrue("limited MDFC back face rules", new CardTextPredicate("vigilance", false, false, true, false).apply(halvar, null));
        Assert.assertTrue("limited MDFC back face subtype", new CardTextPredicate("Equipment", false, true, false, false).apply(halvar, null));

        Card grafRats = CardRepository.instance.findCard("Graf Rats").createCard();
        Assert.assertTrue("limited meld back face name", new CardTextPredicate("Chittering Host", true, false, false, false).apply(grafRats, null));
        Assert.assertTrue("limited meld back face rules", new CardTextPredicate("haste", false, false, true, false).apply(grafRats, null));
        Assert.assertTrue("limited meld back face subtype", new CardTextPredicate("Eldrazi", false, true, false, false).apply(grafRats, null));

        Card adventureCard = CardRepository.instance.findCard("Bonecrusher Giant").createCard();
        Assert.assertTrue("limited adventure subtype", new CardTextPredicate("Adventure", false, true, false, false).apply(adventureCard, null));
    }
}
