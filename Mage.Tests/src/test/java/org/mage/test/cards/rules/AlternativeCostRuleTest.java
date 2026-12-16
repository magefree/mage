package org.mage.test.cards.rules;

import mage.abilities.SpellAbility;
import mage.abilities.costs.AlternativeCostSourceAbility;
import mage.abilities.costs.mana.ManaCostsImpl;
import mage.abilities.effects.common.DrawCardSourceControllerEffect;
import mage.cards.Card;
import mage.constants.CardType;
import mage.constants.PhaseStep;
import mage.constants.SpellAbilityType;
import mage.constants.Zone;
import mage.game.events.TableEvent;
import org.junit.Assert;
import org.junit.Test;
import org.mage.test.player.TestPlayer;
import org.mage.test.rollback.CanceledCost;
import org.mage.test.serverside.base.CardTestPlayerBase;

import java.util.ArrayList;
import java.util.List;

/**
 * 118.9a
 * Only one alternative cost can be applied to any one spell as it's being cast. The controller
 * of the spell announces their intentions to pay that cost as described in rule 601.2b.
 * <p>
 * 118.9b
 * Alternative costs are generally optional. An effect that allows you to cast a spell may
 * require a certain alternative cost to be paid.
 * <p>
 * 118.9d
 * If an alternative cost is being paid to cast a spell, any additional costs, cost increases,
 * and cost reductions that affect that spell are applied to that alternative cost. (See rule
 * 601.2f.)
 *
 * @author magenoxx_at_googlemail.com, JayDi85
 */
public class AlternativeCostRuleTest extends CardTestPlayerBase {

    @Test
    public void test_DisplayedText() {
        addCard(Zone.GRAVEYARD, playerA, "Firewild Borderpost");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        Card firewildBorderpost = playerA.getGraveyard().getCards(currentGame).iterator().next();
        boolean found = false;
        for (String rule : firewildBorderpost.getRules(currentGame)) {
            if (rule.startsWith("You may pay")) {
                found = true;
                break;
            }
        }
        Assert.assertTrue("Couldn't find rule text for alternative cost on a card: " + firewildBorderpost.getName(), found);
    }

    @Test
    public void test_PayLife() {
        // You may pay 1 life and exile a black card from your hand rather than pay this spell’s mana cost.
        // Distribute two -2/-1 counters among one or two target creatures.
        addCard(Zone.HAND, playerA, "Contagion"); // {3}{B}{B}
        addCard(Zone.BATTLEFIELD, playerA, "Swamp", 5);
        addCard(Zone.HAND, playerA, "Arrogant Vampire", 1);
        addCard(Zone.BATTLEFIELD, playerA, "Ancient Bronze Dragon"); // 7/7

        // cast alternative
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Contagion");
        setChoice(playerA, "Cast with alternative cost: Pay 1 life");
        addTargetAmount(playerA, "Ancient Bronze Dragon", 2);
        setChoice(playerA, "Arrogant Vampire"); // to pay discard cost

        setStopAt(1, PhaseStep.POSTCOMBAT_MAIN);
        setStrictChooseMode(true);
        execute();

        assertPowerToughness(playerA, "Ancient Bronze Dragon", 7 - 2 * 2, 7 - 1 * 2); // from x1 boost
    }

    @Test
    public void test_AlternativeCostSourceAbility_OneCardMustNotAffectAnother() {
        // You may pay {W}{U}{B}{R}{G} rather than pay Bringer of the Black Dawn's mana cost.
        addCard(Zone.HAND, playerA, "Bringer of the Black Dawn"); // {7}{B}{B}
        //
        addCard(Zone.HAND, playerA, "Alpha Tyrranax"); // {4}{G}{G}
        addCard(Zone.BATTLEFIELD, playerA, "Plains", 1);
        addCard(Zone.BATTLEFIELD, playerA, "Island", 1);
        addCard(Zone.BATTLEFIELD, playerA, "Swamp", 1);
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 1);
        addCard(Zone.BATTLEFIELD, playerA, "Forest", 1);
        addCard(Zone.HAND, playerA, "Forest");

        // alpha don't have mana
        checkPlayableAbility("before", 1, PhaseStep.PRECOMBAT_MAIN, playerA, "Cast Bringer of the Black Dawn", true);
        checkPlayableAbility("before", 1, PhaseStep.PRECOMBAT_MAIN, playerA, "Cast Alpha Tyrranax", false);

        // add additional mana for alpha to cast
        playLand(1, PhaseStep.POSTCOMBAT_MAIN, playerA, "Forest");
        checkPlayableAbility("after", 1, PhaseStep.POSTCOMBAT_MAIN, playerA, "Cast Bringer of the Black Dawn", true);
        checkPlayableAbility("after", 1, PhaseStep.POSTCOMBAT_MAIN, playerA, "Cast Alpha Tyrranax", true);

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();
    }

    @Test
    public void test_AlternativeCostSourceAbility_PlayerAlternativeCostMustAffectAllCards() {
        // You may pay {W}{U}{B}{R}{G} rather than pay the mana cost for spells that you cast.
        addCard(Zone.HAND, playerA, "Fist of Suns"); // {3}
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 3);
        //
        addCard(Zone.HAND, playerA, "Alpha Tyrranax"); // {4}{G}{G}
        addCard(Zone.BATTLEFIELD, playerA, "Plains", 1);
        addCard(Zone.BATTLEFIELD, playerA, "Island", 1);
        addCard(Zone.BATTLEFIELD, playerA, "Swamp", 1);
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 1);
        addCard(Zone.BATTLEFIELD, playerA, "Forest", 1);
        addCard(Zone.HAND, playerA, "Forest");

        // alpha don't have mana
        checkPlayableAbility("before", 1, PhaseStep.PRECOMBAT_MAIN, playerA, "Cast Fist of Suns", true);
        checkPlayableAbility("before", 1, PhaseStep.PRECOMBAT_MAIN, playerA, "Cast Alpha Tyrranax", false);

        // add artifact and allows wubrg cost for alpha
        activateManaAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Add {R}", 3);
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Fist of Suns");
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);
        checkPermanentCount("after", 1, PhaseStep.PRECOMBAT_MAIN, playerA, "Fist of Suns", 1);
        checkPlayableAbility("after", 1, PhaseStep.PRECOMBAT_MAIN, playerA, "Cast Alpha Tyrranax", true);

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();
    }

    @Test
    public void test_AlternativeCostFromEffect_RequiresAlternativeMana_WorldheartPhoenix() {
        // You may cast Worldheart Phoenix from your graveyard by paying {W}{U}{B}{R}{G} rather than paying its mana cost.
        // If you do, it enters with two +1/+1 counters on it.
        addCard(Zone.GRAVEYARD, playerA, "Worldheart Phoenix"); // {3}{R}, 2/2
        addCard(Zone.BATTLEFIELD, playerA, "Plains", 1);
        addCard(Zone.BATTLEFIELD, playerA, "Island", 1);
        addCard(Zone.BATTLEFIELD, playerA, "Swamp", 1);
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 1); // enough for printed {3}{R}, missing {G}
        addCard(Zone.HAND, playerA, "Forest", 1);

        // Cannot cast from graveyard for printed {3}{R}
        checkPlayableAbility("cannot cast without {G}", 1, PhaseStep.PRECOMBAT_MAIN, playerA, "Cast Worldheart Phoenix", false);

        // Once {G} is available, can cast from graveyard for {W}{U}{B}{R}{G}
        playLand(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Forest");
        checkPlayableAbility("can cast with {W}{U}{B}{R}{G}", 1, PhaseStep.PRECOMBAT_MAIN, playerA, "Cast Worldheart Phoenix", true);
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Worldheart Phoenix");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertPermanentCount(playerA, "Worldheart Phoenix", 1);
        assertPowerToughness(playerA, "Worldheart Phoenix", 2 + 2, 2 + 2);
        assertGraveyardCount(playerA, "Worldheart Phoenix", 0);
    }

    @Test
    public void test_AlternativeCostFromEffect_RequiresAvailableMana_GlimpseTheCosmos() {
        removeAllCardsFromLibrary(playerA);
        skipInitShuffling();

        // Look at the top three cards of your library. Put one of them into your hand and the rest on the bottom of your library in any order.
        // As long as you control a Giant, you may cast Glimpse the Cosmos from your graveyard by paying {U} rather than paying its mana cost.
        // If you cast Glimpse the Cosmos this way and it would be put into your graveyard, exile it instead.
        addCard(Zone.GRAVEYARD, playerA, "Glimpse the Cosmos"); // {1}{U}
        addCard(Zone.HAND, playerA, "Island", 1);
        //
        addCard(Zone.BATTLEFIELD, playerA, "Hill Giant"); // Creature -- Giant 3/3
        addCard(Zone.LIBRARY, playerA, "Grizzly Bears", 1);

        // No mana available yet: cannot cast for {U}
        checkPlayableAbility("cannot cast without {U}", 1, PhaseStep.PRECOMBAT_MAIN, playerA, "Cast Glimpse the Cosmos", false);

        playLand(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Island");
        checkPlayableAbility("can cast after playing Island", 1, PhaseStep.PRECOMBAT_MAIN, playerA, "Cast Glimpse the Cosmos", true);
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Glimpse the Cosmos");
        addTarget(playerA, "Grizzly Bears"); // put one card into hand

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertExileCount(playerA, "Glimpse the Cosmos", 1);
        assertHandCount(playerA, "Grizzly Bears", 1);
        assertTappedCount("Island", true, 1);
    }

    @Test
    public void test_AlternativeCostFromEffect_CostIncreaseAppliesToAlternativeMana_ThaliaAndGlimpseTheCosmos() {
        removeAllCardsFromLibrary(playerA);
        skipInitShuffling();

        // Look at the top three cards of your library. Put one of them into your hand and the rest on the bottom of your library in any order.
        // As long as you control a Giant, you may cast Glimpse the Cosmos from your graveyard by paying {U} rather than paying its mana cost.
        // If you cast Glimpse the Cosmos this way and it would be put into your graveyard, exile it instead.
        addCard(Zone.GRAVEYARD, playerA, "Glimpse the Cosmos"); // {1}{U}
        addCard(Zone.BATTLEFIELD, playerA, "Island", 1);
        addCard(Zone.HAND, playerA, "Wastes", 1);
        //
        addCard(Zone.BATTLEFIELD, playerA, "Hill Giant"); // Creature -- Giant 3/3
        addCard(Zone.LIBRARY, playerA, "Grizzly Bears", 1);
        // Noncreature spells cost {1} more to cast.
        addCard(Zone.BATTLEFIELD, playerB, "Thalia, Guardian of Thraben"); // 2/1

        // Total cost is {1}{U} under Thalia, so 1 Island is not enough
        checkPlayableAbility("cannot cast for {U} under Thalia", 1, PhaseStep.PRECOMBAT_MAIN, playerA, "Cast Glimpse the Cosmos", false);

        playLand(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Wastes");
        checkPlayableAbility("can cast for {1}{U} after playing Wastes", 1, PhaseStep.PRECOMBAT_MAIN, playerA, "Cast Glimpse the Cosmos", true);
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Glimpse the Cosmos");
        addTarget(playerA, "Grizzly Bears"); // put one card into hand

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertExileCount(playerA, "Glimpse the Cosmos", 1);
        assertTappedCount("Island", true, 1);
        assertTappedCount("Wastes", true, 1);
    }

    @Test
    public void test_AlternativeCostFromEffect_RequiresPayableLifeCost_BolassCitadel() {
        removeAllCardsFromLibrary(playerA);
        skipInitShuffling();

        // You may play lands and cast spells from the top of your library.
        // If you cast a spell this way, pay life equal to its mana value rather than pay its mana cost.
        addCard(Zone.BATTLEFIELD, playerA, "Bolas's Citadel");
        //
        addCard(Zone.LIBRARY, playerA, "Grizzly Bears"); // {1}{G}, MV 2
        // Choose one -- Target player gains 3 life; or prevent the next 3 damage...
        addCard(Zone.HAND, playerA, "Healing Salve"); // {W}
        addCard(Zone.BATTLEFIELD, playerA, "Plains", 1);
        setLife(playerA, 1); // cannot pay 2 life for Grizzly Bears

        checkPlayableAbility("cannot cast with 1 life for MV 2", 1, PhaseStep.PRECOMBAT_MAIN, playerA, "Cast Grizzly Bears", false);

        // Gain 3 life to reach 4 life, then cast Grizzly Bears paying 2 life
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Healing Salve");
        setModeChoice(playerA, "1");
        addTarget(playerA, playerA);
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);

        checkPlayableAbility("can cast after gaining life", 1, PhaseStep.PRECOMBAT_MAIN, playerA, "Cast Grizzly Bears", true);
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Grizzly Bears");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertPermanentCount(playerA, "Grizzly Bears", 1);
        assertLife(playerA, 1 + 3 - 2);
    }

    @Test
    public void test_AlternativeCostFromEffect_UnpayableAlternativeAllowsOtherPermission_BolassCitadelAndFutureSight() {
        removeAllCardsFromLibrary(playerA);
        skipInitShuffling();

        // You may play lands and cast spells from the top of your library.
        // If you cast a spell this way, pay life equal to its mana value rather than pay its mana cost.
        addCard(Zone.BATTLEFIELD, playerA, "Bolas's Citadel");
        // You may play lands and cast spells from the top of your library.
        addCard(Zone.BATTLEFIELD, playerA, "Future Sight");
        //
        addCard(Zone.LIBRARY, playerA, "Grizzly Bears"); // {1}{G}, MV 2
        addCard(Zone.BATTLEFIELD, playerA, "Forest", 1);
        addCard(Zone.HAND, playerA, "Forest", 1);
        setLife(playerA, 1); // cannot pay 2 life for Bolas's Citadel, can only cast via Future Sight

        checkPlayableAbility("cannot cast with 1 life and 1 Forest", 1, PhaseStep.PRECOMBAT_MAIN, playerA, "Cast Grizzly Bears", false);

        playLand(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Forest");
        checkPlayableAbility("can cast via Future Sight after playing second Forest", 1, PhaseStep.PRECOMBAT_MAIN, playerA, "Cast Grizzly Bears", true);
        // Bolas's Citadel cannot be paid with 1 life (MV 2), so Future Sight is the only legal way to cast
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Grizzly Bears");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertPermanentCount(playerA, "Grizzly Bears", 1);
        assertLife(playerA, 1);
        assertTappedCount("Forest", true, 2);
    }

    @Test
    public void test_AlternativeCostFromEffect_CannotCombineWithControllerAlternativeCost_FistOfSunsAndGlimpseTheCosmos() {
        // Fist of Suns ruling:
        // Fist of Suns's ability is an alternative cost to cast a spell. You can't combine this with other
        // alternative costs, such as flashback. You can pay additional costs, such as kicker, in addition
        // to this alternative cost.
        // (2004-12-01)
        removeAllCardsFromLibrary(playerA);
        skipInitShuffling();

        // You may pay {W}{U}{B}{R}{G} rather than pay the mana cost for spells you cast.
        addCard(Zone.BATTLEFIELD, playerA, "Fist of Suns");
        // Look at the top three cards of your library. Put one of them into your hand and the rest on the bottom of your library in any order.
        // As long as you control a Giant, you may cast Glimpse the Cosmos from your graveyard by paying {U} rather than paying its mana cost.
        // If you cast Glimpse the Cosmos this way and it would be put into your graveyard, exile it instead.
        addCard(Zone.GRAVEYARD, playerA, "Glimpse the Cosmos"); // {1}{U}
        //
        addCard(Zone.BATTLEFIELD, playerA, "Hill Giant"); // Creature -- Giant 3/3
        addCard(Zone.LIBRARY, playerA, "Grizzly Bears", 1);
        addCard(Zone.HAND, playerA, "Alpha Tyrranax"); // {4}{G}{G}, 6/5
        addCard(Zone.BATTLEFIELD, playerA, "Plains", 1);
        addCard(Zone.BATTLEFIELD, playerA, "Island", 2);
        addCard(Zone.BATTLEFIELD, playerA, "Swamp", 1);
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 1);
        addCard(Zone.BATTLEFIELD, playerA, "Forest", 1);

        // Casting Glimpse the Cosmos from graveyard uses its {U} alternative cost; Fist of Suns must not be offered
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Glimpse the Cosmos");
        addTarget(playerA, "Grizzly Bears");
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);

        // Casting Alpha Tyrranax from hand has no other alternative cost, so Fist of Suns is offered and used
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Alpha Tyrranax");
        setChoice(playerA, "Cast with alternative cost: {W}{U}{B}{R}{G}");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertExileCount(playerA, "Glimpse the Cosmos", 1);
        assertHandCount(playerA, "Grizzly Bears", 1);
        assertPermanentCount(playerA, "Alpha Tyrranax", 1);
        assertTappedCount("Island", true, 2);
    }

    @Test
    public void test_AlternativeCostFromEffect_CannotCombineWithCardAlternativeCost_AirbendAndEvoke() {
        // Airbending Lesson ruling:
        // Since you are using an alternative cost to cast a spell from exile this way, you can't pay any other
        // alternative costs. You can, however, pay additional costs, such as kicker costs. If the card has any
        // mandatory additional costs, you must pay those.
        // (2025-10-02)
        removeAllCardsFromLibrary(playerA);
        skipInitShuffling();

        // Airbend target nonland permanent. (Exile it. While it's exiled, its owner may cast it for {2} rather than its mana cost.)
        // Draw a card.
        addCard(Zone.HAND, playerA, "Airbending Lesson"); // {2}{W}
        // When this creature enters, draw two cards.
        // Evoke {2}{U} (You may cast this spell for its evoke cost. If you do, it's sacrificed when it enters.)
        addCard(Zone.BATTLEFIELD, playerA, "Mulldrifter"); // {4}{U}, 2/2
        // When this creature leaves the battlefield, create a 4/4 green Elemental creature token.
        // Evoke {4}{G} (You may cast this spell for its evoke cost. If you do, it's sacrificed when it enters.)
        addCard(Zone.HAND, playerA, "Walker of the Grove"); // {6}{G}{G}, 7/7
        addCard(Zone.LIBRARY, playerA, "Grizzly Bears", 3);
        addCard(Zone.BATTLEFIELD, playerA, "Plains", 3);
        addCard(Zone.BATTLEFIELD, playerA, "Island", 3); // enough for Evoke {2}{U} if it were illegally offered
        addCard(Zone.BATTLEFIELD, playerA, "Forest", 5); // enough for Evoke {4}{G}, not printed {6}{G}{G}

        // Exile Mulldrifter via Airbending Lesson
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Airbending Lesson", "Mulldrifter");
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);
        checkExileCount("Mulldrifter in exile", 1, PhaseStep.PRECOMBAT_MAIN, playerA, "Mulldrifter", 1);

        // Casting airbent Mulldrifter from exile for {2} must not offer Evoke {2}{U}
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Mulldrifter");
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);
        checkPermanentCount("airbent Mulldrifter stays on battlefield", 1, PhaseStep.PRECOMBAT_MAIN, playerA, "Mulldrifter", 1);

        // Casting Walker of the Grove from hand still allows Evoke {4}{G}
        castSpell(1, PhaseStep.POSTCOMBAT_MAIN, playerA, "Walker of the Grove");
        setChoice(playerA, "Cast with Evoke alternative cost: {4}{G}");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertPermanentCount(playerA, "Mulldrifter", 1);
        assertGraveyardCount(playerA, "Walker of the Grove", 1);
        assertPermanentCount(playerA, "Elemental Token", 1);
        assertHandCount(playerA, "Grizzly Bears", 1 + 2);
    }

    @Test
    public void test_AlternativeCostFromEffect_AllowsOptionalAdditionalCost_AirbendAndKicker() {
        // Airbending Lesson ruling:
        // Since you are using an alternative cost to cast a spell from exile this way, you can't pay any other
        // alternative costs. You can, however, pay additional costs, such as kicker costs. If the card has any
        // mandatory additional costs, you must pay those.
        // (2025-10-02)
        removeAllCardsFromLibrary(playerA);
        skipInitShuffling();

        // Airbend target nonland permanent. (Exile it. While it's exiled, its owner may cast it for {2} rather than its mana cost.)
        // Draw a card.
        addCard(Zone.HAND, playerA, "Airbending Lesson"); // {2}{W}
        // Kicker {R} (You may pay an additional {R} as you cast this spell.)
        // When this creature enters, if it was kicked, creatures you control get +1/+0 and gain haste until end of turn.
        addCard(Zone.BATTLEFIELD, playerA, "Goblin Bushwhacker"); // {R}, 1/1
        addCard(Zone.LIBRARY, playerA, "Grizzly Bears", 1);
        addCard(Zone.BATTLEFIELD, playerA, "Plains", 3);
        addCard(Zone.BATTLEFIELD, playerA, "Wastes", 2);
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 1);

        // Exile Goblin Bushwhacker via Airbending Lesson (tap Plains explicitly to keep Mountain for Kicker)
        activateManaAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Add {W}", 3);
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Airbending Lesson", "Goblin Bushwhacker");
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);

        // Cast from exile for {2} and pay optional Kicker {R} (total {2}{R})
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Goblin Bushwhacker");
        setChoice(playerA, true); // pay Kicker {R}

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertPermanentCount(playerA, "Goblin Bushwhacker", 1);
        assertPowerToughness(playerA, "Goblin Bushwhacker", 1 + 1, 1);
        assertTappedCount("Wastes", true, 2);
        assertTappedCount("Mountain", true, 1);
    }

    @Test
    public void test_AlternativeCost_CancelAndCastNormal_CustomSpell() {
        List<String> castLogs = new ArrayList<>();
        currentGame.addTableEventListener(event -> {
            if (event.getEventType() == TableEvent.EventType.INFO
                    && event.getMessage() != null
                    && event.getMessage().matches(".*casts <[^>]+>Custom Spell<.*")) {
                castLogs.add(event.getMessage());
            }
        });

        // Custom sorcery {U}: draw a card, with an alternative cost whose payment always fails (emulates human cancel)
        SpellAbility spellAbility = new SpellAbility(new ManaCostsImpl<>("{U}"), "Custom Spell", Zone.HAND, SpellAbilityType.BASE);
        spellAbility.addEffect(new DrawCardSourceControllerEffect(1));
        addCustomCardWithSpell("Custom Spell", playerA, spellAbility, new AlternativeCostSourceAbility(new CanceledCost()), CardType.SORCERY);
        addCard(Zone.BATTLEFIELD, playerA, "Island", 1);

        // Attempt 1: choose the alternative cost -> CanceledCost fails and rolls back the cast
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Custom Spell");
        setChoice(playerA, "Cast with alternative cost:");
        setChoice(playerA, TestPlayer.SKIP_FAILED_COMMAND); // cancel alternative-cost payment and roll back cast

        // Attempt 2: cast the same card for its normal {U} mana cost
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Custom Spell");
        setChoice(playerA, TestPlayer.CHOICE_NORMAL_COST);

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertGraveyardCount(playerA, "Custom Spell", 1);
        assertHandCount(playerA, 1);
        assertTappedCount("Island", true, 1);
        Assert.assertEquals("Expected exactly one Custom Spell cast log", 1, castLogs.size());
        Assert.assertFalse(
                "Normal cast after canceled alternative cast must not log alternative casting costs, got: " + castLogs.get(0),
                castLogs.get(0).contains("using alternative casting costs")
        );
    }

    @Test
    public void test_AlternativeCost_CancelAndCastNormal_Foil() {
        List<String> castLogs = new ArrayList<>();
        currentGame.addTableEventListener(event -> {
            if (event.getEventType() == TableEvent.EventType.INFO
                    && event.getMessage() != null
                    && event.getMessage().matches(".*casts <[^>]+>Foil<.*")) {
                castLogs.add(event.getMessage());
            }
        });

        // You may discard an Island card and another card rather than pay this spell's mana cost.
        // Counter target spell.
        addCard(Zone.HAND, playerA, "Foil"); // {2}{U}{U}
        addCard(Zone.HAND, playerA, "Island"); // only 1 other card: 2nd discard cost fails and rolls back cast
        addCard(Zone.BATTLEFIELD, playerA, "Island", 4); // enough for normal {2}{U}{U}
        //
        addCard(Zone.HAND, playerB, "Grizzly Bears"); // {1}{G}, 2/2
        addCard(Zone.BATTLEFIELD, playerB, "Forest", 2);

        castSpell(2, PhaseStep.PRECOMBAT_MAIN, playerB, "Grizzly Bears");

        // Attempt 1: start casting Foil with its alternative cost, then fail the 2nd discard cost -> rollback
        castSpell(2, PhaseStep.PRECOMBAT_MAIN, playerA, "Foil", "Grizzly Bears");
        setChoice(playerA, "Cast with alternative cost:");
        setChoice(playerA, "Island"); // pay 1st discard cost; 2nd discard fails and rolls back cast
        setChoice(playerA, TestPlayer.SKIP_FAILED_COMMAND); // accept rolled-back cast command

        // Attempt 2: cast Foil for its normal {2}{U}{U} mana cost
        castSpell(2, PhaseStep.PRECOMBAT_MAIN, playerA, "Foil", "Grizzly Bears");
        setChoice(playerA, TestPlayer.CHOICE_NORMAL_COST);

        setStrictChooseMode(true);
        setStopAt(2, PhaseStep.BEGIN_COMBAT);
        execute();

        assertGraveyardCount(playerB, "Grizzly Bears", 1);
        assertGraveyardCount(playerA, "Foil", 1);
        assertHandCount(playerA, "Island", 1);
        assertTappedCount("Island", true, 4);
        Assert.assertEquals("Expected exactly one Foil cast log", 1, castLogs.size());
        Assert.assertFalse(
                "Normal cast after canceled alternative cast must not log alternative casting costs, got: " + castLogs.get(0),
                castLogs.get(0).contains("using alternative casting costs")
        );
    }

    @Test
    public void test_AlternativeCost_RecastFromHandNormally_Foil() {
        List<String> castLogs = new ArrayList<>();
        currentGame.addTableEventListener(event -> {
            if (event.getEventType() == TableEvent.EventType.INFO
                    && event.getMessage() != null
                    && event.getMessage().matches(".*casts <[^>]+>Foil<.*")) {
                castLogs.add(event.getMessage());
            }
        });

        // You may discard an Island card and another card rather than pay this spell's mana cost.
        // Counter target spell.
        addCard(Zone.HAND, playerA, "Foil"); // {2}{U}{U}
        addCard(Zone.HAND, playerA, "Island"); // discard fodder for T2 alternative cast
        addCard(Zone.HAND, playerA, "Mountain"); // discard fodder for T2 alternative cast
        addCard(Zone.BATTLEFIELD, playerA, "Island", 4); // for T4 normal cast
        // Return target card from your graveyard to your hand.
        addCard(Zone.HAND, playerA, "Regrowth"); // {1}{G}
        addCard(Zone.BATTLEFIELD, playerA, "Forest", 2);
        //
        addCard(Zone.HAND, playerB, "Grizzly Bears", 2); // {1}{G}, 2/2
        addCard(Zone.BATTLEFIELD, playerB, "Forest", 2);

        // Turn 2: cast Foil using its alternative cost
        castSpell(2, PhaseStep.PRECOMBAT_MAIN, playerB, "Grizzly Bears");
        castSpell(2, PhaseStep.PRECOMBAT_MAIN, playerA, "Foil", "Grizzly Bears");
        setChoice(playerA, "Cast with alternative cost:");
        setChoice(playerA, "Island");
        setChoice(playerA, "Mountain");

        // Turn 3: return Foil from graveyard to hand with Regrowth
        activateManaAbility(3, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Add {G}", 2);
        castSpell(3, PhaseStep.PRECOMBAT_MAIN, playerA, "Regrowth", "Foil");

        // Turn 4: recast the same Foil card for its normal {2}{U}{U} mana cost
        castSpell(4, PhaseStep.PRECOMBAT_MAIN, playerB, "Grizzly Bears");
        activateManaAbility(4, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Add {U}", 4);
        castSpell(4, PhaseStep.PRECOMBAT_MAIN, playerA, "Foil", "Grizzly Bears");

        setStrictChooseMode(true);
        setStopAt(4, PhaseStep.BEGIN_COMBAT);
        execute();

        assertGraveyardCount(playerB, "Grizzly Bears", 2);
        Assert.assertEquals("Expected two Foil cast logs, got: " + castLogs, 2, castLogs.size());
        Assert.assertTrue(
                "First cast (alternative cost) must log alternative casting costs, got: " + castLogs.get(0),
                castLogs.get(0).contains("using alternative casting costs")
        );
        Assert.assertFalse(
                "Second cast (normal cost) must not log alternative casting costs, got: " + castLogs.get(1),
                castLogs.get(1).contains("using alternative casting costs")
        );
    }

    @Test
    public void test_AlternativeCost_FreeAlternativeCostCastNormally_ChoArrimLegate() {
        List<String> castLogs = new ArrayList<>();
        currentGame.addTableEventListener(event -> {
            if (event.getEventType() == TableEvent.EventType.INFO
                    && event.getMessage() != null
                    && event.getMessage().contains("casts")
                    && event.getMessage().contains("Cho-Arrim Legate")) {
                castLogs.add(event.getMessage());
            }
        });

        // If an opponent controls a Swamp and you control a Plains, you may cast this spell without paying its mana cost.
        addCard(Zone.HAND, playerA, "Cho-Arrim Legate", 2); // {2}{W}, 1/2
        addCard(Zone.BATTLEFIELD, playerA, "Plains", 3);
        //
        addCard(Zone.HAND, playerB, "Swamp");

        // Turn 1: opponent has no Swamp -> cast first Cho-Arrim Legate for normal {2}{W}
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Cho-Arrim Legate");

        // Turn 2: opponent plays a Swamp -> enables free alternative cost
        playLand(2, PhaseStep.PRECOMBAT_MAIN, playerB, "Swamp");

        // Turn 3: cast second Cho-Arrim Legate without paying its mana cost
        castSpell(3, PhaseStep.PRECOMBAT_MAIN, playerA, "Cho-Arrim Legate");
        setChoice(playerA, "Cast without paying its mana cost");

        setStrictChooseMode(true);
        setStopAt(3, PhaseStep.BEGIN_COMBAT);
        execute();

        assertPermanentCount(playerA, "Cho-Arrim Legate", 2);
        assertTappedCount("Plains", true, 0); // Turn 3 cast was free
        Assert.assertEquals("Expected two Cho-Arrim Legate cast logs, got: " + castLogs, 2, castLogs.size());
        Assert.assertFalse(
                "Normal {2}{W} cast must not log 'without paying its mana costs', got: " + castLogs.get(0),
                castLogs.get(0).contains("without paying its mana costs")
        );
        Assert.assertTrue(
                "Free alternative cast must log 'without paying its mana costs', got: " + castLogs.get(1),
                castLogs.get(1).contains("without paying its mana costs")
        );
    }
}
