package org.mage.test.cards.single.trc;

import mage.constants.CardType;
import mage.constants.PhaseStep;
import mage.constants.SubType;
import mage.constants.Zone;
import mage.counters.CounterType;
import mage.game.permanent.Permanent;
import org.junit.Assert;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestPlayerBase;

/**
 * Ezri Dax, Newly Joined {1}{W}
 * <p>
 * Flash
 * You may have Ezri Dax enter as a copy of any creature card in your graveyard that was put there from the battlefield this turn, except her name is Ezri Dax, Newly Joined and she's a legendary Trill in addition to her other types.
 */
public class EzriDaxNewlyJoinedTest extends CardTestPlayerBase {

    private void ezri(String cardName, String dead) {
        addCard(Zone.BATTLEFIELD, playerA, cardName);

        addCard(Zone.BATTLEFIELD, playerA, "Plains", 2);

        addCard(Zone.BATTLEFIELD, playerB, "Swamp", 2);

        addCard(Zone.HAND, playerA, "Ezri Dax, Newly Joined");

        addCard(Zone.HAND, playerB, "Doom Blade");

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerB, "Doom Blade", cardName);

        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Ezri Dax, Newly Joined");

        setChoice(playerA, true);

        setChoice(playerA, cardName);
    }

    @Test
    public void test_Copy() {
        addCard(Zone.BATTLEFIELD, playerA, "Hill Giant"); // 3/3
        addCard(Zone.BATTLEFIELD, playerA, "Plains", 2);
        addCard(Zone.BATTLEFIELD, playerB, "Swamp", 2);
        addCard(Zone.HAND, playerA, "Ezri Dax, Newly Joined");
        addCard(Zone.HAND, playerB, "Doom Blade"); // {1}{B} Destroy target nonblack creature

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerB, "Doom Blade", "Hill Giant");
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Ezri Dax, Newly Joined");
        setChoice(playerA, true);
        setChoice(playerA, "Hill Giant");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        assertPowerToughness(playerA, "Ezri Dax, Newly Joined", 3, 3);
        assertSubtype("Ezri Dax, Newly Joined", SubType.TRILL);
    }

    @Test
    public void test_CardFromPreviousTurn() {
        addCard(Zone.HAND, playerA, "Ezri Dax, Newly Joined");
        addCard(Zone.GRAVEYARD, playerA, "Hill Giant"); // 3/3
        addCard(Zone.BATTLEFIELD, playerA, "Plains", 2);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Ezri Dax, Newly Joined");
        setChoice(playerA, true);

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        assertPowerToughness(playerA, "Ezri Dax, Newly Joined", 2, 2);
        assertGraveyardCount(playerA, "Hill Giant", 1);
    }

    @Test
    public void test_DiscardedCard() {
        addCard(Zone.BATTLEFIELD, playerA, "Plains", 2);
        addCard(Zone.BATTLEFIELD, playerA, "Merfolk Looter"); // 1/1, {T}: Draw a card, then discard a card

        addCard(Zone.HAND, playerA, "Ezri Dax, Newly Joined");
        addCard(Zone.HAND, playerA, "Hill Giant"); // {3}{R} 3/3

        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Draw a card");
        setChoice(playerA, "Hill Giant");

        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Ezri Dax, Newly Joined");
        setChoice(playerA, true);

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        assertPowerToughness(playerA, "Ezri Dax, Newly Joined", 2, 2);
    }

    @Test
    public void test_CopiedEntersTrigger() {
        ezri("Elvish Visionary", "");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        assertPowerToughness(playerA, "Ezri Dax, Newly Joined", 1, 1);
        assertHandCount(playerA, 1);
        assertSubtype("Ezri Dax, Newly Joined", SubType.ELF);
        assertType("Ezri Dax, Newly Joined", CardType.CREATURE, true);

        Permanent p = getPermanent("Ezri Dax, Newly Joined", playerA);
        Assert.assertTrue(p.isLegendary(currentGame));
        Assert.assertFalse(p.hasSubtype(SubType.ADVISOR, currentGame));
    }

    @Test
    public void test_CopiedEntersWithCounters() {
        ezri("Servant of the Scale", "");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        assertPermanentCount(playerA, "Ezri Dax, Newly Joined", 1);
        assertCounterCount("Ezri Dax, Newly Joined", CounterType.P1P1, 1);
    }

    @Test
    public void test_AdventureCard() {
        addCard(Zone.BATTLEFIELD, playerA, "Bonecrusher Giant");

        addCard(Zone.BATTLEFIELD, playerA, "Plains", 2);

        addCard(Zone.BATTLEFIELD, playerB, "Swamp", 2);

        addCard(Zone.HAND, playerA, "Ezri Dax, Newly Joined");

        addCard(Zone.HAND, playerB, "Doom Blade"); // {1}{B} Destroy target nonblack creature

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerB, "Doom Blade", "Bonecrusher Giant");

        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Ezri Dax, Newly Joined");

        setChoice(playerA, true);
        setChoice(playerA, "Bonecrusher Giant");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        assertPowerToughness(playerA, "Ezri Dax, Newly Joined", 4, 3);
    }

    @Test
    public void test_TransformingCard() {
        ezri("Kessig Prowler", "");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        assertPowerToughness(playerA, "Ezri Dax, Newly Joined", 2, 1);
    }

    @Test
    public void test_ModalDoubleFacedCard() {
        ezri("Halvar, God of Battle", "");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        assertPowerToughness(playerA, "Ezri Dax, Newly Joined", 4, 4);
    }
}
