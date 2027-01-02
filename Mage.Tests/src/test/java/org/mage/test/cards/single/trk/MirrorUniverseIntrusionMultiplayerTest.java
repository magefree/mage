package org.mage.test.cards.single.trk;

import mage.constants.PhaseStep;
import mage.constants.Zone;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestCommander4Players;

/**
 * Mirror Universe Intrusion {1}{U}{B}
 * <p>
 * Kicker {4}{U}{B} (You may pay an additional {4}{U}{B} as you cast this spell.)
 * Create a token that's a copy of target creature an opponent controls, except it has menace. If this spell was kicked, instead for each creature target opponent controls, create a token that's a copy of that creature, except it has menace.
 */
public class MirrorUniverseIntrusionMultiplayerTest extends CardTestCommander4Players {

    @Test
    public void test_Kicked_OneOpponent() {
        addCard(Zone.HAND, playerA, "Mirror Universe Intrusion");
        addCard(Zone.BATTLEFIELD, playerA, "Underground Sea", 9);
        addCard(Zone.BATTLEFIELD, playerB, "Memnite"); // 1/1
        addCard(Zone.BATTLEFIELD, playerC, "Hill Giant"); // 3/3

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Mirror Universe Intrusion");

        setStrictChooseMode(true);
        setChoice(playerA, true);
        addTarget(playerA, playerC);

        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertPermanentCount(playerA, "Hill Giant", 1);
        assertPermanentCount(playerA, "Memnite", 0);
    }
}
