package org.mage.test.cards.single.trk;

import mage.constants.PhaseStep;
import mage.constants.Zone;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestPlayerBase;

/**
 * Gwyndala, the Progeny {1}{U}
 * <p>
 * When Gwyndala enters, create a colorless Equipment artifact token named Neuroflux Heirloom with "Equipped creature gets +1/+1" and equip {2}. Attach it to Gwyndala.
 * {2}: Each Equipment token you control becomes a copy of target Equipment you control until end of turn.
 */
public class GwyndalaTheProgenyTest extends CardTestPlayerBase {

    @Test
    public void test_TokenAndCopy() {
        addCard(Zone.HAND, playerA, "Gwyndala, the Progeny");
        addCard(Zone.BATTLEFIELD, playerA, "Island", 4);
        addCard(Zone.BATTLEFIELD, playerA, "Bonesplitter"); // Equipped creature gets +2/+0. Equip {1}

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Gwyndala, the Progeny");
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);
        checkPermanentCount("permanents", 1, PhaseStep.PRECOMBAT_MAIN, playerA, "Neuroflux Heirloom", 1);
        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{2}: Each Equipment", "Bonesplitter");
        checkPermanentCount("permanents", 1, PhaseStep.POSTCOMBAT_MAIN, playerA, "Bonesplitter", 2);

        setStrictChooseMode(true);
        setStopAt(2, PhaseStep.UPKEEP);
        execute();

        assertPermanentCount(playerA, "Bonesplitter", 1);
        assertPowerToughness(playerA, "Gwyndala, the Progeny", 2, 2);
    }

    @Test
    public void test_EndOfTurn() {
        addCard(Zone.HAND, playerA, "Gwyndala, the Progeny");
        addCard(Zone.BATTLEFIELD, playerA, "Island", 4);
        addCard(Zone.BATTLEFIELD, playerA, "Bonesplitter"); // Equipped creature gets +2/+0. Equip {1}

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Gwyndala, the Progeny", true);
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);
        checkPT("pt", 1, PhaseStep.PRECOMBAT_MAIN, playerA, "Gwyndala, the Progeny", 2, 2);
        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{2}: Each Equipment", "Bonesplitter");
        checkPT("pt", 1, PhaseStep.BEGIN_COMBAT, playerA, "Gwyndala, the Progeny", 3, 1);

        setStrictChooseMode(true);
        setStopAt(2, PhaseStep.UPKEEP);
        execute();

        assertPowerToughness(playerA, "Gwyndala, the Progeny", 2, 2);
        assertPermanentCount(playerA, "Neuroflux Heirloom", 1);
    }

    @Test
    public void test_ManyTokens() {
        addCard(Zone.HAND, playerA, "Gwyndala, the Progeny", 1);
        addCard(Zone.BATTLEFIELD, playerA, "Island", 11);
        addCard(Zone.BATTLEFIELD, playerA, "Bonesplitter"); // Equipped creature gets +2/+0. Equip {1}
        addCard(Zone.BATTLEFIELD, playerA, "Cogwork Assembler"); // 2/3

        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{7}: Create", "Bonesplitter");
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Gwyndala, the Progeny", true);
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);
        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{2}: Each Equipment", "Neuroflux Heirloom");
        checkPermanentCount("permanents", 1, PhaseStep.BEGIN_COMBAT, playerA, "Neuroflux Heirloom", 2);
        checkPermanentCount("permanents", 1, PhaseStep.BEGIN_COMBAT, playerA, "Bonesplitter", 1);

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.POSTCOMBAT_MAIN);
        execute();
    }

    @Test
    public void test_TwoActivations() {
        addCard(Zone.HAND, playerA, "Gwyndala, the Progeny");
        addCard(Zone.BATTLEFIELD, playerA, "Island", 6);
        addCard(Zone.BATTLEFIELD, playerA, "Bonesplitter"); // Equipped creature gets +2/+0. Equip {1}
        addCard(Zone.BATTLEFIELD, playerA, "Leonin Scimitar"); // Equipped creature gets +1/+1. Equip {1}

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Gwyndala, the Progeny", true);
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);
        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{2}: Each Equipment", "Leonin Scimitar");
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);
        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{2}: Each Equipment", "Bonesplitter");
        checkPT("pt", 1, PhaseStep.BEGIN_COMBAT, playerA, "Gwyndala, the Progeny", 3, 1);
        checkPermanentCount("permanents", 1, PhaseStep.BEGIN_COMBAT, playerA, "Bonesplitter", 2);

        setStrictChooseMode(true);
        setStopAt(2, PhaseStep.UPKEEP);
        execute();

        assertPermanentCount(playerA, "Neuroflux Heirloom", 1);
        assertPowerToughness(playerA, "Gwyndala, the Progeny", 2, 2);
    }
}
