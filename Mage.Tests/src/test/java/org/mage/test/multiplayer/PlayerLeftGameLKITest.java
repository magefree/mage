package org.mage.test.multiplayer;

import mage.abilities.keyword.DeathtouchAbility;
import mage.abilities.keyword.FlyingAbility;
import mage.abilities.keyword.MenaceAbility;
import mage.constants.PhaseStep;
import mage.constants.Zone;
import mage.counters.CounterType;
import mage.game.Game;
import org.junit.Assert;
import org.junit.Test;
import org.mage.test.player.TestPlayer;
import org.mage.test.serverside.base.CardTestCommander4Players;

/**
 * 604.7.
 * Unlike spells and other kinds of abilities, static abilities can’t use an object’s last known information for
 * purposes of determining how their effects are applied.
 * <p>
 * 608.2b
 * If the spell or ability specifies targets, it checks whether the targets are still legal. A target that’s no longer
 * in the zone it was in when it was targeted is illegal. Other changes to the game state may cause a target to no
 * longer be legal; for example, its characteristics may have changed or an effect may have changed the text of the
 * spell. If the source of an ability has left the zone it was in, its last known information is used during this
 * process. If all its targets, for every instance of the word “target,” are now illegal, the spell or ability doesn’t
 * resolve. It’s removed from the stack and, if it’s a spell, put into its owner’s graveyard. Otherwise, the spell or
 * ability will resolve normally. Illegal targets, if any, won’t be affected by parts of a resolving spell’s effect for
 * which they’re illegal. Other parts of the effect for which those targets are not illegal may still affect them. If
 * the spell or ability creates any continuous effects that affect game rules (see rule 613.11), those effects don’t
 * apply to illegal targets. If part of the effect requires information about an illegal target, it fails to determine
 * any such information. Any part of the effect that requires that information won’t happen.
 * <p>
 * 800.4a
 * When a player leaves the game, all objects (see rule 109) owned by that player leave the game and any effects which
 * give that player control of any objects or players end. Then, if that player controlled any objects on the stack not
 * represented by cards, those objects cease to exist. Then, if there are any objects still controlled by that player,
 * those objects are exiled. This is not a state-based action. It happens as soon as the player leaves the game. If the
 * player who left the game had priority at the time they left, priority passes to the next player in turn order who’s
 * still in the game.
 * <p>
 * 800.4i
 * If an effect requires information about a specific player, the effect uses the current information about that player
 * if they are still in the game; otherwise, the effect uses the last known information about that player before they
 * left the game. If an effect requires information from the game about actions players have taken, the effect can
 * find actions that were taken by a player who has left the game. If an effect requires information from the game
 * about actions players have taken during their “last turn,” it can find the actions that were taken by a player who
 * has left the game only until that player’s next turn after leaving the game would have begun.
 *
 * @author JayDi85
 */
public class PlayerLeftGameLKITest extends CardTestCommander4Players {

    @Test
    public void test_CombatDamageTriggerLKI_HoardHauler() {
        // Crew 3
        // Whenever Hoard Hauler deals combat damage to a player, create a Treasure token for each artifact they control.
        addCard(Zone.BATTLEFIELD, playerA, "Hoard Hauler"); // 5/5 Vehicle
        addCard(Zone.BATTLEFIELD, playerA, "Centaur Courser"); // 3/3 for Crew 3
        //
        addCard(Zone.BATTLEFIELD, playerB, "Sol Ring", 2);
        setLife(playerB, 5);

        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Crew 3");
        setChoice(playerA, "Centaur Courser");
        attack(1, playerA, "Hoard Hauler", playerB);

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        Assert.assertTrue("playerB should have lost the game", playerB.hasLost());
        assertPermanentCount(playerA, "Treasure Token", 2);
    }

    @Test
    public void test_CombatDamageTriggerLKI_EmissaryOfHope() {
        // Whenever Emissary of Hope deals combat damage to a player, you gain 1 life for each artifact that player controls.
        addCard(Zone.BATTLEFIELD, playerA, "Emissary of Hope"); // 2/1
        //
        addCard(Zone.BATTLEFIELD, playerB, "Sol Ring", 2);
        setLife(playerB, 2);

        attack(1, playerA, "Emissary of Hope", playerB);

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        Assert.assertTrue("playerB should have lost the game", playerB.hasLost());
        assertLife(playerA, 20 + 2);
    }

    @Test
    public void test_CombatDamageTriggerLKI_BattleAngelsOfTyr() {
        // Myriad
        // Whenever Battle Angels of Tyr deals combat damage to a player, draw a card if that player has more cards in
        // hand than each other player. Then you create a Treasure token if that player controls more lands than each
        // other player. Then you gain 3 life if that player has more life than each other player.
        addCard(Zone.BATTLEFIELD, playerA, "Battle Angels of Tyr"); // 4/4
        addCard(Zone.BATTLEFIELD, playerA, "Plains", 1);
        //
        addCard(Zone.HAND, playerB, "Island", 3);
        addCard(Zone.BATTLEFIELD, playerB, "Island", 4);
        setLife(playerB, 4);
        //
        addCard(Zone.BATTLEFIELD, playerC, "Forest", 2);
        //
        addCard(Zone.BATTLEFIELD, playerD, "Mountain", 2);

        attack(1, playerA, "Battle Angels of Tyr", playerB);
        setChoice(playerA, false); // decline myriad token for playerD
        setChoice(playerA, false); // decline myriad token for playerC

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        Assert.assertTrue("playerB should have lost the game", playerB.hasLost());
        // playerB had more cards in hand (3 vs 1/0/0) and more lands (4 vs 1/2/2), but 0 life (not more life)
        assertHandCount(playerA, 1 + 1); // turn 1 draw step + Battle Angels of Tyr draw
        assertPermanentCount(playerA, "Treasure Token", 1);
        assertLife(playerA, 20);
    }

    @Test
    public void test_CombatDamageTriggerLKIAndIgnoresOtherLeftPlayer_BattleAngelsOfTyr() {
        // Myriad
        // Whenever Battle Angels of Tyr deals combat damage to a player, draw a card if that player has more cards in
        // hand than each other player. Then you create a Treasure token if that player controls more lands than each
        // other player. Then you gain 3 life if that player has more life than each other player.
        addCard(Zone.BATTLEFIELD, playerA, "Battle Angels of Tyr"); // 4/4
        addCard(Zone.BATTLEFIELD, playerA, "Plains", 1);
        //
        addCard(Zone.HAND, playerB, "Island", 3);
        addCard(Zone.BATTLEFIELD, playerB, "Island", 4);
        setLife(playerB, 4);
        //
        // playerC starts with more cards, lands, and life, then leaves before combat
        addCard(Zone.HAND, playerC, "Forest", 5);
        addCard(Zone.BATTLEFIELD, playerC, "Forest", 6);
        setLife(playerC, 30);
        //
        addCard(Zone.BATTLEFIELD, playerD, "Mountain", 2);

        concede(1, PhaseStep.PRECOMBAT_MAIN, playerC);
        attack(1, playerA, "Battle Angels of Tyr", playerB);
        setChoice(playerA, false); // decline myriad token for playerD

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        Assert.assertTrue("playerB should have lost the game", playerB.hasLost());
        Assert.assertTrue("playerC should have lost the game", playerC.hasLost());
        // playerC is no longer in the game and must not block playerB from beating each other player
        assertHandCount(playerA, 1 + 1); // turn 1 draw step + Battle Angels of Tyr draw
        assertPermanentCount(playerA, "Treasure Token", 1);
        assertLife(playerA, 20);
    }

    @Test
    public void test_AttackTriggerLKI_KillmongerRuthlessUsurper() {
        // Whenever Killmonger attacks, he gets +1/+0 until end of turn for each artifact defending player controls.
        addCard(Zone.BATTLEFIELD, playerA, "Killmonger, Ruthless Usurper"); // 3/3
        //
        addCard(Zone.BATTLEFIELD, playerB, "Sol Ring", 2);

        attack(1, playerA, "Killmonger, Ruthless Usurper", playerB);
        concede(1, PhaseStep.DECLARE_ATTACKERS, playerB);

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        Assert.assertTrue("playerB should have lost the game", playerB.hasLost());
        assertPowerToughness(playerA, "Killmonger, Ruthless Usurper", 3 + 2, 3);
    }

    @Test
    public void test_AttackTriggerLKI_CoastlineMarauders() {
        // Whenever Coastline Marauders attacks, it gets +1/+0 until end of turn for each land defending player controls.
        addCard(Zone.BATTLEFIELD, playerA, "Coastline Marauders"); // 0/3
        //
        addCard(Zone.BATTLEFIELD, playerB, "Island", 3);

        attack(1, playerA, "Coastline Marauders", playerB);
        concede(1, PhaseStep.DECLARE_ATTACKERS, playerB);

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        Assert.assertTrue("playerB should have lost the game", playerB.hasLost());
        assertPowerToughness(playerA, "Coastline Marauders", 3, 3);
    }

    @Test
    public void test_AttackTriggerLKI_TerraRavager() {
        // Whenever Terra Ravager attacks, it gets +X/+0 until end of turn, where X is the number of lands defending
        // player controls.
        addCard(Zone.BATTLEFIELD, playerA, "Terra Ravager"); // 0/4
        //
        addCard(Zone.BATTLEFIELD, playerB, "Forest", 3);

        attack(1, playerA, "Terra Ravager", playerB);
        concede(1, PhaseStep.DECLARE_ATTACKERS, playerB);

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        Assert.assertTrue("playerB should have lost the game", playerB.hasLost());
        assertPowerToughness(playerA, "Terra Ravager", 3, 4);
    }

    @Test
    public void test_AttackTriggerLKI_JurinLeadingTheCharge() {
        // Whenever Jurin, Leading the Charge attacks, each creature you control attacking a player gets +1/+0 until
        // end of turn for each creature that player controls.
        addCard(Zone.BATTLEFIELD, playerA, "Jurin, Leading the Charge"); // 4/6
        //
        addCard(Zone.BATTLEFIELD, playerB, "Grizzly Bears", 3);

        attack(1, playerA, "Jurin, Leading the Charge", playerB);
        concede(1, PhaseStep.DECLARE_ATTACKERS, playerB);

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        Assert.assertTrue("playerB should have lost the game", playerB.hasLost());
        assertPowerToughness(playerA, "Jurin, Leading the Charge", 4 + 3, 6);
    }

    @Test
    public void test_AttackTriggerInterveningIfLKI_AerialSurveyor() {
        // Crew 2
        // Whenever Aerial Surveyor attacks, if defending player controls more lands than you, search your library for
        // a basic Plains card, put it onto the battlefield tapped, then shuffle.
        addCard(Zone.BATTLEFIELD, playerA, "Aerial Surveyor"); // 3/4 Vehicle
        addCard(Zone.BATTLEFIELD, playerA, "Grizzly Bears"); // 2/2 for Crew 2
        addCard(Zone.BATTLEFIELD, playerA, "Plains", 1);
        addCard(Zone.LIBRARY, playerA, "Plains", 2);
        //
        addCard(Zone.BATTLEFIELD, playerB, "Forest", 3);

        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Crew 2");
        setChoice(playerA, "Grizzly Bears");
        attack(1, playerA, "Aerial Surveyor", playerB);
        concede(1, PhaseStep.DECLARE_ATTACKERS, playerB);
        addTarget(playerA, "Plains");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        Assert.assertTrue("playerB should have lost the game", playerB.hasLost());
        assertPermanentCount(playerA, "Plains", 1 + 1);
    }

    @Test
    public void test_AttackTriggerInterveningIfLKI_FearOfTheDark() {
        // Whenever Fear of the Dark attacks, if defending player controls no Glimmer creatures, it gains menace and
        // deathtouch until end of turn.
        addCard(Zone.BATTLEFIELD, playerA, "Fear of the Dark"); // 5/5
        //
        // Flash; Enchantment Creature - Cat Glimmer
        addCard(Zone.HAND, playerB, "Enduring Curiosity"); // {2}{U}{U}
        addCard(Zone.BATTLEFIELD, playerB, "Island", 4);

        attack(1, playerA, "Fear of the Dark", playerB);
        // Trigger goes on the stack while playerB controls no Glimmers; playerB flashes one in, then concedes
        castSpell(1, PhaseStep.DECLARE_ATTACKERS, playerB, "Enduring Curiosity");
        waitStackResolved(1, PhaseStep.DECLARE_ATTACKERS, playerB, true);
        concede(1, PhaseStep.DECLARE_ATTACKERS, playerB);

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        Assert.assertTrue("playerB should have lost the game", playerB.hasLost());
        // Intervening-if was false at resolution via LKI (playerB controlled a Glimmer), so no menace or deathtouch
        assertAbility(playerA, "Fear of the Dark", new MenaceAbility(false), false);
        assertAbility(playerA, "Fear of the Dark", DeathtouchAbility.getInstance(), false);
    }

    @Test
    public void test_AttackTriggerLKI_MrFoxglove() {
        // Whenever Mr. Foxglove attacks, draw cards equal to the number of cards in defending player's hand minus the
        // number of cards in your hand. If you didn't draw cards this way, you may put a creature card from your hand
        // onto the battlefield.
        addCard(Zone.BATTLEFIELD, playerA, "Mr. Foxglove"); // 3/5
        //
        addCard(Zone.HAND, playerB, "Forest", 4);

        attack(1, playerA, "Mr. Foxglove", playerB);
        concede(1, PhaseStep.DECLARE_ATTACKERS, playerB);

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        Assert.assertTrue("playerB should have lost the game", playerB.hasLost());
        // playerA has 1 card from turn 1 draw step; playerB had 4 cards -> draw 4 - 1 = 3 cards
        assertHandCount(playerA, 1 + 3);
    }

    @Test
    public void test_AttackTriggerInterveningIfLKI_SpectralBears() {
        // Whenever Spectral Bears attacks, if defending player controls no black nontoken permanents, it doesn't untap
        // during your next untap step.
        addCard(Zone.BATTLEFIELD, playerA, "Spectral Bears"); // 3/3
        //
        // Flash
        addCard(Zone.HAND, playerB, "Dictate of Erebos"); // {3}{B}{B} black enchantment with flash
        addCard(Zone.BATTLEFIELD, playerB, "Swamp", 5);

        attack(1, playerA, "Spectral Bears", playerB);
        // Trigger goes on the stack while playerB controls no black permanents; playerB flashes one in, then concedes
        castSpell(1, PhaseStep.DECLARE_ATTACKERS, playerB, "Dictate of Erebos");
        waitStackResolved(1, PhaseStep.DECLARE_ATTACKERS, playerB, true);
        concede(1, PhaseStep.DECLARE_ATTACKERS, playerB);

        setStrictChooseMode(true);
        setStopAt(4, PhaseStep.PRECOMBAT_MAIN); // turn order after playerB leaves: 1(A), 2(D), 3(C), 4(A)
        execute();

        Assert.assertTrue("playerB should have lost the game", playerB.hasLost());
        // Intervening-if was false at resolution via LKI, so Spectral Bears untaps normally on playerA's next turn
        assertTapped("Spectral Bears", false);
    }

    @Test
    public void test_AttackTriggerInterveningIfLKI_ReaperOfNight() {
        // Whenever Reaper of Night attacks, if defending player has two or fewer cards in hand, it gains flying until
        // end of turn.
        addCard(Zone.BATTLEFIELD, playerA, "Reaper of Night"); // 4/5
        //
        // Target player draws three cards.
        addCard(Zone.HAND, playerB, "Ancestral Recall"); // {U}
        addCard(Zone.HAND, playerB, "Island", 1); // 2 cards total at attack declaration
        addCard(Zone.BATTLEFIELD, playerB, "Island", 1);

        attack(1, playerA, "Reaper of Night", playerB);
        // Trigger goes on the stack with 2 cards in hand; playerB draws to 4 cards, then concedes
        castSpell(1, PhaseStep.DECLARE_ATTACKERS, playerB, "Ancestral Recall", playerB);
        waitStackResolved(1, PhaseStep.DECLARE_ATTACKERS, playerB, true);
        concede(1, PhaseStep.DECLARE_ATTACKERS, playerB);

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        Assert.assertTrue("playerB should have lost the game", playerB.hasLost());
        // Intervening-if was false at resolution via LKI (4 cards > 2), so Reaper of Night does not gain flying
        assertAbility(playerA, "Reaper of Night", FlyingAbility.getInstance(), false);
    }

    @Test
    public void test_EndStepTriggerLKI_KeeperOfTheAccord() {
        // At the beginning of each opponent's end step, if that player controls more creatures than you, create a 1/1
        // white Soldier creature token.
        // At the beginning of each opponent's end step, if that player controls more lands than you, you may search
        // your library for a basic Plains card, put it onto the battlefield tapped, then shuffle.
        addCard(Zone.BATTLEFIELD, playerA, "Keeper of the Accord"); // 3/4
        addCard(Zone.BATTLEFIELD, playerA, "Plains", 1);
        addCard(Zone.LIBRARY, playerA, "Plains", 2);
        //
        addCard(Zone.BATTLEFIELD, playerD, "Grizzly Bears", 2);
        addCard(Zone.BATTLEFIELD, playerD, "Forest", 3);

        // Turn 2 is playerD's turn (A -> D -> C -> B); both triggers go on the stack at end step, then playerD concedes
        setChoice(playerA, "At the beginning of each opponent's end step, if that player controls more creatures");
        concede(2, PhaseStep.END_TURN, playerD);
        setChoice(playerA, true); // may search for basic Plains
        addTarget(playerA, "Plains");

        setStrictChooseMode(true);
        setStopAt(3, PhaseStep.PRECOMBAT_MAIN);
        execute();

        Assert.assertTrue("playerD should have lost the game", playerD.hasLost());
        assertPermanentCount(playerA, "Soldier Token", 1);
        assertPermanentCount(playerA, "Plains", 1 + 1);
    }

    @Test
    public void test_EndStepTriggerLKI_ManaCache() {
        // At the beginning of each player's end step, put a charge counter on Mana Cache for each untapped land that
        // player controls.
        addCard(Zone.BATTLEFIELD, playerA, "Mana Cache");
        //
        addCard(Zone.BATTLEFIELD, playerD, "Forest", 3);

        // Turn 2 is playerD's turn (A -> D -> C -> B); Mana Cache triggers at end step, then playerD concedes
        concede(2, PhaseStep.END_TURN, playerD);

        setStrictChooseMode(true);
        setStopAt(3, PhaseStep.PRECOMBAT_MAIN);
        execute();

        Assert.assertTrue("playerD should have lost the game", playerD.hasLost());
        assertCounterCount(playerA, "Mana Cache", CounterType.CHARGE, 3);
    }

    @Test
    public void test_LandfallInterveningIfLKI_ArchaeomancersMap() {
        // Whenever a land enters the battlefield under an opponent's control, if that player controls more lands than
        // you, you may put a land card from your hand onto the battlefield.
        addCard(Zone.BATTLEFIELD, playerA, "Archaeomancer's Map");
        addCard(Zone.BATTLEFIELD, playerA, "Plains", 1);
        addCard(Zone.HAND, playerA, "Plains", 1);
        //
        addCard(Zone.BATTLEFIELD, playerD, "Forest", 2);
        addCard(Zone.HAND, playerD, "Forest", 1);

        // Turn 2 (playerD): play 3rd Forest, triggering Archaeomancer's Map, then concede in response
        playLand(2, PhaseStep.PRECOMBAT_MAIN, playerD, "Forest");
        concede(2, PhaseStep.PRECOMBAT_MAIN, playerD);
        setChoice(playerA, true); // put a land card from hand onto the battlefield
        setChoice(playerA, "Plains");

        setStrictChooseMode(true);
        setStopAt(2, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        Assert.assertTrue("playerD should have lost the game", playerD.hasLost());
        assertPermanentCount(playerA, "Plains", 1 + 1);
    }

    @Test
    public void test_UpkeepInterveningIfLKI_AsylumVisitor() {
        // At the beginning of each player's upkeep, if that player has no cards in hand, you draw a card and you lose 1 life.
        addCard(Zone.BATTLEFIELD, playerA, "Asylum Visitor");
        addCard(Zone.HAND, playerA, "Plains", 1); // prevent turn 1 upkeep trigger
        //
        // {4}, {T}: Draw a card.
        addCard(Zone.BATTLEFIELD, playerD, "Jayemdae Tome");
        addCard(Zone.BATTLEFIELD, playerD, "Wastes", 4);

        // Turn 2 (playerD's upkeep): 0 cards in hand -> Asylum Visitor triggers; playerD draws a card, then concedes
        activateAbility(2, PhaseStep.UPKEEP, playerD, "{4}, {T}: Draw a card");
        waitStackResolved(2, PhaseStep.UPKEEP, playerD, true);
        concede(2, PhaseStep.UPKEEP, playerD);

        setStrictChooseMode(true);
        setStopAt(2, PhaseStep.PRECOMBAT_MAIN);
        execute();

        Assert.assertTrue("playerD should have lost the game", playerD.hasLost());
        // Intervening-if was false at resolution via LKI (1 card in hand), so playerA neither draws nor loses life
        assertLife(playerA, 20);
        assertHandCount(playerA, 1 + 1); // initial Plains + turn 1 draw step only
    }

    @Test
    public void test_IllegalTargetNoLKI_StingBilbosSword() {
        // When Sting enters, put a hone counter on Sting for each creature target opponent controls. Attach Sting to up
        // to one target creature you control.
        addCard(Zone.HAND, playerA, "Sting, Bilbo's Sword"); // {2}
        addCard(Zone.BATTLEFIELD, playerA, "Wastes", 2);
        addCard(Zone.BATTLEFIELD, playerA, "Silvercoat Lion"); // 2/2
        //
        addCard(Zone.BATTLEFIELD, playerB, "Grizzly Bears", 3);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Sting, Bilbo's Sword");
        addTarget(playerA, playerB);
        addTarget(playerA, "Silvercoat Lion");
        // Wait for Sting to enter and put its ETB trigger on the stack, then playerB concedes
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN, 1);
        concede(1, PhaseStep.PRECOMBAT_MAIN, playerB);

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        Assert.assertTrue("playerB should have lost the game", playerB.hasLost());
        // Target opponent is illegal (608.2b), so Sting still attaches to Silvercoat Lion but gets 0 hone counters
        assertAttachedTo(playerA, "Sting, Bilbo's Sword", "Silvercoat Lion", true);
        assertCounterCount(playerA, "Sting, Bilbo's Sword", CounterType.HONE, 0);
        assertPowerToughness(playerA, "Silvercoat Lion", 2, 2);
    }

    @Test
    public void test_IllegalTargetHexproofNoLKI_StingBilbosSword() {
        // When Sting enters, put a hone counter on Sting for each creature target opponent controls. Attach Sting to up
        // to one target creature you control.
        addCard(Zone.HAND, playerA, "Sting, Bilbo's Sword"); // {2}
        addCard(Zone.BATTLEFIELD, playerA, "Wastes", 2);
        addCard(Zone.BATTLEFIELD, playerA, "Silvercoat Lion"); // 2/2
        //
        addCard(Zone.BATTLEFIELD, playerB, "Grizzly Bears", 3);
        // You and permanents you control gain hexproof until end of turn.
        addCard(Zone.HAND, playerB, "Lazotep Plating"); // {1}{U}
        addCard(Zone.BATTLEFIELD, playerB, "Island", 2);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Sting, Bilbo's Sword");
        addTarget(playerA, playerB);
        addTarget(playerA, "Silvercoat Lion");
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN, 1);
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerB, "Lazotep Plating");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        // Target opponent gained hexproof (608.2b), so Sting still attaches to Silvercoat Lion but gets 0 hone counters
        assertAttachedTo(playerA, "Sting, Bilbo's Sword", "Silvercoat Lion", true);
        assertCounterCount(playerA, "Sting, Bilbo's Sword", CounterType.HONE, 0);
        assertPowerToughness(playerA, "Silvercoat Lion", 2, 2);
    }

    @Test
    public void test_StaticAbilityNoLKI_SewerNemesis() {
        // Sewer Nemesis ruling:
        // If the chosen player leaves the game, Sewer Nemesis's power and toughness each become 0. Unless another
        // effect is raising its toughness above 0, it will be put into its owner's graveyard as a state-based action.
        // (2011-09-22)

        // As Sewer Nemesis enters, choose a player.
        // Sewer Nemesis's power and toughness are each equal to the number of cards in the chosen player's graveyard.
        addCard(Zone.HAND, playerA, "Sewer Nemesis"); // {3}{B}
        addCard(Zone.BATTLEFIELD, playerA, "Swamp", 4);
        //
        addCard(Zone.GRAVEYARD, playerB, "Forest", 3);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Sewer Nemesis");
        setChoice(playerA, "PlayerB");
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);
        checkPT("3/3 before playerB leaves", 1, PhaseStep.PRECOMBAT_MAIN, playerA, "Sewer Nemesis", 3, 3);

        concede(1, PhaseStep.POSTCOMBAT_MAIN, playerB);

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        Assert.assertTrue("playerB should have lost the game", playerB.hasLost());
        assertGraveyardCount(playerA, "Sewer Nemesis", 1);
    }

    @Test
    public void test_StaticAbilityNoLKI_Nyxathid() {
        // Nyxathid ruling:
        // In a multiplayer game, if the chosen player leaves the game, Nyxathid's second ability simply won't do
        // anything anymore.
        // (2009-02-01)

        // As Nyxathid enters, choose an opponent.
        // Nyxathid gets -1/-1 for each card in the chosen player's hand.
        addCard(Zone.HAND, playerA, "Nyxathid"); // {1}{B}{B}, 7/7
        addCard(Zone.BATTLEFIELD, playerA, "Swamp", 3);
        //
        addCard(Zone.HAND, playerB, "Forest", 3);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Nyxathid");
        setChoice(playerA, "PlayerB");
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);
        checkPT("4/4 before playerB leaves", 1, PhaseStep.PRECOMBAT_MAIN, playerA, "Nyxathid", 7 - 3, 7 - 3);

        concede(1, PhaseStep.POSTCOMBAT_MAIN, playerB);

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        Assert.assertTrue("playerB should have lost the game", playerB.hasLost());
        assertPowerToughness(playerA, "Nyxathid", 7, 7);
    }

    @Test
    public void test_GlobalOpponentsQueryNoLKI_DocksideExtortionist() {
        // When Dockside Extortionist enters, create X Treasure tokens, where X is the number of artifacts and
        // enchantments your opponents control.
        addCard(Zone.HAND, playerA, "Dockside Extortionist"); // {1}{R}
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 2);
        //
        addCard(Zone.BATTLEFIELD, playerB, "Sol Ring", 3);
        //
        addCard(Zone.BATTLEFIELD, playerC, "Sol Ring", 1);

        concede(1, PhaseStep.PRECOMBAT_MAIN, playerB);
        castSpell(1, PhaseStep.POSTCOMBAT_MAIN, playerA, "Dockside Extortionist");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        Assert.assertTrue("playerB should have lost the game", playerB.hasLost());
        assertPermanentCount(playerA, "Treasure Token", 1);
    }

    @Test
    public void test_ActionOnDepartedObjectsNoLKI_HellkiteTyrant() {
        // Whenever Hellkite Tyrant deals combat damage to a player, gain control of all artifacts that player controls.
        addCard(Zone.BATTLEFIELD, playerA, "Hellkite Tyrant"); // 6/5
        //
        addCard(Zone.BATTLEFIELD, playerB, "Sol Ring", 2);
        setLife(playerB, 5);

        attack(1, playerA, "Hellkite Tyrant", playerB);

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        Assert.assertTrue("playerB should have lost the game", playerB.hasLost());
        assertPermanentCount(playerA, "Sol Ring", 0);
    }

    @Test
    public void test_AttackTriggerLKI_TheLongReachOfNight() {
        // I, II — Each opponent sacrifices a creature unless they discard a card.
        // III — Exile this Saga, then return it to the battlefield transformed under your control.
        // Animus of Night's Reach (0/4, Menace): Whenever this creature attacks, it gets +X/+0 until end of turn,
        // where X is the number of creature cards in defending player's graveyard.
        addCard(Zone.HAND, playerA, "The Long Reach of Night"); // {3}{B}
        // Proliferate. Draw a card.
        addCard(Zone.HAND, playerA, "Contentious Plan", 2); // {1}{U}
        // Creatures you control have haste.
        addCard(Zone.BATTLEFIELD, playerA, "Fervor");
        addCard(Zone.BATTLEFIELD, playerA, "Swamp", 4);
        addCard(Zone.BATTLEFIELD, playerA, "Island", 4);
        //
        addCard(Zone.GRAVEYARD, playerB, "Grizzly Bears", 3);
        // Helper cards so opponents have something to sacrifice/discard for chapters I and II without changing playerB's graveyard creature count
        addCard(Zone.HAND, playerB, "Forest", 2);
        addCard(Zone.HAND, playerC, "Forest", 2);
        addCard(Zone.HAND, playerD, "Forest", 2);

        activateManaAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Add {B}", 4);
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "The Long Reach of Night");
        // Chapter I resolves: each opponent discards a Forest
        setChoice(playerB, true);
        setChoice(playerB, "Forest");
        setChoice(playerC, true);
        setChoice(playerC, "Forest");
        setChoice(playerD, true);
        setChoice(playerD, "Forest");
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);

        // Proliferate lore counter 1 -> 2 -> Chapter II
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Contentious Plan");
        setChoice(playerA, "The Long Reach of Night");
        setChoice(playerB, true);
        setChoice(playerB, "Forest");
        setChoice(playerC, true);
        setChoice(playerC, "Forest");
        setChoice(playerD, true);
        setChoice(playerD, "Forest");
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);

        // Proliferate lore counter 2 -> 3 -> Chapter III transforms into Animus of Night's Reach
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Contentious Plan");
        setChoice(playerA, "The Long Reach of Night");
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);

        attack(1, playerA, "Animus of Night's Reach", playerB);
        concede(1, PhaseStep.DECLARE_ATTACKERS, playerB);

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        Assert.assertTrue("playerB should have lost the game", playerB.hasLost());
        assertPowerToughness(playerA, "Animus of Night's Reach", 0 + 3, 4);
    }

    @Test
    public void test_CombatSpellLKI_MercadiasDownfall() {
        // Each attacking creature gets +1/+0 until end of turn for each nonbasic land defending player controls.
        addCard(Zone.HAND, playerA, "Mercadia's Downfall"); // {2}{R}
        addCard(Zone.BATTLEFIELD, playerA, "Grizzly Bears"); // 2/2
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 3);
        //
        addCard(Zone.BATTLEFIELD, playerB, "Taiga", 3);
        addCard(Zone.BATTLEFIELD, playerB, "Forest", 2);

        attack(1, playerA, "Grizzly Bears", playerB);
        castSpell(1, PhaseStep.DECLARE_ATTACKERS, playerA, "Mercadia's Downfall");
        concede(1, PhaseStep.DECLARE_ATTACKERS, playerB);

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        Assert.assertTrue("playerB should have lost the game", playerB.hasLost());
        assertPowerToughness(playerA, "Grizzly Bears", 2 + 3, 2);
    }

    @Test
    public void test_UpkeepTriggerLKI_CurseOfSurveillance() {
        // Curse of Surveillance ruling:
        // The controller of Curse of Surveillance chooses the targets for its triggered ability, no matter which
        // player it is attached to. If you control Curse of Surveillance and it's attached to another player, you
        // can (and probably should) choose yourself as a target.
        // (2021-09-24)

        // Enchant player
        // At the beginning of enchanted player's upkeep, any number of target players other than that player each
        // draw cards equal to the number of Curses attached to that player.
        addCard(Zone.HAND, playerA, "Curse of Surveillance"); // {4}{U}
        // Enchant player (second Curse attached to playerD)
        addCard(Zone.HAND, playerA, "Curse of Verbosity"); // {2}{U}
        addCard(Zone.BATTLEFIELD, playerA, "Island", 8);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Curse of Surveillance", playerD);
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Curse of Verbosity", playerD);

        // Turn 2 is playerD's turn: Curse of Surveillance triggers, playerA targets playerA, then playerD concedes
        addTarget(playerA, playerA);
        addTarget(playerA, TestPlayer.TARGET_SKIP);
        concede(2, PhaseStep.UPKEEP, playerD);

        setStrictChooseMode(true);
        setStopAt(2, PhaseStep.PRECOMBAT_MAIN);
        execute();

        Assert.assertTrue("playerD should have lost the game", playerD.hasLost());
        assertHandCount(playerA, 1 + 2); // turn 1 draw step + 2 cards from Curse of Surveillance
    }

    @Test
    public void test_AuraETBTriggerLKI_ObservedStasis() {
        // Flash
        // Enchant creature an opponent controls
        // When this Aura enters, remove enchanted creature from combat. Then draw a card for each tapped creature
        // its controller controls.
        addCard(Zone.HAND, playerA, "Observed Stasis"); // {3}{U}
        addCard(Zone.BATTLEFIELD, playerA, "Island", 4);
        //
        addCard(Zone.BATTLEFIELD, playerD, "Grizzly Bears", 1, true); // 2/2, tapped
        addCard(Zone.BATTLEFIELD, playerD, "Silvercoat Lion", 1, true); // 2/2, tapped

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Observed Stasis", "Grizzly Bears");
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN, playerD, true); // playerD passes until Observed Stasis resolves; ETB trigger is on stack
        concede(1, PhaseStep.PRECOMBAT_MAIN, playerD);

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        Assert.assertTrue("playerD should have lost the game", playerD.hasLost());
        assertHandCount(playerA, 1 + 2); // turn 1 draw step + 2 cards from Observed Stasis
    }

    @Test
    public void test_ReadOnlyLKISnapshot_ForbidsApplyEffects() {
        addCard(Zone.BATTLEFIELD, playerB, "Sol Ring", 1);

        concede(1, PhaseStep.PRECOMBAT_MAIN, playerB);
        runCode("check LKI snapshot is read-only", 1, PhaseStep.POSTCOMBAT_MAIN, playerA, (info, player, game) -> {
            Assert.assertTrue("playerB should have left the game", playerB.hasLeft());
            Game lkiGame = game.getGameOrLKI(playerB.getId());
            Assert.assertNotSame("left player must return an LKI snapshot", game, lkiGame);
            try {
                lkiGame.applyEffects();
                Assert.fail("LKI snapshot must reject applyEffects() in read-only mode");
            } catch (IllegalStateException e) {
                Assert.assertTrue("Expected Wrong code usage message, got: " + e.getMessage(),
                        e.getMessage().contains("Wrong code usage"));
            }

            Game directSnapshot = game.createSimulationForLKI();
            try {
                directSnapshot.applyEffects();
                Assert.fail("createSimulationForLKI() must reject applyEffects() in read-only mode");
            } catch (IllegalStateException e) {
                Assert.assertTrue("Expected Wrong code usage message, got: " + e.getMessage(),
                        e.getMessage().contains("Wrong code usage"));
            }
        });

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();
    }
}
