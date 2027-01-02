package org.mage.test.cards.single.m21;

import mage.constants.PhaseStep;
import mage.constants.Zone;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestPlayerBase;

public class ContainmentPriestTest extends CardTestPlayerBase {

    @Test
    public void replacementEffect(){
        // If a nontoken creature would enter the battlefield and it wasn't cast, exile it instead.
        addCard(Zone.BATTLEFIELD, playerA, "Containment Priest");
        addCard(Zone.BATTLEFIELD, playerA, "Swamp", 2);
        addCard(Zone.GRAVEYARD, playerA, "Grizzly Bears");
        addCard(Zone.GRAVEYARD, playerB, "Scryb Sprites");

        // Each player puts a creature card from their graveyard onto the battlefield.
        addCard(Zone.HAND, playerA, "Exhume");

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Exhume");
        addTarget(playerA, "Grizzly Bears");
        addTarget(playerB, "Scryb Sprites");
        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        assertExileCount(playerA, "Grizzly Bears", 1);
        assertExileCount(playerB, "Scryb Sprites", 1);
    }

    // https://github.com/magefree/mage/issues/13919
    @Test
    public void testEnterSimultaneousFirst() {
        addCard(Zone.BATTLEFIELD, playerA, "Forest", 8);
        // This spell can't be countered.
        // Draw cards equal to the greatest toughness among creatures you control, then put any number of creature cards from your hand onto the battlefield.
        addCard(Zone.HAND, playerA, "Last March of the Ents");
        addCard(Zone.HAND, playerA, "Containment Priest");
        addCard(Zone.HAND, playerA, "Grizzly Bears");

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Last March of the Ents");
        setChoice(playerA, "Containment Priest^Grizzly Bears");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        assertPermanentCount(playerA, "Containment Priest", 1);
        assertPermanentCount(playerA, "Grizzly Bears", 1);
        assertExileCount(playerA, "Grizzly Bears", 0);
    }

    @Test
    public void testEnterSimultaneousLast() {
        addCard(Zone.BATTLEFIELD, playerA, "Forest", 8);
        // This spell can't be countered.
        // Draw cards equal to the greatest toughness among creatures you control, then put any number of creature cards from your hand onto the battlefield.
        addCard(Zone.HAND, playerA, "Last March of the Ents");
        addCard(Zone.HAND, playerA, "Containment Priest");
        addCard(Zone.HAND, playerA, "Grizzly Bears");

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Last March of the Ents");
        setChoice(playerA, "Grizzly Bears^Containment Priest");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        assertPermanentCount(playerA, "Containment Priest", 1);
        assertPermanentCount(playerA, "Grizzly Bears", 1);
        assertExileCount(playerA, "Grizzly Bears", 0);
    }
}
