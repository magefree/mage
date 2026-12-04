package org.mage.test.cards.single.znr;

import mage.constants.PhaseStep;
import mage.constants.Zone;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestPlayerBase;

public class ThwartTheGraveTest extends CardTestPlayerBase {

    /**
     * Thwart the Grave {4}{B}{B}
     * Sorcery
     * This spell costs {1} less to cast for each creature in your party.
     * Return target creature card and up to one target Cleric, Rogue, Warrior, or Wizard creature card from your
     * graveyard to the battlefield.
     */
    private static final String thwart = "Thwart the Grave";

    // With a party creature picked first, the second pick was still limited to party creatures.
    @Test
    public void test_PartyCreatureFirstThenAnyCreature() {
        addCard(Zone.BATTLEFIELD, playerA, "Swamp", 6);
        addCard(Zone.HAND, playerA, thwart);
        addCard(Zone.GRAVEYARD, playerA, "Merfolk Looter"); // Creature — Merfolk Rogue
        addCard(Zone.GRAVEYARD, playerA, "Grizzly Bears");

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, thwart);
        addTarget(playerA, "Merfolk Looter^Grizzly Bears");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertPermanentCount(playerA, "Merfolk Looter", 1);
        assertPermanentCount(playerA, "Grizzly Bears", 1);
    }
}
