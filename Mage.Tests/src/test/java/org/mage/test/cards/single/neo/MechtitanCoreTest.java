package org.mage.test.cards.single.neo;

import mage.constants.PhaseStep;
import mage.constants.Zone;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestPlayerBase;

public class MechtitanCoreTest extends CardTestPlayerBase {

    private void createServos(int count) {
        for (int i = 0; i < count; i++) {
            activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{2}, {T}: Create a 1/1");
            waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);
            if (i < count - 1) {
                activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{3}: Untap");
                waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);
            }
        }
    }

    @Test
    public void testTokens() {
        addCard(Zone.BATTLEFIELD, playerA, "Mechtitan Core");
        addCard(Zone.BATTLEFIELD, playerA, "Retrofitter Foundry");
        addCard(Zone.BATTLEFIELD, playerA, "Island", 25);

        createServos(4);

        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{5}, Exile {this} and four other");
        setChoice(playerA, "Servo Token");
        setChoice(playerA, "Servo Token");
        setChoice(playerA, "Servo Token");
        setChoice(playerA, "Servo Token");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertPermanentCount(playerA, "Mechtitan Core", 0);
        assertTokenCount(playerA, "Servo Token", 0);
        assertTokenCount(playerA, "Mechtitan", 1);
    }

    @Test
    public void testMixed() {
        addCard(Zone.BATTLEFIELD, playerA, "Mechtitan Core");
        addCard(Zone.BATTLEFIELD, playerA, "Retrofitter Foundry");
        addCard(Zone.BATTLEFIELD, playerA, "Ornithopter");
        addCard(Zone.BATTLEFIELD, playerA, "Island", 25);

        createServos(3);

        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{5}, Exile {this} and four other");
        setChoice(playerA, "Ornithopter");
        setChoice(playerA, "Servo Token");
        setChoice(playerA, "Servo Token");
        setChoice(playerA, "Servo Token");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertPermanentCount(playerA, "Mechtitan Core", 0);
        assertTokenCount(playerA, "Servo Token", 0);
        assertPermanentCount(playerA, "Ornithopter", 0);
        assertTokenCount(playerA, "Mechtitan", 1);
    }

    @Test
    public void testReturn() {
        addCard(Zone.BATTLEFIELD, playerA, "Mechtitan Core");
        addCard(Zone.BATTLEFIELD, playerA, "Retrofitter Foundry");
        addCard(Zone.BATTLEFIELD, playerA, "Ornithopter");
        addCard(Zone.BATTLEFIELD, playerA, "Island", 29);
        addCard(Zone.BATTLEFIELD, playerA, "Plains", 8);
        addCard(Zone.HAND, playerA, "Wrath of God");

        createServos(3);

        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{5}, Exile {this} and four other");
        setChoice(playerA, "Ornithopter");
        setChoice(playerA, "Servo Token");
        setChoice(playerA, "Servo Token");
        setChoice(playerA, "Servo Token");

        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Wrath of God");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertTokenCount(playerA, "Mechtitan", 0);
        assertPermanentCount(playerA, "Ornithopter", 1);
        assertTapped("Ornithopter", true);
    }
}
