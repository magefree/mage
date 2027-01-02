package org.mage.test.cards.single.trc;

import mage.constants.PhaseStep;
import mage.constants.Zone;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestPlayerBase;

import static org.junit.Assert.*;

/**
 * Q, Your Illustrious Host {W}{U}{B}{R}{G}
 * <p>
 * Tap three untapped Faeries you control: Exile cards from the top of your library until you exile a nonland card. You may cast that card without paying its mana cost.
 */
public class QYourIllustriousHostTest extends CardTestPlayerBase {

    static final PhaseStep M1 = PhaseStep.PRECOMBAT_MAIN, M2 = PhaseStep.POSTCOMBAT_MAIN;

    private void q(String... c) {
        addCard(Zone.BATTLEFIELD, playerA, "Q, Your Illustrious Host");
        addCard(Zone.BATTLEFIELD, playerA, "Spellstutter Sprite", 3);
        removeAllCardsFromLibrary(playerA);
        skipInitShuffling();

        for (String x : c) addCard(Zone.LIBRARY, playerA, x);
        activateAbility(1, M1, playerA, "Tap three untapped");
        for (int i = 0; i < 3; i++) setChoice(playerA, "Spellstutter Sprite");
    }

    @Test
    public void test_ExileAndCast() {
        addCard(Zone.BATTLEFIELD, playerA, "Q, Your Illustrious Host");
        addCard(Zone.BATTLEFIELD, playerA, "Spellstutter Sprite", 3); // 1/1 flying, flash
        skipInitShuffling();
        addCard(Zone.LIBRARY, playerA, "Island", 2);
        addCard(Zone.LIBRARY, playerA, "Divination"); // Draw two cards
        addCard(Zone.LIBRARY, playerA, "Forest");

        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Tap three untapped Faeries");
        setChoice(playerA, "Spellstutter Sprite");
        setChoice(playerA, "Spellstutter Sprite");
        setChoice(playerA, "Spellstutter Sprite");
        setChoice(playerA, true);

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertTappedCount("Spellstutter Sprite", true, 3);
        assertExileCount(playerA, "Forest", 1);
        assertGraveyardCount(playerA, "Divination", 1);
        assertHandCount(playerA, 2);
    }

    @Test
    public void test_AdditionalCost() {
        q("Island", "Island", "Village Rites");
        setChoice(playerA, true);
        setChoice(playerA, "Q, Your Illustrious Host");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertGraveyardCount(playerA, "Village Rites", 1);
        assertGraveyardCount(playerA, "Q, Your Illustrious Host", 1);
        assertHandCount(playerA, 2);
    }

    @Test
    public void test_SplitCard() {
        q("Island", "Fire // Ice");
        setChoice(playerA, true);
        setChoice(playerA, "Cast Ice");
        addTarget(playerA, "Q, Your Illustrious Host");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertGraveyardCount(playerA, "Fire // Ice", 1);
        assertTapped("Q, Your Illustrious Host", true);
    }

    @Test
    public void test_FaeriesWithSummoningSickness() {
        skipInitShuffling();
        addCard(Zone.LIBRARY, playerA, "Memnite"); // {0} 1/1
        addCard(Zone.BATTLEFIELD, playerA, "Q, Your Illustrious Host");
        addCard(Zone.BATTLEFIELD, playerA, "Island", 3);
        addCard(Zone.HAND, playerA, "Zephyr Sprite", 3); // {U} 1/1 flying

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Zephyr Sprite", true);
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Zephyr Sprite", true);
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Zephyr Sprite", true);
        checkPlayableAbility("playable", 1, PhaseStep.POSTCOMBAT_MAIN, playerA, "Tap three untapped", true);
        activateAbility(1, PhaseStep.POSTCOMBAT_MAIN, playerA, "Tap three untapped");
        setChoice(playerA, "Zephyr Sprite", 3); // to tap
        setChoice(playerA, true); // cast for free

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertTappedCount("Zephyr Sprite", true, 3);
        assertPermanentCount(playerA, "Memnite", 1);
    }
}
