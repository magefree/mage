package org.mage.test.cards.single.trc;

import mage.cards.Card;
import mage.constants.PhaseStep;
import mage.constants.Zone;
import org.junit.Assert;
import org.junit.Test;
import org.mage.test.player.TestPlayer;
import org.mage.test.serverside.base.CardTestPlayerBase;

/**
 * Lt. Arex, Ever-Adapting {5}{G}{U}
 * <p>
 * Trample
 * Strange new worlds — Lt. Arex's power and toughness are each equal to the number of differently named lands you control.
 * When Lt. Arex enters, draw three cards. You may put up to three land cards from your hand onto the battlefield tapped.
 */
public class LtArexEverAdaptingTest extends CardTestPlayerBase {

    @Test
    public void test_PowerAndLands() {
        addCard(Zone.HAND, playerA, "Lt. Arex, Ever-Adapting");
        addCard(Zone.HAND, playerA, "Mountain", 2);
        addCard(Zone.BATTLEFIELD, playerA, "Forest", 6);
        addCard(Zone.BATTLEFIELD, playerA, "Island");

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Lt. Arex, Ever-Adapting");
        setChoice(playerA, "Mountain^Mountain");
        setChoice(playerA, TestPlayer.CHOICE_SKIP);

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        assertPermanentCount(playerA, "Mountain", 2);
        assertTappedCount("Mountain", true, 2);
        assertPowerToughness(playerA, "Lt. Arex, Ever-Adapting", 3, 3);
    }

    @Test
    public void test_DrawThreeCards() {
        addCard(Zone.HAND, playerA, "Lt. Arex, Ever-Adapting");
        addCard(Zone.BATTLEFIELD, playerA, "Tropical Island", 7);
        skipInitShuffling();
        addCard(Zone.LIBRARY, playerA, "Memnite", 3); // 1/1

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Lt. Arex, Ever-Adapting");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertPermanentCount(playerA, "Lt. Arex, Ever-Adapting", 1);
        assertHandCount(playerA, "Memnite", 3);
    }

    @Test
    public void test_PowerInGraveyard() {
        addCard(Zone.GRAVEYARD, playerA, "Lt. Arex, Ever-Adapting");
        addCard(Zone.HAND, playerA, "Lt. Arex, Ever-Adapting");

        addCard(Zone.BATTLEFIELD, playerA, "Forest", 2);
        addCard(Zone.BATTLEFIELD, playerA, "Island");
        addCard(Zone.BATTLEFIELD, playerA, "Swamp");

        addCard(Zone.GRAVEYARD, playerA, "Tarmogoyf"); // */1+*

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        Card arex = playerA.getGraveyard().getCards(currentGame).stream()
                .filter(card -> card.getName().startsWith("Lt. Arex"))
                .findFirst().orElseThrow(() -> new AssertionError("Lt. Arex must be in the graveyard"));
        Assert.assertEquals(3, arex.getPower().getValue());
    }

    @Test
    public void test_PowerInGraveyard_OtherEffects() {
        addCard(Zone.GRAVEYARD, playerA, "Lt. Arex, Ever-Adapting");

        addCard(Zone.BATTLEFIELD, playerA, "Reveillark"); // 4/3 flying
        addCard(Zone.BATTLEFIELD, playerA, "Forest");
        addCard(Zone.BATTLEFIELD, playerA, "Island");
        addCard(Zone.BATTLEFIELD, playerA, "Swamp");

        addCard(Zone.BATTLEFIELD, playerB, "Swamp", 4);
        addCard(Zone.HAND, playerB, "Doom Blade"); // {1}{B} Destroy target nonblack creature

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerB, "Doom Blade", "Reveillark");

        addTarget(playerA, TestPlayer.TARGET_SKIP); // no valid cards for Reveillark

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        assertGraveyardCount(playerA, "Lt. Arex, Ever-Adapting", 1);
    }
}
