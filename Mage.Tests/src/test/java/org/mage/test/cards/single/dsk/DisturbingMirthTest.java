package org.mage.test.cards.single.dsk;

import mage.constants.EmptyNames;
import mage.constants.PhaseStep;
import mage.constants.Zone;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestPlayerBase;

public class DisturbingMirthTest extends CardTestPlayerBase {

    private static final String MIRTH = "Disturbing Mirth";
    private static final String FACE_DOWN = EmptyNames.FACE_DOWN_CREATURE.getTestCommand();

    @Test
    public void faceDownSacrificeDoesNotManifestDread() {
        addCard(Zone.BATTLEFIELD, playerA, "Scroll of Fate");
        addCard(Zone.HAND, playerA, MIRTH);

        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Manifest");
        addTarget(playerA, MIRTH);
        sacrificeToClawsOfGix(FACE_DOWN);

        assertPermanentCount(playerA, FACE_DOWN, 0);
    }

    @Test
    public void faceUpSacrificeStillManifestsDread() {
        addCard(Zone.BATTLEFIELD, playerA, MIRTH);
        sacrificeToClawsOfGix(MIRTH);

        assertPermanentCount(playerA, FACE_DOWN, 1);
    }

    private void sacrificeToClawsOfGix(String permanent) {
        addCard(Zone.BATTLEFIELD, playerA, "Claws of Gix");
        addCard(Zone.BATTLEFIELD, playerA, "Wastes");
        activateAbility(1, PhaseStep.POSTCOMBAT_MAIN, playerA, "{1}, Sacrifice a permanent");
        setChoice(playerA, permanent);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertGraveyardCount(playerA, MIRTH, 1);
    }
}
