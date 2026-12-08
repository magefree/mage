package org.mage.test.AI.basic;

import mage.abilities.Ability;
import mage.abilities.Mode;
import mage.abilities.SpellAbility;
import mage.cards.Card;
import mage.constants.PhaseStep;
import mage.constants.Zone;
import mage.counters.CounterType;
import mage.game.permanent.Permanent;
import org.junit.Assert;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestPlayerBaseWithAIHelps;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * 109.5
 * The words “you” and “your” on an object refer to the object’s controller, its would-be controller
 * (if a player is attempting to play, cast, or activate it), or its owner (if it has no controller).
 * For a static ability, this is the current controller of the object it’s on. For an activated ability,
 * this is the player who activated the ability. For a triggered ability, this is the controller of the
 * object when the ability triggered, unless it’s a delayed triggered ability. To determine the controller
 * of a delayed triggered ability, see rules 603.7d–g.
 * 
 * P.S. There aren't normal way to test AI inner methods and logic, so use runCode instead
 *
 * @author JayDi85
 */
public class StolenSpellTargetingAITest extends CardTestPlayerBaseWithAIHelps {

    @Test
    public void test_CastStolenSpell_BrainstealerDragon_GhostlyFlicker() {
        skipInitShuffling();

        // At the beginning of your end step, exile the top card of each opponent's library. You may play
        // those cards for as long as they remain exiled. If you cast a spell this way, you may spend mana
        // as though it were mana of any color to cast it.
        addCard(Zone.BATTLEFIELD, playerA, "Brainstealer Dragon"); // 6/6
        addCard(Zone.BATTLEFIELD, playerA, "Island", 3);
        //
        // Exile two target artifacts, creatures, and/or lands you control, then return those cards to the
        // battlefield under your control.
        addCard(Zone.LIBRARY, playerB, "Ghostly Flicker"); // {2}{U}, top of library
        addCard(Zone.BATTLEFIELD, playerB, "Forest", 2);
        addCard(Zone.BATTLEFIELD, playerB, "Mountain", 2);

        // turn 1 end step: Brainstealer Dragon exiles Ghostly Flicker from playerB's library
        runCode("AI options for stolen Ghostly Flicker must target only playerA permanents", 3, PhaseStep.PRECOMBAT_MAIN, playerA, (info, player, game) -> {
            Card flicker = game.getExile().getAllCards(game).stream()
                    .filter(card -> card.getName().equals("Ghostly Flicker"))
                    .findFirst()
                    .orElse(null);
            Assert.assertNotNull("Ghostly Flicker must be exiled by Brainstealer Dragon", flicker);

            SpellAbility castAbility = flicker.getSpellAbility().copy();
            List<Ability> options = playerA.getPlayableOptions(castAbility, game);
            Assert.assertFalse("AI must find legal target options for stolen Ghostly Flicker", options.isEmpty());

            for (Ability option : options) {
                List<UUID> chosenTargets = option.getTargets().get(0).getTargets();
                Assert.assertEquals("Ghostly Flicker must choose 2 targets", 2, chosenTargets.size());
                for (UUID targetId : chosenTargets) {
                    Permanent permanent = game.getPermanent(targetId);
                    Assert.assertNotNull("Target must be a permanent on the battlefield", permanent);
                    Assert.assertEquals("Stolen Ghostly Flicker must target only playerA's permanents, not " + permanent.getName(),
                            playerA.getId(), permanent.getControllerId());
                }
            }
        });

        setStrictChooseMode(true);
        setStopAt(3, PhaseStep.BEGIN_COMBAT);
        execute();
    }

    @Test
    public void test_CastStolenSpell_SenTriplets_CyclonicRift() {
        // At the beginning of your upkeep, choose target opponent. This turn, that player can't cast
        // spells or activate abilities and plays with their hand revealed. You may play cards from that
        // player's hand this turn.
        addCard(Zone.BATTLEFIELD, playerA, "Sen Triplets"); // 3/3
        addCard(Zone.BATTLEFIELD, playerA, "Island", 2);
        //
        addCard(Zone.BATTLEFIELD, playerA, "Grizzly Bears"); // 2/2
        addCard(Zone.BATTLEFIELD, playerB, "Hill Giant"); // 3/3
        // Return target nonland permanent you don't control to its owner's hand.
        addCard(Zone.HAND, playerB, "Cyclonic Rift"); // {1}{U}

        addTarget(playerA, playerB); // target for Sen Triplets upkeep trigger

        runCode("AI options for stolen Cyclonic Rift must target only playerB's nonland permanent", 1, PhaseStep.PRECOMBAT_MAIN, playerA, (info, player, game) -> {
            Card rift = playerB.getHand().getCards(game).stream()
                    .filter(card -> card.getName().equals("Cyclonic Rift"))
                    .findFirst()
                    .orElse(null);
            Assert.assertNotNull(rift);

            Permanent hillGiant = getPermanent("Hill Giant", playerB);
            SpellAbility castAbility = rift.getSpellAbility().copy();
            List<Ability> options = playerA.getPlayableOptions(castAbility, game);
            Assert.assertEquals("AI must have exactly one legal target option (Hill Giant)", 1, options.size());
            Assert.assertEquals("Stolen Cyclonic Rift must target playerB's Hill Giant",
                    hillGiant.getId(), options.get(0).getFirstTarget());
        });

        aiPlayStep(1, PhaseStep.PRECOMBAT_MAIN, playerA);

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertPermanentCount(playerA, "Sen Triplets", 1);
        assertPermanentCount(playerA, "Grizzly Bears", 1);
        assertPermanentCount(playerB, "Hill Giant", 0);
        assertHandCount(playerB, "Hill Giant", 1);
        assertGraveyardCount(playerB, "Cyclonic Rift", 1);
    }

    @Test
    public void test_CastStolenModalSpell_SenTriplets_SettleBeyondReality() {
        // At the beginning of your upkeep, choose target opponent. You may play cards from that player's
        // hand this turn.
        addCard(Zone.BATTLEFIELD, playerA, "Sen Triplets"); // 3/3
        addCard(Zone.BATTLEFIELD, playerA, "Plains", 5);
        //
        // Choose one or both —
        // • Exile target creature you don't control.
        // • Exile target creature you control, then return it to the battlefield under its owner's control.
        addCard(Zone.HAND, playerB, "Settle Beyond Reality"); // {4}{W}

        addTarget(playerA, playerB); // target for Sen Triplets upkeep trigger

        runCode("AI mode choice for stolen Settle Beyond Reality must see only playerA's own creature mode", 1, PhaseStep.PRECOMBAT_MAIN, playerA, (info, player, game) -> {
            Card settle = playerB.getHand().getCards(game).stream()
                    .filter(card -> card.getName().equals("Settle Beyond Reality"))
                    .findFirst()
                    .orElse(null);
            Assert.assertNotNull(settle);

            Permanent senTriplets = getPermanent("Sen Triplets", playerA);
            SpellAbility castAbility = settle.getSpellAbility().copy();
            List<Ability> options = playerA.getPlayableOptions(castAbility, game);
            Assert.assertEquals("Only the 'creature you control' mode should be available to playerA", 1, options.size());

            Ability chosenOption = options.get(0);
            Assert.assertEquals("Only one mode should be selected", 1, chosenOption.getModes().getSelectedModes().size());
            UUID selectedModeId = chosenOption.getModes().getSelectedModes().iterator().next();
            Mode selectedMode = chosenOption.getModes().get(selectedModeId);
            Assert.assertTrue("Selected mode must be the flicker-own-creature mode, got: " + selectedMode.getEffects().getText(selectedMode),
                    selectedMode.getEffects().getText(selectedMode).contains("return"));
            Assert.assertEquals("Selected mode must target playerA's Sen Triplets",
                    senTriplets.getId(), selectedMode.getTargets().get(0).getFirstTarget());
        });

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();
    }

    @Test
    public void test_CastStolenDistributeCounters_SenTriplets_StormTheSeedcore() {
        // At the beginning of your upkeep, choose target opponent. You may play cards from that player's
        // hand this turn.
        addCard(Zone.BATTLEFIELD, playerA, "Sen Triplets"); // 3/3
        addCard(Zone.BATTLEFIELD, playerA, "Forest", 4);
        //
        addCard(Zone.BATTLEFIELD, playerB, "Hill Giant"); // 3/3
        // Distribute four +1/+1 counters among up to four target creatures you control. Creatures you
        // control gain vigilance and trample until end of turn.
        addCard(Zone.HAND, playerB, "Storm the Seedcore"); // {2}{G}{G}

        addTarget(playerA, playerB); // target for Sen Triplets upkeep trigger

        runCode("AI options for stolen Storm the Seedcore must target only playerA's creature", 1, PhaseStep.PRECOMBAT_MAIN, playerA, (info, player, game) -> {
            Card storm = playerB.getHand().getCards(game).stream()
                    .filter(card -> card.getName().equals("Storm the Seedcore"))
                    .findFirst()
                    .orElse(null);
            Assert.assertNotNull(storm);

            Permanent senTriplets = getPermanent("Sen Triplets", playerA);
            SpellAbility castAbility = storm.getSpellAbility().copy();
            List<Ability> options = playerA.getPlayableOptions(castAbility, game);
            Assert.assertFalse("AI must find legal target options for stolen Storm the Seedcore", options.isEmpty());

            for (Ability option : options) {
                List<UUID> chosenTargets = option.getTargets().get(0).getTargets();
                Assert.assertEquals("Only playerA's single creature can be targeted", 1, chosenTargets.size());
                Assert.assertEquals("Stolen Storm the Seedcore must target playerA's Sen Triplets",
                        senTriplets.getId(), chosenTargets.get(0));
            }
        });

        aiPlayStep(1, PhaseStep.PRECOMBAT_MAIN, playerA);

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertCounterCount(playerA, "Sen Triplets", CounterType.P1P1, 4);
        assertCounterCount(playerB, "Hill Giant", CounterType.P1P1, 0);
        assertGraveyardCount(playerB, "Storm the Seedcore", 1);
    }

    @Test
    public void test_CastStolenVariableDamage_BrainstealerDragon_Fireball() {
        skipInitShuffling();

        // At the beginning of your end step, exile the top card of each opponent's library. You may play
        // those cards for as long as they remain exiled.
        addCard(Zone.BATTLEFIELD, playerA, "Brainstealer Dragon"); // 6/6
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 2);
        //
        // Hexproof
        addCard(Zone.BATTLEFIELD, playerA, "Slippery Bogle"); // 1/1
        // You have hexproof.
        addCard(Zone.BATTLEFIELD, playerB, "Leyline of Sanctity");
        // Fireball deals X damage divided evenly, rounded down, among any number of targets.
        addCard(Zone.LIBRARY, playerB, "Fireball"); // {X}{R}, top of library

        // turn 1 end step: Brainstealer Dragon exiles Fireball from playerB's library
        runCode("AI options for stolen Fireball must respect hexproof from playerA's perspective", 3, PhaseStep.PRECOMBAT_MAIN, playerA, (info, player, game) -> {
            Card fireball = game.getExile().getAllCards(game).stream()
                    .filter(card -> card.getName().equals("Fireball"))
                    .findFirst()
                    .orElse(null);
            Assert.assertNotNull("Fireball must be exiled by Brainstealer Dragon", fireball);

            Permanent bogle = getPermanent("Slippery Bogle", playerA);
            SpellAbility castAbility = fireball.getSpellAbility().copy();
            castAbility.setCostsTag("X", 1);

            List<Ability> options = playerA.getPlayableOptions(castAbility, game);
            Assert.assertFalse("AI must find legal target options for stolen Fireball", options.isEmpty());

            Set<UUID> allTargets = new HashSet<>();
            for (Ability option : options) {
                allTargets.addAll(option.getTargets().get(0).getTargets());
            }
            Assert.assertTrue("playerA must be able to target their own hexproof Slippery Bogle with stolen Fireball",
                    allTargets.contains(bogle.getId()));
            Assert.assertFalse("playerA must not be able to target hexproof opponent playerB with stolen Fireball",
                    allTargets.contains(playerB.getId()));
        });

        setStrictChooseMode(true);
        setStopAt(3, PhaseStep.BEGIN_COMBAT);
        execute();
    }
}
