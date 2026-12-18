package org.mage.test.cards.single.who;

import mage.constants.PhaseStep;
import mage.constants.Zone;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestPlayerBase;

/**
 * @author muz, JayDi85
 */
public class RiverSongsDiaryTest extends CardTestPlayerBase {

    @Test
    public void test_SpellCastFromHand_ExiledAsItResolves() {
        // Imprint -- Whenever a player casts an instant or sorcery spell from their hand, exile it instead of putting
        // it into a graveyard as it resolves.
        addCard(Zone.BATTLEFIELD, playerA, "River Song's Diary");
        //
        // Lightning Bolt deals 3 damage to any target.
        addCard(Zone.HAND, playerA, "Lightning Bolt"); // {R}
        addCard(Zone.BATTLEFIELD, playerA, "Mountain");

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Lightning Bolt", playerB);

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertLife(playerB, 20 - 3);
        assertExileCount(playerA, "Lightning Bolt", 1);
        assertGraveyardCount(playerA, "Lightning Bolt", 0);
    }

    @Test
    public void test_OpponentSpellCastFromHand_ExiledAsItResolves() {
        // Imprint -- Whenever a player casts an instant or sorcery spell from their hand, exile it instead of putting
        // it into a graveyard as it resolves.
        addCard(Zone.BATTLEFIELD, playerB, "River Song's Diary");
        //
        // Lightning Bolt deals 3 damage to any target.
        addCard(Zone.HAND, playerA, "Lightning Bolt"); // {R}
        addCard(Zone.BATTLEFIELD, playerA, "Mountain");

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Lightning Bolt", playerB);

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertLife(playerB, 20 - 3);
        assertExileCount(playerA, "Lightning Bolt", 1);
        assertGraveyardCount(playerA, "Lightning Bolt", 0);
    }

    @Test
    public void test_SplitSpellCastFromHand_ExiledAsItResolves() {
        // Imprint -- Whenever a player casts an instant or sorcery spell from their hand, exile it instead of putting
        // it into a graveyard as it resolves.
        addCard(Zone.BATTLEFIELD, playerA, "River Song's Diary");
        //
        // Fire deals 2 damage divided as you choose among one or two targets.
        addCard(Zone.HAND, playerA, "Fire // Ice"); // {1}{R} // {1}{U}
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 2);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Fire", playerB);
        addTargetAmount(playerA, playerB, 2); // assign all 2 damage to playerB

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertLife(playerB, 20 - 2);
        assertExileCount(playerA, "Fire // Ice", 1);
        assertGraveyardCount(playerA, "Fire // Ice", 0);
    }

    @Test
    public void test_MdfcBackFaceSorceryCastFromHand_ExiledAsItResolves() {
        // Imprint -- Whenever a player casts an instant or sorcery spell from their hand, exile it instead of putting
        // it into a graveyard as it resolves.
        addCard(Zone.BATTLEFIELD, playerA, "River Song's Diary");
        //
        // Awaken the Blood Avatar: As an additional cost to cast this spell, you may sacrifice any number of
        // creatures. This spell costs {2} less to cast for each creature sacrificed this way. Each opponent
        // sacrifices a creature of their choice. Create a 3/6 black and red Avatar creature token with haste.
        addCard(Zone.HAND, playerA, "Extus, Oriq Overlord // Awaken the Blood Avatar"); // {6}{B}{R} back face
        addCard(Zone.BATTLEFIELD, playerA, "Swamp", 4);
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 4);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Awaken the Blood Avatar");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertPermanentCount(playerA, "Avatar Token", 1);
        assertExileCount(playerA, "Extus, Oriq Overlord", 1);
        assertGraveyardCount(playerA, "Extus, Oriq Overlord", 0);
    }

    @Test
    public void test_CounteredSpell_NotExiled() {
        // Imprint -- Whenever a player casts an instant or sorcery spell from their hand, exile it instead of putting
        // it into a graveyard as it resolves.
        addCard(Zone.BATTLEFIELD, playerA, "River Song's Diary");
        //
        // Lightning Bolt deals 3 damage to any target.
        addCard(Zone.HAND, playerA, "Lightning Bolt"); // {R}
        addCard(Zone.BATTLEFIELD, playerA, "Mountain");
        // Counter target spell.
        addCard(Zone.HAND, playerB, "Counterspell"); // {U}{U}
        addCard(Zone.BATTLEFIELD, playerB, "Island", 2);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Lightning Bolt", playerB);
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN, 1); // let Imprint resolve so the replacement effect is active
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerB, "Counterspell", "Lightning Bolt");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertLife(playerB, 20);
        assertExileCount(playerA, "Lightning Bolt", 0);
        assertGraveyardCount(playerA, "Lightning Bolt", 1);
        assertExileCount(playerB, "Counterspell", 1); // Counterspell resolved from hand, so it is exiled
        assertGraveyardCount(playerB, "Counterspell", 0);
    }

    @Test
    public void test_CreatureSpellCastFromHand_DoesNotTriggerImprint() {
        // Imprint -- Whenever a player casts an instant or sorcery spell from their hand, exile it instead of putting
        // it into a graveyard as it resolves.
        addCard(Zone.BATTLEFIELD, playerA, "River Song's Diary");
        //
        addCard(Zone.HAND, playerA, "Grizzly Bears"); // {1}{G} creature 2/2
        addCard(Zone.BATTLEFIELD, playerA, "Forest", 2);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Grizzly Bears");
        checkStackSize("creature spell does not trigger Imprint", 1, PhaseStep.PRECOMBAT_MAIN, playerA, 1);

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertPermanentCount(playerA, "Grizzly Bears", 1);
        assertExileCount(playerA, "Grizzly Bears", 0);
        assertGraveyardCount(playerA, "Grizzly Bears", 0);
    }

    @Test
    public void test_SpellCastFromLibrary_DoesNotTriggerImprintAndGoesToGraveyard() {
        // Imprint -- Whenever a player casts an instant or sorcery spell from their hand, exile it instead of putting
        // it into a graveyard as it resolves.
        addCard(Zone.BATTLEFIELD, playerA, "River Song's Diary");
        //
        // Play with the top card of your library revealed. You may play lands and cast spells from the top of your library.
        addCard(Zone.BATTLEFIELD, playerA, "Future Sight");
        // Lightning Bolt deals 3 damage to any target.
        addCard(Zone.LIBRARY, playerA, "Lightning Bolt"); // {R}
        addCard(Zone.BATTLEFIELD, playerA, "Mountain");

        skipInitShuffling();
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Lightning Bolt", playerB);
        checkStackSize("spell cast from library does not trigger Imprint", 1, PhaseStep.PRECOMBAT_MAIN, playerA, 1);

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertLife(playerB, 20 - 3);
        assertExileCount(playerA, "Lightning Bolt", 0);
        assertGraveyardCount(playerA, "Lightning Bolt", 1);
    }

    @Test
    public void test_UpkeepWithFewerThanFourExiled_DoesNotTrigger() {
        // Imprint -- Whenever a player casts an instant or sorcery spell from their hand, exile it instead of putting
        // it into a graveyard as it resolves.
        // At the beginning of your upkeep, if there are four or more cards exiled with this artifact, choose one of
        // them at random. You may cast it without paying its mana cost.
        addCard(Zone.BATTLEFIELD, playerA, "River Song's Diary");
        //
        // Lightning Bolt deals 3 damage to any target.
        addCard(Zone.HAND, playerA, "Lightning Bolt", 3); // {R} each
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 3);

        for (int i = 0; i < 3; i++) {
            castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Lightning Bolt", playerB);
            waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);
        }

        // Turn 3 upkeep: only 3 cards exiled, so intervening-if does not trigger and no cast prompt appears
        setStrictChooseMode(true);
        setStopAt(3, PhaseStep.PRECOMBAT_MAIN);
        execute();

        assertLife(playerB, 20 - 3 * 3);
        assertExileCount(playerA, "Lightning Bolt", 3);
        assertGraveyardCount(playerA, "Lightning Bolt", 0);
    }

    @Test
    public void test_UpkeepWithFourExiled_CastsSorceryForFreeDuringResolution() {
        // River Song's Diary ruling:
        // You cast the spell as part of the resolution of the last ability. You can't wait and cast the spell at a
        // later time.
        // (2023-10-13)
        //
        // Imprint -- Whenever a player casts an instant or sorcery spell from their hand, exile it instead of putting
        // it into a graveyard as it resolves.
        // At the beginning of your upkeep, if there are four or more cards exiled with this artifact, choose one of
        // them at random. You may cast it without paying its mana cost.
        addCard(Zone.BATTLEFIELD, playerA, "River Song's Diary");
        //
        // Lava Spike deals 3 damage to target player or planeswalker.
        addCard(Zone.HAND, playerA, "Lava Spike", 4); // {R} sorcery each
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 4);

        for (int i = 0; i < 4; i++) {
            castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Lava Spike", playerB);
            waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);
        }

        // Turn 3 upkeep: all 4 exiled cards are Lava Spike, so random choice is deterministic;
        // sorcery can be cast during upkeep resolution without paying mana and resolves to graveyard (not re-exiled)
        setChoice(playerA, true); // cast Lava Spike without paying its mana cost
        addTarget(playerA, playerB); // target for Lava Spike

        setStrictChooseMode(true);
        setStopAt(3, PhaseStep.PRECOMBAT_MAIN);
        execute();

        assertLife(playerB, 20 - 4 * 3 - 3);
        assertExileCount(playerA, "Lava Spike", 4 - 1);
        assertGraveyardCount(playerA, "Lava Spike", 1);
    }

    @Test
    public void test_UpkeepWithFourExiled_DeclineCastKeepsAllCardsInExile() {
        // Imprint -- Whenever a player casts an instant or sorcery spell from their hand, exile it instead of putting
        // it into a graveyard as it resolves.
        // At the beginning of your upkeep, if there are four or more cards exiled with this artifact, choose one of
        // them at random. You may cast it without paying its mana cost.
        addCard(Zone.BATTLEFIELD, playerA, "River Song's Diary");
        //
        // Lightning Bolt deals 3 damage to any target.
        addCard(Zone.HAND, playerA, "Lightning Bolt", 4); // {R} each
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 4);

        for (int i = 0; i < 4; i++) {
            castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Lightning Bolt", playerB);
            waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);
        }

        setChoice(playerA, false); // decline free cast on turn 3 upkeep

        setStrictChooseMode(true);
        setStopAt(3, PhaseStep.PRECOMBAT_MAIN);
        execute();

        assertLife(playerB, 20 - 4 * 3);
        assertExileCount(playerA, "Lightning Bolt", 4);
        assertGraveyardCount(playerA, "Lightning Bolt", 0);
    }

    @Test
    public void test_UpkeepTriggerAfterDiaryLeavesBattlefield_StillCastsExiledCard() {
        // Imprint -- Whenever a player casts an instant or sorcery spell from their hand, exile it instead of putting
        // it into a graveyard as it resolves.
        // At the beginning of your upkeep, if there are four or more cards exiled with this artifact, choose one of
        // them at random. You may cast it without paying its mana cost.
        addCard(Zone.BATTLEFIELD, playerA, "River Song's Diary");
        //
        // Until end of turn, whenever a player taps an Island for mana, that player adds an additional {U}.
        addCard(Zone.HAND, playerA, "High Tide", 4); // {U} each
        addCard(Zone.BATTLEFIELD, playerA, "Island", 4);
        addCustomEffect_TargetDestroy(playerB); // destroy Diary with a non-spell ability so random pool stays 4 High Tides

        for (int i = 0; i < 4; i++) {
            castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "High Tide");
            waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);
        }
        checkExileCount("four High Tides exiled with Diary", 1, PhaseStep.POSTCOMBAT_MAIN, playerA, "High Tide", 4);

        // Destroy Diary in response to its upkeep trigger: intervening-if and cast effect still see its linked exile zone
        activateAbility(3, PhaseStep.UPKEEP, playerB, "target destroy", "River Song's Diary");
        setChoice(playerA, true); // cast High Tide without paying its mana cost

        setStrictChooseMode(true);
        setStopAt(3, PhaseStep.PRECOMBAT_MAIN);
        execute();

        assertPermanentCount(playerA, "River Song's Diary", 0);
        assertExileCount(playerA, "High Tide", 4 - 1);
        assertGraveyardCount(playerA, "High Tide", 1);
    }

    @Test
    public void test_BlinkDiary_ResetsLinkedExileZone() {
        // Imprint -- Whenever a player casts an instant or sorcery spell from their hand, exile it instead of putting
        // it into a graveyard as it resolves.
        // At the beginning of your upkeep, if there are four or more cards exiled with this artifact, choose one of
        // them at random. You may cast it without paying its mana cost.
        addCard(Zone.BATTLEFIELD, playerA, "River Song's Diary");
        //
        // Lightning Bolt deals 3 damage to any target.
        addCard(Zone.HAND, playerA, "Lightning Bolt", 3); // {R} each, exiled before blink
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 3);
        // When this creature enters, exile another target permanent. Return that card to the battlefield under its
        // owner's control at the beginning of the next end step.
        addCard(Zone.HAND, playerA, "Flickerwisp"); // {1}{W}{W} creature, does not trigger Imprint
        addCard(Zone.BATTLEFIELD, playerA, "Plains", 3);
        // Lightning Bolt deals 3 damage to any target.
        addCard(Zone.HAND, playerA, "Lightning Bolt"); // {R}, exiled after blink
        addCard(Zone.BATTLEFIELD, playerA, "Mountain");

        // Exile 3 Bolts with the first Diary object, then blink Diary with Flickerwisp
        for (int i = 0; i < 3; i++) {
            castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Lightning Bolt", playerB);
            waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);
        }
        castSpell(1, PhaseStep.POSTCOMBAT_MAIN, playerA, "Flickerwisp");
        addTarget(playerA, "River Song's Diary"); // Flickerwisp ETB exiles Diary until end step
        waitStackResolved(1, PhaseStep.POSTCOMBAT_MAIN);

        // Turn 3: Diary returned as a new object; exiling 1 more Bolt gives 1 linked card (< 4), not 4
        castSpell(3, PhaseStep.PRECOMBAT_MAIN, playerA, "Lightning Bolt", playerB);
        waitStackResolved(3, PhaseStep.PRECOMBAT_MAIN);

        // Turn 5 upkeep: no trigger fires (only 1 card exiled with the new Diary object)
        setStrictChooseMode(true);
        setStopAt(5, PhaseStep.PRECOMBAT_MAIN);
        execute();

        assertPermanentCount(playerA, "River Song's Diary", 1);
        assertLife(playerB, 20 - 3 * 3 - 3);
        assertExileCount(playerA, "Lightning Bolt", 3 + 1); // 3 linked to old object + 1 linked to new object
        assertGraveyardCount(playerA, "Lightning Bolt", 0);
    }
}
