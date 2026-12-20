package org.mage.test.cards.single.trk;

import mage.constants.PhaseStep;
import mage.constants.Zone;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestPlayerBase;

/**
 * @author JayDi85
 */
public class TellMeWhatYouSeeTest extends CardTestPlayerBase {

    @Test
    public void test_Enters_OpponentLetsYouDraw_DrawsCard() {
        // When this enchantment enters, target opponent may have you draw a card.
        // If they don't, they lose 4 life and you surveil 1.
        addCard(Zone.HAND, playerA, "Tell Me What You See"); // {1}{B}
        addCard(Zone.BATTLEFIELD, playerA, "Swamp", 2);
        addCard(Zone.LIBRARY, playerA, "Grizzly Bears"); // top card drawn
        skipInitShuffling();

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Tell Me What You See");
        addTarget(playerA, playerB);
        setChoice(playerB, true); // let controller draw a card

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertPermanentCount(playerA, "Tell Me What You See", 1);
        assertHandCount(playerA, 1);
        assertHandCount(playerA, "Grizzly Bears", 1);
        assertGraveyardCount(playerA, "Grizzly Bears", 0);
        assertLife(playerB, 20);
    }

    @Test
    public void test_Enters_OpponentDeclines_LosesFourAndControllerSurveilsOne() {
        // When this enchantment enters, target opponent may have you draw a card.
        // If they don't, they lose 4 life and you surveil 1.
        addCard(Zone.HAND, playerA, "Tell Me What You See"); // {1}{B}
        addCard(Zone.BATTLEFIELD, playerA, "Swamp", 2);
        addCard(Zone.LIBRARY, playerA, "Grizzly Bears"); // top card surveiled into graveyard
        skipInitShuffling();

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Tell Me What You See");
        addTarget(playerA, playerB);
        setChoice(playerB, false); // decline draw -> lose 4 life and controller surveils 1
        addTarget(playerA, "Grizzly Bears"); // surveil 1 -> graveyard

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertPermanentCount(playerA, "Tell Me What You See", 1);
        assertLife(playerB, 20 - 4);
        assertGraveyardCount(playerA, "Grizzly Bears", 1);
        assertHandCount(playerA, 0);
    }

    @Test
    public void test_Dilemma_AcceptsReturn_ReturnsToOwnersHand() {
        // Whenever you face a dilemma, you may return this enchantment to its owner's hand.
        addCard(Zone.BATTLEFIELD, playerA, "Tell Me What You See");
        // Choose one -- Permanents you control gain indestructible until end of turn.
        addCard(Zone.HAND, playerA, "Boros Charm"); // {R}{W}
        addCard(Zone.BATTLEFIELD, playerA, "Plateau", 2);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Boros Charm");
        setModeChoice(playerA, "2"); // indestructible
        setChoice(playerA, true); // return to owner's hand

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertPermanentCount(playerA, "Tell Me What You See", 0);
        assertHandCount(playerA, "Tell Me What You See", 1);
    }

    @Test
    public void test_Dilemma_DeclinesReturn_StaysOnBattlefield() {
        // Whenever you face a dilemma, you may return this enchantment to its owner's hand.
        addCard(Zone.BATTLEFIELD, playerA, "Tell Me What You See");
        // Choose one -- Permanents you control gain indestructible until end of turn.
        addCard(Zone.HAND, playerA, "Boros Charm"); // {R}{W}
        addCard(Zone.BATTLEFIELD, playerA, "Plateau", 2);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Boros Charm");
        setModeChoice(playerA, "2"); // indestructible
        setChoice(playerA, false); // decline return

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertPermanentCount(playerA, "Tell Me What You See", 1);
        assertHandCount(playerA, "Tell Me What You See", 0);
    }

    @Test
    public void test_Dilemma_DestroyedInResponse_DoesNotReturnFromGraveyard() {
        // Whenever you face a dilemma, you may return this enchantment to its owner's hand.
        addCard(Zone.BATTLEFIELD, playerA, "Tell Me What You See");
        // Choose one -- Permanents you control gain indestructible until end of turn.
        addCard(Zone.HAND, playerA, "Boros Charm"); // {R}{W}
        addCard(Zone.BATTLEFIELD, playerA, "Plateau", 2);
        // Destroy target artifact or enchantment.
        addCard(Zone.HAND, playerB, "Disenchant"); // {1}{W}
        addCard(Zone.BATTLEFIELD, playerB, "Plains", 2);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Boros Charm");
        setModeChoice(playerA, "2"); // indestructible
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerB, "Disenchant", "Tell Me What You See");
        setChoice(playerA, true); // trigger resolves after enchantment is already in graveyard

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertGraveyardCount(playerA, "Tell Me What You See", 1);
        assertHandCount(playerA, "Tell Me What You See", 0);
    }

    @Test
    public void test_Dilemma_StolenEnchantment_ReturnsToOwnersHand() {
        // Whenever you face a dilemma, you may return this enchantment to its owner's hand.
        addCard(Zone.BATTLEFIELD, playerA, "Tell Me What You See");
        // Enchant enchantment. You control enchanted enchantment.
        addCard(Zone.HAND, playerB, "Steal Enchantment"); // {U}{U}
        addCard(Zone.BATTLEFIELD, playerB, "Island", 2);
        // Choose one -- Permanents you control gain indestructible until end of turn.
        addCard(Zone.HAND, playerB, "Boros Charm"); // {R}{W}
        addCard(Zone.BATTLEFIELD, playerB, "Plateau", 2);

        castSpell(2, PhaseStep.PRECOMBAT_MAIN, playerB, "Steal Enchantment", "Tell Me What You See");
        waitStackResolved(2, PhaseStep.PRECOMBAT_MAIN);
        castSpell(2, PhaseStep.PRECOMBAT_MAIN, playerB, "Boros Charm");
        setModeChoice(playerB, "2"); // indestructible
        setChoice(playerB, true); // return to owner's hand (playerA, not controller playerB)

        setStrictChooseMode(true);
        setStopAt(2, PhaseStep.END_TURN);
        execute();

        assertPermanentCount(playerB, "Tell Me What You See", 0);
        assertHandCount(playerA, "Tell Me What You See", 1);
        assertHandCount(playerB, "Tell Me What You See", 0);
    }

    @Test
    public void test_OpponentDilemma_DoesNotTrigger() {
        // Whenever you face a dilemma, you may return this enchantment to its owner's hand.
        addCard(Zone.BATTLEFIELD, playerA, "Tell Me What You See");
        // Choose one -- Permanents you control gain indestructible until end of turn.
        addCard(Zone.HAND, playerB, "Boros Charm"); // {R}{W}
        addCard(Zone.BATTLEFIELD, playerB, "Plateau", 2);

        castSpell(2, PhaseStep.PRECOMBAT_MAIN, playerB, "Boros Charm");
        setModeChoice(playerB, "2"); // indestructible

        setStrictChooseMode(true);
        setStopAt(2, PhaseStep.END_TURN);
        execute();

        assertPermanentCount(playerA, "Tell Me What You See", 1);
        assertHandCount(playerA, "Tell Me What You See", 0);
    }
}
