package org.mage.test.cards.single.trc;

import mage.constants.PhaseStep;
import mage.constants.Zone;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestCommander4Players;

/**
 * Cmdr. Troi, Outgoing Empath {2}{U}{R}
 * <p>
 * Vigilance
 * {T}: Target opponent whose turn it is may cast a spell from their hand without paying its mana cost. If they do, you copy that spell. You may choose new targets for the copy. If they don't, you draw a card.
 */
public class CmdrTroiOutgoingEmpathMultiplayerTest extends CardTestCommander4Players {

    @Test
    public void test_OpponentCasts_Copy() {
        addCard(Zone.BATTLEFIELD, playerA, "Cmdr. Troi, Outgoing Empath");
        addCard(Zone.HAND, playerD, "Divination"); // {2}{U} Draw two cards

        checkPlayableAbility("playable", 1, PhaseStep.POSTCOMBAT_MAIN,
                playerA, "{T}:", false);
        activateAbility(2, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Target opponent");
        setChoice(playerD, true);
        setChoice(playerD, "Divination");

        addTarget(playerA, playerD);

        setStrictChooseMode(true);
        setStopAt(2, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        assertHandCount(playerA, 3);
        assertHandCount(playerD, 3);
    }

    @Test
    public void test_OpponentDeclines_Draw() {
        addCard(Zone.BATTLEFIELD, playerA, "Cmdr. Troi, Outgoing Empath");
        addCard(Zone.HAND, playerD, "Divination"); // {2}{U} Draw two cards

        activateAbility(2, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Target opponent");
        setChoice(playerD, false);

        addTarget(playerA, playerD);

        setStrictChooseMode(true);
        setStopAt(2, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        assertHandCount(playerD, "Divination", 1);
        assertHandCount(playerA, 2);
    }
}
