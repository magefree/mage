package org.mage.test.cards.rules;

import mage.cards.repository.CardRepository;
import mage.constants.PhaseStep;
import mage.constants.Zone;
import org.junit.Assert;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestPlayerBase;

import java.util.List;
import java.util.Set;

/**
 * 201.4.
 * If an effect instructs a player to choose a card name, the player must choose the name of a card in the Oracle
 * card reference. (See rule 108.1.) A player may not choose the name of a token unless it’s also the name of a card.
 * <p>
 * 201.4a
 * If a player is instructed to choose a card name with certain characteristics, the player must choose the name of
 * a card whose Oracle text matches those characteristics. (See rule 108.1.)
 * <p>
 * 201.4b
 * If a player wants to choose the name of a split card, the player must choose the name of one of its halves, but
 * not both. (See rule 709.) If a player is instructed to choose a card name with certain characteristics, use only
 * that half’s characteristics to determine if this name can be chosen.
 * <p>
 * 201.4c
 * If a player wants to choose a flip card’s alternative name, the player may do so. (See rule 710.) If a player is
 * instructed to choose a card name with certain characteristics, use the card’s characteristics as modified by its
 * alternative characteristics to determine if this name can be chosen.
 * <p>
 * 201.4d
 * If a player wants to choose the name of the back face of a double-faced card, the player may do so. (See rule
 * 712.) If a player is instructed to choose a card name with certain characteristics, use only the characteristics of
 * the back face to determine if this name can be chosen.
 * <p>
 * 201.4e
 * If a player wants to choose the name of the combined back face of a meld pair, the player may do so. (See rule
 * 713.) If a player is instructed to choose a card name with certain characteristics, use only the characteristics of
 * the combined back face to determine if this name can be chosen.
 * <p>
 * 201.4f
 * If a player wants to choose the alternative name of an adventurer card, omen card, or preparation card, the player
 * may do so. (See rules 716, 721, and 723.) If a player is instructed to choose a card name with certain
 * characteristics, use the card’s characteristics as modified by its alternative characteristics to determine if this
 * name can be chosen.
 *
 * @author JayDi85
 */
public class ChooseCardNameCharacteristicsTest extends CardTestPlayerBase {

    @Test
    public void test_ChooseCardName_DoubleFacedLandAndCreature_WestvaleAbbey() {
        // Westvale Abbey (Land) // Ormendahl, Profane Prince (Legendary Creature)
        Set<String> all = CardRepository.instance.getNames();
        Set<String> lands = CardRepository.instance.getLandNames();
        Set<String> nonLands = CardRepository.instance.getNonLandNames();
        Set<String> nonbasicLands = CardRepository.instance.getNonbasicLandNames();
        Set<String> notBasicLands = CardRepository.instance.getNotBasicLandNames();
        Set<String> creatures = CardRepository.instance.getCreatureNames();
        Set<String> nonLandNonCreature = CardRepository.instance.getNonLandAndNonCreatureNames();
        Set<String> nonArtifactNonLand = CardRepository.instance.getNonArtifactAndNonLandNames();

        Assert.assertTrue(all.contains("Westvale Abbey"));
        Assert.assertTrue(all.contains("Ormendahl, Profane Prince"));

        // Westvale Abbey is a nonbasic land, not a creature
        Assert.assertTrue(lands.contains("Westvale Abbey"));
        Assert.assertFalse(nonLands.contains("Westvale Abbey"));
        Assert.assertTrue(nonbasicLands.contains("Westvale Abbey"));
        Assert.assertTrue(notBasicLands.contains("Westvale Abbey"));
        Assert.assertFalse(creatures.contains("Westvale Abbey"));
        Assert.assertFalse(nonLandNonCreature.contains("Westvale Abbey"));
        Assert.assertFalse(nonArtifactNonLand.contains("Westvale Abbey"));

        // Ormendahl, Profane Prince is a creature, not a land
        Assert.assertFalse("Ormendahl is not a land", lands.contains("Ormendahl, Profane Prince"));
        Assert.assertTrue("Ormendahl is a nonland card", nonLands.contains("Ormendahl, Profane Prince"));
        Assert.assertFalse("Ormendahl is not a nonbasic land", nonbasicLands.contains("Ormendahl, Profane Prince"));
        Assert.assertTrue(notBasicLands.contains("Ormendahl, Profane Prince"));
        Assert.assertTrue("Ormendahl is a creature", creatures.contains("Ormendahl, Profane Prince"));
        Assert.assertFalse("Ormendahl is a creature", nonLandNonCreature.contains("Ormendahl, Profane Prince"));
        Assert.assertTrue("Ormendahl is nonartifact nonland", nonArtifactNonLand.contains("Ormendahl, Profane Prince"));
    }

    @Test
    public void test_ChooseCardName_DoubleFacedSpellAndLand_BalaGedRecovery() {
        // Bala Ged Recovery (Sorcery) // Bala Ged Sanctuary (Land)
        Set<String> lands = CardRepository.instance.getLandNames();
        Set<String> nonLands = CardRepository.instance.getNonLandNames();
        Set<String> nonbasicLands = CardRepository.instance.getNonbasicLandNames();
        Set<String> nonLandNonCreature = CardRepository.instance.getNonLandAndNonCreatureNames();
        Set<String> nonArtifactNonLand = CardRepository.instance.getNonArtifactAndNonLandNames();

        // Front face: Sorcery
        Assert.assertFalse(lands.contains("Bala Ged Recovery"));
        Assert.assertTrue(nonLands.contains("Bala Ged Recovery"));
        Assert.assertTrue(nonLandNonCreature.contains("Bala Ged Recovery"));
        Assert.assertTrue(nonArtifactNonLand.contains("Bala Ged Recovery"));

        // Back face: Land
        Assert.assertTrue("Bala Ged Sanctuary is a land", lands.contains("Bala Ged Sanctuary"));
        Assert.assertFalse("Bala Ged Sanctuary is not nonland", nonLands.contains("Bala Ged Sanctuary"));
        Assert.assertTrue("Bala Ged Sanctuary is a nonbasic land", nonbasicLands.contains("Bala Ged Sanctuary"));
        Assert.assertFalse("Bala Ged Sanctuary is a land", nonLandNonCreature.contains("Bala Ged Sanctuary"));
        Assert.assertFalse("Bala Ged Sanctuary is a land", nonArtifactNonLand.contains("Bala Ged Sanctuary"));
    }

    @Test
    public void test_ChooseCardName_DoubleFacedCreatureAndPlaneswalker_Valki() {
        // Valki, God of Lies (Legendary Creature) // Tibalt, Cosmic Impostor (Legendary Planeswalker)
        Set<String> creatures = CardRepository.instance.getCreatureNames();
        Set<String> nonLandNonCreature = CardRepository.instance.getNonLandAndNonCreatureNames();

        Assert.assertTrue(creatures.contains("Valki, God of Lies"));
        Assert.assertFalse(nonLandNonCreature.contains("Valki, God of Lies"));

        Assert.assertFalse("Tibalt is a planeswalker, not a creature", creatures.contains("Tibalt, Cosmic Impostor"));
        Assert.assertTrue("Tibalt is nonland noncreature", nonLandNonCreature.contains("Tibalt, Cosmic Impostor"));
    }

    @Test
    public void test_ChooseCardName_DoubleFacedArtifactAndLand_DowsingDagger() {
        // Dowsing Dagger (Artifact) // Lost Vale (Land)
        Set<String> artifacts = CardRepository.instance.getArtifactNames();
        Set<String> lands = CardRepository.instance.getLandNames();
        Set<String> nonLands = CardRepository.instance.getNonLandNames();
        Set<String> nonArtifactNonLand = CardRepository.instance.getNonArtifactAndNonLandNames();

        Assert.assertTrue(artifacts.contains("Dowsing Dagger"));
        Assert.assertFalse(lands.contains("Dowsing Dagger"));
        Assert.assertTrue(nonLands.contains("Dowsing Dagger"));
        Assert.assertFalse(nonArtifactNonLand.contains("Dowsing Dagger"));

        Assert.assertFalse("Lost Vale is a land, not an artifact", artifacts.contains("Lost Vale"));
        Assert.assertTrue("Lost Vale is a land", lands.contains("Lost Vale"));
        Assert.assertFalse("Lost Vale is a land", nonLands.contains("Lost Vale"));
        Assert.assertFalse("Lost Vale is a land", nonArtifactNonLand.contains("Lost Vale"));
    }

    @Test
    public void test_ChooseCardName_DoubleFacedCreatureAndArtifact_Halvar() {
        // Halvar, God of Battle (Legendary Creature) // Sword of the Realms (Legendary Artifact)
        Set<String> creatures = CardRepository.instance.getCreatureNames();
        Set<String> artifacts = CardRepository.instance.getArtifactNames();
        Set<String> nonLandNonCreature = CardRepository.instance.getNonLandAndNonCreatureNames();
        Set<String> nonArtifactNonLand = CardRepository.instance.getNonArtifactAndNonLandNames();

        Assert.assertTrue(creatures.contains("Halvar, God of Battle"));
        Assert.assertFalse(artifacts.contains("Halvar, God of Battle"));
        Assert.assertTrue(nonArtifactNonLand.contains("Halvar, God of Battle"));

        Assert.assertFalse("Sword of the Realms is an artifact, not a creature", creatures.contains("Sword of the Realms"));
        Assert.assertTrue("Sword of the Realms is an artifact", artifacts.contains("Sword of the Realms"));
        Assert.assertTrue("Sword of the Realms is nonland noncreature", nonLandNonCreature.contains("Sword of the Realms"));
        Assert.assertFalse("Sword of the Realms is an artifact", nonArtifactNonLand.contains("Sword of the Realms"));
    }

    @Test
    public void test_ChooseCardName_AdventureAndOmen_AlternativeCharacteristics() {
        // Bonecrusher Giant (Creature) // Stomp (Instant — Adventure)
        Set<String> creatures = CardRepository.instance.getCreatureNames();
        Set<String> nonLandNonCreature = CardRepository.instance.getNonLandAndNonCreatureNames();
        Assert.assertTrue(creatures.contains("Bonecrusher Giant"));
        Assert.assertFalse("Stomp is an instant, not a creature", creatures.contains("Stomp"));
        Assert.assertTrue("Stomp is nonland noncreature", nonLandNonCreature.contains("Stomp"));

        // Ishgard, the Holy See (Land) // Faith & Grief (Sorcery — Adventure)
        Set<String> lands = CardRepository.instance.getLandNames();
        Set<String> nonLands = CardRepository.instance.getNonLandNames();
        Set<String> nonbasicLands = CardRepository.instance.getNonbasicLandNames();
        Assert.assertTrue(lands.contains("Ishgard, the Holy See"));
        Assert.assertFalse(nonLands.contains("Ishgard, the Holy See"));
        Assert.assertFalse("Faith & Grief is a sorcery, not a land", lands.contains("Faith & Grief"));
        Assert.assertTrue("Faith & Grief is nonland", nonLands.contains("Faith & Grief"));
        Assert.assertFalse("Faith & Grief is not a nonbasic land", nonbasicLands.contains("Faith & Grief"));
        Assert.assertTrue("Faith & Grief is nonland noncreature", nonLandNonCreature.contains("Faith & Grief"));

        // Altar of Bhaal (Artifact) // Bone Offering (Sorcery — Adventure)
        Set<String> artifacts = CardRepository.instance.getArtifactNames();
        Set<String> nonArtifactNonLand = CardRepository.instance.getNonArtifactAndNonLandNames();
        Assert.assertTrue(artifacts.contains("Altar of Bhaal"));
        Assert.assertFalse("Bone Offering is a sorcery, not an artifact", artifacts.contains("Bone Offering"));
        Assert.assertTrue("Bone Offering is nonartifact nonland", nonArtifactNonLand.contains("Bone Offering"));

        // Bloomvine Regent (Creature) // Claim Territory (Sorcery — Omen)
        Assert.assertTrue(creatures.contains("Bloomvine Regent"));
        Assert.assertFalse("Claim Territory is a sorcery, not a creature", creatures.contains("Claim Territory"));
        Assert.assertTrue("Claim Territory is nonland noncreature", nonLandNonCreature.contains("Claim Territory"));
    }

    @Test
    public void test_ChooseCardName_FlipCards_AscendantsAndCreatureFlip() {
        // Kamigawa Ascendants: Creature -> Legendary Enchantment
        Set<String> creatures = CardRepository.instance.getCreatureNames();
        Set<String> nonLandNonCreature = CardRepository.instance.getNonLandAndNonCreatureNames();

        String[][] ascendants = {
                {"Erayo, Soratami Ascendant", "Erayo's Essence"},
                {"Homura, Human Ascendant", "Homura's Essence"},
                {"Kuon, Ogre Ascendant", "Kuon's Essence"},
                {"Rune-Tail, Kitsune Ascendant", "Rune-Tail's Essence"},
                {"Sasaya, Orochi Ascendant", "Sasaya's Essence"}
        };
        for (String[] pair : ascendants) {
            Assert.assertTrue(pair[0] + " is a creature", creatures.contains(pair[0]));
            Assert.assertFalse(pair[0] + " is a creature", nonLandNonCreature.contains(pair[0]));
            Assert.assertFalse(pair[1] + " is an enchantment, not a creature", creatures.contains(pair[1]));
            Assert.assertTrue(pair[1] + " is nonland noncreature", nonLandNonCreature.contains(pair[1]));
        }

        // Normal flip card: Creature -> Legendary Creature
        Assert.assertTrue(creatures.contains("Akki Lavarunner"));
        Assert.assertTrue("Tok-Tok is still a creature", creatures.contains("Tok-Tok, Volcano Born"));
        Assert.assertFalse(nonLandNonCreature.contains("Tok-Tok, Volcano Born"));
    }

    @Test
    public void test_ChooseCardName_SplitRoomAndMeldCards() {
        Set<String> all = CardRepository.instance.getNames();
        Set<String> lands = CardRepository.instance.getLandNames();
        Set<String> creatures = CardRepository.instance.getCreatureNames();
        Set<String> artifacts = CardRepository.instance.getArtifactNames();
        Set<String> nonLandNonCreature = CardRepository.instance.getNonLandAndNonCreatureNames();
        Set<String> nonArtifactNonLand = CardRepository.instance.getNonArtifactAndNonLandNames();

        // Split card: halves individually, never combined
        Assert.assertTrue(all.contains("Fire"));
        Assert.assertTrue(all.contains("Ice"));
        Assert.assertFalse("combined split name must not be choosable", all.contains("Fire // Ice"));
        Assert.assertTrue(nonLandNonCreature.contains("Fire"));
        Assert.assertTrue(nonLandNonCreature.contains("Ice"));

        // Room card: halves individually, never combined
        Assert.assertTrue(all.contains("Bottomless Pool"));
        Assert.assertTrue(all.contains("Locker Room"));
        Assert.assertFalse("combined room name must not be choosable", all.contains("Bottomless Pool // Locker Room"));
        Assert.assertTrue(nonLandNonCreature.contains("Bottomless Pool"));
        Assert.assertTrue(nonLandNonCreature.contains("Locker Room"));

        // Meld cards: combined back face uses its own characteristics
        Assert.assertTrue(lands.contains("Argoth, Sanctum of Nature"));
        Assert.assertFalse(lands.contains("Titania, Gaea Incarnate"));
        Assert.assertTrue(creatures.contains("Titania, Gaea Incarnate"));
        Assert.assertFalse(creatures.contains("Argoth, Sanctum of Nature"));

        Assert.assertTrue(artifacts.contains("The Mightstone and Weakstone"));
        Assert.assertFalse(artifacts.contains("Urza, Planeswalker"));
        Assert.assertTrue(nonLandNonCreature.contains("Urza, Planeswalker"));
        Assert.assertTrue(nonArtifactNonLand.contains("Urza, Planeswalker"));
    }

    @Test
    public void test_ChooseCardName_BasicLands() {
        Set<String> lands = CardRepository.instance.getLandNames();
        Set<String> nonbasicLands = CardRepository.instance.getNonbasicLandNames();
        Set<String> notBasicLands = CardRepository.instance.getNotBasicLandNames();

        for (String basic : new String[]{"Plains", "Island", "Swamp", "Mountain", "Forest", "Wastes", "Snow-Covered Plains"}) {
            Assert.assertTrue(basic + " is a land", lands.contains(basic));
            Assert.assertFalse(basic + " is basic, not nonbasic", nonbasicLands.contains(basic));
            Assert.assertFalse(basic + " is a basic land", notBasicLands.contains(basic));
        }

        Assert.assertTrue(notBasicLands.contains("Westvale Abbey"));
        Assert.assertTrue(notBasicLands.contains("Bala Ged Sanctuary"));
        Assert.assertTrue(notBasicLands.contains("Grizzly Bears"));
    }

    @Test
    public void test_ChooseCardName_RealGame_MeddlingMage_NonLandBackFaceAndAdventure() {
        // As Meddling Mage enters, choose a nonland card name.
        // Spells with the chosen name can't be cast.
        addCard(Zone.HAND, playerA, "Meddling Mage", 2); // {W}{U}
        addCard(Zone.BATTLEFIELD, playerA, "Plains", 2);
        addCard(Zone.BATTLEFIELD, playerA, "Island", 2);

        // Name Ormendahl, Profane Prince (creature back face of land Westvale Abbey)
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Meddling Mage");
        setChoice(playerA, "Ormendahl, Profane Prince");
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);

        // Name Faith & Grief (sorcery Adventure of land Ishgard, the Holy See)
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Meddling Mage");
        setChoice(playerA, "Faith & Grief");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertPermanentCount(playerA, "Meddling Mage", 2);
    }

    @Test
    public void test_ChooseCardName_DatabaseInvariants() {
        // No non-split row should contain " // " in its main name
        List<List<String>> unexpectedCombinedNames = CardRepository.instance.querySQL(
                "SELECT DISTINCT name FROM card WHERE splitCard = false AND name LIKE '% // %'"
        );
        Assert.assertNotNull(unexpectedCombinedNames);
        Assert.assertTrue("unexpected non-split rows with ' // ': " + unexpectedCombinedNames,
                unexpectedCombinedNames.isEmpty());

        // No row should carry more than one alternative name column simultaneously
        List<List<String>> multipleAltNames = CardRepository.instance.querySQL(
                "SELECT DISTINCT name FROM card WHERE "
                        + "(CASE WHEN doubleFacedSecondSideName IS NOT NULL AND doubleFacedSecondSideName <> '' THEN 1 ELSE 0 END "
                        + "+ CASE WHEN spellOptionCardName IS NOT NULL AND spellOptionCardName <> '' THEN 1 ELSE 0 END "
                        + "+ CASE WHEN flipCardName IS NOT NULL AND flipCardName <> '' THEN 1 ELSE 0 END) > 1"
        );
        Assert.assertNotNull(multipleAltNames);
        Assert.assertTrue("cards with multiple alternative names: " + multipleAltNames,
                multipleAltNames.isEmpty());
    }
}
