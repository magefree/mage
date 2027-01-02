package org.mage.test.cards.single.trc;

import mage.constants.CardType;
import mage.constants.PhaseStep;
import mage.constants.Zone;
import mage.counters.CounterType;
import org.junit.Test;
import org.mage.test.player.TestPlayer;
import org.mage.test.serverside.base.CardTestPlayerBase;

/**
 * S.S. Botany Bay {3}
 * <p>
 * {T}: Each opponent exiles a card from their graveyard. You may exile a card from your graveyard.
 * Station
 * 8+ | Flying
 * Whenever S.S. Botany Bay deals combat damage to a player, return each creature card you own exiled with it to the battlefield.
 */
public class SSBotanyBayTest extends CardTestPlayerBase {

    @Test
    public void test_OwnCard_Decline() {
        addCard(Zone.BATTLEFIELD, playerA, "S.S. Botany Bay");
        addCard(Zone.GRAVEYARD, playerA, "Grizzly Bears"); // 2/2
        addCard(Zone.GRAVEYARD, playerB, "Forest");

        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Each opponent");
        setChoice(playerB, "Forest");
        setChoice(playerA, TestPlayer.CHOICE_SKIP);

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertGraveyardCount(playerA, "Grizzly Bears", 1);
        assertExileCount(playerB, "Forest", 1);
    }

    @Test
    public void test_ReturnOwnCreatures() {
        addCard(Zone.BATTLEFIELD, playerA, "S.S. Botany Bay");
        addCard(Zone.GRAVEYARD, playerA, "Grizzly Bears"); // 2/2
        addCard(Zone.GRAVEYARD, playerB, "Hill Giant"); // 3/3

        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Each opponent exiles");
        setChoice(playerA, "Grizzly Bears");
        addCounters(3, PhaseStep.UPKEEP, playerA, "S.S. Botany Bay", CounterType.CHARGE, 8);
        attack(3, playerA, "S.S. Botany Bay");

        setChoice(playerB, "Hill Giant");

        setStrictChooseMode(true);
        setStopAt(3, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        assertPermanentCount(playerA, "Grizzly Bears", 1);
        assertPermanentCount(playerA, "Hill Giant", 0);
        assertExileCount(playerB, "Hill Giant", 1);
    }

    @Test
    public void test_DoubleFacedCards() {
        addCard(Zone.BATTLEFIELD, playerA, "S.S. Botany Bay");
        addCard(Zone.GRAVEYARD, playerA, "Delver of Secrets");
        addCard(Zone.GRAVEYARD, playerA, "Halvar, God of Battle");

        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Each opponent");
        setChoice(playerA, "Delver of Secrets");
        activateAbility(3, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Each opponent");
        setChoice(playerA, "Halvar, God of Battle");

        addCounters(5, PhaseStep.UPKEEP, playerA, "S.S. Botany Bay", CounterType.CHARGE, 8);
        attack(5, playerA, "S.S. Botany Bay");

        setStrictChooseMode(true);
        setStopAt(5, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        assertPermanentCount(playerA, "Delver of Secrets", 1);
        assertPermanentCount(playerA, "Halvar, God of Battle", 1);
    }

    @Test
    public void test_NewObject() {
        addCard(Zone.BATTLEFIELD, playerA, "S.S. Botany Bay");
        addCard(Zone.GRAVEYARD, playerA, "Grizzly Bears"); // 2/2
        addCard(Zone.HAND, playerA, "Boomerang"); // {U}{U} Return target permanent to its owner's hand
        addCard(Zone.BATTLEFIELD, playerA, "Island", 5);

        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Each opponent");
        setChoice(playerA, "Grizzly Bears");
        castSpell(1, PhaseStep.POSTCOMBAT_MAIN, playerA, "Boomerang", "S.S. Botany Bay");

        castSpell(3, PhaseStep.PRECOMBAT_MAIN, playerA, "S.S. Botany Bay");
        addCounters(5, PhaseStep.UPKEEP, playerA, "S.S. Botany Bay", CounterType.CHARGE, 8);
        attack(5, playerA, "S.S. Botany Bay");

        setStrictChooseMode(true);
        setStopAt(5, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        assertLife(playerB, 17);
        assertPermanentCount(playerA, "Grizzly Bears", 0);
    }

    @Test
    public void test_Station_NotEnoughCounters() {
        addCard(Zone.BATTLEFIELD, playerA, "S.S. Botany Bay");
        addCounters(1, PhaseStep.UPKEEP, playerA, "S.S. Botany Bay", CounterType.CHARGE, 7);

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertType("S.S. Botany Bay", CardType.CREATURE, false);
    }
}
