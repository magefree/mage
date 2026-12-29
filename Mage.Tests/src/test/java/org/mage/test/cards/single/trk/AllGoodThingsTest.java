package org.mage.test.cards.single.trk;

import mage.constants.PhaseStep;
import mage.constants.Zone;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestPlayerBase;

/**
 * All Good Things... {3}{G}{U}
 * <p>
 * (As this Saga enters and after your draw step, add a lore counter. Sacrifice after IV.)
 * I, II, III — Draw two cards, then exile a card from your hand.
 * IV — If all cards exiled with this Saga share a card type, you gain 10 life.
 */
public class AllGoodThingsTest extends CardTestPlayerBase {

    @Test
    public void test_DrawAndExile() {
        addCard(Zone.HAND, playerA, "All Good Things...");
        addCard(Zone.BATTLEFIELD, playerA, "Forest", 4);
        addCard(Zone.BATTLEFIELD, playerA, "Island", 2);
        skipInitShuffling();
        addCard(Zone.LIBRARY, playerA, "Forest");
        addCard(Zone.LIBRARY, playerA, "Shock"); // {this} deals 2 damage to any target

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "All Good Things...");
        setChoice(playerA, "Shock");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        assertExileCount(playerA, "Shock", 1);
        assertHandCount(playerA, "Forest", 1);
    }

    @Test
    public void test_ShareCardType() {
        addCard(Zone.HAND, playerA, "All Good Things...");
        addCard(Zone.BATTLEFIELD, playerA, "Tropical Island", 5);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "All Good Things...");

        skipInitShuffling();
        addCard(Zone.LIBRARY, playerA, "Grizzly Bears", 3); // 2/2
        addCard(Zone.LIBRARY, playerA, "Memnite", 2); // 1/1
        setChoice(playerA, "Memnite");
        setChoice(playerA, "Memnite");
        setChoice(playerA, "Grizzly Bears");

        setStrictChooseMode(true);
        setStopAt(7, PhaseStep.BEGIN_COMBAT);
        execute();

        assertExileCount(playerA, "Memnite", 2);
        assertExileCount(playerA, "Grizzly Bears", 1);
        assertLife(playerA, 30);
        assertGraveyardCount(playerA, "All Good Things...", 1);
    }
}
