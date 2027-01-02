package org.mage.test.cards.token;

import mage.constants.SubType;
import mage.game.permanent.token.BirdSoldier44Token;
import mage.game.permanent.token.BirdSoldierToken;
import org.junit.Assert;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestPlayerBase;

public class BirdSoldierTokenTest extends CardTestPlayerBase {

    @Test
    public void testBirdSoldierTokensAreSoldiers() {
        Assert.assertTrue(new BirdSoldierToken().hasSubtype(SubType.SOLDIER, currentGame));
        Assert.assertTrue(new BirdSoldierToken().hasSubtype(SubType.BIRD, currentGame));
        Assert.assertTrue(new BirdSoldier44Token().hasSubtype(SubType.SOLDIER, currentGame));
        Assert.assertTrue(new BirdSoldier44Token().hasSubtype(SubType.BIRD, currentGame));
    }
}
