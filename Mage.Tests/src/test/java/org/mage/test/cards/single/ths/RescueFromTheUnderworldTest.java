package org.mage.test.cards.single.ths;

import mage.constants.PhaseStep;
import mage.constants.Zone;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestPlayerBase;

/**
 * @author JayDi85
 */
public class RescueFromTheUnderworldTest extends CardTestPlayerBase {

    @Test
    public void test_SacrificeStolenCreature_ReturnsUnderYourControl() {
        // As an additional cost to cast this spell, sacrifice a creature.
        // Choose target creature card in your graveyard. Return that card and the sacrificed card
        // to the battlefield under your control at the beginning of your next upkeep.
        // Exile Rescue from the Underworld.
        addCard(Zone.HAND, playerA, "Rescue from the Underworld"); // {4}{B}
        addCard(Zone.BATTLEFIELD, playerA, "Swamp", 5);
        addCard(Zone.GRAVEYARD, playerA, "Hill Giant");
        //
        // Enchant creature. You control enchanted creature.
        addCard(Zone.HAND, playerA, "Control Magic"); // {2}{U}{U}
        addCard(Zone.BATTLEFIELD, playerA, "Island", 4);
        //
        addCard(Zone.BATTLEFIELD, playerB, "Grizzly Bears");

        activateManaAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Add {U}", 4);
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Control Magic", "Grizzly Bears");
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);

        castSpell(1, PhaseStep.POSTCOMBAT_MAIN, playerA, "Rescue from the Underworld", "Hill Giant");
        setChoice(playerA, "Grizzly Bears"); // sacrifice stolen Grizzly Bears as additional cost

        setStrictChooseMode(true);
        setStopAt(3, PhaseStep.PRECOMBAT_MAIN);
        execute();

        assertExileCount(playerA, "Rescue from the Underworld", 1);
        assertPermanentCount(playerA, "Hill Giant", 1);
        assertPermanentCount(playerA, "Grizzly Bears", 1); // returns under playerA's control, not playerB's
        assertPermanentCount(playerB, "Grizzly Bears", 0);
    }
}
