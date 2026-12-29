package org.mage.test.cards.single.trk;

import mage.constants.PhaseStep;
import mage.constants.Zone;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestPlayerBase;

/**
 * Blastoneuron {3}{B}
 * <p>
 * Flying
 * When this creature enters, exile target creature card with mana value 3 or less from your graveyard. Create a token that's a copy of it. That token gains haste. Sacrifice it at the beginning of the next end step.
 * Whenever one or more cards leave your graveyard, each opponent loses 1 life and you gain 1 life.
 */
public class BlastoneuronTest extends CardTestPlayerBase {

    @Test
    public void test_CopyAndTrigger() {
        addCard(Zone.HAND, playerA, "Blastoneuron");
        addCard(Zone.BATTLEFIELD, playerA, "Swamp", 4);
        addCard(Zone.GRAVEYARD, playerA, "Grizzly Bears"); // 2/2

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Blastoneuron");
        addTarget(playerA, "Grizzly Bears");

        setStrictChooseMode(true);
        checkPermanentCount("permanents", 1, PhaseStep.POSTCOMBAT_MAIN,
                playerA, "Grizzly Bears", 1);

        setStopAt(2, PhaseStep.UPKEEP);
        execute();

        assertExileCount(playerA, "Grizzly Bears", 1);
        assertPermanentCount(playerA, "Grizzly Bears", 0);
        assertLife(playerB, 19);
        assertLife(playerA, 21);
    }

    @Test
    public void test_ManaValueFour() {
        addCard(Zone.HAND, playerA, "Blastoneuron");
        addCard(Zone.BATTLEFIELD, playerA, "Swamp", 4);
        addCard(Zone.GRAVEYARD, playerA, "Hill Giant"); // 3/3

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Blastoneuron");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        assertGraveyardCount(playerA, "Hill Giant", 1);
        assertPermanentCount(playerA, "Hill Giant", 0);
        assertLife(playerA, 20);
    }

    @Test
    public void test_HasteAndSacrifice() {
        setStrictChooseMode(true);
        addCard(Zone.HAND, playerA, "Blastoneuron");
        addCard(Zone.BATTLEFIELD, playerA, "Swamp", 4);
        addCard(Zone.GRAVEYARD, playerA, "Elvish Visionary"); // 1/1, When this creature enters, draw a card
        addCard(Zone.BATTLEFIELD, playerA, "Blood Artist"); // 0/1
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Blastoneuron");
        addTarget(playerA, "Elvish Visionary");
        setChoice(playerA, "Whenever one or more cards leave");
        attack(1, playerA, "Elvish Visionary");
        addTarget(playerA, playerB);

        setStopAt(2, PhaseStep.UPKEEP);
        execute();

        assertHandCount(playerA, 1);
        assertPermanentCount(playerA, "Elvish Visionary", 0);
        assertLife(playerB, 20 - 1 - 1 - 1);
    }

    @Test
    public void test_OpponentsGraveyard() {
        addCard(Zone.HAND, playerA, "Blastoneuron");
        addCard(Zone.BATTLEFIELD, playerA, "Swamp", 4);
        addCard(Zone.GRAVEYARD, playerB, "Grizzly Bears"); // 2/2

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Blastoneuron");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertGraveyardCount(playerB, "Grizzly Bears", 1);
    }
}
