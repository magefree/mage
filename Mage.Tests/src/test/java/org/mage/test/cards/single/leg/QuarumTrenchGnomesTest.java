package org.mage.test.cards.single.leg;

import mage.constants.PhaseStep;
import mage.constants.Zone;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestPlayerBase;

/**
 * Quarum Trench Gnomes {3}{R}
 * <p>
 * {T}: If target Plains is tapped for mana, it produces colorless mana instead of white mana. (This effect lasts indefinitely.)
 */
public class QuarumTrenchGnomesTest extends CardTestPlayerBase {

    @Test
    public void test_ReplacesOnlyWhiteMana() {
        // Tundra still produces blue mana, and the effect works on the next turn.
        addCard(Zone.BATTLEFIELD, playerA, "Quarum Trench Gnomes");
        addCard(Zone.BATTLEFIELD, playerB, "Tundra");
        addCard(Zone.HAND, playerB, "Savannah Lions"); // {W} 2/1
        addCard(Zone.HAND, playerB, "Unsummon"); // {U} Return target creature to its owner's hand

        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: If target Plains", "Tundra");

        checkPlayableAbility("not playable", 2, PhaseStep.PRECOMBAT_MAIN, playerB, "Cast Savannah Lions", false);
        castSpell(2, PhaseStep.PRECOMBAT_MAIN, playerB, "Unsummon", "Quarum Trench Gnomes");

        setStrictChooseMode(true);
        setStopAt(2, PhaseStep.BEGIN_COMBAT);
        execute();

        assertHandCount(playerA, "Quarum Trench Gnomes", 1);
        assertHandCount(playerB, "Savannah Lions", 1);
    }

    @Test
    public void test_LandReplayed_NewObject() {
        addCard(Zone.BATTLEFIELD, playerA, "Quarum Trench Gnomes");
        addCard(Zone.BATTLEFIELD, playerB, "Plains");
        addCard(Zone.BATTLEFIELD, playerB, "Island", 2);
        addCard(Zone.HAND, playerB, "Boomerang"); // {U}{U} Return target permanent to its owner's hand
        addCard(Zone.HAND, playerB, "Savannah Lions"); // {W} 2/1

        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: If target Plains", "Plains");

        castSpell(2, PhaseStep.PRECOMBAT_MAIN, playerB, "Boomerang", "Plains");
        waitStackResolved(2, PhaseStep.PRECOMBAT_MAIN);
        playLand(2, PhaseStep.PRECOMBAT_MAIN, playerB, "Plains");
        castSpell(2, PhaseStep.PRECOMBAT_MAIN, playerB, "Savannah Lions");

        setStrictChooseMode(true);
        setStopAt(2, PhaseStep.BEGIN_COMBAT);
        execute();

        assertPermanentCount(playerB, "Savannah Lions", 1);
    }

    @Test
    public void test_OtherPlainsAreNotAffected() {
        addCard(Zone.BATTLEFIELD, playerA, "Quarum Trench Gnomes");
        addCard(Zone.BATTLEFIELD, playerB, "Snow-Covered Plains");
        addCard(Zone.BATTLEFIELD, playerB, "Plains");
        addCard(Zone.HAND, playerB, "Savannah Lions"); // {W} 2/1

        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: If target Plains", "Snow-Covered Plains");
        castSpell(2, PhaseStep.PRECOMBAT_MAIN, playerB, "Savannah Lions");

        setStrictChooseMode(true);
        setStopAt(2, PhaseStep.BEGIN_COMBAT);
        execute();

        assertPermanentCount(playerB, "Savannah Lions", 1);
    }
}
