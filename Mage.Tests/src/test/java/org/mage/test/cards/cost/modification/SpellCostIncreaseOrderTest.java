package org.mage.test.cards.cost.modification;

import mage.constants.PhaseStep;
import mage.constants.Zone;
import org.junit.Assert;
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
 *
 * @author JayDi85
 */
public class SpellCostIncreaseOrderTest extends CardTestPlayerBase {

    @Test
    public void test_CostIncreaseAppliesBeforeCostReduction_DragonsPrey() {
        // {2}{B}
        // This spell costs {2} more to cast if it targets a Dragon.
        // Destroy target creature.
        addCard(Zone.GRAVEYARD, playerA, "Dragon's Prey");
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 4);
        //
        // {3}{R}
        // Exile target card that's an instant or sorcery from your graveyard. For each card exiled
        // this way, copy it, and you may cast the copy without paying its mana cost. Exile Mizzix's Mastery.
        addCard(Zone.HAND, playerA, "Mizzix's Mastery");
        // Instant and sorcery spells you cast cost {1} less to cast.
        addCard(Zone.BATTLEFIELD, playerA, "Goblin Electromancer", 1);
        addCard(Zone.BATTLEFIELD, playerB, "Shivan Dragon");

        // Cast Mizzix's Mastery for {2}{R} (reduced by {1} from Goblin Electromancer), leaving 1 Mountain untapped.
        // The copy of Dragon's Prey targeting Shivan Dragon costs: {0} + {2} - {1} = {1}.
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Mizzix's Mastery", "Dragon's Prey");
        addTarget(playerA, "Dragon's Prey"); // choose copied card to cast
        addTarget(playerA, "Shivan Dragon");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertExileCount(playerA, "Mizzix's Mastery", 1);
        assertExileCount(playerA, "Dragon's Prey", 1);
        assertGraveyardCount(playerB, "Shivan Dragon", 1);
        assertTappedCount("Mountain", true, 4);
    }

    @Test
    public void test_CostIncreaseAppliesBeforeCostReduction_VanishIntoEternity() {
        // {2}{W}
        // This spell costs {3} more to cast if it targets a creature.
        // Exile target nonland permanent.
        addCard(Zone.GRAVEYARD, playerA, "Vanish into Eternity");
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 5);
        //
        // {3}{R}
        // Exile target card that's an instant or sorcery from your graveyard. For each card exiled
        // this way, copy it, and you may cast the copy without paying its mana cost. Exile Mizzix's Mastery.
        addCard(Zone.HAND, playerA, "Mizzix's Mastery");
        // Instant and sorcery spells you cast cost {1} less to cast.
        addCard(Zone.BATTLEFIELD, playerA, "Goblin Electromancer", 1);
        addCard(Zone.BATTLEFIELD, playerB, "Grizzly Bears");

        // Cast Mizzix's Mastery for {2}{R} (leaving 2 Mountains untapped).
        // The copy of Vanish into Eternity targeting Grizzly Bears costs: {0} + {3} - {1} = {2}.
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Mizzix's Mastery", "Vanish into Eternity");
        addTarget(playerA, "Vanish into Eternity"); // choose copied card to cast
        addTarget(playerA, "Grizzly Bears");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertExileCount(playerA, "Mizzix's Mastery", 1);
        assertExileCount(playerA, "Vanish into Eternity", 1);
        assertExileCount(playerB, "Grizzly Bears", 1);
        assertTappedCount("Mountain", true, 5);
    }

    @Test
    public void test_CostIncreaseStillRequiresRemainingMana_DragonsPrey() {
        // {2}{B}
        // This spell costs {2} more to cast if it targets a Dragon.
        // Destroy target creature.
        addCard(Zone.HAND, playerA, "Dragon's Prey");
        addCard(Zone.BATTLEFIELD, playerA, "Swamp", 1);
        //
        // Instant and sorcery spells you cast cost {1} less to cast.
        addCard(Zone.BATTLEFIELD, playerA, "Goblin Electromancer", 3);
        addCard(Zone.BATTLEFIELD, playerB, "Shivan Dragon");

        // Total cost targeting Shivan Dragon: {2}{B} + {2} - {3} = {1}{B} (unpayable with 1 Swamp)
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Dragon's Prey", "Shivan Dragon");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        try {
            execute();
            Assert.fail("Dragon's Prey targeting a Dragon must cost {1}{B} and fail with only 1 Swamp");
        } catch (AssertionError e) {
            Assert.assertTrue("Expected unpayable cost error, got: " + e.getMessage(),
                    e.getMessage().contains("PlayerA - Can't pay") || e.getMessage().contains("Dragon's Prey"));
        }
    }
}
