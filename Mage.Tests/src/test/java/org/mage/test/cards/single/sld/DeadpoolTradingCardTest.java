package org.mage.test.cards.single.sld;

import mage.constants.EmptyNames;
import mage.constants.PhaseStep;
import mage.constants.Zone;
import mage.game.permanent.Permanent;
import mage.players.Player;
import org.junit.Assert;
import org.junit.Test;
import org.mage.test.player.TestPlayer;
import org.mage.test.serverside.base.CardTestPlayerBase;

import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;

/**
 * Deadpool, Trading Card {2}{B}{R} 5/3
 * <p>
 * As Deadpool enters, you may exchange his text box and another creature's.
 * At the beginning of your upkeep, you lose 3 life.
 * {3}, Sacrifice this creature: Each other player draws a card.
 */
public class DeadpoolTradingCardTest extends CardTestPlayerBase {

    private static final String DEADPOOL = "Deadpool, Trading Card";
    private static final String SORCERER = "Prodigal Sorcerer"; // 1/1, {T}: {this} deals 1 damage to any target
    private static final String SHAPESHIFTER = "Volrath's Shapeshifter"; // 0/1, has the full text of the top creature card of your graveyard

    private static final String UPKEEP = "At the beginning of your upkeep, you lose 3 life.";
    private static final String SACRIFICE = "{3}, Sacrifice this creature: Each other player draws a card.";
    private static final String PING = "{T}: {this} deals 1 damage";

    private void addDeadpool(TestPlayer player) {
        addCard(Zone.HAND, player, DEADPOOL);
        addCard(Zone.BATTLEFIELD, player, "Swamp", 2);
        addCard(Zone.BATTLEFIELD, player, "Mountain", 2);
    }

    private void castAndExchange(int turn, TestPlayer player, String otherCreature) {
        castSpell(turn, PhaseStep.PRECOMBAT_MAIN, player, DEADPOOL);
        setChoice(player, true); // exchange
        setChoice(player, otherCreature);
        waitStackResolved(turn, PhaseStep.PRECOMBAT_MAIN);
    }

    private void assertRule(Player controller, String name, String rule, boolean has) {
        List<Permanent> permanents = currentGame.getBattlefield().getAllActivePermanents(controller.getId()).stream()
                .filter(permanent -> permanent.getName().equals(name))
                .collect(Collectors.toList());
        Assert.assertEquals("must find one " + name, 1, permanents.size());
        assertRule(permanents.get(0), rule, has);
    }

    private void assertRule(Permanent permanent, String rule, boolean has) {
        // not getRules: it hides the abilities of a face-down permanent
        List<String> rules = permanent.getAbilities(currentGame).stream()
                .map(ability -> ability.getRule().toLowerCase(Locale.ENGLISH))
                .collect(Collectors.toList());
        Assert.assertEquals(permanent.getName() + " must " + (has ? "" : "not ") + "have: " + rule + ", but found " + rules,
                has, rules.stream().anyMatch(r -> r.contains(rule.toLowerCase(Locale.ENGLISH))));
    }

    @Test
    public void test_Exchange_StaticAndEntersTrigger() {
        addDeadpool(playerA);
        addCard(Zone.BATTLEFIELD, playerB, "Mulldrifter"); // 2/2 flying, when enters, draw two cards; evoke

        castAndExchange(1, playerA, "Mulldrifter");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertHandCount(playerA, 2); // Deadpool enters with the trigger
        assertRule(playerA, DEADPOOL, "Flying", true);
        assertRule(playerA, DEADPOOL, UPKEEP, false);
        assertRule(playerA, DEADPOOL, SACRIFICE, false);
        assertRule(playerB, "Mulldrifter", "Flying", false);
        assertRule(playerB, "Mulldrifter", UPKEEP, true);
        assertRule(playerB, "Mulldrifter", SACRIFICE, true);
        // power and toughness aren't text
        assertPowerToughness(playerA, DEADPOOL, 5, 3);
        assertPowerToughness(playerB, "Mulldrifter", 2, 2);
    }

    @Test
    public void test_Exchange_Activated() {
        addDeadpool(playerA);
        addCard(Zone.BATTLEFIELD, playerB, SORCERER);

        castAndExchange(1, playerA, SORCERER);

        activateAbility(3, PhaseStep.PRECOMBAT_MAIN, playerA, PING, playerB);

        setStrictChooseMode(true);
        setStopAt(3, PhaseStep.END_TURN);
        execute();

        assertRule(playerB, SORCERER, "{T}:", false);
        assertLife(playerA, 20); // no upkeep trigger on Deadpool
        assertLife(playerB, 20 - 3 - 1); // upkeep trigger of Sorcerer + damage from Deadpool
    }

    @Test
    public void test_Exchange_EntersWithCounters() {
        addDeadpool(playerA);
        addCard(Zone.BATTLEFIELD, playerB, "Spike Feeder"); // 0/0, enters with two +1/+1 counters

        castAndExchange(1, playerA, "Spike Feeder");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertPowerToughness(playerA, DEADPOOL, 5 + 2, 3 + 2);
        assertRule(playerB, "Spike Feeder", UPKEEP, true);
    }

    @Test
    public void test_Exchange_GrantedAndLostAbilitiesAreNotText() {
        addDeadpool(playerA);
        addCard(Zone.HAND, playerB, "Flight"); // {U} aura, enchanted creature has flying
        addCard(Zone.HAND, playerB, "Turn to Frog"); // {1}{U} until end of turn, target creature loses all abilities, 1/1
        addCard(Zone.BATTLEFIELD, playerB, "Island", 3);
        addCard(Zone.BATTLEFIELD, playerB, SORCERER);

        castSpell(2, PhaseStep.PRECOMBAT_MAIN, playerB, "Flight", SORCERER);
        castSpell(3, PhaseStep.UPKEEP, playerB, "Turn to Frog", SORCERER);

        castAndExchange(3, playerA, SORCERER);
        runCode("after exchange", 3, PhaseStep.PRECOMBAT_MAIN, playerA, (info, player, game) -> {
            assertRule(playerA, DEADPOOL, "{T}:", true);
            assertRule(playerA, DEADPOOL, "Flying", false);
            assertRule(playerB, SORCERER, UPKEEP, false);
        });

        setStrictChooseMode(true);
        setStopAt(4, PhaseStep.PRECOMBAT_MAIN);
        execute();

        assertRule(playerB, SORCERER, "Flying", true);
        assertLife(playerB, 20 - 3);
    }

    @Test
    public void test_Decline() {
        addDeadpool(playerA);
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 3);
        addCard(Zone.BATTLEFIELD, playerB, SORCERER);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, DEADPOOL);
        setChoice(playerA, false); // no exchange

        activateAbility(3, PhaseStep.PRECOMBAT_MAIN, playerA, "{3}, Sacrifice");

        setStrictChooseMode(true);
        setStopAt(3, PhaseStep.END_TURN);
        execute();

        assertLife(playerA, 20 - 3);
        assertGraveyardCount(playerA, DEADPOOL, 1);
        assertHandCount(playerA, 1); // draw step only
        assertHandCount(playerB, 1 + 1); // draw step + Deadpool
        assertRule(playerB, SORCERER, "{T}:", true);
    }

    @Test
    public void test_NoOtherCreature() {
        addDeadpool(playerA);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, DEADPOOL); // no choice

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertRule(playerA, DEADPOOL, UPKEEP, true);
    }

    @Test
    public void test_OtherCreatureLeaves() {
        addDeadpool(playerA);
        addCard(Zone.HAND, playerA, "Lightning Bolt");
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 3);
        addCard(Zone.BATTLEFIELD, playerB, SORCERER);

        castAndExchange(1, playerA, SORCERER);
        castSpell(1, PhaseStep.POSTCOMBAT_MAIN, playerA, "Lightning Bolt", SORCERER);

        // Deadpool keeps the exchanged text
        activateAbility(3, PhaseStep.PRECOMBAT_MAIN, playerA, PING, playerB);

        setStrictChooseMode(true);
        setStopAt(3, PhaseStep.END_TURN);
        execute();

        assertGraveyardCount(playerB, SORCERER, 1);
        assertLife(playerA, 20);
        assertLife(playerB, 20 - 1);
    }

    @Test
    public void test_DeadpoolLeaves() {
        addDeadpool(playerA);
        addCard(Zone.HAND, playerA, "Lightning Bolt");
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 3);
        addCard(Zone.BATTLEFIELD, playerB, SORCERER);

        castAndExchange(1, playerA, SORCERER);
        castSpell(1, PhaseStep.POSTCOMBAT_MAIN, playerA, "Lightning Bolt", DEADPOOL);

        setStrictChooseMode(true);
        setStopAt(2, PhaseStep.END_TURN);
        execute();

        assertGraveyardCount(playerA, DEADPOOL, 1);
        assertRule(playerB, SORCERER, "{T}:", false);
        assertLife(playerB, 20 - 3); // Sorcerer keeps the exchanged text
    }

    @Test
    public void test_Copies_PrintedText() {
        addDeadpool(playerA);
        addCard(Zone.HAND, playerA, "Clone"); // {3}{U}
        addCard(Zone.HAND, playerA, "Spark Double"); // {3}{U} copy, except it isn't legendary and has +1/+1 counter
        addCard(Zone.BATTLEFIELD, playerA, "Island", 8);
        addCard(Zone.BATTLEFIELD, playerB, SORCERER);
        addCard(Zone.BATTLEFIELD, playerB, "Gladecover Scout"); // 1/1 hexproof

        castAndExchange(1, playerA, SORCERER);

        // a copy of the Sorcerer has the printed text of the Sorcerer
        castSpell(1, PhaseStep.POSTCOMBAT_MAIN, playerA, "Clone");
        setChoice(playerA, true); // copy
        setChoice(playerA, SORCERER);
        waitStackResolved(1, PhaseStep.POSTCOMBAT_MAIN);

        // a copy of Deadpool has the printed text of Deadpool, so it can make its own exchange
        castSpell(3, PhaseStep.PRECOMBAT_MAIN, playerA, "Spark Double");
        setChoice(playerA, true); // copy
        setChoice(playerA, DEADPOOL);
        setChoice(playerA, DEADPOOL + "*you may exchange"); // replacement effects order
        setChoice(playerA, true); // exchange
        setChoice(playerA, "Gladecover Scout"); // chosen, not targeted

        setStrictChooseMode(true);
        setStopAt(3, PhaseStep.END_TURN);
        execute();

        assertRule(playerA, SORCERER, "{T}:", true);
        assertRule(playerA, SORCERER, UPKEEP, false);
        assertPermanentCount(playerA, DEADPOOL, 2);
        Permanent sparkDouble = currentGame.getBattlefield().getAllActivePermanents(playerA.getId()).stream()
                .filter(permanent -> permanent.getName().equals(DEADPOOL) && !permanent.isLegendary(currentGame))
                .findFirst()
                .orElse(null);
        Assert.assertNotNull(sparkDouble);
        assertRule(sparkDouble, "Hexproof", true);
        assertRule(sparkDouble, UPKEEP, false);
        assertRule(playerB, "Gladecover Scout", "Hexproof", false);
        assertRule(playerB, "Gladecover Scout", UPKEEP, true);
    }

    @Test
    public void test_EnterAsCopy_AfterExchange() {
        // Deadpool gets the text of Quicksilver Gargantuan while entering, so he can enter as a copy too (CR 616.2).
        // The copy effect is applied in layer 1 and the exchanged text in layer 3, so he keeps Gargantuan's text
        addDeadpool(playerA);
        addCard(Zone.BATTLEFIELD, playerB, "Quicksilver Gargantuan"); // 7/7, may enter as a copy of any creature, except it's 7/7
        setChoice(playerB, false); // no copy on init
        addCard(Zone.BATTLEFIELD, playerB, "Force of Nature"); // 5/5 trample, upkeep: 8 damage unless you pay {G}{G}{G}{G}

        castAndExchange(1, playerA, "Quicksilver Gargantuan");
        setChoice(playerA, true); // copy
        setChoice(playerA, "Force of Nature");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertPermanentCount(playerA, DEADPOOL, 0);
        assertPowerToughness(playerA, "Force of Nature", 7, 7);
        assertRule(playerA, "Force of Nature", "as a copy of any creature", true);
        assertRule(playerA, "Force of Nature", "Trample", false);
        assertRule(playerB, "Quicksilver Gargantuan", UPKEEP, true);
        assertRule(playerB, "Force of Nature", "Trample", true);
    }

    @Test
    public void test_ChainOfExchanges() {
        addDeadpool(playerA);
        addDeadpool(playerB);
        addCard(Zone.BATTLEFIELD, playerB, SORCERER);

        castAndExchange(1, playerA, SORCERER);

        // Sorcerer has the text of the first Deadpool now, so the second one gets one more "as enters" ability
        castAndExchange(2, playerB, SORCERER);
        setChoice(playerB, false); // no exchange

        setStrictChooseMode(true);
        setStopAt(2, PhaseStep.END_TURN);
        execute();

        assertRule(playerA, DEADPOOL, "{T}:", true);
        assertRule(playerA, DEADPOOL, UPKEEP, false);
        assertRule(playerB, DEADPOOL, "{T}:", false);
        assertRule(playerB, DEADPOOL, UPKEEP, true);
        assertRule(playerB, SORCERER, "{T}:", false);
        assertRule(playerB, SORCERER, UPKEEP, true);
    }

    @Test
    public void test_TwoDeadpools() {
        addDeadpool(playerA);
        addDeadpool(playerB);
        addCard(Zone.BATTLEFIELD, playerB, SORCERER);

        castAndExchange(1, playerA, SORCERER);
        castAndExchange(2, playerB, DEADPOOL); // current text of the first Deadpool is from Sorcerer

        activateAbility(4, PhaseStep.PRECOMBAT_MAIN, playerB, PING, playerA);

        setStrictChooseMode(true);
        setStopAt(4, PhaseStep.END_TURN);
        execute();

        assertRule(playerA, DEADPOOL, "{T}:", false);
        assertRule(playerB, DEADPOOL, UPKEEP, false);
        assertLife(playerA, 20 - 3 - 1); // upkeep trigger of his Deadpool + damage
        assertLife(playerB, 20 - 3 - 3); // upkeep triggers of Sorcerer
    }

    @Test
    public void test_FaceDown_NoText() {
        addDeadpool(playerA);
        addCard(Zone.HAND, playerA, "Clone"); // {3}{U}
        addCard(Zone.HAND, playerA, "Ixidron"); // {3}{U}{U} as it enters, turn all other nontoken creatures face down
        addCard(Zone.BATTLEFIELD, playerA, "Island", 5);
        addCard(Zone.HAND, playerB, "Lightning Bolt");
        addCard(Zone.BATTLEFIELD, playerB, "Mountain");
        addCard(Zone.BATTLEFIELD, playerB, SORCERER);

        // prepare face-down copy of Sorcerer
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Clone");
        setChoice(playerA, true); // copy
        setChoice(playerA, SORCERER);
        castSpell(2, PhaseStep.PRECOMBAT_MAIN, playerB, "Lightning Bolt", SORCERER + "[no copy]");
        castSpell(3, PhaseStep.PRECOMBAT_MAIN, playerA, "Ixidron");

        castAndExchange(5, playerA, EmptyNames.FACE_DOWN_CREATURE.getTestCommand());

        setStrictChooseMode(true);
        setStopAt(5, PhaseStep.END_TURN);
        execute();

        assertRule(playerA, DEADPOOL, "{T}:", false);
        assertRule(playerA, DEADPOOL, UPKEEP, false);
        assertRule(playerA, DEADPOOL, SACRIFICE, false);
        assertRule(getPermanent(EmptyNames.FACE_DOWN_CREATURE.getTestCommand(), playerA), "you lose 3 life", true);
        assertRule(getPermanent(EmptyNames.FACE_DOWN_CREATURE.getTestCommand(), playerA), "deals 1 damage", false);
    }

    @Test
    public void test_FaceDown_DisguiseWard() {
        addDeadpool(playerA);
        addCard(Zone.HAND, playerA, "Dog Walker"); // Disguise {R/W}{R/W}
        addCard(Zone.BATTLEFIELD, playerA, "Plains", 3);
        addCard(Zone.HAND, playerB, "Lightning Bolt");
        addCard(Zone.BATTLEFIELD, playerB, "Mountain");

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Dog Walker using Disguise");
        castAndExchange(3, playerA, EmptyNames.FACE_DOWN_CREATURE.getTestCommand());

        // Deadpool has ward {2}
        castSpell(3, PhaseStep.POSTCOMBAT_MAIN, playerB, "Lightning Bolt", DEADPOOL);
        setChoice(playerB, false); // do not pay

        setStrictChooseMode(true);
        setStopAt(3, PhaseStep.END_TURN);
        execute();

        assertPermanentCount(playerA, DEADPOOL, 1);
        assertGraveyardCount(playerB, "Lightning Bolt", 1);
        assertRule(playerA, DEADPOOL, "Ward {2}", true);
        assertRule(getPermanent(EmptyNames.FACE_DOWN_CREATURE.getTestCommand(), playerA), "Ward {2}", false);
        assertRule(getPermanent(EmptyNames.FACE_DOWN_CREATURE.getTestCommand(), playerA), "you lose 3 life", true);
    }

    @Test
    public void test_DressDown_BeforeDeadpool() {
        addDeadpool(playerA);
        addCard(Zone.BATTLEFIELD, playerB, "Dress Down"); // creatures lose all abilities, end step: sacrifice
        addCard(Zone.BATTLEFIELD, playerB, SORCERER);

        // Deadpool would have no abilities on the battlefield, so no exchange (CR 614.12)
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, DEADPOOL);

        setStrictChooseMode(true);
        setStopAt(2, PhaseStep.PRECOMBAT_MAIN);
        execute();

        assertPermanentCount(playerB, "Dress Down", 0);
        assertRule(playerA, DEADPOOL, UPKEEP, true);
        assertRule(playerB, SORCERER, "{T}:", true);
    }

    @Test
    public void test_DressDown_AfterExchange() {
        addDeadpool(playerA);
        addCard(Zone.HAND, playerB, "Dress Down"); // {1}{U}
        addCard(Zone.BATTLEFIELD, playerB, "Island", 2);
        addCard(Zone.BATTLEFIELD, playerB, SORCERER);

        castAndExchange(1, playerA, SORCERER);

        castSpell(2, PhaseStep.PRECOMBAT_MAIN, playerB, "Dress Down");
        runCode("no abilities", 2, PhaseStep.POSTCOMBAT_MAIN, playerB, (info, player, game) -> {
            assertRule(playerA, DEADPOOL, "{T}:", false);
            assertRule(playerB, SORCERER, UPKEEP, false);
        });

        // exchanged text is back
        activateAbility(3, PhaseStep.PRECOMBAT_MAIN, playerA, PING, playerB);

        setStrictChooseMode(true);
        setStopAt(3, PhaseStep.END_TURN);
        execute();

        assertPermanentCount(playerB, "Dress Down", 0);
        assertRule(playerB, SORCERER, UPKEEP, true);
        assertLife(playerB, 20 - 3 - 1);
    }

    @Test
    public void test_VolrathsShapeshifter_CurrentText() {
        addDeadpool(playerA);
        addCard(Zone.GRAVEYARD, playerA, "Grizzly Bears");
        addCard(Zone.BATTLEFIELD, playerB, SHAPESHIFTER);
        addCard(Zone.GRAVEYARD, playerB, "Mulldrifter"); // 2/2 flying, when enters, draw two cards; evoke

        castAndExchange(1, playerA, "Mulldrifter"); // Shapeshifter

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        // the text-changing ability isn't a part of the current text
        assertHandCount(playerA, 2);
        assertPowerToughness(playerA, DEADPOOL, 5, 3);
        assertRule(playerA, DEADPOOL, "Flying", true);
        assertRule(playerA, DEADPOOL, "Discard a card", true);
        assertRule(playerA, DEADPOOL, "full text", false);
        assertPowerToughness(playerB, SHAPESHIFTER, 0, 1);
        assertRule(playerB, SHAPESHIFTER, UPKEEP, true);
    }

    @Test
    public void test_VolrathsShapeshifter_TextChangingAbility() {
        addDeadpool(playerA);
        addCard(Zone.GRAVEYARD, playerA, "Grizzly Bears");
        addDeadpool(playerB);
        addCard(Zone.BATTLEFIELD, playerB, SHAPESHIFTER);

        // Deadpool gets the text-changing ability
        castAndExchange(1, playerA, SHAPESHIFTER);
        runCode("after first exchange", 1, PhaseStep.PRECOMBAT_MAIN, playerA, (info, player, game) -> {
            assertPermanentCount(playerA, DEADPOOL, 0);
            assertPowerToughness(playerA, "Grizzly Bears", 2, 2);
            assertRule(playerB, SHAPESHIFTER, UPKEEP, true);
        });

        // and loses it
        castAndExchange(2, playerB, "Grizzly Bears");

        setStrictChooseMode(true);
        setStopAt(2, PhaseStep.END_TURN);
        execute();

        assertPowerToughness(playerA, DEADPOOL, 5, 3);
        assertRule(playerA, DEADPOOL, UPKEEP, true);
        assertPowerToughness(playerB, DEADPOOL, 5, 3);
        assertRule(playerB, DEADPOOL, "Discard a card", true);
        assertRule(playerB, DEADPOOL, "full text", false);
    }

    @Test
    public void test_Rollback_KeepsEarlierExchange() {
        addDeadpool(playerA);
        addCard(Zone.BATTLEFIELD, playerB, SORCERER);

        castAndExchange(1, playerA, SORCERER);

        rollbackTurns(3, PhaseStep.PRECOMBAT_MAIN, playerA, 0);
        rollbackAfterActionsStart();
        activateAbility(3, PhaseStep.PRECOMBAT_MAIN, playerA, PING, playerB);
        rollbackAfterActionsEnd();

        setStrictChooseMode(true);
        setStopAt(3, PhaseStep.END_TURN);
        execute();

        assertRule(playerB, SORCERER, UPKEEP, true);
        assertLife(playerA, 20);
        assertLife(playerB, 20 - 3 - 1);
    }

    @Test
    public void test_Rollback_RemovesExchange() {
        addDeadpool(playerA);
        addCard(Zone.BATTLEFIELD, playerB, SORCERER);

        castAndExchange(1, playerA, SORCERER);

        rollbackTurns(1, PhaseStep.POSTCOMBAT_MAIN, playerA, 0);

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertHandCount(playerA, DEADPOOL, 1);
        assertRule(playerB, SORCERER, "{T}:", true);
        assertRule(playerB, SORCERER, UPKEEP, false);
    }
}
