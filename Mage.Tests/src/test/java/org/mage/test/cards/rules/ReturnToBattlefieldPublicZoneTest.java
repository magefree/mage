package org.mage.test.cards.rules;

import mage.constants.PhaseStep;
import mage.constants.Zone;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestPlayerBase;

/**
 * 400.7e
 * Abilities that trigger when an object moves from one zone to another (for example,
 * "When this Aura is put into a graveyard from the battlefield") can find the new object
 * that it became in the zone it moved to when the ability triggered, if that zone is a
 * public zone.
 *
 * @author JayDi85
 */
public class ReturnToBattlefieldPublicZoneTest extends CardTestPlayerBase {

    @Test
    public void test_SacrificeToGraveyard_ItThatBetrays() {
        // Whenever an opponent sacrifices a nontoken permanent, put that card onto the battlefield under your control.
        addCard(Zone.BATTLEFIELD, playerA, "It That Betrays");
        //
        // {1}, Sacrifice a permanent: You gain 1 life.
        addCard(Zone.BATTLEFIELD, playerB, "Claws of Gix");
        addCard(Zone.BATTLEFIELD, playerB, "Grizzly Bears"); // 2/2
        addCard(Zone.BATTLEFIELD, playerB, "Wastes", 1);

        activateAbility(2, PhaseStep.PRECOMBAT_MAIN, playerB, "{1}, Sacrifice a permanent");
        setChoice(playerB, "Grizzly Bears");

        setStrictChooseMode(true);
        setStopAt(2, PhaseStep.BEGIN_COMBAT);
        execute();

        assertPermanentCount(playerA, "Grizzly Bears", 1);
        assertGraveyardCount(playerB, "Grizzly Bears", 0);
        assertLife(playerB, 20 + 1);
    }

    @Test
    public void test_SacrificeToExile_ItThatBetrays() {
        // Whenever an opponent sacrifices a nontoken permanent, put that card onto the battlefield under your control.
        addCard(Zone.BATTLEFIELD, playerA, "It That Betrays");
        // If a card or token would be put into a graveyard from anywhere, exile it instead.
        addCard(Zone.BATTLEFIELD, playerA, "Rest in Peace");
        //
        // {1}, Sacrifice a permanent: You gain 1 life.
        addCard(Zone.BATTLEFIELD, playerB, "Claws of Gix");
        addCard(Zone.BATTLEFIELD, playerB, "Grizzly Bears"); // 2/2
        addCard(Zone.BATTLEFIELD, playerB, "Wastes", 1);

        // Rest in Peace replaces graveyard with exile (a public zone) -> CR 400.7e still finds the card
        activateAbility(2, PhaseStep.PRECOMBAT_MAIN, playerB, "{1}, Sacrifice a permanent");
        setChoice(playerB, "Grizzly Bears");

        setStrictChooseMode(true);
        setStopAt(2, PhaseStep.BEGIN_COMBAT);
        execute();

        assertPermanentCount(playerA, "Grizzly Bears", 1);
        assertExileCount(playerB, "Grizzly Bears", 0);
        assertLife(playerB, 20 + 1);
    }

    @Test
    public void test_SacrificeToLibrary_ItThatBetrays() {
        // Whenever an opponent sacrifices a nontoken permanent, put that card onto the battlefield under your control.
        addCard(Zone.BATTLEFIELD, playerA, "It That Betrays");
        // Enchant player. If a card would be put into enchanted player's graveyard from anywhere,
        // instead that card is revealed and put on the bottom of that player's library.
        addCard(Zone.HAND, playerA, "Wheel of Sun and Moon"); // {G/W}{G/W}
        addCard(Zone.BATTLEFIELD, playerA, "Forest", 2);
        //
        // {1}, Sacrifice a permanent: You gain 1 life.
        addCard(Zone.BATTLEFIELD, playerB, "Claws of Gix");
        addCard(Zone.BATTLEFIELD, playerB, "Grizzly Bears"); // 2/2
        addCard(Zone.BATTLEFIELD, playerB, "Wastes", 1);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Wheel of Sun and Moon", playerB);
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);

        // Wheel of Sun and Moon puts the sacrificed card into the library (a hidden zone) -> CR 400.7e cannot find it
        activateAbility(2, PhaseStep.PRECOMBAT_MAIN, playerB, "{1}, Sacrifice a permanent");
        setChoice(playerB, "Grizzly Bears");

        setStrictChooseMode(true);
        setStopAt(2, PhaseStep.BEGIN_COMBAT);
        execute();

        assertPermanentCount(playerA, "Grizzly Bears", 0);
        assertGraveyardCount(playerB, "Grizzly Bears", 0);
        assertLibraryCount(playerB, "Grizzly Bears", 1);
        assertLife(playerB, 20 + 1);
    }

    @Test
    public void test_SacrificeToGraveyard_BiolumeEgg() {
        // When you sacrifice this creature, return it to the battlefield transformed under its owner's control
        // at the beginning of the next end step.
        addCard(Zone.BATTLEFIELD, playerA, "Biolume Egg");
        // {1}, Sacrifice a permanent: You gain 1 life.
        addCard(Zone.BATTLEFIELD, playerA, "Claws of Gix");
        addCard(Zone.BATTLEFIELD, playerA, "Wastes", 1);

        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{1}, Sacrifice a permanent");
        setChoice(playerA, "Biolume Egg");

        setStrictChooseMode(true);
        setStopAt(2, PhaseStep.UPKEEP);
        execute();

        assertPermanentCount(playerA, "Biolume Serpent", 1);
        assertGraveyardCount(playerA, "Biolume Egg", 0);
        assertLife(playerA, 20 + 1);
    }

    @Test
    public void test_SacrificeToExile_BiolumeEgg() {
        // When you sacrifice this creature, return it to the battlefield transformed under its owner's control
        // at the beginning of the next end step.
        addCard(Zone.BATTLEFIELD, playerA, "Biolume Egg");
        // {1}, Sacrifice a permanent: You gain 1 life.
        addCard(Zone.BATTLEFIELD, playerA, "Claws of Gix");
        addCard(Zone.BATTLEFIELD, playerA, "Wastes", 1);
        // If a card or token would be put into a graveyard from anywhere, exile it instead.
        addCard(Zone.BATTLEFIELD, playerB, "Rest in Peace");

        // Rest in Peace replaces graveyard with exile (a public zone) -> CR 400.7e still returns it transformed
        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{1}, Sacrifice a permanent");
        setChoice(playerA, "Biolume Egg");

        setStrictChooseMode(true);
        setStopAt(2, PhaseStep.UPKEEP);
        execute();

        assertPermanentCount(playerA, "Biolume Serpent", 1);
        assertExileCount(playerA, "Biolume Egg", 0);
        assertLife(playerA, 20 + 1);
    }

    @Test
    public void test_SacrificeToLibrary_BiolumeEgg() {
        // When you sacrifice this creature, return it to the battlefield transformed under its owner's control
        // at the beginning of the next end step.
        addCard(Zone.BATTLEFIELD, playerA, "Biolume Egg");
        // {1}, Sacrifice a permanent: You gain 1 life.
        addCard(Zone.BATTLEFIELD, playerA, "Claws of Gix");
        addCard(Zone.BATTLEFIELD, playerA, "Wastes", 1);
        // Enchant player. If a card would be put into enchanted player's graveyard from anywhere,
        // instead that card is revealed and put on the bottom of that player's library.
        addCard(Zone.HAND, playerA, "Wheel of Sun and Moon"); // {G/W}{G/W}
        addCard(Zone.BATTLEFIELD, playerA, "Forest", 2);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Wheel of Sun and Moon", playerA);
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);

        // Wheel of Sun and Moon puts the sacrificed card into the library (a hidden zone) -> CR 400.7e cannot find it
        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{1}, Sacrifice a permanent");
        setChoice(playerA, "Biolume Egg");

        setStrictChooseMode(true);
        setStopAt(2, PhaseStep.UPKEEP);
        execute();

        assertPermanentCount(playerA, "Biolume Serpent", 0);
        assertPermanentCount(playerA, "Biolume Egg", 0);
        assertGraveyardCount(playerA, "Biolume Egg", 0);
        assertLibraryCount(playerA, "Biolume Egg", 1);
        assertLife(playerA, 20 + 1);
    }
}
