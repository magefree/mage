package org.mage.test.cards.single.trk;

import mage.constants.PhaseStep;
import mage.constants.Zone;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestPlayerBase;

/**
 * Ensign Pavel Chekov {3}{U}
 * <p>
 * Strange new worlds — When Ensign Chekov enters, each opponent exiles the top X cards of their library, where X is the number of differently named lands you control. For each opponent, choose a land card that player owns exiled this way. You may play the chosen cards for as long as they remain exiled.
 */
public class EnsignPavelChekovTest extends CardTestPlayerBase {

    @Test
    public void test_PlayExiledLand() {
        addCard(Zone.HAND, playerA, "Ensign Pavel Chekov");
        addCard(Zone.BATTLEFIELD, playerA, "Island", 4);
        addCard(Zone.BATTLEFIELD, playerA, "Forest");
        skipInitShuffling();
        addCard(Zone.LIBRARY, playerB, "Mountain");
        addCard(Zone.LIBRARY, playerB, "Grizzly Bears"); // 2/2

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Ensign Pavel Chekov");
        setChoice(playerA, "Mountain");
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);
        playLand(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Mountain");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        assertPermanentCount(playerA, "Mountain", 1);
        assertExileCount(playerB, "Grizzly Bears", 1);
    }

    @Test
    public void test_ModalDoubleFacedCard() {
        addCard(Zone.HAND, playerA, "Ensign Pavel Chekov");
        addCard(Zone.BATTLEFIELD, playerA, "Island", 4);
        removeAllCardsFromLibrary(playerB);
        addCard(Zone.LIBRARY, playerB, "Sea Gate Restoration", 3);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Ensign Pavel Chekov");
        checkPlayableAbility("not playable", 1, PhaseStep.POSTCOMBAT_MAIN, playerA, "Play Sea Gate, Reborn", false);

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        assertExileCount(playerB, 1);
    }
}
