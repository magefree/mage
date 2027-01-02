package org.mage.test.cards.single.mbc;

import mage.constants.PhaseStep;
import mage.constants.Zone;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestCommander4Players;

/**
 * The Weaver King {4}{U}{B}
 * <p>
 * Shadow (This creature can block or be blocked by only creatures with shadow.)
 * Whenever The Weaver King deals combat damage to a player, they mill that many cards. Then for each opponent, put a creature card from that player's graveyard that was put there from their library this turn onto the battlefield under your control.
 */
public class TheWeaverKingMultiplayerTest extends CardTestCommander4Players {

    private static final String WEAVER = "The Weaver King";

    @Test
    public void test_OneCreatureForEachOpponent() {
        skipInitShuffling();
        removeAllCardsFromLibrary(playerB);
        removeAllCardsFromLibrary(playerC);
        addCard(Zone.LIBRARY, playerB, "Swamp", 5);
        addCard(Zone.LIBRARY, playerB, "Grizzly Bears"); // 2/2
        addCard(Zone.LIBRARY, playerB, "Hill Giant"); // 3/3
        addCard(Zone.LIBRARY, playerB, "Lightning Bolt"); // {this} deals 3 damage to any target
        addCard(Zone.LIBRARY, playerC, "Swamp", 5);
        addCard(Zone.LIBRARY, playerC, "Silvercoat Lion"); // 2/2
        addCard(Zone.BATTLEFIELD, playerA, WEAVER);
        addCard(Zone.BATTLEFIELD, playerA, "Island", 1);
        addCard(Zone.HAND, playerA, "Tome Scour"); // {U} Target player mills five cards
        addCard(Zone.GRAVEYARD, playerB, "Elvish Mystic"); // 1/1, {T}: Add {G}
        addCard(Zone.GRAVEYARD, playerD, "Elvish Mystic"); // 1/1, {T}: Add {G}

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Tome Scour", playerC);
        attack(1, playerA, WEAVER, playerB);
        setChoice(playerA, "Hill Giant");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        assertLife(playerB, 17);
        assertPermanentCount(playerA, "Hill Giant", 1);
        assertPermanentCount(playerA, "Silvercoat Lion", 1);
        assertPermanentCount(playerA, "Elvish Mystic", 0);
        assertGraveyardCount(playerB, "Grizzly Bears", 1);
        assertGraveyardCount(playerB, "Lightning Bolt", 1);
    }

    @Test
    public void test_CardFromAnotherZone_NotValid() {
        skipInitShuffling();
        removeAllCardsFromLibrary(playerB);
        addCard(Zone.LIBRARY, playerB, "Swamp", 9);
        addCard(Zone.LIBRARY, playerB, "Memnite"); // 1/1
        addCard(Zone.LIBRARY, playerB, "Swamp", 4);
        addCard(Zone.BATTLEFIELD, playerA, WEAVER);
        addCard(Zone.BATTLEFIELD, playerA, "Island", 1);
        addCard(Zone.HAND, playerA, "Tome Scour"); // {U} Target player mills five cards
        addCard(Zone.HAND, playerB, "Makeshift Mannequin"); // {3}{B}
        addCard(Zone.BATTLEFIELD, playerB, "Swamp", 4);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Tome Scour", playerB);
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerB, "Makeshift Mannequin", "Memnite");
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);
        runCode("check", 1, PhaseStep.PRECOMBAT_MAIN, playerB, (info, player, game) ->
                game.getBattlefield().getAllActivePermanents(playerB.getId()).stream()
                        .filter(permanent -> permanent.getName().equals("Memnite"))
                        .forEach(permanent -> permanent.destroy(null, game, false)));
        attack(1, playerA, WEAVER, playerB);

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        assertGraveyardCount(playerB, "Memnite", 1);
        assertPermanentCount(playerA, "Memnite", 0);
    }
}
