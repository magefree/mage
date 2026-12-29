package org.mage.test.cards.single.trk;

import mage.constants.PhaseStep;
import mage.constants.Zone;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestCommander4Players;

/**
 * Blastoneuron {3}{B}
 * <p>
 * Flying
 * When this creature enters, exile target creature card with mana value 3 or less from your graveyard. Create a token that's a copy of it. That token gains haste. Sacrifice it at the beginning of the next end step.
 * Whenever one or more cards leave your graveyard, each opponent loses 1 life and you gain 1 life.
 */
public class BlastoneuronMultiplayerTest extends CardTestCommander4Players {

    @Test
    public void test_TwoCards_OneTrigger() {
        addCard(Zone.BATTLEFIELD, playerA, "Blastoneuron");
        addCard(Zone.BATTLEFIELD, playerA, "Tormod's Crypt"); // {T}, Sacrifice this artifact: Exile target player's graveyard
        addCard(Zone.GRAVEYARD, playerA, "Memnite"); // 1/1
        addCard(Zone.GRAVEYARD, playerA, "Forest");

        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}, Sacrifice", playerA);

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        assertExileCount(playerA, "Memnite", 1);
        assertExileCount(playerA, "Forest", 1);
        assertLife(playerA, 21);
        assertLife(playerB, 19);
        assertLife(playerC, 19);
        assertLife(playerD, 19);
    }
}
