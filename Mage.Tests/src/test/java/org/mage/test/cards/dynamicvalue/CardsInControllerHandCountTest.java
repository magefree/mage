package org.mage.test.cards.dynamicvalue;

import mage.cards.Card;
import mage.constants.PhaseStep;
import mage.constants.Zone;
import org.junit.Assert;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestPlayerBase;

import java.util.List;

public class CardsInControllerHandCountTest extends CardTestPlayerBase {

    /**
     * Scorched Earth
     * {X}{R}
     * Sorcery
     * As an additional cost to cast this spell, discard X land cards.
     * Destroy X target lands.
     */
    @Test
    public void testLandsCountsLandCardsOnly() {
        addCard(Zone.HAND, playerA, "Scorched Earth");
        addCard(Zone.HAND, playerA, "Forest", 2);
        addCard(Zone.HAND, playerA, "Lightning Bolt", 3);

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertHandCount(playerA, 6);

        Card scorchedEarth = playerA.getHand().getCards(currentGame).stream()
                .filter(card -> card.getName().equals("Scorched Earth"))
                .findFirst()
                .orElse(null);
        Assert.assertNotNull(scorchedEarth);
        List<String> rules = scorchedEarth.getRules(currentGame);
        Assert.assertTrue("Expected \"land cards in your hand: 2\" in " + rules,
                rules.stream().anyMatch(rule -> rule.contains("land cards in your hand: 2")));
    }

    /**
     * Sturmgeist
     * {3}{U}{U}
     * Creature - Spirit
     * Sturmgeist's power and toughness are each equal to the number of cards in your hand.
     */
    @Test
    public void testAnyCountsEveryCardInHand() {
        addCard(Zone.BATTLEFIELD, playerA, "Sturmgeist");
        addCard(Zone.HAND, playerA, "Forest", 2);
        addCard(Zone.HAND, playerA, "Lightning Bolt", 3);

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertPowerToughness(playerA, "Sturmgeist", 5, 5);
    }

    /**
     * Dread Slag
     * {3}{B}{R}
     * Creature - Horror
     * Trample
     * Dread Slag gets -4/-4 for each card in your hand.
     */
    @Test
    public void testAnySingularCountsEveryCardInHand() {
        addCard(Zone.BATTLEFIELD, playerA, "Dread Slag");
        addCard(Zone.HAND, playerA, "Forest");
        addCard(Zone.HAND, playerA, "Lightning Bolt");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertPowerToughness(playerA, "Dread Slag", 1, 1);
    }
}
