package org.mage.test.cards.single.dsk;

import mage.constants.PhaseStep;
import mage.constants.SubType;
import mage.counters.CounterType;
import mage.constants.Zone;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestPlayerBase;

public class GhostVacuumTest extends CardTestPlayerBase {

    @Test
    public void returnedCreatureHasOnePowerForEntryTriggers() {
        setStrictChooseMode(true);
        addCard(Zone.BATTLEFIELD, playerA, "Ghost Vacuum");
        addCard(Zone.BATTLEFIELD, playerA, "Welcoming Vampire");
        addCard(Zone.BATTLEFIELD, playerA, "Plains", 6);
        addCard(Zone.GRAVEYARD, playerB, "Spectral Snatcher");

        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Exile", "Spectral Snatcher");
        checkHandCount("Before returning Spectral Snatcher", 3, PhaseStep.UPKEEP, playerA, 0);
        activateAbility(3, PhaseStep.PRECOMBAT_MAIN, playerA, "{6}, {T}, Sacrifice");
        setStopAt(3, PhaseStep.END_TURN);
        execute();

        assertPowerToughness(playerA, "Spectral Snatcher", 1, 1);
        assertHandCount(playerA, 2); // One card from the draw step and one from Welcoming Vampire.
    }

    @Test
    public void twoCreaturesEnterAsSpiritsIncludingDoubleFacedFront() {
        addCard(Zone.BATTLEFIELD, playerA, "Ghost Vacuum");
        addCard(Zone.BATTLEFIELD, playerA, "Plains", 6);
        addCard(Zone.BATTLEFIELD, playerA, "Sigil Captain");
        addCard(Zone.GRAVEYARD, playerB, "Spectral Snatcher");
        addCard(Zone.GRAVEYARD, playerB, "Bloodline Keeper");

        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Exile", "Spectral Snatcher");
        activateAbility(3, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Exile", "Bloodline Keeper");
        activateAbility(5, PhaseStep.PRECOMBAT_MAIN, playerA, "{6}, {T}, Sacrifice");
        setStopAt(5, PhaseStep.END_TURN);
        execute();

        for (String card : new String[]{"Spectral Snatcher", "Bloodline Keeper"}) {
            assertCounterCount(playerA, card, CounterType.FLYING, 1);
            assertCounterCount(playerA, card, CounterType.P1P1, 2);
            assertSubtype(card, SubType.SPIRIT);
        }
    }

    @Test
    public void blockedLandDoesNotBecomeASpiritWhenItLaterEntersFromExile() {
        addCard(Zone.BATTLEFIELD, playerA, "Ghost Vacuum");
        addCard(Zone.BATTLEFIELD, playerA, "Plains", 8);
        addCard(Zone.HAND, playerA, "Disenchant");
        addCard(Zone.HAND, playerA, "Oblivion Sower");
        addCard(Zone.GRAVEYARD, playerB, "Dryad Arbor");
        addCard(Zone.BATTLEFIELD, playerB, "Swamp", 5);
        addCard(Zone.HAND, playerB, "Worms of the Earth");
        addCard(Zone.LIBRARY, playerB, "Lightning Bolt", 8);
        skipInitShuffling();

        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Exile", "Dryad Arbor");
        castSpell(2, PhaseStep.POSTCOMBAT_MAIN, playerB, "Worms of the Earth");
        setChoice(playerB, false);
        setChoice(playerA, false);
        activateAbility(3, PhaseStep.PRECOMBAT_MAIN, playerA, "{6}, {T}, Sacrifice");
        checkPermanentCount("Worms prevents the return", 3, PhaseStep.BEGIN_COMBAT, playerA, "Dryad Arbor", 0);
        castSpell(3, PhaseStep.POSTCOMBAT_MAIN, playerA, "Disenchant", "Worms of the Earth");
        castSpell(5, PhaseStep.PRECOMBAT_MAIN, playerA, "Oblivion Sower");
        addTarget(playerA, playerB);
        setChoice(playerA, true);
        addTarget(playerA, "Dryad Arbor");

        setStrictChooseMode(true);
        setStopAt(5, PhaseStep.END_TURN);
        execute();

        assertPermanentCount(playerA, "Dryad Arbor", 1);
        assertNotSubtype("Dryad Arbor", SubType.SPIRIT);
        assertCounterCount(playerA, "Dryad Arbor", CounterType.FLYING, 0);
    }

    @Test
    public void returningCreatureGetsGhostVacuumBaseStatsAfterDevour() {
        removeAllCardsFromLibrary(playerA);
        addCard(Zone.LIBRARY, playerA, "Mountain", 2);
        addCard(Zone.BATTLEFIELD, playerA, "Ghost Vacuum");
        addCard(Zone.BATTLEFIELD, playerA, "Plains", 6);
        addCard(Zone.BATTLEFIELD, playerA, "Memnite");
        addCard(Zone.GRAVEYARD, playerB, "Gluttonous Slime");
        addCard(Zone.GRAVEYARD, playerB, "Living Conundrum");

        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Exile", "Gluttonous Slime");
        activateAbility(3, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Exile", "Living Conundrum");
        activateAbility(5, PhaseStep.PRECOMBAT_MAIN, playerA, "{6}, {T}, Sacrifice");
        setChoice(playerA, true);
        addTarget(playerA, "Memnite");
        checkLibraryCount("Conundrum can set its own base stats", 5, PhaseStep.BEGIN_COMBAT, playerA, "Mountain", 0);

        setStrictChooseMode(true);
        setStopAt(5, PhaseStep.END_TURN);
        execute();

        assertPowerToughness(playerA, "Living Conundrum", 1, 1);
        assertPowerToughness(playerA, "Gluttonous Slime", 2, 2);
        assertLibraryCount(playerA, 0);
    }
}
