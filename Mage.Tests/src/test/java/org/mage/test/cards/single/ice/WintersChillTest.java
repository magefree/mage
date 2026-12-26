package org.mage.test.cards.single.ice;

import mage.constants.PhaseStep;
import mage.constants.Zone;
import org.junit.Assert;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestPlayerBase;

/**
 * Winter's Chill {X}{U}
 * <p>
 * Cast this spell only during combat before blockers are declared.
 * X can't be greater than the number of snow lands you control.
 * Choose X target attacking creatures. For each of those creatures, its controller may pay {1} or {2}. If that player doesn't, destroy that creature at end of combat. If that player pays only {1}, prevent all combat damage that would be dealt to and dealt by that creature this combat.
 */
public class WintersChillTest extends CardTestPlayerBase {

    @Test
    public void test_ThreePayments() {
        // No payment for Hill Giant, {1} for Grizzly Bears, {2} for Savannah Lions.
        addCard(Zone.BATTLEFIELD, playerA, "Snow-Covered Island", 4);
        addCard(Zone.HAND, playerA, "Winter's Chill");
        addCard(Zone.BATTLEFIELD, playerB, "Hill Giant"); // 3/3
        addCard(Zone.BATTLEFIELD, playerB, "Grizzly Bears"); // 2/2
        addCard(Zone.BATTLEFIELD, playerB, "Savannah Lions"); // 2/1
        addCard(Zone.BATTLEFIELD, playerB, "Plains", 3);

        checkPlayableAbility("not playable", 2, PhaseStep.PRECOMBAT_MAIN, playerA, "Cast Winter's Chill", false);

        attack(2, playerB, "Hill Giant", playerA);
        attack(2, playerB, "Grizzly Bears", playerA);
        attack(2, playerB, "Savannah Lions", playerA);

        castSpell(2, PhaseStep.DECLARE_ATTACKERS, playerA, "Winter's Chill");
        setChoice(playerA, "X=3");
        addTarget(playerA, "Hill Giant^Grizzly Bears^Savannah Lions");
        setChoice(playerB, "Pay {0} (destroy at end of combat)");
        setChoice(playerB, "Pay {1} (prevent combat damage to and by it)");
        setChoice(playerB, "Pay {2} (normal combat)");

        setStrictChooseMode(true);
        setStopAt(2, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        assertLife(playerA, 15);
        assertGraveyardCount(playerB, "Hill Giant", 1);
        assertPermanentCount(playerB, "Grizzly Bears", 1);
        assertPermanentCount(playerB, "Savannah Lions", 1);
    }

    @Test
    public void test_PayOne_PreventsDamageToAndByCreature() {
        addCard(Zone.BATTLEFIELD, playerA, "Snow-Covered Island", 4);
        addCard(Zone.BATTLEFIELD, playerA, "Hill Giant"); // 3/3
        addCard(Zone.HAND, playerA, "Winter's Chill", 2);
        addCard(Zone.BATTLEFIELD, playerB, "Grizzly Bears"); // 2/2
        addCard(Zone.BATTLEFIELD, playerB, "Forest", 1);

        attack(2, playerB, "Grizzly Bears", playerA);
        castSpell(2, PhaseStep.DECLARE_ATTACKERS, playerA, "Winter's Chill");
        setChoice(playerA, "X=1");
        addTarget(playerA, "Grizzly Bears");
        setChoice(playerB, "Pay {1} (prevent combat damage to and by it)");
        block(2, playerA, "Hill Giant", "Grizzly Bears");
        checkPlayableAbility("not playable", 2, PhaseStep.DECLARE_BLOCKERS, playerA, "Cast Winter's Chill", false);

        setStrictChooseMode(true);
        setStopAt(2, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        assertPermanentCount(playerA, "Hill Giant", 1);
        assertPermanentCount(playerB, "Grizzly Bears", 1);
    }

    @Test
    public void test_XIsLimitedBySnowLands() {
        addCard(Zone.BATTLEFIELD, playerA, "Snow-Covered Island", 1);
        addCard(Zone.BATTLEFIELD, playerA, "Island", 3);
        addCard(Zone.HAND, playerA, "Winter's Chill");
        addCard(Zone.BATTLEFIELD, playerB, "Hill Giant"); // 3/3
        addCard(Zone.BATTLEFIELD, playerB, "Grizzly Bears"); // 2/2

        attack(2, playerB, "Hill Giant", playerA);
        attack(2, playerB, "Grizzly Bears", playerA);
        castSpell(2, PhaseStep.DECLARE_ATTACKERS, playerA, "Winter's Chill");

        setChoice(playerA, "X=2");
        addTarget(playerA, "Hill Giant^Grizzly Bears");
        setChoice(playerB, "Pay {0} (destroy at end of combat)", 2);

        setStrictChooseMode(true);
        setStopAt(2, PhaseStep.POSTCOMBAT_MAIN);
        String errorMessage = null;
        try {
            execute();

        } catch (AssertionError e) {
            errorMessage = String.valueOf(e.getMessage());
        }
        Assert.assertNotNull("X=2 must not be allowed with one snow land", errorMessage);
        Assert.assertTrue(
                "Wrong error: " + errorMessage,
                errorMessage.contains("Found wrong X value = 2") && errorMessage.contains("from 0 to 1")
        );
    }
}
