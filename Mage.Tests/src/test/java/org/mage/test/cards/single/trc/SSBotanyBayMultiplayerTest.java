package org.mage.test.cards.single.trc;

import mage.constants.PhaseStep;
import mage.constants.Zone;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestCommander4Players;

/**
 * S.S. Botany Bay {3}
 * <p>
 * {T}: Each opponent exiles a card from their graveyard. You may exile a card from your graveyard.
 * Station
 * 8+ | Flying
 * Whenever S.S. Botany Bay deals combat damage to a player, return each creature card you own exiled with it to the battlefield.
 */
public class SSBotanyBayMultiplayerTest extends CardTestCommander4Players {

    @Test
    public void test_EachOpponent() {
        addCard(Zone.BATTLEFIELD, playerA, "S.S. Botany Bay");
        addCard(Zone.GRAVEYARD, playerA, "Memnite"); // 1/1
        addCard(Zone.GRAVEYARD, playerB, "Grizzly Bears"); // 2/2
        addCard(Zone.GRAVEYARD, playerB, "Hill Giant"); // 3/3
        addCard(Zone.GRAVEYARD, playerC, "Silvercoat Lion"); // 2/2

        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Each opponent");
        setChoice(playerB, "Hill Giant");
        setChoice(playerA, "Memnite");

        setChoice(playerC, "Silvercoat Lion");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertExileCount("Hill Giant", 1);
        assertExileCount("Silvercoat Lion", 1);
        assertExileCount("Memnite", 1);
        assertGraveyardCount(playerB, "Grizzly Bears", 1);
    }
}
