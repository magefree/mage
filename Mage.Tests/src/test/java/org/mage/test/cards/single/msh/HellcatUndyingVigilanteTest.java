package org.mage.test.cards.single.msh;

import mage.constants.PhaseStep;
import mage.constants.Zone;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestPlayerBase;

public class HellcatUndyingVigilanteTest extends CardTestPlayerBase {

    private static final String hellcat = "Hellcat, Undying Vigilante";

    /**
     * When Hellcat dies, return her to the battlefield under her owner's control with a +1/+1 counter on her.
     * <p>
     * A Hellcat that leaves the graveyard and goes back while the trigger waits is a new object, so the
     * trigger does nothing. It once returned her because it checked only her zone.
     */
    @Test
    public void test_NewObjectInGraveyardDoesNotReturn() {
        addCard(Zone.BATTLEFIELD, playerA, hellcat);
        addCard(Zone.BATTLEFIELD, playerA, "Badlands", 5);
        addCard(Zone.HAND, playerA, "Lightning Bolt");
        addCard(Zone.HAND, playerA, "Grim Harvest"); // {1}{B} instant: return target creature card from your graveyard to your hand
        addCard(Zone.HAND, playerA, "Thrill of Possibility"); // {1}{R} instant, discard a card as an additional cost: draw two
        addCard(Zone.LIBRARY, playerA, "Island", 2);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Lightning Bolt", hellcat);
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN, true);
        checkStackSize("Hellcat's dies trigger", 1, PhaseStep.PRECOMBAT_MAIN, playerA, 1);
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Grim Harvest", hellcat);
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN, true);
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Thrill of Possibility");
        setChoice(playerA, hellcat); // discard cost

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        assertPermanentCount(playerA, hellcat, 0);
        assertGraveyardCount(playerA, hellcat, 1);
    }
}
