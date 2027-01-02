package org.mage.test.cards.abilities.keywords;

import mage.abilities.Ability;
import mage.abilities.effects.common.ConjureRandomArtifactEffect;
import mage.constants.PhaseStep;
import mage.constants.Zone;
import mage.game.permanent.Permanent;
import org.junit.Assert;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestPlayerBase;

public class RoothaArdentArtisanTest extends CardTestPlayerBase {

    private static final String ROOTHA = "Rootha, Ardent Artisan";
    private static final String NEXT_ITERATION = "Next Iteration";

    @Test
    public void sacrificePreparesOncePerTurnAndResetsEachTurn() {
        addCard(Zone.BATTLEFIELD, playerA, ROOTHA);
        addCard(Zone.BATTLEFIELD, playerA, "Sol Ring", 2);

        checkPlayableAbility("can't activate at sorcery timing outside main phase", 1, PhaseStep.UPKEEP,
                playerA, "Sacrifice an artifact", false);
        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Sacrifice an artifact");
        setChoice(playerA, "Sol Ring");
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);
        checkPlayableAbility("can't activate more than once each turn", 1, PhaseStep.POSTCOMBAT_MAIN,
                playerA, "Sacrifice an artifact", false);
        checkPlayableAbility("can't activate at sorcery timing during an opponent's turn", 2, PhaseStep.UPKEEP,
                playerA, "Sacrifice an artifact", false);
        checkPlayableAbility("can activate again next turn", 3, PhaseStep.PRECOMBAT_MAIN,
                playerA, "Sacrifice an artifact", true);

        setStrictChooseMode(true);
        setStopAt(3, PhaseStep.PRECOMBAT_MAIN);
        execute();

        assertGraveyardCount(playerA, "Sol Ring", 1);
        assertExileCount(playerA, NEXT_ITERATION, 1);
        Permanent rootha = getPermanent(ROOTHA, playerA);
        Assert.assertNotNull(rootha);
        Assert.assertTrue(rootha.isPrepared());
    }

    @Test
    public void nextIterationConjuresArtifactWithManaValueXPlusOne() {
        addCard(Zone.BATTLEFIELD, playerA, ROOTHA);
        addCard(Zone.BATTLEFIELD, playerA, "Sol Ring");
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 2);

        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Sacrifice an artifact");
        setChoice(playerA, "Sol Ring");
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);
        setChoice(playerA, "X=1");
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, NEXT_ITERATION);
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);

        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertGraveyardCount(playerA, "Sol Ring", 1);
        assertExileCount(playerA, NEXT_ITERATION, 0);
        Permanent rootha = getPermanent(ROOTHA, playerA);
        Assert.assertNotNull(rootha);
        Assert.assertFalse(rootha.isPrepared());
        Assert.assertEquals(1, currentGame.getBattlefield()
                .getAllActivePermanents(playerA.getId())
                .stream()
                .filter(permanent -> permanent.isArtifact(currentGame) && permanent.getManaValue() == 2)
                .count());
    }

    @Test
    public void randomArtifactEffectConjuresRequestedAmount() {
        addCard(Zone.BATTLEFIELD, playerA, ROOTHA);
        setStopAt(1, PhaseStep.PRECOMBAT_MAIN);
        execute();

        Permanent rootha = getPermanent(ROOTHA, playerA);
        Assert.assertNotNull(rootha);
        Ability source = rootha.getAbilities().get(0);
        Assert.assertTrue(new ConjureRandomArtifactEffect(2, 2).apply(currentGame, source));

        long conjuredArtifacts = currentGame.getBattlefield()
                .getAllActivePermanents(playerA.getId())
                .stream()
                .filter(permanent -> permanent.isArtifact(currentGame) && permanent.getManaValue() == 2)
                .count();
        Assert.assertEquals(2, conjuredArtifacts);
    }
}
