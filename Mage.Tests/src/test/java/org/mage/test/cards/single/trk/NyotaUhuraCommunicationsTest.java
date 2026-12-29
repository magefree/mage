package org.mage.test.cards.single.trk;

import mage.constants.PhaseStep;
import mage.constants.Zone;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestPlayerBase;

/**
 * Nyota Uhura, Communications {2}{U}
 * <p>
 * Hailing Frequencies — As Nyota Uhura enters, choose a number between 0 and 10.
 * Open a Channel — Whenever an opponent casts a spell with mana value equal to the chosen number, you draw a card.
 */
public class NyotaUhuraCommunicationsTest extends CardTestPlayerBase {

    @Test
    public void test_ChooseZero() {
        addCard(Zone.HAND, playerA, "Nyota Uhura, Communications");
        addCard(Zone.BATTLEFIELD, playerA, "Island", 3);
        addCard(Zone.HAND, playerB, "Memnite"); // {0} 1/1

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Nyota Uhura, Communications");
        setChoiceAmount(playerA, 0);
        castSpell(2, PhaseStep.PRECOMBAT_MAIN, playerB, "Memnite");

        setStrictChooseMode(true);
        setStopAt(2, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        assertHandCount(playerA, 1);
    }

    @Test
    public void test_SpellWithX_OwnSpells() {
        addCard(Zone.HAND, playerA, "Nyota Uhura, Communications");
        addCard(Zone.HAND, playerA, "Hill Giant"); // {3}{R} 3/3
        addCard(Zone.BATTLEFIELD, playerA, "Island", 3);
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 4);
        addCard(Zone.HAND, playerB, "Blaze"); // {X}{R} {this} deals X damage to any target
        addCard(Zone.HAND, playerB, "Memnite"); // {0} 1/1
        addCard(Zone.BATTLEFIELD, playerB, "Mountain", 4);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Nyota Uhura, Communications");
        setChoiceAmount(playerA, 4);
        castSpell(1, PhaseStep.POSTCOMBAT_MAIN, playerA, "Hill Giant");
        castSpell(2, PhaseStep.PRECOMBAT_MAIN, playerB, "Memnite");
        castSpell(2, PhaseStep.POSTCOMBAT_MAIN, playerB, "Blaze", playerA);
        setChoice(playerB, "X=3");

        setStrictChooseMode(true);
        setStopAt(2, PhaseStep.END_TURN);
        execute();

        assertHandCount(playerA, 1);
        assertLife(playerA, 17);
    }
}
