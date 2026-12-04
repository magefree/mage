package org.mage.test.cards.rules;

import mage.constants.CardType;
import mage.constants.PhaseStep;
import mage.constants.SubType;
import mage.constants.Zone;
import org.junit.Ignore;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestPlayerBase;

/**
 * 303.4b
 * The object or player an Aura is attached to is called enchanted. The Aura is attached to, or
 * "enchants," that object or player.
 * <p>
 * 603.6b
 * Continuous effects that modify characteristics of a permanent do so the moment the permanent is
 * on the battlefield (and not before then). The permanent is never on the battlefield with its
 * unmodified characteristics. Continuous effects don't apply before the permanent is on the
 * battlefield, however (see rule 603.6d).
 * <p>
 * 603.10.
 * Normally, objects that exist immediately after an event are checked to see if the event matched
 * any trigger conditions, and continuous effects that exist at that time are used to determine what
 * the trigger conditions are and what the objects involved in the event look like. However, some
 * triggered abilities are exceptions to this rule; the game "looks back in time" to determine if
 * those abilities trigger, using the existence of those abilities and the appearance of objects
 * immediately prior to the event.
 * <p>
 * 608.3c
 * If the object that's resolving is an Aura spell, it becomes a permanent and is put onto the
 * battlefield under the control of the spell's controller attached to the player or object it was
 * targeting.
 *
 * @author JayDi85
 */
public class AuraEnterAttachedTimingTest extends CardTestPlayerBase {

    @Test
    @Ignore("TODO: enable after blood moon problem fix, see #16889 and #4202")
    public void test_LoseAllAbilitiesAura_WitnessProtection() {
        // Enchant creature
        // Enchanted creature loses all abilities and is a green and white Citizen creature with base power and toughness 1/1 named Legitimate Businessperson.
        addCard(Zone.HAND, playerA, "Witness Protection"); // {U}
        addCard(Zone.BATTLEFIELD, playerA, "Island", 1);
        //
        // Eerie — Whenever an enchantment you control enters and whenever you fully unlock a Room, create a 1/1 red Gremlin creature token.
        addCard(Zone.BATTLEFIELD, playerA, "Gremlin Tamer");

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Witness Protection", "Gremlin Tamer");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertPowerToughness(playerA, "Legitimate Businessperson", 1, 1);
        assertPermanentCount(playerA, "Gremlin Token", 0);
    }

    @Test
    @Ignore("TODO: enable after blood moon problem fix, see #16889 and #4202")
    public void test_LoseAllAbilitiesAura_KenrithsTransformation() {
        // Enchant creature
        // When this Aura enters, draw a card.
        // Enchanted creature loses all abilities and is a green Elk creature with base power and toughness 3/3.
        addCard(Zone.HAND, playerA, "Kenrith's Transformation"); // {1}{G}
        addCard(Zone.BATTLEFIELD, playerA, "Forest", 2);
        //
        // Permanents entering don't cause abilities of permanents your opponents control to trigger.
        addCard(Zone.BATTLEFIELD, playerB, "Elesh Norn, Mother of Machines");

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Kenrith's Transformation", "Elesh Norn, Mother of Machines");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertPowerToughness(playerB, "Elesh Norn, Mother of Machines", 3, 3);
        assertHandCount(playerA, 1); // Kenrith's Transformation ETB trigger draws after removing Elesh Norn's abilities
    }

    @Test
    @Ignore("TODO: enable after blood moon problem fix, see #16889 and #4202")
    public void test_LoseAllAbilitiesAura_DarksteelMutation() {
        // Enchant creature
        // Enchanted creature is an Insect artifact creature with base power and toughness 0/1 and has indestructible, and it loses all other abilities, card types, and creature types.
        addCard(Zone.HAND, playerA, "Darksteel Mutation"); // {1}{W}
        addCard(Zone.BATTLEFIELD, playerA, "Plains", 2);
        //
        // Eerie — Whenever an enchantment you control enters and whenever you fully unlock a Room, create a 1/1 red Gremlin creature token.
        addCard(Zone.BATTLEFIELD, playerA, "Gremlin Tamer");

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Darksteel Mutation", "Gremlin Tamer");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertPowerToughness(playerA, "Gremlin Tamer", 0, 1);
        assertPermanentCount(playerA, "Gremlin Token", 0);
    }

    @Test
    @Ignore("TODO: enable after blood moon problem fix, see #16889 and #4202")
    public void test_LoseAllAbilitiesCurse_OverwhelmingSplendor() {
        // Enchant player
        // Creatures enchanted player controls lose all abilities and have base power and toughness 1/1.
        addCard(Zone.HAND, playerA, "Overwhelming Splendor"); // {6}{W}{W}
        addCard(Zone.BATTLEFIELD, playerA, "Plains", 8);
        //
        // Eerie — Whenever an enchantment you control enters and whenever you fully unlock a Room, create a 1/1 red Gremlin creature token.
        addCard(Zone.BATTLEFIELD, playerA, "Gremlin Tamer");

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Overwhelming Splendor", playerA);

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertPowerToughness(playerA, "Gremlin Tamer", 1, 1);
        assertPermanentCount(playerA, "Gremlin Token", 0);
    }

    @Test
    @Ignore("TODO: enable after blood moon problem fix, see #16889 and #4202")
    public void test_TypeChangingAuraOnAttachedTrigger_SongOfTheDryads() {
        // Enchant permanent
        // Enchanted permanent is a colorless Forest land.
        addCard(Zone.HAND, playerA, "Song of the Dryads"); // {2}{G}
        addCard(Zone.BATTLEFIELD, playerA, "Forest", 3);
        //
        // Whenever an Aura you control becomes attached to a nonland permanent an opponent controls with mana value less than or equal to that Aura's mana value, gain control of that permanent for as long as that Aura is attached to it.
        addCard(Zone.BATTLEFIELD, playerA, "Eriette, the Beguiler");
        addCard(Zone.BATTLEFIELD, playerB, "Grizzly Bears"); // 2/2, MV 2

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Song of the Dryads", "Grizzly Bears");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        // Grizzly Bears is immediately a Forest land, so Eriette's nonland attach trigger does not trigger
        assertType("Grizzly Bears", CardType.LAND, SubType.FOREST);
        assertPermanentCount(playerB, "Grizzly Bears", 1);
        assertPermanentCount(playerA, "Grizzly Bears", 0);
    }

    @Test
    @Ignore("TODO: enable after blood moon problem fix, see #16889 and #4202")
    public void test_PutOntoBattlefieldAttached_Retether() {
        // Return each Aura card from your graveyard to the battlefield. Only creatures can be enchanted this way.
        addCard(Zone.HAND, playerA, "Retether"); // {3}{W}
        addCard(Zone.BATTLEFIELD, playerA, "Plains", 4);
        //
        // Enchant creature
        // Enchanted creature loses all abilities and is a Toy artifact creature with base power and toughness 0/2 in addition to its other types.
        addCard(Zone.GRAVEYARD, playerA, "Unable to Scream");
        // Eerie — Whenever an enchantment you control enters and whenever you fully unlock a Room, create a 1/1 red Gremlin creature token.
        addCard(Zone.BATTLEFIELD, playerA, "Gremlin Tamer");

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Retether");
        setChoice(playerA, "Gremlin Tamer"); // choose creature to attach Unable to Scream to

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertAttachedTo(playerA, "Unable to Scream", "Gremlin Tamer", true);
        assertPowerToughness(playerA, "Gremlin Tamer", 0, 2);
        assertPermanentCount(playerA, "Gremlin Token", 0);
    }
}
