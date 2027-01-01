package mage;

import mage.cards.Card;
import mage.cards.CardImpl;
import mage.cards.CardSetInfo;
import mage.constants.CardType;
import mage.constants.Rarity;
import mage.constants.Zone;
import mage.filter.StaticFilters;
import mage.game.FakeGame;
import mage.game.Game;
import mage.game.permanent.Permanent;
import mage.game.permanent.PermanentCard;
import mage.target.TargetOptimization;
import mage.target.TargetPermanent;
import mage.target.common.TargetPermanentAmount;
import org.junit.Assert;
import org.junit.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Verifies deterministic insertion-order preservation in Target possibleTargets and TargetOptimization.
 *
 * @author JayDi85
 */
public class TargetPossibleTargetsOrderTest {

    @Test
    public void test_TargetPermanent_PossibleTargetsPreservesBattlefieldOrder() {
        Game game = new FakeGame();
        UUID controllerId = UUID.randomUUID();

        // UUID(0, 1) hashes to bucket 1, UUID(0, 0) hashes to bucket 0 -> HashSet reverses insertion order.
        UUID firstId = new UUID(0L, 1L);
        UUID secondId = new UUID(0L, 0L);
        addPermanentToBattlefield(game, controllerId, "First Artifact", firstId);
        addPermanentToBattlefield(game, controllerId, "Second Artifact", secondId);

        TargetPermanent target = new TargetPermanent(StaticFilters.FILTER_PERMANENT);
        target.withNotTarget(true);

        List<UUID> targets = new ArrayList<>(target.possibleTargets(controllerId, null, game));
        Assert.assertEquals(Arrays.asList(firstId, secondId), targets);

        Set<UUID> allowed = new LinkedHashSet<>(Arrays.asList(firstId, secondId));
        List<UUID> filtered = new ArrayList<>(target.possibleTargets(controllerId, null, game, allowed));
        Assert.assertEquals(Arrays.asList(firstId, secondId), filtered);
    }

    @Test
    public void test_TargetPermanentAmount_PossibleTargetsPreservesBattlefieldOrder() {
        Game game = new FakeGame();
        UUID controllerId = UUID.randomUUID();

        UUID firstId = new UUID(0L, 1L);
        UUID secondId = new UUID(0L, 0L);
        addPermanentToBattlefield(game, controllerId, "First Artifact", firstId);
        addPermanentToBattlefield(game, controllerId, "Second Artifact", secondId);

        TargetPermanentAmount target = new TargetPermanentAmount(2, 2, StaticFilters.FILTER_PERMANENT);
        target.withNotTarget(true);

        List<UUID> targets = new ArrayList<>(target.possibleTargets(controllerId, null, game));
        Assert.assertEquals(Arrays.asList(firstId, secondId), targets);
    }

    @Test
    public void test_TargetOptimization_PreservesGroupAndTargetOrder() {
        Game game = new FakeGame();
        UUID controllerId = UUID.randomUUID();

        UUID firstId = new UUID(0L, 1L);
        UUID firstDupId = new UUID(0L, 2L);
        UUID secondId = new UUID(0L, 0L);
        addPermanentToBattlefield(game, controllerId, "Delta", firstId);
        addPermanentToBattlefield(game, controllerId, "Delta", firstDupId);
        addPermanentToBattlefield(game, controllerId, "Alpha", secondId);

        // 2 distinct groups (Delta x2, Alpha x1), limit = 2 -> picks 1 per group; insertion order puts Delta before Alpha.
        Set<UUID> possibleTargets = new LinkedHashSet<>(Arrays.asList(firstId, firstDupId, secondId));
        TargetOptimization.optimizePossibleTargets(null, game, possibleTargets, 2);

        List<UUID> optimized = new ArrayList<>(possibleTargets);
        Assert.assertEquals(2, optimized.size());
        Assert.assertTrue("first element must come from Delta group (first inserted group)",
                optimized.get(0).equals(firstId) || optimized.get(0).equals(firstDupId));
        Assert.assertEquals("second element must come from Alpha group", secondId, optimized.get(1));
    }

    private static void addPermanentToBattlefield(Game game, UUID controllerId, String name, UUID fixedId) {
        Card card = new CardImpl(controllerId, new CardSetInfo(name, "10E", "1", Rarity.COMMON), new CardType[]{CardType.ARTIFACT}, "") {
            {
                this.objectId = fixedId;
            }

            @Override
            public Card copy() {
                return this;
            }
        };
        Permanent permanent = new PermanentCard(card, controllerId, game);
        permanent.setZone(Zone.BATTLEFIELD, game);
        game.getState().addCard(card);
        game.getBattlefield().addPermanent(permanent);
    }
}
