package org.mage.test.cards.abilities.activated;

import mage.abilities.Ability;
import mage.abilities.ActivatedAbility;
import mage.abilities.common.ActivateAsSorceryActivatedAbility;
import mage.abilities.costs.common.ExileTargetCost;
import mage.abilities.costs.common.PutCountersTargetCost;
import mage.abilities.costs.common.RemoveCountersSourceCost;
import mage.abilities.effects.common.continuous.ActivateAbilitiesAnyTimeYouCouldCastInstantEffect;
import mage.abilities.keyword.EmergeAbility;
import mage.abilities.keyword.ForetellAbility;
import mage.abilities.keyword.PlotAbility;
import mage.cards.Card;
import mage.constants.PhaseStep;
import mage.constants.Zone;
import mage.counters.CounterType;
import mage.filter.StaticFilters;
import mage.game.permanent.Permanent;
import mage.target.common.TargetControlledPermanent;
import org.junit.Assert;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestPlayerBase;

/**
 * 602.2
 * To activate an ability is to put it onto the stack and pay its costs, so that it will eventually
 * resolve and have its effect. Only an object’s controller (or its owner, if it doesn’t have a
 * controller) can activate its activated ability unless the object specifically says otherwise.
 * Activating an ability follows the steps listed below, in order. If, at any point during the activation
 * of an ability, a player is unable to comply with any of those steps, the activation is illegal; the
 * game returns to the moment before that ability started to be activated (see rule 734, “Handling
 * Illegal Actions”). Announcements and payments can’t be altered after they’ve been made.
 * <p>
 * 701.59a
 * To “collect evidence N” means to exile any number of cards from your graveyard with total mana value
 * N or greater.
 * <p>
 * 702.119a
 * Emerge represents two static abilities that function while the spell with emerge is on the stack.
 * “Emerge [cost]” means “You may cast this spell by paying [cost] and sacrificing a creature rather than
 * paying its mana cost” and “If you chose to pay this spell’s emerge cost, its total cost is reduced by
 * an amount of generic mana equal to the sacrificed creature’s mana value.” Casting a spell using its
 * emerge ability follows the rules for paying alternative costs in rules 601.2b and 601.2f–h.
 * <p>
 * 702.143a
 * Foretell is a keyword that functions while the card with foretell is in a player’s hand. Any time a
 * player has priority during their turn, that player may pay {2} and exile a card with foretell from
 * their hand face down. That player may look at that card as long as it remains in exile. They may cast
 * that card after the current turn has ended by paying any foretell cost it has rather than paying that
 * spell’s mana cost. Casting a spell this way follows the rules for paying alternative costs in rules
 * 601.2b and 601.2f–h.
 * <p>
 * 702.170a
 * Plot is a keyword ability that functions while the card with plot is in a player’s hand. “Plot [cost]”
 * means “Any time you have priority during your main phase while the stack is empty, you may exile this
 * card from your hand and pay [cost]. It becomes a plotted card.”
 *
 * @author JayDi85
 */
public class CanActivateNonOwnerControllerTest extends CardTestPlayerBase {

    @Test
    public void test_ActivateAnyPlayerAbilityAsInstant_Scandalmonger() {
        // {2}: Target player discards a card. Any player may activate this ability but only any time
        // they could cast a sorcery.
        addCard(Zone.BATTLEFIELD, playerB, "Scandalmonger"); // 3/3
        addCard(Zone.BATTLEFIELD, playerB, "Plains", 2);
        //
        addCard(Zone.BATTLEFIELD, playerA, "Plains", 2);
        addCard(Zone.HAND, playerA, "Grizzly Bears"); // 2/2
        addCard(Zone.HAND, playerB, "Hill Giant"); // 3/3

        // turn 2 (playerB's turn): only playerA's own instant-speed activation effect should let playerA
        // activate Scandalmonger's sorcery-speed ability during playerB's turn
        runCode("instant-speed activation permission applies only to the player who controls it", 2, PhaseStep.PRECOMBAT_MAIN, playerB, (info, player, game) -> {
            Permanent scandalmonger = getPermanent("Scandalmonger", playerB);
            ActivatedAbility ability = (ActivatedAbility) scandalmonger.getAbilities(game).stream()
                    .filter(a -> a instanceof ActivateAsSorceryActivatedAbility)
                    .findFirst()
                    .orElse(null);
            Assert.assertNotNull("Scandalmonger ability must exist", ability);

            Assert.assertFalse("playerA must not be able to activate sorcery-speed ability on playerB's turn",
                    ability.canActivate(playerA.getId(), game).canActivate());

            Ability playerBSource = ability.copy();
            playerBSource.setControllerId(playerB.getId());
            game.addEffect(new ActivateAbilitiesAnyTimeYouCouldCastInstantEffect(
                    ActivateAsSorceryActivatedAbility.class, "sorcery abilities"
            ), playerBSource);
            game.applyEffects();

            Assert.assertFalse("playerB's instant-speed effect must not let playerA activate Scandalmonger on playerB's turn",
                    ability.canActivate(playerA.getId(), game).canActivate());

            Ability playerASource = ability.copy();
            playerASource.setControllerId(playerA.getId());
            game.addEffect(new ActivateAbilitiesAnyTimeYouCouldCastInstantEffect(
                    ActivateAsSorceryActivatedAbility.class, "sorcery abilities"
            ), playerASource);
            game.applyEffects();

            Assert.assertTrue("playerA's instant-speed effect must let playerA activate Scandalmonger on playerB's turn",
                    ability.canActivate(playerA.getId(), game).canActivate());
        });

        setStrictChooseMode(true);
        setStopAt(2, PhaseStep.BEGIN_COMBAT);
        execute();
    }

    @Test
    public void test_EmergeStolenSpell_OwnCreature() {
        // At the beginning of your upkeep, choose target opponent. You may play cards from that player's
        // hand this turn.
        addCard(Zone.BATTLEFIELD, playerA, "Sen Triplets"); // 3/3
        addCard(Zone.BATTLEFIELD, playerA, "Forest", 1);
        //
        addCard(Zone.BATTLEFIELD, playerA, "Colossal Dreadmaw"); // 6/6, mana value 6 for emerge
        // Emerge {6}{G}
        // When you cast this spell, create two 1/1 green Insect creature tokens.
        addCard(Zone.HAND, playerB, "It of the Horrid Swarm"); // {8}

        addTarget(playerA, playerB); // target for Sen Triplets upkeep trigger

        runCode("playerA can cast stolen It of the Horrid Swarm with emerge using own creature", 1, PhaseStep.PRECOMBAT_MAIN, playerA, (info, player, game) -> {
            Card swarm = playerB.getHand().getCards(game).stream()
                    .filter(card -> card.getName().equals("It of the Horrid Swarm"))
                    .findFirst()
                    .orElse(null);
            Assert.assertNotNull(swarm);

            EmergeAbility emerge = swarm.getAbilities(game).stream()
                    .filter(a -> a instanceof EmergeAbility)
                    .map(a -> (EmergeAbility) a)
                    .findFirst()
                    .orElse(null);
            Assert.assertNotNull(emerge);

            Assert.assertTrue("playerA must be able to emerge using playerA's Colossal Dreadmaw and Forest",
                    emerge.canActivate(playerA.getId(), game).canActivate());
        });

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "It of the Horrid Swarm with emerge");
        setChoice(playerA, "Colossal Dreadmaw"); // sacrifice for emerge cost reduction

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertPermanentCount(playerA, "It of the Horrid Swarm", 1);
        assertPermanentCount(playerA, "Insect Token", 2);
        assertGraveyardCount(playerA, "Colossal Dreadmaw", 1);
    }

    @Test
    public void test_EmergeStolenSpell_OnlyOpponentControlsCreature() {
        skipInitShuffling();

        // Look at the top two cards of target opponent's library. Exile one of them face down and put the
        // other on the bottom of that library. You may look at and play the exiled card for as long as it
        // remains exiled, and mana of any type can be spent to cast that spell.
        addCard(Zone.HAND, playerA, "Siphon Insight"); // {U}{B}
        addCard(Zone.BATTLEFIELD, playerA, "Island", 1);
        addCard(Zone.BATTLEFIELD, playerA, "Swamp", 1);
        //
        addCard(Zone.BATTLEFIELD, playerA, "Forest", 2);
        addCard(Zone.BATTLEFIELD, playerB, "Colossal Dreadmaw"); // 6/6, opponent's only creature
        addCard(Zone.LIBRARY, playerB, "Plains"); // second card
        // Emerge {6}{G}
        addCard(Zone.LIBRARY, playerB, "It of the Horrid Swarm"); // {8}, top of library

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Siphon Insight", playerB);
        setChoice(playerA, "It of the Horrid Swarm"); // exile face down
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);

        checkPlayableAbility("cannot cast stolen spell with emerge without controlling a creature",
                1, PhaseStep.PRECOMBAT_MAIN, playerA, "It of the Horrid Swarm with emerge", false);

        runCode("playerA cannot emerge stolen card when only opponent controls a creature", 1, PhaseStep.PRECOMBAT_MAIN, playerA, (info, player, game) -> {
            Card swarm = game.getExile().getAllCards(game).stream()
                    .filter(card -> card.getName().equals("It of the Horrid Swarm"))
                    .findFirst()
                    .orElse(null);
            Assert.assertNotNull(swarm);

            EmergeAbility emerge = swarm.getAbilities(game).stream()
                    .filter(a -> a instanceof EmergeAbility)
                    .map(a -> (EmergeAbility) a)
                    .findFirst()
                    .orElse(null);
            Assert.assertNotNull(emerge);

            Assert.assertFalse("playerA must not be able to emerge using playerB's Colossal Dreadmaw",
                    emerge.canActivate(playerA.getId(), game).canActivate());
        });

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();
    }

    @Test
    public void test_ForetellOnOpponentsTurn_CosmosCharger() {
        // Foretelling cards from your hand costs {1} less and can be done on any player's turn.
        addCard(Zone.BATTLEFIELD, playerA, "Cosmos Charger"); // 3/3
        // Foretell {0}
        addCard(Zone.HAND, playerA, "Scorn Effigy"); // {3}
        addCard(Zone.BATTLEFIELD, playerA, "Wastes", 1);
        //
        // Foretell {0}
        addCard(Zone.HAND, playerB, "Scorn Effigy"); // {3}
        addCard(Zone.BATTLEFIELD, playerB, "Wastes", 2);

        // turn 1 (playerA's turn): playerB does not control Cosmos Charger and cannot foretell
        checkPlayableAbility("opponent cannot foretell during playerA's turn",
                1, PhaseStep.PRECOMBAT_MAIN, playerB, "Foretell", false);

        runCode("opponent cannot foretell using playerA's Cosmos Charger", 1, PhaseStep.PRECOMBAT_MAIN, playerA, (info, player, game) -> {
            Card playerBEffigy = playerB.getHand().getCards(game).stream()
                    .filter(card -> card.getName().equals("Scorn Effigy"))
                    .findFirst()
                    .orElse(null);
            Assert.assertNotNull(playerBEffigy);

            ForetellAbility playerBForetell = playerBEffigy.getAbilities(game).stream()
                    .filter(a -> a instanceof ForetellAbility)
                    .map(a -> (ForetellAbility) a)
                    .findFirst()
                    .orElse(null);
            Assert.assertNotNull(playerBForetell);
            Assert.assertFalse("Cosmos Charger must not allow an opponent to foretell on playerA's turn",
                    playerBForetell.canActivate(playerB.getId(), game).canActivate());
        });

        // turn 2 (playerB's turn): playerA controls Cosmos Charger and can foretell on opponent's turn
        activateAbility(2, PhaseStep.UPKEEP, playerA, "Foretell");

        setStrictChooseMode(true);
        setStopAt(2, PhaseStep.PRECOMBAT_MAIN);
        execute();

        assertExileCount(playerA, "Scorn Effigy", 1);
        assertHandCount(playerB, "Scorn Effigy", 1);
    }

    @Test
    public void test_PlotFromTopOfLibrary_FblthpLostOnTheRange() {
        skipInitShuffling();

        // The top card of your library has plot. The plot cost is equal to its mana cost.
        // You may plot nonland cards from the top of your library.
        addCard(Zone.BATTLEFIELD, playerA, "Fblthp, Lost on the Range"); // 1/1
        addCard(Zone.BATTLEFIELD, playerA, "Forest", 2);
        //
        addCard(Zone.LIBRARY, playerA, "Grizzly Bears"); // {1}{G}, top of library
        addCard(Zone.BATTLEFIELD, playerB, "Forest", 2);

        runCode("only the player with top-of-library plot permission can plot the top card", 1, PhaseStep.PRECOMBAT_MAIN, playerA, (info, player, game) -> {
            Card topCard = playerA.getLibrary().getFromTop(game);
            Assert.assertNotNull(topCard);
            Assert.assertEquals("Grizzly Bears", topCard.getName());

            PlotAbility plotAbility = topCard.getAbilities(game).stream()
                    .filter(a -> a instanceof PlotAbility)
                    .map(a -> (PlotAbility) a)
                    .findFirst()
                    .orElse(null);
            Assert.assertNotNull("Top card of playerA's library must have plot from Fblthp", plotAbility);

            PlotAbility foreignPlot = plotAbility.copy();
            foreignPlot.setControllerId(playerB.getId());
            Assert.assertTrue("playerA must be allowed to plot the top card of their library",
                    foreignPlot.canActivate(playerA.getId(), game).canActivate());

            Assert.assertFalse("playerB without Fblthp must not be allowed to plot from top of library",
                    plotAbility.canActivate(playerB.getId(), game).canActivate());
        });

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();
    }

    @Test
    public void test_WardCollectEvidence_TriggersPayingPlayer_AxebaneFerox() {
        // Ward—Collect evidence 4.
        addCard(Zone.BATTLEFIELD, playerB, "Axebane Ferox"); // 4/4
        // Whenever you collect evidence, investigate.
        addCard(Zone.BATTLEFIELD, playerB, "Evidence Examiner"); // 2/2
        //
        // Whenever you collect evidence, investigate.
        addCard(Zone.BATTLEFIELD, playerA, "Evidence Examiner"); // 2/2
        // Lightning Bolt deals 3 damage to any target.
        addCard(Zone.HAND, playerA, "Lightning Bolt"); // {R}
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 1);
        addCard(Zone.GRAVEYARD, playerA, "Hill Giant"); // mana value 4 for collect evidence 4

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Lightning Bolt", "Axebane Ferox");
        setChoice(playerA, true); // pay ward cost (collect evidence 4)
        setChoice(playerA, "Hill Giant"); // exile from graveyard for collect evidence

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertExileCount(playerA, "Hill Giant", 1);
        assertPermanentCount(playerA, "Clue Token", 1);
        assertPermanentCount(playerB, "Clue Token", 0);
        assertDamageReceived(playerB, "Axebane Ferox", 3);
    }

    @Test
    public void test_PayExileCreatureCost_OtherPlayerAbility() {
        addCard(Zone.BATTLEFIELD, playerA, "Grizzly Bears"); // 2/2 to exile as cost
        //
        addCard(Zone.BATTLEFIELD, playerB, "Hill Giant"); // 3/3 ability source

        setChoice(playerA, "Grizzly Bears"); // exile creature cost

        runCode("paying player can pay exile-creature cost on another player's ability", 1, PhaseStep.PRECOMBAT_MAIN, playerA, (info, player, game) -> {
            Permanent hillGiant = getPermanent("Hill Giant", playerB);
            Ability foreignAbility = hillGiant.getSpellAbility().copy();
            foreignAbility.setSourceId(hillGiant.getId());
            foreignAbility.setControllerId(null);

            ExileTargetCost exileCost = new ExileTargetCost(new TargetControlledPermanent(StaticFilters.FILTER_CONTROLLED_CREATURE));
            Assert.assertTrue("Paying player must be able to pay exile-creature cost",
                    exileCost.pay(foreignAbility, game, foreignAbility, playerA.getId(), false, null));
        });

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertExileCount(playerA, "Grizzly Bears", 1);
    }

    @Test
    public void test_PayPutCounterCost_OtherPlayerAbility() {
        addCard(Zone.BATTLEFIELD, playerA, "Runeclaw Bear"); // 2/2 to receive counter as cost
        //
        addCard(Zone.BATTLEFIELD, playerB, "Hill Giant"); // 3/3 ability source

        setChoice(playerA, "Runeclaw Bear"); // put +1/+1 counter cost

        runCode("paying player can pay put-counter cost on another player's ability", 1, PhaseStep.PRECOMBAT_MAIN, playerA, (info, player, game) -> {
            Permanent hillGiant = getPermanent("Hill Giant", playerB);
            Ability foreignAbility = hillGiant.getSpellAbility().copy();
            foreignAbility.setSourceId(hillGiant.getId());
            foreignAbility.setControllerId(null);

            PutCountersTargetCost putCountersCost = new PutCountersTargetCost(CounterType.P1P1.createInstance());
            Assert.assertTrue("Paying player must be able to pay put-counter cost",
                    putCountersCost.pay(foreignAbility, game, foreignAbility, playerA.getId(), false, null));
        });

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertCounterCount(playerA, "Runeclaw Bear", CounterType.P1P1, 1);
    }

    @Test
    public void test_PayRemoveCounterCost_OtherPlayerAbility() {
        addCard(Zone.BATTLEFIELD, playerB, "Hill Giant"); // 3/3 with two counter kinds

        addCounters(1, PhaseStep.UPKEEP, playerB, "Hill Giant", CounterType.P1P1, 1);
        addCounters(1, PhaseStep.UPKEEP, playerB, "Hill Giant", CounterType.CHARGE, 1);

        setChoiceAmount(playerA, 1, 0); // paying player chooses which counter to remove

        runCode("paying player chooses which counter to remove from source", 1, PhaseStep.PRECOMBAT_MAIN, playerA, (info, player, game) -> {
            Permanent hillGiant = getPermanent("Hill Giant", playerB);
            Ability playerBSource = hillGiant.getSpellAbility().copy();
            playerBSource.setSourceId(hillGiant.getId());
            playerBSource.setControllerId(playerB.getId());

            RemoveCountersSourceCost removeCountersCost = new RemoveCountersSourceCost(1);
            Assert.assertTrue("Paying player must be prompted to remove a counter",
                    removeCountersCost.pay(playerBSource, game, playerBSource, playerA.getId(), false, null));
            Assert.assertEquals("Exactly one counter must remain after removing one of two",
                    2 - 1, hillGiant.getCounters(game).getTotalCount());
        });

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();
    }
}
