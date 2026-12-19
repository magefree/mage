package org.mage.test.cards.rules;

import mage.abilities.keyword.DoubleStrikeAbility;
import mage.abilities.keyword.FlyingAbility;
import mage.abilities.keyword.HasteAbility;
import mage.abilities.keyword.HexproofAbility;
import mage.cards.Card;
import mage.cards.repository.CardRepository;
import mage.constants.AsThoughEffectType;
import mage.constants.PhaseStep;
import mage.constants.Zone;
import mage.counters.CounterType;
import org.junit.Assert;
import org.junit.Test;
import org.mage.test.player.TestPlayer;
import org.mage.test.serverside.base.CardTestPlayerBase;

import java.util.Collections;
import java.util.List;

/**
 * 728.1
 * One card (Karn Liberated) restarts the game. A game that is restarted immediately ends. No
 * players in that game win, lose, or draw that game. All players in that game when it ended then
 * start a new game following the procedures set forth in rule 103, "Starting the Game," with the
 * following exception:
 * <p>
 * 728.1a
 * The starting player in the new game is the player who controlled the spell or ability that
 * restarted the game.
 * <p>
 * 728.4
 * The effect that restarts the game finishes resolving just before the first turn's untap step.
 * If the spell or ability that generated that effect has additional instructions, those
 * instructions are followed at this time. No player has priority, and any triggered abilities
 * that trigger as a result will go on the stack the next time a player receives priority, usually
 * during the first turn's upkeep step.
 * <p>
 * 728.5
 * Effects may exempt certain cards from the procedure that restarts the game. These cards are not
 * in their owner's deck as the new game begins.
 *
 * @author JayDi85
 */
public class GameRestartResetTest extends CardTestPlayerBase {

    @Test
    public void test_GameRestartResetsFirstSpellCast_OnceUponATime() {
        // Karn Liberated:
        // No actions taken in the game that was restarted apply to the new game. For example, if
        // you were dealt damage by Stigma Lasher in the original game, the effect that states you
        // can't gain life doesn't carry over to the new game.
        // (2020-08-07)

        // Include Once Upon a Time in playerA's deck so it is present in the library after restart
        Card deckOnceUponATime = CardRepository.instance.findCard("Once Upon a Time").createCard();
        currentGame.loadCards(Collections.singleton(deckOnceUponATime), playerA.getId());
        playerA.getMatchPlayer().getDeck().getCards().add(deckOnceUponATime);

        // If this spell is the first spell you've cast this game, you may cast it without paying its mana cost.
        // Look at the top five cards of your library. You may reveal a creature or land card from among them
        // and put it into your hand. Put the rest on the bottom of your library in a random order.
        addCard(Zone.HAND, playerA, "Once Upon a Time"); // {1}{G}
        //
        // Artifact Creature 1/1
        addCard(Zone.HAND, playerA, "Memnite"); // {0}
        // -3: Exile target permanent.
        // -14: Restart the game, leaving in exile all non-Aura permanent cards exiled with Karn Liberated.
        // Then put those cards onto the battlefield under your control.
        addCard(Zone.BATTLEFIELD, playerA, "Karn Liberated");
        // You may activate the loyalty abilities of planeswalkers you control twice each turn rather than only once.
        addCard(Zone.BATTLEFIELD, playerA, "Oath of Teferi");
        // When this creature enters, search your library for a card, put it into your hand, then shuffle.
        addCard(Zone.BATTLEFIELD, playerA, "Rune-Scarred Demon"); // 6/6

        // Game 1: cast a spell so Once Upon a Time is no longer free
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Memnite");
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);
        checkPlayableAbility("not free after casting a spell in game 1", 1, PhaseStep.PRECOMBAT_MAIN, playerA, "Cast Once Upon a Time", false);

        // Exile Rune-Scarred Demon and restart the game
        addCounters(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Karn Liberated", CounterType.LOYALTY, 20);
        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "-3: Exile target permanent", "Rune-Scarred Demon");
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);
        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "-14: Restart");
        addTarget(playerA, "Once Upon a Time"); // Rune-Scarred Demon tutors it in restarted game

        // Restarted game turn 1: cast Once Upon a Time for free with no lands
        castSpell(1, PhaseStep.POSTCOMBAT_MAIN, playerA, "Once Upon a Time");
        setChoice(playerA, "Cast without paying its mana cost (source: Once Upon a Time");
        setChoice(playerA, false); // do not reveal a card

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertPermanentCount(playerA, "Rune-Scarred Demon", 1);
        assertGraveyardCount(playerA, "Once Upon a Time", 1);
    }

    @Test
    public void test_GameRestartResetsTurnsBegun_SarkhansScorn() {
        // Include Sarkhan's Scorn in playerA's deck so it is present in the library after restart
        Card deckSarkhansScorn = CardRepository.instance.findCard("Sarkhan's Scorn").createCard();
        currentGame.loadCards(Collections.singleton(deckSarkhansScorn), playerA.getId());
        playerA.getMatchPlayer().getDeck().getCards().add(deckSarkhansScorn);

        // Sarkhan's Scorn deals damage equal to the number of turns you have begun to target creature or planeswalker.
        addCard(Zone.HAND, playerA, "Sarkhan's Scorn"); // {2}{R}
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 3);
        //
        // -3: Exile target permanent.
        // -14: Restart the game, leaving in exile all non-Aura permanent cards exiled with Karn Liberated.
        // Then put those cards onto the battlefield under your control.
        addCard(Zone.BATTLEFIELD, playerA, "Karn Liberated");
        // You may activate the loyalty abilities of planeswalkers you control twice each turn rather than only once.
        addCard(Zone.BATTLEFIELD, playerA, "Oath of Teferi");
        // {1}, {T}: End the turn. Activate only during your turn.
        addCard(Zone.BATTLEFIELD, playerA, "Sundial of the Infinite");
        addCard(Zone.BATTLEFIELD, playerA, "Wastes", 1);
        // When this creature enters, search your library for a card, put it into your hand, then shuffle.
        addCard(Zone.BATTLEFIELD, playerA, "Rune-Scarred Demon"); // 6/6
        // {T}: Add three mana of any one color.
        addCard(Zone.BATTLEFIELD, playerA, "Gilded Lotus");
        // Starting loyalty 4
        addCard(Zone.BATTLEFIELD, playerA, "Ajani Goldmane");

        // Game 1 turn 1: exile tutor and mana source, then end turn to skip turn 1 postcombat main
        addCounters(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Karn Liberated", CounterType.LOYALTY, 30);
        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "-3: Exile target permanent", "Rune-Scarred Demon");
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);
        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "-3: Exile target permanent", "Gilded Lotus");
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);
        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{1}, {T}: End the turn");

        // Game 1 turn 5 (playerA has begun 3 turns): Sarkhan's Scorn deals 3 damage
        castSpell(5, PhaseStep.PRECOMBAT_MAIN, playerA, "Sarkhan's Scorn", "Ajani Goldmane");
        waitStackResolved(5, PhaseStep.PRECOMBAT_MAIN);
        checkPermanentCounters("game 1 turn 5 deals 3 damage", 5, PhaseStep.PRECOMBAT_MAIN, playerA, "Ajani Goldmane", CounterType.LOYALTY, 4 - 3);

        // Exile Ajani Goldmane and restart the game
        activateAbility(5, PhaseStep.PRECOMBAT_MAIN, playerA, "-3: Exile target permanent", "Ajani Goldmane");
        waitStackResolved(5, PhaseStep.PRECOMBAT_MAIN);
        activateAbility(5, PhaseStep.PRECOMBAT_MAIN, playerA, "-14: Restart");
        addTarget(playerA, "Sarkhan's Scorn"); // Rune-Scarred Demon tutors it in restarted game

        // Restarted game turn 1: playerA has begun only 1 turn, so Sarkhan's Scorn deals 1 damage
        activateManaAbility(1, PhaseStep.POSTCOMBAT_MAIN, playerA, "{T}: Add three mana");
        setChoice(playerA, "Red"); // mana color for Sarkhan's Scorn
        castSpell(1, PhaseStep.POSTCOMBAT_MAIN, playerA, "Sarkhan's Scorn", "Ajani Goldmane");

        setStrictChooseMode(true);
        setStopAt(5, PhaseStep.BEGIN_COMBAT);
        execute();

        assertPermanentCount(playerA, "Ajani Goldmane", 1);
        assertCounterCount(playerA, "Ajani Goldmane", CounterType.LOYALTY, 4 - 1);
    }

    @Test
    public void test_GameRestartResetsCastStatus_TheTarrasque() {
        // The Tarrasque has haste and ward {10} as long as it was cast.
        addCard(Zone.HAND, playerA, "The Tarrasque"); // {6}{G}{G}{G}, 10/10
        addCard(Zone.BATTLEFIELD, playerA, "Forest", 9);
        //
        // -3: Exile target permanent.
        // -14: Restart the game, leaving in exile all non-Aura permanent cards exiled with Karn Liberated.
        // Then put those cards onto the battlefield under your control.
        addCard(Zone.BATTLEFIELD, playerA, "Karn Liberated");
        // You may activate the loyalty abilities of planeswalkers you control twice each turn rather than only once.
        addCard(Zone.BATTLEFIELD, playerA, "Oath of Teferi");

        // Game 1: cast The Tarrasque so it has haste
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "The Tarrasque");
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);
        checkAbility("cast in game 1 has haste", 1, PhaseStep.PRECOMBAT_MAIN, playerA, "The Tarrasque", HasteAbility.class, true);

        // Exile The Tarrasque and restart the game so it enters uncast in the new game
        addCounters(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Karn Liberated", CounterType.LOYALTY, 20);
        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "-3: Exile target permanent", "The Tarrasque");
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);
        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "-14: Restart");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertPermanentCount(playerA, "The Tarrasque", 1);
        assertAbility(playerA, "The Tarrasque", HasteAbility.getInstance(), false);
    }

    @Test
    public void test_GameRestartResetsCompletedDungeon_GloomStalker() {
        // As long as you've completed a dungeon, this creature has double strike.
        addCard(Zone.BATTLEFIELD, playerA, "Gloom Stalker"); // 2/3
        //
        // Put a +1/+1 counter on target creature. That creature gains haste until end of turn
        // and can't be blocked by Walls this turn. Venture into the dungeon.
        addCard(Zone.HAND, playerA, "Kick in the Door", 4); // {R}
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 4);
        // -3: Exile target permanent.
        // -14: Restart the game, leaving in exile all non-Aura permanent cards exiled with Karn Liberated.
        // Then put those cards onto the battlefield under your control.
        addCard(Zone.BATTLEFIELD, playerA, "Karn Liberated");
        // You may activate the loyalty abilities of planeswalkers you control twice each turn rather than only once.
        addCard(Zone.BATTLEFIELD, playerA, "Oath of Teferi");

        // Game 1: complete Lost Mine of Phandelver (4 rooms) so Gloom Stalker gains double strike
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Kick in the Door", "Gloom Stalker");
        setChoice(playerA, "Lost Mine of Phandelver"); // choose dungeon
        addTarget(playerA, TestPlayer.TARGET_SKIP); // Cave Entrance: keep top card on top (scry 1)
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Kick in the Door", "Gloom Stalker");
        setChoice(playerA, true); // room 2: Goblin Lair
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Kick in the Door", "Gloom Stalker");
        setChoice(playerA, false); // room 3: Dark Pool
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Kick in the Door", "Gloom Stalker");
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN); // room 4: Temple of Dumathoin completes dungeon
        checkAbility("completed dungeon in game 1 gives double strike", 1, PhaseStep.PRECOMBAT_MAIN, playerA, "Gloom Stalker", DoubleStrikeAbility.class, true);

        // Exile Gloom Stalker and restart the game
        addCounters(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Karn Liberated", CounterType.LOYALTY, 20);
        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "-3: Exile target permanent", "Gloom Stalker");
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);
        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "-14: Restart");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertPermanentCount(playerA, "Gloom Stalker", 1);
        assertAbility(playerA, "Gloom Stalker", DoubleStrikeAbility.getInstance(), false);
    }

    @Test
    public void test_GameRestartResetsTemptedByTheRing_FrodoSauronsBane() {
        // {W/B}{W/B}: If Frodo is a Citizen, it becomes a Halfling Scout with base power and toughness 2/3 and lifelink.
        // {B}{B}{B}: If Frodo is a Scout, it becomes a Halfling Rogue with "Whenever this creature deals combat damage
        // to a player, that player loses the game if the Ring has tempted you four or more times this game.
        // Otherwise, the Ring tempts you."
        addCard(Zone.BATTLEFIELD, playerA, "Frodo, Sauron's Bane"); // 1/2
        //
        // Draw a card. The Ring tempts you.
        addCard(Zone.HAND, playerA, "Birthday Escape", 4); // {U}
        addCard(Zone.BATTLEFIELD, playerA, "Island", 4);
        // You may spend mana as though it were mana of any color.
        // {T}: Add {C}{C}{C}{C}{C}.
        addCard(Zone.BATTLEFIELD, playerA, "Chromatic Orrery");
        // -3: Exile target permanent.
        // -14: Restart the game, leaving in exile all non-Aura permanent cards exiled with Karn Liberated.
        // Then put those cards onto the battlefield under your control.
        addCard(Zone.BATTLEFIELD, playerA, "Karn Liberated");
        // You may activate the loyalty abilities of planeswalkers you control twice each turn rather than only once.
        addCard(Zone.BATTLEFIELD, playerA, "Oath of Teferi");

        // Game 1 turn 1: tempt 4 times (Frodo is the only creature, so it is chosen automatically),
        // then exile Frodo and Chromatic Orrery
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Birthday Escape");
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Birthday Escape");
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Birthday Escape");
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Birthday Escape");
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);

        addCounters(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Karn Liberated", CounterType.LOYALTY, 30);
        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "-3: Exile target permanent", "Frodo, Sauron's Bane");
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);
        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "-3: Exile target permanent", "Chromatic Orrery");

        // Game 1 turn 3: restart the game before combat
        activateAbility(3, PhaseStep.PRECOMBAT_MAIN, playerA, "-14: Restart");

        // Restarted game turn 3: upgrade Frodo to Rogue and deal combat damage to playerB
        activateManaAbility(3, PhaseStep.BEGIN_COMBAT, playerA, "{T}: Add {C}{C}{C}{C}{C}");
        activateAbility(3, PhaseStep.BEGIN_COMBAT, playerA, "{W/B}{W/B}:");
        waitStackResolved(3, PhaseStep.BEGIN_COMBAT);
        activateAbility(3, PhaseStep.BEGIN_COMBAT, playerA, "{B}{B}{B}:");

        attack(3, playerA, "Frodo, Sauron's Bane"); // tempted instead of playerB losing

        setStrictChooseMode(true);
        setStopAt(3, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        Assert.assertFalse("playerB must not lose the restarted game", playerB.hasLost());
        assertLife(playerB, 20 - 2);
        assertLife(playerA, 20 + 2);
        assertEmblemCount(playerA, 1);
    }

    @Test
    public void test_GameRestartResetsNoncombatDamage_WhiplashWordsmith() {
        // As long as an opponent was dealt noncombat damage this turn, this creature has flying and haste.
        addCard(Zone.BATTLEFIELD, playerA, "Whiplash Wordsmith"); // 3/3
        //
        // Shock deals 2 damage to any target.
        addCard(Zone.HAND, playerA, "Shock"); // {R}
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 1);
        // -3: Exile target permanent.
        // -14: Restart the game, leaving in exile all non-Aura permanent cards exiled with Karn Liberated.
        // Then put those cards onto the battlefield under your control.
        addCard(Zone.BATTLEFIELD, playerA, "Karn Liberated");
        // You may activate the loyalty abilities of planeswalkers you control twice each turn rather than only once.
        addCard(Zone.BATTLEFIELD, playerA, "Oath of Teferi");

        // Game 1: deal noncombat damage to playerB so Whiplash Wordsmith gains flying and haste
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Shock", playerB);
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);
        checkAbility("noncombat damage in game 1 gives flying", 1, PhaseStep.PRECOMBAT_MAIN, playerA, "Whiplash Wordsmith", FlyingAbility.class, true);
        checkAbility("noncombat damage in game 1 gives haste", 1, PhaseStep.PRECOMBAT_MAIN, playerA, "Whiplash Wordsmith", HasteAbility.class, true);

        // Exile Whiplash Wordsmith and restart the game
        addCounters(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Karn Liberated", CounterType.LOYALTY, 20);
        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "-3: Exile target permanent", "Whiplash Wordsmith");
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);
        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "-14: Restart");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertPermanentCount(playerA, "Whiplash Wordsmith", 1);
        assertAbility(playerA, "Whiplash Wordsmith", FlyingAbility.getInstance(), false);
        assertAbility(playerA, "Whiplash Wordsmith", HasteAbility.getInstance(), false);
    }

    @Test
    public void test_GameRestartResetsHideawayLookPermission_MosswortBridge() {
        skipInitShuffling();

        // Hideaway 4 (When this land enters, look at the top four cards of your library, exile one face down,
        // then put the rest on the bottom in a random order.)
        addCard(Zone.HAND, playerB, "Mosswort Bridge");
        // Creature 2/2 (one drawn on turn 2, one exiled face down by hideaway)
        addCard(Zone.LIBRARY, playerB, "Silvercoat Lion", 2);
        //
        // -3: Exile target permanent.
        // -14: Restart the game, leaving in exile all non-Aura permanent cards exiled with Karn Liberated.
        // Then put those cards onto the battlefield under your control.
        addCard(Zone.BATTLEFIELD, playerA, "Karn Liberated");
        // You may activate the loyalty abilities of planeswalkers you control twice each turn rather than only once.
        addCard(Zone.BATTLEFIELD, playerA, "Oath of Teferi");

        // Game 1 turn 2: playerB controls Mosswort Bridge and exiles a card face down
        playLand(2, PhaseStep.PRECOMBAT_MAIN, playerB, "Mosswort Bridge");
        setChoice(playerB, "Silvercoat Lion"); // exile face down with hideaway

        // Game 1 turn 3: playerA exiles Mosswort Bridge and restarts the game under playerA's control
        addCounters(3, PhaseStep.PRECOMBAT_MAIN, playerA, "Karn Liberated", CounterType.LOYALTY, 20);
        activateAbility(3, PhaseStep.PRECOMBAT_MAIN, playerA, "-3: Exile target permanent", "Mosswort Bridge");
        waitStackResolved(3, PhaseStep.PRECOMBAT_MAIN);
        activateAbility(3, PhaseStep.PRECOMBAT_MAIN, playerA, "-14: Restart");
        setChoice(playerA, "Mountain"); // exile face down with hideaway in restarted game

        setStrictChooseMode(true);
        setStopAt(3, PhaseStep.BEGIN_COMBAT);
        execute();

        assertPermanentCount(playerA, "Mosswort Bridge", 1);
        List<Card> exiledCards = currentGame.getExile().getAllCards(currentGame);
        Assert.assertEquals("one card must be exiled face down by hideaway", 1, exiledCards.size());
        Card hiddenCard = exiledCards.get(0);
        Assert.assertTrue("exiled card must be face down", hiddenCard.isFaceDown(currentGame));
        Assert.assertFalse(
                "controller in restarted game must be able to look at face-down hideaway card",
                currentGame.getContinuousEffects().asThough(
                        hiddenCard.getId(), AsThoughEffectType.LOOK_AT_FACE_DOWN, null, playerA.getId(), currentGame
                ).isEmpty()
        );
        Assert.assertTrue(
                "former controller from restarted game must not be able to look at new hideaway card",
                currentGame.getContinuousEffects().asThough(
                        hiddenCard.getId(), AsThoughEffectType.LOOK_AT_FACE_DOWN, null, playerB.getId(), currentGame
                ).isEmpty()
        );
    }

    @Test
    public void test_GameRestartResetsDealtDamage_Ratonhnhaketon() {
        // As long as Ratonhnhaketon hasn't dealt damage yet, it has hexproof and can't be blocked.
        addCard(Zone.BATTLEFIELD, playerA, "Ratonhnhaketon"); // 3/3
        //
        // -3: Exile target permanent.
        // -14: Restart the game, leaving in exile all non-Aura permanent cards exiled with Karn Liberated.
        // Then put those cards onto the battlefield under your control.
        addCard(Zone.BATTLEFIELD, playerA, "Karn Liberated");
        // You may activate the loyalty abilities of planeswalkers you control twice each turn rather than only once.
        addCard(Zone.BATTLEFIELD, playerA, "Oath of Teferi");

        // Game 1: Ratonhnhaketon deals combat damage and loses hexproof
        checkAbility("before damage in game 1 has hexproof", 1, PhaseStep.PRECOMBAT_MAIN, playerA, "Ratonhnhaketon", HexproofAbility.class, true);
        attack(1, playerA, "Ratonhnhaketon");
        checkAbility("after damage in game 1 loses hexproof", 1, PhaseStep.POSTCOMBAT_MAIN, playerA, "Ratonhnhaketon", HexproofAbility.class, false);

        // Exile Ratonhnhaketon and restart the game
        addCounters(1, PhaseStep.POSTCOMBAT_MAIN, playerA, "Karn Liberated", CounterType.LOYALTY, 20);
        activateAbility(1, PhaseStep.POSTCOMBAT_MAIN, playerA, "-3: Exile target permanent", "Ratonhnhaketon");
        waitStackResolved(1, PhaseStep.POSTCOMBAT_MAIN);
        activateAbility(1, PhaseStep.POSTCOMBAT_MAIN, playerA, "-14: Restart");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertPermanentCount(playerA, "Ratonhnhaketon", 1);
        assertAbility(playerA, "Ratonhnhaketon", HexproofAbility.getInstance(), true);
    }

    @Test
    public void test_GameRestartResetsReanimationLink_AnimateDead() {
        // Include the same Animate Dead and Silvercoat Lion cards in playerA's deck across the restart
        Card animateDead = CardRepository.instance.findCard("Animate Dead").createCard();
        Card silvercoatLion = CardRepository.instance.findCard("Silvercoat Lion").createCard();
        currentGame.loadCards(Collections.singleton(animateDead), playerA.getId());
        currentGame.loadCards(Collections.singleton(silvercoatLion), playerA.getId());
        playerA.getMatchPlayer().getDeck().getCards().add(animateDead);
        playerA.getMatchPlayer().getDeck().getCards().add(silvercoatLion);
        playerA.getLibrary().putOnTop(animateDead, currentGame);

        // Search your library for a card, put that card into your hand, then shuffle.
        addCard(Zone.HAND, playerA, "Demonic Tutor"); // {1}{B}
        addCard(Zone.BATTLEFIELD, playerA, "Swamp", 2);
        // Enchant creature card in a graveyard (cast after tutoring)
        addCard(Zone.BATTLEFIELD, playerA, "Swamp", 2);
        //
        // Creature 2/2
        addCard(Zone.GRAVEYARD, playerA, "Silvercoat Lion");
        // -3: Exile target permanent.
        // -14: Restart the game, leaving in exile all non-Aura permanent cards exiled with Karn Liberated.
        // Then put those cards onto the battlefield under your control.
        addCard(Zone.BATTLEFIELD, playerA, "Karn Liberated");
        // You may activate the loyalty abilities of planeswalkers you control twice each turn rather than only once.
        addCard(Zone.BATTLEFIELD, playerA, "Oath of Teferi");
        // When this creature enters, search your library for a card, put it into your hand, then shuffle.
        addCard(Zone.BATTLEFIELD, playerA, "Rune-Scarred Demon"); // 6/6
        // When this creature enters, search your library for a card, put that card into your graveyard, then shuffle.
        addCard(Zone.BATTLEFIELD, playerA, "Vile Entomber"); // 2/2
        // {T}: Add three mana of any one color.
        addCard(Zone.BATTLEFIELD, playerA, "Gilded Lotus");

        // Game 1 turn 1: animate Silvercoat Lion and keep Animate Dead attached on the battlefield
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Demonic Tutor");
        addTarget(playerA, "Animate Dead");
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Animate Dead", "Silvercoat Lion");
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);
        checkPT("animated in game 1", 1, PhaseStep.PRECOMBAT_MAIN, playerA, "Silvercoat Lion", 2 - 1, 2);

        addCounters(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Karn Liberated", CounterType.LOYALTY, 30);
        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "-3: Exile target permanent", "Rune-Scarred Demon");
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);
        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "-3: Exile target permanent", "Vile Entomber");

        // Game 1 turn 3: exile Gilded Lotus and restart while Animate Dead is still enchanting Silvercoat Lion
        activateAbility(3, PhaseStep.PRECOMBAT_MAIN, playerA, "-3: Exile target permanent", "Gilded Lotus");
        waitStackResolved(3, PhaseStep.PRECOMBAT_MAIN);
        activateAbility(3, PhaseStep.PRECOMBAT_MAIN, playerA, "-14: Restart");
        setChoice(playerA, "When {this} enters, search your library for a card, put it into your hand"); // order ETB triggers in restarted game
        addTarget(playerA, "Silvercoat Lion"); // Vile Entomber puts it into graveyard
        addTarget(playerA, "Animate Dead"); // Rune-Scarred Demon puts it into hand

        // Restarted game turn 3: cast the same Animate Dead card again cleanly
        activateManaAbility(3, PhaseStep.POSTCOMBAT_MAIN, playerA, "{T}: Add three mana");
        setChoice(playerA, "Black"); // mana color for Animate Dead
        castSpell(3, PhaseStep.POSTCOMBAT_MAIN, playerA, "Animate Dead", "Silvercoat Lion");

        setStrictChooseMode(true);
        setStopAt(3, PhaseStep.END_TURN);
        execute();

        assertPermanentCount(playerA, "Animate Dead", 1);
        assertPermanentCount(playerA, "Silvercoat Lion", 1);
        assertPowerToughness(playerA, "Silvercoat Lion", 2 - 1, 2);
    }
}
