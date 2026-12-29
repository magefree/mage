package org.mage.test.cards.single.trk;

import mage.cards.Card;
import mage.cards.repository.CardRepository;
import mage.constants.PhaseStep;
import mage.constants.Zone;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestCommander4Players;

import java.util.Collections;

/**
 * The Holodeck {7}
 * <p>
 * Once during each of your turns, you may play a permanent card you own from outside the game or from your graveyard.
 */
public class TheHolodeckMultiplayerTest extends CardTestCommander4Players {

    @Test
    public void test_CommanderIsNotOutsideTheGame() {
        addCard(Zone.BATTLEFIELD, playerA, "The Holodeck");

        runCode("check", 1, PhaseStep.UPKEEP, playerA, (info, player, game) -> {
            Card c = CardRepository.instance.findCard("Memnite").createCard();
            game.loadCards(Collections.singleton(c), player.getId());
            c.setZone(Zone.OUTSIDE, game);
            player.getSideboard().add(c);
            });
        checkPlayableAbility("not playable", 1, PhaseStep.PRECOMBAT_MAIN, playerA, "Cast Memnite", false);

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.POSTCOMBAT_MAIN);
        execute();
    }
}
