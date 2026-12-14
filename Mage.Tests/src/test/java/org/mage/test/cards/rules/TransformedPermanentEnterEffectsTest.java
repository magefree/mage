package org.mage.test.cards.rules;

import mage.ObjectColor;
import mage.abilities.keyword.DeathtouchAbility;
import mage.abilities.keyword.HasteAbility;
import mage.abilities.keyword.HexproofAbility;
import mage.abilities.keyword.IndestructibleAbility;
import mage.abilities.keyword.MenaceAbility;
import mage.constants.PhaseStep;
import mage.constants.Zone;
import mage.counters.CounterType;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestPlayerBase;

/**
 * 702.145b
 * Daybound is found on the front faces of some double-faced cards and represents three static
 * abilities. “Daybound” means “If it is night and this permanent is represented by a double-faced
 * card, it enters transformed,” “As it becomes night, if this permanent is front face up,
 * transform it,” and “This permanent can’t transform except due to its daybound ability.” See
 * rule 732, “Day and Night.”
 * <p>
 * 709.5d
 * A permanent with a shared type line is given the “left half unlocked” designation as it enters
 * the battlefield if its left half was cast as a spell. It is given the “right half unlocked”
 * designation as it enters the battlefield if its right half was a cast as a spell. If it’s
 * entering the battlefield and neither half was cast as a spell, it enters with neither unlocked
 * designation.
 *
 * @author JayDi85
 */
public class TransformedPermanentEnterEffectsTest extends CardTestPlayerBase {

    @Test
    public void test_PutDayboundAtNight_AnimateDead() {
        // Animate Dead ruling:
        // Animate Dead is an Aura, albeit with an unusual enchant ability. You target a creature card in
        // a graveyard when you cast it. It enters the battlefield attached to that card. Then it returns
        // that card to the battlefield, and attaches itself to the card again (since the card is a new
        // object on the battlefield). Animate Dead itself never moves into a graveyard during this
        // process.
        // (2016-06-08)

        currentGame.setDaytime(false);
        // Enchant creature card in a graveyard.
        // Return enchanted creature card to the battlefield under your control and attach this Aura to it.
        // When this Aura leaves the battlefield, that creature's controller sacrifices it.
        // Enchanted creature gets -1/-0.
        addCard(Zone.HAND, playerA, "Animate Dead"); // {1}{B}
        addCard(Zone.BATTLEFIELD, playerA, "Swamp", 2);
        //
        // Front face: Tavern Ruffian — Daybound.
        // Back face: Tavern Smasher (6/5) — Nightbound.
        addCard(Zone.GRAVEYARD, playerA, "Tavern Ruffian");
        //
        // Destroy target artifact or enchantment.
        addCard(Zone.HAND, playerB, "Disenchant"); // {1}{W}
        addCard(Zone.BATTLEFIELD, playerB, "Plains", 2);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Animate Dead", "Tavern Ruffian");
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);
        checkPermanentCount("attached after reanimation", 1, PhaseStep.PRECOMBAT_MAIN, playerA, "Animate Dead", 1);
        checkPT("debuffed while enchanted", 1, PhaseStep.PRECOMBAT_MAIN, playerA, "Tavern Smasher", 6 - 1, 5);

        castSpell(1, PhaseStep.POSTCOMBAT_MAIN, playerB, "Disenchant", "Animate Dead");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertGraveyardCount(playerA, "Animate Dead", 1);
        assertPermanentCount(playerA, "Tavern Smasher", 0);
        assertGraveyardCount(playerA, "Tavern Ruffian", 1);
    }

    @Test
    public void test_PutDayboundAtNight_BondOfRevival() {
        // Tavern Ruffian ruling:
        // If it is night, permanents with daybound that enter the battlefield without being cast will
        // enter with their nightbound faces up.
        // (2021-09-24)

        currentGame.setDaytime(false);
        // Return target creature card from your graveyard to the battlefield. It gains haste until your
        // next turn.
        addCard(Zone.HAND, playerA, "Bond of Revival"); // {4}{B}
        addCard(Zone.BATTLEFIELD, playerA, "Swamp", 5);
        //
        // Front face: Tavern Ruffian — Daybound.
        // Back face: Tavern Smasher — Nightbound.
        addCard(Zone.GRAVEYARD, playerA, "Tavern Ruffian");

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Bond of Revival", "Tavern Ruffian");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertPermanentCount(playerA, "Tavern Smasher", 1);
        assertAbility(playerA, "Tavern Smasher", HasteAbility.getInstance(), true);
    }

    @Test
    public void test_PutDayboundAtNight_ApprenticeNecromancer() {
        // Tavern Ruffian ruling:
        // If it is night, permanents with daybound that enter the battlefield without being cast will
        // enter with their nightbound faces up.
        // (2021-09-24)

        currentGame.setDaytime(false);
        // {B}, {T}, Sacrifice this creature: Return target creature card from your graveyard to the
        // battlefield. That creature gains haste. At the beginning of the next end step, sacrifice it.
        addCard(Zone.BATTLEFIELD, playerA, "Apprentice Necromancer");
        addCard(Zone.BATTLEFIELD, playerA, "Swamp", 1);
        //
        // Front face: Tavern Ruffian — Daybound.
        // Back face: Tavern Smasher — Nightbound.
        addCard(Zone.GRAVEYARD, playerA, "Tavern Ruffian");

        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{B}, {T}, Sacrifice", "Tavern Ruffian");
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);
        checkAbility("gains haste immediately", 1, PhaseStep.PRECOMBAT_MAIN, playerA, "Tavern Smasher", HasteAbility.class, true);

        setStrictChooseMode(true);
        setStopAt(2, PhaseStep.UPKEEP);
        execute();

        assertPermanentCount(playerA, "Tavern Smasher", 0);
        assertGraveyardCount(playerA, "Tavern Ruffian", 1);
    }

    @Test
    public void test_PutDayboundAtNight_SneakAttack() {
        // Tavern Ruffian ruling:
        // If it is night, permanents with daybound that enter the battlefield without being cast will
        // enter with their nightbound faces up.
        // (2021-09-24)

        currentGame.setDaytime(false);
        // {R}: You may put a creature card from your hand onto the battlefield. That creature gains haste.
        // Sacrifice the creature at the beginning of the next end step.
        addCard(Zone.BATTLEFIELD, playerA, "Sneak Attack");
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 1);
        //
        // Front face: Tavern Ruffian — Daybound.
        // Back face: Tavern Smasher — Nightbound.
        addCard(Zone.HAND, playerA, "Tavern Ruffian");

        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{R}: You may put");
        setChoice(playerA, "Tavern Ruffian"); // creature card to put onto the battlefield
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);
        checkAbility("gains haste immediately", 1, PhaseStep.PRECOMBAT_MAIN, playerA, "Tavern Smasher", HasteAbility.class, true);

        setStrictChooseMode(true);
        setStopAt(2, PhaseStep.UPKEEP);
        execute();

        assertPermanentCount(playerA, "Tavern Smasher", 0);
        assertGraveyardCount(playerA, "Tavern Ruffian", 1);
    }

    @Test
    public void test_PutDayboundAtNight_WinotaJoinerOfForces() {
        // Tavern Ruffian ruling:
        // If it is night, permanents with daybound that enter the battlefield without being cast will
        // enter with their nightbound faces up.
        // (2021-09-24)

        currentGame.setDaytime(false);
        removeAllCardsFromLibrary(playerA);
        // Whenever a non-Human creature you control attacks, look at the top six cards of your library.
        // You may put a Human creature card from among them onto the battlefield tapped and attacking.
        // It gains indestructible until end of turn.
        addCard(Zone.BATTLEFIELD, playerA, "Winota, Joiner of Forces");
        //
        // Non-Human attacker (2/2)
        addCard(Zone.BATTLEFIELD, playerA, "Grizzly Bears");
        //
        // Front face: Tavern Ruffian (Human Warrior Werewolf) — Daybound.
        // Back face: Tavern Smasher (6/5 Werewolf) — Nightbound.
        addCard(Zone.LIBRARY, playerA, "Tavern Ruffian");

        attack(1, playerA, "Grizzly Bears", playerB);
        setChoice(playerA, "Tavern Ruffian"); // Human creature card to put onto the battlefield

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        assertPermanentCount(playerA, "Tavern Smasher", 1);
        assertTapped("Tavern Smasher", true);
        assertAbility(playerA, "Tavern Smasher", IndestructibleAbility.getInstance(), true);
        assertLife(playerB, 20 - 2 - 6);
    }

    @Test
    public void test_PutDayboundAtNight_CallOfTheDeathDweller() {
        // Call of the Death-Dweller ruling:
        // You could target a single creature card with Call of the Death-Dweller. In this case, you’ll
        // put both counters on that creature.
        // (2020-04-17)

        currentGame.setDaytime(false);
        // Return up to two target creature cards with total mana value 3 or less from your graveyard to
        // the battlefield. Put a deathtouch counter on either of them. Then put a menace counter on
        // either of them.
        addCard(Zone.HAND, playerA, "Call of the Death-Dweller"); // {2}{B}
        addCard(Zone.BATTLEFIELD, playerA, "Swamp", 3);
        //
        // Front face: Reckless Stormseeker (mana value 3) — Daybound.
        // Back face: Storm-Charged Slasher — Nightbound.
        addCard(Zone.GRAVEYARD, playerA, "Reckless Stormseeker");

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Call of the Death-Dweller", "Reckless Stormseeker");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.PRECOMBAT_MAIN);
        execute();

        assertPermanentCount(playerA, "Storm-Charged Slasher", 1);
        assertCounterCount(playerA, "Storm-Charged Slasher", CounterType.DEATHTOUCH, 1);
        assertCounterCount(playerA, "Storm-Charged Slasher", CounterType.MENACE, 1);
        assertAbility(playerA, "Storm-Charged Slasher", DeathtouchAbility.getInstance(), true);
        assertAbility(playerA, "Storm-Charged Slasher", new MenaceAbility(), true);
    }

    @Test
    public void test_FlickerDayboundAtNight_EssenceFlux() {
        // Essence Flux ruling:
        // Essence Flux checks whether the creature is a Spirit after it has returned from exile.
        // (2016-04-08)

        currentGame.setDaytime(false);
        // Exile target creature you control, then return that card to the battlefield under its owner's
        // control. If it's a Spirit, put a +1/+1 counter on it.
        addCard(Zone.HAND, playerA, "Essence Flux"); // {U}
        addCard(Zone.BATTLEFIELD, playerA, "Island", 1);
        //
        // Creatures you control are every creature type.
        addCard(Zone.BATTLEFIELD, playerA, "Maskwood Nexus");
        //
        // Front face: Tavern Ruffian — Daybound.
        // Back face: Tavern Smasher (6/5) — Nightbound.
        addCard(Zone.HAND, playerA, "Tavern Ruffian"); // {3}{R}
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 4);

        activateManaAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Add {R}", 4);
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Tavern Ruffian");
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Essence Flux", "Tavern Smasher");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        assertPermanentCount(playerA, "Tavern Smasher", 1);
        assertCounterCount(playerA, "Tavern Smasher", CounterType.P1P1, 1);
        assertPowerToughness(playerA, "Tavern Smasher", 6 + 1, 5 + 1);
    }

    @Test
    public void test_CastDayboundAtNight_ArenaOfGlory() {
        // Arena of Glory ruling:
        // If mana generated with Arena of Glory's last ability is spent to pay any part of a creature
        // spell's cost, including an alternative or additional cost, that creature spell (and the
        // resulting creature) will gain haste until end of turn.
        // (2024-06-07)

        currentGame.setDaytime(false);
        // {R}, {T}, Exert this land: Add {R}{R}. If any of that mana is spent on a creature spell, it
        // gains haste until end of turn.
        addCard(Zone.BATTLEFIELD, playerA, "Arena of Glory");
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 1);
        //
        // Front face: Tavern Ruffian — Daybound.
        // Back face: Tavern Smasher — Nightbound.
        addCard(Zone.HAND, playerA, "Tavern Ruffian"); // {3}{R}
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 2);

        activateManaAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Add {R}", 3);
        activateManaAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{R}, {T}, Exert");
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Tavern Ruffian");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertPermanentCount(playerA, "Tavern Smasher", 1);
        assertAbility(playerA, "Tavern Smasher", HasteAbility.getInstance(), true);
    }

    @Test
    public void test_CastDayboundAtNight_HallOfTheBanditLord() {
        // Hall of the Bandit Lord ruling:
        // The creature has haste if the mana is spent to cover any cost of the spell, even an
        // additional cost.
        // (2004-12-01)

        currentGame.setDaytime(false);
        // {T}, Pay 3 life: Add {C}. If that mana is spent on a creature spell, it gains haste.
        addCard(Zone.BATTLEFIELD, playerA, "Hall of the Bandit Lord");
        //
        // Front face: Tavern Ruffian — Daybound.
        // Back face: Tavern Smasher — Nightbound.
        addCard(Zone.HAND, playerA, "Tavern Ruffian"); // {3}{R}
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 3);

        activateManaAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}, Pay 3 life");
        activateManaAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Add {R}", 3);
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Tavern Ruffian");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertPermanentCount(playerA, "Tavern Smasher", 1);
        assertAbility(playerA, "Tavern Smasher", HasteAbility.getInstance(), true);
    }

    @Test
    public void test_CastDayboundAtNight_JadeOrbOfDragonkind() {
        // Jade Orb of Dragonkind ruling:
        // If the mana is spent on a Dragon creature spell, that creature will have hexproof as soon as
        // it enters the battlefield. There is no opportunity to target the creature before it gains
        // hexproof.
        // (2022-06-10)

        currentGame.setDaytime(false);
        // {T}: Add {G}. When you spend this mana to cast a Dragon creature spell, it enters with an
        // additional +1/+1 counter on it and gains hexproof until your next turn.
        addCard(Zone.BATTLEFIELD, playerA, "Jade Orb of Dragonkind");
        //
        // Creature spells you control are every creature type.
        addCard(Zone.BATTLEFIELD, playerA, "Maskwood Nexus");
        //
        // Front face: Tovolar, Dire Overlord — Daybound.
        // Back face: Tovolar, the Midnight Scourge — Nightbound.
        addCard(Zone.HAND, playerA, "Tovolar, Dire Overlord"); // {1}{R}{G}
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 2);

        activateManaAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Add {G}");
        activateManaAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Add {R}", 2);
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Tovolar, Dire Overlord");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        assertPermanentCount(playerA, "Tovolar, the Midnight Scourge", 1);
        assertCounterCount(playerA, "Tovolar, the Midnight Scourge", CounterType.P1P1, 1);
        assertAbility(playerA, "Tovolar, the Midnight Scourge", HexproofAbility.getInstance(), true);
    }

    @Test
    public void test_CastDayboundAtNightCounteredThenReanimated_ArenaOfGlory() {
        // Arena of Glory ruling:
        // If mana generated with Arena of Glory's last ability is spent to pay any part of a creature
        // spell's cost, including an alternative or additional cost, that creature spell (and the
        // resulting creature) will gain haste until end of turn.
        // (2024-06-07)

        currentGame.setDaytime(false);
        // {R}, {T}, Exert this land: Add {R}{R}. If any of that mana is spent on a creature spell, it
        // gains haste until end of turn.
        addCard(Zone.BATTLEFIELD, playerA, "Arena of Glory");
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 1);
        //
        // Front face: Tavern Ruffian — Daybound.
        // Back face: Tavern Smasher — Nightbound.
        addCard(Zone.HAND, playerA, "Tavern Ruffian"); // {3}{R}
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 2);
        //
        // Counter target spell.
        addCard(Zone.HAND, playerB, "Counterspell"); // {U}{U}
        addCard(Zone.BATTLEFIELD, playerB, "Island", 2);
        //
        // Return target creature card from your graveyard to the battlefield.
        addCard(Zone.HAND, playerA, "Zombify"); // {3}{B}
        addCard(Zone.BATTLEFIELD, playerA, "Swamp", 4);

        activateManaAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Add {R}", 3);
        activateManaAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{R}, {T}, Exert");
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Tavern Ruffian");
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerB, "Counterspell", "Tavern Ruffian", "Tavern Ruffian");
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Zombify", "Tavern Ruffian");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertPermanentCount(playerA, "Tavern Smasher", 1);
        assertAbility(playerA, "Tavern Smasher", HasteAbility.getInstance(), false);
    }

    @Test
    public void test_CastRoomDoor_MycosynthLatticeAndIngeniousArtillerist() {
        // Funeral Room // Awakening Hall ruling:
        // To cast a Room spell, choose a half (or "door") to cast. There's no way to cast both halves
        // of a Room card. When the Room spell resolves, the corresponding door becomes unlocked as the
        // Room enters.
        // (2024-09-20)

        // All permanents are artifacts in addition to their other types.
        addCard(Zone.BATTLEFIELD, playerA, "Mycosynth Lattice");
        // Whenever one or more artifacts you control enter, this creature deals that much damage to each
        // opponent.
        addCard(Zone.BATTLEFIELD, playerA, "Ingenious Artillerist");
        //
        // Funeral Room {2}{B}: Enchantment — Room
        addCard(Zone.HAND, playerA, "Funeral Room // Awakening Hall"); // {2}{B} // {6}{B}{B}
        addCard(Zone.BATTLEFIELD, playerA, "Swamp", 3);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Funeral Room");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        assertPermanentCount(playerA, "Funeral Room", 1);
        assertLife(playerB, 20 - 1);
    }

    @Test
    public void test_CastDayboundAtNight_BrutalCathar() {
        // Brutal Cathar // Moonrage Brute ruling:
        // If you cast a spell with daybound during night, that spell will be front face up (that is,
        // daybound face up) on the stack. However, it will enter the battlefield with its back face up
        // (that is, with its nightbound face up). It won't enter with its daybound face up and then
        // transform.
        // (2021-09-24)

        currentGame.setDaytime(false);
        // Front face: Brutal Cathar (white) — Daybound.
        // Back face: Moonrage Brute (red) — Nightbound.
        addCard(Zone.HAND, playerA, "Brutal Cathar"); // {2}{W}
        addCard(Zone.BATTLEFIELD, playerA, "Plains", 3);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Brutal Cathar");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        assertPermanentCount(playerA, "Moonrage Brute", 1);
        assertColor(playerA, "Moonrage Brute", ObjectColor.RED, true);
        assertColor(playerA, "Moonrage Brute", ObjectColor.WHITE, false);
    }

    @Test
    public void test_CastMulticolorRoomAndUnlockSecondDoor_SmokyLoungeMistySalon() {
        // Smoky Lounge // Misty Salon ruling:
        // While on the battlefield, a Room's characteristics are a combination of the characteristics of
        // its unlocked doors. For example, if Bottomless Pool // Locker Room is on the battlefield with
        // both doors unlocked, its names are Bottomless Pool and Locker Room, its mana value is 6, it's
        // a Room Enchantment, and it has the abilities in each door's text box.
        // (2024-09-20)

        // Smoky Lounge {2}{R} (red) // Misty Salon {3}{U} (blue: When you unlock this door, create an
        // X/X blue Spirit creature token with flying, where X is the number of unlocked doors among
        // Rooms you control.)
        addCard(Zone.HAND, playerA, "Smoky Lounge // Misty Salon"); // {2}{R} // {3}{U}
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 3);
        addCard(Zone.BATTLEFIELD, playerA, "Island", 4);

        activateManaAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Add {R}", 3);
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Smoky Lounge");
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);

        activateManaAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Add {U}", 4);
        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{3}{U}: Unlock the right half.");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        assertPermanentCount(playerA, "Smoky Lounge // Misty Salon", 1);
        assertPermanentCount(playerA, "Spirit Token", 1);
        assertPowerToughness(playerA, "Spirit Token", 2, 2);
        assertColor(playerA, "Smoky Lounge // Misty Salon", ObjectColor.RED, true);
        assertColor(playerA, "Smoky Lounge // Misty Salon", ObjectColor.BLUE, true);
    }
}
