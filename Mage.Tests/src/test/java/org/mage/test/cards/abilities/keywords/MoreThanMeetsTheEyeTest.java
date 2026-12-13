package org.mage.test.cards.abilities.keywords;

import mage.ObjectColor;
import mage.constants.PhaseStep;
import mage.constants.SubType;
import mage.constants.Zone;
import mage.game.stack.Spell;
import org.junit.Assert;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestPlayerBase;

/**
 * 712.8a
 * If a double-faced card or a copy of a double-faced card is cast as a spell “transformed” or “converted,”
 * it’s put on the stack with its back face up.
 * <p>
 * 712.8c
 * Only the face that will be face up on the stack is evaluated to determine if it can be cast. Only that
 * face is considered to be put onto the stack.
 * <p>
 * 702.162a
 * More Than Meets the Eye represents a static ability that functions in any zone from which the spell may
 * be cast. “More Than Meets the Eye [cost]” means “You may cast this card converted by paying [cost] rather
 * than its mana cost.” Casting a spell using its More Than Meets the Eye ability follows the rules for
 * paying alternative costs (see 601.2b and 601.2f–h). See rule 701.28, “Convert.”
 *
 * @author JayDi85
 */
public class MoreThanMeetsTheEyeTest extends CardTestPlayerBase {

    @Test
    public void test_CastConvertedOnStack_OptimusPrime() {
        // Optimus Prime, Hero // Optimus Prime, Autobot Leader ruling:
        // When you cast a spell using its More Than Meets the Eye ability, the card is put onto the stack
        // with its back face up. The resulting spell has all characteristics of that face.
        // (2022-10-14)

        // More Than Meets the Eye {2}{U}{R}{W}
        // Front: Optimus Prime, Hero {3}{U}{R}{W} 4/8 Artifact Creature — Robot;
        // Back: Optimus Prime, Autobot Leader 6/8 Artifact — Vehicle (WUR)
        addCard(Zone.HAND, playerA, "Optimus Prime, Hero"); // More Than Meets the Eye {2}{U}{R}{W}
        addCard(Zone.BATTLEFIELD, playerA, "Plains", 1);
        addCard(Zone.BATTLEFIELD, playerA, "Island", 1);
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 1);
        addCard(Zone.BATTLEFIELD, playerA, "Wastes", 2);

        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Cast Optimus Prime, Autobot Leader using More than Meets the Eye");
        checkStackObject("converted spell on stack", 1, PhaseStep.PRECOMBAT_MAIN, playerA,
                "Cast Optimus Prime, Autobot Leader using More than Meets the Eye", 1);
        runCode("check stack characteristics", 1, PhaseStep.PRECOMBAT_MAIN, playerA, (info, player, game) -> {
            Spell spell = (Spell) game.getStack().getFirstOrNull();
            Assert.assertNotNull("Converted spell should be on stack", spell);
            Assert.assertEquals("Optimus Prime, Autobot Leader", spell.getName());
            Assert.assertTrue("Should be an artifact spell", spell.isArtifact(game));
            Assert.assertFalse("Should not be a creature spell", spell.isCreature(game));
            Assert.assertTrue("Should be a Vehicle spell", spell.hasSubtype(SubType.VEHICLE, game));
            Assert.assertFalse("Should not be a Robot spell", spell.hasSubtype(SubType.ROBOT, game));
            Assert.assertEquals(6, spell.getPower().getValue());
            Assert.assertEquals(8, spell.getToughness().getValue());
            Assert.assertEquals(6, spell.getManaValue()); // front face {3}{U}{R}{W}
            Assert.assertEquals("{2}{U}{R}{W}", spell.getSpellAbility().getManaCosts().getText());
        });

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        assertPermanentCount(playerA, "Optimus Prime, Autobot Leader", 1);
        assertPermanentCount(playerA, "Optimus Prime, Hero", 0);
    }

    @Test
    public void test_CastConvertedAsNoncreature_Blaster() {
        // Blaster, Combat DJ // Blaster, Morale Booster ruling:
        // When you cast a spell using its More Than Meets the Eye ability, the card is put onto the stack
        // with its back face up. The resulting spell has all characteristics of that face.
        // (2022-10-14)

        // More Than Meets the Eye {1}{R}{G} (back face Blaster, Morale Booster is a noncreature Artifact)
        addCard(Zone.HAND, playerA, "Blaster, Combat DJ"); // More Than Meets the Eye {1}{R}{G}
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 2);
        addCard(Zone.BATTLEFIELD, playerA, "Forest", 1);
        //
        // Counter target creature spell.
        addCard(Zone.HAND, playerB, "Essence Scatter"); // {1}{U}
        //
        // Counter target noncreature spell.
        addCard(Zone.HAND, playerB, "Negate"); // {1}{U}
        addCard(Zone.BATTLEFIELD, playerB, "Island", 2);

        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Cast Blaster, Morale Booster using More than Meets the Eye");
        checkPlayableAbility("Essence Scatter cannot target noncreature back face", 1, PhaseStep.PRECOMBAT_MAIN, playerB, "Cast Essence Scatter", false);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerB, "Negate", "Blaster, Morale Booster", "Blaster, Morale Booster");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        assertPermanentCount(playerA, "Blaster, Morale Booster", 0);
        assertPermanentCount(playerA, "Blaster, Combat DJ", 0);
        assertGraveyardCount(playerA, "Blaster, Combat DJ", 1);
        assertGraveyardCount(playerB, "Negate", 1);
    }

    @Test
    public void test_CastConvertedProwessAndManaValue_Slicer() {
        // Slicer, Hired Muscle // Slicer, High-Speed Antagonist ruling:
        // To determine the total cost of a spell, start with the mana cost or alternative cost (such as a
        // More Than Meets the Eye cost) you're paying, add any cost increases, then apply any cost
        // reductions. The mana value of a spell cast using More Than Meets the Eye is determined by the
        // mana cost on the front face of the card, no matter what the total cost to cast the spell was.
        // (2022-10-14)

        // More Than Meets the Eye {2}{R} (front {4}{R} MV 5; back noncreature Artifact — Vehicle)
        addCard(Zone.HAND, playerA, "Slicer, Hired Muscle"); // More Than Meets the Eye {2}{R}
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 3);
        //
        // Prowess (Whenever you cast a noncreature spell, this creature gets +1/+1 until end of turn.)
        addCard(Zone.BATTLEFIELD, playerA, "Monastery Swiftspear"); // 1/2
        //
        // Counter target spell with mana value 4 or greater.
        addCard(Zone.HAND, playerB, "Disdainful Stroke"); // {1}{U}
        addCard(Zone.BATTLEFIELD, playerB, "Island", 2);

        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Cast Slicer, High-Speed Antagonist using More than Meets the Eye");

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerB, "Disdainful Stroke", "Slicer, High-Speed Antagonist", "Slicer, High-Speed Antagonist");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        assertGraveyardCount(playerA, "Slicer, Hired Muscle", 1);
        assertGraveyardCount(playerB, "Disdainful Stroke", 1);
        assertPowerToughness(playerA, "Monastery Swiftspear", 1 + 1, 2 + 1);
    }

    @Test
    public void test_CastConvertedWithVehicleMana_OptimusPrime() {
        // Optimus Prime, Hero // Optimus Prime, Autobot Leader ruling:
        // When you cast a spell using its More Than Meets the Eye ability, the card is put onto the stack
        // with its back face up. The resulting spell has all characteristics of that face.
        // (2022-10-14)

        // More Than Meets the Eye {2}{U}{R}{W} (back face Optimus Prime, Autobot Leader is a Vehicle)
        addCard(Zone.HAND, playerA, "Optimus Prime, Hero"); // More Than Meets the Eye {2}{U}{R}{W}
        addCard(Zone.BATTLEFIELD, playerA, "Plains", 1);
        addCard(Zone.BATTLEFIELD, playerA, "Island", 1);
        addCard(Zone.BATTLEFIELD, playerA, "Wastes", 2);
        //
        // {T}: Add one mana of any color. Spend this mana only to cast a Pilot or Vehicle spell.
        addCard(Zone.BATTLEFIELD, playerA, "Mech Hangar"); // sole source of {R}

        activateManaAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Add one mana of any color");
        setChoice(playerA, "Red"); // add {R} for Vehicle spell
        activateManaAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Add {W}");
        activateManaAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Add {U}");
        activateManaAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Add {C}", 2);
        checkPlayableAbility("converted Vehicle face is castable with Mech Hangar", 1, PhaseStep.PRECOMBAT_MAIN, playerA,
                "Cast Optimus Prime, Autobot Leader using More than Meets the Eye", true);
        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Cast Optimus Prime, Autobot Leader using More than Meets the Eye");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        assertPermanentCount(playerA, "Optimus Prime, Autobot Leader", 1);
    }

    @Test
    public void test_CastFrontFaceWithVehicleMana_OptimusPrime() {
        // Optimus Prime, Hero // Optimus Prime, Autobot Leader ruling:
        // When you cast a spell using its More Than Meets the Eye ability, the card is put onto the stack
        // with its back face up. The resulting spell has all characteristics of that face.
        // (2022-10-14)

        // Front face Optimus Prime, Hero is a Robot (not a Pilot or Vehicle); back face is a Vehicle
        addCard(Zone.HAND, playerA, "Optimus Prime, Hero"); // {3}{U}{R}{W} / More Than Meets the Eye {2}{U}{R}{W}
        addCard(Zone.BATTLEFIELD, playerA, "Plains", 1);
        addCard(Zone.BATTLEFIELD, playerA, "Island", 1);
        addCard(Zone.BATTLEFIELD, playerA, "Wastes", 3);
        //
        // {T}: Add one mana of any color. Spend this mana only to cast a Pilot or Vehicle spell.
        addCard(Zone.BATTLEFIELD, playerA, "Mech Hangar"); // sole source of {R}

        activateManaAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Add one mana of any color");
        setChoice(playerA, "Red"); // add {R} for Vehicle spell
        activateManaAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Add {W}");
        activateManaAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Add {U}");
        activateManaAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Add {C}", 3);
        checkPlayableAbility("front Robot face cannot use Mech Hangar Vehicle mana", 1, PhaseStep.PRECOMBAT_MAIN, playerA,
                "Cast Optimus Prime, Hero", false);
        checkPlayableAbility("converted Vehicle face can use Mech Hangar Vehicle mana", 1, PhaseStep.PRECOMBAT_MAIN, playerA,
                "Cast Optimus Prime, Autobot Leader using More than Meets the Eye", true);

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.POSTCOMBAT_MAIN);
        execute();
    }

    @Test
    public void test_CopyConvertedSpell_Slicer() {
        // Slicer, Hired Muscle // Slicer, High-Speed Antagonist ruling:
        // If you copy a permanent spell cast this way, the copy has the characteristics of the card's back
        // face, even though it isn't itself a double-faced card.
        // (2022-10-14)

        // More Than Meets the Eye {2}{R} (back face Slicer, High-Speed Antagonist)
        addCard(Zone.HAND, playerA, "Slicer, Hired Muscle"); // More Than Meets the Eye {2}{R}
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 3);
        //
        // {4}, {T}: Copy target permanent spell you control.
        addCard(Zone.BATTLEFIELD, playerA, "Lithoform Engine");
        addCard(Zone.BATTLEFIELD, playerA, "Wastes", 4);
        //
        // The "legend rule" doesn't apply to permanents you control.
        addCard(Zone.BATTLEFIELD, playerA, "Mirror Box");

        activateManaAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Add {R}", 3);
        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Cast Slicer, High-Speed Antagonist using More than Meets the Eye");

        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{4}, {T}: Copy target permanent spell you control", "Slicer, High-Speed Antagonist");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        assertPermanentCount(playerA, "Slicer, High-Speed Antagonist", 2);
        assertPermanentCount(playerA, "Slicer, Hired Muscle", 0);
    }

    @Test
    public void test_CastConvertedColorChange_Slicer() {
        // Slicer, Hired Muscle // Slicer, High-Speed Antagonist ruling:
        // A spell cast this way enters the battlefield with its back face up.
        // (2022-10-14)

        // More Than Meets the Eye {2}{R} (back face Slicer, High-Speed Antagonist is red)
        addCard(Zone.HAND, playerA, "Slicer, Hired Muscle"); // More Than Meets the Eye {2}{R}
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 3);
        //
        // Target spell or permanent becomes white.
        addCard(Zone.HAND, playerA, "Purelace"); // {W}
        addCard(Zone.BATTLEFIELD, playerA, "Plains", 1);

        activateManaAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Add {R}", 3);
        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Cast Slicer, High-Speed Antagonist using More than Meets the Eye");

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Purelace", "Slicer, High-Speed Antagonist", "Slicer, High-Speed Antagonist");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        assertPermanentCount(playerA, "Slicer, High-Speed Antagonist", 1);
        assertColor(playerA, "Slicer, High-Speed Antagonist", ObjectColor.WHITE, true);
        assertColor(playerA, "Slicer, High-Speed Antagonist", ObjectColor.RED, false);
    }
}
