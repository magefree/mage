package org.mage.test.cards.single.mat;

import mage.abilities.keyword.FlyingAbility;
import mage.constants.CardType;
import mage.constants.PhaseStep;
import mage.constants.Zone;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestPlayerBase;

/**
 * @author JayDi85
 */
public class SparkRuptureTest extends CardTestPlayerBase {

    @Test
    public void test_PlaneswalkerAffectedBySparkRupture_CanGainAbilitiesAfterward() {
        // Spark Rupture
        // A planeswalker affected by Spark Rupture loses all abilities it has, not only loyalty
        // abilities. The resulting creature may gain abilities after Spark Rupture enters the battlefield.
        // (2023-05-12)

        // When this enchantment enters, draw a card.
        // Each planeswalker with one or more loyalty counters on it loses all abilities and is a
        // creature with power and toughness each equal to the number of loyalty counters on it.
        addCard(Zone.BATTLEFIELD, playerA, "Spark Rupture");
        // Legendary Planeswalker - Narset (starting loyalty 5)
        // Each opponent can't draw more than one card each turn.
        addCard(Zone.BATTLEFIELD, playerA, "Narset, Parter of Veils");
        // Target creature gains flying until end of turn.
        addCard(Zone.HAND, playerA, "Jump"); // {U}
        addCard(Zone.BATTLEFIELD, playerA, "Island");

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Jump", "Narset, Parter of Veils");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        assertPermanentCount(playerA, "Narset, Parter of Veils", 1);
        assertType("Narset, Parter of Veils", CardType.CREATURE, true);
        assertType("Narset, Parter of Veils", CardType.PLANESWALKER, false);
        assertPowerToughness(playerA, "Narset, Parter of Veils", 5, 5);
        assertAbility(playerA, "Narset, Parter of Veils", FlyingAbility.getInstance(), true);
    }
}
