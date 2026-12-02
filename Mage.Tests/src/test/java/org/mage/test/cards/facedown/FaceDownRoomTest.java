package org.mage.test.cards.facedown;

import mage.abilities.keyword.VigilanceAbility;
import mage.constants.CardType;
import mage.constants.EmptyNames;
import mage.constants.PhaseStep;
import mage.constants.Zone;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestPlayerBase;

/**
 * 708.2.
 * Face-down spells and face-down permanents have no characteristics other than those listed by the
 * ability or rules that allowed the spell or permanent to be face down. Any listed characteristics
 * are the copiable values of that object's characteristics. (See rule 613, "Interaction of
 * Continuous Effects," and rule 707, "Copying Objects.")
 * <p>
 * 708.2a
 * If a face-up permanent is turned face down by a spell or ability that doesn't list any
 * characteristics for that object, it becomes a 2/2 face-down creature with no text, no name, no
 * subtypes, and no mana cost. A permanent that enters the battlefield face down also has these
 * characteristics unless otherwise specified by the effect that put it onto the battlefield face
 * down or allowed it to be cast face down. These values are the copiable values of that object's
 * characteristics.
 *
 * @author JayDi85
 */
public class FaceDownRoomTest extends CardTestPlayerBase {

    @Test
    public void test_Manifest_GlassworksShatteredYard_DoesNotTriggerDoor() {
        skipInitShuffling();

        // Shattered Yard {4}{R} — At the beginning of your end step, this Room deals 1 damage to each opponent.
        addCard(Zone.LIBRARY, playerA, "Glassworks // Shattered Yard");
        // Manifest the top card of your library.
        addCard(Zone.HAND, playerA, "Soul Summons"); // {1}{W}
        addCard(Zone.BATTLEFIELD, playerA, "Plains", 2);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Soul Summons");

        setStrictChooseMode(true);
        setStopAt(2, PhaseStep.UPKEEP);
        execute();

        assertPermanentCount(playerA, EmptyNames.FACE_DOWN_CREATURE.getTestCommand(), 1);
        assertLife(playerB, 20);
    }

    @Test
    public void test_TurnedFaceDown_GlassworksShatteredYard_DoesNotTriggerDoor() {
        // {1}{W}: Target non-Aura enchantment you control becomes a creature in addition to its other types and has base power and toughness each equal to its mana value.
        addCard(Zone.BATTLEFIELD, playerA, "Zur, Eternal Schemer");
        addCard(Zone.BATTLEFIELD, playerA, "Plains", 2);
        // Shattered Yard {4}{R} — At the beginning of your end step, this Room deals 1 damage to each opponent.
        addCard(Zone.HAND, playerA, "Glassworks // Shattered Yard");
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 5);
        // As Ixidron enters, turn all other nontoken creatures face down.
        addCard(Zone.HAND, playerA, "Ixidron"); // {3}{U}{U}
        addCard(Zone.BATTLEFIELD, playerA, "Island", 5);

        activateManaAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Add {R}", 5);
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Shattered Yard");
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);
        activateManaAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Add {W}", 2);
        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{1}{W}: Target non-Aura enchantment", "Shattered Yard");
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);
        activateManaAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Add {U}", 5);
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Ixidron");

        setStrictChooseMode(true);
        setStopAt(2, PhaseStep.UPKEEP);
        execute();

        assertPermanentCount(playerA, EmptyNames.FACE_DOWN_CREATURE.getTestCommand(), 2); // Zur + Room
        assertLife(playerB, 20);
    }

    @Test
    public void test_TurnedFaceDown_SecretArcadeDustyParlor_StaticAbilityDoesNotApply() {
        // {1}{W}: Target non-Aura enchantment you control becomes a creature in addition to its other types and has base power and toughness each equal to its mana value.
        addCard(Zone.BATTLEFIELD, playerA, "Zur, Eternal Schemer");
        addCard(Zone.BATTLEFIELD, playerA, "Plains", 2);
        // Secret Arcade {4}{W} — Nonland permanents you control and permanent spells you control are enchantments in addition to their other types.
        // Dusty Parlor {2}{W} — Cast right half so Secret Arcade is locked before turning face down.
        addCard(Zone.HAND, playerA, "Secret Arcade // Dusty Parlor");
        addCard(Zone.BATTLEFIELD, playerA, "Plains", 3);
        // As Ixidron enters, turn all other nontoken creatures face down.
        addCard(Zone.HAND, playerA, "Ixidron"); // {3}{U}{U}
        addCard(Zone.BATTLEFIELD, playerA, "Island", 5);

        activateManaAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Add {W}", 3);
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Dusty Parlor");
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);
        activateManaAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Add {W}", 2);
        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{1}{W}: Target non-Aura enchantment", "Dusty Parlor");
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);
        activateManaAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Add {U}", 5);
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Ixidron");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        // While face down, Secret Arcade's type-changing static ability must not apply to Ixidron or face-down creatures.
        assertType("Ixidron", CardType.ENCHANTMENT, false);
        assertType(EmptyNames.FACE_DOWN_CREATURE.getTestCommand(), CardType.ENCHANTMENT, false);
        assertPermanentCount(playerA, EmptyNames.FACE_DOWN_CREATURE.getTestCommand(), 2); // Zur + Room
    }

    @Test
    public void test_ManifestAndTurnedFaceUp_SecretArcadeDustyParlor_EntersLockedAndCanUnlock() {
        skipInitShuffling();

        // Secret Arcade {4}{W} — Nonland permanents you control and permanent spells you control are enchantments in addition to their other types.
        addCard(Zone.LIBRARY, playerA, "Secret Arcade // Dusty Parlor");
        addCard(Zone.BATTLEFIELD, playerA, "Plains", 5); // for unlocking Secret Arcade
        // Manifest the top card of your library.
        addCard(Zone.HAND, playerA, "Soul Summons"); // {1}{W}
        addCard(Zone.BATTLEFIELD, playerA, "Plains", 2);
        //
        addCard(Zone.BATTLEFIELD, playerA, "Grizzly Bears"); // 2/2
        // Turn target face-down creature an opponent controls face up.
        addCard(Zone.HAND, playerB, "Break Open"); // {1}{R}
        addCard(Zone.BATTLEFIELD, playerB, "Mountain", 2);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Soul Summons");
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);
        checkType("face down: bears not enchantment", 1, PhaseStep.PRECOMBAT_MAIN, playerA, "Grizzly Bears", CardType.ENCHANTMENT, false);

        castSpell(1, PhaseStep.BEGIN_COMBAT, playerB, "Break Open", EmptyNames.FACE_DOWN_CREATURE.getTestCommand());
        waitStackResolved(1, PhaseStep.BEGIN_COMBAT);
        // Turned face up with both doors locked -> static ability still inactive
        checkType("face up locked: bears not enchantment", 1, PhaseStep.POSTCOMBAT_MAIN, playerA, "Grizzly Bears", CardType.ENCHANTMENT, false);

        // Unlock Secret Arcade ({4}{W}) -> static ability becomes active
        activateAbility(1, PhaseStep.POSTCOMBAT_MAIN, playerA, "{4}{W}: Unlock the left half.");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertPermanentCount(playerA, "Secret Arcade", 1);
        assertType("Grizzly Bears", CardType.ENCHANTMENT, true);
    }

    @Test
    public void test_TurnedFaceDownAndFaceUp_GlassworksShatteredYard_KeepsUnlockedDoor() {
        // {1}{W}: Target non-Aura enchantment you control becomes a creature in addition to its other types and has base power and toughness each equal to its mana value.
        addCard(Zone.BATTLEFIELD, playerA, "Zur, Eternal Schemer");
        addCard(Zone.BATTLEFIELD, playerA, "Plains", 2);
        // Shattered Yard {4}{R} — At the beginning of your end step, this Room deals 1 damage to each opponent.
        addCard(Zone.HAND, playerA, "Glassworks // Shattered Yard");
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 5);
        // Exile target creature. Its controller gains life equal to its power.
        addCard(Zone.HAND, playerA, "Swords to Plowshares"); // {W}
        addCard(Zone.BATTLEFIELD, playerA, "Plains", 1);
        // As Ixidron enters, turn all other nontoken creatures face down.
        addCard(Zone.HAND, playerA, "Ixidron"); // {3}{U}{U}
        addCard(Zone.BATTLEFIELD, playerA, "Island", 5);
        // Turn target face-down creature an opponent controls face up.
        addCard(Zone.HAND, playerB, "Break Open"); // {1}{R}
        addCard(Zone.BATTLEFIELD, playerB, "Mountain", 2);

        activateManaAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Add {R}", 5);
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Shattered Yard");
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);
        activateManaAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Add {W}", 2);
        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{1}{W}: Target non-Aura enchantment", "Shattered Yard");
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);
        activateManaAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Add {W}", 1);
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Swords to Plowshares", "Zur, Eternal Schemer");
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);
        activateManaAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Add {U}", 5);
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Ixidron");
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);

        // Turn 1 end step while face down: no damage
        checkLife("turn 2 upkeep: no damage while face down", 2, PhaseStep.UPKEEP, playerB, 20);

        // Turn 2: turn the Room face up; Shattered Yard remains unlocked and triggers on turn 3 end step
        castSpell(2, PhaseStep.PRECOMBAT_MAIN, playerB, "Break Open", EmptyNames.FACE_DOWN_CREATURE.getTestCommand());

        setStrictChooseMode(true);
        setStopAt(4, PhaseStep.UPKEEP);
        execute();

        assertPermanentCount(playerA, "Shattered Yard", 1);
        assertLife(playerB, 20 - 1);
    }

    @Test
    public void test_ManifestWithGainedAbility_GlassworksShatteredYard_KeepsGainedAbility() {
        skipInitShuffling();

        // Shattered Yard {4}{R} — At the beginning of your end step, this Room deals 1 damage to each opponent.
        addCard(Zone.LIBRARY, playerA, "Glassworks // Shattered Yard");
        // Creatures you control have vigilance.
        addCard(Zone.BATTLEFIELD, playerA, "Serra's Blessing");
        // Manifest the top card of your library.
        addCard(Zone.HAND, playerA, "Soul Summons"); // {1}{W}
        addCard(Zone.BATTLEFIELD, playerA, "Plains", 2);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Soul Summons");

        setStrictChooseMode(true);
        setStopAt(2, PhaseStep.UPKEEP);
        execute();

        assertAbility(playerA, EmptyNames.FACE_DOWN_CREATURE.getTestCommand(), VigilanceAbility.getInstance(), true);
        assertLife(playerB, 20);
    }

    @Test
    public void test_CopyOfManifestedRoom_GlassworksShatteredYard_HasNoDoorAbilities() {
        skipInitShuffling();

        // Shattered Yard {4}{R} — At the beginning of your end step, this Room deals 1 damage to each opponent.
        addCard(Zone.LIBRARY, playerA, "Glassworks // Shattered Yard");
        // Manifest the top card of your library.
        addCard(Zone.HAND, playerA, "Soul Summons"); // {1}{W}
        addCard(Zone.BATTLEFIELD, playerA, "Plains", 2);
        // You may have Clone enter as a copy of any creature on the battlefield.
        addCard(Zone.HAND, playerA, "Clone"); // {3}{U}
        addCard(Zone.BATTLEFIELD, playerA, "Island", 4);

        activateManaAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Add {W}", 2);
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Soul Summons");
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);
        activateManaAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Add {U}", 4);
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Clone");
        setChoice(playerA, true); // copy a creature
        setChoice(playerA, EmptyNames.FACE_DOWN_CREATURE.getTestCommand()); // copy the manifested Room

        setStrictChooseMode(true);
        setStopAt(2, PhaseStep.UPKEEP);
        execute();

        // Both the manifested Room and its Clone are nameless 2/2 creatures with no abilities
        assertPermanentCount(playerA, EmptyNames.FACE_DOWN_CREATURE.getTestCommand(), 2);
        assertLife(playerB, 20);
    }
}
