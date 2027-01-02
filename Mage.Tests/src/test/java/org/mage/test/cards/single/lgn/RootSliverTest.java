package org.mage.test.cards.single.lgn;

import mage.constants.PhaseStep;
import mage.constants.Zone;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestPlayerBase;

public class RootSliverTest extends CardTestPlayerBase {

    // This spell can't be countered.
    // Sliver spells can't be countered.
    private static final String rootSliver = "Root Sliver"; // {3}{G}

    // Flash
    // When Mystic Snake enters the battlefield, counter target spell.
    private static final String mysticSnake = "Mystic Snake"; // {1}{G}{U}{U}

    @Test
    public void test_CounteredBySpell() {
        addCard(Zone.BATTLEFIELD, playerA, rootSliver);
        addCard(Zone.HAND, playerA, "Muscle Sliver"); // {1}{G}
        addCard(Zone.BATTLEFIELD, playerA, "Forest", 2);
        addCard(Zone.HAND, playerB, "Counterspell");
        addCard(Zone.BATTLEFIELD, playerB, "Island", 2);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Muscle Sliver");
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerB, "Counterspell", "Muscle Sliver", "Muscle Sliver");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertGraveyardCount(playerB, "Counterspell", 1);
        assertPermanentCount(playerA, "Muscle Sliver", 1);
    }

    @Test
    public void test_CounteredByAbility() {
        addCard(Zone.BATTLEFIELD, playerA, rootSliver);
        addCard(Zone.HAND, playerA, "Muscle Sliver"); // {1}{G}
        addCard(Zone.BATTLEFIELD, playerA, "Forest", 2);
        addCard(Zone.HAND, playerB, mysticSnake);
        addCard(Zone.BATTLEFIELD, playerB, "Tropical Island", 4);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Muscle Sliver");
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerB, mysticSnake, null, "Muscle Sliver");
        addTarget(playerB, "Muscle Sliver");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertPermanentCount(playerB, mysticSnake, 1);
        assertPermanentCount(playerA, "Muscle Sliver", 1);
    }

    @Test
    public void test_NonSliverCanBeCounteredByAbility() {
        addCard(Zone.BATTLEFIELD, playerA, rootSliver);
        addCard(Zone.HAND, playerA, "Grizzly Bears"); // {1}{G}
        addCard(Zone.BATTLEFIELD, playerA, "Forest", 2);
        addCard(Zone.HAND, playerB, mysticSnake);
        addCard(Zone.BATTLEFIELD, playerB, "Tropical Island", 4);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Grizzly Bears");
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerB, mysticSnake, null, "Grizzly Bears");
        addTarget(playerB, "Grizzly Bears");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertPermanentCount(playerB, mysticSnake, 1);
        assertGraveyardCount(playerA, "Grizzly Bears", 1);
    }
}
