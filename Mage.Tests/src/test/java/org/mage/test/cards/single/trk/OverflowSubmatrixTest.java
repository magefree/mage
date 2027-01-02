package org.mage.test.cards.single.trk;

import mage.constants.PhaseStep;
import mage.constants.Zone;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestPlayerBase;

/**
 * Overflow Submatrix {2}{B}
 * <p>
 * Once during each of your turns, you may cast an artifact creature spell from your graveyard. If you cast a spell this way, that artifact creature enters with a finality counter on it. (If a creature with a finality counter on it would die, exile it instead.)
 */
public class OverflowSubmatrixTest extends CardTestPlayerBase {

    @Test
    public void test_OncePerTurn_FinalityCounter() {
        addCard(Zone.BATTLEFIELD, playerA, "Overflow Submatrix");
        addCard(Zone.GRAVEYARD, playerA, "Memnite"); // 1/1
        addCard(Zone.GRAVEYARD, playerA, "Ornithopter"); // 0/2 flying
        addCard(Zone.GRAVEYARD, playerA, "Grizzly Bears"); // 2/2
        addCard(Zone.BATTLEFIELD, playerB, "Mountain");
        addCard(Zone.HAND, playerB, "Shock"); // {R} {this} deals 2 damage to any target

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Memnite");
        checkPlayableAbility("not playable", 1, PhaseStep.POSTCOMBAT_MAIN, playerA, "Cast Ornithopter", false);
        castSpell(1, PhaseStep.POSTCOMBAT_MAIN, playerB, "Shock", "Memnite");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertExileCount(playerA, "Memnite", 1);
        assertGraveyardCount(playerA, "Ornithopter", 1);
    }

    @Test
    public void test_OpponentsTurn_OtherCards() {
        addCard(Zone.BATTLEFIELD, playerA, "Overflow Submatrix");
        addCard(Zone.BATTLEFIELD, playerA, "Forest", 2);
        addCard(Zone.GRAVEYARD, playerA, "Grizzly Bears"); // 2/2
        addCard(Zone.GRAVEYARD, playerA, "Mind Stone"); // {T}: Add {C}. {1}, {T}, Sacrifice this artifact: Draw a card
        addCard(Zone.GRAVEYARD, playerA, "Memnite"); // 1/1

        checkPlayableAbility("not playable", 1, PhaseStep.PRECOMBAT_MAIN, playerA, "Cast Grizzly", false);
        checkPlayableAbility("not playable", 1, PhaseStep.PRECOMBAT_MAIN, playerA, "Cast Mind Stone", false);
        checkPlayableAbility("playable", 1, PhaseStep.PRECOMBAT_MAIN, playerA, "Cast Memnite", true);

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.POSTCOMBAT_MAIN);
        execute();
    }
}
