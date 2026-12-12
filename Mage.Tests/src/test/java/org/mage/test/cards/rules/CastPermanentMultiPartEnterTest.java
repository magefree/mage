package org.mage.test.cards.rules;

import mage.ObjectColor;
import mage.abilities.keyword.HasteAbility;
import mage.constants.PhaseStep;
import mage.constants.Zone;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestPlayerBase;

/**
 * 702.145b
 * Daybound is found on the front faces of some double-faced cards and represents three static abilities.
 * "Daybound" means "If it is night and this permanent is represented by a double-faced card, it enters
 * transformed," "As it becomes night, if this permanent is front face up, transform it," and "This
 * permanent can't transform except due to its daybound ability." See rule 732, "Day and Night."
 * <p>
 * 709.5d
 * A permanent with a shared type line is given the "left half unlocked" designation as it enters the
 * battlefield if its left half was cast as a spell. It is given the "right half unlocked" designation
 * as it enters the battlefield if its right half was a cast as a spell. If it's entering the
 * battlefield and neither half was cast as a spell, it enters with neither unlocked designation.
 *
 * @author JayDi85
 */
public class CastPermanentMultiPartEnterTest extends CardTestPlayerBase {

    @Test
    public void test_CastDayboundAtNight_ContainmentPriest_NotExiled() {
        // Containment Priest ruling:
        // Containment Priest's last ability won't affect any creatures that were cast, including ones
        // cast from unusual zones such as your graveyard.
        // (2021-03-19)

        currentGame.setDaytime(false);
        // If a nontoken creature would enter and it wasn't cast, exile it instead.
        addCard(Zone.BATTLEFIELD, playerB, "Containment Priest");
        //
        // Front face: Tavern Ruffian {3}{R} 2/5 - Daybound.
        // Back face: Tavern Smasher 6/5 - Nightbound.
        addCard(Zone.HAND, playerA, "Tavern Ruffian"); // {3}{R}
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 4);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Tavern Ruffian");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        assertPermanentCount(playerA, "Tavern Smasher", 1);
        assertExileCount(playerA, "Tavern Ruffian", 0);
    }

    @Test
    public void test_CastDayboundAuraAtNight_ContainmentPriest_NotExiled() {
        // Containment Priest ruling:
        // Containment Priest's last ability won't affect any creatures that were cast, including ones
        // cast from unusual zones such as your graveyard.
        // (2021-03-19)

        currentGame.setDaytime(false);
        // If a nontoken creature would enter and it wasn't cast, exile it instead.
        addCard(Zone.BATTLEFIELD, playerB, "Containment Priest");
        //
        // Front face: Curse of Leeches {2}{B} Enchantment — Aura Curse. Enchant player. Daybound.
        // Back face: Leeching Lurker 4/4 Creature — Leech Horror. Lifelink. Nightbound.
        addCard(Zone.HAND, playerA, "Curse of Leeches"); // {2}{B}
        addCard(Zone.BATTLEFIELD, playerA, "Swamp", 3);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Curse of Leeches", playerB);

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        assertPermanentCount(playerA, "Leeching Lurker", 1);
        assertExileCount(playerA, "Curse of Leeches", 0);
    }

    @Test
    public void test_PutDayboundAuraWithoutCastingAtNight_ContainmentPriest_Exiled() {
        // Containment Priest ruling:
        // If a noncreature card wasn't cast and is entering the battlefield as a creature (due to an
        // effect such as that of March of the Machines), it will be exiled. Conversely, if a creature
        // card wasn't cast and is entering the battlefield as a noncreature permanent (for example,
        // Heliod, Sun-Crowned with insufficient devotion), it won't be exiled.
        // (2021-03-19)

        currentGame.setDaytime(false);
        // If a nontoken creature would enter and it wasn't cast, exile it instead.
        addCard(Zone.BATTLEFIELD, playerB, "Containment Priest");
        //
        // Front face: Curse of Leeches {2}{B} Enchantment — Aura Curse. Daybound.
        // Back face: Leeching Lurker 4/4 Creature — Leech Horror. Nightbound.
        addCard(Zone.GRAVEYARD, playerA, "Curse of Leeches");
        //
        // Return all enchantment cards from your graveyard to the battlefield.
        addCard(Zone.HAND, playerA, "Replenish"); // {3}{W}
        addCard(Zone.BATTLEFIELD, playerA, "Plains", 4);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Replenish");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        assertPermanentCount(playerA, "Leeching Lurker", 0);
        assertPermanentCount(playerA, "Curse of Leeches", 0);
        assertExileCount(playerA, "Curse of Leeches", 1);
    }

    @Test
    public void test_CounteredThenReanimatedSameTurn_ContainmentPriest_Exiled() {
        // Containment Priest ruling:
        // Containment Priest's last ability won't affect any creatures that were cast, including ones
        // cast from unusual zones such as your graveyard.
        // (2021-03-19)

        // If a nontoken creature would enter and it wasn't cast, exile it instead.
        addCard(Zone.BATTLEFIELD, playerB, "Containment Priest");
        //
        // Creature cast, countered, and then reanimated on the same turn.
        addCard(Zone.HAND, playerA, "Grizzly Bears"); // {1}{G}
        addCard(Zone.BATTLEFIELD, playerA, "Forest", 2);
        //
        // Counter target spell.
        addCard(Zone.HAND, playerB, "Counterspell"); // {U}{U}
        addCard(Zone.BATTLEFIELD, playerB, "Island", 2);
        //
        // Put target creature card from a graveyard onto the battlefield under your control.
        addCard(Zone.HAND, playerA, "Reanimate"); // {B}
        addCard(Zone.BATTLEFIELD, playerA, "Swamp", 1);

        activateManaAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Add {G}", 2);
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Grizzly Bears");
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerB, "Counterspell", "Grizzly Bears");
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);
        checkGraveyardCount("countered into graveyard", 1, PhaseStep.PRECOMBAT_MAIN, playerA, "Grizzly Bears", 1);

        activateManaAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Add {B}", 1);
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Reanimate", "Grizzly Bears");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        assertPermanentCount(playerA, "Grizzly Bears", 0);
        assertExileCount(playerA, "Grizzly Bears", 1);
    }

    @Test
    public void test_CastDayboundAtNight_Mistcaller_NotExiled() {
        // Mistcaller ruling:
        // Mistcaller's ability won't affect any nontoken creatures that were cast, including ones
        // cast from unusual zones such as your graveyard.
        // (2018-07-13)

        currentGame.setDaytime(false);
        // Sacrifice this creature: Until end of turn, if a nontoken creature would enter and it
        // wasn't cast, exile it instead.
        addCard(Zone.BATTLEFIELD, playerB, "Mistcaller");
        //
        // Front face: Tavern Ruffian {3}{R} 2/5 - Daybound.
        // Back face: Tavern Smasher 6/5 - Nightbound.
        addCard(Zone.HAND, playerA, "Tavern Ruffian"); // {3}{R}
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 4);

        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerB, "Sacrifice");
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Tavern Ruffian");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        assertPermanentCount(playerA, "Tavern Smasher", 1);
        assertExileCount(playerA, "Tavern Ruffian", 0);
    }

    @Test
    public void test_CastDayboundAtNight_HallowedMoonlight_NotExiled() {
        // Hallowed Moonlight ruling:
        // Hallowed Moonlight won't affect any creature that was cast, no matter which zone it was cast
        // from and whether or not its mana cost was paid.
        // (2015-06-22)

        currentGame.setDaytime(false);
        // Until end of turn, if a creature would enter and it wasn't cast, exile it instead. Draw a card.
        addCard(Zone.HAND, playerB, "Hallowed Moonlight"); // {1}{W}
        addCard(Zone.BATTLEFIELD, playerB, "Plains", 2);
        //
        // Front face: Tavern Ruffian {3}{R} 2/5 - Daybound.
        // Back face: Tavern Smasher 6/5 - Nightbound.
        addCard(Zone.HAND, playerA, "Tavern Ruffian"); // {3}{R}
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 4);

        castSpell(1, PhaseStep.UPKEEP, playerB, "Hallowed Moonlight");
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Tavern Ruffian");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        assertPermanentCount(playerA, "Tavern Smasher", 1);
        assertExileCount(playerA, "Tavern Ruffian", 0);
    }

    @Test
    public void test_CastDayboundAtNight_UphillBattle_EntersTapped() {
        // Tavern Ruffian // Tavern Smasher ruling:
        // If you cast a spell with daybound during night, that spell will be front face up (that is,
        // daybound face up) on the stack. However, it will enter the battlefield with its back face
        // up (that is, with its nightbound face up). It won't enter with its daybound face up and
        // then transform.
        // (2021-09-24)

        currentGame.setDaytime(false);
        // Creatures played by your opponents enter tapped.
        addCard(Zone.BATTLEFIELD, playerB, "Uphill Battle");
        //
        // Front face: Tavern Ruffian {3}{R} 2/5 - Daybound.
        // Back face: Tavern Smasher 6/5 - Nightbound.
        addCard(Zone.HAND, playerA, "Tavern Ruffian"); // {3}{R}
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 4);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Tavern Ruffian");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        assertPermanentCount(playerA, "Tavern Smasher", 1);
        assertTapped("Tavern Smasher", true);
    }

    @Test
    public void test_CastDayboundAtNight_PrestonTheVanisher_DoesNotTrigger() {
        // Tavern Ruffian // Tavern Smasher ruling:
        // If you cast a spell with daybound during night, that spell will be front face up (that is,
        // daybound face up) on the stack. However, it will enter the battlefield with its back face
        // up (that is, with its nightbound face up). It won't enter with its daybound face up and
        // then transform.
        // (2021-09-24)

        currentGame.setDaytime(false);
        // Whenever a nontoken creature you control enters, if it wasn't cast, create a token that's
        // a copy of it, except it's a 0/1 white Illusion.
        addCard(Zone.BATTLEFIELD, playerA, "Preston, the Vanisher");
        //
        // Front face: Tavern Ruffian {3}{R} 2/5 - Daybound.
        // Back face: Tavern Smasher 6/5 - Nightbound.
        addCard(Zone.HAND, playerA, "Tavern Ruffian"); // {3}{R}
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 4);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Tavern Ruffian");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        assertPermanentCount(playerA, "Tavern Smasher", 1);
    }

    @Test
    public void test_CastDayboundFromHandAtNight_ChainerNightmareAdept_NoHaste() {
        // Chainer, Nightmare Adept ruling:
        // Chainer's last ability triggers if the entering creature was cast from a zone other than
        // your hand, or if it wasn't cast at all and is entering the battlefield from anywhere
        // (including from your hand).
        // (2019-08-23)

        currentGame.setDaytime(false);
        // Whenever a nontoken creature you control enters, if you didn't cast it from your hand, it
        // gains haste until your next turn.
        addCard(Zone.BATTLEFIELD, playerA, "Chainer, Nightmare Adept");
        //
        // Front face: Tavern Ruffian {3}{R} 2/5 - Daybound.
        // Back face: Tavern Smasher 6/5 - Nightbound.
        addCard(Zone.HAND, playerA, "Tavern Ruffian"); // {3}{R}
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 4);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Tavern Ruffian");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        assertPermanentCount(playerA, "Tavern Smasher", 1);
        assertAbility(playerA, "Tavern Smasher", HasteAbility.getInstance(), false);
    }

    @Test
    public void test_CastDayboundFromHandAtNight_WildPair_Triggers() {
        // Wild Pair ruling:
        // The game checks the power and toughness of the creature that just entered as it exists on
        // the battlefield. That might mean it's impossible to get another copy of that same card. For
        // example, a Triskelion on the battlefield is 4/4, but a Triskelion in your library is 1/1.
        // The power and toughness might also have been affected while the triggered ability was on
        // the stack (such as with Giant Growth, Sudden Death, or Ovinize).
        // (2007-02-01)

        currentGame.setDaytime(false);
        // Whenever a creature enters, if you cast it from your hand, you may search your library for
        // a creature card with the same total power and toughness, put it onto the battlefield, then shuffle.
        addCard(Zone.BATTLEFIELD, playerA, "Wild Pair");
        //
        // Front face: Tavern Ruffian {3}{R} 2/5 - Daybound.
        // Back face: Tavern Smasher 6/5 (total power and toughness = 11) - Nightbound.
        addCard(Zone.HAND, playerA, "Tavern Ruffian"); // {3}{R}
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 4);
        //
        // 6/5 creature (total power and toughness = 11) in library to find with Wild Pair.
        addCard(Zone.LIBRARY, playerA, "Tusked Colossodon");

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Tavern Ruffian");
        setChoice(playerA, true); // use Wild Pair
        addTarget(playerA, "Tusked Colossodon");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        assertPermanentCount(playerA, "Tavern Smasher", 1);
        assertPermanentCount(playerA, "Tusked Colossodon", 1);
    }

    @Test
    public void test_CastDayboundFromGraveyardAtNight_BreathlessKnight_Triggers() {
        // Tavern Ruffian // Tavern Smasher ruling:
        // If you cast a spell with daybound during night, that spell will be front face up (that is,
        // daybound face up) on the stack. However, it will enter the battlefield with its back face
        // up (that is, with its nightbound face up). It won't enter with its daybound face up and
        // then transform.
        // (2021-09-24)

        currentGame.setDaytime(false);
        // Whenever this creature or another creature you control enters, if that creature entered
        // from a graveyard or you cast it from a graveyard, put a +1/+1 counter on this creature.
        addCard(Zone.BATTLEFIELD, playerA, "Breathless Knight"); // 2/2
        //
        // During each of your turns, you may play a land and cast a permanent spell of each permanent
        // type from your graveyard.
        addCard(Zone.BATTLEFIELD, playerA, "Muldrotha, the Gravetide");
        //
        // Front face: Tavern Ruffian {3}{R} 2/5 - Daybound.
        // Back face: Tavern Smasher 6/5 - Nightbound.
        addCard(Zone.GRAVEYARD, playerA, "Tavern Ruffian"); // {3}{R}
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 4);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Tavern Ruffian");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        assertPermanentCount(playerA, "Tavern Smasher", 1);
        assertPowerToughness(playerA, "Breathless Knight", 2 + 1, 2 + 1);
    }

    @Test
    public void test_CastRoomCardAsCreature_HallowedMoonlight_NotExiled() {
        // Hallowed Moonlight ruling:
        // Hallowed Moonlight won't affect any creature that was cast, no matter which zone it was cast
        // from and whether or not its mana cost was paid.
        // (2015-06-22)

        // Each other non-Aura enchantment is a creature in addition to its other types and has base
        // power and base toughness each equal to its mana value.
        addCard(Zone.BATTLEFIELD, playerA, "Opalescence");
        //
        // Until end of turn, if a creature would enter and it wasn't cast, exile it instead. Draw a card.
        addCard(Zone.HAND, playerB, "Hallowed Moonlight"); // {1}{W}
        addCard(Zone.BATTLEFIELD, playerB, "Plains", 2);
        //
        // Split Room card: cast left half Funeral Room {2}{B}, enters battlefield as main Room card.
        addCard(Zone.HAND, playerA, "Funeral Room // Awakening Hall");
        addCard(Zone.BATTLEFIELD, playerA, "Swamp", 3);

        castSpell(1, PhaseStep.UPKEEP, playerB, "Hallowed Moonlight");
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Funeral Room");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        assertPermanentCount(playerA, "Funeral Room", 1);
        assertExileCount(playerA, "Funeral Room // Awakening Hall", 0);
    }

    @Test
    public void test_CastDayboundAtNightColorChangedOnStack_SpellStackLookup_KeepsColor() {
        // Tavern Ruffian // Tavern Smasher ruling:
        // If you cast a spell with daybound during night, that spell will be front face up (that is,
        // daybound face up) on the stack. However, it will enter the battlefield with its back face
        // up (that is, with its nightbound face up). It won't enter with its daybound face up and
        // then transform.
        // (2021-09-24)

        currentGame.setDaytime(false);
        // Front face: Tavern Ruffian {3}{R} 2/5 (Red) - Daybound.
        // Back face: Tavern Smasher 6/5 (Red) - Nightbound.
        addCard(Zone.HAND, playerA, "Tavern Ruffian"); // {3}{R}
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 4);
        //
        // Target spell or permanent becomes white.
        addCard(Zone.HAND, playerA, "Purelace"); // {W}
        addCard(Zone.BATTLEFIELD, playerA, "Plains", 1);

        activateManaAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Add {R}", 4);
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Tavern Ruffian");
        activateManaAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Add {W}", 1);
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Purelace", "Tavern Ruffian", "Tavern Ruffian");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        assertPermanentCount(playerA, "Tavern Smasher", 1);
        assertColor(playerA, "Tavern Smasher", ObjectColor.WHITE, true);
        assertColor(playerA, "Tavern Smasher", ObjectColor.RED, false);
    }
}
