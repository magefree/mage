package org.mage.test.cards.abilities.keywords;

import mage.constants.PhaseStep;
import mage.constants.Zone;
import org.junit.Test;
import org.mage.test.player.TestPlayer;
import org.mage.test.serverside.base.CardTestPlayerBase;

/**
 * 701.65a
 * Certain spells and abilities instruct a player to airbend one or more permanents and/or spells.
 * To do so, that player exiles those objects. For each card exiled this way, for as long as it
 * remains exiled, its owner may cast it by paying {2} rather than paying its mana cost.
 * <p>
 * 701.65b
 * An ability that triggers whenever a player airbends triggers when that player exiles one or
 * more objects as a result of an instruction to airbend.
 * <p>
 * 118.9a
 * Only one alternative cost can be applied to any one spell as it's being cast. The controller
 * of the spell announces their intentions to pay that cost as described in rule 601.2b.
 * <p>
 * 118.9d
 * If an alternative cost is being paid to cast a spell, any additional costs, cost increases,
 * and cost reductions that affect that spell are applied to that alternative cost. (See rule
 * 601.2f.)
 *
 * @author matoro, JayDi85
 */
public class AirbendTest extends CardTestPlayerBase {

    @Test
    public void test_AirbendSpell_CastForTwo_AangSwiftSavior() {
        // Aang, Swift Savior:
        // If a spell is exiled this way, it's removed from the stack and thus will not resolve.
        // The spell isn't countered; it is exiled. This works against a spell that can't be
        // countered.
        // (2025-10-02)

        // Flash; When Aang enters, airbend up to one other target creature or spell.
        addCard(Zone.HAND, playerA, "Aang, Swift Savior"); // {1}{W}{U}, 2/3
        addCard(Zone.BATTLEFIELD, playerA, "Plains", 2);
        addCard(Zone.BATTLEFIELD, playerA, "Island", 1);
        //
        // Lightning Bolt deals 3 damage to any target.
        addCard(Zone.HAND, playerB, "Lightning Bolt"); // {R}
        addCard(Zone.BATTLEFIELD, playerB, "Mountain", 1);
        addCard(Zone.BATTLEFIELD, playerB, "Wastes", 2);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerB, "Lightning Bolt", playerA);
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Aang, Swift Savior", null, "Lightning Bolt");
        addTarget(playerA, "Lightning Bolt"); // airbend Lightning Bolt on the stack
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);

        // Player B casts the airbended Lightning Bolt from exile for {2}
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerB, "Lightning Bolt", playerA);

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertPermanentCount(playerA, "Aang, Swift Savior", 1);
        assertExileCount(playerB, "Lightning Bolt", 0);
        assertGraveyardCount(playerB, "Lightning Bolt", 1);
        assertTappedCount("Mountain", true, 1);
        assertTappedCount("Wastes", true, 2);
        assertLife(playerA, 20 - 3);
        assertLife(playerB, 20);
    }

    @Test
    public void test_AirbendSpellCopy_RemovedAndTriggersAirbend_AangSwiftSavior() {
        // Flash; When Aang enters, airbend up to one other target creature or spell.
        addCard(Zone.HAND, playerA, "Aang, Swift Savior"); // {1}{W}{U}, 2/3
        addCard(Zone.BATTLEFIELD, playerA, "Plains", 2);
        addCard(Zone.BATTLEFIELD, playerA, "Island", 1);
        //
        // Whenever you waterbend, earthbend, firebend, or airbend, draw a card.
        addCard(Zone.BATTLEFIELD, playerA, "Avatar Aang"); // 4/4
        //
        // Lightning Bolt deals 3 damage to any target.
        addCard(Zone.HAND, playerB, "Lightning Bolt"); // {R}
        addCard(Zone.BATTLEFIELD, playerB, "Mountain", 1);
        // Copy target instant or sorcery spell. You may choose new targets for the copy.
        addCard(Zone.HAND, playerB, "Twincast"); // {U}{U}
        addCard(Zone.BATTLEFIELD, playerB, "Island", 2);

        castSpell(2, PhaseStep.PRECOMBAT_MAIN, playerB, "Lightning Bolt", playerA);
        castSpell(2, PhaseStep.PRECOMBAT_MAIN, playerB, "Twincast", "Lightning Bolt", "Lightning Bolt");
        setChoice(playerB, false); // keep original target playerA for copy
        waitStackResolved(2, PhaseStep.PRECOMBAT_MAIN, 1); // Twincast resolves; copy is on top of stack

        castSpell(2, PhaseStep.PRECOMBAT_MAIN, playerA, "Aang, Swift Savior", null, "Lightning Bolt");
        addTarget(playerA, "Lightning Bolt[only copy]"); // airbend the spell copy

        setStrictChooseMode(true);
        setStopAt(2, PhaseStep.BEGIN_COMBAT);
        execute();

        assertLife(playerA, 20 - 3);
        assertExileCount(playerB, 0);
        assertGraveyardCount(playerB, "Lightning Bolt", 1);
        assertHandCount(playerA, 1); // drew 1 from Avatar Aang trigger
    }

    @Test
    public void test_AirbendCreatureToken_RemovedAndTriggersAirbend_AirbendingLesson() {
        // Airbending Lesson:
        // Tokens exiled this way will cease to exist and cannot be cast.
        // (2025-10-02)

        // Airbend target nonland permanent. Draw a card.
        addCard(Zone.HAND, playerA, "Airbending Lesson"); // {2}{W}
        addCard(Zone.BATTLEFIELD, playerA, "Plains", 3);
        //
        // Whenever you waterbend, earthbend, firebend, or airbend, draw a card.
        addCard(Zone.BATTLEFIELD, playerA, "Avatar Aang"); // 4/4
        //
        // Create two 1/1 white Soldier creature tokens.
        addCard(Zone.HAND, playerB, "Raise the Alarm"); // {1}{W}
        addCard(Zone.BATTLEFIELD, playerB, "Plains", 2);

        castSpell(2, PhaseStep.PRECOMBAT_MAIN, playerB, "Raise the Alarm");
        waitStackResolved(2, PhaseStep.PRECOMBAT_MAIN);

        castSpell(3, PhaseStep.PRECOMBAT_MAIN, playerA, "Airbending Lesson", "Soldier Token");

        setStrictChooseMode(true);
        setStopAt(3, PhaseStep.BEGIN_COMBAT);
        execute();

        assertPermanentCount(playerB, "Soldier Token", 1);
        assertExileCount(playerB, 0);
        assertHandCount(playerA, 1 + 1 + 1); // Turn 3 draw + Airbending Lesson + Avatar Aang trigger
    }

    @Test
    public void test_AirbendTransformingDoubleFacedCreature_CastFrontFaceForTwo_DelverOfSecrets() {
        // Airbend target nonland permanent.
        addCard(Zone.HAND, playerA, "Airbending Lesson"); // {2}{W}
        addCard(Zone.BATTLEFIELD, playerA, "Plains", 3);
        //
        // Delver of Secrets ({U}, 1/1) // Insectile Aberration (3/2)
        addCard(Zone.BATTLEFIELD, playerB, "Delver of Secrets");
        addCard(Zone.BATTLEFIELD, playerB, "Wastes", 2);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Airbending Lesson", "Delver of Secrets");
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);

        castSpell(2, PhaseStep.PRECOMBAT_MAIN, playerB, "Delver of Secrets");

        setStrictChooseMode(true);
        setStopAt(2, PhaseStep.BEGIN_COMBAT);
        execute();

        assertPermanentCount(playerB, "Delver of Secrets", 1);
        assertExileCount(playerB, 0);
        assertTappedCount("Wastes", true, 2);
    }

    @Test
    public void test_AirbendTransformedDoubleFacedPermanent_CastFrontFaceForTwo_DelverOfSecrets() {
        // Airbend target nonland permanent.
        addCard(Zone.HAND, playerA, "Airbending Lesson"); // {2}{W}
        addCard(Zone.BATTLEFIELD, playerA, "Plains", 3);
        //
        // Delver of Secrets ({U}, Creature -- Human Wizard 1/1) // Insectile Aberration (3/2)
        addCard(Zone.BATTLEFIELD, playerB, "Delver of Secrets");
        // Transform all Humans.
        addCard(Zone.HAND, playerB, "Moonmist"); // {1}{G}
        addCard(Zone.BATTLEFIELD, playerB, "Forest", 2);
        addCard(Zone.BATTLEFIELD, playerB, "Wastes", 2);

        castSpell(1, PhaseStep.UPKEEP, playerB, "Moonmist");
        waitStackResolved(1, PhaseStep.UPKEEP);
        checkPermanentCount("transformed to Insectile Aberration", 1, PhaseStep.PRECOMBAT_MAIN, playerB, "Insectile Aberration", 1);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Airbending Lesson", "Insectile Aberration");
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);

        activateManaAbility(2, PhaseStep.PRECOMBAT_MAIN, playerB, "{T}: Add {C}", 2);
        castSpell(2, PhaseStep.PRECOMBAT_MAIN, playerB, "Delver of Secrets");

        setStrictChooseMode(true);
        setStopAt(2, PhaseStep.BEGIN_COMBAT);
        execute();

        assertPermanentCount(playerB, "Delver of Secrets", 1);
        assertExileCount(playerB, 0);
        assertTappedCount("Wastes", true, 2);
    }

    @Test
    public void test_AirbendEnteredTransformedPermanent_CastFrontFaceForTwo_LunarchVeteran() {
        // Airbend target nonland permanent.
        addCard(Zone.HAND, playerA, "Airbending Lesson"); // {2}{W}
        addCard(Zone.BATTLEFIELD, playerA, "Plains", 3);
        //
        // Lunarch Veteran ({W}, 1/1; Disturb {1}{W}) // Luminous Phantom (1/1)
        addCard(Zone.GRAVEYARD, playerB, "Lunarch Veteran");
        addCard(Zone.BATTLEFIELD, playerB, "Plains", 2);
        addCard(Zone.BATTLEFIELD, playerB, "Wastes", 2);

        activateAbility(2, PhaseStep.PRECOMBAT_MAIN, playerB, "Cast Luminous Phantom using Disturb");
        waitStackResolved(2, PhaseStep.PRECOMBAT_MAIN);
        checkPermanentCount("entered as Luminous Phantom", 2, PhaseStep.PRECOMBAT_MAIN, playerB, "Luminous Phantom", 1);

        castSpell(3, PhaseStep.PRECOMBAT_MAIN, playerA, "Airbending Lesson", "Luminous Phantom");
        waitStackResolved(3, PhaseStep.PRECOMBAT_MAIN);

        checkPlayableAbility("cannot cast back face from exile", 4, PhaseStep.PRECOMBAT_MAIN, playerB, "Cast Luminous Phantom", false);
        checkPlayableAbility("can cast front face from exile for {2}", 4, PhaseStep.PRECOMBAT_MAIN, playerB, "Cast Lunarch Veteran", true);
        activateManaAbility(4, PhaseStep.PRECOMBAT_MAIN, playerB, "{T}: Add {C}", 2);
        castSpell(4, PhaseStep.PRECOMBAT_MAIN, playerB, "Lunarch Veteran");

        setStrictChooseMode(true);
        setStopAt(4, PhaseStep.BEGIN_COMBAT);
        execute();

        assertPermanentCount(playerB, "Lunarch Veteran", 1);
        assertPermanentCount(playerB, "Luminous Phantom", 0);
        assertExileCount(playerB, 0);
        assertTappedCount("Wastes", true, 2);
    }

    @Test
    public void test_AirbendTransformingDoubleFacedSpell_CastFrontFaceForTwo_DelverOfSecrets() {
        // Flash; When Aang enters, airbend up to one other target creature or spell.
        addCard(Zone.HAND, playerA, "Aang, Swift Savior"); // {1}{W}{U}, 2/3
        addCard(Zone.BATTLEFIELD, playerA, "Plains", 2);
        addCard(Zone.BATTLEFIELD, playerA, "Island", 1);
        //
        // Delver of Secrets ({U}, 1/1) // Insectile Aberration (3/2)
        addCard(Zone.HAND, playerB, "Delver of Secrets"); // {U}
        addCard(Zone.BATTLEFIELD, playerB, "Island", 1);
        addCard(Zone.BATTLEFIELD, playerB, "Wastes", 2);

        castSpell(2, PhaseStep.PRECOMBAT_MAIN, playerB, "Delver of Secrets");
        castSpell(2, PhaseStep.PRECOMBAT_MAIN, playerA, "Aang, Swift Savior", null, "Delver of Secrets");
        addTarget(playerA, "Delver of Secrets"); // airbend Delver of Secrets on the stack
        waitStackResolved(2, PhaseStep.PRECOMBAT_MAIN);

        castSpell(2, PhaseStep.PRECOMBAT_MAIN, playerB, "Delver of Secrets");

        setStrictChooseMode(true);
        setStopAt(2, PhaseStep.BEGIN_COMBAT);
        execute();

        assertPermanentCount(playerB, "Delver of Secrets", 1);
        assertExileCount(playerB, 0);
        assertTappedCount("Wastes", true, 2);
    }

    @Test
    public void test_AirbendTransformedBackFaceSpell_CastFrontFaceForTwo_LunarchVeteran() {
        // Flash; When Aang enters, airbend up to one other target creature or spell.
        addCard(Zone.HAND, playerA, "Aang, Swift Savior"); // {1}{W}{U}, 2/3
        addCard(Zone.BATTLEFIELD, playerA, "Plains", 2);
        addCard(Zone.BATTLEFIELD, playerA, "Island", 1);
        //
        // Lunarch Veteran ({W}, 1/1; Disturb {1}{W}) // Luminous Phantom (1/1)
        addCard(Zone.GRAVEYARD, playerB, "Lunarch Veteran");
        addCard(Zone.BATTLEFIELD, playerB, "Plains", 2);
        addCard(Zone.BATTLEFIELD, playerB, "Wastes", 2);

        activateAbility(2, PhaseStep.PRECOMBAT_MAIN, playerB, "Cast Luminous Phantom using Disturb");
        castSpell(2, PhaseStep.PRECOMBAT_MAIN, playerA, "Aang, Swift Savior", null, "Luminous Phantom");
        addTarget(playerA, "Luminous Phantom"); // airbend Luminous Phantom on the stack
        waitStackResolved(2, PhaseStep.PRECOMBAT_MAIN);

        checkPlayableAbility("cannot cast back face from exile", 2, PhaseStep.PRECOMBAT_MAIN, playerB, "Cast Luminous Phantom", false);
        checkPlayableAbility("can cast front face from exile for {2}", 2, PhaseStep.PRECOMBAT_MAIN, playerB, "Cast Lunarch Veteran", true);
        castSpell(2, PhaseStep.PRECOMBAT_MAIN, playerB, "Lunarch Veteran");

        setStrictChooseMode(true);
        setStopAt(2, PhaseStep.BEGIN_COMBAT);
        execute();

        assertPermanentCount(playerB, "Lunarch Veteran", 1);
        assertPermanentCount(playerB, "Luminous Phantom", 0);
        assertExileCount(playerB, 0);
        assertTappedCount("Wastes", true, 2);
    }

    @Test
    public void test_AirbendModalDoubleFacedPermanent_CastBackFaceForTwo_ValkiGodOfLies() {
        // Airbend target nonland permanent.
        addCard(Zone.HAND, playerA, "Airbending Lesson"); // {2}{W}
        addCard(Zone.BATTLEFIELD, playerA, "Plains", 3);
        //
        // Valki, God of Lies ({1}{B}, 2/1) // Tibalt, Cosmic Impostor ({5}{B}{R}, Planeswalker)
        addCard(Zone.BATTLEFIELD, playerB, "Valki, God of Lies");
        addCard(Zone.BATTLEFIELD, playerB, "Wastes", 2);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Airbending Lesson", "Valki, God of Lies");
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);

        castSpell(2, PhaseStep.PRECOMBAT_MAIN, playerB, "Tibalt, Cosmic Impostor");

        setStrictChooseMode(true);
        setStopAt(2, PhaseStep.BEGIN_COMBAT);
        execute();

        assertPermanentCount(playerB, "Tibalt, Cosmic Impostor", 1);
        assertExileCount(playerB, 0);
        assertTappedCount("Wastes", true, 2);
    }

    @Test
    public void test_AirbendModalDoubleFacedBackSpell_CastFrontFaceForTwo_ValkiGodOfLies() {
        // Flash; When Aang enters, airbend up to one other target creature or spell.
        addCard(Zone.HAND, playerA, "Aang, Swift Savior"); // {1}{W}{U}, 2/3
        addCard(Zone.BATTLEFIELD, playerA, "Plains", 2);
        addCard(Zone.BATTLEFIELD, playerA, "Island", 1);
        //
        // Valki, God of Lies ({1}{B}, 2/1) // Tibalt, Cosmic Impostor ({5}{B}{R}, Planeswalker)
        addCard(Zone.HAND, playerB, "Valki, God of Lies");
        addCard(Zone.BATTLEFIELD, playerB, "Swamp", 5);
        addCard(Zone.BATTLEFIELD, playerB, "Mountain", 2);
        addCard(Zone.BATTLEFIELD, playerB, "Wastes", 2);

        castSpell(2, PhaseStep.PRECOMBAT_MAIN, playerB, "Tibalt, Cosmic Impostor");
        castSpell(2, PhaseStep.PRECOMBAT_MAIN, playerA, "Aang, Swift Savior", null, "Tibalt, Cosmic Impostor");
        addTarget(playerA, "Tibalt, Cosmic Impostor"); // airbend Tibalt on the stack
        waitStackResolved(2, PhaseStep.PRECOMBAT_MAIN);

        castSpell(2, PhaseStep.PRECOMBAT_MAIN, playerB, "Valki, God of Lies");

        setStrictChooseMode(true);
        setStopAt(2, PhaseStep.BEGIN_COMBAT);
        execute();

        assertPermanentCount(playerB, "Valki, God of Lies", 1);
        assertExileCount(playerB, 0);
        assertTappedCount("Wastes", true, 2);
    }

    @Test
    public void test_AirbendAdventureCreature_CastAdventureHalfForTwo_BonecrusherGiant() {
        // Airbend target nonland permanent.
        addCard(Zone.HAND, playerA, "Airbending Lesson"); // {2}{W}
        addCard(Zone.BATTLEFIELD, playerA, "Plains", 3);
        //
        // Bonecrusher Giant ({2}{R}, 4/3; Whenever this creature becomes the target of a spell, it deals 2 damage to that spell's controller)
        // // Stomp ({1}{R}, Instant -- Adventure: deals 2 damage to any target)
        addCard(Zone.BATTLEFIELD, playerB, "Bonecrusher Giant");
        addCard(Zone.BATTLEFIELD, playerB, "Wastes", 2);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Airbending Lesson", "Bonecrusher Giant");
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerB, "Stomp", playerA);

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertLife(playerA, 20 - 2 - 2); // 2 from Bonecrusher Giant trigger + 2 from Stomp
        assertExileCount(playerB, "Bonecrusher Giant", 1); // exiled on an adventure
        assertTappedCount("Wastes", true, 2);
    }

    @Test
    public void test_AirbendAdventureSpell_CastCreatureHalfForTwo_BonecrusherGiant() {
        // Flash; When Aang enters, airbend up to one other target creature or spell.
        addCard(Zone.HAND, playerA, "Aang, Swift Savior"); // {1}{W}{U}, 2/3
        addCard(Zone.BATTLEFIELD, playerA, "Plains", 2);
        addCard(Zone.BATTLEFIELD, playerA, "Island", 1);
        //
        // Bonecrusher Giant ({2}{R}, 4/3) // Stomp ({1}{R}, Instant -- Adventure)
        addCard(Zone.HAND, playerB, "Bonecrusher Giant");
        addCard(Zone.BATTLEFIELD, playerB, "Mountain", 2);
        addCard(Zone.BATTLEFIELD, playerB, "Wastes", 2);

        castSpell(2, PhaseStep.PRECOMBAT_MAIN, playerB, "Stomp", playerA);
        castSpell(2, PhaseStep.PRECOMBAT_MAIN, playerA, "Aang, Swift Savior", null, "Stomp");
        addTarget(playerA, "Stomp"); // airbend Stomp on the stack
        waitStackResolved(2, PhaseStep.PRECOMBAT_MAIN);

        castSpell(2, PhaseStep.PRECOMBAT_MAIN, playerB, "Bonecrusher Giant");

        setStrictChooseMode(true);
        setStopAt(2, PhaseStep.BEGIN_COMBAT);
        execute();

        assertPermanentCount(playerB, "Bonecrusher Giant", 1);
        assertLife(playerA, 20);
        assertExileCount(playerB, 0);
        assertTappedCount("Wastes", true, 2);
    }

    @Test
    public void test_AirbendOmenCreature_CastOmenHalfForTwo_SaguWildling() {
        // Sagu Wildling:
        // Casting a card as an Omen isn't casting it for an alternative cost. Effects that allow
        // you to cast a spell for an alternative cost or without paying its mana cost may allow
        // you to apply those to the Omen.
        // (2025-04-04)

        removeAllCardsFromLibrary(playerB);
        skipInitShuffling();

        // Airbend target nonland permanent.
        addCard(Zone.HAND, playerA, "Airbending Lesson"); // {2}{W}
        addCard(Zone.BATTLEFIELD, playerA, "Plains", 3);
        //
        // Sagu Wildling ({4}{G}, 3/3) // Roost Seek ({G}, Sorcery -- Omen: search your library for a basic land card, put it into your hand, then shuffle)
        addCard(Zone.BATTLEFIELD, playerB, "Sagu Wildling");
        addCard(Zone.BATTLEFIELD, playerB, "Wastes", 2);
        addCard(Zone.LIBRARY, playerB, "Forest", 2); // 1 for Turn 2 draw + 1 to search with Roost Seek

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Airbending Lesson", "Sagu Wildling");
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);

        castSpell(2, PhaseStep.PRECOMBAT_MAIN, playerB, "Roost Seek");
        addTarget(playerB, "Forest"); // basic land to find

        setStrictChooseMode(true);
        setStopAt(2, PhaseStep.BEGIN_COMBAT);
        execute();

        assertHandCount(playerB, "Forest", 1 + 1); // Turn 2 draw + Roost Seek
        assertLibraryCount(playerB, "Sagu Wildling", 1); // shuffled into library as Omen resolved
        assertExileCount(playerB, 0);
        assertTappedCount("Wastes", true, 2);
    }

    @Test
    public void test_AirbendOmenSpell_CastCreatureHalfForTwo_SaguWildling() {
        removeAllCardsFromLibrary(playerB);
        skipInitShuffling();

        // Flash; When Aang enters, airbend up to one other target creature or spell.
        addCard(Zone.HAND, playerA, "Aang, Swift Savior"); // {1}{W}{U}, 2/3
        addCard(Zone.BATTLEFIELD, playerA, "Plains", 2);
        addCard(Zone.BATTLEFIELD, playerA, "Island", 1);
        //
        // Sagu Wildling ({4}{G}, 3/3; When this creature enters, you gain 3 life) // Roost Seek ({G}, Sorcery -- Omen)
        addCard(Zone.HAND, playerB, "Sagu Wildling");
        addCard(Zone.BATTLEFIELD, playerB, "Forest", 1);
        addCard(Zone.BATTLEFIELD, playerB, "Wastes", 2);
        addCard(Zone.LIBRARY, playerB, "Plains", 1); // Turn 2 draw

        castSpell(2, PhaseStep.PRECOMBAT_MAIN, playerB, "Roost Seek");
        castSpell(2, PhaseStep.PRECOMBAT_MAIN, playerA, "Aang, Swift Savior", null, "Roost Seek");
        addTarget(playerA, "Roost Seek"); // airbend Roost Seek on the stack
        waitStackResolved(2, PhaseStep.PRECOMBAT_MAIN);

        castSpell(2, PhaseStep.PRECOMBAT_MAIN, playerB, "Sagu Wildling");

        setStrictChooseMode(true);
        setStopAt(2, PhaseStep.BEGIN_COMBAT);
        execute();

        assertPermanentCount(playerB, "Sagu Wildling", 1);
        assertLife(playerB, 20 + 3);
        assertExileCount(playerB, 0);
        assertTappedCount("Wastes", true, 2);
    }

    @Test
    public void test_AirbendSplitSpell_CastOtherHalfForTwo_FireIce() {
        // Flash; When Aang enters, airbend up to one other target creature or spell.
        addCard(Zone.HAND, playerA, "Aang, Swift Savior"); // {1}{W}{U}, 2/3
        addCard(Zone.BATTLEFIELD, playerA, "Plains", 2);
        addCard(Zone.BATTLEFIELD, playerA, "Island", 1);
        //
        // Fire ({1}{R}: deals 2 damage divided) // Ice ({1}{U}: tap target permanent, draw a card)
        addCard(Zone.HAND, playerB, "Fire // Ice");
        addCard(Zone.BATTLEFIELD, playerB, "Mountain", 2);
        addCard(Zone.BATTLEFIELD, playerB, "Wastes", 2);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerB, "Fire");
        addTargetAmount(playerB, playerA, 2); // 2 damage to playerA
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Aang, Swift Savior", null, "Fire");
        addTarget(playerA, "Fire"); // airbend Fire on the stack
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerB, "Ice", "Aang, Swift Savior");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertTapped("Aang, Swift Savior", true);
        assertHandCount(playerB, 1); // drew from Ice
        assertGraveyardCount(playerB, "Fire // Ice", 1);
        assertTappedCount("Wastes", true, 2);
    }

    @Test
    public void test_AirbendRoomPermanent_CastOtherDoorForTwo_BottomlessPoolLockerRoom() {
        // Airbend target nonland permanent.
        addCard(Zone.HAND, playerA, "Airbending Lesson"); // {2}{W}
        addCard(Zone.BATTLEFIELD, playerA, "Plains", 3);
        //
        // Bottomless Pool ({U}: return up to one target creature to its owner's hand) // Locker Room ({4}{U})
        addCard(Zone.HAND, playerB, "Bottomless Pool // Locker Room");
        addCard(Zone.BATTLEFIELD, playerB, "Island", 1);
        addCard(Zone.BATTLEFIELD, playerB, "Wastes", 1);

        castSpell(2, PhaseStep.PRECOMBAT_MAIN, playerB, "Bottomless Pool");
        addTarget(playerB, TestPlayer.TARGET_SKIP); // unlock trigger: return up to one target creature
        waitStackResolved(2, PhaseStep.PRECOMBAT_MAIN);

        castSpell(3, PhaseStep.PRECOMBAT_MAIN, playerA, "Airbending Lesson", "Bottomless Pool");
        waitStackResolved(3, PhaseStep.PRECOMBAT_MAIN);

        castSpell(4, PhaseStep.PRECOMBAT_MAIN, playerB, "Locker Room");

        setStrictChooseMode(true);
        setStopAt(4, PhaseStep.BEGIN_COMBAT);
        execute();

        assertPermanentCount(playerB, "Locker Room", 1);
        assertExileCount(playerB, 0);
        assertTappedCount("Island", true, 1);
        assertTappedCount("Wastes", true, 1);
    }

    @Test
    public void test_AirbendRoomSpell_CastOtherDoorForTwo_BottomlessPoolLockerRoom() {
        // Flash; When Aang enters, airbend up to one other target creature or spell.
        addCard(Zone.HAND, playerA, "Aang, Swift Savior"); // {1}{W}{U}, 2/3
        addCard(Zone.BATTLEFIELD, playerA, "Plains", 2);
        addCard(Zone.BATTLEFIELD, playerA, "Island", 1);
        //
        // Bottomless Pool ({U}) // Locker Room ({4}{U})
        addCard(Zone.HAND, playerB, "Bottomless Pool // Locker Room");
        addCard(Zone.BATTLEFIELD, playerB, "Island", 1);
        addCard(Zone.BATTLEFIELD, playerB, "Wastes", 2);

        castSpell(2, PhaseStep.PRECOMBAT_MAIN, playerB, "Bottomless Pool");
        castSpell(2, PhaseStep.PRECOMBAT_MAIN, playerA, "Aang, Swift Savior", null, "Bottomless Pool");
        addTarget(playerA, "Bottomless Pool"); // airbend Bottomless Pool on the stack
        waitStackResolved(2, PhaseStep.PRECOMBAT_MAIN);

        castSpell(2, PhaseStep.PRECOMBAT_MAIN, playerB, "Locker Room");

        setStrictChooseMode(true);
        setStopAt(2, PhaseStep.BEGIN_COMBAT);
        execute();

        assertPermanentCount(playerB, "Locker Room", 1);
        assertExileCount(playerB, 0);
        assertTappedCount("Wastes", true, 2);
    }

    @Test
    public void test_AirbendLandAndMdfcLandHalf_CannotPlayLandFromExile() {
        // Aang, Swift Savior:
        // Lands exiled this way cannot be played from exile. (Lands that were animated by
        // earthbend will be returned to the battlefield tapped when they're exiled.)
        // (2025-10-02)

        // Airbend target nonland permanent.
        addCard(Zone.HAND, playerA, "Airbending Lesson"); // {2}{W}
        addCard(Zone.BATTLEFIELD, playerA, "Plains", 3);
        //
        // Choose one -- Destroy target attacking creature; or Airbend target creature you control.
        addCard(Zone.HAND, playerB, "Airbender's Reversal"); // {1}{W}
        addCard(Zone.BATTLEFIELD, playerB, "Plains", 2);
        // {1}: Mutavault becomes a 2/2 creature with all creature types until end of turn. It's still a land.
        addCard(Zone.BATTLEFIELD, playerB, "Mutavault");
        addCard(Zone.BATTLEFIELD, playerB, "Wastes", 2);
        // Kazandu Mammoth ({1}{G}{G}, 3/3) // Kazandu Valley (Land)
        addCard(Zone.BATTLEFIELD, playerB, "Kazandu Mammoth");

        activateAbility(2, PhaseStep.PRECOMBAT_MAIN, playerB, "{1}: {this} becomes");
        waitStackResolved(2, PhaseStep.PRECOMBAT_MAIN);

        castSpell(2, PhaseStep.PRECOMBAT_MAIN, playerB, "Airbender's Reversal");
        setModeChoice(playerB, "2"); // airbend target creature you control
        addTarget(playerB, "Mutavault");
        waitStackResolved(2, PhaseStep.PRECOMBAT_MAIN);

        castSpell(3, PhaseStep.PRECOMBAT_MAIN, playerA, "Airbending Lesson", "Kazandu Mammoth");
        waitStackResolved(3, PhaseStep.PRECOMBAT_MAIN);

        checkPlayableAbility("cannot play Mutavault from exile", 4, PhaseStep.PRECOMBAT_MAIN, playerB, "Play Mutavault", false);
        checkPlayableAbility("cannot play Kazandu Valley from exile", 4, PhaseStep.PRECOMBAT_MAIN, playerB, "Play Kazandu Valley", false);
        checkPlayableAbility("can cast Kazandu Mammoth spell face for {2}", 4, PhaseStep.PRECOMBAT_MAIN, playerB, "Cast Kazandu Mammoth", true);
        castSpell(4, PhaseStep.PRECOMBAT_MAIN, playerB, "Kazandu Mammoth");

        setStrictChooseMode(true);
        setStopAt(4, PhaseStep.BEGIN_COMBAT);
        execute();

        assertExileCount(playerB, "Mutavault", 1);
        assertExileCount(playerB, "Kazandu Mammoth", 0);
        assertPermanentCount(playerB, "Kazandu Mammoth", 1);
    }

    @Test
    public void test_AirbendMutatedPermanent_CastBothComponentCardsForTwo_DreamtailHeron() {
        // Airbend target nonland permanent.
        addCard(Zone.HAND, playerA, "Airbending Lesson"); // {2}{W}
        addCard(Zone.BATTLEFIELD, playerA, "Plains", 3);
        //
        // Mutate {3}{U}; Whenever this creature mutates, draw a card.
        addCard(Zone.HAND, playerB, "Dreamtail Heron"); // {4}{U}, 3/4
        addCard(Zone.BATTLEFIELD, playerB, "Island", 4);
        addCard(Zone.BATTLEFIELD, playerB, "Grizzly Bears"); // 2/2

        castSpell(2, PhaseStep.PRECOMBAT_MAIN, playerB, "Dreamtail Heron using Mutate", "Grizzly Bears");
        setChoice(playerB, false); // put Dreamtail Heron on top
        waitStackResolved(2, PhaseStep.PRECOMBAT_MAIN);

        castSpell(3, PhaseStep.PRECOMBAT_MAIN, playerA, "Airbending Lesson", "Dreamtail Heron");
        waitStackResolved(3, PhaseStep.PRECOMBAT_MAIN);

        castSpell(4, PhaseStep.PRECOMBAT_MAIN, playerB, "Dreamtail Heron");
        waitStackResolved(4, PhaseStep.PRECOMBAT_MAIN);
        castSpell(4, PhaseStep.PRECOMBAT_MAIN, playerB, "Grizzly Bears");

        setStrictChooseMode(true);
        setStopAt(4, PhaseStep.BEGIN_COMBAT);
        execute();

        assertPermanentCount(playerB, "Dreamtail Heron", 1);
        assertPermanentCount(playerB, "Grizzly Bears", 1);
        assertExileCount(playerB, 0);
        assertTappedCount("Island", true, 4);
    }

    @Test
    public void test_AirbendMutatedToken_CastMutatedCardForTwo_DreamtailHeron() {
        // Airbend target nonland permanent.
        addCard(Zone.HAND, playerA, "Airbending Lesson"); // {2}{W}
        addCard(Zone.BATTLEFIELD, playerA, "Plains", 3);
        //
        // Create two 1/1 white Soldier creature tokens.
        addCard(Zone.HAND, playerB, "Raise the Alarm"); // {1}{W}
        addCard(Zone.BATTLEFIELD, playerB, "Plains", 2);
        // Mutate {3}{U}; Whenever this creature mutates, draw a card.
        addCard(Zone.HAND, playerB, "Dreamtail Heron"); // {4}{U}, 3/4
        addCard(Zone.BATTLEFIELD, playerB, "Island", 4);

        castSpell(2, PhaseStep.PRECOMBAT_MAIN, playerB, "Raise the Alarm");
        waitStackResolved(2, PhaseStep.PRECOMBAT_MAIN);
        castSpell(2, PhaseStep.PRECOMBAT_MAIN, playerB, "Dreamtail Heron using Mutate", "Soldier Token");
        setChoice(playerB, false); // put Dreamtail Heron on top
        waitStackResolved(2, PhaseStep.PRECOMBAT_MAIN);

        castSpell(3, PhaseStep.PRECOMBAT_MAIN, playerA, "Airbending Lesson", "Dreamtail Heron");
        waitStackResolved(3, PhaseStep.PRECOMBAT_MAIN);

        castSpell(4, PhaseStep.PRECOMBAT_MAIN, playerB, "Dreamtail Heron");

        setStrictChooseMode(true);
        setStopAt(4, PhaseStep.BEGIN_COMBAT);
        execute();

        assertPermanentCount(playerB, "Dreamtail Heron", 1);
        assertPermanentCount(playerB, "Soldier Token", 1);
        assertExileCount(playerB, 0);
    }

    @Test
    public void test_AirbendMeldPermanent_CastBothHalvesForTwo_Brisela() {
        // When Aang enters, airbend another target creature.
        addCard(Zone.HAND, playerA, "Aang, Airbending Master"); // {4}{W}, 4/4 (MV 5 bypasses Brisela lock)
        addCard(Zone.BATTLEFIELD, playerA, "Plains", 5);
        //
        // At the beginning of your end step, if you both own and control Gisela and Bruna, exile them, then meld them into Brisela, Voice of Nightmares.
        addCard(Zone.BATTLEFIELD, playerB, "Gisela, the Broken Blade"); // {2}{W}{W}, 4/3
        addCard(Zone.BATTLEFIELD, playerB, "Bruna, the Fading Light"); // {5}{W}{W}, 5/7
        addCard(Zone.BATTLEFIELD, playerB, "Wastes", 4);

        // Turn 2 end step: Gisela and Bruna meld into Brisela, Voice of Nightmares
        setChoice(playerB, "Bruna, the Fading Light");

        castSpell(3, PhaseStep.PRECOMBAT_MAIN, playerA, "Aang, Airbending Master");
        addTarget(playerA, "Brisela, Voice of Nightmares"); // airbend melded permanent
        waitStackResolved(3, PhaseStep.PRECOMBAT_MAIN);

        castSpell(4, PhaseStep.PRECOMBAT_MAIN, playerB, "Bruna, the Fading Light");
        waitStackResolved(4, PhaseStep.PRECOMBAT_MAIN);
        castSpell(4, PhaseStep.PRECOMBAT_MAIN, playerB, "Gisela, the Broken Blade");

        setStrictChooseMode(true);
        setStopAt(4, PhaseStep.BEGIN_COMBAT);
        execute();

        assertPermanentCount(playerB, "Bruna, the Fading Light", 1);
        assertPermanentCount(playerB, "Gisela, the Broken Blade", 1);
        assertExileCount(playerB, 0);
        assertTappedCount("Wastes", true, 4);
    }

    @Test
    public void test_AirbendAlternativeCostNotAllowed_EvokeFury() {
        // Aang, Swift Savior:
        // Since you are using an alternative cost to cast a spell from exile this way, you can't
        // pay any other alternative costs. You can, however, pay additional costs, such as kicker
        // costs. If the card has any mandatory additional costs, you must pay those.
        // (2025-10-02)

        // Airbend target nonland permanent.
        addCard(Zone.HAND, playerA, "Airbending Lesson"); // {2}{W}
        addCard(Zone.BATTLEFIELD, playerA, "Plains", 3);
        //
        // When this creature enters, it deals 4 damage divided as you choose among any number of target creatures and/or planeswalkers.
        // Evoke -- Exile a red card from your hand.
        addCard(Zone.BATTLEFIELD, playerB, "Fury"); // {3}{R}{R}, 3/3
        addCard(Zone.HAND, playerB, "Lightning Bolt"); // red card for Evoke
        addCard(Zone.BATTLEFIELD, playerB, "Wastes", 1);
        addCard(Zone.HAND, playerB, "Wastes", 1);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Airbending Lesson", "Fury");
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);

        // Cannot cast using Evoke with only 1 mana
        checkPlayableAbility("cannot cast airbended Fury using Evoke", 2, PhaseStep.PRECOMBAT_MAIN, playerB, "Cast Fury", false);

        // Once 2 mana is available, casts for {2} without offering Evoke and stays on battlefield
        playLand(2, PhaseStep.PRECOMBAT_MAIN, playerB, "Wastes");
        checkPlayableAbility("can cast airbended Fury for {2}", 2, PhaseStep.PRECOMBAT_MAIN, playerB, "Cast Fury", true);
        castSpell(2, PhaseStep.PRECOMBAT_MAIN, playerB, "Fury");
        addTarget(playerB, TestPlayer.TARGET_SKIP); // ETB trigger: 4 damage divided

        setStrictChooseMode(true);
        setStopAt(2, PhaseStep.BEGIN_COMBAT);
        execute();

        assertPermanentCount(playerB, "Fury", 1);
        assertHandCount(playerB, "Lightning Bolt", 1);
        assertTappedCount("Wastes", true, 2);
    }

    @Test
    public void test_AirbendAlternativeCostNotAllowed_FistOfSuns() {
        // Aang, Swift Savior:
        // Since you are using an alternative cost to cast a spell from exile this way, you can't
        // pay any other alternative costs. You can, however, pay additional costs, such as kicker
        // costs. If the card has any mandatory additional costs, you must pay those.
        // (2025-10-02)

        // Airbend target nonland permanent.
        addCard(Zone.HAND, playerA, "Airbending Lesson"); // {2}{W}
        addCard(Zone.BATTLEFIELD, playerA, "Plains", 3);
        //
        // You may pay {W}{U}{B}{R}{G} rather than pay the mana cost for spells you cast.
        addCard(Zone.BATTLEFIELD, playerB, "Fist of Suns");
        addCard(Zone.BATTLEFIELD, playerB, "Grizzly Bears"); // {1}{G}, 2/2
        addCard(Zone.HAND, playerB, "Alpha Tyrranax"); // {4}{G}{G}, 6/5
        addCard(Zone.BATTLEFIELD, playerB, "Wastes", 2);
        addCard(Zone.BATTLEFIELD, playerB, "Plains", 1);
        addCard(Zone.BATTLEFIELD, playerB, "Island", 1);
        addCard(Zone.BATTLEFIELD, playerB, "Swamp", 1);
        addCard(Zone.BATTLEFIELD, playerB, "Mountain", 1);
        addCard(Zone.BATTLEFIELD, playerB, "Forest", 1);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Airbending Lesson", "Grizzly Bears");
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);

        // Airbended Grizzly Bears must not offer Fist of Suns; pays {2}
        activateManaAbility(2, PhaseStep.PRECOMBAT_MAIN, playerB, "{T}: Add {C}", 2);
        castSpell(2, PhaseStep.PRECOMBAT_MAIN, playerB, "Grizzly Bears");
        waitStackResolved(2, PhaseStep.PRECOMBAT_MAIN);

        // Alpha Tyrranax from hand still uses Fist of Suns ({W}{U}{B}{R}{G})
        castSpell(2, PhaseStep.PRECOMBAT_MAIN, playerB, "Alpha Tyrranax");
        setChoice(playerB, "Cast with alternative cost: {W}{U}{B}{R}{G}");

        setStrictChooseMode(true);
        setStopAt(2, PhaseStep.BEGIN_COMBAT);
        execute();

        assertPermanentCount(playerB, "Grizzly Bears", 1);
        assertPermanentCount(playerB, "Alpha Tyrranax", 1);
        assertExileCount(playerB, 0);
        assertTappedCount("Wastes", true, 2);
    }

    @Test
    public void test_AirbendAlternativeCostNotAllowed_OverloadCyclonicRift() {
        // Aang, Swift Savior:
        // Since you are using an alternative cost to cast a spell from exile this way, you can't
        // pay any other alternative costs. You can, however, pay additional costs, such as kicker
        // costs. If the card has any mandatory additional costs, you must pay those.
        // (2025-10-02)

        // Flash; When Aang enters, airbend up to one other target creature or spell.
        addCard(Zone.HAND, playerA, "Aang, Swift Savior"); // {1}{W}{U}, 2/3
        addCard(Zone.BATTLEFIELD, playerA, "Plains", 2);
        addCard(Zone.BATTLEFIELD, playerA, "Island", 1);
        addCard(Zone.BATTLEFIELD, playerA, "Grizzly Bears"); // 2/2
        //
        // Return target nonland permanent you don't control to its owner's hand. Overload {6}{U}
        addCard(Zone.HAND, playerB, "Cyclonic Rift"); // {1}{U}
        addCard(Zone.BATTLEFIELD, playerB, "Island", 7);

        castSpell(2, PhaseStep.PRECOMBAT_MAIN, playerB, "Cyclonic Rift", "Grizzly Bears");
        castSpell(2, PhaseStep.PRECOMBAT_MAIN, playerA, "Aang, Swift Savior", null, "Cyclonic Rift");
        addTarget(playerA, "Cyclonic Rift"); // airbend Cyclonic Rift on the stack
        waitStackResolved(2, PhaseStep.PRECOMBAT_MAIN);

        checkPlayableAbility("cannot cast airbended Cyclonic Rift with Overload", 4, PhaseStep.PRECOMBAT_MAIN, playerB, "Cast Cyclonic Rift with overload", false);
        checkPlayableAbility("can cast airbended Cyclonic Rift for {2}", 4, PhaseStep.PRECOMBAT_MAIN, playerB, "Cast Cyclonic Rift", true);
        castSpell(4, PhaseStep.PRECOMBAT_MAIN, playerB, "Cyclonic Rift", "Grizzly Bears");

        setStrictChooseMode(true);
        setStopAt(4, PhaseStep.BEGIN_COMBAT);
        execute();

        assertExileCount(playerB, "Cyclonic Rift", 0);
        assertGraveyardCount(playerB, "Cyclonic Rift", 1);
        assertHandCount(playerA, "Grizzly Bears", 1);
        assertPermanentCount(playerA, "Aang, Swift Savior", 1); // not overloaded
        assertTappedCount("Island", true, 2);
    }

    @Test
    public void test_AirbendOriginalManaCostNotAllowed_Ornithopter() {
        // Airbend target nonland permanent.
        addCard(Zone.HAND, playerA, "Airbending Lesson"); // {2}{W}
        addCard(Zone.BATTLEFIELD, playerA, "Plains", 3);
        //
        addCard(Zone.BATTLEFIELD, playerB, "Ornithopter"); // {0}, 0/2
        addCard(Zone.BATTLEFIELD, playerB, "Wastes", 1);
        addCard(Zone.HAND, playerB, "Wastes", 1);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Airbending Lesson", "Ornithopter");
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);

        checkPlayableAbility("cannot cast airbended Ornithopter for {0} with 1 mana", 2, PhaseStep.PRECOMBAT_MAIN, playerB, "Cast Ornithopter", false);

        playLand(2, PhaseStep.PRECOMBAT_MAIN, playerB, "Wastes");
        checkPlayableAbility("can cast airbended Ornithopter for {2}", 2, PhaseStep.PRECOMBAT_MAIN, playerB, "Cast Ornithopter", true);
        castSpell(2, PhaseStep.PRECOMBAT_MAIN, playerB, "Ornithopter");

        setStrictChooseMode(true);
        setStopAt(2, PhaseStep.BEGIN_COMBAT);
        execute();

        assertPermanentCount(playerB, "Ornithopter", 1);
        assertExileCount(playerB, "Ornithopter", 0);
        assertTappedCount("Wastes", true, 2);
    }

    @Test
    public void test_AirbendOriginalManaCostNotAllowed_LightningBoltWithOneMana() {
        // Flash; When Aang enters, airbend up to one other target creature or spell.
        addCard(Zone.HAND, playerA, "Aang, Swift Savior"); // {1}{W}{U}, 2/3
        addCard(Zone.BATTLEFIELD, playerA, "Plains", 2);
        addCard(Zone.BATTLEFIELD, playerA, "Island", 1);
        //
        // Lightning Bolt deals 3 damage to any target.
        addCard(Zone.HAND, playerB, "Lightning Bolt"); // {R}
        addCard(Zone.BATTLEFIELD, playerB, "Mountain", 1);
        addCard(Zone.HAND, playerB, "Wastes", 1);

        castSpell(2, PhaseStep.PRECOMBAT_MAIN, playerB, "Lightning Bolt", playerA);
        castSpell(2, PhaseStep.PRECOMBAT_MAIN, playerA, "Aang, Swift Savior", null, "Lightning Bolt");
        addTarget(playerA, "Lightning Bolt"); // airbend Lightning Bolt on the stack
        waitStackResolved(2, PhaseStep.PRECOMBAT_MAIN);

        checkPlayableAbility("cannot cast airbended Lightning Bolt with only 1 mana", 4, PhaseStep.PRECOMBAT_MAIN, playerB, "Cast Lightning Bolt", false);

        playLand(4, PhaseStep.PRECOMBAT_MAIN, playerB, "Wastes");
        checkPlayableAbility("can cast airbended Lightning Bolt for {2}", 4, PhaseStep.PRECOMBAT_MAIN, playerB, "Cast Lightning Bolt", true);
        castSpell(4, PhaseStep.PRECOMBAT_MAIN, playerB, "Lightning Bolt", playerA);

        setStrictChooseMode(true);
        setStopAt(4, PhaseStep.BEGIN_COMBAT);
        execute();

        assertLife(playerA, 20 - 3);
        assertGraveyardCount(playerB, "Lightning Bolt", 1);
        assertExileCount(playerB, "Lightning Bolt", 0);
        assertTappedCount("Mountain", true, 1);
        assertTappedCount("Wastes", true, 1);
    }

    @Test
    public void test_AirbendCostIncreaseAppliesToTwo_ThaliaGuardianOfThraben() {
        // Flash; When Aang enters, airbend up to one other target creature or spell.
        addCard(Zone.HAND, playerA, "Aang, Swift Savior"); // {1}{W}{U}, 2/3
        addCard(Zone.BATTLEFIELD, playerA, "Plains", 2);
        addCard(Zone.BATTLEFIELD, playerA, "Island", 1);
        // Noncreature spells cost {1} more to cast.
        addCard(Zone.BATTLEFIELD, playerA, "Thalia, Guardian of Thraben"); // 2/1
        //
        // Lightning Bolt deals 3 damage to any target.
        addCard(Zone.HAND, playerB, "Lightning Bolt"); // {R}
        addCard(Zone.BATTLEFIELD, playerB, "Mountain", 2); // pays {1}{R} with Thalia
        addCard(Zone.HAND, playerB, "Wastes");

        castSpell(2, PhaseStep.PRECOMBAT_MAIN, playerB, "Lightning Bolt", playerA);
        castSpell(2, PhaseStep.PRECOMBAT_MAIN, playerA, "Aang, Swift Savior", null, "Lightning Bolt");
        addTarget(playerA, "Lightning Bolt"); // airbend Lightning Bolt on the stack
        waitStackResolved(2, PhaseStep.PRECOMBAT_MAIN);

        // With 2 Mountains and Thalia (+{1} -> total {3}), not playable until playing a 3rd land
        checkPlayableAbility("cannot cast airbended Bolt for {2} with Thalia", 4, PhaseStep.PRECOMBAT_MAIN, playerB, "Cast Lightning Bolt", false);
        playLand(4, PhaseStep.PRECOMBAT_MAIN, playerB, "Wastes");
        checkPlayableAbility("can cast airbended Bolt for {3} after playing Wastes", 4, PhaseStep.PRECOMBAT_MAIN, playerB, "Cast Lightning Bolt", true);
        castSpell(4, PhaseStep.PRECOMBAT_MAIN, playerB, "Lightning Bolt", playerA);

        setStrictChooseMode(true);
        setStopAt(4, PhaseStep.BEGIN_COMBAT);
        execute();

        assertLife(playerA, 20 - 3);
        assertTappedCount("Mountain", true, 2);
        assertTappedCount("Wastes", true, 1);
    }

    @Test
    public void test_AirbendNoManaCostSpell_CastForTwo_LivingEnd() {
        // Aang, Swift Savior:
        // To airbend one or more permanents and/or spells means to exile each of those objects.
        // For each card exiled this way, for as long as it's exiled, its owner may cast it from
        // exile by paying {2} rather than paying its mana cost.
        // (2025-10-02)

        skipInitShuffling();

        // Flash; When Aang enters, airbend up to one other target creature or spell.
        addCard(Zone.HAND, playerA, "Aang, Swift Savior"); // {1}{W}{U}, 2/3
        addCard(Zone.BATTLEFIELD, playerA, "Plains", 2);
        addCard(Zone.BATTLEFIELD, playerA, "Island", 1);
        //
        // Cascade
        addCard(Zone.HAND, playerB, "Violent Outburst"); // {1}{R}{G}
        addCard(Zone.BATTLEFIELD, playerB, "Mountain", 2);
        addCard(Zone.BATTLEFIELD, playerB, "Forest", 1);
        addCard(Zone.BATTLEFIELD, playerB, "Wastes", 2);
        // Each player exiles all creature cards from their graveyard, then sacrifices all creatures they control, then puts all cards they exiled this way onto the battlefield.
        addCard(Zone.LIBRARY, playerB, "Living End"); // no mana cost
        addCard(Zone.GRAVEYARD, playerB, "Grizzly Bears"); // 2/2

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerB, "Violent Outburst");
        setChoice(playerB, true); // cast Living End via Cascade
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Aang, Swift Savior", null, "Living End");
        addTarget(playerA, "Living End"); // airbend Living End on the stack
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);

        castSpell(2, PhaseStep.PRECOMBAT_MAIN, playerB, "Living End");

        setStrictChooseMode(true);
        setStopAt(2, PhaseStep.BEGIN_COMBAT);
        execute();

        assertPermanentCount(playerB, "Grizzly Bears", 1);
        assertPermanentCount(playerA, "Aang, Swift Savior", 0); // sacrificed by Living End
        assertGraveyardCount(playerB, "Living End", 1);
        assertExileCount(playerB, "Living End", 0);
    }

    @Test
    public void test_AirbendMandatoryAdditionalCost_Fling() {
        // Aang, Swift Savior:
        // Since you are using an alternative cost to cast a spell from exile this way, you can't
        // pay any other alternative costs. You can, however, pay additional costs, such as kicker
        // costs. If the card has any mandatory additional costs, you must pay those.
        // (2025-10-02)

        // Flash; When Aang enters, airbend up to one other target creature or spell.
        addCard(Zone.HAND, playerA, "Aang, Swift Savior"); // {1}{W}{U}, 2/3
        addCard(Zone.BATTLEFIELD, playerA, "Plains", 2);
        addCard(Zone.BATTLEFIELD, playerA, "Island", 1);
        //
        // As an additional cost to cast this spell, sacrifice a creature. Fling deals damage equal to the sacrificed creature's power to any target.
        addCard(Zone.HAND, playerB, "Fling"); // {1}{R}
        addCard(Zone.BATTLEFIELD, playerB, "Mountain", 2);
        addCard(Zone.BATTLEFIELD, playerB, "Wastes", 2);
        addCard(Zone.BATTLEFIELD, playerB, "Grizzly Bears", 1); // 2/2, sacrificed on first cast
        addCard(Zone.HAND, playerB, "Llanowar Elves"); // {G}, 1/1, played later to satisfy mandatory sacrifice
        addCard(Zone.BATTLEFIELD, playerB, "Forest", 1);

        activateManaAbility(2, PhaseStep.PRECOMBAT_MAIN, playerB, "{T}: Add {R}", 2);
        castSpell(2, PhaseStep.PRECOMBAT_MAIN, playerB, "Fling", playerA);
        setChoice(playerB, "Grizzly Bears"); // sacrifice Grizzly Bears
        castSpell(2, PhaseStep.PRECOMBAT_MAIN, playerA, "Aang, Swift Savior", null, "Fling");
        addTarget(playerA, "Fling"); // airbend Fling on the stack
        waitStackResolved(2, PhaseStep.PRECOMBAT_MAIN);

        checkPlayableAbility("cannot cast Fling without a creature to sacrifice", 2, PhaseStep.PRECOMBAT_MAIN, playerB, "Cast Fling", false);

        castSpell(2, PhaseStep.PRECOMBAT_MAIN, playerB, "Llanowar Elves");
        waitStackResolved(2, PhaseStep.PRECOMBAT_MAIN);
        checkPlayableAbility("can cast Fling after playing a creature to sacrifice", 2, PhaseStep.PRECOMBAT_MAIN, playerB, "Cast Fling", true);
        castSpell(2, PhaseStep.PRECOMBAT_MAIN, playerB, "Fling", playerA);
        setChoice(playerB, "Llanowar Elves"); // sacrifice Llanowar Elves

        setStrictChooseMode(true);
        setStopAt(2, PhaseStep.BEGIN_COMBAT);
        execute();

        assertLife(playerA, 20 - 1);
        assertGraveyardCount(playerB, "Fling", 1);
        assertGraveyardCount(playerB, "Llanowar Elves", 1);
        assertTappedCount("Wastes", true, 2);
    }

    @Test
    public void test_AirbendOptionalAdditionalCost_KickerIntoTheRoil() {
        // Aang, Swift Savior:
        // Since you are using an alternative cost to cast a spell from exile this way, you can't
        // pay any other alternative costs. You can, however, pay additional costs, such as kicker
        // costs. If the card has any mandatory additional costs, you must pay those.
        // (2025-10-02)

        // Flash; When Aang enters, airbend up to one other target creature or spell.
        addCard(Zone.HAND, playerA, "Aang, Swift Savior"); // {1}{W}{U}, 2/3
        addCard(Zone.BATTLEFIELD, playerA, "Plains", 2);
        addCard(Zone.BATTLEFIELD, playerA, "Island", 1);
        addCard(Zone.BATTLEFIELD, playerA, "Grizzly Bears"); // 2/2
        //
        // Kicker {1}{U}; Return target nonland permanent to its owner's hand. If kicked, draw a card.
        addCard(Zone.HAND, playerB, "Into the Roil"); // {1}{U}
        addCard(Zone.BATTLEFIELD, playerB, "Island", 3);
        addCard(Zone.BATTLEFIELD, playerB, "Wastes", 3);

        castSpell(2, PhaseStep.PRECOMBAT_MAIN, playerB, "Into the Roil", "Grizzly Bears");
        setChoice(playerB, false); // don't kick first cast
        castSpell(2, PhaseStep.PRECOMBAT_MAIN, playerA, "Aang, Swift Savior", null, "Into the Roil");
        addTarget(playerA, "Into the Roil"); // airbend Into the Roil on the stack
        waitStackResolved(2, PhaseStep.PRECOMBAT_MAIN);

        castSpell(2, PhaseStep.PRECOMBAT_MAIN, playerB, "Into the Roil", "Grizzly Bears");
        setChoice(playerB, true); // pay Kicker {1}{U} on top of {2}

        setStrictChooseMode(true);
        setStopAt(2, PhaseStep.BEGIN_COMBAT);
        execute();

        assertHandCount(playerA, "Grizzly Bears", 1);
        assertHandCount(playerB, 1 + 1); // Turn 2 draw + Kicker draw
        assertGraveyardCount(playerB, "Into the Roil", 1);
    }

    @Test
    public void test_AirbendXSpellMustBeZero_Blaze() {
        // Aang, Swift Savior:
        // If the spell you cast has {X} in its mana cost, you must choose 0 as the value of X.
        // (2025-10-02)

        // Flash; When Aang enters, airbend up to one other target creature or spell.
        addCard(Zone.HAND, playerA, "Aang, Swift Savior"); // {1}{W}{U}, 2/3
        addCard(Zone.BATTLEFIELD, playerA, "Plains", 2);
        addCard(Zone.BATTLEFIELD, playerA, "Island", 1);
        //
        // Blaze deals X damage to any target.
        addCard(Zone.HAND, playerB, "Blaze"); // {X}{R}
        addCard(Zone.BATTLEFIELD, playerB, "Mountain", 4);
        addCard(Zone.BATTLEFIELD, playerB, "Wastes", 2);

        castSpell(2, PhaseStep.PRECOMBAT_MAIN, playerB, "Blaze", playerA);
        setChoice(playerB, "X=3");
        castSpell(2, PhaseStep.PRECOMBAT_MAIN, playerA, "Aang, Swift Savior", null, "Blaze");
        addTarget(playerA, "Blaze"); // airbend Blaze on the stack
        waitStackResolved(2, PhaseStep.PRECOMBAT_MAIN);

        castSpell(2, PhaseStep.PRECOMBAT_MAIN, playerB, "Blaze", playerA);

        setStrictChooseMode(true);
        setStopAt(2, PhaseStep.BEGIN_COMBAT);
        execute();

        assertLife(playerA, 20); // X must be 0
        assertGraveyardCount(playerB, "Blaze", 1);
        assertTappedCount("Wastes", true, 2);
    }

    @Test
    public void test_AirbendPreservesOwnExileCastAbility_SqueeTheImmortal() {
        // Airbend target nonland permanent.
        addCard(Zone.HAND, playerA, "Airbending Lesson"); // {2}{W}
        addCard(Zone.BATTLEFIELD, playerA, "Plains", 3);
        //
        // You may cast this card from your graveyard or from exile.
        addCard(Zone.BATTLEFIELD, playerB, "Squee, the Immortal"); // {1}{R}{R}, 2/1
        addCard(Zone.BATTLEFIELD, playerB, "Mountain", 3);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Airbending Lesson", "Squee, the Immortal");
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);

        // Player B can still cast Squee using Squee's own exile ability for {1}{R}{R}
        castSpell(2, PhaseStep.PRECOMBAT_MAIN, playerB, "Squee, the Immortal");
        setChoice(playerB, "Squee, the Immortal"); // cast via Squee's own ability

        setStrictChooseMode(true);
        setStopAt(2, PhaseStep.BEGIN_COMBAT);
        execute();

        assertPermanentCount(playerB, "Squee, the Immortal", 1);
        assertExileCount(playerB, 0);
        assertTappedCount("Mountain", true, 3);
    }

    @Test
    public void test_AirbendOptionWorksAlongsideOwnExileCastAbility_SqueeTheImmortal() {
        // Airbend target nonland permanent.
        addCard(Zone.HAND, playerA, "Airbending Lesson"); // {2}{W}
        addCard(Zone.BATTLEFIELD, playerA, "Plains", 3);
        //
        // You may cast this card from your graveyard or from exile.
        addCard(Zone.BATTLEFIELD, playerB, "Squee, the Immortal"); // {1}{R}{R}, 2/1
        addCard(Zone.BATTLEFIELD, playerB, "Wastes", 2); // cannot pay {1}{R}{R}, can pay {2}

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Airbending Lesson", "Squee, the Immortal");
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);

        // Player B casts Squee from exile using Airbend ({2})
        castSpell(2, PhaseStep.PRECOMBAT_MAIN, playerB, "Squee, the Immortal");
        setChoice(playerB, "Airbending Lesson"); // cast via Airbend alternative cost

        setStrictChooseMode(true);
        setStopAt(2, PhaseStep.BEGIN_COMBAT);
        execute();

        assertPermanentCount(playerB, "Squee, the Immortal", 1);
        assertExileCount(playerB, 0);
        assertTappedCount("Wastes", true, 2);
    }
}
