package org.mage.test.cards.single.mbc;

import mage.constants.PhaseStep;
import mage.constants.Zone;
import org.junit.Before;
import org.junit.Test;
import org.mage.test.player.TestPlayer;
import org.mage.test.serverside.base.CardTestCommander4Players;

/**
 * Itazura, Lingering Wick {2}{U}{R}
 * <p>
 * At the beginning of your upkeep, exile the top three cards of your library. Each opponent secretly chooses a number 0 or greater. Then those numbers are revealed. Choose an opponent with the highest number. Itazura deals that much damage to them, then they may cast a spell from among those cards without paying its mana cost. You put a card from among them that wasn't cast this way into your hand.
 */
public class ItazuraLingeringWickMultiplayerTest extends CardTestCommander4Players {

    private static final String ITAZURA = "Itazura, Lingering Wick";

    @Before
    public void prepare() {
        skipInitShuffling();
        addCard(Zone.BATTLEFIELD, playerA, ITAZURA);
        addCard(Zone.LIBRARY, playerA, "Forest");
        addCard(Zone.LIBRARY, playerA, "Hill Giant");
        addCard(Zone.LIBRARY, playerA, "Lightning Bolt");
    }

    @Test
    public void test_HighestNumber_DamageAndCast() {
        setChoice(playerB, "X=3");
        setChoice(playerC, "X=5");
        setChoice(playerD, "X=0");
        setChoice(playerC, "Lightning Bolt");
        setChoice(playerC, true);
        addTarget(playerC, playerA);
        setChoice(playerA, "Hill Giant");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.PRECOMBAT_MAIN);
        execute();

        assertLife(playerA, 17);
        assertLife(playerB, 20);
        assertLife(playerC, 15);
        assertLife(playerD, 20);
        assertGraveyardCount(playerA, "Lightning Bolt", 1);
        assertHandCount(playerA, "Hill Giant", 1);
        assertExileCount(playerA, "Forest", 1);
    }

    @Test
    public void test_Tie_ControllerChooses() {
        setChoice(playerB, "X=4");
        setChoice(playerC, "X=4");
        setChoice(playerD, "X=1");
        setChoice(playerA, "PlayerB");
        setChoice(playerB, TestPlayer.CHOICE_SKIP);
        setChoice(playerA, "Lightning Bolt");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.PRECOMBAT_MAIN);
        execute();

        assertLife(playerB, 16);
        assertLife(playerC, 20);
        assertHandCount(playerA, "Lightning Bolt", 1);
        assertExileCount(playerA, 2);
    }
}
