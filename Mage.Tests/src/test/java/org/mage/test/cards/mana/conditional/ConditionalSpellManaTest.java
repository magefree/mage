package org.mage.test.cards.mana.conditional;

import mage.abilities.keyword.FlyingAbility;
import mage.constants.PhaseStep;
import mage.constants.Zone;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestPlayerBase;

/**
 * 106.6
 * Some spells or abilities that produce mana restrict how that mana can be spent, have an
 * additional effect that affects the spell or ability that mana is spent on, or create a delayed
 * triggered ability (see rule 603.7a) that triggers when that mana is spent. This doesn’t affect
 * the mana’s type.
 * <p>
 * 702.146a
 * Disturb is an ability found on the front face of some double-faced cards (see rule 712,
 * “Double-Faced Cards”). “Disturb [cost]” means “You may cast this card transformed from your
 * graveyard by paying [cost] rather than its mana cost.” See rule 712.8c.
 * <p>
 * 708.2
 * Face-down spells and face-down permanents have no characteristics other than those listed by
 * the ability or rules that allowed the spell or permanent to be face down. Any listed
 * characteristics are the copiable values of that object’s characteristics. (See rule 613,
 * “Interaction of Continuous Effects,” and rule 707, “Copying Objects.”)
 * <p>
 * 712.8a
 * If a double-faced card or a copy of a double-faced card is cast as a spell “transformed” or
 * “converted,” it’s put on the stack with its back face up.
 *
 * @author JayDi85
 */
public class ConditionalSpellManaTest extends CardTestPlayerBase {

    @Test
    public void test_CastDisturbEnchantmentWithConditionalMana_CreepingPeeper() {
        // {T}: Add {U}. Spend this mana only to cast an enchantment spell, unlock a door, or turn a permanent face up.
        addCard(Zone.BATTLEFIELD, playerA, "Creeping Peeper");
        addCard(Zone.BATTLEFIELD, playerA, "Island", 2);

        //
        // Disturb {2}{U} (back face: Lanterns' Lift — Enchantment — Aura, Enchant creature,
        // Enchanted creature gets +1/+1 and has flying.)
        addCard(Zone.GRAVEYARD, playerA, "Lantern Bearer");
        // 2/2 creature
        addCard(Zone.BATTLEFIELD, playerA, "Grizzly Bears");

        // Tap unrestricted mana plus Creeping Peeper's enchantment-only {U}
        activateManaAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Add {U}", 3);
        checkPlayableAbility("can cast disturb aura", 1, PhaseStep.PRECOMBAT_MAIN, playerA, "Cast Lanterns' Lift using Disturb", true);

        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Cast Lanterns' Lift using Disturb", "Grizzly Bears");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertPermanentCount(playerA, "Lanterns' Lift", 1);
        assertPowerToughness(playerA, "Grizzly Bears", 2 + 1, 2 + 1);
        assertAbility(playerA, "Grizzly Bears", FlyingAbility.getInstance(), true);
    }

    @Test
    public void test_CannotCastNonEnchantmentFrontFaceWithConditionalMana_CreepingPeeper() {
        // {T}: Add {U}. Spend this mana only to cast an enchantment spell, unlock a door, or turn a permanent face up.
        addCard(Zone.BATTLEFIELD, playerA, "Creeping Peeper");

        //
        // Creature — Spirit ({U})
        addCard(Zone.HAND, playerA, "Lantern Bearer"); // {U}

        activateManaAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Add {U}");
        checkPlayableAbility("cannot cast creature front face", 1, PhaseStep.PRECOMBAT_MAIN, playerA, "Cast Lantern Bearer", false);

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertHandCount(playerA, "Lantern Bearer", 1);
        assertPermanentCount(playerA, "Lantern Bearer", 0);
    }

    @Test
    public void test_CastEquipmentAndEquipWithConditionalMana_FreyaCrescent() {
        // {T}: Add {R}. Spend this mana only to cast an Equipment spell or activate an equip ability.
        addCard(Zone.BATTLEFIELD, playerA, "Freya Crescent");

        //
        // Equipped creature gets +1/+1. Equip {1}
        addCard(Zone.HAND, playerA, "Short Sword"); // {1}

        // Turn 1: spend Freya Crescent's {R} to cast Short Sword
        activateManaAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Add {R}");
        checkPlayableAbility("can cast equipment", 1, PhaseStep.PRECOMBAT_MAIN, playerA, "Cast Short Sword", true);
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Short Sword");

        // Turn 3: spend Freya Crescent's {R} to activate Equip {1}
        activateManaAbility(3, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Add {R}");
        checkPlayableAbility("can activate equip", 3, PhaseStep.PRECOMBAT_MAIN, playerA, "Equip {1}", true);
        activateAbility(3, PhaseStep.PRECOMBAT_MAIN, playerA, "Equip {1}", "Freya Crescent");

        setStrictChooseMode(true);
        setStopAt(3, PhaseStep.BEGIN_COMBAT);
        execute();

        assertPermanentCount(playerA, "Short Sword", 1);
        assertPowerToughness(playerA, "Freya Crescent", 1 + 1, 1 + 1);
    }

    @Test
    public void test_CannotCastFaceDownEquipmentWithConditionalMana_FreyaCrescent() {
        // Concealed Weapon ruling:
        // The creature spell is a 2/2 creature spell with ward {2} that has no name, mana cost, or creature types.
        // The resulting creature is a 2/2 creature with ward {2} that has no name, mana cost, or creature types.
        // Both the spell and the resulting creature are colorless and have a mana value of 0. Other effects that
        // apply to the spell or creature can still grant it any characteristics it doesn't have or change the
        // characteristics it does have.
        // (2024-02-02)

        // {T}: Add {R}. Spend this mana only to cast an Equipment spell or activate an equip ability.
        addCard(Zone.BATTLEFIELD, playerA, "Freya Crescent");
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 2);

        //
        // Artifact — Equipment, Disguise {2}{R} (cast face down for {3} as a 2/2 creature)
        addCard(Zone.HAND, playerA, "Concealed Weapon"); // {1}{R}

        // Produce {R}{R} unrestricted + {R} Equipment-only: enough for {1}{R} face up, not enough for {3} face down
        activateManaAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Add {R}", 3);
        checkPlayableAbility("cannot cast disguise face down", 1, PhaseStep.PRECOMBAT_MAIN, playerA, "Cast Concealed Weapon using Disguise", false);
        checkPlayableAbility("can cast equipment face up", 1, PhaseStep.PRECOMBAT_MAIN, playerA, "Cast Concealed Weapon", true);

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertHandCount(playerA, "Concealed Weapon", 1);
    }

    @Test
    public void test_CastEquipmentAndEquipWithConditionalMana_RoninShadowStalker() {
        // Pay 2 life: Add two mana of any one color. Spend this mana only to cast Equipment spells or activate
        // equip abilities. Activate only once each turn.
        addCard(Zone.BATTLEFIELD, playerA, "Ronin, Shadow Stalker");

        //
        // Equipped creature gets +1/+1. Equip {1}
        addCard(Zone.HAND, playerA, "Short Sword"); // {1}
        // Creature — Bear ({1}{G})
        addCard(Zone.HAND, playerA, "Grizzly Bears"); // {1}{G}

        activateManaAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Pay 2 life: Add two mana");
        setChoice(playerA, "Green"); // mana color
        checkPlayableAbility("cannot cast non-equipment", 1, PhaseStep.PRECOMBAT_MAIN, playerA, "Cast Grizzly Bears", false);
        checkPlayableAbility("can cast equipment", 1, PhaseStep.PRECOMBAT_MAIN, playerA, "Cast Short Sword", true);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Short Sword", true);
        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Equip {1}", "Ronin, Shadow Stalker");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertLife(playerA, 20 - 2);
        assertHandCount(playerA, "Grizzly Bears", 1);
        assertPermanentCount(playerA, "Short Sword", 1);
        assertPowerToughness(playerA, "Ronin, Shadow Stalker", 3 + 1, 3 + 1);
    }

    @Test
    public void test_CastRoomSpellAndUnlockDoorWithConditionalMana_SmokyLoungeMistySalon() {
        // Smoky Lounge // Misty Salon rulings:
        // To cast a Room spell, choose a half (or "door") to cast. There's no way to cast both halves of a Room
        // card. When the Room spell resolves, the corresponding door becomes unlocked as the Room enters.
        // (2024-09-20)
        // Any time you have priority during a main phase of your turn and the stack is empty, you may pay the mana
        // cost of a locked door (also called its "unlock cost"). That door becomes unlocked. This is a special
        // action. It doesn't use the stack and can't be responded to.
        // (2024-09-20)

        // Smoky Lounge {2}{R}: At the beginning of your first main phase, add {R}{R}. Spend this mana only to cast
        // Room spells and unlock doors.
        // Misty Salon {3}{U}: When you unlock this door, create an X/X blue Spirit creature token with flying,
        // where X is the number of unlocked doors among Rooms you control.
        addCard(Zone.HAND, playerA, "Smoky Lounge // Misty Salon"); // {2}{R} // {3}{U}
        // {T}, Sacrifice this artifact: Add one mana of any color.
        addCard(Zone.BATTLEFIELD, playerA, "Lotus Petal", 3);

        //
        // Defaced Gallery {1}{R}: Enchantment — Room
        addCard(Zone.HAND, playerA, "Painter's Studio // Defaced Gallery"); // {2}{R} // {1}{R}
        // Creature — Goblin Berserker ({R})
        addCard(Zone.HAND, playerA, "Raging Goblin"); // {R}
        // Added to unlock Misty Salon ({3}{U}) alongside Smoky Lounge's {R}{R}
        addCard(Zone.HAND, playerA, "Island", 2);

        // Turn 1: cast Smoky Lounge using three Lotus Petals so no lands remain on turn 3
        activateManaAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}, Sacrifice", 3);
        setChoice(playerA, "Red"); // Lotus Petal 1
        setChoice(playerA, "Red"); // Lotus Petal 2
        setChoice(playerA, "Red"); // Lotus Petal 3
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Smoky Lounge");

        // Turn 3: Smoky Lounge adds {R}{R} at beginning of first main phase (only Room / unlock mana available)
        waitStackResolved(3, PhaseStep.PRECOMBAT_MAIN);
        checkPlayableAbility("cannot cast non-room", 3, PhaseStep.PRECOMBAT_MAIN, playerA, "Cast Raging Goblin", false);
        checkPlayableAbility("can cast room", 3, PhaseStep.PRECOMBAT_MAIN, playerA, "Cast Defaced Gallery", true);
        castSpell(3, PhaseStep.PRECOMBAT_MAIN, playerA, "Defaced Gallery");
        playLand(3, PhaseStep.POSTCOMBAT_MAIN, playerA, "Island");

        // Turn 5: play second Island and unlock Misty Salon ({3}{U}) using Smoky Lounge's {R}{R} + two Islands
        waitStackResolved(5, PhaseStep.PRECOMBAT_MAIN);
        playLand(5, PhaseStep.PRECOMBAT_MAIN, playerA, "Island");
        activateManaAbility(5, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Add {U}", 2);
        checkPlayableAbility("can unlock door", 5, PhaseStep.PRECOMBAT_MAIN, playerA, "{3}{U}: Unlock the right half.", true);
        activateAbility(5, PhaseStep.PRECOMBAT_MAIN, playerA, "{3}{U}: Unlock the right half.");

        setStrictChooseMode(true);
        setStopAt(5, PhaseStep.BEGIN_COMBAT);
        execute();

        assertHandCount(playerA, "Raging Goblin", 1);
        assertPermanentCount(playerA, "Smoky Lounge // Misty Salon", 1);
        assertPermanentCount(playerA, "Defaced Gallery", 1);
        // 3 unlocked doors: Smoky Lounge + Misty Salon + Defaced Gallery
        assertPermanentCount(playerA, "Spirit Token", 1);
        assertPowerToughness(playerA, "Spirit Token", 3, 3);
    }
}
