package org.mage.test.cards.rules;

import mage.constants.PhaseStep;
import mage.constants.Zone;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestPlayerBase;

/**
 * 702.146a
 * Disturb is an ability found on the front face of some double-faced cards (see rule 712,
 * “Double-Faced Cards”). “Disturb [cost]” means “You may cast this card transformed from your
 * graveyard by paying [cost] rather than its mana cost.” See rule 712.8c.
 * <p>
 * 702.146b
 * A resolving double-faced spell that was cast using its disturb ability enters the battlefield
 * with its back face up.
 * <p>
 * 712.6a
 * While a double-faced card is outside the game or in a zone other than the battlefield or stack,
 * it has only the characteristics of its front face.
 * <p>
 * 712.6b
 * Normally, a nonmodal double-faced spell has its front face up while on the stack and has only
 * the characteristics of its front face. However, if an effect allows a player to cast a nonmodal
 * double-faced card “transformed” or “converted,” the resulting spell will have its back face up
 * and have only the characteristics of its back face. Its mana value is calculated using the mana
 * cost of its front face. See rule 202.3b.
 * <p>
 * 712.6c
 * While a double-faced permanent has its front face up, it has only the characteristics of its
 * front face.
 * <p>
 * 712.6d
 * While a nonmodal double-faced permanent has its back face up, it has only the characteristics
 * of its back face. However, its mana value is calculated using the mana cost of its front face.
 * If a permanent is copying the back face of a nonmodal double-faced permanent (even if the
 * object representing that copy is itself a double-faced permanent), the mana value of that
 * permanent is 0. See rule 202.3b.
 *
 * @author JayDi85
 */
public class DoubleFacedBackFaceGraveyardReplacementTest extends CardTestPlayerBase {

    @Test
    public void test_SurveilFromLibrary_LunarchVeteran() {
        removeAllCardsFromLibrary(playerA);
        skipInitShuffling();

        addCard(Zone.LIBRARY, playerA, "Grizzly Bears"); // bear 2/2, drawn after surveil
        // Back face (Luminous Phantom): If Luminous Phantom would be put into a graveyard from anywhere, exile it instead.
        addCard(Zone.LIBRARY, playerA, "Lunarch Veteran"); // top of library
        //
        // Surveil 1. Draw a card.
        addCard(Zone.HAND, playerA, "Consider"); // {U}
        addCard(Zone.BATTLEFIELD, playerA, "Island", 1);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Consider");
        addTarget(playerA, "Lunarch Veteran"); // put Lunarch Veteran into graveyard via surveil

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        assertGraveyardCount(playerA, "Lunarch Veteran", 1);
        assertExileCount(playerA, "Lunarch Veteran", 0);
        assertHandCount(playerA, "Grizzly Bears", 1);
    }

    @Test
    public void test_MillFromLibrary_LunarchVeteran() {
        removeAllCardsFromLibrary(playerA);
        skipInitShuffling();

        addCard(Zone.LIBRARY, playerA, "Grizzly Bears"); // bear 2/2, second card milled
        // Back face (Luminous Phantom): If Luminous Phantom would be put into a graveyard from anywhere, exile it instead.
        addCard(Zone.LIBRARY, playerA, "Lunarch Veteran"); // top of library
        //
        // {2}, {T}: Target player mills two cards.
        addCard(Zone.BATTLEFIELD, playerA, "Millstone");
        addCard(Zone.BATTLEFIELD, playerA, "Island", 2);

        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{2}, {T}: Target player mills", playerA);

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        assertGraveyardCount(playerA, "Lunarch Veteran", 1);
        assertExileCount(playerA, "Lunarch Veteran", 0);
        assertGraveyardCount(playerA, "Grizzly Bears", 1);
    }

    @Test
    public void test_DiscardFromHand_MalevolentHermit() {
        // Back face (Benevolent Geist): If Benevolent Geist would be put into a graveyard from anywhere, exile it instead.
        addCard(Zone.HAND, playerA, "Malevolent Hermit");
        //
        // Target player discards a card.
        addCard(Zone.HAND, playerB, "Raven's Crime"); // {B}
        addCard(Zone.BATTLEFIELD, playerB, "Swamp", 1);

        castSpell(2, PhaseStep.PRECOMBAT_MAIN, playerB, "Raven's Crime", playerA);
        // only card in hand is discarded automatically

        setStrictChooseMode(true);
        setStopAt(2, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        assertHandCount(playerA, "Malevolent Hermit", 0);
        assertGraveyardCount(playerA, "Malevolent Hermit", 1);
        assertExileCount(playerA, "Malevolent Hermit", 0);
    }

    @Test
    public void test_PutFromExileToGraveyard_LunarchVeteran() {
        // Back face (Luminous Phantom): If Luminous Phantom would be put into a graveyard from anywhere, exile it instead.
        addCard(Zone.EXILED, playerA, "Lunarch Veteran");
        //
        // Put target face-up exiled card into its owner's graveyard.
        addCard(Zone.HAND, playerA, "Pull from Eternity"); // {W}
        addCard(Zone.BATTLEFIELD, playerA, "Plains", 1);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Pull from Eternity", "Lunarch Veteran");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        assertGraveyardCount(playerA, "Lunarch Veteran", 1);
        assertExileCount(playerA, "Lunarch Veteran", 0);
    }

    @Test
    public void test_CounterFrontFaceSpell_BaithookAngler() {
        // Back face (Hook-Haunt Drifter): If Hook-Haunt Drifter would be put into a graveyard from anywhere, exile it instead.
        addCard(Zone.HAND, playerA, "Baithook Angler"); // {1}{U}
        addCard(Zone.BATTLEFIELD, playerA, "Island", 2);
        //
        // Counter target spell.
        addCard(Zone.HAND, playerB, "Counterspell"); // {U}{U}
        addCard(Zone.BATTLEFIELD, playerB, "Island", 2);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Baithook Angler");

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerB, "Counterspell", "Baithook Angler", "Baithook Angler");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        assertPermanentCount(playerA, "Baithook Angler", 0);
        assertGraveyardCount(playerA, "Baithook Angler", 1);
        assertExileCount(playerA, "Baithook Angler", 0);
    }

    @Test
    public void test_CounterBackFaceDisturbSpell_BaithookAngler() {
        // Baithook Angler ruling:
        // The back face of each card with disturb has an ability that instructs its controller to exile if it
        // would be put into a graveyard from anywhere. This includes going to the graveyard from the stack, so
        // if the spell is countered after you cast it using the disturb ability, it will be put into exile.
        // (2021-09-24)

        // Disturb {1}{U}
        // Back face (Hook-Haunt Drifter): If Hook-Haunt Drifter would be put into a graveyard from anywhere, exile it instead.
        addCard(Zone.GRAVEYARD, playerA, "Baithook Angler"); // disturb {1}{U}
        addCard(Zone.BATTLEFIELD, playerA, "Island", 2);
        //
        // Counter target spell.
        addCard(Zone.HAND, playerB, "Counterspell"); // {U}{U}
        addCard(Zone.BATTLEFIELD, playerB, "Island", 2);

        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Cast Hook-Haunt Drifter using Disturb");

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerB, "Counterspell", "Hook-Haunt Drifter", "Hook-Haunt Drifter");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        assertPermanentCount(playerA, "Hook-Haunt Drifter", 0);
        assertGraveyardCount(playerA, "Baithook Angler", 0);
        assertExileCount(playerA, "Baithook Angler", 1);
    }

    @Test
    public void test_IllegalTargetBackFaceDisturbAuraSpell_LanternBearer() {
        // Disturb {2}{U}
        // Back face (Lanterns' Lift): Enchant creature. If Lanterns' Lift would be put into a graveyard from anywhere, exile it instead.
        addCard(Zone.GRAVEYARD, playerA, "Lantern Bearer"); // disturb {2}{U}
        addCard(Zone.BATTLEFIELD, playerA, "Island", 3);
        //
        addCard(Zone.BATTLEFIELD, playerA, "Grizzly Bears"); // bear 2/2, Aura target
        //
        // Lightning Bolt deals 3 damage to any target.
        addCard(Zone.HAND, playerB, "Lightning Bolt"); // {R}
        addCard(Zone.BATTLEFIELD, playerB, "Mountain", 1);

        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Cast Lanterns' Lift using Disturb");
        addTarget(playerA, "Grizzly Bears"); // creature to enchant

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerB, "Lightning Bolt", "Grizzly Bears", "Lanterns' Lift");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        assertPermanentCount(playerA, "Grizzly Bears", 0);
        assertPermanentCount(playerA, "Lanterns' Lift", 0);
        assertGraveyardCount(playerA, "Lantern Bearer", 0);
        assertExileCount(playerA, "Lantern Bearer", 1);
    }

    @Test
    public void test_DiesFrontFace_LunarchVeteran() {
        // Back face (Luminous Phantom): If Luminous Phantom would be put into a graveyard from anywhere, exile it instead.
        addCard(Zone.BATTLEFIELD, playerA, "Lunarch Veteran"); // 1/1
        //
        // Lightning Bolt deals 3 damage to any target.
        addCard(Zone.HAND, playerA, "Lightning Bolt"); // {R}
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 1);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Lightning Bolt", "Lunarch Veteran");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        assertPermanentCount(playerA, "Lunarch Veteran", 0);
        assertGraveyardCount(playerA, "Lunarch Veteran", 1);
        assertExileCount(playerA, "Lunarch Veteran", 0);
    }

    @Test
    public void test_DiesBackFaceDisturb_LunarchVeteran() {
        // Disturb {1}{W}
        // Back face (Luminous Phantom): If Luminous Phantom would be put into a graveyard from anywhere, exile it instead.
        addCard(Zone.GRAVEYARD, playerA, "Lunarch Veteran"); // disturb {1}{W}
        addCard(Zone.BATTLEFIELD, playerA, "Plains", 2);
        //
        // Lightning Bolt deals 3 damage to any target.
        addCard(Zone.HAND, playerA, "Lightning Bolt"); // {R}
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 1);

        activateManaAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Add {W}", 2); // pay Luminous Phantom by plains only
        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Cast Luminous Phantom using Disturb");
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Lightning Bolt", "Luminous Phantom");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        assertPermanentCount(playerA, "Luminous Phantom", 0);
        assertGraveyardCount(playerA, "Lunarch Veteran", 0);
        assertExileCount(playerA, "Lunarch Veteran", 1);
    }

    @Test
    public void test_DiesTransformedOnBattlefield_LunarchVeteran() {
        // Back face (Luminous Phantom): If Luminous Phantom would be put into a graveyard from anywhere, exile it instead.
        addCard(Zone.BATTLEFIELD, playerA, "Lunarch Veteran"); // Human Cleric 1/1
        //
        // Transform all Humans.
        addCard(Zone.HAND, playerA, "Moonmist"); // {1}{G}
        addCard(Zone.BATTLEFIELD, playerA, "Forest", 2);
        //
        // Lightning Bolt deals 3 damage to any target.
        addCard(Zone.HAND, playerA, "Lightning Bolt"); // {R}
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 1);

        activateManaAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Add {G}", 2); // pay Moonmist by forests only
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Moonmist");
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);

        checkPermanentCount("transformed", 1, PhaseStep.PRECOMBAT_MAIN, playerA, "Luminous Phantom", 1);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Lightning Bolt", "Luminous Phantom");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        assertPermanentCount(playerA, "Luminous Phantom", 0);
        assertGraveyardCount(playerA, "Lunarch Veteran", 0);
        assertExileCount(playerA, "Lunarch Veteran", 1);
    }

    @Test
    public void test_DiesBackFaceWithoutAbilities_LunarchVeteran() {
        // Disturb {1}{W}
        // Back face (Luminous Phantom): If Luminous Phantom would be put into a graveyard from anywhere, exile it instead.
        addCard(Zone.GRAVEYARD, playerA, "Lunarch Veteran"); // disturb {1}{W}
        addCard(Zone.BATTLEFIELD, playerA, "Plains", 2);
        //
        // All creatures lose all abilities and have base power and toughness 1/1.
        addCard(Zone.BATTLEFIELD, playerA, "Humility");
        //
        // Lightning Bolt deals 3 damage to any target.
        addCard(Zone.HAND, playerA, "Lightning Bolt"); // {R}
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 1);

        activateManaAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Add {W}", 2); // pay Luminous Phantom by plains only
        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Cast Luminous Phantom using Disturb");
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Lightning Bolt", "Luminous Phantom");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        assertPermanentCount(playerA, "Luminous Phantom", 0);
        assertGraveyardCount(playerA, "Lunarch Veteran", 1);
        assertExileCount(playerA, "Lunarch Veteran", 0);
    }

    @Test
    public void test_DiesTransformedWithoutAbilities_LunarchVeteran() {
        // Back face (Luminous Phantom): If Luminous Phantom would be put into a graveyard from anywhere, exile it instead.
        addCard(Zone.BATTLEFIELD, playerA, "Lunarch Veteran"); // Human Cleric 1/1
        //
        // Transform all Humans.
        addCard(Zone.HAND, playerA, "Moonmist"); // {1}{G}
        addCard(Zone.BATTLEFIELD, playerA, "Forest", 2);
        //
        // All creatures lose all abilities and have base power and toughness 1/1.
        addCard(Zone.HAND, playerA, "Humility"); // {2}{W}{W}
        addCard(Zone.BATTLEFIELD, playerA, "Plains", 4);
        //
        // Lightning Bolt deals 3 damage to any target.
        addCard(Zone.HAND, playerA, "Lightning Bolt"); // {R}
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 1);

        activateManaAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Add {G}", 2); // pay Moonmist by forests only
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Moonmist");
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);

        activateManaAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Add {W}", 4); // pay Humility by plains only
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Humility");
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Lightning Bolt", "Luminous Phantom");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        assertPermanentCount(playerA, "Luminous Phantom", 0);
        assertGraveyardCount(playerA, "Lunarch Veteran", 1);
        assertExileCount(playerA, "Lunarch Veteran", 0);
    }

    @Test
    public void test_DiesBackFaceTransformedBackToFrontFace_LunarchVeteran() {
        // Disturb {1}{W}
        // Back face (Luminous Phantom): If Luminous Phantom would be put into a graveyard from anywhere, exile it instead.
        addCard(Zone.GRAVEYARD, playerA, "Lunarch Veteran"); // disturb {1}{W}
        addCard(Zone.BATTLEFIELD, playerA, "Plains", 2);
        //
        // Creatures you control are every creature type.
        addCard(Zone.BATTLEFIELD, playerA, "Maskwood Nexus");
        //
        // Transform all Humans.
        addCard(Zone.HAND, playerA, "Moonmist"); // {1}{G}
        addCard(Zone.BATTLEFIELD, playerA, "Forest", 2);
        //
        // Lightning Bolt deals 3 damage to any target.
        addCard(Zone.HAND, playerA, "Lightning Bolt"); // {R}
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 1);

        activateManaAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Add {W}", 2); // pay Luminous Phantom by plains only
        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Cast Luminous Phantom using Disturb");
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);

        activateManaAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Add {G}", 2); // pay Moonmist by forests only
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Moonmist");
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);

        checkPermanentCount("transformed back to front face", 1, PhaseStep.PRECOMBAT_MAIN, playerA, "Lunarch Veteran", 1);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Lightning Bolt", "Lunarch Veteran");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        assertPermanentCount(playerA, "Lunarch Veteran", 0);
        assertGraveyardCount(playerA, "Lunarch Veteran", 1);
        assertExileCount(playerA, "Lunarch Veteran", 0);
    }

    @Test
    public void test_DiesBackFaceSpellCopyToken_BaithookAngler() {
        // Baithook Angler ruling:
        // If you copy a permanent spell cast this way (perhaps with a card like Double Major), the copy
        // becomes a token that's a copy of the card's back face, even though it isn't itself a double-faced
        // card.
        // (2021-09-24)

        // Disturb {1}{U}
        // Back face (Hook-Haunt Drifter): If Hook-Haunt Drifter would be put into a graveyard from anywhere, exile it instead.
        addCard(Zone.GRAVEYARD, playerA, "Baithook Angler"); // disturb {1}{U}
        addCard(Zone.BATTLEFIELD, playerA, "Island", 2);
        //
        // Copy target creature spell you control, except it isn't legendary if the spell is legendary.
        addCard(Zone.HAND, playerA, "Double Major"); // {G}{U}
        addCard(Zone.BATTLEFIELD, playerA, "Island", 1);
        addCard(Zone.BATTLEFIELD, playerA, "Forest", 1);
        //
        // Whenever Blood Artist or another creature dies, target opponent loses 1 life and you gain 1 life.
        addCard(Zone.BATTLEFIELD, playerB, "Blood Artist"); // 0/1
        //
        // Destroy all creatures. They can't be regenerated.
        addCard(Zone.HAND, playerB, "Wrath of God"); // {2}{W}{W}
        addCard(Zone.BATTLEFIELD, playerB, "Plains", 4);

        activateManaAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Add {U}", 2); // pay Hook-Haunt Drifter by islands only
        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Cast Hook-Haunt Drifter using Disturb");

        activateManaAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Add {U}", 1); // pay Double Major
        activateManaAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Add {G}", 1);
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Double Major", "Hook-Haunt Drifter", "Hook-Haunt Drifter");
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);

        checkPermanentCount("original and token copy", 1, PhaseStep.PRECOMBAT_MAIN, playerA, "Hook-Haunt Drifter", 2);

        castSpell(2, PhaseStep.PRECOMBAT_MAIN, playerB, "Wrath of God");
        addTarget(playerB, playerA); // Blood Artist triggers only for itself (both Hook-Haunt Drifters are exiled instead)

        setStrictChooseMode(true);
        setStopAt(2, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        assertPermanentCount(playerA, "Hook-Haunt Drifter", 0);
        assertGraveyardCount(playerA, "Baithook Angler", 0);
        assertExileCount(playerA, "Baithook Angler", 1);
        // Only Blood Artist itself died; neither the original nor the token copy of Hook-Haunt Drifter went to a graveyard
        assertLife(playerA, 20 - 1);
        assertLife(playerB, 20 + 1);
    }

    @Test
    public void test_ReturnBackFaceToHandAndDiscard_LunarchVeteran() {
        // Disturb {1}{W}
        // Back face (Luminous Phantom): If Luminous Phantom would be put into a graveyard from anywhere, exile it instead.
        addCard(Zone.GRAVEYARD, playerA, "Lunarch Veteran"); // disturb {1}{W}
        addCard(Zone.BATTLEFIELD, playerA, "Plains", 2);
        //
        // Return target permanent to its owner's hand. Then that player discards a card.
        addCard(Zone.HAND, playerB, "Recoil"); // {1}{U}{B}
        addCard(Zone.BATTLEFIELD, playerB, "Island", 2);
        addCard(Zone.BATTLEFIELD, playerB, "Swamp", 1);

        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Cast Luminous Phantom using Disturb");
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerB, "Recoil", "Luminous Phantom");
        // only card in hand is discarded automatically

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        assertPermanentCount(playerA, "Luminous Phantom", 0);
        assertHandCount(playerA, "Lunarch Veteran", 0);
        assertGraveyardCount(playerA, "Lunarch Veteran", 1);
        assertExileCount(playerA, "Lunarch Veteran", 0);
    }

    @Test
    public void test_DiesCopyOfBackFace_Clone() {
        // Disturb {1}{U}
        // Back face (Hook-Haunt Drifter): If Hook-Haunt Drifter would be put into a graveyard from anywhere, exile it instead.
        addCard(Zone.GRAVEYARD, playerA, "Baithook Angler"); // disturb {1}{U}
        addCard(Zone.BATTLEFIELD, playerA, "Island", 2);
        //
        // You may have Clone enter as a copy of any creature on the battlefield.
        addCard(Zone.HAND, playerA, "Clone"); // {3}{U}
        addCard(Zone.BATTLEFIELD, playerA, "Island", 4);
        //
        // Destroy all creatures. They can't be regenerated.
        addCard(Zone.HAND, playerB, "Wrath of God"); // {2}{W}{W}
        addCard(Zone.BATTLEFIELD, playerB, "Plains", 4);

        activateManaAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Add {U}", 2); // pay Hook-Haunt Drifter
        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Cast Hook-Haunt Drifter using Disturb");
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);

        activateManaAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Add {U}", 4); // pay Clone
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Clone");
        setChoice(playerA, true); // enter as a copy
        setChoice(playerA, "Hook-Haunt Drifter"); // creature to copy
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);

        checkPermanentCount("original and copy", 1, PhaseStep.PRECOMBAT_MAIN, playerA, "Hook-Haunt Drifter", 2);

        castSpell(2, PhaseStep.PRECOMBAT_MAIN, playerB, "Wrath of God");

        setStrictChooseMode(true);
        setStopAt(2, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        assertPermanentCount(playerA, "Hook-Haunt Drifter", 0);
        assertGraveyardCount(playerA, "Baithook Angler", 0);
        assertExileCount(playerA, "Baithook Angler", 1);
        assertGraveyardCount(playerA, "Clone", 0);
        assertExileCount(playerA, "Clone", 1);
    }

    @Test
    public void test_SurveilSingleFaced_BlightsteelColossus() {
        removeAllCardsFromLibrary(playerA);
        skipInitShuffling();

        // If Blightsteel Colossus would be put into a graveyard from anywhere, reveal Blightsteel Colossus and shuffle it into its owner's library instead.
        addCard(Zone.LIBRARY, playerA, "Blightsteel Colossus"); // top of library
        //
        // Surveil 1. Draw a card.
        addCard(Zone.HAND, playerA, "Consider"); // {U}
        addCard(Zone.BATTLEFIELD, playerA, "Island", 1);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Consider");
        addTarget(playerA, "Blightsteel Colossus"); // put Blightsteel Colossus into graveyard via surveil

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        // Shuffled into empty library instead of graveyard, then drawn by Consider
        assertHandCount(playerA, "Blightsteel Colossus", 1);
        assertGraveyardCount(playerA, "Blightsteel Colossus", 0);
        assertExileCount(playerA, "Blightsteel Colossus", 0);
    }

    @Test
    public void test_ResolveSingleFacedSpell_NexusOfFate() {
        // Nexus of Fate ruling:
        // Nexus of Fate’s last ability applies if it would be put into a graveyard in any way, including while
        // it’s resolving.
        // (2018-07-13)

        removeAllCardsFromLibrary(playerA);

        // If Nexus of Fate would be put into a graveyard from anywhere, reveal Nexus of Fate and shuffle it into its owner's library instead.
        addCard(Zone.HAND, playerA, "Nexus of Fate"); // {5}{U}{U}
        addCard(Zone.BATTLEFIELD, playerA, "Island", 7);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Nexus of Fate");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        assertLibraryCount(playerA, "Nexus of Fate", 1);
        assertGraveyardCount(playerA, "Nexus of Fate", 0);
        assertExileCount(playerA, "Nexus of Fate", 0);
    }
}
