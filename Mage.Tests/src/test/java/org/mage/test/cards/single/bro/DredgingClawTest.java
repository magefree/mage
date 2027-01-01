package org.mage.test.cards.single.bro;

import mage.abilities.keyword.MenaceAbility;
import mage.constants.PhaseStep;
import mage.constants.Zone;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestPlayerBase;

/**
 * @author JayDi85
 */
public class DredgingClawTest extends CardTestPlayerBase {

    @Test
    public void test_CreatureEntersFromYourGraveyard_AttachesDredgingClaw() {
        // Equipped creature gets +1/+0 and has menace.
        // Whenever a creature enters from your graveyard, you may attach this Equipment to it.
        addCard(Zone.BATTLEFIELD, playerA, "Dredging Claw");
        addCard(Zone.GRAVEYARD, playerA, "Grizzly Bears"); // 2/2
        // Put target creature card from a graveyard onto the battlefield under your control.
        addCard(Zone.HAND, playerA, "Reanimate"); // {B}
        addCard(Zone.BATTLEFIELD, playerA, "Swamp");

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Reanimate", "Grizzly Bears");
        setChoice(playerA, true); // attach Dredging Claw

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        assertPowerToughness(playerA, "Grizzly Bears", 2 + 1, 2);
        assertAbility(playerA, "Grizzly Bears", new MenaceAbility(false), true);
    }
}
