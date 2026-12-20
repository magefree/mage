package org.mage.test.cards.targets;

import mage.abilities.Ability;
import mage.abilities.ActivatedAbility;
import mage.abilities.SpellAbility;
import mage.cards.Card;
import mage.cards.ModalDoubleFacedCard;
import mage.constants.PhaseStep;
import mage.constants.Zone;
import mage.filter.common.FilterOpponentOrPlaneswalker;
import mage.game.permanent.Permanent;
import mage.game.stack.StackObject;
import mage.target.Target;
import mage.target.common.TargetPermanentOrPlayer;
import org.junit.Assert;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestPlayerBaseWithAIHelps;

import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Tests target legality and playable ability controller isolation when a player casts a spell
 * owned by another player or activates an ability on a permanent controlled by another player.
 * <p>
 * Comprehensive Rules:
 * 112.2. A spell's owner is the same as the owner of the card that represents it, unless it's a
 * copy. In that case, the owner of the spell is the player under whose control it was put on the
 * stack. A spell's controller is, by default, the player who put it on the stack. Every spell
 * has a controller.
 * 113.8. The controller of an activated ability on the stack is the player who activated it. The
 * controller of a triggered ability on the stack (other than a delayed triggered ability) is the
 * player who controlled the ability's source when it triggered, or, if it had no controller, the
 * player who owned the ability's source when it triggered. To determine the controller of a delayed
 * triggered ability, see rules 603.7d-g.
 *
 * @author JayDi85
 */
public class TargetNonOwnerControllerTest extends CardTestPlayerBaseWithAIHelps {

    @Test
    public void test_PlayableAbilityKeepsCardController_ValgavothAndDuress() {
        removeAllCardsFromLibrary(playerB);

        // If a card you didn't control would be put into an opponent's graveyard from anywhere, exile it instead.
        // During your turn, you may play cards exiled with Valgavoth. If you cast a spell this way, pay life equal
        // to its mana value rather than pay its mana cost.
        addCard(Zone.BATTLEFIELD, playerA, "Valgavoth, Terror Eater");
        // Target player mills five cards.
        addCard(Zone.HAND, playerA, "Tome Scour");
        addCard(Zone.BATTLEFIELD, playerA, "Island", 1);
        // Target opponent reveals their hand. You choose a noncreature, nonland card from it. That player discards that card.
        addCard(Zone.LIBRARY, playerB, "Duress");
        // Lightning Bolt deals 3 damage to any target.
        addCard(Zone.HAND, playerB, "Lightning Bolt");

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Tome Scour", playerB);
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);

        runCode("verify playable ability keeps card controller", 1, PhaseStep.PRECOMBAT_MAIN, playerA, (info, player, game) -> {
            Card duress = game.getExile().getCardsInRange(game, playerA.getId()).stream()
                    .filter(card -> card.getName().equals("Duress"))
                    .findFirst()
                    .orElse(null);
            Assert.assertNotNull("Duress must be exiled", duress);

            SpellAbility duressAbility = duress.getSpellAbility();
            Assert.assertEquals("Exiled card spell ability controller must remain card owner",
                    playerB.getId(), duressAbility.getControllerId());

            List<ActivatedAbility> playable = playerA.getPlayable(game, true);
            ActivatedAbility playableDuress = playable.stream()
                    .filter(ability -> ability.getSourceId().equals(duress.getId()))
                    .findFirst()
                    .orElse(null);
            Assert.assertNotNull("Duress must be playable from exile", playableDuress);
            Assert.assertEquals("getPlayable must not leak mutated controllerId upward",
                    duressAbility.getControllerId(), playableDuress.getControllerId());
        });

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Duress", playerB);
        setChoice(playerA, "Lightning Bolt");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertLife(playerA, 20 - 1);
        assertGraveyardCount(playerB, "Duress", 1);
        assertExileCount(playerB, "Lightning Bolt", 1);
    }

    @Test
    public void test_PlayableAbilityKeepsCardControllerWithAnyColorMana_GontiAndLightningBolt() {
        removeAllCardsFromLibrary(playerB);

        // When Gonti enters, look at the top four cards of target opponent's library, exile one of them face down,
        // then put the rest on the bottom of that library in a random order. You may cast that card for as long as
        // it remains exiled, and mana of any type can be spent to cast that spell.
        addCard(Zone.HAND, playerA, "Gonti, Lord of Luxury");
        addCard(Zone.BATTLEFIELD, playerA, "Swamp", 4);
        // Only black mana left to cast opponent's red spell via Gonti's spend-any-color effect
        addCard(Zone.BATTLEFIELD, playerA, "Swamp", 1);
        // Lightning Bolt deals 3 damage to any target.
        addCard(Zone.LIBRARY, playerB, "Lightning Bolt");

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Gonti, Lord of Luxury");
        addTarget(playerA, playerB);
        setChoice(playerA, "Lightning Bolt");
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);

        runCode("verify non-hand playable path does not leak mutated controllerId", 1, PhaseStep.PRECOMBAT_MAIN, playerA, (info, player, game) -> {
            Card bolt = game.getExile().getCardsInRange(game, playerA.getId()).stream()
                    .filter(card -> card.getName().equals("Lightning Bolt"))
                    .findFirst()
                    .orElse(null);
            Assert.assertNotNull("Lightning Bolt must be exiled by Gonti", bolt);

            SpellAbility boltAbility = bolt.getSpellAbility();
            Assert.assertEquals("Exiled card spell ability controller must remain card owner",
                    playerB.getId(), boltAbility.getControllerId());

            List<ActivatedAbility> playable = playerA.getPlayable(game, true);
            ActivatedAbility playableBolt = playable.stream()
                    .filter(ability -> ability.getSourceId().equals(bolt.getId()))
                    .findFirst()
                    .orElse(null);
            Assert.assertNotNull("Lightning Bolt must be playable using Swamp via Gonti", playableBolt);
            Assert.assertEquals("getPlayable must not leak mutated controllerId upward when spending any-color mana",
                    boltAbility.getControllerId(), playableBolt.getControllerId());
        });

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Lightning Bolt", playerB);

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertLife(playerB, 20 - 3);
        assertGraveyardCount(playerB, "Lightning Bolt", 1);
    }

    @Test
    public void test_TargetOpponentDirectCanActivate_ValgavothAndDuress() {
        removeAllCardsFromLibrary(playerB);

        // If a card you didn't control would be put into an opponent's graveyard from anywhere, exile it instead.
        // During your turn, you may play cards exiled with Valgavoth. If you cast a spell this way, pay life equal
        // to its mana value rather than pay its mana cost.
        addCard(Zone.BATTLEFIELD, playerA, "Valgavoth, Terror Eater");
        // Target player mills five cards.
        addCard(Zone.HAND, playerA, "Tome Scour");
        addCard(Zone.BATTLEFIELD, playerA, "Island", 1);
        // Target opponent reveals their hand. You choose a noncreature, nonland card from it. That player discards that card.
        addCard(Zone.LIBRARY, playerB, "Duress");
        // Lightning Bolt deals 3 damage to any target.
        addCard(Zone.HAND, playerB, "Lightning Bolt");

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Tome Scour", playerB);
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);

        runCode("verify direct canActivate evaluates opponent target from casting player", 1, PhaseStep.PRECOMBAT_MAIN, playerA, (info, player, game) -> {
            Card duress = game.getExile().getCardsInRange(game, playerA.getId()).stream()
                    .filter(card -> card.getName().equals("Duress"))
                    .findFirst()
                    .orElse(null);
            Assert.assertNotNull("Duress must be exiled", duress);

            SpellAbility duressAbility = duress.getSpellAbility();
            Assert.assertTrue("Direct canActivate must evaluate opponent target from casting player",
                    duressAbility.canActivate(playerA.getId(), game).canActivate());
            Assert.assertTrue("Opponent must be targetable by casting player",
                    duressAbility.getTargets().get(0).canTarget(playerA.getId(), playerB.getId(), duressAbility, game));
            Assert.assertFalse("Casting player must not be targetable as opponent",
                    duressAbility.getTargets().get(0).canTarget(playerA.getId(), playerA.getId(), duressAbility, game));
        });

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Duress", playerB);
        setChoice(playerA, "Lightning Bolt");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertLife(playerA, 20 - 1);
        assertGraveyardCount(playerB, "Duress", 1);
        assertExileCount(playerB, "Lightning Bolt", 1);
    }

    @Test
    public void test_TargetOpponentFreeCastByAI_TalentOfTheTelepathAndCarnage() {
        removeAllCardsFromLibrary(playerB);

        // Target opponent reveals the top seven cards of their library. You may cast an instant or sorcery spell
        // from among them without paying its mana cost. Then that player puts the rest into their graveyard.
        addCard(Zone.HAND, playerA, "Talent of the Telepath");
        addCard(Zone.BATTLEFIELD, playerA, "Island", 4);
        // Carnival: Carnival deals 1 damage to target creature or planeswalker and 1 damage to that permanent's controller.
        // Carnage: Carnage deals 3 damage to target opponent. That player discards two cards.
        addCard(Zone.LIBRARY, playerB, "Carnival // Carnage");
        addCard(Zone.HAND, playerB, "Lightning Bolt");
        addCard(Zone.HAND, playerB, "Shock");

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Talent of the Telepath", playerB);
        // Split card has 2 halves so AI resolution delegates to ComputerPlayer.chooseAbilityForCast
        aiPlayPriority(1, PhaseStep.PRECOMBAT_MAIN, playerA);

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertLife(playerB, 20 - 3);
        assertGraveyardCount(playerA, "Talent of the Telepath", 1);
        assertGraveyardCount(playerB, "Carnival // Carnage", 1);
        assertGraveyardCount(playerB, "Lightning Bolt", 1);
        assertGraveyardCount(playerB, "Shock", 1);
    }

    @Test
    public void test_TargetPlayerOwnHexproofFromOpponentPermanent_Scandalmonger() {
        // You have hexproof.
        addCard(Zone.BATTLEFIELD, playerA, "Leyline of Sanctity");
        addCard(Zone.BATTLEFIELD, playerA, "Swamp", 2);
        addCard(Zone.HAND, playerA, "Grizzly Bears");
        // You have hexproof.
        addCard(Zone.BATTLEFIELD, playerB, "Leyline of Sanctity");
        // {2}: Target player discards a card. Any player may activate this ability but only as a sorcery.
        addCard(Zone.BATTLEFIELD, playerB, "Scandalmonger");

        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{2}: Target player discards a card", playerA);

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertGraveyardCount(playerA, "Grizzly Bears", 1);
        assertHandCount(playerA, 0);
    }

    @Test
    public void test_TargetSpellNotYou_ValgavothAndCounterflux() {
        removeAllCardsFromLibrary(playerB);

        // If a card you didn't control would be put into an opponent's graveyard from anywhere, exile it instead.
        // During your turn, you may play cards exiled with Valgavoth. If you cast a spell this way, pay life equal
        // to its mana value rather than pay its mana cost.
        addCard(Zone.BATTLEFIELD, playerA, "Valgavoth, Terror Eater");
        // Target player mills five cards.
        addCard(Zone.HAND, playerA, "Tome Scour");
        addCard(Zone.BATTLEFIELD, playerA, "Island", 1);
        addCard(Zone.HAND, playerA, "Grizzly Bears");
        addCard(Zone.BATTLEFIELD, playerA, "Forest", 2);
        // Counter target spell you don't control.
        addCard(Zone.LIBRARY, playerB, "Counterflux");
        // Lightning Bolt deals 3 damage to any target.
        addCard(Zone.HAND, playerB, "Lightning Bolt");
        addCard(Zone.BATTLEFIELD, playerB, "Mountain", 1);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Tome Scour", playerB);
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);

        // Own spell on stack: Counterflux targets a spell you don't control, so it must not be playable
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Grizzly Bears");
        checkPlayableAbility("cannot target own spell with Counterflux", 1, PhaseStep.PRECOMBAT_MAIN, playerA, "Cast Counterflux", false);
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);

        // Opponent spell on stack: playerA can cast exiled Counterflux targeting it
        castSpell(1, PhaseStep.POSTCOMBAT_MAIN, playerB, "Lightning Bolt", playerA);
        castSpell(1, PhaseStep.POSTCOMBAT_MAIN, playerA, "Counterflux", "Lightning Bolt", "Lightning Bolt");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertPermanentCount(playerA, "Grizzly Bears", 1);
        assertGraveyardCount(playerB, "Counterflux", 1);
        assertExileCount(playerB, "Lightning Bolt", 1);
        assertLife(playerA, 20 - 3);
    }

    @Test
    public void test_TargetPermanentOrPlayerOwnHexproof_GontiAndLightningBolt() {
        skipInitShuffling();
        removeAllCardsFromLibrary(playerB);

        // You have hexproof.
        addCard(Zone.BATTLEFIELD, playerA, "Leyline of Sanctity");
        // Hexproof
        addCard(Zone.BATTLEFIELD, playerA, "Slippery Bogle");
        // When Gonti enters, look at the top four cards of target opponent's library, exile one of them face down...
        // You may cast that card for as long as it remains exiled...
        addCard(Zone.HAND, playerA, "Gonti, Lord of Luxury");
        addCard(Zone.BATTLEFIELD, playerA, "Swamp", 4);
        // Return target creature to its owner's hand.
        addCard(Zone.HAND, playerA, "Unsummon");
        addCard(Zone.BATTLEFIELD, playerA, "Island", 1);
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 1);
        // You have hexproof. (Cast on turn 2 after Gonti's ETB resolves)
        addCard(Zone.HAND, playerB, "Witchbane Orb");
        addCard(Zone.BATTLEFIELD, playerB, "Plains", 4);
        addCard(Zone.LIBRARY, playerB, "Plains", 4);
        // Lightning Bolt deals 3 damage to any target.
        addCard(Zone.LIBRARY, playerB, "Lightning Bolt");

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Gonti, Lord of Luxury");
        addTarget(playerA, playerB);
        setChoice(playerA, "Lightning Bolt");
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);

        castSpell(2, PhaseStep.PRECOMBAT_MAIN, playerB, "Witchbane Orb");

        // Turn 3: all lands untapped so Unsummon and Lightning Bolt each have their own mana
        castSpell(3, PhaseStep.PRECOMBAT_MAIN, playerA, "Unsummon", "Gonti, Lord of Luxury");
        waitStackResolved(3, PhaseStep.PRECOMBAT_MAIN);

        runCode("verify TargetPermanentOrPlayer checks hexproof against casting player", 3, PhaseStep.POSTCOMBAT_MAIN, playerA, (info, player, game) -> {
            Card bolt = game.getExile().getCardsInRange(game, playerA.getId()).stream()
                    .filter(card -> card.getName().equals("Lightning Bolt"))
                    .findFirst()
                    .orElse(null);
            Assert.assertNotNull("Lightning Bolt must be exiled", bolt);
            Permanent bogle = getPermanent("Slippery Bogle", playerA);
            SpellAbility boltAbility = bolt.getSpellAbility();
            Target target = boltAbility.getTargets().get(0);

            Assert.assertTrue("Casting player can target own hexproof creature",
                    target.canTarget(playerA.getId(), bogle.getId(), boltAbility, game));
            Assert.assertTrue("Casting player can target self despite own hexproof",
                    target.canTarget(playerA.getId(), playerA.getId(), boltAbility, game));
            Assert.assertFalse("Casting player cannot target opponent with hexproof",
                    target.canTarget(playerA.getId(), playerB.getId(), boltAbility, game));
        });

        castSpell(3, PhaseStep.POSTCOMBAT_MAIN, playerA, "Lightning Bolt", "Slippery Bogle");

        setStrictChooseMode(true);
        setStopAt(3, PhaseStep.END_TURN);
        execute();

        assertGraveyardCount(playerA, "Slippery Bogle", 1);
        assertGraveyardCount(playerB, "Lightning Bolt", 1);
    }

    @Test
    public void test_TargetOpponentOrPlaneswalker_ValgavothAndInfernoJet() {
        removeAllCardsFromLibrary(playerB);

        // If a card you didn't control would be put into an opponent's graveyard from anywhere, exile it instead.
        // During your turn, you may play cards exiled with Valgavoth. If you cast a spell this way, pay life equal
        // to its mana value rather than pay its mana cost.
        addCard(Zone.BATTLEFIELD, playerA, "Valgavoth, Terror Eater");
        // Target player mills five cards.
        addCard(Zone.HAND, playerA, "Tome Scour");
        addCard(Zone.BATTLEFIELD, playerA, "Island", 1);
        // Inferno Jet deals 6 damage to target opponent or planeswalker.
        addCard(Zone.LIBRARY, playerB, "Inferno Jet");

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Tome Scour", playerB);
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);

        runCode("verify TargetOpponentOrPlaneswalker uses casting player", 1, PhaseStep.PRECOMBAT_MAIN, playerA, (info, player, game) -> {
            Card jet = game.getExile().getCardsInRange(game, playerA.getId()).stream()
                    .filter(card -> card.getName().equals("Inferno Jet"))
                    .findFirst()
                    .orElse(null);
            Assert.assertNotNull("Inferno Jet must be exiled", jet);
            SpellAbility jetAbility = jet.getSpellAbility();
            Target target = jetAbility.getTargets().get(0);

            Assert.assertTrue("Opponent must be a legal target for casting player",
                    target.canTarget(playerA.getId(), playerB.getId(), jetAbility, game));
            Assert.assertFalse("Casting player must not be a legal opponent target",
                    target.canTarget(playerA.getId(), playerA.getId(), jetAbility, game));
            Set<UUID> possible = target.possibleTargets(playerA.getId(), jetAbility, game);
            Assert.assertTrue("possibleTargets must contain playerB", possible.contains(playerB.getId()));
            Assert.assertFalse("possibleTargets must not contain playerA", possible.contains(playerA.getId()));
        });

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Inferno Jet", playerB);

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertLife(playerA, 20 - 6);
        assertLife(playerB, 20 - 6);
        assertGraveyardCount(playerB, "Inferno Jet", 1);
    }

    @Test
    public void test_TargetCardInOpponentsGraveyard_ValgavothAndMemoryPlunder() {
        removeAllCardsFromLibrary(playerB);

        // If a card you didn't control would be put into an opponent's graveyard from anywhere, exile it instead.
        // During your turn, you may play cards exiled with Valgavoth. If you cast a spell this way, pay life equal
        // to its mana value rather than pay its mana cost.
        addCard(Zone.BATTLEFIELD, playerA, "Valgavoth, Terror Eater");
        // Target player mills five cards.
        addCard(Zone.HAND, playerA, "Tome Scour");
        addCard(Zone.BATTLEFIELD, playerA, "Island", 1);
        // Shock deals 2 damage to any target.
        addCard(Zone.GRAVEYARD, playerA, "Shock");
        // You may cast target instant or sorcery card from an opponent's graveyard without paying its mana cost.
        addCard(Zone.LIBRARY, playerB, "Memory Plunder");
        // Lightning Bolt deals 3 damage to any target.
        addCard(Zone.GRAVEYARD, playerB, "Lightning Bolt");

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Tome Scour", playerB);
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);

        runCode("verify TargetCardInOpponentsGraveyard uses casting player", 1, PhaseStep.PRECOMBAT_MAIN, playerA, (info, player, game) -> {
            Card plunder = game.getExile().getCardsInRange(game, playerA.getId()).stream()
                    .filter(card -> card.getName().equals("Memory Plunder"))
                    .findFirst()
                    .orElse(null);
            Assert.assertNotNull("Memory Plunder must be exiled", plunder);
            Card oppBolt = playerB.getGraveyard().getCards(game).stream()
                    .filter(card -> card.getName().equals("Lightning Bolt"))
                    .findFirst()
                    .orElse(null);
            Card ownShock = playerA.getGraveyard().getCards(game).stream()
                    .filter(card -> card.getName().equals("Shock"))
                    .findFirst()
                    .orElse(null);
            Assert.assertNotNull("Lightning Bolt must be in opponent's graveyard", oppBolt);
            Assert.assertNotNull("Shock must be in casting player's graveyard", ownShock);

            SpellAbility plunderAbility = plunder.getSpellAbility();
            Target target = plunderAbility.getTargets().get(0);
            Assert.assertTrue("Direct canActivate must succeed for opponent's graveyard card",
                    plunderAbility.canActivate(playerA.getId(), game).canActivate());
            Assert.assertTrue("Opponent's graveyard card must be targetable",
                    target.canTarget(playerA.getId(), oppBolt.getId(), plunderAbility, game));
            Assert.assertFalse("Casting player's own graveyard card must not be targetable",
                    target.canTarget(playerA.getId(), ownShock.getId(), plunderAbility, game));
        });

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Memory Plunder", "Lightning Bolt");
        setChoice(playerA, true); // cast Lightning Bolt without paying its mana cost
        addTarget(playerA, playerB);

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertLife(playerA, 20 - 4);
        assertLife(playerB, 20 - 3);
        assertGraveyardCount(playerB, "Memory Plunder", 1);
        assertGraveyardCount(playerB, "Lightning Bolt", 1);
        assertGraveyardCount(playerA, "Shock", 1);
    }

    @Test
    public void test_TargetPermanentAmountControlledCreatures_ValgavothAndStormTheSeedcore() {
        removeAllCardsFromLibrary(playerB);

        // If a card you didn't control would be put into an opponent's graveyard from anywhere, exile it instead.
        // During your turn, you may play cards exiled with Valgavoth. If you cast a spell this way, pay life equal
        // to its mana value rather than pay its mana cost.
        addCard(Zone.BATTLEFIELD, playerA, "Valgavoth, Terror Eater");
        // Target player mills five cards.
        addCard(Zone.HAND, playerA, "Tome Scour");
        addCard(Zone.BATTLEFIELD, playerA, "Island", 1);
        addCard(Zone.BATTLEFIELD, playerB, "Grizzly Bears");
        // Distribute four +1/+1 counters among up to four target creatures you control. Creatures you control gain
        // vigilance and trample until end of turn.
        addCard(Zone.LIBRARY, playerB, "Storm the Seedcore");

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Tome Scour", playerB);
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);

        runCode("verify TargetPermanentAmount uses casting player for controlled filter", 1, PhaseStep.PRECOMBAT_MAIN, playerA, (info, player, game) -> {
            Card storm = game.getExile().getCardsInRange(game, playerA.getId()).stream()
                    .filter(card -> card.getName().equals("Storm the Seedcore"))
                    .findFirst()
                    .orElse(null);
            Assert.assertNotNull("Storm the Seedcore must be exiled", storm);
            Permanent valgavoth = getPermanent("Valgavoth, Terror Eater", playerA);
            Permanent bears = getPermanent("Grizzly Bears", playerB);
            SpellAbility stormAbility = storm.getSpellAbility();
            Target target = stormAbility.getTargets().get(0);

            Assert.assertTrue("Direct canActivate must succeed for casting player's creature",
                    stormAbility.canActivate(playerA.getId(), game).canActivate());
            Assert.assertTrue("Casting player's creature must be targetable",
                    target.canTarget(playerA.getId(), valgavoth.getId(), stormAbility, game));
            Assert.assertFalse("Opponent's creature must not be targetable",
                    target.canTarget(playerA.getId(), bears.getId(), stormAbility, game));
        });

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Storm the Seedcore");
        addTargetAmount(playerA, "Valgavoth, Terror Eater", 4);

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertLife(playerA, 20 - 4);
        assertPowerToughness(playerA, "Valgavoth, Terror Eater", 9 + 4, 9 + 4);
        assertPowerToughness(playerB, "Grizzly Bears", 2, 2);
        assertGraveyardCount(playerB, "Storm the Seedcore", 1);
    }

    @Test
    public void test_TargetPermanentOrPlayerAmountOwnHexproof_GontiAndForkedBolt() {
        skipInitShuffling();
        removeAllCardsFromLibrary(playerB);

        // You have hexproof.
        addCard(Zone.BATTLEFIELD, playerA, "Leyline of Sanctity");
        // Hexproof
        addCard(Zone.BATTLEFIELD, playerA, "Slippery Bogle");
        // When Gonti enters, look at the top four cards of target opponent's library, exile one of them face down...
        // You may cast that card for as long as it remains exiled...
        addCard(Zone.HAND, playerA, "Gonti, Lord of Luxury");
        addCard(Zone.BATTLEFIELD, playerA, "Swamp", 4);
        // Return target creature to its owner's hand.
        addCard(Zone.HAND, playerA, "Unsummon");
        addCard(Zone.BATTLEFIELD, playerA, "Island", 1);
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 1);
        // You have hexproof. (Cast on turn 2 after Gonti's ETB resolves)
        addCard(Zone.HAND, playerB, "Witchbane Orb");
        addCard(Zone.BATTLEFIELD, playerB, "Plains", 4);
        addCard(Zone.LIBRARY, playerB, "Plains", 4);
        // Forked Bolt deals 2 damage divided as you choose among one or two targets.
        addCard(Zone.LIBRARY, playerB, "Forked Bolt");

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Gonti, Lord of Luxury");
        addTarget(playerA, playerB);
        setChoice(playerA, "Forked Bolt");
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);

        castSpell(2, PhaseStep.PRECOMBAT_MAIN, playerB, "Witchbane Orb");

        // Turn 3: all lands untapped so Unsummon and Forked Bolt each have their own mana
        castSpell(3, PhaseStep.PRECOMBAT_MAIN, playerA, "Unsummon", "Gonti, Lord of Luxury");
        waitStackResolved(3, PhaseStep.PRECOMBAT_MAIN);

        runCode("verify TargetPermanentOrPlayerAmount checks hexproof against casting player", 3, PhaseStep.POSTCOMBAT_MAIN, playerA, (info, player, game) -> {
            Card forkedBolt = game.getExile().getCardsInRange(game, playerA.getId()).stream()
                    .filter(card -> card.getName().equals("Forked Bolt"))
                    .findFirst()
                    .orElse(null);
            Assert.assertNotNull("Forked Bolt must be exiled", forkedBolt);
            Permanent bogle = getPermanent("Slippery Bogle", playerA);
            SpellAbility ability = forkedBolt.getSpellAbility();
            Target target = ability.getTargets().get(0);

            Assert.assertTrue("Casting player can target own hexproof creature",
                    target.canTarget(playerA.getId(), bogle.getId(), ability, game));
            Assert.assertTrue("Casting player can target self despite own hexproof",
                    target.canTarget(playerA.getId(), playerA.getId(), ability, game));
            Assert.assertFalse("Casting player cannot target opponent with hexproof",
                    target.canTarget(playerA.getId(), playerB.getId(), ability, game));
        });

        castSpell(3, PhaseStep.POSTCOMBAT_MAIN, playerA, "Forked Bolt");
        addTargetAmount(playerA, "Slippery Bogle", 1);
        addTargetAmount(playerA, playerA, 1);

        setStrictChooseMode(true);
        setStopAt(3, PhaseStep.END_TURN);
        execute();

        assertGraveyardCount(playerA, "Slippery Bogle", 1);
        assertLife(playerA, 20 - 1);
        assertGraveyardCount(playerB, "Forked Bolt", 1);
    }

    @Test
    public void test_TargetSpellOrPermanentOpponentPermanent_ValgavothAndSinkIntoStupor() {
        removeAllCardsFromLibrary(playerB);

        // If a card you didn't control would be put into an opponent's graveyard from anywhere, exile it instead.
        // During your turn, you may play cards exiled with Valgavoth. If you cast a spell this way, pay life equal
        // to its mana value rather than pay its mana cost.
        addCard(Zone.BATTLEFIELD, playerA, "Valgavoth, Terror Eater");
        addCard(Zone.BATTLEFIELD, playerA, "Grizzly Bears");
        // Target player mills five cards.
        addCard(Zone.HAND, playerA, "Tome Scour");
        addCard(Zone.BATTLEFIELD, playerA, "Island", 1);
        addCard(Zone.BATTLEFIELD, playerB, "Hill Giant");
        // Return target spell or nonland permanent an opponent controls to its owner's hand.
        addCard(Zone.LIBRARY, playerB, "Sink into Stupor");

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Tome Scour", playerB);
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);

        runCode("verify TargetSpellOrPermanent checks permanent controller against casting player", 1, PhaseStep.PRECOMBAT_MAIN, playerA, (info, player, game) -> {
            Card sink = game.getExile().getCardsInRange(game, playerA.getId()).stream()
                    .filter(card -> card.getName().equals("Sink into Stupor"))
                    .findFirst()
                    .orElse(null);
            Assert.assertNotNull("Sink into Stupor must be exiled", sink);
            Permanent giant = getPermanent("Hill Giant", playerB);
            Permanent bears = getPermanent("Grizzly Bears", playerA);
            SpellAbility ability = ((ModalDoubleFacedCard) sink).getLeftHalfCard().getSpellAbility();
            Target target = ability.getTargets().get(0);

            Assert.assertTrue("Opponent's permanent must be targetable",
                    target.canTarget(playerA.getId(), giant.getId(), ability, game));
            Assert.assertFalse("Casting player's own permanent must not be targetable",
                    target.canTarget(playerA.getId(), bears.getId(), ability, game));
        });

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Sink into Stupor", "Hill Giant");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertLife(playerA, 20 - 3);
        assertPermanentCount(playerB, "Hill Giant", 0);
        assertHandCount(playerB, "Hill Giant", 1);
        assertGraveyardCount(playerB, "Sink into Stupor", 1);
    }

    @Test
    public void test_TargetSpellOrPermanentOpponentSpell_ValgavothAndSinkIntoStupor() {
        removeAllCardsFromLibrary(playerB);

        // If a card you didn't control would be put into an opponent's graveyard from anywhere, exile it instead.
        // During your turn, you may play cards exiled with Valgavoth. If you cast a spell this way, pay life equal
        // to its mana value rather than pay its mana cost.
        addCard(Zone.BATTLEFIELD, playerA, "Valgavoth, Terror Eater");
        // Target player mills five cards.
        addCard(Zone.HAND, playerA, "Tome Scour");
        addCard(Zone.BATTLEFIELD, playerA, "Island", 1);
        addCard(Zone.HAND, playerA, "Grizzly Bears");
        addCard(Zone.BATTLEFIELD, playerA, "Forest", 2);
        // Return target spell or nonland permanent an opponent controls to its owner's hand.
        addCard(Zone.LIBRARY, playerB, "Sink into Stupor");
        // Lightning Bolt deals 3 damage to any target.
        addCard(Zone.HAND, playerB, "Lightning Bolt");
        addCard(Zone.BATTLEFIELD, playerB, "Mountain", 1);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Tome Scour", playerB);
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);

        // Own spell on stack with no opponent nonland permanents: Sink into Stupor must not target own spell
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Grizzly Bears");
        runCode("verify TargetSpellOrPermanent rejects casting player's own spell", 1, PhaseStep.PRECOMBAT_MAIN, playerA, (info, player, game) -> {
            Card sink = game.getExile().getCardsInRange(game, playerA.getId()).stream()
                    .filter(card -> card.getName().equals("Sink into Stupor"))
                    .findFirst()
                    .orElse(null);
            Assert.assertNotNull("Sink into Stupor must be exiled", sink);
            StackObject bearsSpell = game.getStack().stream()
                    .filter(stackObject -> stackObject.getName().equals("Grizzly Bears"))
                    .findFirst()
                    .orElse(null);
            Assert.assertNotNull("Grizzly Bears must be on the stack", bearsSpell);
            SpellAbility ability = ((ModalDoubleFacedCard) sink).getLeftHalfCard().getSpellAbility();
            Target target = ability.getTargets().get(0);

            Assert.assertFalse("Casting player's own spell must not be targetable",
                    target.canTarget(playerA.getId(), bearsSpell.getId(), ability, game));
        });
        checkPlayableAbility("cannot bounce own spell with Sink into Stupor", 1, PhaseStep.PRECOMBAT_MAIN, playerA, "Cast Sink into Stupor", false);
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);

        // Opponent spell on stack: playerA can bounce it with exiled Sink into Stupor
        castSpell(1, PhaseStep.POSTCOMBAT_MAIN, playerB, "Lightning Bolt", playerA);
        castSpell(1, PhaseStep.POSTCOMBAT_MAIN, playerA, "Sink into Stupor", "Lightning Bolt", "Lightning Bolt");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertPermanentCount(playerA, "Grizzly Bears", 1);
        assertHandCount(playerB, "Lightning Bolt", 1);
        assertGraveyardCount(playerB, "Sink into Stupor", 1);
        assertLife(playerA, 20 - 3);
    }

    @Test
    public void test_TargetStackObjectTargetsControlledLand_ValgavothAndTeferisResponse() {
        removeAllCardsFromLibrary(playerB);

        // If a card you didn't control would be put into an opponent's graveyard from anywhere, exile it instead.
        // During your turn, you may play cards exiled with Valgavoth. If you cast a spell this way, pay life equal
        // to its mana value rather than pay its mana cost.
        addCard(Zone.BATTLEFIELD, playerA, "Valgavoth, Terror Eater");
        // Target player mills five cards.
        addCard(Zone.HAND, playerA, "Tome Scour");
        addCard(Zone.BATTLEFIELD, playerA, "Island", 1);
        // Counter target spell or ability an opponent controls that targets a land you control. Draw two cards.
        addCard(Zone.LIBRARY, playerB, "Teferi's Response");
        // Destroy target permanent. Its controller creates a 3/3 green Beast creature token.
        addCard(Zone.HAND, playerB, "Beast Within");
        addCard(Zone.BATTLEFIELD, playerB, "Forest", 3);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Tome Scour", playerB);
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);

        castSpell(1, PhaseStep.POSTCOMBAT_MAIN, playerB, "Beast Within", "Island");

        // Run on playerB's retained priority right after Beast Within is put on the stack
        runCode("verify TargetStackObject checks land controller from casting player", 1, PhaseStep.POSTCOMBAT_MAIN, playerB, (info, player, game) -> {
            Card response = game.getExile().getCardsInRange(game, playerA.getId()).stream()
                    .filter(card -> card.getName().equals("Teferi's Response"))
                    .findFirst()
                    .orElse(null);
            Assert.assertNotNull("Teferi's Response must be exiled", response);
            StackObject beastWithin = game.getStack().stream()
                    .filter(stackObject -> stackObject.getName().equals("Beast Within"))
                    .findFirst()
                    .orElse(null);
            Assert.assertNotNull("Beast Within must be on the stack", beastWithin);
            SpellAbility responseAbility = response.getSpellAbility();
            Target target = responseAbility.getTargets().get(0);

            Assert.assertTrue("Direct canActivate must succeed when opponent targets casting player's land",
                    responseAbility.canActivate(playerA.getId(), game).canActivate());
            Assert.assertTrue("TargetStackObject must accept spell targeting casting player's land",
                    target.canTarget(playerA.getId(), beastWithin.getId(), responseAbility, game));
        });

        castSpell(1, PhaseStep.POSTCOMBAT_MAIN, playerA, "Teferi's Response", "Beast Within", "Beast Within");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertPermanentCount(playerA, "Island", 1);
        assertExileCount(playerB, "Beast Within", 1);
        assertGraveyardCount(playerB, "Teferi's Response", 1);
        assertHandCount(playerA, 2);
        assertLife(playerA, 20 - 2);
    }

    @Test
    public void test_TargetPermanentOrSuspendedCardOwnHexproof_GontiAndTimecrafting() {
        skipInitShuffling();
        removeAllCardsFromLibrary(playerB);

        // Hexproof
        addCard(Zone.BATTLEFIELD, playerA, "Slippery Bogle");
        // When Gonti enters, look at the top four cards of target opponent's library, exile one of them face down...
        // You may cast that card for as long as it remains exiled...
        addCard(Zone.HAND, playerA, "Gonti, Lord of Luxury");
        addCard(Zone.BATTLEFIELD, playerA, "Swamp", 4);
        // Return target creature to its owner's hand.
        addCard(Zone.HAND, playerA, "Unsummon");
        addCard(Zone.BATTLEFIELD, playerA, "Island", 1);
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 1);
        addCard(Zone.BATTLEFIELD, playerB, "Mountain", 1);
        addCard(Zone.LIBRARY, playerB, "Plains", 4);
        // Choose one — Remove X time counters from target permanent or suspended card; or put X time counters on...
        addCard(Zone.LIBRARY, playerB, "Timecrafting");

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Gonti, Lord of Luxury");
        addTarget(playerA, playerB);
        setChoice(playerA, "Timecrafting");
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);

        // Turn 3: all lands untapped so Unsummon and Timecrafting each have their own mana
        castSpell(3, PhaseStep.PRECOMBAT_MAIN, playerA, "Unsummon", "Gonti, Lord of Luxury");
        waitStackResolved(3, PhaseStep.PRECOMBAT_MAIN);

        runCode("verify TargetPermanentOrSuspendedCard checks hexproof against casting player", 3, PhaseStep.POSTCOMBAT_MAIN, playerA, (info, player, game) -> {
            Card timecrafting = game.getExile().getCardsInRange(game, playerA.getId()).stream()
                    .filter(card -> card.getName().equals("Timecrafting"))
                    .findFirst()
                    .orElse(null);
            Assert.assertNotNull("Timecrafting must be exiled", timecrafting);
            Permanent bogle = getPermanent("Slippery Bogle", playerA);
            SpellAbility ability = timecrafting.getSpellAbility();
            Target target = ability.getTargets().get(0);

            Assert.assertTrue("Casting player can target own hexproof creature",
                    target.canTarget(playerA.getId(), bogle.getId(), ability, game));
        });

        castSpell(3, PhaseStep.POSTCOMBAT_MAIN, playerA, "Timecrafting", "Slippery Bogle");
        setModeChoice(playerA, "1");
        setChoice(playerA, "X=0");

        setStrictChooseMode(true);
        setStopAt(3, PhaseStep.END_TURN);
        execute();

        assertPermanentCount(playerA, "Slippery Bogle", 1);
        assertGraveyardCount(playerB, "Timecrafting", 1);
    }

    @Test
    public void test_CustomTargetLifeTotal_ValgavothAndBlazingHope() {
        removeAllCardsFromLibrary(playerB);

        // If a card you didn't control would be put into an opponent's graveyard from anywhere, exile it instead.
        // During your turn, you may play cards exiled with Valgavoth. If you cast a spell this way, pay life equal
        // to its mana value rather than pay its mana cost.
        addCard(Zone.BATTLEFIELD, playerA, "Valgavoth, Terror Eater");
        // Target player mills five cards.
        addCard(Zone.HAND, playerA, "Tome Scour");
        addCard(Zone.BATTLEFIELD, playerA, "Island", 1);
        setLife(playerA, 3);
        // Hill Giant (3/3): power >= playerA's life (3), but < playerB's life (20)
        addCard(Zone.BATTLEFIELD, playerB, "Hill Giant");
        // Exile target creature with power greater than or equal to your life total.
        addCard(Zone.LIBRARY, playerB, "Blazing Hope");

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Tome Scour", playerB);
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);

        runCode("verify Blazing Hope target checks casting player's life total", 1, PhaseStep.PRECOMBAT_MAIN, playerA, (info, player, game) -> {
            Card hope = game.getExile().getCardsInRange(game, playerA.getId()).stream()
                    .filter(card -> card.getName().equals("Blazing Hope"))
                    .findFirst()
                    .orElse(null);
            Assert.assertNotNull("Blazing Hope must be exiled", hope);
            Permanent giant = getPermanent("Hill Giant", playerB);
            SpellAbility hopeAbility = hope.getSpellAbility();
            Target target = hopeAbility.getTargets().get(0);

            Assert.assertTrue("Hill Giant (power 3) must be targetable at casting player's life total (3)",
                    target.canTarget(playerA.getId(), giant.getId(), hopeAbility, game));
        });

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Blazing Hope", "Hill Giant");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertLife(playerA, 3 - 1);
        assertPermanentCount(playerB, "Hill Giant", 0);
        assertExileCount(playerB, "Hill Giant", 1);
        assertGraveyardCount(playerB, "Blazing Hope", 1);
    }

    @Test
    public void test_TargetSpellSubclassExiledNameCheck_Mindreaver() {
        removeAllCardsFromLibrary(playerB);

        // Heroic — Whenever you cast a spell that targets Mindreaver, exile the top three cards of target player's library.
        // {U}{U}, Sacrifice Mindreaver: Counter target spell with the same name as a card exiled with Mindreaver.
        addCard(Zone.BATTLEFIELD, playerA, "Mindreaver");
        // Target creature gets +3/+3 until end of turn.
        addCard(Zone.HAND, playerA, "Giant Growth");
        addCard(Zone.BATTLEFIELD, playerA, "Forest", 1);
        addCard(Zone.BATTLEFIELD, playerA, "Island", 2);
        // Lightning Bolt deals 3 damage to any target.
        addCard(Zone.LIBRARY, playerB, "Lightning Bolt");
        // Shock deals 2 damage to any target.
        addCard(Zone.HAND, playerB, "Shock");
        // Lightning Bolt deals 3 damage to any target.
        addCard(Zone.HAND, playerB, "Lightning Bolt");
        addCard(Zone.BATTLEFIELD, playerB, "Mountain", 2);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Giant Growth", "Mindreaver");
        addTarget(playerA, playerB);
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);

        // Shock does not match exiled Lightning Bolt: Mindreaver must not be able to target it
        castSpell(1, PhaseStep.POSTCOMBAT_MAIN, playerB, "Shock", playerA);
        checkPlayableAbility("cannot counter spell whose name was not exiled", 1, PhaseStep.POSTCOMBAT_MAIN, playerA, "{U}{U}, Sacrifice", false);
        waitStackResolved(1, PhaseStep.POSTCOMBAT_MAIN);

        // Lightning Bolt matches exiled Lightning Bolt: Mindreaver can counter it
        castSpell(1, PhaseStep.POSTCOMBAT_MAIN, playerB, "Lightning Bolt", playerA);
        activateAbility(1, PhaseStep.POSTCOMBAT_MAIN, playerA, "{U}{U}, Sacrifice", "Lightning Bolt", "Lightning Bolt");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertGraveyardCount(playerA, "Mindreaver", 1);
        assertGraveyardCount(playerB, "Shock", 1);
        assertGraveyardCount(playerB, "Lightning Bolt", 1);
        assertExileCount(playerB, "Lightning Bolt", 1);
        assertLife(playerA, 20 - 2);
    }

    @Test
    public void test_TwoTargetRedirectRespectsFirstTargetController_SearingBlazeAndSpellskite() {
        // Searing Blaze deals 1 damage to target player or planeswalker and 1 damage to target creature
        // that player or that planeswalker's controller controls.
        addCard(Zone.HAND, playerA, "Searing Blaze");
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 2);
        // {U/P}: Change a target of target spell or ability to this creature.
        addCard(Zone.BATTLEFIELD, playerA, "Spellskite");
        addCard(Zone.BATTLEFIELD, playerA, "Island", 1);
        // 1/1 creature controlled by playerB
        addCard(Zone.BATTLEFIELD, playerB, "Memnite");

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Searing Blaze");
        addTarget(playerA, playerB);
        addTarget(playerA, "Memnite");
        // PlayerA tries to redirect Searing Blaze's creature target to PlayerA's own Spellskite:
        // must fail because Spellskite is not controlled by target player (PlayerB)
        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{U/P}: Change a target", "Searing Blaze", "Searing Blaze");
        setChoice(playerA, false); // pay {U} instead of 2 life

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertLife(playerB, 20 - 1);
        assertGraveyardCount(playerB, "Memnite", 1);
        assertDamageReceived(playerA, "Spellskite", 0);
    }

    @Test
    public void test_TwoTargetRedirectRespectsManaValue_PucasMischiefAndSpellskite() {
        // At the beginning of your upkeep, you may exchange control of target nonland permanent you control
        // and target nonland permanent an opponent controls with equal or lesser mana value.
        addCard(Zone.BATTLEFIELD, playerA, "Puca's Mischief");
        // Mana value 0
        addCard(Zone.BATTLEFIELD, playerA, "Memnite");
        // Mana value 0
        addCard(Zone.BATTLEFIELD, playerB, "Ornithopter");
        // Mana value 2 (> Memnite's 0); {U/P}: Change a target of target spell or ability to this creature.
        addCard(Zone.BATTLEFIELD, playerB, "Spellskite");
        addCard(Zone.BATTLEFIELD, playerB, "Island", 1);

        // Turn 1 upkeep: Puca's Mischief triggers; target Memnite (MV 0) and Ornithopter (MV 0)
        addTarget(playerA, "Memnite");
        addTarget(playerA, "Ornithopter");
        // PlayerB tries to redirect the second target to Spellskite (MV 2 > 0): must fail
        activateAbility(1, PhaseStep.UPKEEP, playerB, "{U/P}: Change a target", "stack ability (At the beginning of your upkeep");
        setChoice(playerB, false); // pay {U} instead of 2 life
        setChoice(playerA, true); // yes to exchange control

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.PRECOMBAT_MAIN);
        execute();

        assertPermanentCount(playerA, "Ornithopter", 1);
        assertPermanentCount(playerB, "Memnite", 1);
        assertPermanentCount(playerB, "Spellskite", 1);
    }

    @Test
    public void test_TargetPermanentOrPlayerCanChooseEvaluatesPlayerFilter_OpponentFilter() {
        runCode("verify canChoose evaluates player filter with sourceControllerId", 1, PhaseStep.PRECOMBAT_MAIN, playerA, (info, player, game) -> {
            // In 1v1 with no planeswalkers, only 1 opponent exists, so requiring 2 opponents/planeswalkers must fail
            TargetPermanentOrPlayer targetTwoOpponents = new TargetPermanentOrPlayer(
                    2, 2, new FilterOpponentOrPlaneswalker(), false
            );
            Assert.assertFalse("Only one opponent exists in 1v1; casting player must not be counted",
                    targetTwoOpponents.canChoose(playerA.getId(), game));

            TargetPermanentOrPlayer targetOneOpponent = new TargetPermanentOrPlayer(
                    1, 1, new FilterOpponentOrPlaneswalker(), false
            );
            Assert.assertTrue("One opponent exists in 1v1",
                    targetOneOpponent.canChoose(playerA.getId(), game));
        });

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();
    }

    @Test
    public void test_TargetCardInTargetPlayersGraveyardPossibleTargets_GaeasBlessing() {
        // Target player shuffles up to three target cards from their graveyard into their library. Draw a card.
        addCard(Zone.HAND, playerA, "Gaea's Blessing");
        addCard(Zone.BATTLEFIELD, playerA, "Forest", 2);
        addCard(Zone.GRAVEYARD, playerA, "Grizzly Bears");
        addCard(Zone.GRAVEYARD, playerB, "Hill Giant");

        runCode("verify second target possibleTargets only includes targeted player's graveyard", 1, PhaseStep.PRECOMBAT_MAIN, playerA, (info, player, game) -> {
            Card blessing = playerA.getHand().getCards(game).stream()
                    .filter(card -> card.getName().equals("Gaea's Blessing"))
                    .findFirst()
                    .orElse(null);
            Assert.assertNotNull("Gaea's Blessing must be in hand", blessing);
            Card ownBears = playerA.getGraveyard().getCards(game).stream()
                    .filter(card -> card.getName().equals("Grizzly Bears"))
                    .findFirst()
                    .orElse(null);
            Card oppGiant = playerB.getGraveyard().getCards(game).stream()
                    .filter(card -> card.getName().equals("Hill Giant"))
                    .findFirst()
                    .orElse(null);
            Assert.assertNotNull(ownBears);
            Assert.assertNotNull(oppGiant);

            SpellAbility abilityCopy = blessing.getSpellAbility().copy();
            abilityCopy.getTargets().get(0).addTarget(playerB.getId(), abilityCopy, game);
            Set<UUID> possibleCards = abilityCopy.getTargets().get(1).possibleTargets(playerA.getId(), abilityCopy, game);
            Assert.assertTrue("Targeted player's graveyard card must be in possibleTargets",
                    possibleCards.contains(oppGiant.getId()));
            Assert.assertFalse("Other player's graveyard card must not be in possibleTargets",
                    possibleCards.contains(ownBears.getId()));
        });

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Gaea's Blessing");
        addTarget(playerA, playerB);
        addTarget(playerA, "Hill Giant");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertGraveyardCount(playerA, "Grizzly Bears", 1);
        assertGraveyardCount(playerB, "Hill Giant", 0);
        assertGraveyardCount(playerA, "Gaea's Blessing", 1);
    }

    @Test
    public void test_TwoTargetGraveyardPossibleTargetsByAI_GoblinWelder() {
        // {T}: Choose target artifact a player controls and target artifact card in that player's graveyard.
        // If both targets are still legal as this ability resolves, that player simultaneously sacrifices
        // the artifact and returns the artifact card to the battlefield.
        addCard(Zone.BATTLEFIELD, playerA, "Goblin Welder");
        addCard(Zone.BATTLEFIELD, playerA, "Darksteel Relic");
        addCard(Zone.GRAVEYARD, playerA, "Wurmcoil Engine");
        addCard(Zone.BATTLEFIELD, playerB, "Sol Ring");

        runCode("verify AI playable options never pair opponent's artifact with own graveyard artifact", 1, PhaseStep.PRECOMBAT_MAIN, playerA, (info, player, game) -> {
            Permanent welder = getPermanent("Goblin Welder", playerA);
            Permanent oppSolRing = getPermanent("Sol Ring", playerB);
            Card ownWurmcoil = playerA.getGraveyard().getCards(game).stream()
                    .filter(card -> card.getName().equals("Wurmcoil Engine"))
                    .findFirst()
                    .orElse(null);
            Assert.assertNotNull(ownWurmcoil);

            ActivatedAbility welderAbility = (ActivatedAbility) welder.getAbilities(game).stream()
                    .filter(ability -> ability instanceof ActivatedAbility && ability.getRule().contains("Choose target artifact"))
                    .findFirst()
                    .orElse(null);
            Assert.assertNotNull("Goblin Welder ability must exist", welderAbility);

            List<Ability> options = playerA.getPlayableOptions(welderAbility.copy(), game);
            Assert.assertFalse("Goblin Welder must have a legal option using playerA's own artifact", options.isEmpty());
            for (Ability option : options) {
                UUID firstTarget = option.getTargets().get(0).getFirstTarget();
                UUID secondTarget = option.getTargets().get(1).getFirstTarget();
                Assert.assertFalse("Must not pair opponent's Sol Ring with playerA's Wurmcoil Engine",
                        oppSolRing.getId().equals(firstTarget) && ownWurmcoil.getId().equals(secondTarget));
            }
        });

        aiPlayStep(1, PhaseStep.PRECOMBAT_MAIN, playerA);

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertPermanentCount(playerB, "Sol Ring", 1);
        assertPermanentCount(playerA, "Wurmcoil Engine", 1);
        assertGraveyardCount(playerA, "Darksteel Relic", 1);
    }

    @Test
    public void test_GoblinWelderAIUsesOnlyItsControllerOwnedGraveyardCards() {
        addCard(Zone.BATTLEFIELD, playerA, "Goblin Welder");
        addCard(Zone.BATTLEFIELD, playerA, "Darksteel Relic");
        addCard(Zone.GRAVEYARD, playerA, "Wurmcoil Engine");
        addCard(Zone.GRAVEYARD, playerB, "Mycosynth Wellspring");

        aiPlayStep(1, PhaseStep.PRECOMBAT_MAIN, playerA);

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertPermanentCount(playerA, "Wurmcoil Engine", 1);
        assertGraveyardCount(playerA, "Darksteel Relic", 1);
        assertGraveyardCount(playerB, "Mycosynth Wellspring", 1);
        assertPermanentCount(playerB, "Mycosynth Wellspring", 0);
    }

    @Test
    public void test_GoblinWelderDoesNotResolveWithTargetsOwnedByDifferentPlayers() {
        addCard(Zone.BATTLEFIELD, playerA, "Goblin Welder");
        addCard(Zone.BATTLEFIELD, playerA, "Darksteel Relic");
        addCard(Zone.GRAVEYARD, playerB, "Wurmcoil Engine");

        runCode("verify Goblin Welder does not use mismatched targets", 1, PhaseStep.PRECOMBAT_MAIN, playerA, (info, player, game) -> {
            Permanent welder = getPermanent("Goblin Welder", playerA);
            Permanent relic = getPermanent("Darksteel Relic", playerA);
            Card opponentWurmcoil = playerB.getGraveyard().getCards(game).stream()
                    .filter(card -> card.getName().equals("Wurmcoil Engine"))
                    .findFirst()
                    .orElse(null);
            Assert.assertNotNull(opponentWurmcoil);

            ActivatedAbility welderAbility = (ActivatedAbility) welder.getAbilities(game).stream()
                    .filter(ability -> ability instanceof ActivatedAbility && ability.getRule().contains("Choose target artifact"))
                    .findFirst()
                    .orElse(null);
            Assert.assertNotNull("Goblin Welder ability must exist", welderAbility);

            ActivatedAbility abilityCopy = welderAbility.copy();
            abilityCopy.getTargets().get(0).addTarget(relic.getId(), abilityCopy, game);
            abilityCopy.getTargets().get(1).addTarget(opponentWurmcoil.getId(), abilityCopy, game);

            Assert.assertFalse("Mismatched target owners must not resolve",
                    abilityCopy.getEffects().get(0).apply(game, abilityCopy));
            Assert.assertNotNull("The artifact must not be sacrificed", game.getPermanent(relic.getId()));
            Assert.assertEquals("The opponent's card must remain in their graveyard",
                    Zone.GRAVEYARD, game.getState().getZone(opponentWurmcoil.getId()));
        });

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();
    }

    @Test
    public void test_TwoTargetGraveyardPossibleTargets_LodestoneBauble() {
        // {1}, {T}, Sacrifice Lodestone Bauble: Put up to four target basic land cards from a player's graveyard
        // on top of their library in any order. That player draws a card at the beginning of the next turn's upkeep.
        addCard(Zone.BATTLEFIELD, playerA, "Lodestone Bauble");
        addCard(Zone.BATTLEFIELD, playerA, "Island", 1);
        addCard(Zone.GRAVEYARD, playerA, "Plains");
        addCard(Zone.GRAVEYARD, playerB, "Forest");

        runCode("verify Lodestone Bauble second target possibleTargets only includes targeted player's graveyard", 1, PhaseStep.PRECOMBAT_MAIN, playerA, (info, player, game) -> {
            Permanent bauble = getPermanent("Lodestone Bauble", playerA);
            Card ownPlains = playerA.getGraveyard().getCards(game).stream()
                    .filter(card -> card.getName().equals("Plains"))
                    .findFirst()
                    .orElse(null);
            Card oppForest = playerB.getGraveyard().getCards(game).stream()
                    .filter(card -> card.getName().equals("Forest"))
                    .findFirst()
                    .orElse(null);
            Assert.assertNotNull(ownPlains);
            Assert.assertNotNull(oppForest);

            ActivatedAbility baubleAbility = (ActivatedAbility) bauble.getAbilities(game).stream()
                    .filter(ability -> ability instanceof ActivatedAbility && ability.getRule().contains("basic land"))
                    .findFirst()
                    .orElse(null);
            Assert.assertNotNull("Lodestone Bauble ability must exist", baubleAbility);

            ActivatedAbility abilityCopy = baubleAbility.copy();
            abilityCopy.getTargets().get(0).addTarget(playerB.getId(), abilityCopy, game);
            Set<UUID> possibleCards = abilityCopy.getTargets().get(1).possibleTargets(playerA.getId(), abilityCopy, game);
            Assert.assertTrue("Targeted player's basic land must be in possibleTargets",
                    possibleCards.contains(oppForest.getId()));
            Assert.assertFalse("Other player's basic land must not be in possibleTargets",
                    possibleCards.contains(ownPlains.getId()));
        });

        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{1}, {T}, Sacrifice");
        addTarget(playerA, playerB);
        addTarget(playerA, "Forest");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertGraveyardCount(playerA, "Plains", 1);
        assertGraveyardCount(playerB, "Forest", 0);
        assertGraveyardCount(playerA, "Lodestone Bauble", 1);
    }
}
