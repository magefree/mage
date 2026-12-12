package org.mage.test.cards.cost.modification;

import mage.constants.PhaseStep;
import mage.constants.Zone;
import org.junit.Assert;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestPlayerBase;

/**
 * 107.4b
 * Numerical symbols (such as {1}) and variable symbols (such as {X}) represent generic mana in costs. Generic mana
 * in costs can be paid with any type of mana. For more information about {X}, see rule 107.3.
 * <p>
 * 118.7a
 * Effects that reduce a cost by an amount of generic mana affect only the generic mana component of that cost. They
 * can’t affect the colored or colorless mana components of that cost.
 * <p>
 * 601.2f
 * The player determines the total cost of the spell. Usually this is just the mana cost. Some spells have additional
 * or alternative costs. Some effects may increase or reduce the cost to pay, or may provide other alternative costs.
 * Costs may include paying mana, tapping permanents, sacrificing permanents, discarding cards, and so on. The total
 * cost is the mana cost or alternative cost (as determined in rule 601.2b), plus all additional costs and cost
 * increases, and minus all cost reductions. If multiple cost reductions apply, the player may apply them in any
 * order. If the mana component of the total cost is reduced to nothing by cost reduction effects, it is considered to
 * be {0}. It can’t be reduced to less than {0}. Once the total cost is determined, any effects that directly affect
 * the total cost are applied. Then the resulting total cost becomes “locked in.” If effects would change the total
 * cost after this time, they have no effect.
 *
 * @author JayDi85
 */
public class VariableManaCostFilterTest extends CardTestPlayerBase {

    @Test
    public void test_CostReduction_FullXAndGeneric_DrainLife() {
        // Drain Life:
        // Cost reducers can be used to reduce the X part of the mana cost.
        // (2004-10-04)

        // {T}: Spells you cast this turn that are black and/or red cost {X} less to cast, where X is the amount
        // of life you lost this turn. Activate only as a sorcery.
        addCard(Zone.BATTLEFIELD, playerA, "Rowan, Scion of War");
        // Lightning Bolt deals 3 damage to any target.
        addCard(Zone.HAND, playerA, "Lightning Bolt"); // {R}
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 1);
        //
        // Spend only black mana on X. Drain Life deals X damage to any target. You gain life equal to the damage
        // dealt, but not more life than the player's life total before the damage was dealt, the planeswalker's
        // loyalty before the damage was dealt, or the creature's toughness.
        addCard(Zone.HAND, playerA, "Drain Life"); // {X}{1}{B}, X=2 -> {2}{1}{B} reduced by {3} to {B}
        addCard(Zone.BATTLEFIELD, playerA, "Swamp", 1); // only {B}

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Lightning Bolt", playerA);
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);
        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Spells you cast this turn");
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Drain Life", playerB);
        setChoice(playerA, "X=2"); // {2}{1}{B} - {3} = {B}

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertLife(playerB, 20 - 2);
        assertLife(playerA, 20 - 3 + 2);
        assertTappedCount("Swamp", true, 1);
    }

    @Test
    public void test_CostReduction_PartialXAllowsOffColorForFixedGeneric_DrainLife() {
        // Drain Life:
        // Cost reducers can be used to reduce the X part of the mana cost.
        // (2004-10-04)

        // Black spells you cast cost {1} less to cast.
        addCard(Zone.BATTLEFIELD, playerA, "Jet Medallion");
        //
        // Spend only black mana on X. Drain Life deals X damage to any target. You gain life equal to the damage
        // dealt, but not more life than the player's life total before the damage was dealt, the planeswalker's
        // loyalty before the damage was dealt, or the creature's toughness.
        addCard(Zone.HAND, playerA, "Drain Life"); // {X}{1}{B}, X=2 -> {1} reduced from X leaving {1} + 1 black-only X + {B}
        addCard(Zone.BATTLEFIELD, playerA, "Swamp", 2); // pays {B} and remaining {1} of X
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 1); // pays fixed generic {1}

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Drain Life", playerB);
        setChoice(playerA, "X=2"); // {1} reduced from black-only X -> pays {B} + {B} + {R}

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertLife(playerB, 20 - 2);
        assertLife(playerA, 20 + 2);
        assertTappedCount("Swamp", true, 2);
        assertTappedCount("Mountain", true, 1);
    }

    @Test
    public void test_CostRestriction_CannotSpendOffColorOnX_DrainLife() {
        // Spend only black mana on X. Drain Life deals X damage to any target. You gain life equal to the damage
        // dealt, but not more life than the player's life total before the damage was dealt, the planeswalker's
        // loyalty before the damage was dealt, or the creature's toughness.
        addCard(Zone.HAND, playerA, "Drain Life"); // {X}{1}{B}, X=2 needs 3 black mana without reduction
        addCard(Zone.BATTLEFIELD, playerA, "Swamp", 2);
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 1); // cannot pay for X

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Drain Life", playerB);
        setChoice(playerA, "X=2"); // cannot pay 2nd black mana for X -> cast rolls back

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        String foundError = "";
        try {
            execute();
        } catch (AssertionError e) {
            foundError = e.getMessage();
        }
        Assert.assertEquals("Can't find ability to activate command: Cast Drain Life$targetPlayer=PlayerB", foundError);
        assertHandCount(playerA, "Drain Life", 1);
        assertLife(playerB, 20);
        assertLife(playerA, 20);
    }

    @Test
    public void test_CostReduction_FullXAndGeneric_ConsumeSpirit() {
        // {T}: Spells you cast this turn that are black and/or red cost {X} less to cast, where X is the amount
        // of life you lost this turn. Activate only as a sorcery.
        addCard(Zone.BATTLEFIELD, playerA, "Rowan, Scion of War");
        // Lightning Bolt deals 3 damage to any target.
        addCard(Zone.HAND, playerA, "Lightning Bolt"); // {R}
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 1);
        // Shock deals 2 damage to any target.
        addCard(Zone.HAND, playerA, "Shock"); // {R}
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 1);
        //
        // Spend only black mana on X. Consume Spirit deals X damage to any target and you gain X life.
        addCard(Zone.HAND, playerA, "Consume Spirit"); // {X}{1}{B}, X=4 -> {4}{1}{B} reduced by {5} to {B}
        addCard(Zone.BATTLEFIELD, playerA, "Swamp", 1); // only {B}

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Lightning Bolt", playerA);
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Shock", playerA);
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);
        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Spells you cast this turn");
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Consume Spirit", playerB);
        setChoice(playerA, "X=4"); // {4}{1}{B} - {5} = {B}

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertLife(playerB, 20 - 4);
        assertLife(playerA, 20 - 3 - 2 + 4);
        assertTappedCount("Swamp", true, 1);
    }

    @Test
    public void test_CostReduction_FullXAndGeneric_ZeroBlackSpentOnX_SoulBurn() {
        // Soul Burn:
        // Will give 1 life for each black mana used, but not more life than the amount of unprevented
        // damage that is dealt.
        // (2004-10-04)

        // {T}: Spells you cast this turn that are black and/or red cost {X} less to cast, where X is the amount
        // of life you lost this turn. Activate only as a sorcery.
        addCard(Zone.BATTLEFIELD, playerA, "Rowan, Scion of War");
        // Lightning Bolt deals 3 damage to any target.
        addCard(Zone.HAND, playerA, "Lightning Bolt"); // {R}
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 1);
        // Shock deals 2 damage to any target.
        addCard(Zone.HAND, playerA, "Shock"); // {R}
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 1);
        //
        // Spend only black and/or red mana on X. Soul Burn deals X damage to any target. You gain life equal
        // to the damage dealt, but not more than the amount of {B} spent on X, the player's life total before
        // the damage was dealt, the planeswalker's loyalty before the damage was dealt, or the creature's toughness.
        addCard(Zone.HAND, playerA, "Soul Burn"); // {X}{2}{B}, X=3 -> {3}{2}{B} reduced by {5} to {B}
        addCard(Zone.BATTLEFIELD, playerA, "Swamp", 1); // only {B} (0 black mana spent on X)

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Lightning Bolt", playerA);
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Shock", playerA);
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);
        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Spells you cast this turn");
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Soul Burn", playerB);
        setChoice(playerA, "X=3"); // {3}{2}{B} - {5} = {B}; deals 3 damage, gains 0 life

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertLife(playerB, 20 - 3);
        assertLife(playerA, 20 - 3 - 2);
        assertTappedCount("Swamp", true, 1);
    }

    @Test
    public void test_CostReduction_PartialXWithBlackSpentOnX_SoulBurn() {
        // Black spells you cast cost {1} less to cast.
        addCard(Zone.BATTLEFIELD, playerA, "Jet Medallion");
        //
        // Spend only black and/or red mana on X. Soul Burn deals X damage to any target. You gain life equal
        // to the damage dealt, but not more than the amount of {B} spent on X, the player's life total before
        // the damage was dealt, the planeswalker's loyalty before the damage was dealt, or the creature's toughness.
        addCard(Zone.HAND, playerA, "Soul Burn"); // {X}{2}{B}, X=3 -> {1} reduced from X leaving {2} + 2 black/red X + {B}
        addCard(Zone.BATTLEFIELD, playerA, "Swamp", 3); // pays {B} + 2 {B} on X
        addCard(Zone.BATTLEFIELD, playerA, "Island", 2); // pays fixed generic {2}

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Soul Burn", playerB);
        setChoice(playerA, "X=3"); // deals 3 damage, 2 {B} spent on X -> gains 2 life

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertLife(playerB, 20 - 3);
        assertLife(playerA, 20 + 2);
        assertTappedCount("Swamp", true, 3);
        assertTappedCount("Island", true, 2);
    }

    @Test
    public void test_CostIncrease_ExtraGenericNotRestricted_SoulBurn() {
        // Spend only black and/or red mana on X. Soul Burn deals X damage to any target. You gain life equal
        // to the damage dealt, but not more than the amount of {B} spent on X, the player's life total before
        // the damage was dealt, the planeswalker's loyalty before the damage was dealt, or the creature's toughness.
        addCard(Zone.HAND, playerA, "Soul Burn"); // {X}{2}{B} + {1} from Thalia = {3}{B} + 2 black/red X
        addCard(Zone.BATTLEFIELD, playerA, "Swamp", 3); // pays {B} + 2 {B} on X
        addCard(Zone.BATTLEFIELD, playerA, "Island", 3); // pays {2} + {1} tax
        //
        // Noncreature spells cost {1} more to cast.
        addCard(Zone.BATTLEFIELD, playerB, "Thalia, Guardian of Thraben");

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Soul Burn", playerB);
        setChoice(playerA, "X=2"); // deals 2 damage, 2 {B} spent on X -> gains 2 life

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertLife(playerB, 20 - 2);
        assertLife(playerA, 20 + 2);
        assertTappedCount("Swamp", true, 3);
        assertTappedCount("Island", true, 3);
    }

    @Test
    public void test_ActivatedAbilityCostReduction_TrainingGrounds_CryptRats() {
        // {X}: Crypt Rats deals X damage to each creature and each player. Spend only black mana on X.
        addCard(Zone.BATTLEFIELD, playerA, "Crypt Rats");
        addCard(Zone.BATTLEFIELD, playerA, "Swamp", 1); // pays {3} - {2} = {1} black mana
        //
        // Activated abilities of creatures you control cost up to {2} less to activate.
        // This effect can't reduce the amount of mana an ability costs to activate to less than one mana.
        addCard(Zone.BATTLEFIELD, playerA, "Training Grounds");

        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{X}:");
        setChoice(playerA, "X=3"); // {3} reduced by {2} to {1} black mana

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertLife(playerA, 20 - 3);
        assertLife(playerB, 20 - 3);
        assertGraveyardCount(playerA, "Crypt Rats", 1);
        assertTappedCount("Swamp", true, 1);
    }

    @Test
    public void test_ActivatedAbilityCostReduction_RemainingStillRestricted_CryptRats() {
        // {X}: Crypt Rats deals X damage to each creature and each player. Spend only black mana on X.
        addCard(Zone.BATTLEFIELD, playerA, "Crypt Rats");
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 1); // red mana cannot pay remaining {1} of black-only X
        //
        // Activated abilities of creatures you control cost up to {2} less to activate.
        // This effect can't reduce the amount of mana an ability costs to activate to less than one mana.
        addCard(Zone.BATTLEFIELD, playerA, "Training Grounds");

        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{X}:");
        setChoice(playerA, "X=3"); // {3} reduced to {1} black mana; Mountain cannot pay -> rolls back

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        String foundError = "";
        try {
            execute();
        } catch (AssertionError e) {
            foundError = e.getMessage();
        }
        Assert.assertEquals("Can't find ability to activate command: {X}:", foundError);
        assertLife(playerA, 20);
        assertLife(playerB, 20);
        assertPermanentCount(playerA, "Crypt Rats", 1);
    }

    @Test
    public void test_ActivatedAbilityCostReduction_Zirda_CrimsonHellkite() {
        // {X}, {T}: Crimson Hellkite deals X damage to target creature. Spend only red mana on X.
        addCard(Zone.BATTLEFIELD, playerA, "Crimson Hellkite");
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 1); // pays {3} - {2} = {1} red mana
        //
        // Abilities you activate that aren't mana abilities cost {2} less to activate.
        // This effect can't reduce the mana in that cost to less than one mana.
        addCard(Zone.BATTLEFIELD, playerA, "Zirda, the Dawnwaker");
        //
        addCard(Zone.BATTLEFIELD, playerB, "Hill Giant"); // 3/3

        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{X}, {T}:", "Hill Giant");
        setChoice(playerA, "X=3"); // {3} reduced by {2} to {1} red mana

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertGraveyardCount(playerB, "Hill Giant", 1);
        assertTapped("Crimson Hellkite", true);
        assertTappedCount("Mountain", true, 1);
    }

    @Test
    public void test_ActivatedAbilityCostReduction_TrainingGrounds_AtalyaSamiteMaster() {
        // {X}, {T}: Choose one — Prevent the next X damage that would be dealt to target creature this turn.
        // Spend only white mana on X. / You gain X life. Spend only white mana on X.
        addCard(Zone.BATTLEFIELD, playerA, "Atalya, Samite Master");
        addCard(Zone.BATTLEFIELD, playerA, "Plains", 1); // pays {3} - {2} = {1} white mana
        //
        // Activated abilities of creatures you control cost up to {2} less to activate.
        // This effect can't reduce the amount of mana an ability costs to activate to less than one mana.
        addCard(Zone.BATTLEFIELD, playerA, "Training Grounds");

        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{X}, {T}:");
        setChoice(playerA, "X=3"); // {3} reduced by {2} to {1} white mana
        setModeChoice(playerA, "2"); // You gain X life

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertLife(playerA, 20 + 3);
        assertTapped("Atalya, Samite Master", true);
        assertTappedCount("Plains", true, 1);
    }

    @Test
    public void test_ActivatedAbilityCostIncrease_AddedCostNotRestricted_AtalyaSamiteMaster() {
        // Atalya, Samite Master:
        // Cost modifiers which add a cost are not restricted to only white mana.
        // (2004-10-04)

        // {X}, {T}: Choose one — Prevent the next X damage that would be dealt to target creature this turn.
        // Spend only white mana on X. / You gain X life. Spend only white mana on X.
        addCard(Zone.BATTLEFIELD, playerA, "Atalya, Samite Master");
        addCard(Zone.BATTLEFIELD, playerA, "Plains", 1); // pays {1} white-only X
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 2); // pays {2} from Suppression Field
        //
        // Activated abilities cost {2} more to activate unless they're mana abilities.
        addCard(Zone.BATTLEFIELD, playerB, "Suppression Field");

        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{X}, {T}:");
        setChoice(playerA, "X=1"); // {1} white + {2} unrestricted generic
        setModeChoice(playerA, "2"); // You gain X life

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertLife(playerA, 20 + 1);
        assertTapped("Atalya, Samite Master", true);
        assertTappedCount("Plains", true, 1);
        assertTappedCount("Mountain", true, 2);
    }

    @Test
    public void test_ActivatedAbilityCostIncrease_CannotPayXWithOffColor_AtalyaSamiteMaster() {
        // {X}, {T}: Choose one — Prevent the next X damage that would be dealt to target creature this turn.
        // Spend only white mana on X. / You gain X life. Spend only white mana on X.
        addCard(Zone.BATTLEFIELD, playerA, "Atalya, Samite Master");
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 3); // can pay {2} tax, but not {1} white-only X
        //
        // Activated abilities cost {2} more to activate unless they're mana abilities.
        addCard(Zone.BATTLEFIELD, playerB, "Suppression Field");

        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{X}, {T}:");
        setChoice(playerA, "X=1"); // {1} white still cannot be paid with red mana -> rolls back
        setModeChoice(playerA, "2"); // You gain X life

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        String foundError = "";
        try {
            execute();
        } catch (AssertionError e) {
            foundError = e.getMessage();
        }
        Assert.assertEquals("Can't find ability to activate command: {X}, {T}:", foundError);
        assertLife(playerA, 20);
        assertTapped("Atalya, Samite Master", false);
    }

    @Test
    public void test_AnyColorManaSource_PaysRestrictedX_DrainLife() {
        // Spend only black mana on X. Drain Life deals X damage to any target. You gain life equal to the damage
        // dealt, but not more life than the player's life total before the damage was dealt, the planeswalker's
        // loyalty before the damage was dealt, or the creature's toughness.
        addCard(Zone.HAND, playerA, "Drain Life"); // {X}{1}{B}, X=2
        addCard(Zone.BATTLEFIELD, playerA, "Swamp", 1); // pays {B}
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 1); // pays {1}
        // {T}: Add one mana of any color.
        addCard(Zone.BATTLEFIELD, playerA, "Birds of Paradise", 2); // produce {B} for X=2

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Drain Life", playerB);
        setChoice(playerA, "X=2");
        setChoice(playerA, "Black"); // 1st Birds of Paradise
        setChoice(playerA, "Black"); // 2nd Birds of Paradise

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertLife(playerB, 20 - 2);
        assertLife(playerA, 20 + 2);
        assertTappedCount("Birds of Paradise", true, 2);
    }

    @Test
    public void test_SpendManaAsAnyColor_MycosynthLattice_DrainLife() {
        // Spend only black mana on X. Drain Life deals X damage to any target. You gain life equal to the damage
        // dealt, but not more life than the player's life total before the damage was dealt, the planeswalker's
        // loyalty before the damage was dealt, or the creature's toughness.
        addCard(Zone.HAND, playerA, "Drain Life"); // {X}{1}{B}, X=2
        addCard(Zone.BATTLEFIELD, playerA, "Island", 4); // spent as black mana via Mycosynth Lattice
        //
        // Players may spend mana as though it were mana of any color.
        addCard(Zone.BATTLEFIELD, playerA, "Mycosynth Lattice");

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Drain Life", playerB);
        setChoice(playerA, "X=2");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertLife(playerB, 20 - 2);
        assertLife(playerA, 20 + 2);
        assertTappedCount("Island", true, 4);
    }
}
