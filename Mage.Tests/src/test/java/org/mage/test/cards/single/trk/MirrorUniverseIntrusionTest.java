package org.mage.test.cards.single.trk;

import mage.abilities.keyword.MenaceAbility;
import mage.constants.PhaseStep;
import mage.constants.Zone;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestPlayerBase;

/**
 * Mirror Universe Intrusion {1}{U}{B}
 * <p>
 * Kicker {4}{U}{B} (You may pay an additional {4}{U}{B} as you cast this spell.)
 * Create a token that's a copy of target creature an opponent controls, except it has menace. If this spell was kicked, instead for each creature target opponent controls, create a token that's a copy of that creature, except it has menace.
 */
public class MirrorUniverseIntrusionTest extends CardTestPlayerBase {

    @Test
    public void test_NotKicked() {
        addCard(Zone.HAND, playerA, "Mirror Universe Intrusion");
        addCard(Zone.BATTLEFIELD, playerA, "Swamp", 2);
        addCard(Zone.BATTLEFIELD, playerA, "Island");
        addCard(Zone.BATTLEFIELD, playerB, "Grizzly Bears"); // 2/2
        addCard(Zone.BATTLEFIELD, playerB, "Hill Giant"); // 3/3

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Mirror Universe Intrusion");
        setChoice(playerA, false);
        addTarget(playerA, "Grizzly Bears");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        assertPermanentCount(playerA, "Grizzly Bears", 1);
        assertPermanentCount(playerA, "Hill Giant", 0);
        assertAbility(playerA, "Grizzly Bears", new MenaceAbility(), true);
    }

    @Test
    public void test_Kicked() {
        addCard(Zone.HAND, playerA, "Mirror Universe Intrusion");
        addCard(Zone.BATTLEFIELD, playerA, "Swamp", 7);
        addCard(Zone.BATTLEFIELD, playerA, "Island", 2);
        addCard(Zone.BATTLEFIELD, playerB, "Grizzly Bears"); // 2/2
        addCard(Zone.BATTLEFIELD, playerB, "Hill Giant"); // 3/3

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Mirror Universe Intrusion");
        setChoice(playerA, true);

        addTarget(playerA, playerB);

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        assertPermanentCount(playerA, "Grizzly Bears", 1);
        assertPermanentCount(playerA, "Hill Giant", 1);
    }

    @Test
    public void test_Kicked_Menace() {
        addCard(Zone.HAND, playerA, "Mirror Universe Intrusion");
        addCard(Zone.BATTLEFIELD, playerA, "Underground Sea", 9);
        addCard(Zone.BATTLEFIELD, playerB, "Grizzly Bears", 2); // 2/2
        addCard(Zone.BATTLEFIELD, playerB, "Hill Giant"); // 3/3
        addCard(Zone.BATTLEFIELD, playerB, "Sol Ring"); // {T}: Add {C}{C}

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Mirror Universe Intrusion");
        setChoice(playerA, true);

        addTarget(playerA, playerB);

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertPermanentCount(playerA, "Grizzly Bears", 2);
        assertPermanentCount(playerA, "Sol Ring", 0);
        assertAbility(playerA, "Hill Giant", new MenaceAbility(), true);
        assertAbility(playerB, "Hill Giant", new MenaceAbility(), false);
    }
}
