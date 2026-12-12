package org.mage.test.cards.targets;

import mage.abilities.Ability;
import mage.cards.AdventureCard;
import mage.cards.Card;
import mage.constants.CardType;
import mage.constants.PhaseStep;
import mage.constants.TargetController;
import mage.constants.Zone;
import mage.counters.CounterType;
import mage.filter.FilterPermanent;
import mage.filter.FilterPlayer;
import mage.filter.StaticFilters;
import mage.filter.common.FilterCreaturePermanent;
import mage.filter.common.FilterPermanentOrPlayer;
import mage.filter.common.FilterPermanentOrPlayerWithCounter;
import mage.filter.common.FilterSpellOrPermanent;
import mage.filter.predicate.mageobject.NamePredicate;
import mage.filter.predicate.other.PlayerIdPredicate;
import mage.target.Target;
import mage.target.common.TargetDefender;
import mage.target.common.TargetOpponentsChoicePermanent;
import mage.target.common.TargetPermanentOrPlayer;
import mage.target.common.TargetSpellOrPermanent;
import org.junit.Assert;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestPlayerBase;

import java.util.Collections;
import java.util.UUID;

/**
 * 115.10a
 * Just because an object or player is being affected by a spell or ability doesn’t make that object or
 * player a target of that spell or ability. Unless that object or player is identified by the word
 * “target” in the text of that spell or ability, or the rule for that keyword ability, it’s not a target.
 * <p>
 * 702.11b
 * “Hexproof” on a permanent means “This permanent can’t be the target of spells or abilities your
 * opponents control.”
 * <p>
 * 702.11c
 * “Hexproof” on a player means “You can’t be the target of spells or abilities your opponents control.”
 * <p>
 * 702.16b
 * A permanent or player with protection can’t be targeted by spells with the stated quality and can’t
 * be targeted by abilities from a source with the stated quality.
 *
 * @author JayDi85
 */
public class TargetNotTargetCanChooseTest extends CardTestPlayerBase {

    @Test
    public void test_ChooseHexproofOpponent_WithoutTargeting() {
        // Lightning Bolt deals 3 damage to any target.
        addCard(Zone.HAND, playerA, "Lightning Bolt"); // {R}
        //
        // You have hexproof.
        addCard(Zone.BATTLEFIELD, playerB, "Leyline of Sanctity");

        runCode("choose hexproof opponent with and without targeting", 1, PhaseStep.PRECOMBAT_MAIN, playerA, (info, player, game) -> {
            Card bolt = playerA.getHand().getCards(game).stream()
                    .filter(card -> card.getName().equals("Lightning Bolt"))
                    .findFirst()
                    .orElse(null);
            Assert.assertNotNull(bolt);
            Ability source = bolt.getSpellAbility();

            FilterPermanent noPermanent = new FilterPermanent();
            noPermanent.add(CardType.CONSPIRACY.getPredicate());
            FilterPlayer opponentFilter = new FilterPlayer("opponent");
            opponentFilter.add(TargetController.OPPONENT.getPlayerPredicate());
            FilterPermanentOrPlayer opponentOnly = new FilterPermanentOrPlayer("opponent", noPermanent, opponentFilter);

            Assert.assertTrue("Non-targeting choice must include an opponent with hexproof",
                    new TargetPermanentOrPlayer(1, 1, opponentOnly, true).canChoose(playerA.getId(), source, game));
            Assert.assertFalse("Targeting choice must exclude an opponent with hexproof",
                    new TargetPermanentOrPlayer(1, 1, opponentOnly, false).canChoose(playerA.getId(), source, game));

            Assert.assertTrue("Choosing a defender to attack does not target and must include an opponent with hexproof",
                    new TargetDefender(Collections.singleton(playerB.getId())).canChoose(playerA.getId(), source, game));
        });

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();
    }

    @Test
    public void test_ChooseHexproofAndProtectedCreature_WithoutTargeting() {
        // Destroy target nonblack creature.
        addCard(Zone.HAND, playerA, "Doom Blade"); // {1}{B}
        //
        // Hexproof
        addCard(Zone.BATTLEFIELD, playerB, "Slippery Bogle"); // 1/1
        // Protection from black
        addCard(Zone.BATTLEFIELD, playerB, "White Knight"); // 2/2

        runCode("choose hexproof and protected creatures with and without targeting", 1, PhaseStep.PRECOMBAT_MAIN, playerA, (info, player, game) -> {
            Card doomBlade = playerA.getHand().getCards(game).stream()
                    .filter(card -> card.getName().equals("Doom Blade"))
                    .findFirst()
                    .orElse(null);
            Assert.assertNotNull(doomBlade);
            Ability source = doomBlade.getSpellAbility();

            FilterPlayer noPlayer = new FilterPlayer();
            noPlayer.add(new PlayerIdPredicate(UUID.randomUUID()));

            FilterCreaturePermanent bogleFilter = new FilterCreaturePermanent("Slippery Bogle");
            bogleFilter.add(new NamePredicate("Slippery Bogle"));
            FilterPermanentOrPlayer bogleOnly = new FilterPermanentOrPlayer("Slippery Bogle", bogleFilter, noPlayer);

            Assert.assertTrue("Non-targeting choice must include a creature with hexproof",
                    new TargetPermanentOrPlayer(1, 1, bogleOnly, true).canChoose(playerA.getId(), source, game));
            Assert.assertFalse("Targeting choice must exclude a creature with hexproof",
                    new TargetPermanentOrPlayer(1, 1, bogleOnly, false).canChoose(playerA.getId(), source, game));

            FilterCreaturePermanent knightFilter = new FilterCreaturePermanent("White Knight");
            knightFilter.add(new NamePredicate("White Knight"));
            FilterPermanentOrPlayer knightOnly = new FilterPermanentOrPlayer("White Knight", knightFilter, noPlayer);

            Assert.assertTrue("Non-targeting choice must include a creature with protection from black",
                    new TargetPermanentOrPlayer(1, 1, knightOnly, true).canChoose(playerA.getId(), source, game));
            Assert.assertFalse("Targeting choice must exclude a creature with protection from black",
                    new TargetPermanentOrPlayer(1, 1, knightOnly, false).canChoose(playerA.getId(), source, game));
        });

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();
    }

    @Test
    public void test_Proliferate_HexproofCreature() {
        // Proliferate. Draw a card.
        addCard(Zone.HAND, playerA, "Contentious Plan"); // {1}{U}
        addCard(Zone.BATTLEFIELD, playerA, "Island", 2);
        //
        // Hexproof
        addCard(Zone.BATTLEFIELD, playerB, "Slippery Bogle"); // 1/1

        addCounters(1, PhaseStep.UPKEEP, playerB, "Slippery Bogle", CounterType.P1P1, 1);

        runCode("proliferate choice must see opponent's hexproof creature with a counter", 1, PhaseStep.PRECOMBAT_MAIN, playerA, (info, player, game) -> {
            Card plan = playerA.getHand().getCards(game).stream()
                    .filter(card -> card.getName().equals("Contentious Plan"))
                    .findFirst()
                    .orElse(null);
            Assert.assertNotNull(plan);

            TargetPermanentOrPlayer proliferateTarget = new TargetPermanentOrPlayer(
                    0, Integer.MAX_VALUE, new FilterPermanentOrPlayerWithCounter(), true
            );
            Assert.assertTrue("Proliferate does not target and must include an opponent's hexproof creature",
                    proliferateTarget.canChoose(playerA.getId(), plan.getSpellAbility(), game));
        });

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Contentious Plan");
        setChoice(playerA, "Slippery Bogle"); // proliferate the +1/+1 counter

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertCounterCount(playerB, "Slippery Bogle", CounterType.P1P1, 1 + 1);
    }

    @Test
    public void test_ChooseSpellOrPermanent_HexproofCreature() {
        // Lightning Bolt deals 3 damage to any target.
        addCard(Zone.HAND, playerA, "Lightning Bolt"); // {R}
        //
        // Hexproof
        addCard(Zone.BATTLEFIELD, playerB, "Slippery Bogle"); // 1/1

        runCode("choose spell or permanent with and without targeting", 1, PhaseStep.PRECOMBAT_MAIN, playerA, (info, player, game) -> {
            Card bolt = playerA.getHand().getCards(game).stream()
                    .filter(card -> card.getName().equals("Lightning Bolt"))
                    .findFirst()
                    .orElse(null);
            Assert.assertNotNull(bolt);
            Ability source = bolt.getSpellAbility();

            FilterSpellOrPermanent creatureFilter = new FilterSpellOrPermanent("creature");
            creatureFilter.setPermanentFilter(new FilterCreaturePermanent());

            Assert.assertTrue("Non-targeting spell-or-permanent choice must include a hexproof creature",
                    new TargetSpellOrPermanent(1, 1, creatureFilter, true).canChoose(playerA.getId(), source, game));
            Assert.assertFalse("Targeting spell-or-permanent choice must exclude a hexproof creature",
                    new TargetSpellOrPermanent(1, 1, creatureFilter, false).canChoose(playerA.getId(), source, game));
        });

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();
    }

    @Test
    public void test_ChooseOpponentsChoicePermanent_HexproofCreature() {
        // Lightning Bolt deals 3 damage to any target.
        addCard(Zone.HAND, playerA, "Lightning Bolt"); // {R}
        //
        // Hexproof
        addCard(Zone.BATTLEFIELD, playerB, "Slippery Bogle"); // 1/1

        runCode("choose opponent's choice permanent with and without targeting", 1, PhaseStep.PRECOMBAT_MAIN, playerA, (info, player, game) -> {
            Card bolt = playerA.getHand().getCards(game).stream()
                    .filter(card -> card.getName().equals("Lightning Bolt"))
                    .findFirst()
                    .orElse(null);
            Assert.assertNotNull(bolt);
            Ability source = bolt.getSpellAbility();

            Assert.assertTrue("Non-targeting opponent-choice permanent must include a hexproof creature",
                    new TargetOpponentsChoicePermanent(1, 1, StaticFilters.FILTER_CONTROLLED_CREATURE, true)
                            .canChoose(playerA.getId(), source, game));
            Assert.assertFalse("Targeting opponent-choice permanent must exclude a hexproof creature",
                    new TargetOpponentsChoicePermanent(1, 1, StaticFilters.FILTER_CONTROLLED_CREATURE, false)
                            .canChoose(playerA.getId(), source, game));
        });

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();
    }

    @Test
    public void test_ExchangeControlSharedCardType_HexproofCreatures() {
        // Exchange control of two target permanents that share a permanent type.
        addCard(Zone.HAND, playerA, "Role Reversal"); // {U}{U}{R}
        // Exchange control of two target permanents that share a card type.
        addCard(Zone.HAND, playerA, "Shifting Loyalties"); // {5}{U}
        // Burglar's Plot: Exchange control of two target nonland permanents that share a card type.
        addCard(Zone.HAND, playerA, "Bilbo, Luckwearer"); // {4}{U} adventure
        //
        // Hexproof
        addCard(Zone.BATTLEFIELD, playerB, "Slippery Bogle"); // 1/1
        // Hexproof
        addCard(Zone.BATTLEFIELD, playerB, "Gladecover Scout"); // 1/1

        runCode("choose shared-type permanents with and without targeting", 1, PhaseStep.PRECOMBAT_MAIN, playerA, (info, player, game) -> {
            for (String cardName : new String[]{"Role Reversal", "Shifting Loyalties", "Bilbo, Luckwearer"}) {
                Card card = playerA.getHand().getCards(game).stream()
                        .filter(c -> c.getName().equals(cardName))
                        .findFirst()
                        .orElse(null);
                Assert.assertNotNull(cardName + " must be in hand", card);
                Ability source = card instanceof AdventureCard
                        ? ((AdventureCard) card).getSpellCard().getSpellAbility()
                        : card.getSpellAbility();

                Target targeting = source.getTargets().get(0).copy();
                Assert.assertFalse(cardName + " must not target two opponent creatures with hexproof",
                        targeting.canChoose(playerA.getId(), source, game));

                Target nonTargeting = source.getTargets().get(0).copy().withNotTarget(true);
                Assert.assertTrue(cardName + " non-targeting choice must include two opponent creatures with hexproof",
                        nonTargeting.canChoose(playerA.getId(), source, game));
            }
        });

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();
    }
}
