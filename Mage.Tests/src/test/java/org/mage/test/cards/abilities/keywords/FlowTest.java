package org.mage.test.cards.abilities.keywords;

import mage.constants.PhaseStep;
import mage.constants.Zone;
import mage.counters.CounterType;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestPlayerBase;

// TODO: Cite CR once relevant rule is available.
// Flow {3}
// {3}, Discard this card:
// Draw a card.
// When you do, put a +1/+1 counter on target creature you control.
// Flow only as a sorcery.
public class FlowTest extends CardTestPlayerBase {

    @Test
    public void flowDrawsAndAddsCounter() {
        addCard(Zone.BATTLEFIELD, playerA, "Island", 3);
        addCard(Zone.BATTLEFIELD, playerA, "Silvercoat Lion");
        addCard(Zone.HAND, playerA, "Chordatan Shallows");
        addCard(Zone.LIBRARY, playerA, "Forest");
        skipInitShuffling();

        setStrictChooseMode(true);
        addTarget(playerA, "Silvercoat Lion");
        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Flow {3}");

        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertGraveyardCount(playerA, "Chordatan Shallows", 1);
        assertHandCount(playerA, "Forest", 1);
        assertCounterCount(playerA, "Silvercoat Lion", CounterType.P1P1, 1);
    }

    @Test
    public void flowDrawsWithNoCreatures() {
        addCard(Zone.BATTLEFIELD, playerA, "Island", 3);
        addCard(Zone.HAND, playerA, "Chordatan Shallows");
        addCard(Zone.LIBRARY, playerA, "Forest");
        skipInitShuffling();

        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Flow {3}");

        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertGraveyardCount(playerA, "Chordatan Shallows", 1);
        assertHandCount(playerA, "Forest", 1);
    }

    @Test
    public void opponentCanRespondToReflexiveTrigger() {
        addCard(Zone.BATTLEFIELD, playerA, "Island", 3);
        addCard(Zone.BATTLEFIELD, playerA, "Silvercoat Lion");
        addCard(Zone.HAND, playerA, "Chordatan Shallows");
        addCard(Zone.LIBRARY, playerA, "Forest");
        addCard(Zone.BATTLEFIELD, playerB, "Mountain");
        addCard(Zone.HAND, playerB, "Shock");
        skipInitShuffling();

        setStrictChooseMode(true);
        addTarget(playerA, "Silvercoat Lion");
        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Flow {3}");
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerB, "Shock", "Silvercoat Lion",
                "Put a +1/+1 counter on target creature you control", StackClause.WHILE_ON_STACK);

        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertHandCount(playerA, "Forest", 1);
        assertGraveyardCount(playerA, "Chordatan Shallows", 1);
        assertGraveyardCount(playerA, "Silvercoat Lion", 1);
        assertGraveyardCount(playerB, "Shock", 1);
    }

    @Test
    public void flowCanOnlyBeActivatedAsSorcery() {
        addCard(Zone.BATTLEFIELD, playerA, "Island", 3);
        addCard(Zone.BATTLEFIELD, playerA, "Silvercoat Lion");
        addCard(Zone.HAND, playerA, "Chordatan Shallows");

        checkPlayableAbility("main phase", 1, PhaseStep.PRECOMBAT_MAIN, playerA, "Flow {3}", true);
        checkPlayableAbility("combat step", 1, PhaseStep.BEGIN_COMBAT, playerA, "Flow {3}", false);
        checkPlayableAbility("opponent's turn", 2, PhaseStep.PRECOMBAT_MAIN, playerA, "Flow {3}", false);

        setStopAt(2, PhaseStep.BEGIN_COMBAT);
        execute();
    }
}
