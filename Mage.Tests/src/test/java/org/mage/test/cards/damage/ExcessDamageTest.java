package org.mage.test.cards.damage;

import mage.constants.PhaseStep;
import mage.constants.Zone;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestPlayerBase;

import static org.mage.test.player.TestPlayer.CHOICE_SKIP;

/**
 * 120.4a
 * First, if an effect that’s causing damage to be dealt states that excess damage that would be
 * dealt to a permanent is dealt to another permanent or player instead, the damage event is
 * modified accordingly. If the first permanent is a creature, the excess damage is the amount of
 * damage in excess of what would be lethal damage, taking into account damage already marked on
 * the creature and damage from other sources that would be dealt at the same time. (See rule
 * 120.6.) Any amount of damage greater than 1 is excess damage if the source dealing that damage
 * to a creature has deathtouch. (See rule 702.2.) If the first permanent is a planeswalker, the
 * excess damage is the amount of damage in excess of that planeswalker’s loyalty, taking into
 * account damage from other sources that would be dealt at the same time. If the first permanent
 * is a battle, the excess damage is the amount of damage in excess of that battle’s defense,
 * taking into account damage from other sources that would be dealt at the same time. If the first
 * permanent has multiple card types from among the list of creature, planeswalker, and battle, the
 * excess damage is the greatest of the calculated amounts for each of the card types it has.
 * <p>
 * 120.4b
 * Second, damage is dealt, as modified by replacement and prevention effects that interact with
 * damage. (See rule 614, “Replacement Effects,” and rule 615, “Prevention Effects.”) Abilities
 * that trigger when damage is dealt trigger now and wait to be put on the stack.
 * <p>
 * 120.10
 * Some triggered abilities check whether a permanent has been dealt excess damage. These abilities
 * check after the permanent has been dealt damage by one or more sources. If those sources
 * together dealt an amount of damage to a creature greater than lethal damage, excess damage equal
 * to the difference was dealt to that creature. If those sources together dealt an amount of
 * damage to a planeswalker greater than that planeswalker’s loyalty before the damage was dealt,
 * excess damage equal to the difference was dealt to that planeswalker. If those sources together
 * dealt an amount of damage to a battle greater than that battle’s defense before the damage was
 * dealt, excess damage equal to the difference was dealt to that battle. If a permanent has
 * multiple card types from among the list of creature, planeswalker, and battle, the excess damage
 * dealt to that permanent is the greatest of the calculated amounts for each of the card types it
 * has.
 * <p>
 * 702.2e
 * If an object is no longer in the zone it’s expected to be in as an effect causes it to deal
 * damage, its last known information is used to determine whether it had deathtouch.
 *
 * @author TheElk801, JayDi85
 */
public class ExcessDamageTest extends CardTestPlayerBase {

    private static final String spill = "Flame Spill";
    private static final String bear = "Grizzly Bears";
    private static final String envoy = "Expedition Envoy";

    //Bonded Construct can’t attack alone.
    private static final String bondedConstruct = "Bonded Construct";

    // Spend only mana produced by creatures to cast this spell.
    private static final String myrSuperion = "Myr Superion";

    private static final String jab = "Flame Jab";
    private static final String spirit = "Pestilent Spirit";
    private static final String myr = "Darksteel Myr";
    private static final String gideon = "Gideon Jura";
    private static final String leyline = "Leyline of Punishment";
    private static final String bolt = "Lightning Bolt";
    private static final String aegar = "Aegar, the Freezing Flame";

    @Test
    public void testExcessDamageRegular() {
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 3);
        addCard(Zone.BATTLEFIELD, playerA, bear);
        addCard(Zone.HAND, playerA, spill);

        setStrictChooseMode(true);
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, spill, bear);

        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertGraveyardCount(playerA, bear, 1);
        assertPermanentCount(playerA, bear, 0);
        assertLife(playerA, 20 - 2);
    }

    @Test
    public void testExcessDamageAlreadyDamaged() {
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 4);
        addCard(Zone.BATTLEFIELD, playerA, bear);
        addCard(Zone.HAND, playerA, spill);
        addCard(Zone.HAND, playerA, jab);

        setStrictChooseMode(true);
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, jab, bear);
        castSpell(1, PhaseStep.POSTCOMBAT_MAIN, playerA, spill, bear);

        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertGraveyardCount(playerA, bear, 1);
        assertPermanentCount(playerA, bear, 0);
        assertLife(playerA, 20 - 3);
    }

    @Test
    public void testExcessDamageDeathtouch() {
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 3);
        addCard(Zone.BATTLEFIELD, playerA, bear);
        addCard(Zone.BATTLEFIELD, playerA, spirit);
        addCard(Zone.HAND, playerA, spill);

        setStrictChooseMode(true);
        castSpell(1, PhaseStep.POSTCOMBAT_MAIN, playerA, spill, bear);

        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertGraveyardCount(playerA, bear, 1);
        assertPermanentCount(playerA, bear, 0);
        assertLife(playerA, 20 - 3);
    }

    @Test
    public void testExcessDamageIndestructible() {
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 3);
        addCard(Zone.BATTLEFIELD, playerA, myr);
        addCard(Zone.HAND, playerA, spill);

        setStrictChooseMode(true);
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, spill, myr);

        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertGraveyardCount(playerA, myr, 0);
        assertPermanentCount(playerA, myr, 1);
        assertLife(playerA, 20 - 3);
    }

    @Test
    public void testExcessDamagePlaneswalker() {
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 4);
        addCard(Zone.BATTLEFIELD, playerA, gideon);
        addCard(Zone.BATTLEFIELD, playerA, leyline);
        addCard(Zone.HAND, playerA, spill);
        addCard(Zone.HAND, playerA, bolt);

        setStrictChooseMode(true);
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, bolt, gideon, true);
        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "0:");

        castSpell(1, PhaseStep.POSTCOMBAT_MAIN, playerA, spill, gideon);

        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertGraveyardCount(playerA, gideon, 1);
        assertPermanentCount(playerA, gideon, 0);
        assertLife(playerA, 20 - 1);
    }

    @Test
    public void testAegarTheFreezingFlame() {
        addCard(Zone.BATTLEFIELD, playerA, "Mountain");
        addCard(Zone.BATTLEFIELD, playerA, aegar);
        addCard(Zone.HAND, playerA, bolt);
        addCard(Zone.BATTLEFIELD, playerB, bear);

        setStrictChooseMode(true);
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, bolt, bear);

        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertHandCount(playerA, 1);
        assertGraveyardCount(playerA, bolt, 1);
        assertGraveyardCount(playerB, bear, 1);
    }

    @Test
    public void testAegarTheFreezingFlameMultiDamage() {

        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 1);

        addCard(Zone.BATTLEFIELD, playerA, aegar);
        addCard(Zone.BATTLEFIELD, playerA, bear);
        addCard(Zone.BATTLEFIELD, playerA, envoy);
        addCard(Zone.BATTLEFIELD, playerA, bondedConstruct);
        addCard(Zone.HAND, playerA, bolt);

        addCard(Zone.BATTLEFIELD, playerB, myrSuperion);

        castSpell(2, PhaseStep.PRECOMBAT_MAIN, playerA, bolt, myrSuperion, true);

        attack(2, playerB, myrSuperion, playerA);
        block(2, playerA, bear, myrSuperion);
        block(2, playerA, envoy, myrSuperion);
        block(2, playerA, bondedConstruct, myrSuperion);
        setChoice(playerB, CHOICE_SKIP); // Assign default damage

        setStrictChooseMode(true);
        setStopAt(2, PhaseStep.END_TURN);
        execute();

        // Excess damage was dealt by the total of 3 blocking creatures, 2 of which each dealt more than lethal damage,
        // but Aegar's ability should only trigger once
        assertHandCount(playerA, 1);
    }

    @Test
    public void testMagmaticGalleon() {
        String mg = "Magmatic Galleon";
        // Whenever one or more creatures your opponents control are dealt excess noncombat damage, create a Treasure token.

        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 4);
        addCard(Zone.BATTLEFIELD, playerA, mg);
        addCard(Zone.HAND, playerA, "Storm's Wrath"); // 4 damage to each creature and each planeswalker
        addCard(Zone.BATTLEFIELD, playerB, bear, 2);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Storm's Wrath");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertPermanentCount(playerA, "Treasure Token", 1);
        assertGraveyardCount(playerB, bear, 2);
    }

    @Test
    public void test_ExcessDamage_LacerateFlesh() {
        // Lacerate Flesh ruling:
        // A creature has been dealt excess damage if Lacerate Flesh deals more damage to it than
        // the minimum amount of damage required to be lethal damage. In most cases, this means
        // damage greater than the creature's toughness, but take into account any damage that was
        // already dealt to it that turn.
        // (2021-11-19)
        //
        // Lacerate Flesh deals 4 damage to target creature. Create a number of Blood tokens equal
        // to the amount of excess damage dealt to that creature this way.
        addCard(Zone.HAND, playerA, "Lacerate Flesh"); // {4}{R}
        // {T}: Add {R}.
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 5);
        //
        // Whenever a creature or planeswalker an opponent controls is dealt excess noncombat
        // damage, Toralf, God of Fury deals damage equal to the excess to any target other than
        // that permanent.
        addCard(Zone.BATTLEFIELD, playerA, "Toralf, God of Fury"); // 5/4
        // 2/2
        addCard(Zone.BATTLEFIELD, playerB, "Grizzly Bears");

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Lacerate Flesh", "Grizzly Bears");
        addTarget(playerA, playerB); // Toralf's excess damage target

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertGraveyardCount(playerB, "Grizzly Bears", 1);
        assertPermanentCount(playerA, "Blood Token", 2);
        assertLife(playerB, 20 - 2);
    }

    @Test
    public void test_ExcessDamageAndDeathtouch_LacerateFlesh() {
        // Lacerate Flesh ruling:
        // A creature has been dealt excess damage if Lacerate Flesh deals more damage to it than
        // the minimum amount of damage required to be lethal damage. In most cases, this means
        // damage greater than the creature's toughness, but take into account any damage that was
        // already dealt to it that turn.
        // (2021-11-19)
        //
        // Lacerate Flesh deals 4 damage to target creature. Create a number of Blood tokens equal
        // to the amount of excess damage dealt to that creature this way.
        addCard(Zone.HAND, playerA, "Lacerate Flesh"); // {4}{R}
        // {T}: Add {R}.
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 5);
        //
        // Instant and sorcery spells you control have deathtouch.
        addCard(Zone.BATTLEFIELD, playerA, "Pestilent Spirit"); // 3/2
        // Whenever a creature or planeswalker an opponent controls is dealt excess noncombat
        // damage, Toralf, God of Fury deals damage equal to the excess to any target other than
        // that permanent.
        addCard(Zone.BATTLEFIELD, playerA, "Toralf, God of Fury"); // 5/4
        // 2/2
        addCard(Zone.BATTLEFIELD, playerB, "Grizzly Bears");

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Lacerate Flesh", "Grizzly Bears");
        addTarget(playerA, playerB); // Toralf's excess damage target

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertGraveyardCount(playerB, "Grizzly Bears", 1);
        assertPermanentCount(playerA, "Blood Token", 3);
        assertLife(playerB, 20 - 3);
    }

    @Test
    public void test_ExcessDamageAndDeathtouchAndLifelink_ContestOfClaws() {
        // Contest of Claws ruling:
        // Excess damage has been dealt to a creature if the damage dealt to it is greater than
        // lethal damage. Usually, this means damage greater than its toughness, although damage
        // already marked on the creature is taken into account.
        // (2023-11-10)
        //
        // Target creature you control deals damage equal to its power to another target creature.
        // If excess damage was dealt this way, discover X, where X is that excess damage.
        addCard(Zone.HAND, playerA, "Contest of Claws"); // {1}{G}
        // {T}: Add {G}.
        addCard(Zone.BATTLEFIELD, playerA, "Forest", 2);
        //
        // Deathtouch, lifelink
        addCard(Zone.BATTLEFIELD, playerA, "Gifted Aetherborn"); // 2/3
        // 2/2
        addCard(Zone.BATTLEFIELD, playerB, "Grizzly Bears");
        skipInitShuffling();
        // 2/1, mana value 1
        addCard(Zone.LIBRARY, playerA, "Elite Vanguard"); // top card for discover 1

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Contest of Claws", "Gifted Aetherborn^Grizzly Bears");
        setChoice(playerA, false); // put discovered Elite Vanguard into hand

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertGraveyardCount(playerB, "Grizzly Bears", 1);
        assertLife(playerA, 20 + 2);
        assertHandCount(playerA, "Elite Vanguard", 1);
    }

    @Test
    public void test_ExcessDamageAndAllPrevented_ContestOfClaws() {
        // Contest of Claws ruling:
        // Excess damage has been dealt to a creature if the damage dealt to it is greater than
        // lethal damage. Usually, this means damage greater than its toughness, although damage
        // already marked on the creature is taken into account.
        // (2023-11-10)
        //
        // Target creature you control deals damage equal to its power to another target creature.
        // If excess damage was dealt this way, discover X, where X is that excess damage.
        addCard(Zone.HAND, playerA, "Contest of Claws"); // {1}{G}
        // {T}: Add {G}.
        addCard(Zone.BATTLEFIELD, playerA, "Forest", 2);
        //
        // Deathtouch, lifelink
        addCard(Zone.BATTLEFIELD, playerA, "Gifted Aetherborn"); // 2/3
        // 2/2
        addCard(Zone.BATTLEFIELD, playerB, "Grizzly Bears");
        // Prevent all noncombat damage that would be dealt to creatures you control.
        addCard(Zone.BATTLEFIELD, playerB, "Mark of Asylum");
        skipInitShuffling();
        // 2/1, mana value 1
        addCard(Zone.LIBRARY, playerA, "Elite Vanguard");

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Contest of Claws", "Gifted Aetherborn^Grizzly Bears");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertPermanentCount(playerB, "Grizzly Bears", 1);
        assertLife(playerA, 20);
        assertHandCount(playerA, "Elite Vanguard", 0);
        assertLibraryCount(playerA, "Elite Vanguard", 1);
    }

    @Test
    public void test_ExcessDamageAndPartiallyPrevented_ContestOfClaws() {
        // Contest of Claws ruling:
        // Excess damage has been dealt to a creature if the damage dealt to it is greater than
        // lethal damage. Usually, this means damage greater than its toughness, although damage
        // already marked on the creature is taken into account.
        // (2023-11-10)
        //
        // Target creature you control deals damage equal to its power to another target creature.
        // If excess damage was dealt this way, discover X, where X is that excess damage.
        addCard(Zone.HAND, playerA, "Contest of Claws"); // {1}{G}
        // {T}: Add {G}.
        addCard(Zone.BATTLEFIELD, playerA, "Forest", 2);
        //
        // Deathtouch, lifelink
        addCard(Zone.BATTLEFIELD, playerA, "Gifted Aetherborn"); // 2/3
        // 2/2
        addCard(Zone.BATTLEFIELD, playerB, "Grizzly Bears");
        // Prevent the next 1 damage that would be dealt to any target this turn. Draw a card.
        addCard(Zone.HAND, playerB, "Bandage"); // {W}
        // {T}: Add {W}.
        addCard(Zone.BATTLEFIELD, playerB, "Plains", 1);
        skipInitShuffling();
        // 2/1, mana value 1
        addCard(Zone.LIBRARY, playerA, "Elite Vanguard");

        castSpell(1, PhaseStep.UPKEEP, playerB, "Bandage", "Grizzly Bears");

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Contest of Claws", "Gifted Aetherborn^Grizzly Bears");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertGraveyardCount(playerB, "Grizzly Bears", 1);
        assertLife(playerA, 20 + 1);
        assertHandCount(playerA, "Elite Vanguard", 0);
        assertLibraryCount(playerA, "Elite Vanguard", 1);
    }

    @Test
    public void test_ExcessDamageAndPartiallyPrevented_LacerateFlesh() {
        // Lacerate Flesh ruling:
        // A creature has been dealt excess damage if Lacerate Flesh deals more damage to it than
        // the minimum amount of damage required to be lethal damage. In most cases, this means
        // damage greater than the creature's toughness, but take into account any damage that was
        // already dealt to it that turn.
        // (2021-11-19)
        //
        // Lacerate Flesh deals 4 damage to target creature. Create a number of Blood tokens equal
        // to the amount of excess damage dealt to that creature this way.
        addCard(Zone.HAND, playerA, "Lacerate Flesh"); // {4}{R}
        // {T}: Add {R}.
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 5);
        //
        // 2/2
        addCard(Zone.BATTLEFIELD, playerB, "Grizzly Bears");
        // Prevent the next 1 damage that would be dealt to any target this turn. Draw a card.
        addCard(Zone.HAND, playerB, "Bandage"); // {W}
        // {T}: Add {W}.
        addCard(Zone.BATTLEFIELD, playerB, "Plains", 1);

        castSpell(1, PhaseStep.UPKEEP, playerB, "Bandage", "Grizzly Bears");

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Lacerate Flesh", "Grizzly Bears");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertGraveyardCount(playerB, "Grizzly Bears", 1);
        assertPermanentCount(playerA, "Blood Token", 1);
    }

    @Test
    public void test_ExcessDamageAndDoubled_LacerateFlesh() {
        // Lacerate Flesh ruling:
        // A creature has been dealt excess damage if Lacerate Flesh deals more damage to it than
        // the minimum amount of damage required to be lethal damage. In most cases, this means
        // damage greater than the creature's toughness, but take into account any damage that was
        // already dealt to it that turn.
        // (2021-11-19)
        //
        // Lacerate Flesh deals 4 damage to target creature. Create a number of Blood tokens equal
        // to the amount of excess damage dealt to that creature this way.
        addCard(Zone.HAND, playerA, "Lacerate Flesh"); // {4}{R}
        // {T}: Add {R}.
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 5);
        //
        // If a source you control would deal damage to a permanent or player, it deals double that
        // damage to that permanent or player instead.
        addCard(Zone.BATTLEFIELD, playerA, "Angrath's Marauders"); // 4/4
        // 2/2
        addCard(Zone.BATTLEFIELD, playerB, "Grizzly Bears");

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Lacerate Flesh", "Grizzly Bears");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertGraveyardCount(playerB, "Grizzly Bears", 1);
        assertPermanentCount(playerA, "Blood Token", 6);
    }

    @Test
    public void test_ExcessDamageAndAlreadyLethalAndAllPrevented_LacerateFlesh() {
        // Lacerate Flesh deals 4 damage to target creature. Create a number of Blood tokens equal
        // to the amount of excess damage dealt to that creature this way.
        addCard(Zone.HAND, playerA, "Lacerate Flesh"); // {4}{R}
        // {T}: Add {R}.
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 5);
        // Flame Jab deals 1 damage to any target.
        addCard(Zone.HAND, playerA, "Flame Jab"); // {R}
        // {T}: Add {R}.
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 1);
        //
        // Indestructible
        addCard(Zone.BATTLEFIELD, playerB, "Darksteel Myr"); // 0/1
        // Prevent all damage that would be dealt to you and creatures you control this turn.
        addCard(Zone.HAND, playerB, "Safe Passage"); // {2}{W}
        // {T}: Add {W}.
        addCard(Zone.BATTLEFIELD, playerB, "Plains", 3);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Flame Jab", "Darksteel Myr");

        castSpell(1, PhaseStep.POSTCOMBAT_MAIN, playerB, "Safe Passage");

        castSpell(1, PhaseStep.POSTCOMBAT_MAIN, playerA, "Lacerate Flesh", "Darksteel Myr");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertPermanentCount(playerB, "Darksteel Myr", 1);
        assertPermanentCount(playerA, "Blood Token", 0);
    }

    @Test
    public void test_ExcessDamageAndDoubled_BolgOfTheNorth() {
        // When Bolg enters, you may sacrifice another creature. When you do, Bolg deals damage
        // equal to that creature's power to another target creature. If excess damage was dealt
        // this way, amass Goblins X, where X is that excess damage.
        addCard(Zone.HAND, playerA, "Bolg of the North"); // {3}{B}{R}
        // {T}: Add {B}.
        addCard(Zone.BATTLEFIELD, playerA, "Swamp", 3);
        // {T}: Add {R}.
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 2);
        //
        // 3/3
        addCard(Zone.BATTLEFIELD, playerA, "Hill Giant");
        // If a source you control would deal damage to a permanent or player, it deals double that
        // damage to that permanent or player instead.
        addCard(Zone.BATTLEFIELD, playerA, "Angrath's Marauders"); // 4/4
        // 2/2
        addCard(Zone.BATTLEFIELD, playerB, "Grizzly Bears");

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Bolg of the North");
        setChoice(playerA, true); // sacrifice another creature
        setChoice(playerA, "Hill Giant"); // sacrifice Hill Giant (power 3)
        addTarget(playerA, "Grizzly Bears"); // reflexive trigger target

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertGraveyardCount(playerA, "Hill Giant", 1);
        assertGraveyardCount(playerB, "Grizzly Bears", 1);
        assertPowerToughness(playerA, "Goblin Army Token", 4, 4);
    }

    @Test
    public void test_ExcessDamageInsteadAndDeathtouchLeftBattlefield_RavenousTyrannosaurus() {
        // Whenever this creature attacks, it deals damage equal to its power to up to one other
        // target creature. Excess damage is dealt to that creature's controller instead.
        addCard(Zone.BATTLEFIELD, playerA, "Ravenous Tyrannosaurus"); // 6/6
        // Equipped creature has deathtouch and lifelink. Equip {2}
        addCard(Zone.BATTLEFIELD, playerA, "Basilisk Collar");
        // {T}: Add {R}.
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 2);
        //
        // 3/3
        addCard(Zone.BATTLEFIELD, playerB, "Hill Giant");
        // Destroy target creature.
        addCard(Zone.HAND, playerB, "Murder"); // {1}{B}{B}
        // {T}: Add {B}.
        addCard(Zone.BATTLEFIELD, playerB, "Swamp", 3);

        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Equip {2}", "Ravenous Tyrannosaurus");

        attack(1, playerA, "Ravenous Tyrannosaurus", playerB);
        addTarget(playerA, "Hill Giant"); // attack trigger target
        castSpell(1, PhaseStep.DECLARE_ATTACKERS, playerB, "Murder", "Ravenous Tyrannosaurus");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        assertGraveyardCount(playerA, "Ravenous Tyrannosaurus", 1);
        assertGraveyardCount(playerB, "Hill Giant", 1);
        assertLife(playerA, 20 + 6);
        assertLife(playerB, 20 - 5);
    }

    @Test
    public void test_ExcessDamageInsteadAndPartiallyPrevented_FlameSpill() {
        // Flame Spill rulings:
        // Excess damage caused by a spell or ability is similar to how combat damage from a
        // creature with trample is handled. Start with the amount of damage being dealt to the
        // creature and determine what is “lethal.” This is the creature’s toughness minus the
        // amount of damage that it already has marked on it, but ignoring any replacement or
        // prevention effects that will modify this damage. Also ignore whether the creature has an
        // ability such as indestructible that will result in it not being destroyed by this damage.
        // (2020-04-17)
        // Once you’ve determined how much damage is excess, Flame Spill simultaneously deals
        // damage to the creature and to its controller. This damage may be modified by replacement
        // or prevention effects.
        // (2020-04-17)
        //
        // Flame Spill deals 4 damage to target creature. Excess damage is dealt to that creature's
        // controller instead.
        addCard(Zone.HAND, playerA, "Flame Spill"); // {2}{R}
        // {T}: Add {R}.
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 3);
        //
        // 2/2
        addCard(Zone.BATTLEFIELD, playerB, "Grizzly Bears");
        // Prevent the next 1 damage that would be dealt to any target this turn. Draw a card.
        addCard(Zone.HAND, playerB, "Bandage"); // {W}
        // {T}: Add {W}.
        addCard(Zone.BATTLEFIELD, playerB, "Plains", 1);

        castSpell(1, PhaseStep.UPKEEP, playerB, "Bandage", "Grizzly Bears");

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Flame Spill", "Grizzly Bears");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertPermanentCount(playerB, "Grizzly Bears", 1);
        assertDamageReceived(playerB, "Grizzly Bears", 1);
        assertLife(playerB, 20 - 2);
    }

    @Test
    public void test_ExcessDamageInsteadAndDoubled_FlameSpill() {
        // Flame Spill rulings:
        // Excess damage caused by a spell or ability is similar to how combat damage from a
        // creature with trample is handled. Start with the amount of damage being dealt to the
        // creature and determine what is “lethal.” This is the creature’s toughness minus the
        // amount of damage that it already has marked on it, but ignoring any replacement or
        // prevention effects that will modify this damage. Also ignore whether the creature has an
        // ability such as indestructible that will result in it not being destroyed by this damage.
        // (2020-04-17)
        // Once you’ve determined how much damage is excess, Flame Spill simultaneously deals
        // damage to the creature and to its controller. This damage may be modified by replacement
        // or prevention effects.
        // (2020-04-17)
        //
        // Flame Spill deals 4 damage to target creature. Excess damage is dealt to that creature's
        // controller instead.
        addCard(Zone.HAND, playerA, "Flame Spill"); // {2}{R}
        // {T}: Add {R}.
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 3);
        //
        // If a source you control would deal damage to a permanent or player, it deals double that
        // damage to that permanent or player instead.
        addCard(Zone.BATTLEFIELD, playerA, "Angrath's Marauders"); // 4/4
        // 2/2
        addCard(Zone.BATTLEFIELD, playerB, "Grizzly Bears");

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Flame Spill", "Grizzly Bears");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertGraveyardCount(playerB, "Grizzly Bears", 1);
        assertLife(playerB, 20 - 4);
    }

    @Test
    public void test_ExcessDamageInsteadAndTrampleAndDeathtouch_RamThrough() {
        // Ram Through ruling:
        // If the target creature you control has deathtouch, 1 damage from it is lethal.
        // (2020-04-17)
        //
        // Target creature you control deals damage equal to its power to target creature you don't
        // control. If the creature you control has trample, excess damage is dealt to that
        // creature's controller instead.
        addCard(Zone.HAND, playerA, "Ram Through"); // {1}{G}
        // {T}: Add {G}.
        addCard(Zone.BATTLEFIELD, playerA, "Forest", 2);
        // Enchanted creature gets +2/+0 and has trample.
        addCard(Zone.HAND, playerA, "Rancor"); // {G}
        // {T}: Add {G}.
        addCard(Zone.BATTLEFIELD, playerA, "Forest", 1);
        //
        // Deathtouch, lifelink
        addCard(Zone.BATTLEFIELD, playerA, "Gifted Aetherborn"); // 2/3
        // 3/3
        addCard(Zone.BATTLEFIELD, playerB, "Hill Giant");

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Rancor", "Gifted Aetherborn");
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Ram Through", "Gifted Aetherborn^Hill Giant");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertGraveyardCount(playerB, "Hill Giant", 1);
        assertLife(playerA, 20 + 4);
        assertLife(playerB, 20 - 3);
    }

    @Test
    public void test_ExcessDamageInstead_MegatronDestructiveForce() {
        // Megatron, Tyrant // Megatron, Destructive Force ruling:
        // Once you've determined that there would be excess damage and how much damage is excess,
        // Megatron simultaneously deals damage to the creature and to that creature's controller,
        // then converts. The damage may be modified by replacement or prevention effects.
        // (2022-10-14)
        //
        // Front: At the beginning of your postcombat main phase, you may convert Megatron.
        // Back: Living metal; Whenever Megatron attacks, you may sacrifice another artifact. When
        // you do, Megatron deals damage equal to the sacrificed artifact's mana value to target
        // creature. If excess damage would be dealt to that creature this way, instead that damage
        // is dealt to that creature's controller and you convert Megatron.
        addCard(Zone.BATTLEFIELD, playerA, "Megatron, Tyrant"); // 7/5 // 4/5
        // Mana value 4
        addCard(Zone.BATTLEFIELD, playerA, "Hedron Archive");
        //
        // 2/2
        addCard(Zone.BATTLEFIELD, playerB, "Grizzly Bears");

        // Turn 1 postcombat main: convert to Megatron, Destructive Force
        setChoice(playerA, true); // convert Megatron

        // Turn 3 combat: attack with Megatron, Destructive Force (living metal)
        attack(3, playerA, "Megatron, Destructive Force", playerB);
        setChoice(playerA, "Hedron Archive"); // sacrifice Hedron Archive (MV 4)
        addTarget(playerA, "Grizzly Bears"); // reflexive trigger target

        setStrictChooseMode(true);
        setStopAt(3, PhaseStep.COMBAT_DAMAGE);
        execute();

        assertGraveyardCount(playerA, "Hedron Archive", 1);
        assertGraveyardCount(playerB, "Grizzly Bears", 1);
        assertPermanentCount(playerA, "Megatron, Tyrant", 1);
        assertLife(playerB, 20 - 2 - 7); // 2 excess damage + 7 combat damage as Megatron, Tyrant
    }

    @Test
    public void test_ExcessDamageInsteadAndNoExcess_MegatronDestructiveForce() {
        // Front: At the beginning of your postcombat main phase, you may convert Megatron.
        // Back: Living metal; Whenever Megatron attacks, you may sacrifice another artifact. When
        // you do, Megatron deals damage equal to the sacrificed artifact's mana value to target
        // creature. If excess damage would be dealt to that creature this way, instead that damage
        // is dealt to that creature's controller and you convert Megatron.
        addCard(Zone.BATTLEFIELD, playerA, "Megatron, Tyrant"); // 7/5 // 4/5
        // Mana value 2
        addCard(Zone.BATTLEFIELD, playerA, "Arcane Signet");
        //
        // 3/3
        addCard(Zone.BATTLEFIELD, playerB, "Hill Giant");

        // Turn 1 postcombat main: convert to Megatron, Destructive Force
        setChoice(playerA, true); // convert Megatron

        // Turn 3 combat: attack with Megatron, Destructive Force (living metal)
        attack(3, playerA, "Megatron, Destructive Force", playerB);
        setChoice(playerA, "Arcane Signet"); // sacrifice Arcane Signet (MV 2)
        addTarget(playerA, "Hill Giant"); // reflexive trigger target

        setStrictChooseMode(true);
        setStopAt(3, PhaseStep.COMBAT_DAMAGE);
        execute();

        assertGraveyardCount(playerA, "Arcane Signet", 1);
        assertPermanentCount(playerB, "Hill Giant", 1);
        assertDamageReceived(playerB, "Hill Giant", 2);
        assertPermanentCount(playerA, "Megatron, Destructive Force", 1);
        assertLife(playerB, 20 - 4); // 0 excess damage + 4 combat damage as Megatron, Destructive Force
    }
}
