package org.mage.test.cards.single.ons;

import mage.constants.PhaseStep;
import mage.constants.Zone;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestPlayerBase;

/**
 * @author JayDi85
 */
public class CallousOppressorTest extends CardTestPlayerBase {

    @Test
    public void test_UntapAndRetap_DoesNotRegainControlOfPreviousCreature() {
        // You may choose not to untap this creature during your untap step.
        // As this creature enters, an opponent chooses a creature type.
        // {T}: Gain control of target creature that isn't of the chosen type for as long as this creature remains tapped.
        addCard(Zone.HAND, playerA, "Callous Oppressor"); // {1}{U}{U} 1/2
        addCard(Zone.BATTLEFIELD, playerA, "Island", 3);
        //
        addCard(Zone.BATTLEFIELD, playerB, "Grizzly Bears"); // Bear 2/2
        // Untap target permanent.
        addCard(Zone.HAND, playerA, "Burst of Energy"); // {W}
        addCard(Zone.BATTLEFIELD, playerA, "Plains");
        // {1}, {T}: Tap target artifact, creature, or land.
        addCard(Zone.BATTLEFIELD, playerA, "Icy Manipulator");
        addCard(Zone.BATTLEFIELD, playerA, "Swamp");

        // Turn 1: Callous Oppressor enters, opponent chooses Goblin (not Bear)
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Callous Oppressor");
        addTarget(playerA, playerB); // choose opponent
        setChoice(playerB, "Goblin"); // opponent chooses creature type
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);

        // Turn 3: tap Callous Oppressor to steal Grizzly Bears
        activateAbility(3, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Gain control", "Grizzly Bears");
        waitStackResolved(3, PhaseStep.PRECOMBAT_MAIN);
        checkPermanentCount("playerA controls Grizzly Bears while tapped", 3, PhaseStep.PRECOMBAT_MAIN, playerA, "Grizzly Bears", 1);

        // Untap Callous Oppressor (loses control), then re-tap it with Icy Manipulator: must NOT regain control
        castSpell(3, PhaseStep.POSTCOMBAT_MAIN, playerA, "Burst of Energy", "Callous Oppressor");
        waitStackResolved(3, PhaseStep.POSTCOMBAT_MAIN);
        checkPermanentCount("playerB regains Grizzly Bears when untapped", 3, PhaseStep.POSTCOMBAT_MAIN, playerB, "Grizzly Bears", 1);

        activateAbility(3, PhaseStep.POSTCOMBAT_MAIN, playerA, "{1}, {T}: Tap target", "Callous Oppressor");

        setStrictChooseMode(true);
        setStopAt(3, PhaseStep.END_TURN);
        execute();

        assertTapped("Callous Oppressor", true);
        assertPermanentCount(playerA, "Grizzly Bears", 0);
        assertPermanentCount(playerB, "Grizzly Bears", 1);
    }

    @Test
    public void test_UntappedInResponseToActivation_DoesNotGainControlWhenLaterTapped() {
        // You may choose not to untap this creature during your untap step.
        // As this creature enters, an opponent chooses a creature type.
        // {T}: Gain control of target creature that isn't of the chosen type for as long as this creature remains tapped.
        addCard(Zone.HAND, playerA, "Callous Oppressor"); // {1}{U}{U} 1/2
        addCard(Zone.BATTLEFIELD, playerA, "Island", 3);
        //
        addCard(Zone.BATTLEFIELD, playerB, "Grizzly Bears"); // Bear 2/2
        // Untap target permanent.
        addCard(Zone.HAND, playerB, "Burst of Energy"); // {W}
        addCard(Zone.BATTLEFIELD, playerB, "Plains");
        // {1}, {T}: Tap target artifact, creature, or land.
        addCard(Zone.BATTLEFIELD, playerA, "Icy Manipulator");
        addCard(Zone.BATTLEFIELD, playerA, "Swamp");

        // Turn 1: Callous Oppressor enters, opponent chooses Goblin
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Callous Oppressor");
        addTarget(playerA, playerB); // choose opponent
        setChoice(playerB, "Goblin"); // opponent chooses creature type
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);

        // Turn 3: activate Callous Oppressor, opponent untaps it in response before ability resolves
        activateAbility(3, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Gain control", "Grizzly Bears");
        castSpell(3, PhaseStep.PRECOMBAT_MAIN, playerB, "Burst of Energy", "Callous Oppressor");
        waitStackResolved(3, PhaseStep.PRECOMBAT_MAIN);
        checkPermanentCount("playerB keeps Grizzly Bears when untapped before resolution", 3, PhaseStep.PRECOMBAT_MAIN, playerB, "Grizzly Bears", 1);

        // Re-tapping Callous Oppressor later must NOT activate the failed control effect
        activateAbility(3, PhaseStep.POSTCOMBAT_MAIN, playerA, "{1}, {T}: Tap target", "Callous Oppressor");

        setStrictChooseMode(true);
        setStopAt(3, PhaseStep.END_TURN);
        execute();

        assertTapped("Callous Oppressor", true);
        assertPermanentCount(playerA, "Grizzly Bears", 0);
        assertPermanentCount(playerB, "Grizzly Bears", 1);
    }

    @Test
    public void test_ChosenTypeCreature_CannotBeTargeted() {
        // As this creature enters, an opponent chooses a creature type.
        // {T}: Gain control of target creature that isn't of the chosen type for as long as this creature remains tapped.
        addCard(Zone.HAND, playerA, "Callous Oppressor"); // {1}{U}{U} Octopus 1/2
        addCard(Zone.BATTLEFIELD, playerA, "Island", 3);

        // Turn 1: opponent chooses Octopus (the only creature on the battlefield is Callous Oppressor itself)
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Callous Oppressor");
        addTarget(playerA, playerB); // choose opponent
        setChoice(playerB, "Octopus"); // opponent chooses Octopus
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);

        // Turn 3: no legal non-Octopus creature exists, so {T}: Gain control cannot be activated
        checkPlayableAbility("no non-Octopus creature to target", 3, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Gain control", false);

        setStrictChooseMode(true);
        setStopAt(3, PhaseStep.PRECOMBAT_MAIN);
        execute();

        assertPermanentCount(playerA, "Callous Oppressor", 1);
    }
}
