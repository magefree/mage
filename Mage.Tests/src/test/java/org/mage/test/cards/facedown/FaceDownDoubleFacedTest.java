package org.mage.test.cards.facedown;

import mage.constants.EmptyNames;
import mage.constants.PhaseStep;
import mage.constants.SubType;
import mage.constants.Zone;
import mage.game.permanent.Permanent;
import org.junit.Assert;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestPlayerBase;

/**
 * 708.2b
 * A face-down permanent can’t be turned face down. If a spell or ability attempts to turn a face-down permanent face
 * down, nothing happens and that effect doesn’t change any of its characteristics or their copiable values.
 * <p>
 * 712.13.
 * Double-faced permanents can’t be turned face down. If a spell or ability tries to turn a double-faced permanent
 * face down, nothing happens and the resulting effect doesn’t change any of its characteristics or copiable values.
 * <p>
 * 713.7.
 * Meld cards on the battlefield can’t be turned face down. If a spell or ability tries to turn a meld card on the
 * battlefield face down, nothing happens and the resulting effect doesn’t change any of that permanent’s
 * characteristics or copiable values. If an effect allows a player to cast a meld card as a face-down creature spell,
 * or if a meld card enters the battlefield face down, it will have the characteristics given to it by the rule or
 * effect that caused it to be face down. That card remains hidden, using a face-down substitute card (see rule 714)
 * and/or opaque sleeves.
 * <p>
 * 731.2j
 * A face-up merged permanent that contains a double-faced component can’t be turned face down. If a spell or ability
 * tries to turn a face-up merged permanent that contains a double-faced component face down, nothing happens and that
 * effect doesn’t change any of its characteristics or their copiable values.
 *
 * @author DarioBarrabinoDev, JayDi85
 */
public class FaceDownDoubleFacedTest extends CardTestPlayerBase {

    // As Ixidron enters, turn all other nontoken creatures face down. (They're 2/2 creatures.)
    // Ixidron's power and toughness are each equal to the number of face-down creatures on the battlefield.
    private static final String ixidron = "Ixidron";
    private static final String bear = "Grizzly Bears";

    private void castIxidron(int turn) {
        addCard(Zone.HAND, playerA, ixidron);
        addCard(Zone.BATTLEFIELD, playerA, "Island", 5);
        // control: a regular creature must be turned face down (and keeps Ixidron alive as a 1/1)
        addCard(Zone.BATTLEFIELD, playerB, bear);
        castSpell(turn, PhaseStep.PRECOMBAT_MAIN, playerA, ixidron);
    }

    private void assertOnlyBearFaceDown(String faceUpName) {
        assertPermanentCount(playerB, bear, 0);
        assertPermanentCount(playerB, EmptyNames.FACE_DOWN_CREATURE.getTestCommand(), 1);
        assertPermanentCount(playerA, EmptyNames.FACE_DOWN_CREATURE.getTestCommand(), 0);
        assertPermanentCount(playerA, faceUpName, 1);
        assertPowerToughness(playerA, ixidron, 1, 1);
    }

    @Test
    public void test_TransformingDoubleFaced_StaysFaceUp() {
        // Werewolf Horror 2/1, {4}{G}: Transform
        addCard(Zone.BATTLEFIELD, playerA, "Kessig Prowler");
        castIxidron(1);

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertOnlyBearFaceDown("Kessig Prowler");
        assertPowerToughness(playerA, "Kessig Prowler", 2, 1);
    }

    @Test
    public void test_ModalDoubleFaced_StaysFaceUp() {
        // Elephant 3/3 // land
        addCard(Zone.BATTLEFIELD, playerA, "Kazandu Mammoth");
        castIxidron(1);

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertOnlyBearFaceDown("Kazandu Mammoth");
        assertPowerToughness(playerA, "Kazandu Mammoth", 3, 3);
    }

    @Test
    public void test_Melded_StaysFaceUp() {
        // at the beginning of your end step, meld into Brisela, Voice of Nightmares (9/10)
        addCard(Zone.BATTLEFIELD, playerA, "Bruna, the Fading Light");
        addCard(Zone.BATTLEFIELD, playerA, "Gisela, the Broken Blade");
        setChoice(playerA, "Bruna, the Fading Light"); // meld on turn 1 end step
        castIxidron(3);

        setStrictChooseMode(true);
        setStopAt(3, PhaseStep.END_TURN);
        execute();

        assertOnlyBearFaceDown("Brisela, Voice of Nightmares");
        assertPowerToughness(playerA, "Brisela, Voice of Nightmares", 9, 10);
    }

    @Test
    public void test_MutatedOverDoubleFaced_StaysFaceUp() {
        // Mutate {3}{U}, 3/4 flying
        addCard(Zone.HAND, playerA, "Dreamtail Heron");
        addCard(Zone.BATTLEFIELD, playerA, "Island", 4);
        addCard(Zone.BATTLEFIELD, playerA, "Kazandu Mammoth");

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Dreamtail Heron using Mutate", "Kazandu Mammoth");
        setChoice(playerA, false); // put it over

        castIxidron(3);

        setStrictChooseMode(true);
        setStopAt(3, PhaseStep.END_TURN);
        execute();

        assertOnlyBearFaceDown("Dreamtail Heron");
        assertPowerToughness(playerA, "Dreamtail Heron", 3, 4);
    }

    @Test
    public void test_UnmeldedMeldCard_Ixidron_StaysFaceUp() {
        // (Melds with Hanweir Battlements.)
        addCard(Zone.BATTLEFIELD, playerA, "Hanweir Garrison"); // 2/3 Human Soldier
        // As Ixidron enters, turn all other nontoken creatures face down.
        addCard(Zone.HAND, playerA, "Ixidron"); // {3}{U}{U}
        addCard(Zone.BATTLEFIELD, playerA, "Island", 5);
        //
        addCard(Zone.BATTLEFIELD, playerB, "Grizzly Bears"); // 2/2

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Ixidron");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertPermanentCount(playerB, "Grizzly Bears", 0);
        assertPermanentCount(playerB, EmptyNames.FACE_DOWN_CREATURE.getTestCommand(), 1);
        assertPermanentCount(playerA, EmptyNames.FACE_DOWN_CREATURE.getTestCommand(), 0);
        assertPermanentCount(playerA, "Hanweir Garrison", 1);
        assertPowerToughness(playerA, "Hanweir Garrison", 2, 3);
        assertPowerToughness(playerA, "Ixidron", 1, 1);
    }

    @Test
    public void test_MutatedOverUnmeldedMeldCard_Ixidron_StaysFaceUp() {
        // Mutate {3}{U}
        addCard(Zone.HAND, playerA, "Dreamtail Heron"); // 3/4 Elemental Bird
        // (Melds with Midnight Scavengers.)
        addCard(Zone.BATTLEFIELD, playerA, "Graf Rats"); // 2/1 Rat
        // As Ixidron enters, turn all other nontoken creatures face down.
        addCard(Zone.HAND, playerA, "Ixidron"); // {3}{U}{U}
        addCard(Zone.BATTLEFIELD, playerA, "Island", 5);
        //
        addCard(Zone.BATTLEFIELD, playerB, "Grizzly Bears"); // 2/2

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Dreamtail Heron using Mutate", "Graf Rats");
        setChoice(playerA, false); // put over
        castSpell(3, PhaseStep.PRECOMBAT_MAIN, playerA, "Ixidron");

        setStrictChooseMode(true);
        setStopAt(3, PhaseStep.END_TURN);
        execute();

        assertPermanentCount(playerB, "Grizzly Bears", 0);
        assertPermanentCount(playerB, EmptyNames.FACE_DOWN_CREATURE.getTestCommand(), 1);
        assertPermanentCount(playerA, EmptyNames.FACE_DOWN_CREATURE.getTestCommand(), 0);
        assertPermanentCount(playerA, "Dreamtail Heron", 1);
        assertPowerToughness(playerA, "Dreamtail Heron", 3, 4);
        assertPowerToughness(playerA, "Ixidron", 1, 1);
    }

    @Test
    public void test_DoubleFacedCopyingSingleFaced_Ixidron_StaysFaceUp() {
        // You may have this creature enter as a copy of a creature you control, except it's a Shapeshifter Rogue
        // in addition to its other types. (Modal double-faced card)
        addCard(Zone.HAND, playerA, "Glasspool Mimic"); // {2}{U}
        addCard(Zone.BATTLEFIELD, playerA, "Hill Giant"); // 3/3 Giant
        // As Ixidron enters, turn all other nontoken creatures face down.
        addCard(Zone.HAND, playerA, "Ixidron"); // {3}{U}{U}
        addCard(Zone.BATTLEFIELD, playerA, "Island", 8);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Glasspool Mimic");
        setChoice(playerA, true);
        setChoice(playerA, "Hill Giant");
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Ixidron");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        // Original Hill Giant turns face down; Glasspool Mimic (MDFC copying Hill Giant) stays face up
        assertPermanentCount(playerA, EmptyNames.FACE_DOWN_CREATURE.getTestCommand(), 1);
        assertPermanentCount(playerA, "Hill Giant", 1);
        assertPowerToughness(playerA, "Hill Giant", 3, 3);
        assertPowerToughness(playerA, "Ixidron", 1, 1);
    }

    @Test
    public void test_SingleFacedCopyingDoubleFaced_Ixidron_TurnsFaceDown() {
        // You may have this creature enter as a copy of any creature on the battlefield.
        addCard(Zone.HAND, playerA, "Clone"); // {3}{U}
        // Modal double-faced creature (3/3 Elephant // land)
        addCard(Zone.BATTLEFIELD, playerA, "Kazandu Mammoth");
        // As Ixidron enters, turn all other nontoken creatures face down.
        addCard(Zone.HAND, playerA, "Ixidron"); // {3}{U}{U}
        addCard(Zone.BATTLEFIELD, playerA, "Island", 9);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Clone");
        setChoice(playerA, true);
        setChoice(playerA, "Kazandu Mammoth");
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Ixidron");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        // Single-faced Clone copying Kazandu Mammoth turns face down; real Kazandu Mammoth stays face up
        assertPermanentCount(playerA, EmptyNames.FACE_DOWN_CREATURE.getTestCommand(), 1);
        assertPermanentCount(playerA, "Kazandu Mammoth", 1);
        assertPowerToughness(playerA, "Kazandu Mammoth", 3, 3);
        assertPowerToughness(playerA, "Ixidron", 1, 1);
    }

    @Test
    public void test_IllithidHarvester_ModalDoubleFaced_NoSubtypeChange() {
        // Illithid Harvester // Plant Tadpoles ruling:
        // Illithid Harvester's triggered ability can't turn double-faced cards face down.
        // (2022-06-10)

        // When this creature enters, turn any number of target tapped nontoken creatures face down.
        // They're 2/2 Horror creatures.
        addCard(Zone.HAND, playerA, "Illithid Harvester"); // {4}{U}
        addCard(Zone.BATTLEFIELD, playerA, "Island", 5);
        //
        // Modal double-faced creature (2/4 Human Warlock // Sorcery)
        addCard(Zone.BATTLEFIELD, playerB, "Extus, Oriq Overlord", 1, true);
        addCard(Zone.BATTLEFIELD, playerB, "Grizzly Bears", 1, true); // 2/2 Bear

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Illithid Harvester");
        addTarget(playerA, "Extus, Oriq Overlord^Grizzly Bears");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        // Grizzly Bears becomes a face-down 2/2 Horror; Extus stays face up and does NOT become a Horror
        assertPermanentCount(playerB, "Grizzly Bears", 0);
        assertPermanentCount(playerB, EmptyNames.FACE_DOWN_CREATURE.getTestCommand(), 1);
        assertSubtype(EmptyNames.FACE_DOWN_CREATURE.getTestCommand(), SubType.HORROR);
        assertPermanentCount(playerB, "Extus, Oriq Overlord", 1);
        assertPowerToughness(playerB, "Extus, Oriq Overlord", 2, 4);
        assertSubtype("Extus, Oriq Overlord", SubType.HUMAN);
        assertSubtype("Extus, Oriq Overlord", SubType.WARLOCK);
        assertNotSubtype("Extus, Oriq Overlord", SubType.HORROR);
    }

    @Test
    public void test_IllithidHarvester_Melded_NoSubtypeChange() {
        // At the beginning of your end step, meld Bruna and Gisela into Brisela, Voice of Nightmares (9/10 Eldrazi Angel)
        addCard(Zone.BATTLEFIELD, playerA, "Bruna, the Fading Light");
        addCard(Zone.BATTLEFIELD, playerA, "Gisela, the Broken Blade");
        // You may tap or untap target artifact, creature, or land.
        addCard(Zone.HAND, playerA, "Twiddle"); // {U}
        // When this creature enters, turn any number of target tapped nontoken creatures face down.
        // They're 2/2 Horror creatures.
        addCard(Zone.HAND, playerA, "Illithid Harvester"); // {4}{U}
        addCard(Zone.BATTLEFIELD, playerA, "Island", 6);
        //
        addCard(Zone.BATTLEFIELD, playerB, "Grizzly Bears");

        setChoice(playerA, "Bruna, the Fading Light"); // meld on turn 1 end step
        attack(2, playerB, "Grizzly Bears", playerA); // taps Grizzly Bears for turn 3
        castSpell(3, PhaseStep.PRECOMBAT_MAIN, playerA, "Twiddle", "Brisela, Voice of Nightmares");
        setChoice(playerA, true); // tap Brisela
        waitStackResolved(3, PhaseStep.PRECOMBAT_MAIN);

        castSpell(3, PhaseStep.PRECOMBAT_MAIN, playerA, "Illithid Harvester");
        addTarget(playerA, "Brisela, Voice of Nightmares^Grizzly Bears");

        setStrictChooseMode(true);
        setStopAt(3, PhaseStep.END_TURN);
        execute();

        assertPermanentCount(playerB, EmptyNames.FACE_DOWN_CREATURE.getTestCommand(), 1);
        assertSubtype(EmptyNames.FACE_DOWN_CREATURE.getTestCommand(), SubType.HORROR);
        assertPermanentCount(playerA, "Brisela, Voice of Nightmares", 1);
        assertPowerToughness(playerA, "Brisela, Voice of Nightmares", 9, 10);
        assertSubtype("Brisela, Voice of Nightmares", SubType.ELDRAZI);
        assertSubtype("Brisela, Voice of Nightmares", SubType.ANGEL);
        assertNotSubtype("Brisela, Voice of Nightmares", SubType.HORROR);
    }

    @Test
    public void test_IllithidHarvester_UnmeldedMeldCard_StaysFaceUpNoSubtypeChange() {
        // When this creature enters, turn any number of target tapped nontoken creatures face down.
        // They're 2/2 Horror creatures.
        addCard(Zone.HAND, playerA, "Illithid Harvester"); // {4}{U}
        addCard(Zone.BATTLEFIELD, playerA, "Island", 5);
        //
        // (Melds with Hanweir Battlements.)
        addCard(Zone.BATTLEFIELD, playerB, "Hanweir Garrison", 1, true); // 2/3 Human Soldier
        addCard(Zone.BATTLEFIELD, playerB, "Grizzly Bears", 1, true);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Illithid Harvester");
        addTarget(playerA, "Hanweir Garrison^Grizzly Bears");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertPermanentCount(playerB, EmptyNames.FACE_DOWN_CREATURE.getTestCommand(), 1);
        assertSubtype(EmptyNames.FACE_DOWN_CREATURE.getTestCommand(), SubType.HORROR);
        assertPermanentCount(playerB, "Hanweir Garrison", 1);
        assertPowerToughness(playerB, "Hanweir Garrison", 2, 3);
        assertSubtype("Hanweir Garrison", SubType.HUMAN);
        assertSubtype("Hanweir Garrison", SubType.SOLDIER);
        assertNotSubtype("Hanweir Garrison", SubType.HORROR);
    }

    @Test
    public void test_IllithidHarvester_MutatedOverDoubleFaced_NoSubtypeChange() {
        // Mutate {3}{U}
        addCard(Zone.HAND, playerA, "Dreamtail Heron"); // 3/4 Elemental Bird
        // Modal double-faced creature (3/3 Troll Druid // Sorcery)
        addCard(Zone.BATTLEFIELD, playerA, "Augmenter Pugilist");
        // When this creature enters, turn any number of target tapped nontoken creatures face down.
        // They're 2/2 Horror creatures.
        addCard(Zone.HAND, playerA, "Illithid Harvester"); // {4}{U}
        addCard(Zone.BATTLEFIELD, playerA, "Island", 5);
        //
        addCard(Zone.BATTLEFIELD, playerB, "Grizzly Bears");

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Dreamtail Heron using Mutate", "Augmenter Pugilist");
        setChoice(playerA, false); // put over

        attack(2, playerB, "Grizzly Bears", playerA); // taps Grizzly Bears for turn 3
        attack(3, playerA, "Dreamtail Heron", playerB); // taps Dreamtail Heron
        castSpell(3, PhaseStep.POSTCOMBAT_MAIN, playerA, "Illithid Harvester");
        addTarget(playerA, "Dreamtail Heron^Grizzly Bears");

        setStrictChooseMode(true);
        setStopAt(3, PhaseStep.END_TURN);
        execute();

        assertPermanentCount(playerB, EmptyNames.FACE_DOWN_CREATURE.getTestCommand(), 1);
        assertSubtype(EmptyNames.FACE_DOWN_CREATURE.getTestCommand(), SubType.HORROR);
        assertPermanentCount(playerA, "Dreamtail Heron", 1);
        assertPowerToughness(playerA, "Dreamtail Heron", 3, 4);
        assertSubtype("Dreamtail Heron", SubType.ELEMENTAL);
        assertNotSubtype("Dreamtail Heron", SubType.HORROR);
    }

    @Test
    public void test_IllithidHarvester_AlreadyFaceDown_NoSubtypeChange() {
        skipInitShuffling();

        // Manifest the top card of your library.
        addCard(Zone.HAND, playerA, "Soul Summons"); // {1}{W}
        addCard(Zone.BATTLEFIELD, playerA, "Plains", 2);
        // When this creature enters, turn any number of target tapped nontoken creatures face down.
        // They're 2/2 Horror creatures.
        addCard(Zone.HAND, playerA, "Illithid Harvester"); // {4}{U}
        addCard(Zone.BATTLEFIELD, playerA, "Island", 5);
        addCard(Zone.LIBRARY, playerA, "Grizzly Bears");

        activateManaAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Add {W}", 2);
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Soul Summons");

        attack(3, playerA, EmptyNames.FACE_DOWN_CREATURE.getTestCommand(), playerB); // taps manifested creature
        activateManaAbility(3, PhaseStep.POSTCOMBAT_MAIN, playerA, "{T}: Add {U}", 5);
        castSpell(3, PhaseStep.POSTCOMBAT_MAIN, playerA, "Illithid Harvester");
        addTarget(playerA, EmptyNames.FACE_DOWN_CREATURE.getTestCommand());

        setStrictChooseMode(true);
        setStopAt(3, PhaseStep.END_TURN);
        execute();

        // Already face-down manifested creature must NOT gain the Horror subtype
        assertPermanentCount(playerA, EmptyNames.FACE_DOWN_CREATURE.getTestCommand(), 1);
        assertPowerToughness(playerA, EmptyNames.FACE_DOWN_CREATURE.getTestCommand(), 2, 2);
        assertNotSubtype(EmptyNames.FACE_DOWN_CREATURE.getTestCommand(), SubType.HORROR);
    }

    @Test
    public void test_IllithidHarvester_LeavesBattlefieldAndTurnedFaceUp_HorrorBehavior() {
        // Illithid Harvester // Plant Tadpoles ruling:
        // The Commander Legends: Battle for Baldur's Gate set includes no way to turn these cards face up. If an
        // effect from cards outside of this set does turn one face up, the effect causing it to be a 2/2 Horror
        // creature ends.
        // (2022-06-10)

        // When this creature enters, turn any number of target tapped nontoken creatures face down.
        // They're 2/2 Horror creatures.
        addCard(Zone.HAND, playerA, "Illithid Harvester"); // {4}{U}
        addCard(Zone.BATTLEFIELD, playerA, "Island", 5);
        // Destroy target nonblack creature.
        addCard(Zone.HAND, playerA, "Doom Blade"); // {1}{B}
        addCard(Zone.BATTLEFIELD, playerA, "Swamp", 2);
        //
        // Morph {U}
        addCard(Zone.BATTLEFIELD, playerB, "Wall of Deceit", 1, true); // 0/5 Wall
        addCard(Zone.BATTLEFIELD, playerB, "Island", 1);

        activateManaAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Add {U}", 5);
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Illithid Harvester");
        addTarget(playerA, "Wall of Deceit");
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);

        // Destroy Illithid Harvester: face-down creature must remain a 2/2 Horror
        activateManaAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Add {B}", 2);
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Doom Blade", "Illithid Harvester");
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);
        checkSubType("remains Horror after Harvester leaves", 1, PhaseStep.POSTCOMBAT_MAIN, playerB,
                EmptyNames.FACE_DOWN_CREATURE.getTestCommand(), SubType.HORROR, true);
        checkPT("remains 2/2 after Harvester leaves", 1, PhaseStep.POSTCOMBAT_MAIN, playerB,
                EmptyNames.FACE_DOWN_CREATURE.getTestCommand(), 2, 2);

        // Turn Wall of Deceit face up for its morph cost: Horror subtype must end
        activateAbility(2, PhaseStep.PRECOMBAT_MAIN, playerB, "{U}: Turn this face-down permanent face up.");

        setStrictChooseMode(true);
        setStopAt(2, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        assertGraveyardCount(playerA, "Illithid Harvester", 1);
        assertPermanentCount(playerB, "Wall of Deceit", 1);
        assertPowerToughness(playerB, "Wall of Deceit", 0, 5);
        assertSubtype("Wall of Deceit", SubType.WALL);
        assertNotSubtype("Wall of Deceit", SubType.HORROR);
    }

    @Test
    public void test_IllithidHarvester_OneTargetLeavesInResponse_TurnsRemainingTargetFaceDown() {
        // When this creature enters, turn any number of target tapped nontoken creatures face down.
        // They're 2/2 Horror creatures.
        addCard(Zone.HAND, playerA, "Illithid Harvester"); // {4}{U}
        addCard(Zone.BATTLEFIELD, playerA, "Island", 5);
        // Lightning Bolt deals 3 damage to any target.
        addCard(Zone.HAND, playerA, "Lightning Bolt"); // {R}
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 1);
        //
        addCard(Zone.BATTLEFIELD, playerB, "Grizzly Bears", 1, true);
        addCard(Zone.BATTLEFIELD, playerB, "Silvercoat Lion", 1, true);

        activateManaAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Add {U}", 5);
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Illithid Harvester");
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN, 1); // Harvester resolves, ETB trigger goes on stack
        addTarget(playerA, "Grizzly Bears^Silvercoat Lion");
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Lightning Bolt", "Grizzly Bears");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertGraveyardCount(playerB, "Grizzly Bears", 1);
        assertPermanentCount(playerB, "Silvercoat Lion", 0);
        assertPermanentCount(playerB, EmptyNames.FACE_DOWN_CREATURE.getTestCommand(), 1);
        assertSubtype(EmptyNames.FACE_DOWN_CREATURE.getTestCommand(), SubType.HORROR);
    }

    @Test
    public void test_VesuvanShapeshifter_CopiedByDoubleFacedCard_StaysFaceUpWithCopy() {
        // As this creature enters or is turned face up, you may choose another creature on the battlefield. If you do,
        // until this creature is turned face down, it becomes a copy of that creature, except it has "At the beginning
        // of your upkeep, you may turn this creature face down."
        addCard(Zone.HAND, playerA, "Vesuvan Shapeshifter"); // {3}{U}{U}
        // You may have this creature enter as a copy of a creature you control, except it's a Shapeshifter Rogue
        // in addition to its other types. (Modal double-faced card)
        addCard(Zone.HAND, playerA, "Glasspool Mimic"); // {2}{U}
        addCard(Zone.BATTLEFIELD, playerA, "Island", 8);
        //
        addCard(Zone.BATTLEFIELD, playerB, "Hill Giant"); // 3/3 Giant

        // Vesuvan Shapeshifter copies opponent's Hill Giant
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Vesuvan Shapeshifter");
        setChoice(playerA, "Hill Giant");
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);

        // Glasspool Mimic (MDFC) copies playerA's Vesuvan Shapeshifter (which is currently a Hill Giant with the upkeep trigger)
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Glasspool Mimic");
        setChoice(playerA, true);
        setChoice(playerA, "Hill Giant");
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);

        // Turn 3 upkeep: both triggers fire; choose Yes on both (Vesuvan Shapeshifter turns face down,
        // Glasspool Mimic is a double-faced permanent so nothing happens and it keeps its copy characteristics)
        setChoice(playerA, "At the beginning of your upkeep"); // order identical triggers
        setChoice(playerA, true);
        setChoice(playerA, true);

        setStrictChooseMode(true);
        setStopAt(3, PhaseStep.PRECOMBAT_MAIN);
        execute();

        assertPermanentCount(playerA, EmptyNames.FACE_DOWN_CREATURE.getTestCommand(), 1);
        assertPermanentCount(playerA, "Hill Giant", 1);
        assertPowerToughness(playerA, "Hill Giant", 3, 3);
        assertSubtype("Hill Giant", SubType.GIANT);
        assertSubtype("Hill Giant", SubType.SHAPESHIFTER);
    }

    @Test
    public void test_SkittishValesk_CopiedByDoubleFacedCard_StaysFaceUp() {
        // At the beginning of your upkeep, flip a coin. If you lose the flip, turn this creature face down.
        addCard(Zone.BATTLEFIELD, playerA, "Skittish Valesk"); // 5/5 Beast
        // You may have this creature enter as a copy of a creature you control, except it's a Shapeshifter Rogue
        // in addition to its other types. (Modal double-faced card)
        addCard(Zone.HAND, playerA, "Glasspool Mimic"); // {2}{U}
        addCard(Zone.BATTLEFIELD, playerA, "Island", 3);

        // Turn 1 upkeep: Skittish Valesk wins its coin flip and stays face up
        setFlipCoinResult(playerA, true);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Glasspool Mimic");
        setChoice(playerA, true);
        setChoice(playerA, "Skittish Valesk");

        // Turn 3 upkeep: both triggers fire and lose their coin flips
        setChoice(playerA, "At the beginning of your upkeep");
        setFlipCoinResult(playerA, false);
        setFlipCoinResult(playerA, false);

        runCode("verify Glasspool Mimic copy remains face up", 3, PhaseStep.PRECOMBAT_MAIN, playerA, (info, player, game) -> {
            Permanent mimic = game.getBattlefield().getAllActivePermanents(playerA.getId()).stream()
                    .filter(p -> p.getName().equals("Skittish Valesk"))
                    .findFirst()
                    .orElse(null);
            Assert.assertNotNull("Glasspool Mimic copying Skittish Valesk must remain face up", mimic);
            Assert.assertFalse("Double-faced permanent must not be marked face down", mimic.isFaceDown(game));
        });

        setStrictChooseMode(true);
        setStopAt(3, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        assertPermanentCount(playerA, EmptyNames.FACE_DOWN_CREATURE.getTestCommand(), 1);
        assertPermanentCount(playerA, "Skittish Valesk", 1);
        assertPowerToughness(playerA, "Skittish Valesk", 5, 5);
    }

    @Test
    public void test_WallOfDeceit_AbilityGainedByDoubleFacedCard_StaysFaceUp() {
        // Creatures you control with +1/+1 counters on them have all activated abilities of all creature cards exiled
        // with Agatha's Soul Cauldron.
        // {T}: Exile target card from a graveyard. When a creature card is exiled this way, put a +1/+1 counter on
        // target creature you control.
        addCard(Zone.BATTLEFIELD, playerA, "Agatha's Soul Cauldron");
        // {3}: Turn this creature face down.
        addCard(Zone.GRAVEYARD, playerA, "Wall of Deceit");
        // Modal double-faced creature (3/3 Elephant // land)
        addCard(Zone.BATTLEFIELD, playerA, "Kazandu Mammoth");
        addCard(Zone.BATTLEFIELD, playerA, "Wastes", 3);

        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Exile target card", "Wall of Deceit");
        addTarget(playerA, "Kazandu Mammoth");
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);

        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{3}: Turn");
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);

        runCode("verify Kazandu Mammoth is not marked face down", 1, PhaseStep.PRECOMBAT_MAIN, playerA, (info, player, game) -> {
            Permanent mammoth = game.getBattlefield().getAllActivePermanents(playerA.getId()).stream()
                    .filter(p -> p.getName().equals("Kazandu Mammoth"))
                    .findFirst()
                    .orElse(null);
            Assert.assertNotNull("Kazandu Mammoth must remain on battlefield", mammoth);
            Assert.assertFalse("Double-faced permanent must not be marked face down", mammoth.isFaceDown(game));
        });

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        // Kazandu Mammoth is double-faced so activating "{3}: Turn this creature face down" does nothing
        assertPermanentCount(playerA, EmptyNames.FACE_DOWN_CREATURE.getTestCommand(), 0);
        assertPermanentCount(playerA, "Kazandu Mammoth", 1);
        assertPowerToughness(playerA, "Kazandu Mammoth", 3 + 1, 3 + 1);
    }

    @Test
    public void test_WallOfDeceit_AbilityGainedBySingleFacedCard_TurnsFaceDown() {
        // Creatures you control with +1/+1 counters on them have all activated abilities of all creature cards exiled
        // with Agatha's Soul Cauldron.
        // {T}: Exile target card from a graveyard. When a creature card is exiled this way, put a +1/+1 counter on
        // target creature you control.
        addCard(Zone.BATTLEFIELD, playerA, "Agatha's Soul Cauldron");
        // {3}: Turn this creature face down.
        addCard(Zone.GRAVEYARD, playerA, "Wall of Deceit");
        addCard(Zone.BATTLEFIELD, playerA, "Hill Giant"); // 3/3 Giant
        addCard(Zone.BATTLEFIELD, playerA, "Wastes", 3);

        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Exile target card", "Wall of Deceit");
        addTarget(playerA, "Hill Giant");
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);

        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{3}: Turn");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertPermanentCount(playerA, "Hill Giant", 0);
        assertPermanentCount(playerA, EmptyNames.FACE_DOWN_CREATURE.getTestCommand(), 1);
        assertPowerToughness(playerA, EmptyNames.FACE_DOWN_CREATURE.getTestCommand(), 2 + 1, 2 + 1);
    }

    @Test
    public void test_WallOfDeceit_SelfTurnFaceDownAndMorphFaceUp() {
        // {3}: Turn this creature face down.
        // Morph {U}
        addCard(Zone.BATTLEFIELD, playerA, "Wall of Deceit"); // 0/5 Wall
        addCard(Zone.BATTLEFIELD, playerA, "Wastes", 3);
        addCard(Zone.BATTLEFIELD, playerA, "Island", 1);

        activateManaAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Add {C}", 3);
        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{3}: Turn");
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);
        checkPT("face down 2/2", 1, PhaseStep.POSTCOMBAT_MAIN, playerA,
                EmptyNames.FACE_DOWN_CREATURE.getTestCommand(), 2, 2);

        activateAbility(1, PhaseStep.POSTCOMBAT_MAIN, playerA, "{U}: Turn this face-down permanent face up.");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertPermanentCount(playerA, EmptyNames.FACE_DOWN_CREATURE.getTestCommand(), 0);
        assertPermanentCount(playerA, "Wall of Deceit", 1);
        assertPowerToughness(playerA, "Wall of Deceit", 0, 5);
    }

    @Test
    public void test_AlreadyFaceDownCloaked_MischievousQuanar_KeepsCloakAndWard() {
        skipInitShuffling();

        // When Cryptic Coat enters, cloak the top card of your library, then attach Cryptic Coat to it.
        // Equipped creature gets +1/+0 and can't be blocked.
        addCard(Zone.HAND, playerA, "Cryptic Coat"); // {2}{U}
        // Creatures you control with +1/+1 counters on them have all activated abilities of all creature cards exiled
        // with Agatha's Soul Cauldron.
        addCard(Zone.BATTLEFIELD, playerA, "Agatha's Soul Cauldron");
        // {3}{U}{U}: Turn this creature face down.
        addCard(Zone.GRAVEYARD, playerA, "Mischievous Quanar");
        addCard(Zone.BATTLEFIELD, playerA, "Island", 8);
        addCard(Zone.LIBRARY, playerA, "Grizzly Bears");
        //
        // Lightning Bolt deals 3 damage to any target.
        addCard(Zone.HAND, playerB, "Lightning Bolt"); // {R}
        addCard(Zone.BATTLEFIELD, playerB, "Mountain", 1);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Cryptic Coat");
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);

        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Exile target card", "Mischievous Quanar");
        addTarget(playerA, EmptyNames.FACE_DOWN_CREATURE.getTestCommand());
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);

        // Attempt to turn the already face-down Cloaked creature face down via Mischievous Quanar's ability
        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{3}{U}{U}: Turn");
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);

        runCode("verify cloaked status preserved and not overwritten to manifested", 1, PhaseStep.PRECOMBAT_MAIN, playerA, (info, player, game) -> {
            Permanent cloaked = game.getBattlefield().getAllActivePermanents(playerA.getId()).stream()
                    .filter(p -> p.isFaceDown(game))
                    .findFirst()
                    .orElse(null);
            Assert.assertNotNull("Cloaked permanent must exist", cloaked);
            Assert.assertTrue("Permanent must remain cloaked (708.2b)", cloaked.isCloaked());
            Assert.assertFalse("Permanent must not be overwritten to manifested (708.2b)", cloaked.isManifested());
        });

        // PlayerB tries to Lightning Bolt the cloaked creature without {2} for ward
        castSpell(1, PhaseStep.POSTCOMBAT_MAIN, playerB, "Lightning Bolt", EmptyNames.FACE_DOWN_CREATURE.getTestCommand());
        setChoice(playerB, false); // decline Ward {2}, Lightning Bolt is countered

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertGraveyardCount(playerB, "Lightning Bolt", 1);
        assertPermanentCount(playerA, EmptyNames.FACE_DOWN_CREATURE.getTestCommand(), 1);
        assertPowerToughness(playerA, EmptyNames.FACE_DOWN_CREATURE.getTestCommand(), 2 + 1 + 1, 2 + 1);
    }
}
