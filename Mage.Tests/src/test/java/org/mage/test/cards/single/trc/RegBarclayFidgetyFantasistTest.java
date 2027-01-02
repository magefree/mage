package org.mage.test.cards.single.trc;

import mage.abilities.keyword.HasteAbility;
import mage.constants.PhaseStep;
import mage.constants.SubType;
import mage.constants.Zone;
import mage.game.permanent.Permanent;
import mage.game.permanent.PermanentToken;
import org.junit.Assert;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestPlayerBase;

/**
 * Reg Barclay, Fidgety Fantasist {2}{U}{R}
 * <p>
 * Seek out — Whenever you draw your second card each turn, create a token that's a copy of another target creature you control, except it isn't legendary, it's an Illusion artifact in addition to its other types, and it has haste. Exile that token at the beginning of the next end step.
 */
public class RegBarclayFidgetyFantasistTest extends CardTestPlayerBase {

    @Test
    public void test_CopyAndExile() {
        addCard(Zone.BATTLEFIELD, playerA, "Reg Barclay, Fidgety Fantasist");
        addCard(Zone.BATTLEFIELD, playerA, "Grizzly Bears"); // 2/2
        addCard(Zone.BATTLEFIELD, playerA, "Island", 3);
        addCard(Zone.HAND, playerA, "Divination"); // {2}{U} Draw two cards

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Divination");
        checkPermanentCount("permanents", 1, PhaseStep.POSTCOMBAT_MAIN,
                playerA, "Grizzly Bears", 2);

        addTarget(playerA, "Grizzly Bears");

        setStrictChooseMode(true);
        setStopAt(2, PhaseStep.UPKEEP);
        execute();

        assertPermanentCount(playerA, "Grizzly Bears", 1);
    }

    @Test
    public void test_CopyLegendary() {
        addCard(Zone.BATTLEFIELD, playerA, "Reg Barclay, Fidgety Fantasist");
        addCard(Zone.BATTLEFIELD, playerA, "Isamaru, Hound of Konda"); // 2/2
        addCard(Zone.BATTLEFIELD, playerA, "Island", 3);
        addCard(Zone.HAND, playerA, "Divination"); // {2}{U} Draw two cards

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Divination");
        addTarget(playerA, "Isamaru, Hound of Konda");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertPermanentCount(playerA, "Isamaru, Hound of Konda", 2);

        for (Permanent p : currentGame.getBattlefield().getAllActivePermanents(playerA.getId())) if (p instanceof PermanentToken) {
            Assert.assertFalse(p.isLegendary(currentGame));
            Assert.assertTrue(p.isArtifact(currentGame));
            Assert.assertTrue(p.hasSubtype(SubType.ILLUSION, currentGame));
            Assert.assertTrue(p.hasSubtype(SubType.DOG, currentGame));
            Assert.assertTrue(p.getAbilities().containsClass(HasteAbility.class));
            }
    }
}
