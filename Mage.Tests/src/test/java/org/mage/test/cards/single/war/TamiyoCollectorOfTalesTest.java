package org.mage.test.cards.single.war;

import mage.constants.PhaseStep;
import mage.constants.Zone;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestPlayerBase;

/**
 * @author JayDi85
 */
public class TamiyoCollectorOfTalesTest extends CardTestPlayerBase {

    @Test
    public void test_OpponentControlsPermanentYouOwn_CanStillSacrificeIt() {
        // Spells and abilities your opponents control can't cause you to discard cards or
        // sacrifice permanents.
        addCard(Zone.BATTLEFIELD, playerA, "Tamiyo, Collector of Tales");
        addCard(Zone.BATTLEFIELD, playerA, "Grizzly Bears");
        //
        // Enchant creature. You control enchanted creature.
        addCard(Zone.HAND, playerB, "Control Magic"); // {2}{U}{U}
        addCard(Zone.BATTLEFIELD, playerB, "Island", 4);
        // Target player sacrifices a creature of their choice.
        addCard(Zone.HAND, playerB, "Diabolic Edict"); // {1}{B}
        addCard(Zone.BATTLEFIELD, playerB, "Swamp", 2);

        activateManaAbility(2, PhaseStep.PRECOMBAT_MAIN, playerB, "{T}: Add {U}", 4);
        castSpell(2, PhaseStep.PRECOMBAT_MAIN, playerB, "Control Magic", "Grizzly Bears");
        waitStackResolved(2, PhaseStep.PRECOMBAT_MAIN);

        // PlayerB targets themselves with Diabolic Edict; Tamiyo does not stop playerB from
        // sacrificing a permanent playerB controls even though playerA owns it.
        castSpell(2, PhaseStep.POSTCOMBAT_MAIN, playerB, "Diabolic Edict", playerB);
        setChoice(playerB, "Grizzly Bears");

        setStrictChooseMode(true);
        setStopAt(2, PhaseStep.END_TURN);
        execute();

        assertPermanentCount(playerB, "Grizzly Bears", 0);
        assertGraveyardCount(playerA, "Grizzly Bears", 1);
    }

    @Test
    public void test_OpponentSpellForcingYouToSacrifice_PreventedByTamiyo() {
        // Spells and abilities your opponents control can't cause you to discard cards or
        // sacrifice permanents.
        addCard(Zone.BATTLEFIELD, playerA, "Tamiyo, Collector of Tales");
        addCard(Zone.BATTLEFIELD, playerA, "Grizzly Bears");
        //
        // Target player sacrifices a creature of their choice.
        addCard(Zone.HAND, playerB, "Diabolic Edict"); // {1}{B}
        addCard(Zone.BATTLEFIELD, playerB, "Swamp", 2);

        castSpell(2, PhaseStep.PRECOMBAT_MAIN, playerB, "Diabolic Edict", playerA);
        setChoice(playerA, "Grizzly Bears"); // Tamiyo prevents the sacrifice

        setStrictChooseMode(true);
        setStopAt(2, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        assertPermanentCount(playerA, "Grizzly Bears", 1);
        assertGraveyardCount(playerA, "Grizzly Bears", 0);
    }
}
