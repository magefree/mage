package org.mage.test.cards.rules;

import mage.abilities.common.SimpleActivatedAbility;
import mage.abilities.costs.mana.GenericManaCost;
import mage.abilities.effects.keyword.VentureIntoTheDungeonEffect;
import mage.constants.PhaseStep;
import mage.constants.Zone;
import mage.counters.CounterType;
import org.junit.Test;
import org.mage.test.player.TestPlayer;
import org.mage.test.serverside.base.CardTestPlayerBase;

/**
 * Tests casting sorcery-speed Adventure and Omen spells while an effect is resolving.
 * <p>
 * 716.3. As a player plays an adventurer card, the player chooses whether they play the card
 * normally or as an Adventure.
 * <p>
 * 716.3a When casting an adventurer card as an Adventure, only the alternative characteristics
 * are evaluated to see if it can be cast.
 * <p>
 * 716.4. In every zone except the stack, and while on the stack not as an Adventure, an
 * adventurer card has only its normal characteristics.
 * <p>
 * 721.3. As a player casts an omen card, the player chooses whether they cast the card normally
 * or as an Omen.
 * <p>
 * 721.3a When casting an omen card as an Omen, only the alternative characteristics are evaluated
 * to see if it can be cast.
 * <p>
 * 721.4. In every zone except the stack, and while on the stack not as an Omen, an omen card has
 * only its normal characteristics.
 *
 * @author JayDi85
 */
public class CastSpellOptionDuringResolutionTest extends CardTestPlayerBase {

    @Test
    public void test_CastAdventureDuringResolution_MosswortBridge() {
        addCard(Zone.BATTLEFIELD, playerA, "Forest", 1);
        // Creature 5/1 (total power 10 with two copies)
        addCard(Zone.BATTLEFIELD, playerA, "Dross Crocodile", 2);
        // Hideaway 4; {G}, {T}: You may play the exiled card without paying its mana cost if creatures you control have total power 10 or greater.
        addCard(Zone.HAND, playerA, "Mosswort Bridge");
        // Order of Midnight {1}{B} Creature 2/2 // Alter Fate {1}{B} Sorcery — Adventure:
        // Return target creature card from your graveyard to your hand.
        addCard(Zone.LIBRARY, playerA, "Order of Midnight");
        // Vanilla creature in graveyard to return with Alter Fate
        addCard(Zone.GRAVEYARD, playerA, "Silvercoat Lion");
        skipInitShuffling();

        playLand(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Mosswort Bridge");
        setChoice(playerA, "Order of Midnight");

        activateAbility(3, PhaseStep.PRECOMBAT_MAIN, playerA, "{G},");
        setChoice(playerA, "Order of Midnight");
        setChoice(playerA, "Cast Alter Fate");
        addTarget(playerA, "Silvercoat Lion");

        setStrictChooseMode(true);
        setStopAt(3, PhaseStep.BEGIN_COMBAT);
        execute();

        assertHandCount(playerA, "Silvercoat Lion", 1);
        assertExileCount(playerA, "Order of Midnight", 1);
        assertPermanentCount(playerA, "Order of Midnight", 0);
    }

    @Test
    public void test_CastOmenDuringResolution_MosswortBridge() {
        // Scavenger Regent ruling:
        // If a spell is cast as an Omen, its controller shuffles it into its owner’s library instead of putting it into its owner’s graveyard as it resolves.
        // (2025-04-04)
        addCard(Zone.BATTLEFIELD, playerA, "Forest", 1);
        // Creature 5/1 (total power 10 with two copies)
        addCard(Zone.BATTLEFIELD, playerA, "Dross Crocodile", 2);
        // Hideaway 4; {G}, {T}: You may play the exiled card without paying its mana cost if creatures you control have total power 10 or greater.
        addCard(Zone.HAND, playerA, "Mosswort Bridge");
        // Scavenger Regent {3}{B} Creature 4/4 // Exude Toxin {X}{B}{B} Sorcery — Omen:
        // Each non-Dragon creature gets -X/-X until end of turn. (Then shuffle this card into its owner's library.)
        addCard(Zone.LIBRARY, playerA, "Scavenger Regent");
        skipInitShuffling();

        playLand(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Mosswort Bridge");
        setChoice(playerA, "Scavenger Regent");

        activateAbility(3, PhaseStep.PRECOMBAT_MAIN, playerA, "{G},");
        setChoice(playerA, "Scavenger Regent");
        setChoice(playerA, "Cast Exude Toxin");

        setStrictChooseMode(true);
        setStopAt(3, PhaseStep.BEGIN_COMBAT);
        execute();

        assertLibraryCount(playerA, "Scavenger Regent", 1);
        assertExileCount(playerA, "Scavenger Regent", 0);
        assertPermanentCount(playerA, "Scavenger Regent", 0);
    }

    @Test
    public void test_CastAdventureDuringResolution_ShikoParagonOfTheWay() {
        addCard(Zone.BATTLEFIELD, playerA, "Plains", 2);
        addCard(Zone.BATTLEFIELD, playerA, "Island", 2);
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 1);
        // When this creature enters, exile target nonland card with mana value 3 or less from your graveyard.
        // Copy it, then you may cast the copy without paying its mana cost.
        addCard(Zone.HAND, playerA, "Shiko, Paragon of the Way");
        // Order of Midnight {1}{B} Creature 2/2 // Alter Fate {1}{B} Sorcery — Adventure:
        // Return target creature card from your graveyard to your hand.
        addCard(Zone.GRAVEYARD, playerA, "Order of Midnight");
        // Vanilla creature in graveyard to return with Alter Fate
        addCard(Zone.GRAVEYARD, playerA, "Silvercoat Lion");

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Shiko, Paragon of the Way");
        addTarget(playerA, "Order of Midnight");
        setChoice(playerA, true); // cast copy
        setChoice(playerA, "Cast Alter Fate");
        addTarget(playerA, "Silvercoat Lion");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertPermanentCount(playerA, "Shiko, Paragon of the Way", 1);
        assertHandCount(playerA, "Silvercoat Lion", 1);
        assertExileCount(playerA, "Order of Midnight", 1);
        assertPermanentCount(playerA, "Order of Midnight", 0);
    }

    @Test
    public void test_CastAdventureDuringResolution_ChandraTorchOfDefiance() {
        addCard(Zone.BATTLEFIELD, playerA, "Swamp", 2);
        // [+1]: Exile the top card of your library. You may cast that card. If you don't, Chandra deals 2 damage to each opponent.
        addCard(Zone.BATTLEFIELD, playerA, "Chandra, Torch of Defiance");
        // Order of Midnight {1}{B} Creature 2/2 // Alter Fate {1}{B} Sorcery — Adventure:
        // Return target creature card from your graveyard to your hand.
        addCard(Zone.LIBRARY, playerA, "Order of Midnight");
        // Vanilla creature in graveyard to return with Alter Fate
        addCard(Zone.GRAVEYARD, playerA, "Silvercoat Lion");
        skipInitShuffling();

        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "+1: Exile the top card");
        setChoice(playerA, true); // Cast Order of Midnight?
        setChoice(playerA, "Cast Alter Fate");
        addTarget(playerA, "Silvercoat Lion");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertLife(playerB, 20);
        assertHandCount(playerA, "Silvercoat Lion", 1);
        assertExileCount(playerA, "Order of Midnight", 1);
        assertPermanentCount(playerA, "Order of Midnight", 0);
    }

    @Test
    public void test_CastAdventureDuringResolution_ConduitOfWorlds() {
        // Conduit of Worlds ruling:
        // The second ability of Conduit of Worlds allows you to cast the target card as the ability resolves.
        // You can't wait and cast that card later in the turn. If you cast it, you can't cast any other spells
        // this turn, even if another effect would allow you to.
        // (2023-02-04)
        addCard(Zone.BATTLEFIELD, playerA, "Swamp", 2);
        // {T}: Choose target nonland permanent card in your graveyard. If you haven't cast a spell this turn,
        // you may cast that card. If you do, you can't cast additional spells this turn. Activate only as a sorcery.
        addCard(Zone.BATTLEFIELD, playerA, "Conduit of Worlds");
        // Order of Midnight {1}{B} Creature 2/2 // Alter Fate {1}{B} Sorcery — Adventure:
        // Return target creature card from your graveyard to your hand.
        addCard(Zone.GRAVEYARD, playerA, "Order of Midnight");
        // Vanilla creature in graveyard to return with Alter Fate
        addCard(Zone.GRAVEYARD, playerA, "Silvercoat Lion");

        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Choose target nonland permanent", "Order of Midnight");
        setChoice(playerA, true); // Cast Order of Midnight?
        setChoice(playerA, "Cast Alter Fate");
        addTarget(playerA, "Silvercoat Lion");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertHandCount(playerA, "Silvercoat Lion", 1);
        assertExileCount(playerA, "Order of Midnight", 1);
        assertGraveyardCount(playerA, "Order of Midnight", 0);
        assertPermanentCount(playerA, "Order of Midnight", 0);
    }

    @Test
    public void test_CastAdventureDuringResolution_PossibilityStorm() {
        addCard(Zone.BATTLEFIELD, playerA, "Plains", 2);
        // Whenever a player casts a spell from their hand, that player exiles it, then exiles cards from the top
        // of their library until they exile a card that shares a card type with it. That player may cast that card
        // without paying its mana cost.
        addCard(Zone.BATTLEFIELD, playerA, "Possibility Storm");
        // Vanilla creature cast from hand to trigger Possibility Storm
        addCard(Zone.HAND, playerA, "Silvercoat Lion");
        // Order of Midnight {1}{B} Creature 2/2 // Alter Fate {1}{B} Sorcery — Adventure:
        // Return target creature card from your graveyard to your hand.
        addCard(Zone.LIBRARY, playerA, "Order of Midnight");
        // Vanilla creature in graveyard to return with Alter Fate
        addCard(Zone.GRAVEYARD, playerA, "Grizzly Bears");
        skipInitShuffling();

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Silvercoat Lion");
        setChoice(playerA, true); // Cast Order of Midnight without paying cost?
        setChoice(playerA, "Cast Alter Fate");
        addTarget(playerA, "Grizzly Bears");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertHandCount(playerA, "Grizzly Bears", 1);
        assertExileCount(playerA, "Order of Midnight", 1);
        assertPermanentCount(playerA, "Order of Midnight", 0);
        assertPermanentCount(playerA, "Silvercoat Lion", 0);
    }

    @Test
    public void test_CastAdventureDuringResolution_Vault112SadisticSimulation() {
        removeAllCardsFromLibrary(playerA);
        // III — Pay any amount of {E}. If you paid one or more {E} this way, shuffle your library, then exile
        // that many cards from the top. You may play one of those cards without paying its mana cost.
        addCard(Zone.BATTLEFIELD, playerA, "Vault 112: Sadistic Simulation");
        addCounters(1, PhaseStep.UPKEEP, playerA, "Vault 112: Sadistic Simulation", CounterType.LORE, 1);
        // Order of Midnight {1}{B} Creature 2/2 // Alter Fate {1}{B} Sorcery — Adventure:
        // Return target creature card from your graveyard to your hand.
        addCard(Zone.LIBRARY, playerA, "Order of Midnight");
        // Vanilla creature in graveyard to return with Alter Fate
        addCard(Zone.GRAVEYARD, playerA, "Silvercoat Lion");

        // Turn 1 upkeep (chapter I & II): skip optional creature target, gain {E}{E} each
        addTarget(playerA, TestPlayer.TARGET_SKIP);
        addTarget(playerA, TestPlayer.TARGET_SKIP);
        // Turn 1 precombat main: chapter III triggers (3rd lore counter)
        setChoiceAmount(playerA, 1); // pay 1 {E}
        setChoice(playerA, "Order of Midnight");
        setChoice(playerA, "Cast Alter Fate");
        addTarget(playerA, "Silvercoat Lion");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertHandCount(playerA, "Silvercoat Lion", 1);
        assertExileCount(playerA, "Order of Midnight", 1);
        assertPermanentCount(playerA, "Order of Midnight", 0);
    }

    @Test
    public void test_CastAdventureDuringResolution_DungeonOfTheMadMage() {
        removeAllCardsFromLibrary(playerA);
        addCustomCardWithAbility(
                "venture-tester", playerA,
                new SimpleActivatedAbility(new VentureIntoTheDungeonEffect(), new GenericManaCost(0))
        );
        // Order of Midnight {1}{B} Creature 2/2 // Alter Fate {1}{B} Sorcery — Adventure:
        // Return target creature card from your graveyard to your hand.
        addCard(Zone.LIBRARY, playerA, "Order of Midnight");
        addCard(Zone.LIBRARY, playerA, "Swamp", 2);
        // Vanilla creature in graveyard to return with Alter Fate
        addCard(Zone.GRAVEYARD, playerA, "Silvercoat Lion");
        skipInitShuffling();

        // Room 1: Yawning Portal (gain 1 life)
        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{0}:");
        setChoice(playerA, "Dungeon of the Mad Mage");
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);
        // Room 2: Dungeon Level (scry 1)
        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{0}:");
        addTarget(playerA, TestPlayer.TARGET_SKIP); // keep on top
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);
        // Room 3a: Goblin Bazaar (Treasure token)
        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{0}:");
        setChoice(playerA, true); // Goblin Bazaar
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);
        // Room 4: Lost Level (scry 2: put 1 on bottom, leave 1 on top)
        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{0}:");
        addTarget(playerA, "Swamp");
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);
        // Room 5b: Muiral's Graveyard (2 Skeleton tokens)
        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{0}:");
        setChoice(playerA, false); // Muiral's Graveyard
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);
        // Room 6: Deep Mines (scry 3: put 1 on bottom, order 2 on top)
        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{0}:");
        addTarget(playerA, "Swamp");
        setChoice(playerA, "Swamp"); // order top 2
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);
        // Room 7: Mad Wizard's Lair (draw 3, cast one without paying its mana cost)
        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{0}:");
        setChoice(playerA, "Order of Midnight");
        setChoice(playerA, "Cast Alter Fate");
        addTarget(playerA, "Silvercoat Lion");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertHandCount(playerA, "Silvercoat Lion", 1);
        assertExileCount(playerA, "Order of Midnight", 1);
        assertPermanentCount(playerA, "Order of Midnight", 0);
    }

    @Test
    public void test_CastRestrictedByFilter_CascadeCannotCastHigherManaValueAdventure() {
        // Bramble Familiar ruling:
        // If you cast an adventurer card as an Adventure, use only its alternative characteristics to determine whether it’s legal to cast that spell.
        // (2023-09-01)
        removeAllCardsFromLibrary(playerA);
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 2);
        addCard(Zone.BATTLEFIELD, playerA, "Forest", 2);
        // Cascade (MV 4: may cast exiled nonland card with MV less than 4 without paying its mana cost)
        addCard(Zone.HAND, playerA, "Bloodbraid Elf");
        // Bramble Familiar {1}{G} Creature 2/2 (MV 2) // Fetch Quest {5}{G}{G} Sorcery — Adventure (MV 7):
        // Mill seven cards. Then put a creature, enchantment, or land card from among the milled cards onto the battlefield.
        addCard(Zone.LIBRARY, playerA, "Bramble Familiar");
        skipInitShuffling();

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Bloodbraid Elf");
        setChoice(playerA, true); // Cast Bramble Familiar for free (Fetch Quest MV 7 is NOT eligible, so no half choice)

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertPermanentCount(playerA, "Bloodbraid Elf", 1);
        assertPermanentCount(playerA, "Bramble Familiar", 1);
        assertExileCount(playerA, "Bramble Familiar", 0);
    }

    @Test
    public void test_CastAdventureDuringResolution_WizardsSpellbook() {
        addCard(Zone.BATTLEFIELD, playerA, "Island", 1); // pays {1} alternate cost for roll 10-19
        // {T}: Exile target instant or sorcery card from a graveyard. Roll a d20. Activate only as a sorcery.
        // 10-19 | Copy that card. You may cast the copy by paying {1} rather than paying its mana cost.
        addCard(Zone.BATTLEFIELD, playerA, "Wizard's Spellbook");
        // Twice Upon a Time {4}{U}{U} Sorcery // Unlikely Meeting {2}{U} Sorcery — Adventure:
        // Search your library for a Doctor card, reveal it, put it into your hand, then shuffle.
        addCard(Zone.GRAVEYARD, playerA, "Twice Upon a Time");
        // Legendary Creature — Time Lord Doctor
        addCard(Zone.LIBRARY, playerA, "The First Doctor");

        setDieRollResult(playerA, 15);
        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Exile target instant or sorcery", "Twice Upon a Time");
        setChoice(playerA, true); // Cast Twice Upon a Time by paying {1}?
        setChoice(playerA, "Cast Unlikely Meeting");
        addTarget(playerA, "The First Doctor");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertHandCount(playerA, "The First Doctor", 1);
        assertExileCount(playerA, "Twice Upon a Time", 1);
    }

    @Test
    public void test_CastAdventureDuringResolution_UvildaDeanOfPerfection() {
        addCard(Zone.BATTLEFIELD, playerA, "Island", 1); // pays Unlikely Meeting ({2}{U} - {4} = {U})
        // {T}: You may exile an instant or sorcery card from your hand and put three hone counters on it.
        // It gains "At the beginning of your upkeep, if this card is exiled, remove a hone counter from it"
        // and "When the last hone counter is removed from this card, if it's exiled, you may cast it. It costs {4} less to cast this way."
        addCard(Zone.BATTLEFIELD, playerA, "Uvilda, Dean of Perfection");
        // Twice Upon a Time {4}{U}{U} Sorcery // Unlikely Meeting {2}{U} Sorcery — Adventure:
        // Search your library for a Doctor card, reveal it, put it into your hand, then shuffle.
        addCard(Zone.HAND, playerA, "Twice Upon a Time");
        // Legendary Creature — Time Lord Doctor
        addCard(Zone.LIBRARY, playerA, "The First Doctor");
        addCard(Zone.LIBRARY, playerA, "Mountain", 2); // drawn on turns 3 and 5 so The First Doctor stays in library
        skipInitShuffling();

        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: You may exile");
        setChoice(playerA, "Twice Upon a Time");

        // Turn 3 upkeep: 3 -> 2; Turn 5 upkeep: 2 -> 1; Turn 7 upkeep: 1 -> 0 -> cast trigger
        setChoice(playerA, true); // Cast Twice Upon a Time?
        setChoice(playerA, "Cast Unlikely Meeting");
        addTarget(playerA, "The First Doctor");

        setStrictChooseMode(true);
        setStopAt(7, PhaseStep.PRECOMBAT_MAIN);
        execute();

        assertHandCount(playerA, "The First Doctor", 1);
        assertExileCount(playerA, "Twice Upon a Time", 1);
    }

    @Test
    public void test_CastAdventureDuringResolution_OgreBattlecaster() {
        addCard(Zone.BATTLEFIELD, playerA, "Island", 3);
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 2);
        // Whenever this creature attacks, you may cast target instant or sorcery card from your graveyard
        // by paying {R}{R} in addition to its other costs. When you cast that spell, this creature gets +X/+0
        // until end of turn, where X is that spell's mana value.
        addCard(Zone.BATTLEFIELD, playerA, "Ogre Battlecaster"); // 3/3
        // Twice Upon a Time {4}{U}{U} Sorcery // Unlikely Meeting {2}{U} (MV 3) Sorcery — Adventure:
        // Search your library for a Doctor card, reveal it, put it into your hand, then shuffle.
        addCard(Zone.GRAVEYARD, playerA, "Twice Upon a Time");
        // Legendary Creature — Time Lord Doctor
        addCard(Zone.LIBRARY, playerA, "The First Doctor");

        attack(1, playerA, "Ogre Battlecaster", playerB);
        addTarget(playerA, "Twice Upon a Time");
        setChoice(playerA, true); // Cast Twice Upon a Time?
        setChoice(playerA, "Cast Unlikely Meeting");
        addTarget(playerA, "The First Doctor");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_COMBAT);
        execute();

        assertHandCount(playerA, "The First Doctor", 1);
        assertExileCount(playerA, "Twice Upon a Time", 1);
        assertPowerToughness(playerA, "Ogre Battlecaster", 3 + 3, 3); // Unlikely Meeting has MV 3
        assertLife(playerB, 20 - 6);
    }
}
