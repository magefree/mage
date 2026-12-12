package org.mage.test.cards.single.dsk;

import mage.constants.PhaseStep;
import mage.constants.SubType;
import mage.constants.Zone;
import mage.counters.CounterType;
import org.junit.Ignore;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestPlayerBase;

/**
 * @author JayDi85
 */
public class GhostVacuumTest extends CardTestPlayerBase {

    @Test
    @Ignore("TODO: enable after blood moon problem fix, see #16899 and #4202")
    public void test_ReturnedCreature_TriggersWelcomingVampire() {
        // {T}: Exile target card from a graveyard.
        // {6}, {T}, Sacrifice this artifact: Put each creature card exiled with this artifact onto the battlefield under your control with a flying counter on it. Each of them is a 1/1 Spirit in addition to its other types. Activate only as a sorcery.
        addCard(Zone.BATTLEFIELD, playerA, "Ghost Vacuum");
        addCard(Zone.BATTLEFIELD, playerA, "Plains", 6);
        //
        // Whenever one or more other creatures you control with power 2 or less enter, draw a card. This ability triggers only once each turn.
        addCard(Zone.BATTLEFIELD, playerA, "Welcoming Vampire");
        addCard(Zone.GRAVEYARD, playerB, "Spectral Snatcher"); // 6/5 Spirit

        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Exile", "Spectral Snatcher");
        checkHandCount("before returning Spectral Snatcher", 3, PhaseStep.UPKEEP, playerA, 0);

        activateAbility(3, PhaseStep.PRECOMBAT_MAIN, playerA, "{6}, {T}, Sacrifice");

        setStrictChooseMode(true);
        setStopAt(3, PhaseStep.END_TURN);
        execute();

        assertPowerToughness(playerA, "Spectral Snatcher", 1, 1);
        assertCounterCount(playerA, "Spectral Snatcher", CounterType.FLYING, 1);
        assertSubtype("Spectral Snatcher", SubType.SPIRIT);
        assertHandCount(playerA, 1 + 1); // turn 3 draw step + Welcoming Vampire trigger
    }

    @Test
    @Ignore("TODO: enable after blood moon problem fix, see #16899 and #4202")
    public void test_ReturnedMultipleCreaturesIncludingDoubleFaced_TriggersSigilCaptain() {
        // {T}: Exile target card from a graveyard.
        // {6}, {T}, Sacrifice this artifact: Put each creature card exiled with this artifact onto the battlefield under your control with a flying counter on it. Each of them is a 1/1 Spirit in addition to its other types. Activate only as a sorcery.
        addCard(Zone.BATTLEFIELD, playerA, "Ghost Vacuum");
        addCard(Zone.BATTLEFIELD, playerA, "Plains", 6);
        //
        // Whenever a creature you control enters, if that creature is 1/1, put two +1/+1 counters on it.
        addCard(Zone.BATTLEFIELD, playerA, "Sigil Captain");
        addCard(Zone.GRAVEYARD, playerB, "Spectral Snatcher"); // 6/5 Spirit
        addCard(Zone.GRAVEYARD, playerB, "Bloodline Keeper"); // 3/3 Vampire DFC

        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Exile", "Spectral Snatcher");
        activateAbility(3, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Exile", "Bloodline Keeper");

        activateAbility(5, PhaseStep.PRECOMBAT_MAIN, playerA, "{6}, {T}, Sacrifice");
        setChoice(playerA, "Whenever a creature you control enters"); // order Sigil Captain triggers

        setStrictChooseMode(true);
        setStopAt(5, PhaseStep.END_TURN);
        execute();

        assertPowerToughness(playerA, "Spectral Snatcher", 1 + 2, 1 + 2);
        assertCounterCount(playerA, "Spectral Snatcher", CounterType.FLYING, 1);
        assertCounterCount(playerA, "Spectral Snatcher", CounterType.P1P1, 2);
        assertSubtype("Spectral Snatcher", SubType.SPIRIT);

        assertPowerToughness(playerA, "Bloodline Keeper", 1 + 2, 1 + 2);
        assertCounterCount(playerA, "Bloodline Keeper", CounterType.FLYING, 1);
        assertCounterCount(playerA, "Bloodline Keeper", CounterType.P1P1, 2);
        assertSubtype("Bloodline Keeper", SubType.SPIRIT);
        assertSubtype("Bloodline Keeper", SubType.VAMPIRE);
    }

    @Test
    public void test_PreventedEntryByWormsOfTheEarth_LaterEntryIsNotSpirit() {
        skipInitShuffling();

        // {T}: Exile target card from a graveyard.
        // {6}, {T}, Sacrifice this artifact: Put each creature card exiled with this artifact onto the battlefield under your control with a flying counter on it. Each of them is a 1/1 Spirit in addition to its other types. Activate only as a sorcery.
        addCard(Zone.BATTLEFIELD, playerA, "Ghost Vacuum");
        addCard(Zone.BATTLEFIELD, playerA, "Plains", 6);
        // Destroy target artifact or enchantment.
        addCard(Zone.HAND, playerA, "Disenchant"); // {1}{W}
        addCard(Zone.BATTLEFIELD, playerA, "Plains", 2);
        // When you cast this spell, target opponent exiles the top four cards of their library, then you may put any number of land cards that player owns from exile onto the battlefield under your control.
        addCard(Zone.HAND, playerA, "Oblivion Sower"); // {6}
        //
        // Lands can't enter the battlefield.
        addCard(Zone.HAND, playerB, "Worms of the Earth"); // {2}{B}{B}{B}
        addCard(Zone.BATTLEFIELD, playerB, "Swamp", 5);
        addCard(Zone.GRAVEYARD, playerB, "Dryad Arbor"); // 1/1 Land Creature - Forest Dryad
        addCard(Zone.LIBRARY, playerB, "Lightning Bolt", 8);

        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Exile", "Dryad Arbor");

        castSpell(2, PhaseStep.POSTCOMBAT_MAIN, playerB, "Worms of the Earth");

        setChoice(playerB, false); // playerB declines Worms of the Earth upkeep sacrifice/damage
        setChoice(playerA, false); // playerA declines Worms of the Earth upkeep sacrifice/damage
        activateAbility(3, PhaseStep.PRECOMBAT_MAIN, playerA, "{6}, {T}, Sacrifice");
        checkPermanentCount("Worms of the Earth prevents Dryad Arbor from entering", 3, PhaseStep.BEGIN_COMBAT, playerA, "Dryad Arbor", 0);

        castSpell(3, PhaseStep.POSTCOMBAT_MAIN, playerA, "Disenchant", "Worms of the Earth");

        castSpell(5, PhaseStep.PRECOMBAT_MAIN, playerA, "Oblivion Sower");
        addTarget(playerA, playerB); // target opponent for Oblivion Sower cast trigger
        setChoice(playerA, true); // put land cards from exile onto the battlefield
        addTarget(playerA, "Dryad Arbor"); // choose Dryad Arbor from exile

        setStrictChooseMode(true);
        setStopAt(5, PhaseStep.END_TURN);
        execute();

        assertPermanentCount(playerA, "Dryad Arbor", 1);
        assertNotSubtype("Dryad Arbor", SubType.SPIRIT);
        assertCounterCount(playerA, "Dryad Arbor", CounterType.FLYING, 0);
    }

    @Test
    @Ignore("TODO: enable after blood moon problem fix, see #16899 and #4202")
    public void test_ReturnedWithDevourAndLivingConundrumUnderFervor_GetsGhostVacuumBaseStats() {
        removeAllCardsFromLibrary(playerA);
        addCard(Zone.LIBRARY, playerA, "Mountain", 2);

        // {T}: Exile target card from a graveyard.
        // {6}, {T}, Sacrifice this artifact: Put each creature card exiled with this artifact onto the battlefield under your control with a flying counter on it. Each of them is a 1/1 Spirit in addition to its other types. Activate only as a sorcery.
        addCard(Zone.BATTLEFIELD, playerA, "Ghost Vacuum");
        addCard(Zone.BATTLEFIELD, playerA, "Plains", 6);
        //
        // Creatures you control have haste.
        addCard(Zone.BATTLEFIELD, playerA, "Fervor");
        // Whenever a creature you control enters, if that creature is 1/1, put two +1/+1 counters on it.
        addCard(Zone.BATTLEFIELD, playerA, "Sigil Captain");
        addCard(Zone.BATTLEFIELD, playerA, "Memnite"); // 1/1 artifact creature to devour
        // Devour 1 (As this creature enters, you may sacrifice any number of creatures. It enters with that many +1/+1 counters on it.)
        addCard(Zone.GRAVEYARD, playerB, "Gluttonous Slime"); // 2/2 Ooze
        // As long as there are no cards in your library, this creature has base power and toughness 10/10 and has flying and vigilance.
        addCard(Zone.GRAVEYARD, playerB, "Living Conundrum"); // 2/5 Elemental

        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Exile", "Gluttonous Slime");
        activateAbility(3, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Exile", "Living Conundrum");

        activateAbility(5, PhaseStep.PRECOMBAT_MAIN, playerA, "{6}, {T}, Sacrifice");
        setChoice(playerA, true); // devour creatures with Gluttonous Slime
        addTarget(playerA, "Memnite"); // sacrifice Memnite to Devour 1
        checkLibraryCount("empty library enables Living Conundrum static ability", 5, PhaseStep.BEGIN_COMBAT, playerA, "Mountain", 0);

        setStrictChooseMode(true);
        setStopAt(5, PhaseStep.END_TURN);
        execute();

        // Ghost Vacuum's 1/1 Spirit effect applies after Living Conundrum enters, overwriting its 10/10 static ability and triggering Sigil Captain
        assertPowerToughness(playerA, "Living Conundrum", 1 + 2, 1 + 2);
        assertCounterCount(playerA, "Living Conundrum", CounterType.P1P1, 2);
        assertCounterCount(playerA, "Living Conundrum", CounterType.FLYING, 1);
        assertSubtype("Living Conundrum", SubType.SPIRIT);
        assertPowerToughness(playerA, "Gluttonous Slime", 1 + 1, 1 + 1); // 1/1 base + one +1/+1 counter from Devour 1
        assertCounterCount(playerA, "Gluttonous Slime", CounterType.P1P1, 1);
        assertSubtype("Gluttonous Slime", SubType.SPIRIT);
        assertLibraryCount(playerA, 0);
    }

    @Test
    public void test_BlinkedReturnedCreature_LosesSpiritAndBaseStats() {
        // {T}: Exile target card from a graveyard.
        // {6}, {T}, Sacrifice this artifact: Put each creature card exiled with this artifact onto the battlefield under your control with a flying counter on it. Each of them is a 1/1 Spirit in addition to its other types. Activate only as a sorcery.
        addCard(Zone.BATTLEFIELD, playerA, "Ghost Vacuum");
        addCard(Zone.BATTLEFIELD, playerA, "Plains", 6);
        // Exile target creature you control, then return that card to the battlefield under your control.
        addCard(Zone.HAND, playerA, "Cloudshift"); // {W}
        addCard(Zone.BATTLEFIELD, playerA, "Plains", 1);
        //
        addCard(Zone.GRAVEYARD, playerB, "Hill Giant"); // 3/3 Giant

        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Exile", "Hill Giant");

        activateAbility(3, PhaseStep.PRECOMBAT_MAIN, playerA, "{6}, {T}, Sacrifice");
        checkPT("returned as 1/1", 3, PhaseStep.BEGIN_COMBAT, playerA, "Hill Giant", 1, 1);

        castSpell(3, PhaseStep.POSTCOMBAT_MAIN, playerA, "Cloudshift", "Hill Giant");

        setStrictChooseMode(true);
        setStopAt(3, PhaseStep.END_TURN);
        execute();

        assertPowerToughness(playerA, "Hill Giant", 3, 3);
        assertNotSubtype("Hill Giant", SubType.SPIRIT);
        assertCounterCount(playerA, "Hill Giant", CounterType.FLYING, 0);
    }
}
