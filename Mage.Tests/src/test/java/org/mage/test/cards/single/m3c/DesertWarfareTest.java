package org.mage.test.cards.single.m3c;

import mage.abilities.keyword.HasteAbility;
import mage.constants.PhaseStep;
import mage.constants.Zone;
import org.junit.Test;
import org.mage.test.player.TestPlayer;
import org.mage.test.serverside.base.CardTestPlayerBase;

/**
 * @author brahle, JayDi85
 */
public class DesertWarfareTest extends CardTestPlayerBase {

    @Test
    public void test_SacrificeDesertAndNonDesert_ReturnsOnlyDesertAtNextEndStep() {
        // Whenever you sacrifice a Desert and whenever a Desert card is put into your graveyard from your hand or library,
        // put that card onto the battlefield under your control at the beginning of your next end step.
        addCard(Zone.BATTLEFIELD, playerA, "Desert Warfare");
        // Sacrifice a land: You gain 2 life.
        addCard(Zone.BATTLEFIELD, playerA, "Zuran Orb");
        // When this land is put into a graveyard from the battlefield, create a 2/2 black Zombie creature token.
        addCard(Zone.BATTLEFIELD, playerA, "Dunes of the Dead"); // Land - Desert
        addCard(Zone.BATTLEFIELD, playerA, "Forest");

        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Sacrifice a land");
        setChoice(playerA, "Dunes of the Dead");
        setChoice(playerA, "Whenever you sacrifice"); // order Desert Warfare + Dunes of the Dead triggers

        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Sacrifice a land");
        setChoice(playerA, "Forest");

        // Still in graveyard during postcombat main before the end step
        checkPermanentCount("Desert not returned yet", 1, PhaseStep.POSTCOMBAT_MAIN, playerA, "Dunes of the Dead", 0);
        checkGraveyardCount("Desert in graveyard", 1, PhaseStep.POSTCOMBAT_MAIN, playerA, "Dunes of the Dead", 1);
        checkGraveyardCount("Non-Desert in graveyard", 1, PhaseStep.POSTCOMBAT_MAIN, playerA, "Forest", 1);

        setStrictChooseMode(true);
        setStopAt(2, PhaseStep.UPKEEP);
        execute();

        assertPermanentCount(playerA, "Dunes of the Dead", 1);
        assertGraveyardCount(playerA, "Dunes of the Dead", 0);
        assertPermanentCount(playerA, "Forest", 0);
        assertGraveyardCount(playerA, "Forest", 1);
    }

    @Test
    public void test_SacrificeDesertOnOpponentTurn_ReturnsAtYourNextEndStep() {
        // Whenever you sacrifice a Desert and whenever a Desert card is put into your graveyard from your hand or library,
        // put that card onto the battlefield under your control at the beginning of your next end step.
        addCard(Zone.BATTLEFIELD, playerA, "Desert Warfare");
        // Sacrifice a land: You gain 2 life.
        addCard(Zone.BATTLEFIELD, playerA, "Zuran Orb");
        addCard(Zone.BATTLEFIELD, playerA, "Desert of the Indomitable"); // Land - Desert

        // Sacrifice Desert during opponent's turn (turn 2)
        activateAbility(2, PhaseStep.PRECOMBAT_MAIN, playerA, "Sacrifice a land");
        setChoice(playerA, "Desert of the Indomitable");

        // Should NOT return at opponent's end step (still in graveyard during turn 3 precombat main)
        checkPermanentCount("Still not returned on turn 3 main", 3, PhaseStep.PRECOMBAT_MAIN, playerA, "Desert of the Indomitable", 0);
        checkGraveyardCount("Still in graveyard on turn 3 main", 3, PhaseStep.PRECOMBAT_MAIN, playerA, "Desert of the Indomitable", 1);

        // Returns at the beginning of playerA's next end step (end of turn 3)
        setStrictChooseMode(true);
        setStopAt(4, PhaseStep.UPKEEP);
        execute();

        assertPermanentCount(playerA, "Desert of the Indomitable", 1);
        assertGraveyardCount(playerA, "Desert of the Indomitable", 0);
    }

    @Test
    public void test_DestroyedDesert_DoesNotReturn() {
        // Whenever you sacrifice a Desert and whenever a Desert card is put into your graveyard from your hand or library,
        // put that card onto the battlefield under your control at the beginning of your next end step.
        addCard(Zone.BATTLEFIELD, playerA, "Desert Warfare");
        addCard(Zone.BATTLEFIELD, playerA, "Desert of the Indomitable"); // Land - Desert
        // Destroy target land.
        addCard(Zone.HAND, playerB, "Sinkhole"); // {B}{B}
        addCard(Zone.BATTLEFIELD, playerB, "Swamp", 2);

        // Sinkhole destroys target land (not sacrificed, not from hand/library)
        castSpell(2, PhaseStep.PRECOMBAT_MAIN, playerB, "Sinkhole", "Desert of the Indomitable");

        setStrictChooseMode(true);
        setStopAt(4, PhaseStep.UPKEEP);
        execute();

        assertPermanentCount(playerA, "Desert of the Indomitable", 0);
        assertGraveyardCount(playerA, "Desert of the Indomitable", 1);
    }

    @Test
    public void test_DiscardAndCycleDesert_ReturnsOnlyDesertsAtNextEndStep() {
        // Whenever you sacrifice a Desert and whenever a Desert card is put into your graveyard from your hand or library,
        // put that card onto the battlefield under your control at the beginning of your next end step.
        addCard(Zone.BATTLEFIELD, playerA, "Desert Warfare");
        // Discard a card: This creature gains flying until end of turn.
        addCard(Zone.BATTLEFIELD, playerA, "Putrid Imp");
        addCard(Zone.HAND, playerA, "Desert of the Indomitable"); // Land - Desert
        // Cycling {1}{R} ({1}{R}, Discard this card: Draw a card.)
        addCard(Zone.HAND, playerA, "Desert of the Fervent"); // Land - Desert
        addCard(Zone.HAND, playerA, "Forest");
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 2);

        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Discard a card");
        setChoice(playerA, "Desert of the Indomitable");
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);

        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Discard a card");
        setChoice(playerA, "Forest");
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);

        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Cycling {1}{R}");
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);

        checkPermanentCount("Discarded Desert not returned yet", 1, PhaseStep.POSTCOMBAT_MAIN, playerA, "Desert of the Indomitable", 0);
        checkPermanentCount("Cycled Desert not returned yet", 1, PhaseStep.POSTCOMBAT_MAIN, playerA, "Desert of the Fervent", 0);
        checkGraveyardCount("Discarded Desert in graveyard", 1, PhaseStep.POSTCOMBAT_MAIN, playerA, "Desert of the Indomitable", 1);
        checkGraveyardCount("Cycled Desert in graveyard", 1, PhaseStep.POSTCOMBAT_MAIN, playerA, "Desert of the Fervent", 1);

        // Two delayed triggers at end step
        setChoice(playerA, "At the beginning of your next end step");

        setStrictChooseMode(true);
        setStopAt(2, PhaseStep.UPKEEP);
        execute();

        assertPermanentCount(playerA, "Desert of the Indomitable", 1);
        assertPermanentCount(playerA, "Desert of the Fervent", 1);
        assertGraveyardCount(playerA, "Desert of the Indomitable", 0);
        assertGraveyardCount(playerA, "Desert of the Fervent", 0);
        assertPermanentCount(playerA, "Forest", 0);
        assertGraveyardCount(playerA, "Forest", 1);
    }

    @Test
    public void test_MillMultipleDesertsAndNonDeserts_ReturnsAllDesertsAtNextEndStep() {
        skipInitShuffling();
        // Whenever you sacrifice a Desert and whenever a Desert card is put into your graveyard from your hand or library,
        // put that card onto the battlefield under your control at the beginning of your next end step.
        addCard(Zone.BATTLEFIELD, playerA, "Desert Warfare");
        // Target player mills five cards.
        addCard(Zone.HAND, playerA, "Tome Scour"); // {U}
        addCard(Zone.BATTLEFIELD, playerA, "Island");

        addCard(Zone.LIBRARY, playerA, "Desert of the Indomitable");
        addCard(Zone.LIBRARY, playerA, "Desert of the Mindful");
        addCard(Zone.LIBRARY, playerA, "Desert of the Fervent");
        addCard(Zone.LIBRARY, playerA, "Forest");
        addCard(Zone.LIBRARY, playerA, "Grizzly Bears");

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Tome Scour", playerA);
        // 3 triggers when 3 Deserts are milled simultaneously, and 3 delayed triggers at end step
        setChoice(playerA, "Whenever you sacrifice", 2);
        setChoice(playerA, "At the beginning of your next end step", 2);

        setStrictChooseMode(true);
        setStopAt(2, PhaseStep.UPKEEP);
        execute();

        assertPermanentCount(playerA, "Desert of the Indomitable", 1);
        assertPermanentCount(playerA, "Desert of the Mindful", 1);
        assertPermanentCount(playerA, "Desert of the Fervent", 1);
        assertPermanentCount(playerA, "Forest", 0);
        assertGraveyardCount(playerA, "Forest", 1);
        assertGraveyardCount(playerA, "Grizzly Bears", 1);
    }

    @Test
    public void test_CombatTokens_FourVsFiveAndSixDesertsWithPersistentHaste() {
        // At the beginning of combat on your turn, if you control five or more Deserts,
        // create that many 1/1 red, green, and white Sand Warrior creature tokens. They gain haste.
        addCard(Zone.BATTLEFIELD, playerA, "Desert Warfare");
        addCard(Zone.BATTLEFIELD, playerA, "Desert of the Indomitable", 4);
        addCard(Zone.HAND, playerA, "Desert of the Mindful");
        addCard(Zone.HAND, playerA, "Desert of the Fervent");
        // Destroy target artifact or enchantment.
        addCard(Zone.HAND, playerB, "Naturalize"); // {1}{G}
        addCard(Zone.BATTLEFIELD, playerB, "Forest", 2);

        // Turn 1 combat: only 4 Deserts -> 0 tokens
        checkPermanentCount("No tokens with 4 Deserts", 1, PhaseStep.DECLARE_ATTACKERS, playerA, "Sand Warrior Token", 0);

        // Play 5th Desert in postcombat main
        playLand(1, PhaseStep.POSTCOMBAT_MAIN, playerA, "Desert of the Mindful");

        // Turn 2 (opponent's turn): 5 Deserts, must NOT trigger on opponent's combat
        checkPermanentCount("No tokens on opponent's combat", 2, PhaseStep.DECLARE_ATTACKERS, playerA, "Sand Warrior Token", 0);

        // Turn 3 combat: 5 Deserts -> 5 Sand Warrior tokens with haste
        checkPermanentCount("5 tokens with 5 Deserts", 3, PhaseStep.DECLARE_ATTACKERS, playerA, "Sand Warrior Token", 5);

        // Play 6th Desert on turn 3 postcombat main
        playLand(3, PhaseStep.POSTCOMBAT_MAIN, playerA, "Desert of the Fervent");

        // Turn 5 combat: 6 Deserts -> 6 more Sand Warrior tokens (5 + 6 = 11 total); destroy Desert Warfare after tokens enter
        // Newly created tokens must keep haste (Duration.Custom) and all 11 can attack immediately
        waitStackResolved(5, PhaseStep.BEGIN_COMBAT);
        castSpell(5, PhaseStep.BEGIN_COMBAT, playerB, "Naturalize", "Desert Warfare");
        waitStackResolved(5, PhaseStep.BEGIN_COMBAT);
        for (int i = 0; i < 5 + 6; i++) {
            attack(5, playerA, "Sand Warrior Token", playerB);
        }

        setStrictChooseMode(true);
        setStopAt(6, PhaseStep.UPKEEP); // verify haste persists past end of turn (Duration.Custom)
        execute();

        assertPermanentCount(playerA, "Desert Warfare", 0);
        assertPermanentCount(playerA, "Sand Warrior Token", 5 + 6);
        assertAbility(playerA, "Sand Warrior Token", HasteAbility.getInstance(), true, 5 + 6);
        assertLife(playerB, 20 - (5 + 6));
    }

    @Test
    public void test_CombatTokens_DropBelowFiveInResponse_CreatesNoTokens() {
        // At the beginning of combat on your turn, if you control five or more Deserts,
        // create that many 1/1 red, green, and white Sand Warrior creature tokens. They gain haste.
        addCard(Zone.BATTLEFIELD, playerA, "Desert Warfare");
        addCard(Zone.BATTLEFIELD, playerA, "Desert of the Indomitable", 4);
        addCard(Zone.BATTLEFIELD, playerA, "Desert of the Mindful");
        // Return target permanent to its owner's hand.
        addCard(Zone.HAND, playerB, "Boomerang"); // {U}{U}
        addCard(Zone.BATTLEFIELD, playerB, "Island", 2);

        // Bounce 5th Desert in response to beginning-of-combat trigger -> intervening-if fails on resolution
        castSpell(1, PhaseStep.BEGIN_COMBAT, playerB, "Boomerang", "Desert of the Mindful");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.DECLARE_ATTACKERS);
        execute();

        assertPermanentCount(playerA, "Desert of the Mindful", 0);
        assertHandCount(playerA, "Desert of the Mindful", 1);
        assertPermanentCount(playerA, "Sand Warrior Token", 0);
    }

    @Test
    public void test_DesertExiledFromGraveyardBeforeEndStep_DoesNotReturn() {
        // Desert Warfare:
        // If the Desert leaves your graveyard before the delayed triggered ability created by
        // Desert Warfare's first ability resolves, that Desert won't be put onto the battlefield from
        // its new zone when that ability resolves.
        // (2024-06-07)

        // Whenever you sacrifice a Desert and whenever a Desert card is put into your graveyard from your hand or library,
        // put that card onto the battlefield under your control at the beginning of your next end step.
        addCard(Zone.BATTLEFIELD, playerA, "Desert Warfare");
        // Sacrifice a land: You gain 2 life.
        addCard(Zone.BATTLEFIELD, playerA, "Zuran Orb");
        addCard(Zone.BATTLEFIELD, playerA, "Desert of the Indomitable");
        // {T}: Target player exiles a card from their graveyard.
        addCard(Zone.BATTLEFIELD, playerB, "Relic of Progenitus");

        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Sacrifice a land");
        setChoice(playerA, "Desert of the Indomitable");
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);

        activateAbility(1, PhaseStep.POSTCOMBAT_MAIN, playerB, "{T}: Target player exiles", playerA);
        addTarget(playerA, "Desert of the Indomitable");

        setStrictChooseMode(true);
        setStopAt(2, PhaseStep.UPKEEP);
        execute();

        assertPermanentCount(playerA, "Desert of the Indomitable", 0);
        assertGraveyardCount(playerA, "Desert of the Indomitable", 0);
        assertExileCount(playerA, "Desert of the Indomitable", 1);
    }

    @Test
    public void test_DesertPutIntoGraveyardBeforeWarfareEntered_DoesNotReturn() {
        // Desert Warfare:
        // Desert Warfare's first ability won't return any Deserts that you sacrificed or that were
        // put into your graveyard from your hand or library before Desert Warfare entered the
        // battlefield.
        // (2024-06-07)

        // Whenever you sacrifice a Desert and whenever a Desert card is put into your graveyard from your hand or library,
        // put that card onto the battlefield under your control at the beginning of your next end step.
        addCard(Zone.HAND, playerA, "Desert Warfare"); // {3}{G}
        // Sacrifice a land: You gain 2 life.
        addCard(Zone.BATTLEFIELD, playerA, "Zuran Orb");
        addCard(Zone.BATTLEFIELD, playerA, "Desert of the Indomitable");
        // Discard a card: This creature gains flying until end of turn.
        addCard(Zone.BATTLEFIELD, playerA, "Putrid Imp");
        addCard(Zone.HAND, playerA, "Desert of the Mindful");
        addCard(Zone.BATTLEFIELD, playerA, "Forest", 4);

        // Sacrifice and discard Deserts BEFORE casting Desert Warfare
        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Sacrifice a land");
        setChoice(playerA, "Desert of the Indomitable");
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);

        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Discard a card");
        setChoice(playerA, "Desert of the Mindful");
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Desert Warfare");

        setStrictChooseMode(true);
        setStopAt(2, PhaseStep.UPKEEP);
        execute();

        assertPermanentCount(playerA, "Desert Warfare", 1);
        assertPermanentCount(playerA, "Desert of the Indomitable", 0);
        assertPermanentCount(playerA, "Desert of the Mindful", 0);
        assertGraveyardCount(playerA, "Desert of the Indomitable", 1);
        assertGraveyardCount(playerA, "Desert of the Mindful", 1);
    }

    @Test
    public void test_OpponentSacrificeAndDiscardDesert_DoesNotTrigger() {
        // Whenever you sacrifice a Desert and whenever a Desert card is put into your graveyard from your hand or library,
        // put that card onto the battlefield under your control at the beginning of your next end step.
        addCard(Zone.BATTLEFIELD, playerA, "Desert Warfare");
        // Sacrifice a land: You gain 2 life.
        addCard(Zone.BATTLEFIELD, playerB, "Zuran Orb");
        addCard(Zone.BATTLEFIELD, playerB, "Desert of the Indomitable");
        // Discard a card: This creature gains flying until end of turn.
        addCard(Zone.BATTLEFIELD, playerB, "Putrid Imp");
        addCard(Zone.HAND, playerB, "Desert of the Mindful");

        activateAbility(2, PhaseStep.PRECOMBAT_MAIN, playerB, "Sacrifice a land");
        setChoice(playerB, "Desert of the Indomitable");
        waitStackResolved(2, PhaseStep.PRECOMBAT_MAIN);

        activateAbility(2, PhaseStep.PRECOMBAT_MAIN, playerB, "Discard a card");
        setChoice(playerB, "Desert of the Mindful");

        setStrictChooseMode(true);
        setStopAt(4, PhaseStep.UPKEEP);
        execute();

        assertPermanentCount(playerA, "Desert of the Indomitable", 0);
        assertPermanentCount(playerA, "Desert of the Mindful", 0);
        assertPermanentCount(playerB, "Desert of the Indomitable", 0);
        assertPermanentCount(playerB, "Desert of the Mindful", 0);
        assertGraveyardCount(playerB, "Desert of the Indomitable", 1);
        assertGraveyardCount(playerB, "Desert of the Mindful", 1);
    }

    @Test
    public void test_PlayEtbDesertFromHand_DoesNotRetriggerAtEndStep() {
        // Whenever you sacrifice a Desert and whenever a Desert card is put into your graveyard from your hand or library,
        // put that card onto the battlefield under your control at the beginning of your next end step.
        addCard(Zone.BATTLEFIELD, playerA, "Desert Warfare");
        // When this land enters, it deals 1 damage to target player or planeswalker.
        addCard(Zone.HAND, playerA, "Sunscorched Desert"); // Land - Desert

        // Playing Sunscorched Desert from hand moves HAND -> BATTLEFIELD (not GRAVEYARD)
        playLand(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Sunscorched Desert");
        addTarget(playerA, playerB);

        setStrictChooseMode(true);
        setStopAt(2, PhaseStep.UPKEEP);
        execute();

        assertPermanentCount(playerA, "Sunscorched Desert", 1);
        assertLife(playerB, 20 - 1); // ETB triggered once, not re-triggered at end step
    }

    @Test
    public void test_SacrificeOpponentDesertYouControl_ReturnsUnderYourControl() {
        // Whenever you sacrifice a Desert and whenever a Desert card is put into your graveyard from your hand or library,
        // put that card onto the battlefield under your control at the beginning of your next end step.
        addCard(Zone.BATTLEFIELD, playerA, "Desert Warfare");
        // Sacrifice a land: You gain 2 life.
        addCard(Zone.BATTLEFIELD, playerA, "Zuran Orb");
        // Enchant land. You control enchanted land.
        addCard(Zone.HAND, playerA, "Annex"); // {2}{U}{U}
        addCard(Zone.BATTLEFIELD, playerA, "Island", 4);
        //
        addCard(Zone.BATTLEFIELD, playerB, "Desert of the Indomitable");

        // PlayerA steals playerB's Desert and sacrifices it (goes to playerB's graveyard)
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Annex", "Desert of the Indomitable");
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);

        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Sacrifice a land");
        setChoice(playerA, "Desert of the Indomitable");

        checkGraveyardCount("Stolen Desert in owner's graveyard before end step", 1, PhaseStep.POSTCOMBAT_MAIN, playerB, "Desert of the Indomitable", 1);

        setStrictChooseMode(true);
        setStopAt(2, PhaseStep.UPKEEP);
        execute();

        // Returns onto the battlefield under playerA's control at playerA's next end step
        assertPermanentCount(playerA, "Desert of the Indomitable", 1);
        assertPermanentCount(playerB, "Desert of the Indomitable", 0);
        assertGraveyardCount(playerB, "Desert of the Indomitable", 0);
    }

    @Test
    public void test_SacrificeNonDesertMadeDesertOnBattlefield_ReturnsAtEndStep() {
        // Whenever you sacrifice a Desert and whenever a Desert card is put into your graveyard from your hand or library,
        // put that card onto the battlefield under your control at the beginning of your next end step.
        addCard(Zone.BATTLEFIELD, playerA, "Desert Warfare");
        // Sacrifice a land: You gain 2 life.
        addCard(Zone.BATTLEFIELD, playerA, "Zuran Orb");
        // Whenever Omo enters or attacks, put an everything counter on each of up to one target land and up to one target creature.
        // Each land with an everything counter on it is every land type in addition to its other types.
        addCard(Zone.HAND, playerA, "Omo, Queen of Vesuva"); // {2}{G/U}
        addCard(Zone.BATTLEFIELD, playerA, "Forest"); // target land to become a Desert on the battlefield
        addCard(Zone.BATTLEFIELD, playerA, "Island", 3);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Omo, Queen of Vesuva");
        addTarget(playerA, "Forest"); // everything counter on Forest
        addTarget(playerA, TestPlayer.TARGET_SKIP); // skip creature target
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);

        // Forest is a Desert on the battlefield (LKI), though not a Desert card in the graveyard
        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Sacrifice a land");
        setChoice(playerA, "Forest");

        setStrictChooseMode(true);
        setStopAt(2, PhaseStep.UPKEEP);
        execute();

        assertPermanentCount(playerA, "Forest", 1);
        assertGraveyardCount(playerA, "Forest", 0);
    }

    @Test
    public void test_DuneChanterMillNonDesertLand_ReturnsAtEndStep() {
        skipInitShuffling();
        // Whenever you sacrifice a Desert and whenever a Desert card is put into your graveyard from your hand or library,
        // put that card onto the battlefield under your control at the beginning of your next end step.
        addCard(Zone.BATTLEFIELD, playerA, "Desert Warfare");
        // Lands you control and land cards you own that aren't on the battlefield are Deserts in addition to their other types.
        // {T}: Mill two cards. You gain 1 life for each land card milled this way.
        addCard(Zone.BATTLEFIELD, playerA, "Dune Chanter");
        addCard(Zone.LIBRARY, playerA, "Forest");
        addCard(Zone.LIBRARY, playerA, "Grizzly Bears");

        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Mill two cards");

        setStrictChooseMode(true);
        setStopAt(2, PhaseStep.UPKEEP);
        execute();

        assertPermanentCount(playerA, "Forest", 1);
        assertGraveyardCount(playerA, "Forest", 0);
        assertGraveyardCount(playerA, "Grizzly Bears", 1);
    }

    @Test
    public void test_SimultaneousSacrificeOfWarfareAndDesert_ReturnsDesert() {
        // Whenever you sacrifice a Desert and whenever a Desert card is put into your graveyard from your hand or library,
        // put that card onto the battlefield under your control at the beginning of your next end step.
        addCard(Zone.BATTLEFIELD, playerA, "Desert Warfare");
        addCard(Zone.BATTLEFIELD, playerA, "Desert of the Indomitable");
        // Each player sacrifices all artifacts, enchantments, and nonbasic lands they control.
        // For each land sacrificed this way, its controller may search their library for a basic land card and put it onto the battlefield tapped.
        addCard(Zone.HAND, playerA, "Wave of Vitriol"); // {5}{G}{G}
        addCard(Zone.BATTLEFIELD, playerA, "Forest", 7);

        // Both Desert Warfare (enchantment) and Desert of the Indomitable (nonbasic land) are sacrificed simultaneously (CR 603.10a)
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Wave of Vitriol");
        setChoice(playerA, false); // decline basic land search

        setStrictChooseMode(true);
        setStopAt(2, PhaseStep.UPKEEP);
        execute();

        assertGraveyardCount(playerA, "Desert Warfare", 1);
        assertPermanentCount(playerA, "Desert of the Indomitable", 1);
        assertGraveyardCount(playerA, "Desert of the Indomitable", 0);
    }

    @Test
    public void test_WarfareExiledThenDiscardDesertDuringSameSpell_DoesNotReturn() {
        // Whenever you sacrifice a Desert and whenever a Desert card is put into your graveyard from your hand or library,
        // put that card onto the battlefield under your control at the beginning of your next end step.
        addCard(Zone.BATTLEFIELD, playerA, "Desert Warfare");
        addCard(Zone.HAND, playerA, "Desert of the Indomitable");
        // Exile all permanents. You discard your hand.
        addCard(Zone.HAND, playerA, "Apocalypse"); // {2}{R}{R}{R}
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 5);

        // Apocalypse exiles Desert Warfare first, then discards hand; hand-to-graveyard triggers do not look back in time (CR 603.10a)
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Apocalypse");

        setStrictChooseMode(true);
        setStopAt(2, PhaseStep.UPKEEP);
        execute();

        assertExileCount(playerA, "Desert Warfare", 1);
        assertPermanentCount(playerA, "Desert of the Indomitable", 0);
        assertGraveyardCount(playerA, "Desert of the Indomitable", 1);
    }

    @Test
    public void test_SacrificeDesertToHiddenZone_DoesNotReturn() {
        // Whenever you sacrifice a Desert and whenever a Desert card is put into your graveyard from your hand or library,
        // put that card onto the battlefield under your control at the beginning of your next end step.
        addCard(Zone.BATTLEFIELD, playerA, "Desert Warfare");
        // Sacrifice a land: You gain 2 life.
        addCard(Zone.BATTLEFIELD, playerA, "Zuran Orb");
        addCard(Zone.BATTLEFIELD, playerA, "Desert of the Indomitable");
        // Enchant player. If a card would be put into enchanted player's graveyard from anywhere,
        // instead that card is revealed and put on the bottom of that player's library.
        addCard(Zone.HAND, playerA, "Wheel of Sun and Moon"); // {G/W}{G/W}
        addCard(Zone.BATTLEFIELD, playerA, "Forest", 2);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Wheel of Sun and Moon", playerA);
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);

        // Sacrificed Desert goes to library (hidden zone) -> CR 400.7e cannot find it there
        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Sacrifice a land");
        setChoice(playerA, "Desert of the Indomitable");

        setStrictChooseMode(true);
        setStopAt(2, PhaseStep.UPKEEP);
        execute();

        assertPermanentCount(playerA, "Desert of the Indomitable", 0);
        assertGraveyardCount(playerA, "Desert of the Indomitable", 0);
        assertLibraryCount(playerA, "Desert of the Indomitable", 1);
    }

    @Test
    public void test_RestInPeace_SacrificeReturnsFromExile_DiscardDoesNot() {
        // Whenever you sacrifice a Desert and whenever a Desert card is put into your graveyard from your hand or library,
        // put that card onto the battlefield under your control at the beginning of your next end step.
        addCard(Zone.BATTLEFIELD, playerA, "Desert Warfare");
        // Sacrifice a land: You gain 2 life.
        addCard(Zone.BATTLEFIELD, playerA, "Zuran Orb");
        addCard(Zone.BATTLEFIELD, playerA, "Desert of the Indomitable");
        // Discard a card: This creature gains flying until end of turn.
        addCard(Zone.BATTLEFIELD, playerA, "Putrid Imp");
        addCard(Zone.HAND, playerA, "Desert of the Mindful");
        // If a card or token would be put into a graveyard from anywhere, exile it instead.
        addCard(Zone.BATTLEFIELD, playerB, "Rest in Peace");

        // Sacrificed Desert moves to exile (public zone) -> CR 400.7e tracks it and returns it at end step
        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Sacrifice a land");
        setChoice(playerA, "Desert of the Indomitable");
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);

        // Discarded Desert moves to exile instead of graveyard -> second clause never triggers
        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Discard a card");
        setChoice(playerA, "Desert of the Mindful");

        checkExileCount("Sacrificed Desert in exile before end step", 1, PhaseStep.POSTCOMBAT_MAIN, playerA, "Desert of the Indomitable", 1);
        checkExileCount("Discarded Desert in exile", 1, PhaseStep.POSTCOMBAT_MAIN, playerA, "Desert of the Mindful", 1);

        setStrictChooseMode(true);
        setStopAt(2, PhaseStep.UPKEEP);
        execute();

        assertPermanentCount(playerA, "Desert of the Indomitable", 1);
        assertExileCount(playerA, "Desert of the Indomitable", 0);
        assertPermanentCount(playerA, "Desert of the Mindful", 0);
        assertExileCount(playerA, "Desert of the Mindful", 1);
    }

    @Test
    public void test_SacrificeTokenDesert_DoesNotReturnToken() {
        // Whenever you sacrifice a Desert and whenever a Desert card is put into your graveyard from your hand or library,
        // put that card onto the battlefield under your control at the beginning of your next end step.
        addCard(Zone.BATTLEFIELD, playerA, "Desert Warfare");
        // Sacrifice a land: You gain 2 life.
        addCard(Zone.BATTLEFIELD, playerA, "Zuran Orb");
        // Create a token that's a copy of target permanent.
        addCard(Zone.HAND, playerA, "Mythos of Illuna"); // {2}{U}{U}
        addCard(Zone.BATTLEFIELD, playerA, "Island", 4);
        //
        addCard(Zone.BATTLEFIELD, playerB, "Desert of the Indomitable");

        // Create a token copy of opponent's Desert under playerA's control, then sacrifice that token
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Mythos of Illuna", "Desert of the Indomitable");
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);

        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Sacrifice a land");
        setChoice(playerA, "Desert of the Indomitable");

        setStrictChooseMode(true);
        setStopAt(2, PhaseStep.UPKEEP);
        execute();

        // Token ceased to exist in graveyard and cannot be returned onto the battlefield
        assertPermanentCount(playerA, "Desert of the Indomitable", 0);
        assertGraveyardCount(playerA, "Desert of the Indomitable", 0);
        assertPermanentCount(playerB, "Desert of the Indomitable", 1);
    }
}
