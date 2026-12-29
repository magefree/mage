package org.mage.test.cards.single.trk;

import mage.cards.Card;
import mage.constants.AsThoughEffectType;
import mage.constants.PhaseStep;
import mage.constants.Zone;
import mage.game.Game;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestCommander4Players;

import java.util.UUID;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * Vulcan Mind-Meld {U}
 * <p>
 * Target opponent looks at the top card of your library, then exiles it face down. You look at the top two cards of their library, then exile them face down. For each card exiled this way, the player who exiled it may play it for as long as it remains exiled. Mana of any type can be spent to cast spells this way.
 */
public class VulcanMindMeldMultiplayerTest extends CardTestCommander4Players {

    private static Card findInExile(Game game, String cardName) {
        return game.getExile().getExileZones().stream()
                .flatMap(zone -> zone.getCards(game).stream())
                .filter(card -> card.getName().equals(cardName))
                .findFirst().orElseThrow(AssertionError::new);
    }

    private static boolean canLookAt(Game game, Card card, UUID playerId) {
        return !game.getContinuousEffects().asThough(card.getId(), AsThoughEffectType.LOOK_AT_FACE_DOWN,
                null, playerId, game).isEmpty();
    }

    @Test
    public void test_OnlyPlayerWhoExiled() {
        addCard(Zone.HAND, playerA, "Vulcan Mind-Meld");
        addCard(Zone.BATTLEFIELD, playerA, "Island");
        skipInitShuffling();
        addCard(Zone.LIBRARY, playerA, "Shock", 2); // {this} deals 2 damage to any target
        addCard(Zone.LIBRARY, playerB, "Forest");
        addCard(Zone.LIBRARY, playerB, "Memnite"); // 1/1

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Vulcan Mind-Meld", playerB);
        runCode("check", 1, PhaseStep.POSTCOMBAT_MAIN, playerA, (info, player, game) -> {
            Card shock = findInExile(game, "Shock");
            Card memnite = findInExile(game, "Memnite");
            Card forest = findInExile(game, "Forest");
            assertTrue(shock.isFaceDown(game));
            assertTrue(memnite.isFaceDown(game));
            assertTrue(forest.isFaceDown(game));
            assertTrue(canLookAt(game, shock, playerB.getId()));
            assertFalse(canLookAt(game, shock, playerA.getId()));
            assertFalse(canLookAt(game, shock, playerC.getId()));
            assertTrue(canLookAt(game, memnite, playerA.getId()));
            assertTrue(canLookAt(game, forest, playerA.getId()));
            assertFalse(canLookAt(game, memnite, playerB.getId()));
            assertFalse(canLookAt(game, forest, playerD.getId()));
        });
        checkPlayableAbility("playable", 1, PhaseStep.POSTCOMBAT_MAIN,
                playerA, "Cast Memnite", true);
        checkPlayableAbility("playable", 1, PhaseStep.POSTCOMBAT_MAIN,
                playerC, "Cast Memnite", false);

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();
    }
}
