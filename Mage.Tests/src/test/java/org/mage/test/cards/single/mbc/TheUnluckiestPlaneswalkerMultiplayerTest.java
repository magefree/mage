package org.mage.test.cards.single.mbc;

import mage.constants.PhaseStep;
import mage.constants.Zone;
import mage.counters.CounterType;
import org.junit.Assert;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestCommander4Players;

/**
 * The Unluckiest Planeswalker {2}{R}
 * <p>
 * Rulebreaker — A deck with this commander can have Aura cards of any color identity and any basic land cards.
 * +1: Add one mana of any color. When you spend this mana to cast an Aura spell this turn, create a 1/1 red Gremlin creature token.
 * −3: Discard your hand, then draw cards equal to twice the number of Auras you control. For each Aura attached to you, attach it to an opponent of your choice.
 * The Unluckiest Planeswalker can be your commander.
 */
public class TheUnluckiestPlaneswalkerMultiplayerTest extends CardTestCommander4Players {

    private static final String UNLUCKIEST = "The Unluckiest Planeswalker";

    @Test
    public void test_ManaForAura() {
        addCard(Zone.BATTLEFIELD, playerA, UNLUCKIEST);
        addCard(Zone.BATTLEFIELD, playerA, "Grizzly Bears"); // 2/2
        addCard(Zone.HAND, playerA, "Holy Strength"); // {W} Enchant creature Enchanted creature gets +1/+2

        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "+1:");
        setChoice(playerA, "White");
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Holy Strength", "Grizzly Bears");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertPermanentCount(playerA, "Gremlin Token", 1);
        assertPowerToughness(playerA, "Grizzly Bears", 3, 4);
        assertCounterCount(playerA, UNLUCKIEST, CounterType.LOYALTY, 5);
    }

    @Test
    public void test_ManaForOtherSpell_NoToken() {
        addCard(Zone.BATTLEFIELD, playerA, UNLUCKIEST);
        addCard(Zone.BATTLEFIELD, playerA, "Grizzly Bears"); // 2/2
        addCard(Zone.BATTLEFIELD, playerA, "Plains");
        addCard(Zone.HAND, playerA, "Holy Strength"); // {W} Enchant creature Enchanted creature gets +1/+2
        addCard(Zone.HAND, playerA, "Lightning Bolt"); // {R} {this} deals 3 damage to any target

        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "+1:");
        setChoice(playerA, "Red");
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Lightning Bolt", playerB);
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Holy Strength", "Grizzly Bears");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertLife(playerB, 17);
        assertPermanentCount(playerA, "Holy Strength", 1);
        assertPermanentCount(playerA, "Gremlin Token", 0);
    }

    @Test
    public void test_TwoActivations_TwoTokens() {
        addCard(Zone.BATTLEFIELD, playerA, UNLUCKIEST);
        addCard(Zone.BATTLEFIELD, playerA, "Oath of Teferi");
        addCard(Zone.BATTLEFIELD, playerA, "Grizzly Bears"); // 2/2
        addCard(Zone.HAND, playerA, "Holy Strength"); // {W} Enchant creature Enchanted creature gets +1/+2

        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "+1:");
        setChoice(playerA, "White");
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);
        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "+1:");
        setChoice(playerA, "Blue");
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Holy Strength", "Grizzly Bears");

        addCard(Zone.HAND, playerA, "Flight"); // {U} Enchant creature Enchanted creature has flying
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Flight", "Grizzly Bears");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertPermanentCount(playerA, "Flight", 1);
        assertPermanentCount(playerA, "Gremlin Token", 2);
    }

    @Test
    public void test_DiscardDrawAndMoveAuras() {
        addCard(Zone.BATTLEFIELD, playerA, UNLUCKIEST);
        addCard(Zone.BATTLEFIELD, playerA, "Grizzly Bears"); // 2/2
        addCard(Zone.BATTLEFIELD, playerA, "Plains");
        addCard(Zone.HAND, playerA, "Holy Strength"); // {W} Enchant creature Enchanted creature gets +1/+2
        addCard(Zone.HAND, playerA, "Hill Giant", 3); // {3}{R} 3/3

        addCard(Zone.HAND, playerD, "Curse of the Pierced Heart"); // {1}{R}
        addCard(Zone.BATTLEFIELD, playerD, "Mountain", 2);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Holy Strength", "Grizzly Bears");
        castSpell(2, PhaseStep.PRECOMBAT_MAIN, playerD, "Curse of the Pierced Heart", playerA);
        setChoice(playerD, false);
        activateAbility(5, PhaseStep.PRECOMBAT_MAIN, playerA, "-3:");
        setChoice(playerA, "PlayerC");
        runCode("check", 5, PhaseStep.BEGIN_COMBAT, playerA, (info, player, game) -> {
            Assert.assertEquals(info, 0, playerA.getAttachments().size());
            Assert.assertEquals(info, 1, playerC.getAttachments().size());
        });

        setStrictChooseMode(true);
        setStopAt(7, PhaseStep.PRECOMBAT_MAIN);
        execute();

        assertGraveyardCount(playerA, "Hill Giant", 3);
        assertHandCount(playerA, 2);
        assertLife(playerA, 19);
        assertLife(playerC, 19);
        assertPermanentCount(playerD, "Curse of the Pierced Heart", 1);
    }
}
