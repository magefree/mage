package org.mage.test.cards.single.dsk;

import mage.constants.EmptyNames;
import mage.constants.PhaseStep;
import mage.constants.Zone;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestPlayerBase;

/**
 * @author JayDi85
 */
public class DisturbingMirthTest extends CardTestPlayerBase {

    @Test
    public void test_FaceDownSacrificed_DoesNotManifestDread() {
        // When you sacrifice this enchantment, manifest dread.
        addCard(Zone.HAND, playerA, "Disturbing Mirth");
        //
        // {T}: Manifest a card from your hand.
        addCard(Zone.BATTLEFIELD, playerA, "Scroll of Fate");
        // {1}, Sacrifice a permanent: You gain 1 life.
        addCard(Zone.BATTLEFIELD, playerA, "Claws of Gix");
        addCard(Zone.BATTLEFIELD, playerA, "Wastes", 1);

        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Manifest");
        addTarget(playerA, "Disturbing Mirth");
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);

        activateAbility(1, PhaseStep.POSTCOMBAT_MAIN, playerA, "{1}, Sacrifice a permanent");
        setChoice(playerA, EmptyNames.FACE_DOWN_CREATURE.getTestCommand()); // sacrifice face-down Disturbing Mirth

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertGraveyardCount(playerA, "Disturbing Mirth", 1);
        assertPermanentCount(playerA, EmptyNames.FACE_DOWN_CREATURE.getTestCommand(), 0);
        assertLife(playerA, 20 + 1);
    }

    @Test
    public void test_FaceUpSacrificed_ManifestsDread() {
        skipInitShuffling();

        // When you sacrifice this enchantment, manifest dread.
        addCard(Zone.BATTLEFIELD, playerA, "Disturbing Mirth");
        //
        // {1}, Sacrifice a permanent: You gain 1 life.
        addCard(Zone.BATTLEFIELD, playerA, "Claws of Gix");
        addCard(Zone.BATTLEFIELD, playerA, "Wastes", 1);
        addCard(Zone.LIBRARY, playerA, "Grizzly Bears"); // second from top
        addCard(Zone.LIBRARY, playerA, "Forest"); // top of library

        activateAbility(1, PhaseStep.POSTCOMBAT_MAIN, playerA, "{1}, Sacrifice a permanent");
        setChoice(playerA, "Disturbing Mirth"); // sacrifice cost
        setChoice(playerA, "Grizzly Bears"); // manifest dread choice (Forest goes to graveyard)

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertGraveyardCount(playerA, "Disturbing Mirth", 1);
        assertGraveyardCount(playerA, "Forest", 1);
        assertPermanentCount(playerA, EmptyNames.FACE_DOWN_CREATURE.getTestCommand(), 1);
        assertLife(playerA, 20 + 1);
    }

    @Test
    public void test_FaceUpSacrificedUnderRestInPeace_StillManifestsDread() {
        skipInitShuffling();

        // When you sacrifice this enchantment, manifest dread.
        addCard(Zone.BATTLEFIELD, playerA, "Disturbing Mirth");
        //
        // If a card or token would be put into a graveyard from anywhere, exile it instead.
        addCard(Zone.BATTLEFIELD, playerA, "Rest in Peace");
        // {1}, Sacrifice a permanent: You gain 1 life.
        addCard(Zone.BATTLEFIELD, playerA, "Claws of Gix");
        addCard(Zone.BATTLEFIELD, playerA, "Wastes", 1);
        addCard(Zone.LIBRARY, playerA, "Grizzly Bears");
        addCard(Zone.LIBRARY, playerA, "Forest");

        activateAbility(1, PhaseStep.POSTCOMBAT_MAIN, playerA, "{1}, Sacrifice a permanent");
        setChoice(playerA, "Disturbing Mirth"); // sacrifice cost -> exiled by Rest in Peace
        setChoice(playerA, "Grizzly Bears"); // manifest dread choice (Forest exiled instead of graveyard)

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertExileCount(playerA, "Disturbing Mirth", 1);
        assertExileCount(playerA, "Forest", 1);
        assertPermanentCount(playerA, EmptyNames.FACE_DOWN_CREATURE.getTestCommand(), 1);
        assertLife(playerA, 20 + 1);
    }
}
