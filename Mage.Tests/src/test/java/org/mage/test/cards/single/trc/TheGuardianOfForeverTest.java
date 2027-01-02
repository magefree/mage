package org.mage.test.cards.single.trc;

import mage.constants.PhaseStep;
import mage.constants.Zone;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestPlayerBase;

/**
 * The Guardian of Forever {3}
 * <p>
 * Defender
 * {4}, Sacrifice another nontoken creature: Return that card to the battlefield under its owner's control at the beginning of the next end step.
 */
public class TheGuardianOfForeverTest extends CardTestPlayerBase {

    @Test
    public void test_ReturnNextEndStep() {
        addCard(Zone.BATTLEFIELD, playerA, "The Guardian of Forever");
        addCard(Zone.BATTLEFIELD, playerA, "Memnite"); // 1/1
        addCard(Zone.BATTLEFIELD, playerA, "Island", 4);

        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{4}, Sacrifice");
        setChoice(playerA, "Memnite");
        checkPermanentCount("permanents", 1, PhaseStep.POSTCOMBAT_MAIN,
                playerA, "Memnite", 0);

        setStrictChooseMode(true);
        setStopAt(2, PhaseStep.UPKEEP);
        execute();

        assertPermanentCount(playerA, "Memnite", 1);
    }

    @Test
    public void test_CantSacrificeTokenOrItself() {
        addCard(Zone.BATTLEFIELD, playerA, "The Guardian of Forever");
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 6);
        addCard(Zone.HAND, playerA, "Dragon Fodder"); // {1}{R} Create two 1/1 red Goblin creature tokens

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Dragon Fodder");
        checkPlayableAbility("playable", 1, PhaseStep.POSTCOMBAT_MAIN,
                playerA, "{4}, Sacrifice", false);

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertPermanentCount(playerA, "Goblin Token", 2);
    }
}
