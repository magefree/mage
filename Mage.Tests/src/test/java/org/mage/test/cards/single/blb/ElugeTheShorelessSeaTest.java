package org.mage.test.cards.single.blb;

import mage.constants.PhaseStep;
import mage.constants.Zone;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestPlayerBase;

public class ElugeTheShorelessSeaTest extends CardTestPlayerBase {

    /**
     * Only the first instant or sorcery spell each turn is cheaper. Eluge itself
     * is a spell cast earlier this turn, but not an instant or sorcery.
     */
    @Test
    public void testOnlyFirstInstantOrSorceryIsCheaper() {
        // Whenever Eluge enters or attacks, put a flood counter on target land. [...]
        // The first instant or sorcery spell you cast each turn costs {U} (or {1}) less to cast
        // for each land you control with a flood counter on it.
        addCard(Zone.HAND, playerA, "Eluge, the Shoreless Sea"); // {1}{U}{U}{U}
        addCard(Zone.HAND, playerA, "Ancestral Recall", 3); // {U}
        addCard(Zone.BATTLEFIELD, playerA, "Island", 5);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Eluge, the Shoreless Sea");
        addTarget(playerA, "Island");
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);

        // The first is free, the second takes the last Island, and nothing is left for the third.
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Ancestral Recall", playerA);
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Ancestral Recall", playerA);
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);
        checkPlayableAbility("third costs full price", 1, PhaseStep.PRECOMBAT_MAIN, playerA, "Cast Ancestral Recall", false);

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertGraveyardCount(playerA, "Ancestral Recall", 2);
    }
}
