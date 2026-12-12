package org.mage.test.cards.mana;

import mage.Mana;
import mage.abilities.mana.ManaOptions;
import mage.constants.PhaseStep;
import mage.constants.Zone;
import org.junit.Assert;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestPlayerBase;

/**
 * Tests that temporary mana replacement effects do not permanently alter
 * the mana a permanent is considered able to produce after those effects leave
 * the battlefield or in subsequent games.
 *
 * @author JayDi85
 */
public class ManaReplacementRemovedTest extends CardTestPlayerBase {

    @Test
    public void test_ManaReplacementRemoved_CityOfBrass() {
        // {T}: Add one mana of any color.
        addCard(Zone.BATTLEFIELD, playerA, "City of Brass", 1);
        // {T}: Add {B}.
        addCard(Zone.BATTLEFIELD, playerA, "Swamp", 2);
        // Destroy target creature or enchantment an opponent controls. You lose life equal to that permanent's mana value.
        addCard(Zone.HAND, playerA, "Feed the Swarm", 1); // {1}{B}
        // Lightning Bolt deals 3 damage to any target.
        addCard(Zone.HAND, playerA, "Lightning Bolt", 1); // {R}

        // If a land is tapped for mana, it produces {B} instead of any other type and amount.
        addCard(Zone.BATTLEFIELD, playerB, "Contamination", 1);

        // Under Contamination, City of Brass only produces {B}, so Lightning Bolt ({R}) cannot be cast
        checkPlayableAbility("cannot cast Lightning Bolt under Contamination", 1, PhaseStep.PRECOMBAT_MAIN, playerA, "Cast Lightning Bolt", false);

        // Destroy Contamination using the two Swamps so City of Brass stays untapped
        activateManaAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Add {B}");
        activateManaAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Add {B}");
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Feed the Swarm", "Contamination");

        // After Contamination leaves the battlefield, City of Brass must again be able to produce {R}
        checkPlayableAbility("can cast Lightning Bolt after Contamination is destroyed", 1, PhaseStep.POSTCOMBAT_MAIN, playerA, "Cast Lightning Bolt", true);

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        assertPermanentCount(playerB, "Contamination", 0);
        assertTapped("City of Brass", false);
        ManaOptions available = playerA.getAvailableManaTest(currentGame);
        Assert.assertTrue("City of Brass should offer {Any} after Contamination is removed, got: " + available,
                available.contains(Mana.AnyMana(1)));
    }

    @Test
    public void test_ManaReplacementRemoved_LotusField() {
        // {T}: Add three mana of any one color.
        addCard(Zone.BATTLEFIELD, playerA, "Lotus Field", 1);
        // {T}: Add {W}.
        addCard(Zone.BATTLEFIELD, playerA, "Plains", 2);
        // Destroy target artifact or enchantment.
        addCard(Zone.HAND, playerA, "Disenchant", 1); // {1}{W}
        // Draw two cards.
        addCard(Zone.HAND, playerA, "Divination", 1); // {2}{U}

        // If a land is tapped for two or more mana, it produces {C} instead of any other type and amount.
        addCard(Zone.BATTLEFIELD, playerB, "Damping Sphere", 1);

        // Under Damping Sphere, Lotus Field only produces {C}, so Divination ({2}{U}) cannot be cast
        checkPlayableAbility("cannot cast Divination under Damping Sphere", 1, PhaseStep.PRECOMBAT_MAIN, playerA, "Cast Divination", false);

        // Destroy Damping Sphere using the two Plains so Lotus Field stays untapped
        activateManaAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Add {W}");
        activateManaAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Add {W}");
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Disenchant", "Damping Sphere");

        // After Damping Sphere leaves the battlefield, Lotus Field must again produce three mana of any color
        checkPlayableAbility("can cast Divination after Damping Sphere is destroyed", 1, PhaseStep.POSTCOMBAT_MAIN, playerA, "Cast Divination", true);

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        assertPermanentCount(playerB, "Damping Sphere", 0);
        assertTapped("Lotus Field", false);
        ManaOptions available = playerA.getAvailableManaTest(currentGame);
        Assert.assertTrue("Lotus Field should offer {Any}{Any}{Any} after Damping Sphere is removed, got: " + available,
                available.contains(Mana.AnyMana(3)));
    }

    @Test
    public void test_ManaMultiplierRemoved_FiremindVessel() {
        // {T}: Add two mana of different colors.
        addCard(Zone.BATTLEFIELD, playerA, "Firemind Vessel", 1);
        // If you tap a permanent for mana, it produces three times as much of that mana instead.
        addCard(Zone.BATTLEFIELD, playerA, "Nyxbloom Ancient", 1);
        // {T}: Add {B}.
        addCard(Zone.BATTLEFIELD, playerA, "Swamp", 1);
        // Destroy target nonblack creature.
        addCard(Zone.HAND, playerA, "Doom Blade", 1); // {1}{B}
        // Vanilla {3}{R} creature
        addCard(Zone.HAND, playerA, "Hill Giant", 1); // {3}{R}

        // With Nyxbloom Ancient, Firemind Vessel alone produces 6 mana of two colors, so Hill Giant ({3}{R}) is playable
        checkPlayableAbility("can cast Hill Giant with Nyxbloom Ancient", 1, PhaseStep.PRECOMBAT_MAIN, playerA, "Cast Hill Giant", true);

        // Tap Swamp for {B}{B}{B} (tripled by Nyxbloom Ancient) and destroy Nyxbloom Ancient with Doom Blade
        activateManaAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Add {B}");
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Doom Blade", "Nyxbloom Ancient");

        // In postcombat main (extra {B} emptied, Swamp tapped), only Firemind Vessel (2 mana) remains available
        checkPlayableAbility("cannot cast Hill Giant after Nyxbloom Ancient is destroyed", 1, PhaseStep.POSTCOMBAT_MAIN, playerA, "Cast Hill Giant", false);

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        assertPermanentCount(playerA, "Nyxbloom Ancient", 0);
        assertTapped("Firemind Vessel", false);
        ManaOptions available = playerA.getAvailableManaTest(currentGame);
        Assert.assertFalse("Firemind Vessel must still produce mana options", available.isEmpty());
        for (Mana option : available) {
            Assert.assertEquals("Each Firemind Vessel mana option must have 2 mana after Nyxbloom Ancient leaves, got: " + available,
                    2, option.count());
        }
    }

    @Test
    public void test_AvailableManaCountWithoutMultiplier_FiremindVessel() {
        // {T}: Add two mana of different colors.
        addCard(Zone.BATTLEFIELD, playerA, "Firemind Vessel", 1);
        // Vanilla {3}{R} creature
        addCard(Zone.HAND, playerA, "Hill Giant", 1); // {3}{R}

        // Firemind Vessel alone produces 2 mana, so Hill Giant ({3}{R}) cannot be cast
        checkPlayableAbility("cannot cast Hill Giant with Firemind Vessel alone", 1, PhaseStep.PRECOMBAT_MAIN, playerA, "Cast Hill Giant", false);

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.PRECOMBAT_MAIN);
        execute();

        ManaOptions available = playerA.getAvailableManaTest(currentGame);
        Assert.assertFalse("Firemind Vessel must produce mana options", available.isEmpty());
        for (Mana option : available) {
            Assert.assertEquals("Each Firemind Vessel mana option must have 2 mana, got: " + available,
                    2, option.count());
        }
    }
}
