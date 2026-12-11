package org.mage.test.cards.dungeons;

import mage.abilities.common.SimpleActivatedAbility;
import mage.abilities.costs.mana.GenericManaCost;
import mage.abilities.effects.keyword.VentureIntoTheDungeonEffect;
import mage.constants.PhaseStep;
import mage.constants.Zone;
import mage.util.ThreadUtils;
import org.junit.Assert;
import org.junit.Test;
import org.mage.test.player.TestPlayer;
import org.mage.test.serverside.base.CardTestPlayerBaseWithAIHelps;

import java.util.concurrent.atomic.AtomicReference;

/**
 * Dungeon of the Mad Mage, room 5a Runestone Caverns: "Exile the top two cards of your library. You may play them."
 * The player plays both cards (in the order chosen), one, or none; every card gets one try; no question comes twice
 * (strict choose mode fails a test when the engine asks something the script did not give).
 * CardTestPlayerBaseWithAIHelps: playerA is a TestPlayer over a computer player; scripted choices win, and
 * where nothing is scripted (test_ComputerPlayerWithCardsItCannotPlay) the computer player answers.
 * Choosing no card in the first choice (test_DeclineBoth) ends the room with both cards still in exile.
 */
public class RunestoneCavernsTest extends CardTestPlayerBaseWithAIHelps {

    /**
     * Library = exactly the two cards the room will exile. Five ventures (Yawning Portal, Dungeon Level, Twisted Caverns,
     * Lost Level, Runestone Caverns), the same way DungeonTest and CastSpellOptionDuringResolutionTest stage their rooms.
     */
    private void ventureToRunestoneCaverns(String firstLibraryCard, String secondLibraryCard) {
        ventureToRunestoneCaverns(firstLibraryCard, secondLibraryCard, true);
    }

    /**
     * @param scriptScry false: the scry choices are not scripted (a test in non-strict mode lets the computer player
     *                   answer them, and unused scripted targets would fail the test)
     */
    private void ventureToRunestoneCaverns(String firstLibraryCard, String secondLibraryCard, boolean scriptScry) {
        removeAllCardsFromLibrary(playerA);
        addCard(Zone.LIBRARY, playerA, firstLibraryCard);
        addCard(Zone.LIBRARY, playerA, secondLibraryCard);
        addCustomCardWithAbility(
                "venture-tester", playerA,
                new SimpleActivatedAbility(new VentureIntoTheDungeonEffect(), new GenericManaCost(0))
        );
        skipInitShuffling();
        // 1 Yawning Portal
        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{0}:");
        setChoice(playerA, "Dungeon of the Mad Mage");
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);
        // 2 Dungeon Level (scry 1: leave on top)
        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{0}:");
        if (scriptScry) {
            addTarget(playerA, TestPlayer.TARGET_SKIP);
        }
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);
        // 3b Twisted Caverns (not Goblin Bazaar: its Treasure token could pay for a spell; no creature, so no target)
        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{0}:");
        setChoice(playerA, false);
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);
        // 4 Lost Level (scry 2: nothing to the bottom, put the two back)
        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{0}:");
        if (scriptScry) {
            addTarget(playerA, TestPlayer.TARGET_SKIP);
            setChoice(playerA, firstLibraryCard); // the order of the two cards on top: the last one chosen is topmost
        }
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);
        // 5a Runestone Caverns: the room's ability resolves; the test then adds its own choices
        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{0}:");
        setChoice(playerA, true); // Runestone Caverns (the first of the two rooms)
    }

    private void useLandDrop() {
        addCard(Zone.HAND, playerA, "Forest");
        playLand(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Forest");
    }

    @Test
    public void test_LandFirstThenSpellPaidWithThatLand() {
        ventureToRunestoneCaverns("Forest", "Llanowar Elves");
        setChoice(playerA, "Forest"); // played first
        setChoice(playerA, true);     // "Play Llanowar Elves?"

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertPermanentCount(playerA, "Forest", 1);
        assertPermanentCount(playerA, "Llanowar Elves", 1);
        assertExileCount(playerA, 0);
    }

    @Test
    public void test_SpellFirstCannotBePaidThenLandIsPlayed() {
        ventureToRunestoneCaverns("Forest", "Llanowar Elves");
        setChoice(playerA, "Llanowar Elves"); // no mana yet: the cast fails, it is not asked again
        setChoice(playerA, true);             // "Play Forest?"

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertPermanentCount(playerA, "Forest", 1);
        assertExileCount(playerA, "Llanowar Elves", 1);
        assertPermanentCount(playerA, "Llanowar Elves", 0);
    }

    @Test
    public void test_LandDropUsedLandCannotBePlayedSpellCan() {
        useLandDrop(); // the Forest of the hand is on the battlefield and pays for the spell
        ventureToRunestoneCaverns("Mountain", "Llanowar Elves");
        setChoice(playerA, "Mountain"); // can't be played (land drop used), not asked again
        setChoice(playerA, true);       // "Play Llanowar Elves?"

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertExileCount(playerA, "Mountain", 1);
        assertPermanentCount(playerA, "Mountain", 0);
        assertPermanentCount(playerA, "Llanowar Elves", 1);
    }

    @Test
    public void test_NothingPlayableTwoLandsLandDropUsed() {
        useLandDrop();
        ventureToRunestoneCaverns("Mountain", "Swamp");
        setChoice(playerA, "Mountain");
        setChoice(playerA, true); // "Play Swamp?"

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertExileCount(playerA, 2);
        assertPermanentCount(playerA, "Forest", 1);
        assertPermanentCount(playerA, "Mountain", 0);
        assertPermanentCount(playerA, "Swamp", 0);
    }

    @Test
    public void test_NothingPlayableTwoSpellsWithoutMana() {
        ventureToRunestoneCaverns("Llanowar Elves", "Grizzly Bears");
        setChoice(playerA, "Llanowar Elves");
        setChoice(playerA, true); // "Play Grizzly Bears?"

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertExileCount(playerA, 2);
    }

    @Test
    public void test_DeclineBoth() {
        ventureToRunestoneCaverns("Forest", "Llanowar Elves");
        setChoice(playerA, TestPlayer.CHOICE_SKIP); // no card chosen = none played

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertExileCount(playerA, 2);
        assertPermanentCount(playerA, "Forest", 0);
    }

    @Test
    public void test_PlayOneDeclineTheOther() {
        ventureToRunestoneCaverns("Forest", "Llanowar Elves");
        setChoice(playerA, "Forest");
        setChoice(playerA, false); // "Play Llanowar Elves?" no

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertPermanentCount(playerA, "Forest", 1);
        assertExileCount(playerA, "Llanowar Elves", 1);
    }

    /**
     * The freeze of issue 8236: the computer player answers yes to every question and nothing can be played (land drop
     * used), so the old loop never ended. The game runs in a helper thread (named like a game thread, as the framework
     * requires) and the test waits for it at most 30 seconds, so the old code FAILS instead of hanging the whole run.
     * (On the old code the abandoned daemon thread keeps spinning until the test JVM exits.)
     */
    @Test
    public void test_ComputerPlayerWithCardsItCannotPlay() throws Exception {
        useLandDrop();
        ventureToRunestoneCaverns("Mountain", "Swamp", false);
        // nothing scripted for the room: the computer player answers every question of it

        setStopAt(1, PhaseStep.END_TURN);
        AtomicReference<Throwable> failure = new AtomicReference<>();
        Thread gameThread = new Thread(() -> {
            try {
                execute();
            } catch (Throwable t) {
                failure.set(t);
            }
        }, ThreadUtils.THREAD_PREFIX_GAME + "-room-loop-test");
        gameThread.setDaemon(true);
        gameThread.start();
        gameThread.join(30_000);
        Assert.assertFalse("The room's effect did not end within 30 seconds (endless question loop)", gameThread.isAlive());
        if (failure.get() != null) {
            throw new AssertionError("The game failed: " + failure.get(), failure.get());
        }

        assertExileCount(playerA, 2);
        assertPermanentCount(playerA, "Forest", 1);
        assertPermanentCount(playerA, "Mountain", 0);
        assertPermanentCount(playerA, "Swamp", 0);
    }
}
