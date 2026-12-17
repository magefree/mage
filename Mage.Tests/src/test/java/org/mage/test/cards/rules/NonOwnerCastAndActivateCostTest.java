package org.mage.test.cards.rules;

import mage.constants.PhaseStep;
import mage.constants.Zone;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestPlayerBase;

/**
 * 601.2f
 * The player determines the total cost of the spell. Usually this is just the mana cost. Some
 * spells have additional or alternative costs. Some effects may increase or reduce the cost to
 * pay, or may provide other alternative costs. Costs may include paying mana, tapping permanents,
 * sacrificing permanents, discarding cards, and so on. The total cost is the mana cost or
 * alternative cost (as determined in rule 601.2b), plus all additional costs and cost increases,
 * and minus all cost reductions. If multiple cost reductions apply, the player may apply them in
 * any order. If the mana component of the total cost is reduced to nothing by cost reduction
 * effects, it is considered to be {0}. It can't be reduced to less than {0}. Once the total cost
 * is determined, any effects that directly affect the total cost are applied. Then the resulting
 * total cost becomes "locked in." If effects would change the total cost after this time, they
 * have no effect.
 * <p>
 * 602.2b
 * The remainder of the process for activating an ability is identical to the process for casting
 * a spell listed in rules 601.2b-i. Those rules apply to activating an ability just as they apply
 * to casting a spell. An activated ability's analog to a spell's mana cost (as referenced in rule
 * 601.2f) is its activation cost.
 *
 * @author JayDi85
 */
public class NonOwnerCastAndActivateCostTest extends CardTestPlayerBase {

    @Test
    public void test_ActivateOpponentsPermanent_OwnCostReduction_Xantcha() {
        // Xantcha enters under the control of an opponent of your choice.
        // {3}: Xantcha's controller loses 2 life and you draw a card. Any player may activate this ability.
        addCard(Zone.BATTLEFIELD, playerA, "Xantcha, Sleeper Agent");
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 1); // {1} for reduced {3} ability
        //
        // Abilities you activate that aren't mana abilities cost {2} less to activate.
        // This effect can't reduce the mana in that cost to less than one mana.
        addCard(Zone.BATTLEFIELD, playerA, "Zirda, the Dawnwaker");

        setChoice(playerA, "PlayerB"); // Xantcha enters under PlayerB's control

        // PlayerA controls Zirda, so activating PlayerB's Xantcha costs {1} instead of {3}
        checkPlayableAbility("can activate opponent's Xantcha for {1} with own Zirda", 1, PhaseStep.PRECOMBAT_MAIN, playerA, "{3}:", true);
        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{3}:");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertPermanentCount(playerB, "Xantcha, Sleeper Agent", 1);
        assertTappedCount("Mountain", true, 1);
        assertHandCount(playerA, 1);
        assertLife(playerB, 20 - 2);
    }

    @Test
    public void test_ActivateOpponentsPermanent_OpponentsCostReductionIgnored_Xantcha() {
        // Xantcha enters under the control of an opponent of your choice.
        // {3}: Xantcha's controller loses 2 life and you draw a card. Any player may activate this ability.
        addCard(Zone.BATTLEFIELD, playerA, "Xantcha, Sleeper Agent");
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 2); // not enough for {3}
        addCard(Zone.HAND, playerA, "Mountain", 1); // 3rd land to reach {3}
        //
        // Abilities you activate that aren't mana abilities cost {2} less to activate.
        addCard(Zone.BATTLEFIELD, playerB, "Zirda, the Dawnwaker");

        setChoice(playerA, "PlayerB"); // Xantcha enters under PlayerB's control

        // PlayerB's Zirda does not reduce the activation cost for PlayerA
        checkPlayableAbility("cannot activate with 2 mana using opponent's Zirda", 1, PhaseStep.PRECOMBAT_MAIN, playerA, "{3}:", false);

        playLand(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Mountain");
        checkPlayableAbility("can activate with 3 mana", 1, PhaseStep.PRECOMBAT_MAIN, playerA, "{3}:", true);
        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{3}:");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertPermanentCount(playerB, "Xantcha, Sleeper Agent", 1);
        assertTappedCount("Mountain", true, 3);
        assertHandCount(playerA, 1);
        assertLife(playerB, 20 - 2);
    }

    @Test
    public void test_ActivateOpponentsPermanent_OpponentOnlyRestriction_KnightOfTheHolyNimbus() {
        // {2}: This creature can't be regenerated this turn. Only your opponents may activate this ability.
        addCard(Zone.BATTLEFIELD, playerB, "Knight of the Holy Nimbus");
        addCard(Zone.BATTLEFIELD, playerB, "Plains", 2);
        //
        // Abilities you activate that aren't mana abilities cost {2} less to activate.
        // This effect can't reduce the mana in that cost to less than one mana.
        addCard(Zone.BATTLEFIELD, playerA, "Zirda, the Dawnwaker");
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 1); // {1} for reduced {2} ability

        // Turn 1: opponent can activate Knight's ability for {1} with own Zirda
        checkPlayableAbility("opponent can activate Knight for {1} via Zirda", 1, PhaseStep.PRECOMBAT_MAIN, playerA, "{2}:", true);

        // Turn 2: Knight's controller cannot activate the opponent-only ability
        checkPlayableAbility("controller cannot activate own Knight's opponent-only ability", 2, PhaseStep.PRECOMBAT_MAIN, playerB, "{2}:", false);

        setStrictChooseMode(true);
        setStopAt(2, PhaseStep.BEGIN_COMBAT);
        execute();
    }

    @Test
    public void test_ActivateOpponentsPermanent_ControllerOnlyRestriction_ProdigalPyromancer() {
        // {T}: This creature deals 1 damage to any target.
        addCard(Zone.BATTLEFIELD, playerB, "Prodigal Pyromancer"); // 1/1
        //
        // Abilities you activate that aren't mana abilities cost {2} less to activate.
        addCard(Zone.BATTLEFIELD, playerA, "Zirda, the Dawnwaker");

        // Turn 1: opponent cannot activate another player's normal creature ability
        checkPlayableAbility("cannot activate opponent's creature ability", 1, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: {this} deals 1 damage", false);

        // Turn 2: controller can activate their own creature's ability
        checkPlayableAbility("controller can activate own creature ability", 2, PhaseStep.PRECOMBAT_MAIN, playerB, "{T}: {this} deals 1 damage", true);

        setStrictChooseMode(true);
        setStopAt(2, PhaseStep.BEGIN_COMBAT);
        execute();
    }

    @Test
    public void test_CastOpponentsSpell_OpponentsCostReductionIgnored_Gonti() {
        removeAllCardsFromLibrary(playerB);

        // When Gonti enters, look at the top four cards of target opponent's library, exile one of them face down,
        // then put the rest on the bottom of that library in a random order. You may cast that card for as long as
        // it remains exiled, and mana of any type can be spent to cast that spell.
        addCard(Zone.HAND, playerA, "Gonti, Lord of Luxury"); // {2}{B}{B}, 2/3
        addCard(Zone.BATTLEFIELD, playerA, "Swamp", 4);
        //
        addCard(Zone.BATTLEFIELD, playerA, "Island", 2); // not enough for {2}{U}
        addCard(Zone.HAND, playerA, "Island", 1); // 3rd land for {2}{U}
        // Instant and sorcery spells you cast cost {1} less to cast.
        addCard(Zone.BATTLEFIELD, playerB, "Goblin Electromancer");
        // Draw two cards.
        addCard(Zone.LIBRARY, playerB, "Divination"); // {2}{U}

        activateManaAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Add {B}", 4); // pay Gonti by Swamps only
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Gonti, Lord of Luxury");
        addTarget(playerA, playerB); // target opponent for Gonti ETB
        setChoice(playerA, "Divination"); // exile Divination face down
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);

        // PlayerB's Goblin Electromancer does not reduce Divination's cost for PlayerA
        checkPlayableAbility("cannot cast Divination with 2 mana using opponent's Goblin Electromancer", 1, PhaseStep.PRECOMBAT_MAIN, playerA, "Cast Divination", false);

        playLand(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Island");
        checkPlayableAbility("can cast Divination with 3 mana", 1, PhaseStep.PRECOMBAT_MAIN, playerA, "Cast Divination", true);
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Divination");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertGraveyardCount(playerB, "Divination", 1);
        assertTappedCount("Island", true, 3);
        assertHandCount(playerA, 2);
    }

    @Test
    public void test_CastOpponentsSpell_AlternativeCostConditionUsesCaster_SnuffOut() {
        removeAllCardsFromLibrary(playerB);

        // If you control a Swamp, you may pay 4 life rather than pay this spell's mana cost.
        // Destroy target nonblack creature. It can't be regenerated.
        addCard(Zone.LIBRARY, playerB, "Snuff Out"); // {3}{B}
        //
        // When Gonti enters, look at the top four cards of target opponent's library, exile one of them face down,
        // then put the rest on the bottom of that library in a random order. You may cast that card for as long as
        // it remains exiled, and mana of any type can be spent to cast that spell.
        addCard(Zone.HAND, playerA, "Gonti, Lord of Luxury"); // {2}{B}{B}, 2/3
        // {T}: Add {B}.
        addCard(Zone.BATTLEFIELD, playerA, "Mox Jet", 2);
        addCard(Zone.BATTLEFIELD, playerA, "Plains", 2);
        addCard(Zone.HAND, playerA, "Swamp", 1); // Swamp to enable Snuff Out alternative cost
        addCard(Zone.BATTLEFIELD, playerB, "Swamp", 1); // opponent's Swamp must not enable caster's alternative cost
        addCard(Zone.BATTLEFIELD, playerB, "Grizzly Bears"); // bear 2/2, target for Snuff Out

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Gonti, Lord of Luxury");
        addTarget(playerA, playerB); // target opponent for Gonti ETB
        setChoice(playerA, "Snuff Out"); // exile Snuff Out face down
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);

        // PlayerB controls a Swamp, but PlayerA does not, so Snuff Out cannot be cast for 4 life
        checkPlayableAbility("cannot cast Snuff Out for 4 life using opponent's Swamp", 1, PhaseStep.PRECOMBAT_MAIN, playerA, "Cast Snuff Out", false);

        playLand(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Swamp");
        checkPlayableAbility("can cast Snuff Out for 4 life with own Swamp", 1, PhaseStep.PRECOMBAT_MAIN, playerA, "Cast Snuff Out", true);
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Snuff Out", "Grizzly Bears");
        setChoice(playerA, "Cast with alternative cost: Pay 4 life"); // choose alternative cost

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertGraveyardCount(playerB, "Grizzly Bears", 1);
        assertGraveyardCount(playerB, "Snuff Out", 1);
        assertLife(playerA, 20 - 4);
    }

    @Test
    public void test_CastOpponentsSpell_OpponentsCostIncreaseApplies_Valgavoth() {
        // If a card you didn't control would be put into an opponent's graveyard from anywhere, exile it instead.
        // During your turn, you may play cards exiled with Valgavoth. If you cast a spell this way, pay life equal
        // to its mana value rather than pay its mana cost.
        addCard(Zone.BATTLEFIELD, playerA, "Valgavoth, Terror Eater");
        //
        // Target opponent reveals their hand. You choose a noncreature, nonland card from it. That player discards that card.
        addCard(Zone.HAND, playerA, "Duress"); // {B} + {1} from Grand Arbiter
        // {T}: Add {B}.
        addCard(Zone.BATTLEFIELD, playerA, "Mox Jet", 2);
        addCard(Zone.HAND, playerA, "Plains", 1); // {1} for Grand Arbiter tax on exiled spell
        // Spells your opponents cast cost {1} more to cast.
        addCard(Zone.BATTLEFIELD, playerB, "Grand Arbiter Augustin IV");
        // Draw two cards.
        addCard(Zone.HAND, playerB, "Divination"); // {2}{U}, MV 3

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Duress", playerB);
        setChoice(playerA, "Divination"); // discard Divination (exiled by Valgavoth)
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);

        // Casting Divination via Valgavoth costs 3 life plus {1} from PlayerB's Grand Arbiter Augustin IV
        checkPlayableAbility("cannot cast via Valgavoth with 0 mana under opponent's tax", 1, PhaseStep.PRECOMBAT_MAIN, playerA, "Cast Divination", false);

        playLand(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Plains");
        checkPlayableAbility("can cast via Valgavoth with {1} for tax", 1, PhaseStep.PRECOMBAT_MAIN, playerA, "Cast Divination", true);
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Divination");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertTappedCount("Plains", true, 1);
        assertLife(playerA, 20 - 3);
        assertHandCount(playerA, 2);
        assertGraveyardCount(playerB, "Divination", 1);
    }
}
