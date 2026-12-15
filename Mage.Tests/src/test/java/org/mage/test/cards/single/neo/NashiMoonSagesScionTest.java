package org.mage.test.cards.single.neo;

import mage.constants.PhaseStep;
import mage.constants.Zone;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestPlayerBase;

public class NashiMoonSagesScionTest extends CardTestPlayerBase {

    /**
     * Playing a land from among the exiled cards uses up "one of those cards",
     * so the other exiled card can no longer be cast.
     */
    @Test
    public void testPlayingExiledLandUsesUpThePlay() {
        // Whenever Nashi, Moon Sage's Scion deals combat damage to a player, exile the top card of each
        // player's library. Until end of turn, you may play one of those cards. If you cast a spell
        // this way, pay life equal to its mana value rather than paying its mana cost.
        addCard(Zone.BATTLEFIELD, playerA, "Nashi, Moon Sage's Scion");
        skipInitShuffling();
        addCard(Zone.LIBRARY, playerA, "Forest");
        addCard(Zone.LIBRARY, playerB, "Lightning Bolt");

        attack(1, playerA, "Nashi, Moon Sage's Scion");

        checkPlayableAbility("before the land", 1, PhaseStep.POSTCOMBAT_MAIN, playerA, "Cast Lightning Bolt", true);
        playLand(1, PhaseStep.POSTCOMBAT_MAIN, playerA, "Forest");
        checkPlayableAbility("after the land", 1, PhaseStep.POSTCOMBAT_MAIN, playerA, "Cast Lightning Bolt", false);

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertPermanentCount(playerA, "Forest", 1);
        assertExileCount(playerB, "Lightning Bolt", 1);
    }
}
