package org.mage.test.cards.single.trk;

import mage.abilities.Ability;
import mage.abilities.keyword.BeamMeUpAbility;
import mage.constants.PhaseStep;
import mage.constants.Zone;
import org.junit.Assert;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestPlayerBase;

import java.util.List;
import java.util.stream.Collectors;

/**
 * @author BrandonPurvis
 */
public class ScottyMiracleWorkerTest extends CardTestPlayerBase {

    @Test
    public void test_OnlyScotty_CantCast() {
        // During your main phase, each card in your graveyard has beam me up. The beam me up cost is equal to
        // that spell's mana cost. Scotty can't be beamed up to cast a spell this way.
        addCard(Zone.BATTLEFIELD, playerA, "Scotty, Miracle Worker");
        addCard(Zone.HAND, playerA, "Memnite"); // {0}
        addCard(Zone.GRAVEYARD, playerA, "Lightning Bolt"); // {R}
        addCard(Zone.BATTLEFIELD, playerA, "Mountain");

        checkPlayableAbility("only Scotty", 1, PhaseStep.PRECOMBAT_MAIN, playerA, "Beam me up", false);
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Memnite");
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);
        checkPlayableAbility("another creature", 1, PhaseStep.PRECOMBAT_MAIN, playerA, "Beam me up {R}", true);

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertPermanentCount(playerA, "Scotty, Miracle Worker", 1);
    }

    @Test
    public void test_Scotty_CantBeReturned() {
        // During your main phase, each card in your graveyard has beam me up. The beam me up cost is equal to
        // that spell's mana cost. Scotty can't be beamed up to cast a spell this way.
        addCard(Zone.BATTLEFIELD, playerA, "Scotty, Miracle Worker");
        addCard(Zone.BATTLEFIELD, playerA, "Silvercoat Lion");
        addCard(Zone.GRAVEYARD, playerA, "Lightning Bolt"); // {R}
        addCard(Zone.BATTLEFIELD, playerA, "Mountain");

        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Beam me up {R}", playerB);
        setChoice(playerA, "Scotty, Miracle Worker"); // to return (try to choose a wrong creature, so game must not allow to choose it)

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        // TODO: test framework must have tools to check targeting (as workaround try to check it by look at test command error)
        String foundError = "";
        try {
            execute();
        } catch (AssertionError e) {
            foundError = e.getMessage();
        }
        Assert.assertTrue("Scotty can't be returned, but catch another error:\n" + foundError,
                foundError.contains("Scotty, Miracle Worker\nTarget: selected 0, more possible 1"));
    }

    @Test
    public void test_OwnBeamMeUp_ScottyCanBeReturned() {
        // During your main phase, each card in your graveyard has beam me up. The beam me up cost is equal to
        // that spell's mana cost. Scotty can't be beamed up to cast a spell this way.
        addCard(Zone.BATTLEFIELD, playerA, "Scotty, Miracle Worker");
        // Draw a card.
        // Beam me up {2}{U}
        addCard(Zone.GRAVEYARD, playerA, "Open Communications"); // {U}
        addCard(Zone.BATTLEFIELD, playerA, "Island", 3);

        checkPlayableAbility("granted", 1, PhaseStep.PRECOMBAT_MAIN, playerA, "Beam me up {U}", false);
        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Beam me up {2}{U}");
        setChoice(playerA, "Scotty, Miracle Worker"); // to return

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertHandCount(playerA, "Scotty, Miracle Worker", 1);
        assertHandCount(playerA, 2); // Scotty and the drawn card
        assertExileCount(playerA, "Open Communications", 1);
    }

    @Test
    public void test_OwnBeamMeUp_CanUseGrantedCost() {
        // During your main phase, each card in your graveyard has beam me up. The beam me up cost is equal to
        // that spell's mana cost. Scotty can't be beamed up to cast a spell this way.
        addCard(Zone.BATTLEFIELD, playerA, "Scotty, Miracle Worker");
        addCard(Zone.BATTLEFIELD, playerA, "Silvercoat Lion");
        // Draw a card.
        // Beam me up {2}{U}
        addCard(Zone.GRAVEYARD, playerA, "Open Communications"); // {U}
        addCard(Zone.BATTLEFIELD, playerA, "Island");

        checkPlayableAbility("own", 1, PhaseStep.PRECOMBAT_MAIN, playerA, "Beam me up {2}{U}", false);
        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Beam me up {U}");
        setChoice(playerA, "Silvercoat Lion"); // to return

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertHandCount(playerA, "Silvercoat Lion", 1);
        assertHandCount(playerA, 2); // Silvercoat Lion and the drawn card
        assertExileCount(playerA, "Open Communications", 1);
    }

    @Test
    public void test_TwoScottys_CanBeReturnedForEachOther() {
        // During your main phase, each card in your graveyard has beam me up. The beam me up cost is equal to
        // that spell's mana cost. Scotty can't be beamed up to cast a spell this way.
        addCard(Zone.BATTLEFIELD, playerA, "Scotty, Miracle Worker");
        // You may have this creature enter as a copy of a creature or planeswalker you control, except it enters with an
        // additional +1/+1 counter on it if it's a creature, it enters with an additional loyalty counter on it if it's a
        // planeswalker, and it isn't legendary.
        addCard(Zone.HAND, playerA, "Spark Double"); // {3}{U}
        addCard(Zone.GRAVEYARD, playerA, "Lightning Bolt"); // {R}
        addCard(Zone.GRAVEYARD, playerA, "Shock"); // {R}
        addCard(Zone.BATTLEFIELD, playerA, "Volcanic Island", 6);

        checkPlayableAbility("one Scotty", 1, PhaseStep.PRECOMBAT_MAIN, playerA, "Beam me up", false);
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Spark Double");
        setChoice(playerA, true); // copy
        setChoice(playerA, "Scotty, Miracle Worker"); // to copy
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);

        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Beam me up {R}", playerB);
        setChoice(playerA, "Scotty, Miracle Worker"); // to return
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);
        checkPlayableAbility("one Scotty again", 1, PhaseStep.PRECOMBAT_MAIN, playerA, "Beam me up", false);

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertPermanentCount(playerA, "Scotty, Miracle Worker", 1);
        assertHandCount(playerA, 1); // returned Scotty or his copy
        assertExileCount(playerA, 1); // Lightning Bolt or Shock
    }

    @Test
    public void test_MaroonedCreature_CantBeReturned() {
        // During your main phase, each card in your graveyard has beam me up. The beam me up cost is equal to
        // that spell's mana cost. Scotty can't be beamed up to cast a spell this way.
        addCard(Zone.BATTLEFIELD, playerA, "Scotty, Miracle Worker");
        addCard(Zone.BATTLEFIELD, playerA, "Silvercoat Lion");
        // Enchanted permanent doesn't untap during its controller's untap step and can't be beamed up.
        addCard(Zone.HAND, playerA, "Marooned"); // {U}
        addCard(Zone.GRAVEYARD, playerA, "Lightning Bolt"); // {R}
        addCard(Zone.BATTLEFIELD, playerA, "Island");
        addCard(Zone.BATTLEFIELD, playerA, "Mountain");

        checkPlayableAbility("before", 1, PhaseStep.PRECOMBAT_MAIN, playerA, "Beam me up {R}", true);
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Marooned", "Silvercoat Lion");
        setChoice(playerA, false); // do not pay
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);
        checkPlayableAbility("after", 1, PhaseStep.PRECOMBAT_MAIN, playerA, "Beam me up {R}", false);

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertPermanentCount(playerA, "Marooned", 1);
    }

    @Test
    public void test_OnlyDuringYourMainPhase() {
        // During your main phase, each card in your graveyard has beam me up. The beam me up cost is equal to
        // that spell's mana cost. Scotty can't be beamed up to cast a spell this way.
        addCard(Zone.BATTLEFIELD, playerA, "Scotty, Miracle Worker");
        addCard(Zone.BATTLEFIELD, playerA, "Silvercoat Lion");
        addCard(Zone.GRAVEYARD, playerA, "Lightning Bolt"); // {R}
        addCard(Zone.BATTLEFIELD, playerA, "Mountain");

        checkPlayableAbility("upkeep", 1, PhaseStep.UPKEEP, playerA, "Beam me up {R}", false);
        checkPlayableAbility("first main phase", 1, PhaseStep.PRECOMBAT_MAIN, playerA, "Beam me up {R}", true);
        checkPlayableAbility("combat", 1, PhaseStep.BEGIN_COMBAT, playerA, "Beam me up {R}", false);
        checkPlayableAbility("second main phase", 1, PhaseStep.POSTCOMBAT_MAIN, playerA, "Beam me up {R}", true);
        checkPlayableAbility("end step", 1, PhaseStep.END_TURN, playerA, "Beam me up {R}", false);
        checkPlayableAbility("opponent's main phase", 2, PhaseStep.PRECOMBAT_MAIN, playerA, "Beam me up {R}", false);

        setStrictChooseMode(true);
        setStopAt(2, PhaseStep.BEGIN_COMBAT);
        execute();

        assertGraveyardCount(playerA, "Lightning Bolt", 1);
    }

    @Test
    public void test_OpponentsGraveyard_NoBeamMeUp() {
        // During your main phase, each card in your graveyard has beam me up. The beam me up cost is equal to
        // that spell's mana cost. Scotty can't be beamed up to cast a spell this way.
        addCard(Zone.BATTLEFIELD, playerA, "Scotty, Miracle Worker");
        addCard(Zone.BATTLEFIELD, playerA, "Silvercoat Lion");
        addCard(Zone.GRAVEYARD, playerA, "Opt"); // {U}
        addCard(Zone.BATTLEFIELD, playerA, "Island");
        addCard(Zone.BATTLEFIELD, playerA, "Mountain");
        addCard(Zone.GRAVEYARD, playerB, "Lightning Bolt"); // {R}
        addCard(Zone.BATTLEFIELD, playerB, "Grizzly Bears");
        addCard(Zone.BATTLEFIELD, playerB, "Mountain");

        checkPlayableAbility("own card", 1, PhaseStep.PRECOMBAT_MAIN, playerA, "Beam me up {U}", true);
        checkPlayableAbility("opponent's card", 1, PhaseStep.PRECOMBAT_MAIN, playerA, "Beam me up {R}", false);
        checkPlayableAbility("opponent", 1, PhaseStep.PRECOMBAT_MAIN, playerB, "Beam me up", false);
        checkPlayableAbility("opponent on own turn", 2, PhaseStep.PRECOMBAT_MAIN, playerB, "Beam me up", false);

        setStrictChooseMode(true);
        setStopAt(2, PhaseStep.BEGIN_COMBAT);
        execute();

        assertGraveyardCount(playerB, "Lightning Bolt", 1);
    }

    @Test
    public void test_ScottyLeaves_NoBeamMeUp() {
        // During your main phase, each card in your graveyard has beam me up. The beam me up cost is equal to
        // that spell's mana cost. Scotty can't be beamed up to cast a spell this way.
        addCard(Zone.BATTLEFIELD, playerA, "Scotty, Miracle Worker");
        addCard(Zone.BATTLEFIELD, playerA, "Silvercoat Lion");
        // Return target creature to its owner's hand.
        addCard(Zone.HAND, playerA, "Unsummon"); // {U}
        addCard(Zone.GRAVEYARD, playerA, "Lightning Bolt"); // {R}
        addCard(Zone.BATTLEFIELD, playerA, "Island");
        addCard(Zone.BATTLEFIELD, playerA, "Mountain");

        checkPlayableAbility("before", 1, PhaseStep.PRECOMBAT_MAIN, playerA, "Beam me up {R}", true);
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Unsummon", "Scotty, Miracle Worker");
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);
        checkPlayableAbility("after", 1, PhaseStep.PRECOMBAT_MAIN, playerA, "Beam me up", false);

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertHandCount(playerA, "Scotty, Miracle Worker", 1);
    }

    @Test
    public void test_Sorcery_OnlyAtSorcerySpeed() {
        // During your main phase, each card in your graveyard has beam me up. The beam me up cost is equal to
        // that spell's mana cost. Scotty can't be beamed up to cast a spell this way.
        addCard(Zone.BATTLEFIELD, playerA, "Scotty, Miracle Worker");
        addCard(Zone.BATTLEFIELD, playerA, "Silvercoat Lion");
        addCard(Zone.HAND, playerA, "Lightning Bolt"); // {R}
        addCard(Zone.GRAVEYARD, playerA, "Opt"); // {U}, instant
        addCard(Zone.GRAVEYARD, playerA, "Divination"); // {2}{U}, sorcery
        addCard(Zone.BATTLEFIELD, playerA, "Island", 3);
        addCard(Zone.BATTLEFIELD, playerA, "Mountain");

        checkPlayableAbility("sorcery, empty stack", 1, PhaseStep.PRECOMBAT_MAIN, playerA, "Beam me up {2}{U}", true);
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Lightning Bolt", playerB);
        checkStackSize("spell on the stack", 1, PhaseStep.PRECOMBAT_MAIN, playerA, 1);
        checkPlayableAbility("sorcery", 1, PhaseStep.PRECOMBAT_MAIN, playerA, "Beam me up {2}{U}", false);
        checkPlayableAbility("instant", 1, PhaseStep.PRECOMBAT_MAIN, playerA, "Beam me up {U}", true);

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertLife(playerB, 20 - 3);
    }

    @Test
    public void test_Adventure_CastAndThenCreatureFromExile() {
        // During your main phase, each card in your graveyard has beam me up. The beam me up cost is equal to
        // that spell's mana cost. Scotty can't be beamed up to cast a spell this way.
        addCard(Zone.BATTLEFIELD, playerA, "Scotty, Miracle Worker");
        addCard(Zone.BATTLEFIELD, playerA, "Silvercoat Lion");
        // Stomp {1}{R}
        // Damage can't be prevented this turn. Stomp deals 2 damage to any target.
        addCard(Zone.GRAVEYARD, playerA, "Bonecrusher Giant"); // {2}{R}
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 5);

        checkPlayableAbility("creature", 1, PhaseStep.PRECOMBAT_MAIN, playerA, "Beam me up {2}{R}", false);
        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Beam me up {1}{R}", playerB);
        setChoice(playerA, "Silvercoat Lion"); // to return
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);
        checkExileCount("on an adventure", 1, PhaseStep.PRECOMBAT_MAIN, playerA, "Bonecrusher Giant", 1);
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Bonecrusher Giant");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertLife(playerB, 20 - 2);
        assertHandCount(playerA, "Silvercoat Lion", 1);
        assertPermanentCount(playerA, "Bonecrusher Giant", 1);
    }

    @Test
    public void test_Adventure_Countered_CantCastCreature() {
        // During your main phase, each card in your graveyard has beam me up. The beam me up cost is equal to
        // that spell's mana cost. Scotty can't be beamed up to cast a spell this way.
        addCard(Zone.BATTLEFIELD, playerA, "Scotty, Miracle Worker");
        addCard(Zone.BATTLEFIELD, playerA, "Silvercoat Lion");
        // Stomp {1}{R}
        // Damage can't be prevented this turn. Stomp deals 2 damage to any target.
        addCard(Zone.GRAVEYARD, playerA, "Bonecrusher Giant"); // {2}{R}
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 5);
        addCard(Zone.HAND, playerB, "Counterspell"); // {U}{U}
        addCard(Zone.BATTLEFIELD, playerB, "Island", 2);

        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Beam me up {1}{R}", playerB);
        setChoice(playerA, "Silvercoat Lion"); // to return
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerB, "Counterspell", "Stomp", "Stomp");
        checkPlayableAbility("creature", 1, PhaseStep.POSTCOMBAT_MAIN, playerA, "Cast Bonecrusher Giant", false);

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertLife(playerB, 20);
        assertExileCount(playerA, "Bonecrusher Giant", 1);
    }

    @Test
    public void test_Omen_ExiledInsteadOfShuffled() {
        // During your main phase, each card in your graveyard has beam me up. The beam me up cost is equal to
        // that spell's mana cost. Scotty can't be beamed up to cast a spell this way.
        addCard(Zone.BATTLEFIELD, playerA, "Scotty, Miracle Worker");
        addCard(Zone.BATTLEFIELD, playerA, "Silvercoat Lion");
        // Skimming Strike {1}{U}
        // Tap up to one target creature. Draw a card. (Then shuffle this card into its owner's library.)
        addCard(Zone.GRAVEYARD, playerA, "Dirgur Island Dragon"); // {5}{U}
        addCard(Zone.BATTLEFIELD, playerA, "Island", 6);
        addCard(Zone.BATTLEFIELD, playerB, "Grizzly Bears");

        checkPlayableAbility("creature", 1, PhaseStep.PRECOMBAT_MAIN, playerA, "Beam me up {5}{U}", false);
        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Beam me up {1}{U}");
        addTarget(playerA, "Grizzly Bears");
        setChoice(playerA, "Silvercoat Lion"); // to return

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertTapped("Grizzly Bears", true);
        assertHandCount(playerA, 2); // Silvercoat Lion and the drawn card
        assertExileCount(playerA, "Dirgur Island Dragon", 1);
    }

    @Test
    public void test_VengeanceCard() {
        // During your main phase, each card in your graveyard has beam me up. The beam me up cost is equal to
        // that spell's mana cost. Scotty can't be beamed up to cast a spell this way.
        addCard(Zone.BATTLEFIELD, playerA, "Scotty, Miracle Worker");
        addCard(Zone.BATTLEFIELD, playerA, "Silvercoat Lion");
        // Dark Tutor {1}{B}{B}, sorcery
        // Search your library for a card, put it into your hand or graveyard, then shuffle. You lose 3 life.
        // (Cast only from your graveyard. Then exile it.)
        addCard(Zone.GRAVEYARD, playerA, "Hela, Mistress of Darkness"); // {4}{B}{B}
        addCard(Zone.BATTLEFIELD, playerA, "Swamp", 6);
        addCard(Zone.LIBRARY, playerA, "Mountain");

        checkPlayableAbility("creature", 1, PhaseStep.PRECOMBAT_MAIN, playerA, "Beam me up {4}{B}{B}", false);
        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Beam me up {1}{B}{B}");
        setChoice(playerA, "Silvercoat Lion"); // to return
        addTarget(playerA, "Mountain"); // to find
        setChoice(playerA, true); // put it into hand

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertHandCount(playerA, "Silvercoat Lion", 1);
        assertHandCount(playerA, "Mountain", 1);
        assertLife(playerA, 20 - 3);
        assertExileCount(playerA, "Hela, Mistress of Darkness", 1);
    }

    @Test
    public void test_PreparationCard_CantCast() {
        // During your main phase, each card in your graveyard has beam me up. The beam me up cost is equal to
        // that spell's mana cost. Scotty can't be beamed up to cast a spell this way.
        addCard(Zone.BATTLEFIELD, playerA, "Scotty, Miracle Worker");
        addCard(Zone.BATTLEFIELD, playerA, "Silvercoat Lion");
        // Lightning Bolt {R}, instant
        // Emeritus of Conflict ruling:
        // Preparation cards can only be cast with their base characteristics.
        // (2026-03-20)
        addCard(Zone.GRAVEYARD, playerA, "Emeritus of Conflict"); // {1}{R}
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 2);

        checkPlayableAbility("creature and inset spell", 1, PhaseStep.PRECOMBAT_MAIN, playerA, "Beam me up", false);

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertGraveyardCount(playerA, "Emeritus of Conflict", 1);
    }

    @Test
    public void test_SplitCard_EachHalf() {
        // During your main phase, each card in your graveyard has beam me up. The beam me up cost is equal to
        // that spell's mana cost. Scotty can't be beamed up to cast a spell this way.
        addCard(Zone.BATTLEFIELD, playerA, "Scotty, Miracle Worker");
        addCard(Zone.BATTLEFIELD, playerA, "Silvercoat Lion");
        // Fire {1}{R}
        // Ice {1}{U}
        // Tap target permanent. Draw a card.
        addCard(Zone.GRAVEYARD, playerA, "Fire // Ice");
        addCard(Zone.BATTLEFIELD, playerA, "Island", 2);
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 2);

        checkPlayableAbility("both halves", 1, PhaseStep.PRECOMBAT_MAIN, playerA, "Beam me up {1}{R}{1}{U}", false);
        checkPlayableAbility("Fire", 1, PhaseStep.PRECOMBAT_MAIN, playerA, "Beam me up {1}{R}", true);
        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Beam me up {1}{U}", "Scotty, Miracle Worker");
        setChoice(playerA, "Silvercoat Lion"); // to return

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertTapped("Scotty, Miracle Worker", true);
        assertHandCount(playerA, 2); // Silvercoat Lion and the drawn card
        assertExileCount(playerA, "Fire // Ice", 1);
    }

    @Test
    public void test_SplitCard_Aftermath() {
        // During your main phase, each card in your graveyard has beam me up. The beam me up cost is equal to
        // that spell's mana cost. Scotty can't be beamed up to cast a spell this way.
        addCard(Zone.BATTLEFIELD, playerA, "Scotty, Miracle Worker");
        addCard(Zone.BATTLEFIELD, playerA, "Silvercoat Lion");
        // Dusk {2}{W}{W}
        // Dawn {3}{W}{W}
        // Aftermath
        // Return all creature cards with power 2 or less from your graveyard to your hand.
        addCard(Zone.GRAVEYARD, playerA, "Dusk // Dawn");
        addCard(Zone.GRAVEYARD, playerA, "Grizzly Bears");
        addCard(Zone.BATTLEFIELD, playerA, "Plains", 5);

        checkPlayableAbility("Dusk", 1, PhaseStep.PRECOMBAT_MAIN, playerA, "Beam me up {2}{W}{W}", true);
        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Beam me up {3}{W}{W}");
        setChoice(playerA, "Silvercoat Lion"); // to return
        setChoice(playerA, "Dawn"); // aftermath and beam me up both exile the card, so choose one

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertHandCount(playerA, "Silvercoat Lion", 1);
        assertHandCount(playerA, "Grizzly Bears", 1);
        assertExileCount(playerA, "Dusk // Dawn", 1);
    }

    @Test
    public void test_SplitCard_RulesShowSpellName() {
        // During your main phase, each card in your graveyard has beam me up. The beam me up cost is equal to
        // that spell's mana cost. Scotty can't be beamed up to cast a spell this way.
        addCard(Zone.BATTLEFIELD, playerA, "Scotty, Miracle Worker");
        addCard(Zone.BATTLEFIELD, playerA, "Silvercoat Lion");
        // Dusk {2}{W}{W}
        // Dawn {3}{W}{W}
        addCard(Zone.GRAVEYARD, playerA, "Dusk // Dawn");
        addCard(Zone.BATTLEFIELD, playerA, "Plains", 5);

        // the player must see which half will be cast
        runCode("check rules", 1, PhaseStep.PRECOMBAT_MAIN, playerA, (info, player, game) -> {
            List<String> rules = player.getPlayable(game, true).stream()
                    .filter(BeamMeUpAbility.class::isInstance)
                    .map(Ability::getRule)
                    .collect(Collectors.toList());
            Assert.assertEquals("must have beam me up for each half", 2, rules.size());
            Assert.assertTrue("must show Dusk, but found: " + rules,
                    rules.stream().anyMatch(rule -> rule.startsWith("Beam me up {2}{W}{W}. Dusk ")));
            Assert.assertTrue("must show Dawn, but found: " + rules,
                    rules.stream().anyMatch(rule -> rule.startsWith("Beam me up {3}{W}{W}. Dawn ")));
        });

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();
    }

    @Test
    public void test_ModalDoubleFacedCard_LandFace() {
        // During your main phase, each card in your graveyard has beam me up. The beam me up cost is equal to
        // that spell's mana cost. Scotty can't be beamed up to cast a spell this way.
        addCard(Zone.BATTLEFIELD, playerA, "Scotty, Miracle Worker");
        addCard(Zone.BATTLEFIELD, playerA, "Silvercoat Lion");
        // Spikefield Hazard {R}, instant
        // Spikefield Hazard deals 1 damage to any target.
        // Spikefield Cave, land
        addCard(Zone.GRAVEYARD, playerA, "Spikefield Hazard");
        addCard(Zone.BATTLEFIELD, playerA, "Mountain");

        checkPlayableAbility("land face", 1, PhaseStep.PRECOMBAT_MAIN, playerA, "Play Spikefield Cave", false);
        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Beam me up {R}", playerB);
        setChoice(playerA, "Silvercoat Lion"); // to return

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertLife(playerB, 20 - 1);
        assertHandCount(playerA, "Silvercoat Lion", 1);
        assertExileCount(playerA, "Spikefield Hazard", 1);
    }

    @Test
    public void test_ModalDoubleFacedCard_CreatureFace() {
        // During your main phase, each card in your graveyard has beam me up. The beam me up cost is equal to
        // that spell's mana cost. Scotty can't be beamed up to cast a spell this way.
        addCard(Zone.BATTLEFIELD, playerA, "Scotty, Miracle Worker");
        addCard(Zone.BATTLEFIELD, playerA, "Silvercoat Lion");
        // Flamescroll Celebrant {1}{R}, creature
        // Revel in Silence {W}{W}, instant
        addCard(Zone.GRAVEYARD, playerA, "Flamescroll Celebrant");
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 2);
        addCard(Zone.BATTLEFIELD, playerA, "Plains", 2);

        checkPlayableAbility("creature face", 1, PhaseStep.PRECOMBAT_MAIN, playerA, "Beam me up {1}{R}", false);
        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Beam me up {W}{W}");
        setChoice(playerA, "Silvercoat Lion"); // to return

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertHandCount(playerA, "Silvercoat Lion", 1);
        assertExileCount(playerA, "Flamescroll Celebrant", 1);
    }

    @Test
    public void test_TransformingDoubleFacedCard_FrontFace() {
        // During your main phase, each card in your graveyard has beam me up. The beam me up cost is equal to
        // that spell's mana cost. Scotty can't be beamed up to cast a spell this way.
        addCard(Zone.BATTLEFIELD, playerA, "Scotty, Miracle Worker");
        addCard(Zone.BATTLEFIELD, playerA, "Silvercoat Lion");
        // Esper Origins {1}{G}, sorcery
        // Summon: Esper Maduin, creature
        addCard(Zone.GRAVEYARD, playerA, "Esper Origins");
        addCard(Zone.BATTLEFIELD, playerA, "Forest", 2);

        checkPlayableAbility("front face", 1, PhaseStep.PRECOMBAT_MAIN, playerA, "Beam me up {1}{G}", true);

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertGraveyardCount(playerA, "Esper Origins", 1);
    }

    @Test
    public void test_OtherCards_CantCast() {
        // During your main phase, each card in your graveyard has beam me up. The beam me up cost is equal to
        // that spell's mana cost. Scotty can't be beamed up to cast a spell this way.
        addCard(Zone.BATTLEFIELD, playerA, "Scotty, Miracle Worker");
        addCard(Zone.BATTLEFIELD, playerA, "Silvercoat Lion");
        addCard(Zone.GRAVEYARD, playerA, "Grizzly Bears"); // {1}{G}
        addCard(Zone.GRAVEYARD, playerA, "Forest");
        addCard(Zone.GRAVEYARD, playerA, "Ancestral Vision"); // sorcery without mana cost
        addCard(Zone.BATTLEFIELD, playerA, "Forest", 2);
        addCard(Zone.BATTLEFIELD, playerA, "Island", 2);

        checkPlayableAbility("no spells to cast", 1, PhaseStep.PRECOMBAT_MAIN, playerA, "Beam me up", false);
        checkPlayableAbility("land", 1, PhaseStep.PRECOMBAT_MAIN, playerA, "Play Forest", false);

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertGraveyardCount(playerA, 3);
    }

    @Test
    public void test_XSpell() {
        // During your main phase, each card in your graveyard has beam me up. The beam me up cost is equal to
        // that spell's mana cost. Scotty can't be beamed up to cast a spell this way.
        addCard(Zone.BATTLEFIELD, playerA, "Scotty, Miracle Worker");
        addCard(Zone.BATTLEFIELD, playerA, "Silvercoat Lion");
        // Blaze deals X damage to any target.
        addCard(Zone.GRAVEYARD, playerA, "Blaze"); // {X}{R}
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 4);

        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Beam me up {X}{R}", playerB);
        setChoice(playerA, "X=3");
        setChoice(playerA, "Silvercoat Lion"); // to return

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertLife(playerB, 20 - 3);
        assertTappedCount("Mountain", true, 4);
        assertExileCount(playerA, "Blaze", 1);
    }

    @Test
    public void test_ScottyLeavesWithSpellOnStack_StillExiled() {
        // During your main phase, each card in your graveyard has beam me up. The beam me up cost is equal to
        // that spell's mana cost. Scotty can't be beamed up to cast a spell this way.
        addCard(Zone.BATTLEFIELD, playerA, "Scotty, Miracle Worker");
        addCard(Zone.BATTLEFIELD, playerA, "Silvercoat Lion");
        // Return target creature to its owner's hand.
        addCard(Zone.HAND, playerA, "Unsummon"); // {U}
        addCard(Zone.GRAVEYARD, playerA, "Lightning Bolt"); // {R}
        addCard(Zone.BATTLEFIELD, playerA, "Island");
        addCard(Zone.BATTLEFIELD, playerA, "Mountain");

        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Beam me up {R}", playerB);
        setChoice(playerA, "Silvercoat Lion"); // to return
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Unsummon", "Scotty, Miracle Worker");
        checkStackSize("both spells", 1, PhaseStep.PRECOMBAT_MAIN, playerA, 2);

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertLife(playerB, 20 - 3);
        assertHandCount(playerA, "Scotty, Miracle Worker", 1);
        assertExileCount(playerA, "Lightning Bolt", 1);
    }
}
