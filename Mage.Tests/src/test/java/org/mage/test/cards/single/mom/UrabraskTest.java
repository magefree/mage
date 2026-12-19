package org.mage.test.cards.single.mom;

import mage.constants.PhaseStep;
import mage.constants.Zone;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestPlayerBase;

/**
 * @author Adamychen
 */
public class UrabraskTest extends CardTestPlayerBase {

    /**
     * {@link mage.cards.u.Urabrask Urabrask // The Great Work}
     */
    private static final String urabrask = "Urabrask";
    private static final String dualShot = "Dual Shot";
    private static final String shock = "Shock";
    private static final String terror = "Tolarian Terror";

    @Test
    public void test_TheGreatWork_SpellCounteredByWardIsExiled() {
        addCard(Zone.BATTLEFIELD, playerA, urabrask, 1);
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 5);
        addCard(Zone.HAND, playerA, shock, 3);
        addCard(Zone.GRAVEYARD, playerA, dualShot, 1);
        addCard(Zone.BATTLEFIELD, playerB, terror, 1);

        // Turn 1: cast 3 instants so Urabrask can transform into The Great Work
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, shock, playerB);
        addTarget(playerA, playerB); // Urabrask trigger
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, shock, playerB);
        addTarget(playerA, playerB); // Urabrask trigger
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, shock, playerB);
        addTarget(playerA, playerB); // Urabrask trigger
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);
        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{R}: Exile ");
        addTarget(playerA, playerB); // Chapter I target opponent

        // Turn 5: Chapter III resolves, allowing casting instants/sorceries from graveyard and returning Urabrask
        waitStackResolved(5, PhaseStep.PRECOMBAT_MAIN);
        castSpell(5, PhaseStep.PRECOMBAT_MAIN, playerA, dualShot, terror);
        addTarget(playerA, playerB); // Urabrask trigger target opponent
        setChoice(playerA, false); // Do not pay Ward {2}

        setStrictChooseMode(true);
        setStopAt(5, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        // Dual Shot was cast from graveyard via The Great Work and countered by Ward -> must be exiled, not in graveyard
        assertExileCount(playerA, dualShot, 1);
        assertGraveyardCount(playerA, dualShot, 0);
        assertPermanentCount(playerA, urabrask, 1);
    }
}
