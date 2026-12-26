package org.mage.test.cards.single.trk;

import mage.constants.PhaseStep;
import mage.constants.Zone;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestPlayerBase;

/**
 * @author JayDi85
 */
public class ElimGarakSimpleTailorTest extends CardTestPlayerBase {

    @Test
    public void test_Dilemma_DrainsOpponentAndGainsLife() {
        // Elim Garak, Simple Tailor ruling:
        // An ability that triggers whenever a player faces a dilemma will resolve before the spell or
        // ability that caused it to trigger. It resolves even if that spell or ability is countered or
        // otherwise leaves the stack without resolving.
        // (2026-10-07)

        // Whenever you face a dilemma, each opponent loses 2 life and you gain 2 life.
        addCard(Zone.BATTLEFIELD, playerA, "Elim Garak, Simple Tailor");
        // Choose one -- Permanents you control gain indestructible until end of turn.
        addCard(Zone.HAND, playerA, "Boros Charm"); // {R}{W}
        addCard(Zone.BATTLEFIELD, playerA, "Plateau", 2);
        // Counter target spell.
        addCard(Zone.HAND, playerB, "Counterspell"); // {U}{U}
        addCard(Zone.BATTLEFIELD, playerB, "Island", 2);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Boros Charm");
        setModeChoice(playerA, "2"); // indestructible
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerB, "Counterspell", "Boros Charm");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertGraveyardCount(playerA, "Boros Charm", 1);
        assertLife(playerA, 20 + 2);
        assertLife(playerB, 20 - 2);
    }

    @Test
    public void test_MultipleModes_DrainsOnce() {
        // Elim Garak, Simple Tailor ruling:
        // If a player chooses more than one mode for a spell or ability, that player still faced only
        // one dilemma.
        // (2026-10-07)

        // Whenever you face a dilemma, each opponent loses 2 life and you gain 2 life.
        addCard(Zone.BATTLEFIELD, playerA, "Elim Garak, Simple Tailor");
        // Choose two -- Tap all creatures your opponents control. / Draw a card.
        addCard(Zone.HAND, playerA, "Cryptic Command"); // {1}{U}{U}{U}
        addCard(Zone.BATTLEFIELD, playerA, "Island", 4);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Cryptic Command");
        setModeChoice(playerA, "3"); // tap opponents' creatures
        setModeChoice(playerA, "4"); // draw a card

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertLife(playerA, 20 + 2);
        assertLife(playerB, 20 - 2);
    }

    @Test
    public void test_OpponentDilemmaAndNonModal_DoNotTrigger() {
        // Whenever you face a dilemma, each opponent loses 2 life and you gain 2 life.
        addCard(Zone.BATTLEFIELD, playerA, "Elim Garak, Simple Tailor");
        // Non-modal spell
        addCard(Zone.HAND, playerA, "Divination"); // {2}{U}
        addCard(Zone.BATTLEFIELD, playerA, "Island", 3);
        // Choose one -- Permanents you control gain indestructible until end of turn.
        addCard(Zone.HAND, playerB, "Boros Charm"); // {R}{W}
        addCard(Zone.BATTLEFIELD, playerB, "Plateau", 2);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Divination");
        castSpell(2, PhaseStep.PRECOMBAT_MAIN, playerB, "Boros Charm");
        setModeChoice(playerB, "2"); // indestructible

        setStrictChooseMode(true);
        setStopAt(2, PhaseStep.END_TURN);
        execute();

        assertLife(playerA, 20);
        assertLife(playerB, 20);
    }
}
