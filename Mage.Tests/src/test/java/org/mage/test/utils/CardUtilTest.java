package org.mage.test.utils;

import mage.MageObject;
import mage.cards.DoubleFacedCard;
import mage.constants.PhaseStep;
import mage.constants.Zone;
import mage.game.permanent.Permanent;
import mage.util.CardUtil;

import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.IntStream;

import org.junit.Assert;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestPlayerBase;

public class CardUtilTest extends CardTestPlayerBase {
    // Whenever you cast or copy an instant or sorcery spell, reveal the top card of your library.
    // If it’s a nonland card, you may cast it by paying {1} rather than paying its mana cost.
    // If it’s a land card, put it onto the battlefield.
    private static final String jadzi = "Jadzi, Oracle of Arcavios";
    // Whenever you discard a nonland card, you may cast it from your graveyard.
    private static final String oskar = "Oskar, Rubbish Reclaimer";
    // MDFC where the back side is a land "Akoum Teeth"
    private static final String akoumWarrior = "Akoum Warrior"; // {5}{R}
    // Discard your hand, then draw a card for each card you’ve discarded this turn.
    private static final String changeOfFortune = "Change of Fortune"; // {3}{R}
    // MDFC where both sides should be playable
    private static final String birgi = "Birgi, God of Storytelling"; // {2}{R}, frontside of Harnfel
    private static final String harnfel = "Harnfel, Horn of Bounty"; // {4}{R}, backside of Birgi
    private static final String tamiyo = "Tamiyo, Inquisitive Student"; // {U}, TDFC
    /**
     * Test that it will for trigger for discarding a MDFC but will only let you cast the nonland side.
     */
    @Test
    public void cantPlayLandSideOfMDFC() {
        addCard(Zone.HAND, playerA, changeOfFortune);
        addCard(Zone.HAND, playerA, akoumWarrior);

        addCard(Zone.BATTLEFIELD, playerA, oskar);
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 10);

        skipInitShuffling();
        setStrictChooseMode(true);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, changeOfFortune);
        setChoice(playerA, "Yes");

        setStopAt(1, PhaseStep.DECLARE_ATTACKERS);
        execute();
        assertPermanentCount(playerA, akoumWarrior, 1);
    }

    /**
     * Test that when both sides of a MDFC card match, we can choose either side.
     */
    @Test
    public void testFrontSideOfMDFC() {
        addCard(Zone.HAND, playerA, changeOfFortune);
        addCard(Zone.HAND, playerA, birgi, 2);

        addCard(Zone.BATTLEFIELD, playerA, oskar);
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 12);

        skipInitShuffling();
        setStrictChooseMode(true);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, changeOfFortune);
        setChoice(playerA, "Whenever you discard");
        setChoice(playerA, "Yes");
        setChoice(playerA, "Cast " + birgi);
        setChoice(playerA, "Yes");
        setChoice(playerA, "Cast " + harnfel);

        setStopAt(1, PhaseStep.DECLARE_ATTACKERS);
        execute();
        assertPermanentCount(playerA, birgi, 1);
        assertPermanentCount(playerA, harnfel, 1);
    }

    /**
     * Test that with Jadzi, you are able to play the nonland side of a MDFC, and that the alternative cost works properly.
     */
    @Test
    public void testJadziPlayingLandAndCast() {
        addCard(Zone.BATTLEFIELD, playerA, jadzi);
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 1 + 1 + 1);
        addCard(Zone.HAND, playerA, "Lightning Bolt", 2);
        addCard(Zone.LIBRARY, playerA, "Cragcrown Pathway");
        addCard(Zone.LIBRARY, playerA, akoumWarrior);

        skipInitShuffling();
        setStrictChooseMode(true);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Lightning Bolt", playerB);
        setChoice(playerA, "Yes");
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Lightning Bolt", playerB);

        setStopAt(1, PhaseStep.DECLARE_ATTACKERS);
        execute();
        assertPermanentCount(playerA, akoumWarrior, 1);
        assertPermanentCount(playerA, "Cragcrown Pathway", 1);
    }

    @Test
    public void test_Substring() {
        String str = "12345";
        String ending = "...";

        Assert.assertEquals("", CardUtil.substring(str, 0));
        Assert.assertEquals("1", CardUtil.substring(str, 1));
        Assert.assertEquals("12", CardUtil.substring(str, 2));
        Assert.assertEquals("123", CardUtil.substring(str, 3));
        Assert.assertEquals("1234", CardUtil.substring(str, 4));
        Assert.assertEquals("12345", CardUtil.substring(str, 5));
        Assert.assertEquals("12345", CardUtil.substring(str, 6));
        Assert.assertEquals("12345", CardUtil.substring(str, 7));
        Assert.assertEquals("12345", CardUtil.substring(str, 8));
        Assert.assertEquals("12345", CardUtil.substring(str, 9));

        Assert.assertEquals("", CardUtil.substring(str, 0, ending));
        Assert.assertEquals(".", CardUtil.substring(str, 1, ending));
        Assert.assertEquals("..", CardUtil.substring(str, 2, ending));
        Assert.assertEquals("...", CardUtil.substring(str, 3, ending));
        Assert.assertEquals("1...", CardUtil.substring(str, 4, ending));
        Assert.assertEquals("12345", CardUtil.substring(str, 5, ending));
        Assert.assertEquals("12345", CardUtil.substring(str, 6, ending));
        Assert.assertEquals("12345", CardUtil.substring(str, 7, ending));
        Assert.assertEquals("12345", CardUtil.substring(str, 8, ending));
        Assert.assertEquals("12345", CardUtil.substring(str, 9, ending));
    }

    /**
     * Test that it will for trigger for discarding a TDFC but will only let you cast the front side.
     */
    @Test
    public void cantPlayTDFCBackSide() {
        addCard(Zone.HAND, playerA, changeOfFortune);
        addCard(Zone.HAND, playerA, tamiyo);

        addCard(Zone.BATTLEFIELD, playerA, oskar);
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 4);
        addCard(Zone.BATTLEFIELD, playerA, "Island", 3);

        skipInitShuffling();
        setStrictChooseMode(true);

        activateManaAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Add {R}", 4);
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, changeOfFortune);
        setChoice(playerA, "Yes");
        // only option is to cast front side, so auto chosen

        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();
        assertPermanentCount(playerA, tamiyo, 1);
    }

    @Test
    public void parseCardNumberAsInt() {
        // digit numbers
        Assert.assertEquals(123, CardUtil.parseCardNumberAsInt("123"));
        Assert.assertEquals(123, CardUtil.parseCardNumberAsInt("123a"));
        Assert.assertEquals(123, CardUtil.parseCardNumberAsInt("123xxx"));
        Assert.assertEquals(123, CardUtil.parseCardNumberAsInt("a123"));
        Assert.assertEquals(123, CardUtil.parseCardNumberAsInt("xxx123"));
        Assert.assertEquals(123, CardUtil.parseCardNumberAsInt("a123a"));
        Assert.assertEquals(123, CardUtil.parseCardNumberAsInt("xxx123xxx"));
        Assert.assertEquals(123456, CardUtil.parseCardNumberAsInt("xxx123xxx456xxx"));
        Assert.assertEquals(123, CardUtil.parseCardNumberAsInt("-123"));
        Assert.assertEquals(123, CardUtil.parseCardNumberAsInt("xxx-123xxx"));

        // non-digit numbers and sorting
        IntStream.range(0, 10).forEach(i -> {
            Assert.assertEquals("non-digit must be stable fake number", CardUtil.parseCardNumberAsInt("abc"), CardUtil.parseCardNumberAsInt("abc"));
            Assert.assertTrue("non-digit must be > of any digit number", CardUtil.parseCardNumberAsInt("abc") > CardUtil.parseCardNumberAsInt("123"));
            Assert.assertTrue("non-digit must be > of any digit number", CardUtil.parseCardNumberAsInt("abc") > CardUtil.parseCardNumberAsInt("x456x"));
        });

        // restricted empty number
        Assert.assertThrows(IllegalArgumentException.class, () -> CardUtil.parseCardNumberAsInt(""));

        // restricted token's zero number
        Assert.assertThrows(IllegalArgumentException.class, () -> CardUtil.parseCardNumberAsInt("0"));
        Assert.assertThrows(IllegalArgumentException.class, () -> CardUtil.parseCardNumberAsInt("000"));
        Assert.assertThrows(IllegalArgumentException.class, () -> CardUtil.parseCardNumberAsInt("x0x"));
    }

    @Test
    public void test_GetObjectParts_PlainAndDoubleFacedPermanents() {
        addCard(Zone.BATTLEFIELD, playerA, "Grizzly Bears"); // bear 2/2
        // MDFC: Birgi, God of Storytelling (front) // Harnfel, Horn of Bounty (back)
        addCard(Zone.HAND, playerA, "Birgi, God of Storytelling"); // {2}{R} / {4}{R}
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 5);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Harnfel, Horn of Bounty");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        // Plain permanent returns the permanent itself (not a duplicate blueprint card)
        Permanent bears = getPermanent("Grizzly Bears", playerA);
        List<MageObject> bearsParts = CardUtil.getObjectPartsAsObjects(bears, currentGame);
        Assert.assertEquals(1, bearsParts.size());
        Assert.assertSame(bears, bearsParts.get(0));
        Assert.assertEquals(1, CardUtil.getObjectParts(bears, currentGame).size());

        // DFC back-face permanent returns the permanent itself first, plus main card and other half
        Permanent harnfelPerm = getPermanent("Harnfel, Horn of Bounty", playerA);
        DoubleFacedCard mainCard = (DoubleFacedCard) harnfelPerm.getMainCard();
        List<MageObject> dfcParts = CardUtil.getObjectPartsAsObjects(harnfelPerm, currentGame);
        Set<UUID> dfcPartIds = CardUtil.getObjectParts(harnfelPerm, currentGame);
        Assert.assertEquals(3, dfcParts.size());
        Assert.assertSame(harnfelPerm, dfcParts.get(0));
        Assert.assertTrue(dfcPartIds.contains(harnfelPerm.getId()));
        Assert.assertTrue(dfcPartIds.contains(mainCard.getId()));
        Assert.assertTrue(dfcPartIds.contains(mainCard.getLeftHalfCard().getId()));
        Assert.assertTrue(dfcPartIds.contains(mainCard.getRightHalfCard().getId()));
    }

    @Test
    public void test_GetObjectParts_MeldedAndMutatedPermanentsAndTokens() {
        // (Melds with Gisela, the Broken Blade.)
        addCard(Zone.BATTLEFIELD, playerA, "Bruna, the Fading Light"); // 5/7
        // At the beginning of your end step, if you both own and control Gisela and a creature named
        // Bruna, the Fading Light, exile them, then meld them into Brisela, Voice of Nightmares.
        addCard(Zone.BATTLEFIELD, playerA, "Gisela, the Broken Blade"); // 4/3
        //
        // Create two 1/1 white Soldier creature tokens.
        addCard(Zone.HAND, playerA, "Raise the Alarm"); // {1}{W}
        addCard(Zone.BATTLEFIELD, playerA, "Plains", 2);
        // Mutate {2}{U/B}{G}{G}
        addCard(Zone.HAND, playerA, "Brokkos, Apex of Forever"); // {2}{B}{G}{U}, 6/6
        addCard(Zone.BATTLEFIELD, playerA, "Swamp", 1);
        addCard(Zone.BATTLEFIELD, playerA, "Forest", 4);

        activateManaAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Add {W}", 2); // pay Raise the Alarm
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Raise the Alarm");
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);

        activateManaAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Add {B}", 1); // pay Brokkos mutate
        activateManaAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Add {G}", 4);
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Brokkos, Apex of Forever using Mutate", "Soldier Token");
        setChoice(playerA, true); // mutate Brokkos underneath Soldier Token

        setChoice(playerA, "Bruna, the Fading Light"); // choose Bruna to meld with Gisela at end step

        setStrictChooseMode(true);
        setStopAt(2, PhaseStep.UPKEEP);
        execute();

        // Melded permanent returns PermanentMeld itself first, plus both meld half cards
        Permanent brisela = getPermanent("Brisela, Voice of Nightmares", playerA);
        List<MageObject> briselaParts = CardUtil.getObjectPartsAsObjects(brisela, currentGame);
        Set<UUID> briselaPartIds = CardUtil.getObjectParts(brisela, currentGame);
        Assert.assertEquals(3, briselaParts.size());
        Assert.assertSame(brisela, briselaParts.get(0));
        Assert.assertTrue(briselaParts.stream().anyMatch(o -> "Bruna, the Fading Light".equals(o.getName())));
        Assert.assertTrue(briselaParts.stream().anyMatch(o -> "Gisela, the Broken Blade".equals(o.getName())));
        Assert.assertEquals(3, briselaPartIds.size());

        // Plain token returns itself without recursion; mutated token returns itself plus Brokkos
        List<Permanent> soldiers = currentGame.getBattlefield().getAllActivePermanents(playerA.getId());
        Permanent plainToken = soldiers.stream()
                .filter(p -> "Soldier Token".equals(p.getName()) && p.getMutateObjects().isEmpty())
                .findFirst().orElse(null);
        Permanent mutatedToken = soldiers.stream()
                .filter(p -> "Soldier Token".equals(p.getName()) && !p.getMutateObjects().isEmpty())
                .findFirst().orElse(null);
        Assert.assertNotNull(plainToken);
        Assert.assertNotNull(mutatedToken);

        List<MageObject> plainTokenParts = CardUtil.getObjectPartsAsObjects(plainToken, currentGame);
        Assert.assertEquals(1, plainTokenParts.size());
        Assert.assertSame(plainToken, plainTokenParts.get(0));

        List<MageObject> mutatedTokenParts = CardUtil.getObjectPartsAsObjects(mutatedToken, currentGame);
        Assert.assertEquals(2, mutatedTokenParts.size());
        Assert.assertSame(mutatedToken, mutatedTokenParts.get(0));
        Assert.assertEquals("Brokkos, Apex of Forever", mutatedTokenParts.get(1).getName());
        Assert.assertEquals(2, CardUtil.getObjectParts(mutatedToken).size()); // 1-arg fallback also includes mutate UUID
        Assert.assertEquals(2, CardUtil.getObjectParts(mutatedToken, currentGame).size());
    }
}
