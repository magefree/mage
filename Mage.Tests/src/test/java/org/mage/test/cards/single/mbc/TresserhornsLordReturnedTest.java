package org.mage.test.cards.single.mbc;

import mage.constants.PhaseStep;
import mage.constants.Zone;
import org.junit.Before;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestPlayerBase;

/**
 * Tresserhorn's Lord, Returned {2}{U}{B}{R}
 * <p>
 * Trample, indestructible
 * When Tresserhorn's Lord enters, sacrifice him unless you sacrifice three creatures, pay 3 life, and have target opponent draw three cards.
 * Whenever you sacrifice a creature, draw a card.
 */
public class TresserhornsLordReturnedTest extends CardTestPlayerBase {

    private static final String LORD = "Tresserhorn's Lord, Returned";

    @Before
    public void prepare() {
        addCard(Zone.HAND, playerA, LORD);
        addCard(Zone.BATTLEFIELD, playerA, "Swamp", 3);
        addCard(Zone.BATTLEFIELD, playerA, "Volcanic Island", 2);
    }

    @Test
    public void test_Pay() {
        addCard(Zone.BATTLEFIELD, playerA, "Memnite", 3); // 1/1

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, LORD);
        addTarget(playerA, playerB);
        setChoice(playerA, true);
        setChoice(playerA, "Memnite", 3);
        setChoice(playerA, "Whenever you sacrifice a creature", 2);

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertPermanentCount(playerA, LORD, 1);
        assertGraveyardCount(playerA, "Memnite", 3);
        assertLife(playerA, 17);
        assertHandCount(playerB, 3);
        assertHandCount(playerA, 3);
    }

    @Test
    public void test_Decline() {
        addCard(Zone.BATTLEFIELD, playerA, "Memnite", 3); // 1/1

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, LORD);
        addTarget(playerA, playerB);
        setChoice(playerA, false);

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertGraveyardCount(playerA, LORD, 1);
        assertPermanentCount(playerA, "Memnite", 3);
        assertLife(playerA, 20);
        assertHandCount(playerB, 0);
        assertHandCount(playerA, 1);
    }

    @Test
    public void test_NotEnoughCreatures() {
        addCard(Zone.BATTLEFIELD, playerA, "Memnite", 1); // 1/1

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, LORD);
        addTarget(playerA, playerB);

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertGraveyardCount(playerA, LORD, 1);
        assertPermanentCount(playerA, "Memnite", 1);
        assertLife(playerA, 20);
        assertHandCount(playerB, 0);
    }

    @Test
    public void test_OpponentCantDraw() {
        addCard(Zone.BATTLEFIELD, playerA, "Memnite", 3); // 1/1
        addCard(Zone.BATTLEFIELD, playerB, "Maralen of the Mornsong"); // 2/3

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, LORD);
        addTarget(playerA, playerB);

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertGraveyardCount(playerA, LORD, 1);
        assertPermanentCount(playerA, "Memnite", 3);
    }

    @Test
    public void test_SacrificeItself() {
        addCard(Zone.BATTLEFIELD, playerA, "Memnite", 2); // 1/1

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, LORD);
        addTarget(playerA, playerB);
        setChoice(playerA, true);
        setChoice(playerA, LORD);
        setChoice(playerA, "Memnite", 2);
        setChoice(playerA, "Whenever you sacrifice a creature", 2);

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertGraveyardCount(playerA, LORD, 1);
        assertLife(playerA, 17);
        assertHandCount(playerB, 3);
        assertHandCount(playerA, 3);
    }
}
