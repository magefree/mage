package org.mage.test.cards.single.trk;

import mage.constants.PhaseStep;
import mage.constants.Zone;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestPlayerBase;

/**
 * Tasha Yar, Out of Time {1}{R}
 * <p>
 * Haste
 * When Tasha Yar dies, exile the top card of your library. Until the end of your next turn, you may play that card.
 * {2}{R}, Exile this card from your graveyard: Create a token that's a copy of this card. Sacrifice it at the beginning of the next end step. Activate only as a sorcery.
 */
public class TashaYarOutOfTimeTest extends CardTestPlayerBase {

    @Test
    public void test_Dies_PlayExiledCard() {
        removeAllCardsFromLibrary(playerA);
        skipInitShuffling();
        addCard(Zone.LIBRARY, playerA, "Forest", 5);
        addCard(Zone.LIBRARY, playerA, "Silvercoat Lion"); // {1}{W} 2/2
        addCard(Zone.BATTLEFIELD, playerA, "Tasha Yar, Out of Time");
        addCard(Zone.BATTLEFIELD, playerA, "Plains", 2);
        addCard(Zone.HAND, playerB, "Shock"); // {this} deals 2 damage to any target
        addCard(Zone.BATTLEFIELD, playerB, "Mountain", 1);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerB, "Shock", "Tasha Yar, Out of Time");
        checkExileCount("exiled", 1, PhaseStep.POSTCOMBAT_MAIN, playerA, "Silvercoat Lion", 1);

        // can be played on your next turn
        checkPlayableAbility("next turn", 3, PhaseStep.PRECOMBAT_MAIN, playerA, "Cast Silvercoat Lion", true);
        castSpell(3, PhaseStep.PRECOMBAT_MAIN, playerA, "Silvercoat Lion");

        setStrictChooseMode(true);
        setStopAt(3, PhaseStep.BEGIN_COMBAT);
        execute();

        assertGraveyardCount(playerA, "Tasha Yar, Out of Time", 1);
        assertPermanentCount(playerA, "Silvercoat Lion", 1);
    }

    @Test
    public void test_Dies_UntilEndOfNextTurn() {
        removeAllCardsFromLibrary(playerA);
        skipInitShuffling();
        addCard(Zone.LIBRARY, playerA, "Forest", 5);
        addCard(Zone.LIBRARY, playerA, "Silvercoat Lion"); // {1}{W} 2/2
        addCard(Zone.BATTLEFIELD, playerA, "Tasha Yar, Out of Time");
        addCard(Zone.BATTLEFIELD, playerA, "Plains", 2);
        addCard(Zone.HAND, playerB, "Shock"); // {this} deals 2 damage to any target
        addCard(Zone.BATTLEFIELD, playerB, "Mountain", 1);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerB, "Shock", "Tasha Yar, Out of Time");
        checkPlayableAbility("last turn", 3, PhaseStep.POSTCOMBAT_MAIN, playerA, "Cast Silvercoat Lion", true);
        checkPlayableAbility("too late", 5, PhaseStep.PRECOMBAT_MAIN, playerA, "Cast Silvercoat Lion", false);

        setStrictChooseMode(true);
        setStopAt(5, PhaseStep.BEGIN_COMBAT);
        execute();

        assertExileCount(playerA, "Silvercoat Lion", 1);
    }

    @Test
    public void test_GraveyardAbility() {
        addCard(Zone.GRAVEYARD, playerA, "Tasha Yar, Out of Time");
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 3);

        checkPlayableAbility("sorcery timing", 1, PhaseStep.UPKEEP, playerA, "{2}{R}, Exile", false);
        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{2}{R}, Exile");
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);
        checkPermanentCount("token", 1, PhaseStep.PRECOMBAT_MAIN, playerA, "Tasha Yar, Out of Time", 1);

        // haste
        attack(1, playerA, "Tasha Yar, Out of Time", playerB);

        setStrictChooseMode(true);
        setStopAt(2, PhaseStep.UPKEEP);
        execute();

        assertLife(playerB, 20 - 2);
        assertPermanentCount(playerA, "Tasha Yar, Out of Time", 0);
        assertExileCount(playerA, "Tasha Yar, Out of Time", 1);
        assertExileCount(playerA, 2); // and one more card from the token's dies trigger
    }
}
