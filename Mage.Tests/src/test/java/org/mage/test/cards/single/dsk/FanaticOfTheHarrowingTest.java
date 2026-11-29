package org.mage.test.cards.single.dsk;

import mage.abilities.Ability;
import mage.constants.Outcome;
import mage.constants.PhaseStep;
import mage.constants.RangeOfInfluence;
import mage.constants.Zone;
import mage.game.Game;
import mage.players.Player;
import mage.target.Target;
import mage.target.common.TargetDiscard;
import org.junit.Test;
import org.mage.test.player.TestComputerPlayer;
import org.mage.test.player.TestPlayer;
import org.mage.test.serverside.base.CardTestCommander4Players;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class FanaticOfTheHarrowingTest extends CardTestCommander4Players {

    private final List<String> discardChoices = new ArrayList<>();

    @Override
    protected TestPlayer createPlayer(String name, RangeOfInfluence range) {
        return new DiscardTrackingPlayer(new TestComputerPlayer(name, range));
    }

    private class DiscardTrackingPlayer extends TestPlayer {

        DiscardTrackingPlayer(TestComputerPlayer player) {
            super(player);
        }

        DiscardTrackingPlayer(DiscardTrackingPlayer player) {
            super(player);
        }

        @Override
        public TestPlayer copy() {
            return new DiscardTrackingPlayer(this);
        }

        @Override
        public boolean choose(Outcome outcome, Target target, Ability source, Game game, Map<String, Serializable> options) {
            if (target instanceof TargetDiscard || target.getOriginalTarget() instanceof TargetDiscard) {
                for (Player player : game.getPlayers().values()) {
                    assertTrue("No discard should be visible while players are choosing",
                            player.getGraveyard().isEmpty());
                }
                discardChoices.add(getName());
            }
            return super.choose(outcome, target, source, game, options);
        }
    }

    private void prepareDiscards(TestPlayer... players) {
        setStrictChooseMode(true);
        for (TestPlayer player : players) {
            addCard(Zone.HAND, player, "Forest");
            addCard(Zone.HAND, player, "Island");
            setChoice(player, "Forest");
        }
        addCard(Zone.BATTLEFIELD, playerB, "Plains");
        addCard(Zone.BATTLEFIELD, playerB, "Fanatic of the Harrowing");
        addCard(Zone.HAND, playerB, "Ephemerate");
    }

    @Test
    public void activePlayerChoosesFirstAndEveryoneChoosesBeforeDiscarding() {
        prepareDiscards(playerA, playerB, playerC, playerD);
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerB, "Ephemerate", "Fanatic of the Harrowing");
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertEquals(Arrays.asList("PlayerA", "PlayerD", "PlayerC", "PlayerB"), discardChoices);
        assertGraveyardCount(playerA, "Forest", 1);
        assertGraveyardCount(playerB, "Forest", 1);
        assertGraveyardCount(playerC, "Forest", 1);
        assertGraveyardCount(playerD, "Forest", 1);
        assertHandCount(playerB, 2);
    }

    @Test
    public void choicesFollowReversedTurnOrder() {
        prepareDiscards(playerA, playerB, playerC, playerD);
        addCard(Zone.BATTLEFIELD, playerA, "Aeon Engine");
        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}, Exile {this}:");
        castSpell(1, PhaseStep.POSTCOMBAT_MAIN, playerB, "Ephemerate", "Fanatic of the Harrowing");
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertExileCount(playerA, "Aeon Engine", 1);
        assertEquals(Arrays.asList("PlayerA", "PlayerB", "PlayerC", "PlayerD"), discardChoices);
    }

    @Test
    public void choicesStartAfterActivePlayerWhoLeft() {
        prepareDiscards(playerA, playerB, playerD);
        concede(3, PhaseStep.PRECOMBAT_MAIN, playerC);
        castSpell(3, PhaseStep.POSTCOMBAT_MAIN, playerB, "Ephemerate", "Fanatic of the Harrowing");
        setStopAt(3, PhaseStep.END_TURN);
        execute();

        assertFalse(playerC.isInGame());
        assertEquals(Arrays.asList("PlayerB", "PlayerA", "PlayerD"), discardChoices);
    }
}
