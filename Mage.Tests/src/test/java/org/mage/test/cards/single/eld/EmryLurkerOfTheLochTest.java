package org.mage.test.cards.single.eld;

import mage.constants.PhaseStep;
import mage.constants.Zone;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestPlayerBase;

public class EmryLurkerOfTheLochTest extends CardTestPlayerBase {

    // {T}: Choose target artifact card in your graveyard. You may cast that card this turn.
    private static final String emry = "Emry, Lurker of the Loch";

    /**
     * Per the rulings: a card cast this way that returns to the graveyard is a new object, so it can't be cast
     * again that turn; and an artifact land can be chosen but not played.
     */
    @Test
    public void testNewObjectAndArtifactLand() {
        addCard(Zone.BATTLEFIELD, playerA, emry);
        addCard(Zone.BATTLEFIELD, playerA, "Island", 2);
        addCard(Zone.GRAVEYARD, playerA, "Sol Ring");
        addCard(Zone.GRAVEYARD, playerA, "Darksteel Citadel");
        addCard(Zone.BATTLEFIELD, playerB, "Mountain", 2);
        addCard(Zone.HAND, playerB, "Shatter"); // {1}{R}: destroy target artifact

        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Choose", "Sol Ring");
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Sol Ring");
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerB, "Shatter", "Sol Ring");
        // A later step, so that the check runs after the Shatter.
        checkPlayableAbility("new object", 1, PhaseStep.POSTCOMBAT_MAIN, playerA, "Cast Sol Ring", false);

        activateAbility(3, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Choose", "Darksteel Citadel");
        waitStackResolved(3, PhaseStep.PRECOMBAT_MAIN);
        checkPlayableAbility("artifact land", 3, PhaseStep.PRECOMBAT_MAIN, playerA, "Play Darksteel Citadel", false);

        setStrictChooseMode(true);
        setStopAt(3, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        assertGraveyardCount(playerA, "Sol Ring", 1);
        assertGraveyardCount(playerA, "Darksteel Citadel", 1);
    }
}
