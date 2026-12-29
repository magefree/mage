package org.mage.test.cards.single.trc;

import mage.abilities.keyword.MenaceAbility;
import mage.constants.PhaseStep;
import mage.constants.Zone;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestPlayerBase;

/**
 * Extraction Integrant {1}{B}
 * <p>
 * Artifact creatures you control have menace and "Whenever a creature blocks this creature, that creature gets -1/-1 until end of turn."
 */
public class ExtractionIntegrantTest extends CardTestPlayerBase {

    @Test
    public void test_GainsAbilities() {
        addCard(Zone.BATTLEFIELD, playerA, "Extraction Integrant");
        addCard(Zone.BATTLEFIELD, playerA, "Memnite"); // 1/1
        addCard(Zone.BATTLEFIELD, playerA, "Grizzly Bears"); // 2/2
        addCard(Zone.BATTLEFIELD, playerB, "Ornithopter"); // 0/2 flying

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        assertAbility(playerA, "Memnite", new MenaceAbility(), true);
        assertAbility(playerA, "Grizzly Bears", new MenaceAbility(), false);
        assertAbility(playerB, "Ornithopter", new MenaceAbility(), false);
    }

    @Test
    public void test_EachBlocker() {
        addCard(Zone.BATTLEFIELD, playerA, "Extraction Integrant");
        addCard(Zone.BATTLEFIELD, playerA, "Darksteel Myr"); // 0/1 indestructible
        addCard(Zone.BATTLEFIELD, playerB, "Hill Giant"); // 3/3
        addCard(Zone.BATTLEFIELD, playerB, "Memnite"); // 1/1

        attack(1, playerA, "Darksteel Myr");
        block(1, playerB, "Hill Giant", "Darksteel Myr");
        block(1, playerB, "Memnite", "Darksteel Myr");

        setChoice(playerA, "Whenever a creature blocks");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        assertGraveyardCount(playerB, "Memnite", 1);
        assertPowerToughness(playerB, "Hill Giant", 2, 2);
    }
}
