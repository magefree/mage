package org.mage.test.cards.single.trk;

import mage.constants.PhaseStep;
import mage.constants.Zone;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestPlayerBase;

/**
 * Quark, Humble Proprietor {2}{R}
 * <p>
 * You can't sacrifice Treasure tokens.
 * At the beginning of each upkeep, create a Treasure token. (It's an artifact with "{T}, Sacrifice this token: Add one mana of any color.")
 */
public class QuarkHumbleProprietorTest extends CardTestPlayerBase {

    @Test
    public void test_EachUpkeep() {
        addCard(Zone.BATTLEFIELD, playerA, "Quark, Humble Proprietor");

        setStrictChooseMode(true);
        setStopAt(2, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        assertPermanentCount(playerA, "Treasure Token", 2);
    }

    @Test
    public void test_CantSacrifice() {
        addCard(Zone.BATTLEFIELD, playerA, "Quark, Humble Proprietor");
        addCard(Zone.HAND, playerA, "Shock"); // {R} {this} deals 2 damage to any target
        addCard(Zone.BATTLEFIELD, playerB, "Swamp", 2);
        addCard(Zone.HAND, playerB, "Doom Blade"); // {1}{B} Destroy target nonblack creature

        checkPlayableAbility("not playable", 1, PhaseStep.PRECOMBAT_MAIN, playerA, "Cast Shock", false);
        castSpell(1, PhaseStep.BEGIN_COMBAT, playerB, "Doom Blade", "Quark, Humble Proprietor");
        checkPlayableAbility("playable", 1, PhaseStep.POSTCOMBAT_MAIN, playerA, "Cast Shock", true);

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertPermanentCount(playerA, "Treasure Token", 1);
    }
}
