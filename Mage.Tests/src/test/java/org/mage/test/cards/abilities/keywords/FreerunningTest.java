package org.mage.test.cards.abilities.keywords;

import mage.constants.PhaseStep;
import mage.constants.Zone;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestCommanderDuelBase;

/**
 * @author TheElk801
 */
public class FreerunningTest extends CardTestCommanderDuelBase {

    private static final String vision = "Eagle Vision";

    @Test
    public void testRegular() {
        addCard(Zone.BATTLEFIELD, playerA, "Island", 5);
        addCard(Zone.HAND, playerA, vision);

        castSpell(1, PhaseStep.POSTCOMBAT_MAIN, playerA, vision);

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertHandCount(playerA, 3);
        assertTappedCount("Island", true, 5);
    }

    private static final String poisoner = "Hired Poisoner";

    @Test
    public void testAssassin() {
        addCard(Zone.BATTLEFIELD, playerA, "Island", 2);
        addCard(Zone.BATTLEFIELD, playerA, poisoner);
        addCard(Zone.HAND, playerA, vision);

        attack(1, playerA, poisoner, playerB);

        castSpell(1, PhaseStep.POSTCOMBAT_MAIN, playerA, vision);
        setChoice(playerA, "Cast with Freerunning alternative cost: {1}{U} (source: Eagle Vision");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertHandCount(playerA, 3);
    }

    private static final String goblin = "Raging Goblin";

    @Test
    public void testCommander() {
        addCard(Zone.BATTLEFIELD, playerA, "Volcanic Island", 2 + 1);
        addCard(Zone.COMMAND, playerA, goblin);
        addCard(Zone.HAND, playerA, vision);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, goblin);

        attack(1, playerA, goblin, playerB);

        castSpell(1, PhaseStep.POSTCOMBAT_MAIN, playerA, vision);
        setChoice(playerA, "Cast with Freerunning alternative cost: {1}{U} (source: Eagle Vision");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertHandCount(playerA, 3);
    }

    @Test
    public void testNeither() {
        addCard(Zone.BATTLEFIELD, playerA, "Volcanic Island", 5 + 1);
        addCard(Zone.HAND, playerA, goblin);
        addCard(Zone.HAND, playerA, vision);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, goblin);

        attack(1, playerA, goblin, playerB);

        castSpell(1, PhaseStep.POSTCOMBAT_MAIN, playerA, vision);

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertHandCount(playerA, 3);
        assertTappedCount("Volcanic Island", true, 5 + 1);
    }

    @Test
    public void testEzioLateCast() {
        addCard(Zone.BATTLEFIELD, playerA, "Swamp", 6);
        addCard(Zone.BATTLEFIELD, playerA, poisoner);
        addCard(Zone.HAND, playerA, "Ezio Auditore da Firenze");
        addCard(Zone.HAND, playerA, "Royal Assassin");

        attack(1, playerA, poisoner, playerB);

        castSpell(1, PhaseStep.POSTCOMBAT_MAIN, playerA, "Ezio Auditore da Firenze");
        waitStackResolved(1, PhaseStep.POSTCOMBAT_MAIN);

        checkPlayableAbility("freerunning available", 1, PhaseStep.POSTCOMBAT_MAIN, playerA, "Cast Royal Assassin", true);
        castSpell(1, PhaseStep.POSTCOMBAT_MAIN, playerA, "Royal Assassin");
        setChoice(playerA, "Cast with Freerunning alternative cost: {B}{B} (source: Royal Assassin");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertPermanentCount(playerA, "Royal Assassin", 1);
        assertTappedCount("Swamp", true, 4);

    }
}
