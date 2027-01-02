package org.mage.test.cards.single.m21;

import mage.constants.PhaseStep;
import mage.constants.Zone;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestPlayerBase;

public class SanctumOfAllTest extends CardTestPlayerBase {

    // If a triggered ability of another Shrine you control triggers while you control six or more Shrines,
    // that ability triggers an additional time.
    private static final String sanctum = "Sanctum of All";

    // Legendary Enchantment Creature - Shrine
    private static final String goShintai = "Go-Shintai of Shared Purpose";

    // Until end of turn, target creature gets +2/+0 and gains "When this creature dies, return it to the battlefield
    // tapped under its owner's control and you create a Treasure token."
    private static final String fake = "Fake Your Own Death"; // {1}{B}

    private void runShrineDies(int otherShrines, int treasures) {
        addCard(Zone.BATTLEFIELD, playerA, sanctum);
        addCard(Zone.BATTLEFIELD, playerA, goShintai);
        String[] shrines = {"Honden of Cleansing Fire", "Honden of Seeing Winds", "Honden of Life's Web",
                "Honden of Night's Reach", "Honden of Infinite Rage"};
        for (int i = 0; i < otherShrines; i++) {
            addCard(Zone.BATTLEFIELD, playerA, shrines[i]);
        }
        addCard(Zone.HAND, playerA, fake);
        addCard(Zone.HAND, playerA, "Murder"); // {1}{B}{B}
        addCard(Zone.BATTLEFIELD, playerA, "Swamp", 5);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, fake, goShintai, true);
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Murder", goShintai);

        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertGraveyardCount(playerA, "Murder", 1);
        assertPermanentCount(playerA, goShintai, 1);
        assertPermanentCount(playerA, "Treasure Token", treasures);
    }

    @Test
    public void test_ShrineDies_SixShrinesRemain() {
        runShrineDies(5, 2);
    }

    @Test
    public void test_ShrineDies_FiveShrinesRemain() {
        runShrineDies(4, 1);
    }
}
