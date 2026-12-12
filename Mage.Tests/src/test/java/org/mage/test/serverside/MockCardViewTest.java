package org.mage.test.serverside;

import mage.cards.Card;
import mage.cards.mock.MockCard;
import mage.cards.mock.MockSplitCard;
import mage.cards.repository.CardInfo;
import mage.cards.repository.CardRepository;
import mage.cards.repository.CardScanner;
import mage.view.CardView;
import org.junit.Assert;
import org.junit.Before;
import org.junit.Test;

/**
 * Tests MockCard and CardView back-face preview behavior in deck editor and card viewer.
 *
 * @author JayDi85
 */
public class MockCardViewTest {

    @Before
    public void setUp() {
        CardScanner.scan();
    }

    @Test
    public void test_TransformingDoubleFacedCard_BackFacePreview() {
        CardInfo cardInfo = CardRepository.instance.findCard("Delver of Secrets");
        Assert.assertNotNull(cardInfo);

        Card mockCard = cardInfo.createMockCard();
        Assert.assertTrue("expected MockCard", mockCard instanceof MockCard);
        Assert.assertTrue("mock card must allow side toggle", mockCard.isTransformable());
        Assert.assertTrue("second side must also be a MockCard", mockCard.getSecondCardFace() instanceof MockCard);

        CardView view = new CardView(mockCard);
        Assert.assertTrue("DFC card view in deck editor must allow switching sides (#15649)", view.canTransform());
        Assert.assertNotNull("DFC card view must have back face", view.getSecondCardFace());
        Assert.assertEquals("Insectile Aberration", view.getSecondCardFace().getName());
        Assert.assertEquals("Insectile Aberration", view.getAlternateName());
        Assert.assertEquals("Delver of Secrets // Insectile Aberration", view.getDisplayFullName());
        Assert.assertEquals(view.getCardNumber(), view.getSecondCardFace().getCardNumber());
        Assert.assertFalse("back face itself must not recurse", view.getSecondCardFace().canTransform());
    }

    @Test
    public void test_ModalDoubleFacedCard_PermanentAndSpell_BackFacePreview() {
        // permanent // permanent MDFC
        CardInfo permMdfcInfo = CardRepository.instance.findCard("Esika, God of the Tree");
        Assert.assertNotNull(permMdfcInfo);
        CardView permView = new CardView(permMdfcInfo.createMockCard());
        Assert.assertTrue("permanent//permanent MDFC must allow switching sides (#15649)", permView.canTransform());
        Assert.assertNotNull(permView.getSecondCardFace());
        Assert.assertEquals("The Prismatic Bridge", permView.getSecondCardFace().getName());
        Assert.assertEquals("The Prismatic Bridge", permView.getAlternateName());
        Assert.assertEquals("Esika, God of the Tree // The Prismatic Bridge", permView.getDisplayFullName());

        // spell // land MDFC
        CardInfo spellMdfcInfo = CardRepository.instance.findCard("Malakir Rebirth");
        Assert.assertNotNull(spellMdfcInfo);
        CardView spellView = new CardView(spellMdfcInfo.createMockCard());
        Assert.assertTrue("spell//land MDFC must allow switching sides (#15649)", spellView.canTransform());
        Assert.assertNotNull(spellView.getSecondCardFace());
        Assert.assertEquals("Malakir Mire", spellView.getSecondCardFace().getName());
        Assert.assertEquals("Malakir Mire", spellView.getAlternateName());
        Assert.assertEquals("Malakir Rebirth // Malakir Mire", spellView.getDisplayFullName());
    }

    @Test
    public void test_MeldCard_BackFacePreview() {
        CardInfo argothInfo = CardRepository.instance.findCard("BRO", "256");
        Assert.assertNotNull(argothInfo);
        CardView argothView = new CardView(argothInfo.createMockCard());
        Assert.assertTrue("Argoth must allow melded back-face preview in deck editor", argothView.canTransform());
        Assert.assertNotNull(argothView.getSecondCardFace());
        Assert.assertEquals("Titania, Gaea Incarnate", argothView.getSecondCardFace().getName());
        Assert.assertEquals("256b", argothView.getSecondCardFace().getCardNumber());
        Assert.assertEquals("Titania, Gaea Incarnate", argothView.getAlternateName());
        Assert.assertEquals("Argoth, Sanctum of Nature", argothView.getDisplayFullName());

        // multi-printing (usesVariousArt) meld half must link to matching variant back-face number
        CardInfo fangInfo = CardRepository.instance.findCard("FIN", "99");
        Assert.assertNotNull(fangInfo);
        CardView fangView = new CardView(fangInfo.createMockCard());
        Assert.assertTrue("Fang must allow melded back-face preview in deck editor", fangView.canTransform());
        Assert.assertNotNull(fangView.getSecondCardFace());
        Assert.assertEquals("Ragnarok, Divine Deliverance", fangView.getSecondCardFace().getName());
        Assert.assertEquals("99b", fangView.getSecondCardFace().getCardNumber());
        Assert.assertEquals("Ragnarok, Divine Deliverance", fangView.getAlternateName());
    }

    @Test
    public void test_NormalFlipSplitAdventureCards_MockCardView() {
        CardView normalView = new CardView(CardRepository.instance.findCard("Grizzly Bears").createMockCard());
        Assert.assertFalse(normalView.canTransform());
        Assert.assertNull(normalView.getSecondCardFace());
        Assert.assertNull(normalView.getAlternateName());

        CardView flipView = new CardView(CardRepository.instance.findCard("Rune-Tail, Kitsune Ascendant").createMockCard());
        Assert.assertTrue(flipView.isFlipCard());
        Assert.assertFalse(flipView.canTransform());
        Assert.assertEquals("Rune-Tail's Essence", flipView.getAlternateName());

        Card splitMock = CardRepository.instance.findCard("Fire // Ice").createMockCard();
        Assert.assertTrue("expected MockSplitCard", splitMock instanceof MockSplitCard);
        CardView splitView = new CardView(splitMock);
        Assert.assertTrue(splitView.isSplitCard());
        Assert.assertFalse(splitView.canTransform());
        Assert.assertNull(splitView.getSecondCardFace());

        Card roomMock = CardRepository.instance.findCard("Bottomless Pool // Locker Room").createMockCard();
        Assert.assertTrue("expected MockSplitCard for Room", roomMock instanceof MockSplitCard);
        CardView roomView = new CardView(roomMock);
        Assert.assertTrue(roomView.isSplitCard());
        Assert.assertFalse(roomView.canTransform());
        Assert.assertNull(roomView.getSecondCardFace());

        CardView adventureView = new CardView(CardRepository.instance.findCard("Bonecrusher Giant").createMockCard());
        Assert.assertFalse(adventureView.canTransform());
        Assert.assertNull(adventureView.getSecondCardFace());
        Assert.assertEquals("Bonecrusher Giant // Stomp", adventureView.getDisplayFullName());
    }
}
