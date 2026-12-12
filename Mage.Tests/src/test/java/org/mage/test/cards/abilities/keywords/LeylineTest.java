package org.mage.test.cards.abilities.keywords;

import mage.abilities.keyword.LeylineAbility;
import mage.constants.PhaseStep;
import mage.constants.Zone;
import mage.game.permanent.Permanent;
import org.junit.Assert;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestPlayerBase;

/**
 * @author JayDi85
 */
public class LeylineTest extends CardTestPlayerBase {

    @Test
    public void test_OpeningHandTwoPlayersHaveIndependentLeylineAbilities() {
        // If this card is in your opening hand, you may begin the game with it on the battlefield.
        addCard(Zone.HAND, playerA, "Leyline of Anticipation");
        // If this card is in your opening hand, you may begin the game with it on the battlefield.
        addCard(Zone.HAND, playerB, "Leyline of Sanctity");

        setChoice(playerA, true); // begin the game with Leyline of Anticipation on the battlefield
        setChoice(playerB, true); // begin the game with Leyline of Sanctity on the battlefield

        runCode("each Leyline permanent must own its own LeylineAbility with its own sourceId and controllerId",
                1, PhaseStep.PRECOMBAT_MAIN, playerA, (info, player, game) -> {
                    Permanent leylineA = getPermanent("Leyline of Anticipation", playerA);
                    Permanent leylineB = getPermanent("Leyline of Sanctity", playerB);
                    LeylineAbility abilityA = leylineA.getAbilities(game).stream()
                            .filter(LeylineAbility.class::isInstance)
                            .map(LeylineAbility.class::cast)
                            .findFirst().orElse(null);
                    LeylineAbility abilityB = leylineB.getAbilities(game).stream()
                            .filter(LeylineAbility.class::isInstance)
                            .map(LeylineAbility.class::cast)
                            .findFirst().orElse(null);
                    Assert.assertNotNull(abilityA);
                    Assert.assertNotNull(abilityB);
                    Assert.assertNotSame(abilityA, abilityB);
                    Assert.assertEquals(leylineA.getId(), abilityA.getSourceId());
                    Assert.assertEquals(playerA.getId(), abilityA.getControllerId());
                    Assert.assertEquals(leylineB.getId(), abilityB.getSourceId());
                    Assert.assertEquals(playerB.getId(), abilityB.getControllerId());
                });

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertPermanentCount(playerA, "Leyline of Anticipation", 1);
        assertPermanentCount(playerB, "Leyline of Sanctity", 1);
    }

    @Test
    public void test_OpeningHandDeclineKeepsLeylineInHand() {
        // If this card is in your opening hand, you may begin the game with it on the battlefield.
        addCard(Zone.HAND, playerA, "Leyline of Anticipation");

        setChoice(playerA, false); // keep in hand

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertPermanentCount(playerA, "Leyline of Anticipation", 0);
        assertHandCount(playerA, "Leyline of Anticipation", 1);
    }
}
