package org.mage.test.cards.single.woe;

import mage.constants.PhaseStep;
import mage.constants.Zone;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestPlayerBase;

/**
 * @author JayDi85
 */
public class WillScionOfPeaceTest extends CardTestPlayerBase {

    @Test
    public void test_LifeGainedBeforeActivation_ReducesGenericCost() {
        // Will, Scion of Peace
        // The value of X is determined only once, at the time Will, Scion of Peace's activated
        // ability resolves.
        // (2023-09-01)

        // {T}: Spells you cast this turn that are white and/or blue cost {X} less to cast,
        // where X is the amount of life you gained this turn. Activate only as a sorcery.
        addCard(Zone.BATTLEFIELD, playerA, "Will, Scion of Peace");
        // Choose one - Target player gains 3 life; or ...
        addCard(Zone.HAND, playerA, "Healing Salve"); // {W}
        addCard(Zone.BATTLEFIELD, playerA, "Plains");
        //
        addCard(Zone.HAND, playerA, "Serra Angel"); // {3}{W}{W} -> reduced to {W}{W}
        addCard(Zone.BATTLEFIELD, playerA, "Plains", 2);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Healing Salve", playerA);
        setModeChoice(playerA, "1"); // gain 3 life
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);

        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Spells you cast");
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Serra Angel");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        assertLife(playerA, 20 + 3);
        assertPermanentCount(playerA, "Serra Angel", 1);
    }

    @Test
    public void test_LifeGainedAfterActivation_DoesNotIncreaseReduction() {
        // Will, Scion of Peace
        // The value of X is determined only once, at the time Will, Scion of Peace's activated
        // ability resolves.
        // (2023-09-01)

        // {T}: Spells you cast this turn that are white and/or blue cost {X} less to cast,
        // where X is the amount of life you gained this turn. Activate only as a sorcery.
        addCard(Zone.BATTLEFIELD, playerA, "Will, Scion of Peace");
        // Choose one - Target player gains 3 life; or ...
        addCard(Zone.HAND, playerA, "Healing Salve"); // {W}
        addCard(Zone.BATTLEFIELD, playerA, "Plains");
        //
        addCard(Zone.HAND, playerA, "Serra Angel"); // {3}{W}{W}
        addCard(Zone.BATTLEFIELD, playerA, "Plains", 2); // only 2 Plains left after Healing Salve

        // Activate Will BEFORE gaining life (X = 0 locked in)
        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Spells you cast");
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Healing Salve", playerA);
        setModeChoice(playerA, "1"); // gain 3 life AFTER Will resolved
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);

        // Serra Angel still costs {3}{W}{W}, so cannot be cast with 2 Plains
        checkPlayableAbility("Serra Angel not reduced by later lifegain", 1, PhaseStep.PRECOMBAT_MAIN, playerA, "Cast Serra Angel", false);

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        assertLife(playerA, 20 + 3);
        assertHandCount(playerA, "Serra Angel", 1);
    }
}
