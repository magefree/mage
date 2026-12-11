package org.mage.test.serverside;

import mage.constants.PhaseStep;
import mage.constants.Zone;
import mage.players.PlayableObjectStats;
import mage.players.Player;
import mage.view.CardView;
import mage.view.GameView;
import org.junit.Assert;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestCommanderDuelBase;

import java.util.Arrays;
import java.util.List;

/**
 * GUI tests: real costs to pay instead printed costs, commander games
 *
 * @author DarioBarrabinoDev
 */
public class PlayableCostsCommanderTest extends CardTestCommanderDuelBase {

    @Test
    public void test_Cost_WithFreeAlternativeCost() {
        // Deadly Rollick: if you control a commander, you may cast this card without paying its mana cost
        addCard(Zone.BATTLEFIELD, playerA, "Swamp", 6);
        addCard(Zone.BATTLEFIELD, playerB, "Grizzly Bears", 1); // something to target
        addCard(Zone.HAND, playerA, "Deadly Rollick", 1); // {3}{B}

        runCode("no commander on battlefield", 1, PhaseStep.PRECOMBAT_MAIN, playerA, (info, player, game) -> {
            Assert.assertEquals("must show the printed cost",
                    Arrays.asList("{3}{B}"), getStats(player).getPlayableCostsToPay());
        });

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Ob Nixilis of the Black Oath");

        // all lands are tapped now, so only the free cast is left
        runCode("commander on battlefield", 1, PhaseStep.POSTCOMBAT_MAIN, playerA, (info, player, game) -> {
            PlayableObjectStats stats = getStats(player);
            List<String> costsToPay = stats.getPlayableCostsToPay();
            Assert.assertTrue("must be playable without any mana", stats.getPlayableAmount() > 0);
            Assert.assertTrue("must show the printed cost: " + costsToPay, costsToPay.contains("{3}{B}"));
            Assert.assertTrue("must show the free cast: " + costsToPay, costsToPay.contains("{0}"));
        });

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertPermanentCount(playerA, "Ob Nixilis of the Black Oath", 1);
    }

    private PlayableObjectStats getStats(Player player) {
        GameView gameView = getGameView(player);
        CardView cardView = gameView.getMyHand().values().stream()
                .filter(c -> c.getName().equals("Deadly Rollick")).findFirst().get();
        return gameView.getCanPlayObjects().getStats(cardView.getId());
    }

    private String getCommanderCost(Player player, String cardName) {
        return getGameView(player).getPlayers().stream()
                .filter(p -> p.getPlayerId().equals(player.getId()))
                .findFirst().get()
                .getCommandObjectList().stream()
                .filter(c -> c instanceof CardView)
                .map(c -> (CardView) c)
                .filter(c -> c.getName().equals(cardName))
                .findFirst().get().getManaCostStr();
    }

    @Test
    public void test_CommanderTax_WithoutGeneric() {
        // the tax is added as another generic cost instead of being merged into the printed one,
        // so it shows up at the end: {B}{B} plus {2} reads as {B}{B}{2}
        addCard(Zone.COMMAND, playerA, "Black Knight", 1); // {B}{B}
        addCard(Zone.BATTLEFIELD, playerA, "Swamp", 6); // 2 + 4
        addCard(Zone.HAND, playerB, "Lightning Bolt", 2);
        addCard(Zone.BATTLEFIELD, playerB, "Mountain", 2);

        runCode("tax 0", 1, PhaseStep.PRECOMBAT_MAIN, playerA, (info, player, game) -> {
            Assert.assertEquals("no tax yet", "{B}{B}", getCommanderCost(player, "Black Knight"));
        });

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Black Knight");
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerB, "Lightning Bolt", "Black Knight");
        setChoice(playerA, true); // put to command zone again
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);

        runCode("tax 2", 1, PhaseStep.POSTCOMBAT_MAIN, playerA, (info, player, game) -> {
            Assert.assertEquals("must show the tax after one cast", "{B}{B}{2}", getCommanderCost(player, "Black Knight"));
        });

        castSpell(1, PhaseStep.POSTCOMBAT_MAIN, playerA, "Black Knight");
        waitStackResolved(1, PhaseStep.POSTCOMBAT_MAIN);
        castSpell(1, PhaseStep.POSTCOMBAT_MAIN, playerB, "Lightning Bolt", "Black Knight");
        setChoice(playerA, true); // put to command zone again
        waitStackResolved(1, PhaseStep.POSTCOMBAT_MAIN);

        runCode("tax 4", 3, PhaseStep.PRECOMBAT_MAIN, playerA, (info, player, game) -> {
            Assert.assertEquals("must show the tax after two casts", "{B}{B}{4}", getCommanderCost(player, "Black Knight"));
        });

        setStrictChooseMode(true);
        setStopAt(3, PhaseStep.END_TURN);
        execute();
    }

    @Test
    public void test_CommanderTax_WithGeneric() {
        // same here, the printed {2} and the {2} of the tax are not merged into {4}
        addCard(Zone.COMMAND, playerA, "Alley Strangler", 1); // {2}{B}
        addCard(Zone.BATTLEFIELD, playerA, "Swamp", 3);
        addCard(Zone.HAND, playerB, "Lightning Bolt", 1);
        addCard(Zone.BATTLEFIELD, playerB, "Mountain", 1);

        runCode("tax 0", 1, PhaseStep.PRECOMBAT_MAIN, playerA, (info, player, game) -> {
            Assert.assertEquals("no tax yet", "{2}{B}", getCommanderCost(player, "Alley Strangler"));
        });

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Alley Strangler");
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerB, "Lightning Bolt", "Alley Strangler");
        setChoice(playerA, true); // put to command zone again
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);

        runCode("tax 2", 1, PhaseStep.POSTCOMBAT_MAIN, playerA, (info, player, game) -> {
            Assert.assertEquals("tax is not merged into the printed generic cost", "{2}{B}{2}", getCommanderCost(player, "Alley Strangler"));
        });

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();
    }
}
