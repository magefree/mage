package org.mage.test.cards.single.nac;

import mage.constants.PhaseStep;
import mage.constants.Zone;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestCommanderDuelBase;

/**
 * Legendary Creature - Serpent Noble
 * At the beginning of your first upkeep, if The Noble Serpent is in your command zone, mill four cards.
 * At the beginning of your end step, return target sea monster creature card from your graveyard to the battlefield.
 */
public class TheNobleSerpentTest extends CardTestCommanderDuelBase {

    private static final String SERPENT = "The Noble Serpent";

    @Test
    public void millsOnlyAtOwnersFirstUpkeep() {
        addCard(Zone.COMMAND, playerB, SERPENT);

        setStopAt(4, PhaseStep.PRECOMBAT_MAIN);
        execute();

        assertGraveyardCount(playerB, 4);
    }

    @Test
    public void doesNotMillOnOpponentsUpkeep() {
        addCard(Zone.COMMAND, playerB, SERPENT);
        setStopAt(1, PhaseStep.PRECOMBAT_MAIN);
        execute();

        assertGraveyardCount(playerB, 0);
    }

    @Test
    public void skippedAndAdditionalUpkeeps() {
        addCard(Zone.COMMAND, playerA, SERPENT);
        // Players skip their upkeep steps.
        addCard(Zone.BATTLEFIELD, playerA, "Eon Hub");
        addCard(Zone.BATTLEFIELD, playerA, "Forest", 2);
        addCard(Zone.BATTLEFIELD, playerA, "Island", 3);
        // Destroy target artifact or enchantment.
        addCard(Zone.HAND, playerA, "Naturalize");
        // Enchant player
        // At the beginning of enchanted player's first upkeep each turn, that player gets an additional upkeep step after this step.
        addCard(Zone.HAND, playerA, "Paradox Haze");

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Naturalize", "Eon Hub", true);
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Paradox Haze", playerA);
        checkGraveyardCount("Naturalize resolved", 1, PhaseStep.BEGIN_COMBAT, playerA, "Naturalize", 1);
        setStopAt(3, PhaseStep.PRECOMBAT_MAIN);
        execute();

        assertGraveyardCount(playerA, 6);
    }

    @Test
    public void interveningIfChecksCommandZoneOnResolution() {
        addCard(Zone.COMMAND, playerA, SERPENT);
        // You may cast spells as though they had flash.
        addCard(Zone.BATTLEFIELD, playerA, "Leyline of Anticipation");
        // While not strictly realistic, we need to assert the intervening if condition checks the command zone on resolution.
        addCard(Zone.BATTLEFIELD, playerA, "Island", 6);
        addCard(Zone.BATTLEFIELD, playerA, "Swamp");
        addCard(Zone.BATTLEFIELD, playerA, "Forest");

        castSpell(1, PhaseStep.UPKEEP, playerA, SERPENT);
        setStopAt(1, PhaseStep.PRECOMBAT_MAIN);
        execute();

        assertPermanentCount(playerA, SERPENT, 1);
        assertGraveyardCount(playerA, 0);
    }

    @Test
    public void doesNotMillIfReturnedAfterFirstUpkeep() {
        addCard(Zone.COMMAND, playerB, SERPENT);
        addCard(Zone.BATTLEFIELD, playerB, "Leyline of Anticipation");
        addCard(Zone.BATTLEFIELD, playerB, "Island", 6);
        addCard(Zone.BATTLEFIELD, playerB, "Swamp");
        addCard(Zone.BATTLEFIELD, playerB, "Forest");
        addCard(Zone.BATTLEFIELD, playerA, "Swamp", 3);
        // Destroy target creature.
        addCard(Zone.HAND, playerA, "Murder");

        castSpell(1, PhaseStep.UPKEEP, playerB, SERPENT);
        castSpell(2, PhaseStep.PRECOMBAT_MAIN, playerA, "Murder", SERPENT);
        setChoice(playerB, true);
        setStopAt(4, PhaseStep.PRECOMBAT_MAIN);
        execute();

        assertGraveyardCount(playerB, 0);
    }

    @Test
    public void doesNotReturnAnotherMonsterOnOpponentsEndStep() {
        addCard(Zone.BATTLEFIELD, playerA, SERPENT);
        addCard(Zone.GRAVEYARD, playerA, "Kraken Hatchling");
        addCard(Zone.GRAVEYARD, playerA, "Giant Octopus");
        addTarget(playerA, "Kraken Hatchling");

        setStopAt(3, PhaseStep.PRECOMBAT_MAIN);
        execute();

        assertPermanentCount(playerA, "Kraken Hatchling", 1);
        assertGraveyardCount(playerA, "Giant Octopus", 1);
    }
}
