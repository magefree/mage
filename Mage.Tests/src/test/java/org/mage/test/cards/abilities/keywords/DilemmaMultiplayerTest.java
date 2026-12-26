package org.mage.test.cards.abilities.keywords;

import mage.constants.PhaseStep;
import mage.constants.Zone;
import mage.counters.CounterType;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestMultiPlayerBase;

/**
 * 700.17
 * Some abilities trigger when a player "faces a dilemma." A player faces a dilemma whenever they
 * choose one or more modes for a spell or ability. Some effects refer to whether a player has
 * "faced a dilemma this turn." This means that player has chosen one or more modes for a spell or
 * ability this turn. An effect that refers to the number of dilemmas a player has faced in a turn
 * counts the number of spells and/or abilities the player has chosen one or more modes for that
 * turn.
 * <p>
 * 700.2e
 * Some spells and abilities specify that a player other than their controller chooses a mode for
 * it. In that case, the other player does so when the spell or ability's controller normally
 * would do so. If there is more than one other player who could make such a choice, the spell or
 * ability's controller decides which of those players will make the choice.
 *
 * @author JayDi85
 */
public class DilemmaMultiplayerTest extends CardTestMultiPlayerBase {

    @Test
    public void test_OpponentChoosesModes_OnlyChosenOpponentFacesDilemma() {
        // Player order (RangeOfInfluence.ONE): A -> D -> C -> B; A's opponents in range are B and D

        // Whenever you face a dilemma, put a +1/+1 counter on this creature.
        addCard(Zone.BATTLEFIELD, playerA, "Melkotian Adjudicator");
        // Whenever you face a dilemma, put a +1/+1 counter on this creature.
        addCard(Zone.BATTLEFIELD, playerB, "Melkotian Adjudicator");
        // Whenever you face a dilemma, put a +1/+1 counter on this creature.
        addCard(Zone.BATTLEFIELD, playerD, "Melkotian Adjudicator");
        // An opponent chooses one -- You draw three cards / Destroy up to two target creatures that player controls...
        addCard(Zone.HAND, playerA, "Fatal Lore"); // {2}{B}{B}
        addCard(Zone.BATTLEFIELD, playerA, "Swamp", 4);

        // PlayerA chooses PlayerD (not PlayerB) to choose the mode; only PlayerD faces a dilemma
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Fatal Lore");
        setChoice(playerA, playerD.getName()); // opponent chosen to pick mode
        setModeChoice(playerD, "1"); // playerA draws three cards

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertGraveyardCount(playerA, "Fatal Lore", 1);
        assertHandCount(playerA, 1 + 3); // 1 from T1 multiplayer draw step + 3 from Fatal Lore
        assertCounterCount(playerA, "Melkotian Adjudicator", CounterType.P1P1, 0);
        assertCounterCount(playerB, "Melkotian Adjudicator", CounterType.P1P1, 0);
        assertCounterCount(playerD, "Melkotian Adjudicator", CounterType.P1P1, 1);
    }
}
