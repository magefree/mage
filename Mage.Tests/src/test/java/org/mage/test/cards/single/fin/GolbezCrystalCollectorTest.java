package org.mage.test.cards.single.fin;

import mage.constants.PhaseStep;
import mage.constants.Zone;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestPlayerBase;

/**
 * @author JayDi85
 */
public class GolbezCrystalCollectorTest extends CardTestPlayerBase {

    @Test
    public void test_ArtifactEnters_Surveil() {
        skipInitShuffling();

        // Whenever an artifact you control enters, surveil 1.
        addCard(Zone.BATTLEFIELD, playerA, "Golbez, Crystal Collector");
        addCard(Zone.HAND, playerA, "Darksteel Relic"); // {0} artifact
        //
        addCard(Zone.LIBRARY, playerA, "Grizzly Bears"); // top card of library

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Darksteel Relic");
        addTarget(playerA, "Grizzly Bears"); // surveil 1: put Grizzly Bears into graveyard

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertPermanentCount(playerA, "Darksteel Relic", 1);
        assertGraveyardCount(playerA, "Grizzly Bears", 1);
    }

    @Test
    public void test_NonArtifactEnters_DoesNotSurveil() {
        skipInitShuffling();

        // Whenever an artifact you control enters, surveil 1.
        addCard(Zone.BATTLEFIELD, playerA, "Golbez, Crystal Collector");
        addCard(Zone.HAND, playerA, "Grizzly Bears"); // {1}{G} nonartifact creature
        addCard(Zone.BATTLEFIELD, playerA, "Forest", 2);
        //
        addCard(Zone.LIBRARY, playerA, "Hill Giant"); // top card of library

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Grizzly Bears");
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN, 1);
        checkStackSize("no surveil trigger for nonartifact", 1, PhaseStep.PRECOMBAT_MAIN, playerA, 0);

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertPermanentCount(playerA, "Grizzly Bears", 1);
        assertGraveyardCount(playerA, "Hill Giant", 0);
    }

    @Test
    public void test_OpponentArtifactEnters_DoesNotSurveil() {
        skipInitShuffling();

        // Whenever an artifact you control enters, surveil 1.
        addCard(Zone.BATTLEFIELD, playerA, "Golbez, Crystal Collector");
        addCard(Zone.LIBRARY, playerA, "Grizzly Bears"); // top card of library
        //
        addCard(Zone.HAND, playerB, "Darksteel Relic"); // {0} artifact

        castSpell(2, PhaseStep.PRECOMBAT_MAIN, playerB, "Darksteel Relic");
        waitStackResolved(2, PhaseStep.PRECOMBAT_MAIN, 1);
        checkStackSize("no surveil trigger for opponent's artifact", 2, PhaseStep.PRECOMBAT_MAIN, playerA, 0);

        setStrictChooseMode(true);
        setStopAt(2, PhaseStep.BEGIN_COMBAT);
        execute();

        assertPermanentCount(playerB, "Darksteel Relic", 1);
        assertGraveyardCount(playerA, "Grizzly Bears", 0);
    }

    @Test
    public void test_EndStep_ThreeArtifacts_DoesNotTrigger() {
        // At the beginning of your end step, if you control four or more artifacts, return target creature card
        // from your graveyard to your hand. Then if you control eight or more artifacts, each opponent loses life
        // equal to that card's power.
        addCard(Zone.BATTLEFIELD, playerA, "Golbez, Crystal Collector");
        addCard(Zone.BATTLEFIELD, playerA, "Darksteel Relic", 3);
        //
        addCard(Zone.GRAVEYARD, playerA, "Hill Giant"); // 3/3

        checkStackSize("no end step trigger with 3 artifacts", 1, PhaseStep.END_TURN, playerA, 0);

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.CLEANUP);
        execute();

        assertGraveyardCount(playerA, "Hill Giant", 1);
        assertHandCount(playerA, "Hill Giant", 0);
        assertLife(playerB, 20);
    }

    @Test
    public void test_EndStep_OpponentsEndStep_DoesNotTrigger() {
        // At the beginning of your end step, if you control four or more artifacts, return target creature card
        // from your graveyard to your hand. Then if you control eight or more artifacts, each opponent loses life
        // equal to that card's power.
        addCard(Zone.BATTLEFIELD, playerA, "Golbez, Crystal Collector");
        addCard(Zone.BATTLEFIELD, playerA, "Darksteel Relic", 4);
        addCard(Zone.BATTLEFIELD, playerA, "Hill Giant"); // 3/3, put into graveyard on turn 2
        //
        // Lightning Bolt deals 3 damage to any target.
        addCard(Zone.HAND, playerB, "Lightning Bolt"); // {R}
        addCard(Zone.BATTLEFIELD, playerB, "Mountain", 1);

        castSpell(2, PhaseStep.PRECOMBAT_MAIN, playerB, "Lightning Bolt", "Hill Giant");
        checkStackSize("no trigger on opponent's end step", 2, PhaseStep.END_TURN, playerA, 0);

        setStrictChooseMode(true);
        setStopAt(2, PhaseStep.CLEANUP);
        execute();

        assertGraveyardCount(playerA, "Hill Giant", 1);
        assertHandCount(playerA, "Hill Giant", 0);
        assertLife(playerB, 20);
    }

    @Test
    public void test_EndStep_FourArtifacts_ReturnsCreatureWithoutLifeLoss() {
        // At the beginning of your end step, if you control four or more artifacts, return target creature card
        // from your graveyard to your hand. Then if you control eight or more artifacts, each opponent loses life
        // equal to that card's power.
        addCard(Zone.BATTLEFIELD, playerA, "Golbez, Crystal Collector");
        addCard(Zone.BATTLEFIELD, playerA, "Darksteel Relic", 4);
        //
        addCard(Zone.GRAVEYARD, playerA, "Hill Giant"); // 3/3

        addTarget(playerA, "Hill Giant"); // return Hill Giant from graveyard to hand

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.CLEANUP);
        execute();

        assertHandCount(playerA, "Hill Giant", 1);
        assertGraveyardCount(playerA, "Hill Giant", 0);
        assertLife(playerB, 20);
    }

    @Test
    public void test_EndStep_SevenArtifacts_ReturnsCreatureWithoutLifeLoss() {
        // At the beginning of your end step, if you control four or more artifacts, return target creature card
        // from your graveyard to your hand. Then if you control eight or more artifacts, each opponent loses life
        // equal to that card's power.
        addCard(Zone.BATTLEFIELD, playerA, "Golbez, Crystal Collector");
        addCard(Zone.BATTLEFIELD, playerA, "Darksteel Relic", 7);
        //
        addCard(Zone.GRAVEYARD, playerA, "Hill Giant"); // 3/3

        addTarget(playerA, "Hill Giant"); // return Hill Giant from graveyard to hand

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.CLEANUP);
        execute();

        assertHandCount(playerA, "Hill Giant", 1);
        assertGraveyardCount(playerA, "Hill Giant", 0);
        assertLife(playerB, 20);
    }

    @Test
    public void test_EndStep_EightArtifacts_ReturnsCreatureAndOpponentLosesLife() {
        // At the beginning of your end step, if you control four or more artifacts, return target creature card
        // from your graveyard to your hand. Then if you control eight or more artifacts, each opponent loses life
        // equal to that card's power.
        addCard(Zone.BATTLEFIELD, playerA, "Golbez, Crystal Collector");
        addCard(Zone.BATTLEFIELD, playerA, "Darksteel Relic", 8);
        //
        addCard(Zone.GRAVEYARD, playerA, "Hill Giant"); // 3/3

        addTarget(playerA, "Hill Giant"); // return Hill Giant from graveyard to hand

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.CLEANUP);
        execute();

        assertHandCount(playerA, "Hill Giant", 1);
        assertGraveyardCount(playerA, "Hill Giant", 0);
        assertLife(playerB, 20 - 3);
        assertLife(playerA, 20);
    }

    @Test
    public void test_EndStep_ArtifactDestroyedInResponse_BelowFour_DoesNotResolve() {
        // Golbez, Crystal Collector:
        // Golbez, Crystal Collector's last ability checks at the moment it would trigger to see if you
        // control four or more artifacts. If you don't, the ability won't trigger at all. If it does
        // trigger, the ability will check again as it tries to resolve. If you don't control four or
        // more artifacts at that time, the ability won't resolve and none of its effects will happen.
        // (2025-06-06)

        // At the beginning of your end step, if you control four or more artifacts, return target creature card
        // from your graveyard to your hand. Then if you control eight or more artifacts, each opponent loses life
        // equal to that card's power.
        addCard(Zone.BATTLEFIELD, playerA, "Golbez, Crystal Collector");
        addCard(Zone.BATTLEFIELD, playerA, "Darksteel Relic", 3);
        addCard(Zone.BATTLEFIELD, playerA, "Memnite"); // 1/1 artifact creature (4th artifact)
        addCard(Zone.GRAVEYARD, playerA, "Hill Giant"); // 3/3
        //
        // Destroy target artifact.
        addCard(Zone.HAND, playerB, "Shatter"); // {1}{R}
        addCard(Zone.BATTLEFIELD, playerB, "Mountain", 2);

        addTarget(playerA, "Hill Giant"); // Golbez end step trigger
        castSpell(1, PhaseStep.END_TURN, playerB, "Shatter", "Memnite");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.CLEANUP);
        execute();

        assertGraveyardCount(playerA, "Memnite", 1);
        assertGraveyardCount(playerA, "Hill Giant", 1);
        assertHandCount(playerA, "Hill Giant", 0);
        assertLife(playerB, 20);
    }

    @Test
    public void test_EndStep_ArtifactDestroyedInResponse_BelowEight_ReturnsCreatureWithoutLifeLoss() {
        // At the beginning of your end step, if you control four or more artifacts, return target creature card
        // from your graveyard to your hand. Then if you control eight or more artifacts, each opponent loses life
        // equal to that card's power.
        addCard(Zone.BATTLEFIELD, playerA, "Golbez, Crystal Collector");
        addCard(Zone.BATTLEFIELD, playerA, "Darksteel Relic", 7);
        addCard(Zone.BATTLEFIELD, playerA, "Memnite"); // 1/1 artifact creature (8th artifact)
        addCard(Zone.GRAVEYARD, playerA, "Hill Giant"); // 3/3
        //
        // Destroy target artifact.
        addCard(Zone.HAND, playerB, "Shatter"); // {1}{R}
        addCard(Zone.BATTLEFIELD, playerB, "Mountain", 2);

        addTarget(playerA, "Hill Giant"); // Golbez end step trigger
        castSpell(1, PhaseStep.END_TURN, playerB, "Shatter", "Memnite");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.CLEANUP);
        execute();

        assertGraveyardCount(playerA, "Memnite", 1);
        assertHandCount(playerA, "Hill Giant", 1);
        assertGraveyardCount(playerA, "Hill Giant", 0);
        assertLife(playerB, 20);
    }

    @Test
    public void test_EndStep_TargetExiledInResponse_WithEightArtifacts_NoLifeLoss() {
        // Golbez, Crystal Collector:
        // If the target creature card is an illegal target as Golbez, Crystal Collector's last ability
        // tries to resolve, it won't resolve and none of its effects will happen. Opponents won't lose
        // life even if you control eight or more artifacts.
        // (2025-06-06)

        // At the beginning of your end step, if you control four or more artifacts, return target creature card
        // from your graveyard to your hand. Then if you control eight or more artifacts, each opponent loses life
        // equal to that card's power.
        addCard(Zone.BATTLEFIELD, playerA, "Golbez, Crystal Collector");
        addCard(Zone.BATTLEFIELD, playerA, "Darksteel Relic", 8);
        addCard(Zone.GRAVEYARD, playerA, "Hill Giant"); // 3/3
        //
        // Exile target card from a graveyard. Draw a card.
        addCard(Zone.HAND, playerB, "Cremate"); // {B}
        addCard(Zone.BATTLEFIELD, playerB, "Swamp", 1);

        addTarget(playerA, "Hill Giant"); // Golbez end step trigger
        castSpell(1, PhaseStep.END_TURN, playerB, "Cremate", "Hill Giant");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.CLEANUP);
        execute();

        assertExileCount(playerA, "Hill Giant", 1);
        assertHandCount(playerA, "Hill Giant", 0);
        assertLife(playerB, 20);
    }

    @Test
    public void test_EndStep_CopyWithStrionicResonator() {
        // At the beginning of your end step, if you control four or more artifacts, return target creature card
        // from your graveyard to your hand. Then if you control eight or more artifacts, each opponent loses life
        // equal to that card's power.
        addCard(Zone.BATTLEFIELD, playerA, "Golbez, Crystal Collector");
        addCard(Zone.BATTLEFIELD, playerA, "Darksteel Relic", 7);
        // {2}, {T}: Copy target triggered ability you control. You may choose new targets for the copy.
        addCard(Zone.BATTLEFIELD, playerA, "Strionic Resonator"); // 8th artifact
        addCard(Zone.BATTLEFIELD, playerA, "Island", 2); // {2} for Strionic Resonator
        //
        addCard(Zone.GRAVEYARD, playerA, "Grizzly Bears"); // 2/2
        addCard(Zone.GRAVEYARD, playerA, "Hill Giant"); // 3/3

        addTarget(playerA, "Grizzly Bears"); // original Golbez end step trigger
        checkPlayableAbility(
                "Strionic Resonator playable on Golbez end step trigger",
                1, PhaseStep.END_TURN, playerA, "{2}, {T}: Copy target triggered ability", true
        );
        activateAbility(
                1, PhaseStep.END_TURN, playerA,
                "{2}, {T}: Copy target triggered ability",
                "stack ability (At the beginning of your end step"
        );
        setChoice(playerA, true); // choose new targets for copy
        addTarget(playerA, "Hill Giant"); // redirect copy to Hill Giant

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.CLEANUP);
        execute();

        assertTapped("Strionic Resonator", true);
        assertTappedCount("Island", true, 2);
        assertHandCount(playerA, "Grizzly Bears", 1);
        assertHandCount(playerA, "Hill Giant", 1);
        assertGraveyardCount(playerA, 0);
        assertLife(playerB, 20 - 3 - 2);
        assertLife(playerA, 20);
    }
}
