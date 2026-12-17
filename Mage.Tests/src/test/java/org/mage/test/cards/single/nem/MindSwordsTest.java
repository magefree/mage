package org.mage.test.cards.single.nem;

import mage.constants.PhaseStep;
import mage.constants.Zone;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestPlayerBase;

/**
 * @author JayDi85
 */
public class MindSwordsTest extends CardTestPlayerBase {

    @Test
    public void test_EachPlayerExilesTwoCards() {
        // Mind Swords ruling:
        // The active player chooses two cards, then the other player chooses two cards,
        // then all the chosen cards are exiled simultaneously.
        // (2004-10-04)

        // Each player exiles two cards from their hand.
        addCard(Zone.HAND, playerA, "Mind Swords"); // {1}{B}
        addCard(Zone.BATTLEFIELD, playerA, "Swamp", 2);
        //
        addCard(Zone.HAND, playerA, "Plains"); // card to exile
        addCard(Zone.HAND, playerA, "Island"); // card to exile
        addCard(Zone.HAND, playerA, "Forest"); // card kept in hand
        addCard(Zone.HAND, playerB, "Mountain"); // card to exile
        addCard(Zone.HAND, playerB, "Wastes"); // card to exile
        addCard(Zone.HAND, playerB, "Swamp"); // card kept in hand

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Mind Swords");
        addTarget(playerA, "Plains^Island"); // active player chooses two cards to exile
        addTarget(playerB, "Mountain^Wastes"); // opponent chooses two cards to exile

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertGraveyardCount(playerA, "Mind Swords", 1);
        assertHandCount(playerA, "Forest", 1);
        assertHandCount(playerA, 1);
        assertExileCount(playerA, "Plains", 1);
        assertExileCount(playerA, "Island", 1);
        assertExileCount(playerA, 2);

        assertHandCount(playerB, "Swamp", 1);
        assertHandCount(playerB, 1);
        assertExileCount(playerB, "Mountain", 1);
        assertExileCount(playerB, "Wastes", 1);
        assertExileCount(playerB, 2);
    }

    @Test
    public void test_SacrificeCreatureWithSwamp_CastFree() {
        // If you control a Swamp, you may sacrifice a creature rather than pay this spell's mana cost.
        // Each player exiles two cards from their hand.
        addCard(Zone.HAND, playerA, "Mind Swords"); // {1}{B}
        addCard(Zone.HAND, playerA, "Swamp"); // Swamp to enable alternative cost
        //
        addCard(Zone.BATTLEFIELD, playerA, "Grizzly Bears"); // bear 2/2 to sacrifice
        addCard(Zone.HAND, playerA, "Plains"); // card to exile
        addCard(Zone.HAND, playerA, "Island"); // card to exile
        addCard(Zone.HAND, playerA, "Forest"); // card kept in hand
        addCard(Zone.HAND, playerB, "Mountain"); // card to exile
        addCard(Zone.HAND, playerB, "Wastes"); // card to exile
        addCard(Zone.HAND, playerB, "Swamp"); // card kept in hand

        // Without a Swamp (and no mana), Mind Swords cannot be cast
        checkPlayableAbility("cannot cast without Swamp or mana", 1, PhaseStep.PRECOMBAT_MAIN, playerA, "Cast Mind Swords", false);

        playLand(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Swamp");
        checkPlayableAbility("can cast with Swamp and creature", 1, PhaseStep.PRECOMBAT_MAIN, playerA, "Cast Mind Swords", true);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Mind Swords");
        setChoice(playerA, "Cast with alternative cost: Sacrifice a creature"); // choose alternative cost
        setChoice(playerA, "Grizzly Bears"); // sacrifice creature cost
        addTarget(playerA, "Plains^Island"); // active player chooses two cards to exile
        addTarget(playerB, "Mountain^Wastes"); // opponent chooses two cards to exile

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertGraveyardCount(playerA, "Mind Swords", 1);
        assertGraveyardCount(playerA, "Grizzly Bears", 1);
        assertTappedCount("Swamp", false, 1);
        assertHandCount(playerA, "Forest", 1);
        assertExileCount(playerA, "Plains", 1);
        assertExileCount(playerA, "Island", 1);
        assertHandCount(playerB, "Swamp", 1);
        assertExileCount(playerB, "Mountain", 1);
        assertExileCount(playerB, "Wastes", 1);
    }

    @Test
    public void test_FewerThanTwoCardsInHand() {
        // Each player exiles two cards from their hand.
        addCard(Zone.HAND, playerA, "Mind Swords"); // {1}{B}
        addCard(Zone.BATTLEFIELD, playerA, "Swamp", 2);
        //
        addCard(Zone.HAND, playerA, "Plains"); // only remaining card in hand (no choice needed)

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Mind Swords");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertGraveyardCount(playerA, "Mind Swords", 1);
        assertHandCount(playerA, 0);
        assertExileCount(playerA, "Plains", 1);
        assertHandCount(playerB, 0);
        assertExileCount(playerB, 0);
    }

    @Test
    public void test_OpponentsTurn_EachPlayerExilesTwoCards() {
        // Mind Swords ruling:
        // The active player chooses two cards, then the other player chooses two cards,
        // then all the chosen cards are exiled simultaneously.
        // (2004-10-04)

        // Each player exiles two cards from their hand.
        addCard(Zone.HAND, playerA, "Mind Swords"); // {1}{B}
        addCard(Zone.BATTLEFIELD, playerA, "Swamp", 2);
        //
        // You may cast spells as though they had flash.
        addCard(Zone.BATTLEFIELD, playerA, "Vedalken Orrery");
        addCard(Zone.HAND, playerA, "Plains"); // card to exile
        addCard(Zone.HAND, playerA, "Island"); // card to exile
        addCard(Zone.HAND, playerA, "Forest"); // card kept in hand
        addCard(Zone.HAND, playerB, "Mountain"); // card to exile
        addCard(Zone.HAND, playerB, "Wastes"); // card to exile
        addCard(Zone.HAND, playerB, "Swamp"); // card kept in hand

        // Turn 2 is playerB's turn (playerB is active player)
        castSpell(2, PhaseStep.PRECOMBAT_MAIN, playerA, "Mind Swords");
        addTarget(playerB, "Mountain^Wastes"); // active player chooses two cards to exile
        addTarget(playerA, "Plains^Island"); // non-active player chooses two cards to exile

        setStrictChooseMode(true);
        setStopAt(2, PhaseStep.BEGIN_COMBAT);
        execute();

        assertGraveyardCount(playerA, "Mind Swords", 1);
        assertHandCount(playerA, "Forest", 1);
        assertExileCount(playerA, "Plains", 1);
        assertExileCount(playerA, "Island", 1);

        assertHandCount(playerB, "Swamp", 1);
        assertExileCount(playerB, "Mountain", 1);
        assertExileCount(playerB, "Wastes", 1);
    }
}
