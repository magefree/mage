package org.mage.test.cards.rules;

import mage.constants.PhaseStep;
import mage.constants.Zone;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestPlayerBase;

/**
 * 109.5
 * The words "you" and "your" on an object refer to the object's controller, its would-be
 * controller (if a player is attempting to play, cast, or activate it), or its owner (if it has
 * no controller). For a static ability, this is the current controller of the object it's on. For
 * an activated ability, this is the player who activated the ability. For a triggered ability,
 * this is the controller of the object when the ability triggered, unless it's a delayed
 * triggered ability. To determine the controller of a delayed triggered ability, see rules
 * 603.7d-g.
 *
 * @author JayDi85
 */
public class YouAndYourControllerTest extends CardTestPlayerBase {

    @Test
    public void test_YouControlTriggerLeftBattlefield_SpellstutterSprite() {
        // Spellstutter Sprite ruling:
        // The value of X needs to be determined both when the ability triggers (so you can choose a target)
        // and again when the ability resolves (to check if that target is still legal). If the number of
        // Faeries you control has decreased enough in that time to make the target illegal, Spellstutter
        // Sprite's ability won't resolve (and the targeted spell will resolve as normal).
        // (2007-10-01)

        skipInitShuffling();
        removeAllCardsFromLibrary(playerB);

        addCard(Zone.LIBRARY, playerB, "Plains"); // prevent decking on turn 2 draw step
        // Flash; When this creature enters, counter target spell with mana value X or less,
        // where X is the number of Faeries you control.
        addCard(Zone.LIBRARY, playerB, "Spellstutter Sprite"); // {1}{U}, top of library
        addCard(Zone.BATTLEFIELD, playerA, "Island", 2); // mana to cast exiled Spellstutter Sprite
        //
        // When Gonti enters, look at the top four cards of target opponent's library, exile one of them face down,
        // then put the rest on the bottom of that library in a random order. You may cast that card for as long as
        // it remains exiled, and mana of any type can be spent to cast that spell.
        addCard(Zone.HAND, playerA, "Gonti, Lord of Luxury"); // {2}{B}{B}, 2/3
        addCard(Zone.BATTLEFIELD, playerA, "Swamp", 4);
        addCard(Zone.BATTLEFIELD, playerA, "Faerie Seer", 2); // Faerie creatures controlled by PlayerA
        addCard(Zone.HAND, playerB, "Grizzly Bears"); // {1}{G}, MV 2, bear 2/2
        addCard(Zone.BATTLEFIELD, playerB, "Forest", 2);
        // Lightning Bolt deals 3 damage to any target.
        addCard(Zone.HAND, playerB, "Lightning Bolt"); // {R}
        addCard(Zone.BATTLEFIELD, playerB, "Mountain", 1);

        activateManaAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Add {B}", 4); // pay Gonti by Swamps only
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Gonti, Lord of Luxury");
        addTarget(playerA, playerB); // target opponent for Gonti ETB
        setChoice(playerA, "Spellstutter Sprite"); // exile Spellstutter Sprite face down
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);

        activateManaAbility(2, PhaseStep.PRECOMBAT_MAIN, playerB, "{T}: Add {G}", 2); // pay Grizzly Bears by Forests only
        castSpell(2, PhaseStep.PRECOMBAT_MAIN, playerB, "Grizzly Bears");
        castSpell(2, PhaseStep.PRECOMBAT_MAIN, playerA, "Spellstutter Sprite");
        waitStackResolved(2, PhaseStep.PRECOMBAT_MAIN, 1); // Spellstutter Sprite resolves, ETB triggers
        addTarget(playerA, "Grizzly Bears"); // MV 2 <= 3 Faeries PlayerA controls
        castSpell(2, PhaseStep.PRECOMBAT_MAIN, playerB, "Lightning Bolt", "Spellstutter Sprite", "When {this} enters");

        // Spellstutter Sprite is now in PlayerB's graveyard, but trigger checks PlayerA's 2 remaining Faeries
        setStrictChooseMode(true);
        setStopAt(2, PhaseStep.BEGIN_COMBAT);
        execute();

        assertGraveyardCount(playerB, "Spellstutter Sprite", 1);
        assertGraveyardCount(playerB, "Grizzly Bears", 1);
        assertPermanentCount(playerB, "Grizzly Bears", 0);
    }

    @Test
    public void test_YouControlTriggerLeftBattlefield_GomaFadaVanguard() {
        // Whenever this creature attacks, target creature an opponent controls with power less than or equal
        // to the number of Warriors you control can't block this turn.
        addCard(Zone.BATTLEFIELD, playerB, "Goma Fada Vanguard"); // 2/2 Human Warrior
        //
        // Enchant creature; You control enchanted creature.
        addCard(Zone.HAND, playerA, "Control Magic"); // {2}{U}{U}
        addCard(Zone.BATTLEFIELD, playerA, "Island", 4);
        addCard(Zone.BATTLEFIELD, playerA, "Oreskos Swiftclaw", 3); // 3/1 Cat Warriors controlled by PlayerA
        addCard(Zone.BATTLEFIELD, playerA, "Grizzly Bears"); // bear 2/2 attacker
        // {T}: Target creature blocks this turn if able.
        addCard(Zone.BATTLEFIELD, playerA, "Courtly Provocateur");
        addCard(Zone.BATTLEFIELD, playerB, "Hill Giant"); // giant 3/3 blocker
        // Lightning Bolt deals 3 damage to any target.
        addCard(Zone.HAND, playerB, "Lightning Bolt"); // {R}
        addCard(Zone.BATTLEFIELD, playerB, "Mountain", 1);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Control Magic", "Goma Fada Vanguard");

        activateAbility(3, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Target creature blocks this turn if able", "Hill Giant");
        attack(3, playerA, "Goma Fada Vanguard", playerB);
        attack(3, playerA, "Grizzly Bears", playerB);
        addTarget(playerA, "Hill Giant"); // power 3 <= 4 Warriors PlayerA controls
        castSpell(3, PhaseStep.DECLARE_ATTACKERS, playerB, "Lightning Bolt", "Goma Fada Vanguard");

        // Goma Fada Vanguard is now in PlayerB's graveyard, but trigger checks PlayerA's 3 remaining Warriors
        setStrictChooseMode(true);
        setStopAt(3, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        assertGraveyardCount(playerB, "Goma Fada Vanguard", 1);
        assertPermanentCount(playerA, "Grizzly Bears", 1);
        assertLife(playerB, 20 - 2);
    }

    @Test
    public void test_YourGraveyardCastOpponentsSpell_SquirmingEmergence() {
        removeAllCardsFromLibrary(playerB);

        // Fathomless descent - Return to the battlefield target nonland permanent card in your graveyard
        // with mana value less than or equal to the number of permanent cards in your graveyard.
        addCard(Zone.LIBRARY, playerB, "Squirming Emergence"); // {1}{B}{G}
        addCard(Zone.BATTLEFIELD, playerA, "Forest", 3); // mana to cast exiled Squirming Emergence
        //
        // When Gonti enters, look at the top four cards of target opponent's library, exile one of them face down,
        // then put the rest on the bottom of that library in a random order. You may cast that card for as long as
        // it remains exiled, and mana of any type can be spent to cast that spell.
        addCard(Zone.HAND, playerA, "Gonti, Lord of Luxury"); // {2}{B}{B}, 2/3
        addCard(Zone.BATTLEFIELD, playerA, "Swamp", 4);
        // {T}, Sacrifice this land: Search your library for a basic land card, put it onto the battlefield tapped, then shuffle.
        addCard(Zone.BATTLEFIELD, playerA, "Evolving Wilds");
        addCard(Zone.LIBRARY, playerA, "Plains");
        addCard(Zone.GRAVEYARD, playerA, "Grizzly Bears"); // {1}{G}, MV 2, 1st permanent card in caster's graveyard
        addCard(Zone.GRAVEYARD, playerB, "Plains", 4); // 4 permanent cards in owner's graveyard

        activateManaAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Add {B}", 4); // pay Gonti by Swamps only
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Gonti, Lord of Luxury");
        addTarget(playerA, playerB); // target opponent for Gonti ETB
        setChoice(playerA, "Squirming Emergence"); // exile Squirming Emergence face down
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);

        // PlayerA has only 1 permanent card in graveyard, so MV 2 Grizzly Bears is not a legal target
        checkPlayableAbility("cannot cast with only 1 permanent card in caster's graveyard", 1, PhaseStep.PRECOMBAT_MAIN, playerA, "Cast Squirming Emergence", false);

        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}, Sacrifice");
        addTarget(playerA, "Plains"); // search Plains with Evolving Wilds
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);

        checkPlayableAbility("can cast with 2 permanent cards in caster's graveyard", 1, PhaseStep.PRECOMBAT_MAIN, playerA, "Cast Squirming Emergence", true);
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Squirming Emergence", "Grizzly Bears");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertPermanentCount(playerA, "Grizzly Bears", 1);
        assertGraveyardCount(playerB, "Squirming Emergence", 1);
    }

    @Test
    public void test_OpponentToYourLeftCastOpponentsSpell_BarroomBrawl() {
        skipInitShuffling();
        removeAllCardsFromLibrary(playerB);

        addCard(Zone.LIBRARY, playerB, "Plains"); // prevent decking on turn 2 draw step
        // Target creature you control fights target creature the opponent to your left controls.
        // Then that player may copy this spell and may choose new targets for the copy.
        addCard(Zone.LIBRARY, playerB, "Barroom Brawl"); // {1}{G}, top of library
        addCard(Zone.BATTLEFIELD, playerA, "Forest", 2); // mana to cast exiled Barroom Brawl
        //
        // When Gonti enters, look at the top four cards of target opponent's library, exile one of them face down,
        // then put the rest on the bottom of that library in a random order. You may cast that card for as long as
        // it remains exiled, and mana of any type can be spent to cast that spell.
        addCard(Zone.HAND, playerA, "Gonti, Lord of Luxury"); // {2}{B}{B}, 2/3
        addCard(Zone.BATTLEFIELD, playerA, "Swamp", 4);
        addCard(Zone.BATTLEFIELD, playerA, "Grizzly Bears"); // bear 2/2
        addCard(Zone.HAND, playerB, "Llanowar Elves"); // {G}, elf 1/1
        addCard(Zone.BATTLEFIELD, playerB, "Forest", 1);

        activateManaAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Add {B}", 4); // pay Gonti by Swamps only
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Gonti, Lord of Luxury");
        addTarget(playerA, playerB); // target opponent for Gonti ETB
        setChoice(playerA, "Barroom Brawl"); // exile Barroom Brawl face down
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);

        // Opponent to PlayerA's left controls no creatures, so Barroom Brawl has no legal second target
        checkPlayableAbility("cannot cast when opponent to caster's left controls no creatures", 1, PhaseStep.PRECOMBAT_MAIN, playerA, "Cast Barroom Brawl", false);

        castSpell(2, PhaseStep.PRECOMBAT_MAIN, playerB, "Llanowar Elves");

        checkPlayableAbility("can cast once opponent to caster's left controls a creature", 3, PhaseStep.PRECOMBAT_MAIN, playerA, "Cast Barroom Brawl", true);
        castSpell(3, PhaseStep.PRECOMBAT_MAIN, playerA, "Barroom Brawl", "Grizzly Bears^Llanowar Elves");
        setChoice(playerB, false); // decline copying Barroom Brawl

        setStrictChooseMode(true);
        setStopAt(3, PhaseStep.BEGIN_COMBAT);
        execute();

        assertPermanentCount(playerA, "Grizzly Bears", 1);
        assertGraveyardCount(playerB, "Llanowar Elves", 1);
        assertGraveyardCount(playerB, "Barroom Brawl", 1);
    }

    @Test
    public void test_ArtifactsYouControlProtection_RebbecArchitectOfAscension() {
        // Artifacts you control have protection from each mana value among artifacts you control.
        addCard(Zone.BATTLEFIELD, playerA, "Rebbec, Architect of Ascension");
        addCard(Zone.BATTLEFIELD, playerA, "Sol Ring"); // artifact, MV 1
        //
        addCard(Zone.BATTLEFIELD, playerB, "Arcane Signet"); // opponent's artifact, MV 2
        // Destroy target artifact you don't control.
        addCard(Zone.HAND, playerB, "Vandalblast"); // {R}, MV 1
        addCard(Zone.BATTLEFIELD, playerB, "Mountain", 1);
        // Choose one - Abrade deals 3 damage to target creature; or Destroy target artifact.
        addCard(Zone.HAND, playerB, "Abrade"); // {1}{R}, MV 2
        addCard(Zone.BATTLEFIELD, playerB, "Mountain", 2);

        // Sol Ring has protection from MV 1 (from PlayerA's Sol Ring), not MV 2 (PlayerB's Arcane Signet)
        checkPlayableAbility("MV 1 Vandalblast blocked by protection from MV 1", 2, PhaseStep.PRECOMBAT_MAIN, playerB, "Cast Vandalblast", false);

        castSpell(2, PhaseStep.PRECOMBAT_MAIN, playerB, "Abrade");
        setModeChoice(playerB, "2"); // choose Destroy target artifact
        addTarget(playerB, "Sol Ring"); // target protected artifact's MV 2 vulnerability

        setStrictChooseMode(true);
        setStopAt(2, PhaseStep.BEGIN_COMBAT);
        execute();

        assertGraveyardCount(playerA, "Sol Ring", 1);
        assertGraveyardCount(playerB, "Abrade", 1);
    }
}
