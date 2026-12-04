package org.mage.test.cards.single.war;

import mage.constants.PhaseStep;
import mage.constants.Zone;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestPlayerBase;

public class ChandrasTriumphTest extends CardTestPlayerBase {

    // Chandra's Triumph deals 3 damage to target creature or planeswalker an opponent controls. Chandra's Triumph
    // deals 5 damage to that permanent instead if you control a Chandra planeswalker.
    private static final String triumph = "Chandra's Triumph"; // {1}{R}

    /**
     * Per the rulings, whether you control a Chandra planeswalker is checked as the spell resolves.
     * An opponent's Chandra doesn't count.
     */
    @Test
    public void testChandraCheckedOnResolution() {
        addCard(Zone.HAND, playerA, triumph, 2);
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 4);
        addCard(Zone.BATTLEFIELD, playerA, "Chandra, Acolyte of Flame");
        addCard(Zone.BATTLEFIELD, playerB, "Chandra, Fire Artisan");
        addCard(Zone.BATTLEFIELD, playerB, "Craw Wurm", 2); // 6/4
        addCard(Zone.BATTLEFIELD, playerB, "Swamp", 3);
        addCard(Zone.HAND, playerB, "Hero's Downfall"); // {1}{B}{B}: destroy target creature or planeswalker

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, triumph, "Craw Wurm");

        castSpell(1, PhaseStep.POSTCOMBAT_MAIN, playerA, triumph, "Craw Wurm");
        castSpell(1, PhaseStep.POSTCOMBAT_MAIN, playerB, "Hero's Downfall", "Chandra, Acolyte of Flame", triumph);

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertGraveyardCount(playerA, "Chandra, Acolyte of Flame", 1);
        assertPermanentCount(playerB, "Chandra, Fire Artisan", 1);
        assertGraveyardCount(playerB, "Craw Wurm", 1);
        assertDamageReceived(playerB, "Craw Wurm", 3);
    }
}
