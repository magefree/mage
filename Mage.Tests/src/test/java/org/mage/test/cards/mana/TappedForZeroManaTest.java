package org.mage.test.cards.mana;

import mage.abilities.mana.ManaOptions;
import mage.constants.PhaseStep;
import mage.constants.Zone;
import mage.counters.CounterType;
import org.junit.Assert;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestPlayerBase;

import static org.mage.test.utils.ManaOptionsTestUtils.assertManaOptions;

/**
 * 106.12
 * To “tap [a permanent] for mana” is to activate a mana ability of that permanent that includes the
 * {T} symbol in its activation cost. See rule 605, “Mana Abilities.”
 * <p>
 * 106.12a
 * An ability that triggers whenever a permanent “is tapped for mana” or is tapped for mana of a
 * specified type triggers whenever such a mana ability resolves and produces mana or the specified
 * type of mana.
 * <p>
 * 106.12b
 * A replacement effect that applies if a permanent “is tapped for mana” or tapped for mana of a
 * specific type and/or amount modifies the mana production event while such an ability is resolving
 * and producing mana or the specified type and/or amount of mana.
 * <p>
 * 605.2
 * A mana ability remains a mana ability even if the game state doesn’t allow it to produce mana.
 *
 * @author JayDi85
 */
public class TappedForZeroManaTest extends CardTestPlayerBase {

    @Test
    public void test_TappedForZeroMana_GaeasCradleAndFertileGround() {
        // {T}: Add {G} for each creature you control.
        addCard(Zone.BATTLEFIELD, playerA, "Gaea's Cradle");
        // Enchant land
        // Whenever enchanted land is tapped for mana, its controller adds an additional one mana of any color.
        addCard(Zone.HAND, playerA, "Fertile Ground"); // {1}{G}
        addCard(Zone.BATTLEFIELD, playerA, "Forest", 1);
        addCard(Zone.BATTLEFIELD, playerA, "Plains", 1);
        //
        addCard(Zone.HAND, playerA, "Lightning Bolt"); // {R}

        activateManaAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Add {G}."); // pay Fertile Ground by Forest and Plains only
        activateManaAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Add {W}.");
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Fertile Ground", "Gaea's Cradle");
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);

        // Both lands are tapped; Gaea's Cradle with 0 creatures produces no mana, so Fertile Ground won't trigger
        checkPlayableAbility("cannot cast Lightning Bolt with 0 creatures", 1, PhaseStep.PRECOMBAT_MAIN, playerA, "Cast Lightning Bolt", false);

        // Tapping Gaea's Cradle for 0 mana is still legal (605.2), produces no mana, and does not trigger Fertile Ground (106.12a)
        activateManaAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Add {G} for each");
        checkManaPool("no mana produced", 1, PhaseStep.PRECOMBAT_MAIN, playerA, "G", 0);
        checkManaPool("no red mana from Fertile Ground", 1, PhaseStep.PRECOMBAT_MAIN, playerA, "R", 0);

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.PRECOMBAT_MAIN);
        execute();

        assertPermanentCount(playerA, "Fertile Ground", 1);
        assertTapped("Gaea's Cradle", true);
        Assert.assertEquals("mana pool must be empty", 0, playerA.getManaPool().count());
    }

    @Test
    public void test_TappedForMana_GaeasCradleAndFertileGround() {
        // {T}: Add {G} for each creature you control.
        addCard(Zone.BATTLEFIELD, playerA, "Gaea's Cradle");
        // Enchant land
        // Whenever enchanted land is tapped for mana, its controller adds an additional one mana of any color.
        addCard(Zone.HAND, playerA, "Fertile Ground"); // {1}{G}
        addCard(Zone.BATTLEFIELD, playerA, "Forest", 1);
        addCard(Zone.BATTLEFIELD, playerA, "Plains", 1);
        //
        addCard(Zone.BATTLEFIELD, playerA, "Grizzly Bears"); // creature 2/2
        addCard(Zone.HAND, playerA, "Lightning Bolt"); // {R}

        activateManaAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Add {G}."); // pay Fertile Ground by Forest and Plains only
        activateManaAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Add {W}.");
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Fertile Ground", "Gaea's Cradle");
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);

        // With 1 creature, Gaea's Cradle produces {G} and Fertile Ground adds one mana of any color
        checkPlayableAbility("can cast Lightning Bolt with 1 creature", 1, PhaseStep.PRECOMBAT_MAIN, playerA, "Cast Lightning Bolt", true);

        activateManaAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Add {G} for each");
        setChoice(playerA, "Red"); // choose red for Fertile Ground
        checkManaPool("green mana from Gaea's Cradle", 1, PhaseStep.PRECOMBAT_MAIN, playerA, "G", 1);
        checkManaPool("red mana from Fertile Ground", 1, PhaseStep.PRECOMBAT_MAIN, playerA, "R", 1);

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.PRECOMBAT_MAIN);
        execute();

        assertTapped("Gaea's Cradle", true);
    }

    @Test
    public void test_TappedForZeroMana_GaeasCradleAndContamination() {
        // {T}: Add {G} for each creature you control.
        addCard(Zone.BATTLEFIELD, playerA, "Gaea's Cradle");
        // If a land is tapped for mana, it produces {B} instead of any other type and amount.
        addCard(Zone.BATTLEFIELD, playerB, "Contamination");
        //
        addCard(Zone.HAND, playerA, "Dark Ritual"); // {B}

        // Gaea's Cradle produces no mana with 0 creatures, so Contamination does not apply (106.12b)
        checkPlayableAbility("cannot cast Dark Ritual with 0 creatures", 1, PhaseStep.PRECOMBAT_MAIN, playerA, "Cast Dark Ritual", false);

        activateManaAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Add {G}");
        checkManaPool("no black mana from Contamination", 1, PhaseStep.PRECOMBAT_MAIN, playerA, "B", 0);

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.PRECOMBAT_MAIN);
        execute();

        assertTapped("Gaea's Cradle", true);
        Assert.assertEquals("mana pool must be empty", 0, playerA.getManaPool().count());
    }

    @Test
    public void test_TappedForMana_GaeasCradleAndContamination() {
        // {T}: Add {G} for each creature you control.
        addCard(Zone.BATTLEFIELD, playerA, "Gaea's Cradle");
        // If a land is tapped for mana, it produces {B} instead of any other type and amount.
        addCard(Zone.BATTLEFIELD, playerB, "Contamination");
        //
        addCard(Zone.BATTLEFIELD, playerA, "Grizzly Bears"); // creature 2/2
        addCard(Zone.HAND, playerA, "Dark Ritual"); // {B}

        // With 1 creature, Gaea's Cradle produces mana and Contamination replaces it with {B}
        checkPlayableAbility("can cast Dark Ritual with 1 creature", 1, PhaseStep.PRECOMBAT_MAIN, playerA, "Cast Dark Ritual", true);

        activateManaAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Add {G}");
        checkManaPool("black mana from Contamination", 1, PhaseStep.PRECOMBAT_MAIN, playerA, "B", 1);
        checkManaPool("no green mana", 1, PhaseStep.PRECOMBAT_MAIN, playerA, "G", 0);

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.PRECOMBAT_MAIN);
        execute();

        assertTapped("Gaea's Cradle", true);
    }

    @Test
    public void test_TappedForZeroMana_CabalCoffersAndFertileGround() {
        // {2}, {T}: Add {B} for each Swamp you control.
        addCard(Zone.BATTLEFIELD, playerA, "Cabal Coffers");
        // Enchant land
        // Whenever enchanted land is tapped for mana, its controller adds an additional one mana of any color.
        addCard(Zone.HAND, playerA, "Fertile Ground"); // {1}{G}
        addCard(Zone.BATTLEFIELD, playerA, "Forest", 2);
        //
        addCard(Zone.BATTLEFIELD, playerA, "Plains", 2);
        addCard(Zone.HAND, playerA, "Lightning Bolt"); // {R}

        activateManaAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Add {G}", 2); // pay Fertile Ground by Forests only
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Fertile Ground", "Cabal Coffers");
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);

        // Only {W}{W} is available; Cabal Coffers produces 0 mana with 0 Swamps so Fertile Ground won't trigger
        checkPlayableAbility("cannot cast Lightning Bolt with 0 Swamps", 1, PhaseStep.PRECOMBAT_MAIN, playerA, "Cast Lightning Bolt", false);

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.PRECOMBAT_MAIN);
        execute();

        ManaOptions manaOptions = playerA.getAvailableManaTest(currentGame);
        Assert.assertEquals("mana variations don't fit", 1, manaOptions.size());
        assertManaOptions("{W}{W}", manaOptions);
    }

    @Test
    public void test_TappedForMana_CabalCoffersAndFertileGround() {
        // {2}, {T}: Add {B} for each Swamp you control.
        addCard(Zone.BATTLEFIELD, playerA, "Cabal Coffers");
        // Enchant land
        // Whenever enchanted land is tapped for mana, its controller adds an additional one mana of any color.
        addCard(Zone.HAND, playerA, "Fertile Ground"); // {1}{G}
        addCard(Zone.BATTLEFIELD, playerA, "Forest", 2);
        //
        addCard(Zone.BATTLEFIELD, playerA, "Plains", 1);
        addCard(Zone.BATTLEFIELD, playerA, "Swamp", 1);
        addCard(Zone.HAND, playerA, "Lightning Bolt"); // {R}

        activateManaAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Add {G}", 2); // pay Fertile Ground by Forests only
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Fertile Ground", "Cabal Coffers");
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);

        // With 1 Swamp, paying {2} for Cabal Coffers produces {B} and triggers Fertile Ground for {R}
        checkPlayableAbility("can cast Lightning Bolt with 1 Swamp", 1, PhaseStep.PRECOMBAT_MAIN, playerA, "Cast Lightning Bolt", true);

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.PRECOMBAT_MAIN);
        execute();
    }

    @Test
    public void test_TappedForZeroMana_RhysticCaveAndFertileGround() {
        // Rhystic Cave:
        // If a player pays {1}, Rhystic Cave does not produce any mana, and is not considered to have
        // been tapped for mana. Things which trigger of the land being tapped for mana will not trigger.
        // (2004-10-04)

        // {T}: Choose a color. Add one mana of that color unless any player pays {1}. Activate only as an instant.
        addCard(Zone.BATTLEFIELD, playerA, "Rhystic Cave");
        // Enchant land
        // Whenever enchanted land is tapped for mana, its controller adds an additional one mana of any color.
        addCard(Zone.HAND, playerA, "Fertile Ground"); // {1}{G}
        addCard(Zone.BATTLEFIELD, playerA, "Forest", 2);
        //
        addCard(Zone.HAND, playerA, "Lightning Bolt"); // {R}
        addCard(Zone.BATTLEFIELD, playerB, "Mountain", 1);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Fertile Ground", "Rhystic Cave");
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);

        // Rhystic Cave cannot be activated during spell casting and must not falsely expose Fertile Ground's mana
        checkPlayableAbility("cannot cast Lightning Bolt via Rhystic Cave", 1, PhaseStep.PRECOMBAT_MAIN, playerA, "Cast Lightning Bolt", false);

        // Activate Rhystic Cave as an instant; opponent pays {1}, so no mana is produced and Fertile Ground does not trigger
        activateManaAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Choose a color");
        setChoice(playerA, false); // playerA does not pay {1}
        setChoice(playerB, true); // playerB pays {1} to prevent mana
        checkManaPool("no mana produced when prevented", 1, PhaseStep.PRECOMBAT_MAIN, playerA, "R", 0);

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.PRECOMBAT_MAIN);
        execute();

        assertTapped("Rhystic Cave", true);
        Assert.assertEquals("mana pool must be empty", 0, playerA.getManaPool().count());
    }

    @Test
    public void test_TappedForZeroMana_GyreSageAndLeylineOfAbundance() {
        // {T}: Add {G} for each +1/+1 counter on Gyre Sage.
        addCard(Zone.BATTLEFIELD, playerA, "Gyre Sage"); // creature 1/2, 0 counters
        // Whenever you tap a creature for mana, add an additional {G}.
        addCard(Zone.BATTLEFIELD, playerA, "Leyline of Abundance");
        //
        addCard(Zone.BATTLEFIELD, playerA, "Forest", 1);
        addCard(Zone.HAND, playerA, "Grizzly Bears"); // {1}{G}

        // Only {G} from Forest is available; Gyre Sage has 0 counters so Leyline of Abundance won't trigger
        checkPlayableAbility("cannot cast Grizzly Bears with 0 counters on Gyre Sage", 1, PhaseStep.PRECOMBAT_MAIN, playerA, "Cast Grizzly Bears", false);

        activateManaAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Add {G} for each");
        checkManaPool("no green mana from Gyre Sage or Leyline", 1, PhaseStep.PRECOMBAT_MAIN, playerA, "G", 0);

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.PRECOMBAT_MAIN);
        execute();

        assertTapped("Gyre Sage", true);
        ManaOptions manaOptions = playerA.getAvailableManaTest(currentGame);
        Assert.assertEquals("mana variations don't fit", 1, manaOptions.size());
        assertManaOptions("{G}", manaOptions);
    }

    @Test
    public void test_TappedForMana_GyreSageAndLeylineOfAbundance() {
        // {T}: Add {G} for each +1/+1 counter on Gyre Sage.
        addCard(Zone.BATTLEFIELD, playerA, "Gyre Sage"); // creature 1/2
        // Whenever you tap a creature for mana, add an additional {G}.
        addCard(Zone.BATTLEFIELD, playerA, "Leyline of Abundance");
        //
        addCard(Zone.HAND, playerA, "Grizzly Bears"); // {1}{G}

        addCounters(1, PhaseStep.UPKEEP, playerA, "Gyre Sage", CounterType.P1P1, 1);

        // With 1 +1/+1 counter, Gyre Sage produces {G} and Leyline of Abundance adds an additional {G}
        checkPlayableAbility("can cast Grizzly Bears with 1 counter on Gyre Sage", 1, PhaseStep.PRECOMBAT_MAIN, playerA, "Cast Grizzly Bears", true);

        activateManaAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Add {G} for each");
        checkManaPool("green mana from Gyre Sage + Leyline of Abundance", 1, PhaseStep.PRECOMBAT_MAIN, playerA, "G", 1 + 1);

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.PRECOMBAT_MAIN);
        execute();

        assertTapped("Gyre Sage", true);
    }

    @Test
    public void test_TappedForZeroMana_HelgaSkittishSeerAndLeylineOfAbundance() {
        // {T}: Add X mana of any one color, where X is Helga, Skittish Seer's power.
        addCard(Zone.BATTLEFIELD, playerA, "Helga, Skittish Seer"); // creature 1/3
        // Whenever you tap a creature for mana, add an additional {G}.
        addCard(Zone.BATTLEFIELD, playerA, "Leyline of Abundance");
        //
        addCard(Zone.BATTLEFIELD, playerA, "Forest", 1);
        addCard(Zone.HAND, playerA, "Grizzly Bears"); // {1}{G}

        addCounters(1, PhaseStep.UPKEEP, playerA, "Helga, Skittish Seer", CounterType.M1M1, 1); // power becomes 0

        // Helga has 0 power, so only {G} from Forest is available; Leyline of Abundance must not add {G}
        checkPlayableAbility("cannot cast Grizzly Bears with 0-power Helga", 1, PhaseStep.PRECOMBAT_MAIN, playerA, "Cast Grizzly Bears", false);

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.PRECOMBAT_MAIN);
        execute();

        ManaOptions manaOptions = playerA.getAvailableManaTest(currentGame);
        Assert.assertEquals("mana variations don't fit", 1, manaOptions.size());
        assertManaOptions("{G}", manaOptions);
    }

    @Test
    public void test_TappedForZeroMana_ManascapeRefractorPreservesOtherMana() {
        // {T}: Add {G} for each creature you control.
        addCard(Zone.BATTLEFIELD, playerA, "Gaea's Cradle");
        // {T}: Add {W} for each enchantment you control.
        addCard(Zone.BATTLEFIELD, playerA, "Serra's Sanctum");
        // Manascape Refractor enters tapped.
        // Manascape Refractor has all activated abilities of all lands on the battlefield.
        addCard(Zone.BATTLEFIELD, playerA, "Manascape Refractor");
        //
        // {T}: Add {C}{C}.
        addCard(Zone.BATTLEFIELD, playerA, "Sol Ring");
        addCard(Zone.HAND, playerA, "Sol Ring"); // {1}

        // Wait until turn 3 so Manascape Refractor has untapped with both zero-mana abilities
        checkPlayableAbility("can still cast Sol Ring using existing Sol Ring", 3, PhaseStep.PRECOMBAT_MAIN, playerA, "Cast Sol Ring", true);

        setStrictChooseMode(true);
        setStopAt(3, PhaseStep.PRECOMBAT_MAIN);
        execute();

        ManaOptions manaOptions = playerA.getAvailableManaTest(currentGame);
        Assert.assertEquals("mana variations don't fit", 1, manaOptions.size());
        assertManaOptions("{C}{C}", manaOptions);
    }
}
