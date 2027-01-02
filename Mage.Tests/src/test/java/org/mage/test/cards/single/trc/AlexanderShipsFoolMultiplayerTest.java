package org.mage.test.cards.single.trc;

import mage.constants.PhaseStep;
import mage.constants.Zone;
import org.junit.Assert;
import org.junit.Test;
import org.mage.test.player.TestPlayer;
import org.mage.test.serverside.base.CardTestCommander4Players;

import java.util.stream.Stream;

import static org.junit.Assert.*;

/**
 * Alexander, Ship's Fool {3}{R}{W}
 * <p>
 * Vigilance, haste
 * {T}: Each player reveals the top card of their library, then draws a card. Alexander deals X damage to a random opponent, where X is the greatest mana value among cards revealed this way.
 */
public class AlexanderShipsFoolMultiplayerTest extends CardTestCommander4Players {

    @Test
    public void test_OnlyLands() {
        addCard(Zone.BATTLEFIELD, playerA, "Alexander, Ship's Fool");
        skipInitShuffling();

        for (TestPlayer p : new TestPlayer[]{playerA, playerB, playerC, playerD}) {
            removeAllCardsFromLibrary(p);
            addCard(Zone.LIBRARY, p, "Forest", 5);
        }
        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Each player");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        assertLife(playerA, 20);
        assertLife(playerB, 20);
        assertLife(playerC, 20);
        assertLife(playerD, 20);
        assertHandCount(playerB, 1);
    }

    @Test
    public void test_CardWithX() {
        addCard(Zone.BATTLEFIELD, playerA, "Alexander, Ship's Fool");
        skipInitShuffling();

        for (TestPlayer p : new TestPlayer[]{playerA, playerB, playerC, playerD}) {
            removeAllCardsFromLibrary(p);
            addCard(Zone.LIBRARY, p, "Forest", 1);
            addCard(Zone.LIBRARY, p, "Fireball", 1);
            addCard(Zone.LIBRARY, p, "Forest", 1);
        }
        addCard(Zone.LIBRARY, playerC, "Fire // Ice"); // Fire deals 2 damage divided as you choose among one or two targets
        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Each player");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        assertLife(playerA, 20);
        assertEquals(56, playerB.getLife() + playerC.getLife() + playerD.getLife());
    }

    @Test
    public void test_AllPlayersReveal() {
        addCard(Zone.BATTLEFIELD, playerA, "Alexander, Ship's Fool");
        skipInitShuffling();
        addCard(Zone.LIBRARY, playerA, "Forest");
        addCard(Zone.LIBRARY, playerA, "Island");
        addCard(Zone.LIBRARY, playerB, "Alpine Grizzly"); // 4/2
        addCard(Zone.LIBRARY, playerC, "Emrakul, the Aeons Torn"); // 15/15 flying
        addCard(Zone.LIBRARY, playerD, "Mountain");

        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Each player reveals");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertHandCount(playerA, "Forest", 1);
        assertHandCount(playerB, "Alpine Grizzly", 1);
        assertHandCount(playerC, "Emrakul, the Aeons Torn", 1);
        assertHandCount(playerD, "Mountain", 1);
        assertLife(playerA, 20);
        long damaged = Stream.of(playerB, playerC, playerD)
                .filter(p -> currentGame.getPlayer(p.getId()).getLife() == 5)
                .count();
        Assert.assertEquals(1, damaged);
        Assert.assertEquals(45, Stream.of(playerB, playerC, playerD)
                .mapToInt(p -> currentGame.getPlayer(p.getId()).getLife()).sum());
    }
}
