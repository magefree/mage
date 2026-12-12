package org.mage.test.cards.single.msc;

import mage.constants.PhaseStep;
import mage.constants.Zone;
import org.junit.Assert;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestPlayerBase;

/**
 * Hulk's Thunderclap
 * {1}{G} Sorcery
 * As an additional cost to cast this spell, you may behold a Gamma creature.
 * Target creature you control deals damage equal to its power to another target creature.
 * If this spell's additional cost was paid, destroy target noncreature artifact or noncreature enchantment.
 * <p>
 * Scryfall lists no rulings for this card, so the expected behaviour comes from the comprehensive rules.
 * <p>
 * 601.2c
 * A spell may require some targets only if an additional cost was chosen for it, otherwise it is cast as
 * though it did not require those targets. That is why the artifact or enchantment is only targeted when
 * the behold cost was paid.
 * <p>
 * 601.2c
 * The same object can't be chosen twice for one instance of the word "target", so the creature dealing the
 * damage can't be the creature being dealt damage.
 * <p>
 * 608.2b
 * A spell is countered on resolution only if all of its targets are illegal. With one illegal target the
 * rest of the spell still does as much as it can.
 * <p>
 * 608.2f
 * The power of the creature is read as the spell resolves, not when it is cast.
 * <p>
 * 702.2b / 702.15b
 * The creature deals the damage, not the spell, so its deathtouch and lifelink apply.
 *
 * @author DarioBarrabinoDev
 */
public class HulksThunderclapTest extends CardTestPlayerBase {

    @Test
    public void test_BeholdPaid_DestroysArtifact() {
        addCard(Zone.HAND, playerA, "Hulk's Thunderclap");
        addCard(Zone.BATTLEFIELD, playerA, "Forest", 2);
        // 3/3 Gamma Horror Villain
        addCard(Zone.BATTLEFIELD, playerA, "Gamma Grotesque");
        addCard(Zone.BATTLEFIELD, playerB, "Hill Giant");
        addCard(Zone.BATTLEFIELD, playerB, "Jayemdae Tome");

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Hulk's Thunderclap");
        setChoice(playerA, "Yes"); // behold a Gamma creature
        setChoice(playerA, "Gamma Grotesque");
        addTarget(playerA, "Gamma Grotesque");
        addTarget(playerA, "Hill Giant");
        addTarget(playerA, "Jayemdae Tome");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertGraveyardCount(playerB, "Hill Giant", 1);
        assertGraveyardCount(playerB, "Jayemdae Tome", 1);
        assertPermanentCount(playerA, "Gamma Grotesque", 1);
        assertGraveyardCount(playerA, "Hulk's Thunderclap", 1);
    }

    @Test
    public void test_BeholdPaid_DestroysEnchantment() {
        addCard(Zone.HAND, playerA, "Hulk's Thunderclap");
        addCard(Zone.BATTLEFIELD, playerA, "Forest", 2);
        addCard(Zone.BATTLEFIELD, playerA, "Gamma Grotesque");
        addCard(Zone.BATTLEFIELD, playerB, "Hill Giant");
        addCard(Zone.BATTLEFIELD, playerB, "Ghostly Prison");

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Hulk's Thunderclap");
        setChoice(playerA, "Yes");
        setChoice(playerA, "Gamma Grotesque");
        addTarget(playerA, "Gamma Grotesque");
        addTarget(playerA, "Hill Giant");
        addTarget(playerA, "Ghostly Prison");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertGraveyardCount(playerB, "Hill Giant", 1);
        assertGraveyardCount(playerB, "Ghostly Prison", 1);
    }

    @Test
    public void test_BeholdNotPaid_ArtifactSurvives() {
        addCard(Zone.HAND, playerA, "Hulk's Thunderclap");
        addCard(Zone.BATTLEFIELD, playerA, "Forest", 2);
        addCard(Zone.BATTLEFIELD, playerA, "Gamma Grotesque");
        addCard(Zone.BATTLEFIELD, playerB, "Hill Giant");
        addCard(Zone.BATTLEFIELD, playerB, "Jayemdae Tome");

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Hulk's Thunderclap");
        setChoice(playerA, "No"); // do not behold
        addTarget(playerA, "Gamma Grotesque");
        addTarget(playerA, "Hill Giant");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertGraveyardCount(playerB, "Hill Giant", 1);
        assertPermanentCount(playerB, "Jayemdae Tome", 1);
    }

    @Test
    public void test_BeholdPaid_RevealFromHand() {
        addCard(Zone.HAND, playerA, "Hulk's Thunderclap");
        addCard(Zone.HAND, playerA, "Gamma Grotesque");
        addCard(Zone.BATTLEFIELD, playerA, "Forest", 2);
        addCard(Zone.BATTLEFIELD, playerA, "Grizzly Bears");
        addCard(Zone.BATTLEFIELD, playerB, "Grizzly Bears");
        addCard(Zone.BATTLEFIELD, playerB, "Jayemdae Tome");

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Hulk's Thunderclap");
        setChoice(playerA, "Yes");
        setChoice(playerA, "Gamma Grotesque");
        addTarget(playerA, "Grizzly Bears");
        addTarget(playerA, "Grizzly Bears");
        addTarget(playerA, "Jayemdae Tome");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertHandCount(playerA, "Gamma Grotesque", 1);
        assertGraveyardCount(playerB, "Grizzly Bears", 1);
        assertGraveyardCount(playerB, "Jayemdae Tome", 1);
        assertPermanentCount(playerA, "Grizzly Bears", 1);
    }

    @Test
    public void test_NoGammaAvailable_CastWithoutAdditionalCost() {
        addCard(Zone.HAND, playerA, "Hulk's Thunderclap");
        addCard(Zone.BATTLEFIELD, playerA, "Forest", 2);
        addCard(Zone.BATTLEFIELD, playerA, "Grizzly Bears");
        addCard(Zone.BATTLEFIELD, playerB, "Hill Giant");
        addCard(Zone.BATTLEFIELD, playerB, "Jayemdae Tome");

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Hulk's Thunderclap");
        addTarget(playerA, "Grizzly Bears");
        addTarget(playerA, "Hill Giant");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertDamageReceived(playerB, "Hill Giant", 2);
        assertPermanentCount(playerB, "Hill Giant", 1);
        assertPermanentCount(playerB, "Jayemdae Tome", 1);
    }

    @Test
    public void test_Damage_UsesPowerOnResolution() {
        addCard(Zone.HAND, playerA, "Hulk's Thunderclap");
        // Target creature gets +3/+3 until end of turn.
        addCard(Zone.HAND, playerA, "Giant Growth");
        addCard(Zone.BATTLEFIELD, playerA, "Forest", 3);
        addCard(Zone.BATTLEFIELD, playerA, "Gamma Grotesque");
        // 6/6
        addCard(Zone.BATTLEFIELD, playerB, "Colossal Dreadmaw");

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Hulk's Thunderclap");
        setChoice(playerA, "No");
        addTarget(playerA, "Gamma Grotesque");
        addTarget(playerA, "Colossal Dreadmaw");
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Giant Growth", "Gamma Grotesque");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertGraveyardCount(playerB, "Colossal Dreadmaw", 1);
    }

    @Test
    public void test_Damage_DealtByTheCreature() {
        addCard(Zone.HAND, playerA, "Hulk's Thunderclap");
        addCard(Zone.BATTLEFIELD, playerA, "Forest", 2);
        // 2/3 with flying, deathtouch and lifelink
        addCard(Zone.BATTLEFIELD, playerA, "Vampire Nighthawk");
        addCard(Zone.BATTLEFIELD, playerB, "Colossal Dreadmaw");

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Hulk's Thunderclap");
        addTarget(playerA, "Vampire Nighthawk");
        addTarget(playerA, "Colossal Dreadmaw");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertGraveyardCount(playerB, "Colossal Dreadmaw", 1);
        assertLife(playerA, 22);
    }

    @Test
    public void test_IllegalTarget_DamagedCreatureGone() {
        addCard(Zone.HAND, playerA, "Hulk's Thunderclap");
        addCard(Zone.BATTLEFIELD, playerA, "Forest", 2);
        addCard(Zone.BATTLEFIELD, playerA, "Gamma Grotesque");
        addCard(Zone.BATTLEFIELD, playerB, "Grizzly Bears");
        addCard(Zone.BATTLEFIELD, playerB, "Jayemdae Tome");
        addCard(Zone.HAND, playerB, "Lightning Bolt");
        addCard(Zone.BATTLEFIELD, playerB, "Mountain");

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Hulk's Thunderclap");
        setChoice(playerA, "Yes");
        setChoice(playerA, "Gamma Grotesque");
        addTarget(playerA, "Gamma Grotesque");
        addTarget(playerA, "Grizzly Bears");
        addTarget(playerA, "Jayemdae Tome");
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerB, "Lightning Bolt", "Grizzly Bears");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertGraveyardCount(playerB, "Grizzly Bears", 1);
        assertGraveyardCount(playerB, "Jayemdae Tome", 1);
        assertDamageReceived(playerA, "Gamma Grotesque", 0);
    }

    @Test
    public void test_IllegalTarget_ArtifactGone() {
        addCard(Zone.HAND, playerA, "Hulk's Thunderclap");
        addCard(Zone.BATTLEFIELD, playerA, "Forest", 2);
        addCard(Zone.BATTLEFIELD, playerA, "Gamma Grotesque");
        addCard(Zone.BATTLEFIELD, playerB, "Hill Giant");
        // {1}, Sacrifice this artifact: Draw a card.
        addCard(Zone.BATTLEFIELD, playerB, "Spellbook");
        addCard(Zone.BATTLEFIELD, playerB, "Mountain");
        addCard(Zone.HAND, playerB, "Shatter");

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Hulk's Thunderclap");
        setChoice(playerA, "Yes");
        setChoice(playerA, "Gamma Grotesque");
        addTarget(playerA, "Gamma Grotesque");
        addTarget(playerA, "Hill Giant");
        addTarget(playerA, "Spellbook");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertGraveyardCount(playerB, "Hill Giant", 1);
    }

    @Test
    public void test_Damage_CannotChooseTheSameCreatureTwice() {
        addCard(Zone.HAND, playerA, "Hulk's Thunderclap");
        addCard(Zone.BATTLEFIELD, playerA, "Forest", 2);
        addCard(Zone.BATTLEFIELD, playerA, "Gamma Grotesque");
        addCard(Zone.BATTLEFIELD, playerB, "Hill Giant");

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Hulk's Thunderclap");
        setChoice(playerA, "No");
        addTarget(playerA, "Gamma Grotesque");
        addTarget(playerA, "Gamma Grotesque");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);

        try {
            execute();
            Assert.fail("must throw exception on execute");
        } catch (Throwable e) {
            if (!e.getMessage().contains("setup good targets")) {
                Assert.fail("must throw error about bad targets, but got:\n" + e.getMessage());
            }
        }
    }

    @Test
    public void test_BeholdPaid_ArtifactCreatureIsNotAValidTarget() {
        addCard(Zone.HAND, playerA, "Hulk's Thunderclap");
        addCard(Zone.BATTLEFIELD, playerA, "Forest", 2);
        addCard(Zone.BATTLEFIELD, playerA, "Gamma Grotesque");
        addCard(Zone.BATTLEFIELD, playerB, "Hill Giant");
        // 0/2 artifact creature, so it is neither a noncreature artifact nor a noncreature enchantment
        addCard(Zone.BATTLEFIELD, playerB, "Ornithopter");
        // a legal third target has to exist, otherwise the behold itself could not be paid
        addCard(Zone.BATTLEFIELD, playerB, "Jayemdae Tome");

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Hulk's Thunderclap");
        setChoice(playerA, "Yes");
        setChoice(playerA, "Gamma Grotesque");
        addTarget(playerA, "Gamma Grotesque");
        addTarget(playerA, "Hill Giant");
        addTarget(playerA, "Ornithopter");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);

        try {
            execute();
            Assert.fail("must throw exception on execute");
        } catch (Throwable e) {
            if (!e.getMessage().contains("setup good targets")) {
                Assert.fail("must throw error about bad targets, but got:\n" + e.getMessage());
            }
        }
    }

    @Test
    public void test_BeholdDeclined_NothingToDestroyOnBattlefield() {
        addCard(Zone.HAND, playerA, "Hulk's Thunderclap");
        addCard(Zone.BATTLEFIELD, playerA, "Forest", 2);
        addCard(Zone.BATTLEFIELD, playerA, "Gamma Grotesque");
        addCard(Zone.BATTLEFIELD, playerB, "Hill Giant");

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Hulk's Thunderclap");
        setChoice(playerA, "No");
        addTarget(playerA, "Gamma Grotesque");
        addTarget(playerA, "Hill Giant");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertGraveyardCount(playerB, "Hill Giant", 1);
        assertGraveyardCount(playerA, "Hulk's Thunderclap", 1);
    }

    @Test
    public void test_Copy_KeepsTheAdditionalCostAsPaid() {
        addCard(Zone.HAND, playerA, "Hulk's Thunderclap");
        // Copy target instant or sorcery spell. You may choose new targets for the copy.
        addCard(Zone.HAND, playerA, "Reverberate");
        addCard(Zone.BATTLEFIELD, playerA, "Forest", 2);
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 3);
        addCard(Zone.BATTLEFIELD, playerA, "Gamma Grotesque");
        // 6/6, so it only dies to both instances of the damage
        addCard(Zone.BATTLEFIELD, playerB, "Colossal Dreadmaw");
        addCard(Zone.BATTLEFIELD, playerB, "Jayemdae Tome");
        addCard(Zone.BATTLEFIELD, playerB, "Spellbook");

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Hulk's Thunderclap");
        setChoice(playerA, "Yes");
        setChoice(playerA, "Gamma Grotesque");
        addTarget(playerA, "Gamma Grotesque");
        addTarget(playerA, "Colossal Dreadmaw");
        addTarget(playerA, "Jayemdae Tome");
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Reverberate", "Hulk's Thunderclap", "Hulk's Thunderclap");
        setChoice(playerA, "No"); // the copy keeps the creature that deals the damage
        setChoice(playerA, "No"); // and the creature that receives it
        setChoice(playerA, "Yes"); // but points its destruction at the other artifact
        addTarget(playerA, "Spellbook");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        // the copy was not cast, but it keeps the choices made for the original, the behold among them
        assertGraveyardCount(playerB, "Spellbook", 1);
        assertGraveyardCount(playerB, "Jayemdae Tome", 1);
        assertGraveyardCount(playerB, "Colossal Dreadmaw", 1);
    }
}
