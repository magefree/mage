package org.mage.test.cards.single.trk;

import mage.cards.Card;
import mage.cards.repository.CardRepository;
import mage.constants.PhaseStep;
import mage.constants.Zone;
import org.junit.Test;
import org.mage.test.player.TestPlayer;
import org.mage.test.serverside.base.CardTestPlayerBase;

import java.util.HashSet;
import java.util.Set;

/**
 * The Holodeck {7}
 * <p>
 * Once during each of your turns, you may play a permanent card you own from outside the game or from your graveyard.
 */
public class TheHolodeckTest extends CardTestPlayerBase {

    private void addToSideboard(TestPlayer p, String... names) {
        runCode("check", 1, PhaseStep.UPKEEP, p, (info, player, game) -> {
            Set<Card> set = new HashSet<>();
            for (String n : names) set.add(CardRepository.instance.findCard(n).createCard());
            game.loadCards(set, player.getId());
            for (Card c : set) { c.setZone(Zone.OUTSIDE, game); player.getSideboard().add(c); }
        });
    }

    @Test
    public void test_LandFromGraveyard() {
        addCard(Zone.BATTLEFIELD, playerA, "The Holodeck");
        addCard(Zone.GRAVEYARD, playerA, "Mountain");
        addCard(Zone.GRAVEYARD, playerA, "Memnite"); // 1/1

        playLand(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Mountain");
        checkPlayableAbility("not playable", 1, PhaseStep.POSTCOMBAT_MAIN, playerA, "Cast Memnite", false);

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertPermanentCount(playerA, "Mountain", 1);
        assertGraveyardCount(playerA, "Memnite", 1);
    }

    @Test
    public void test_Sideboard() {
        addCard(Zone.BATTLEFIELD, playerA, "The Holodeck");

        addToSideboard(playerA, "Memnite", "Ornithopter", "Shock");
        checkPlayableAbility("not playable", 1, PhaseStep.PRECOMBAT_MAIN, playerA, "Cast Shock", false);
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Memnite");
        checkPlayableAbility("not playable", 1, PhaseStep.POSTCOMBAT_MAIN, playerA, "Cast Ornithopter", false);
        checkPlayableAbility("not playable", 2, PhaseStep.PRECOMBAT_MAIN, playerA, "Cast Ornithopter", false);
        checkPlayableAbility("playable", 3, PhaseStep.PRECOMBAT_MAIN, playerA, "Cast Ornithopter", true);

        setStrictChooseMode(true);
        setStopAt(3, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        assertPermanentCount(playerA, "Memnite", 1);
    }

    @Test
    public void test_AdventureCard() {
        addCard(Zone.BATTLEFIELD, playerA, "The Holodeck");
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 3);
        addCard(Zone.GRAVEYARD, playerA, "Bonecrusher Giant");
        addCard(Zone.GRAVEYARD, playerA, "Shock"); // {this} deals 2 damage to any target

        checkPlayableAbility("playable", 1, PhaseStep.PRECOMBAT_MAIN, playerA, "Cast Bonecrusher Giant", true);
        checkPlayableAbility("not playable", 1, PhaseStep.PRECOMBAT_MAIN, playerA, "Cast Shock", false);
        checkPlayableAbility("not playable", 1, PhaseStep.PRECOMBAT_MAIN, playerA, "Cast Stomp", false);

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.POSTCOMBAT_MAIN);
        execute();
    }

    @Test
    public void test_ModalDoubleFacedCard() {
        addCard(Zone.BATTLEFIELD, playerA, "The Holodeck");
        addCard(Zone.GRAVEYARD, playerA, "Sea Gate Restoration");

        checkPlayableAbility("not playable", 1, PhaseStep.PRECOMBAT_MAIN, playerA, "Play Sea Gate, Reborn", false);

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.POSTCOMBAT_MAIN);
        execute();
    }
}
