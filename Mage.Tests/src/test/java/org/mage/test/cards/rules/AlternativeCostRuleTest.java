package org.mage.test.cards.rules;

import mage.cards.Card;
import mage.constants.PhaseStep;
import mage.constants.Zone;
import org.junit.Assert;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestPlayerBase;

/**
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
}
