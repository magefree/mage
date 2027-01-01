package mage.client.game;

import org.junit.Assert;
import org.junit.Test;

import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Verifies deterministic ordering of watched/opponent hand keys in GamePanel.
 *
 * @author JayDi85
 */
public class GamePanelHandOrderTest {

    @Test
    public void test_OrderHandKeys_FollowsPlayerTurnOrderRegardlessOfInputSetOrder() {
        List<String> playerOrder = Arrays.asList("Zara", "Alice", "Mike");
        Set<String> unorderedKeys = new HashSet<>(Arrays.asList("Mike", "Zara", "Alice"));

        Assert.assertEquals(
                Arrays.asList("Zara", "Alice", "Mike"),
                GamePanel.orderHandKeys(unorderedKeys, playerOrder)
        );
    }

    @Test
    public void test_OrderHandKeys_AppendsUnmatchedKeysSortedAfterPlayers() {
        List<String> playerOrder = Arrays.asList("PlayerB", "PlayerA");
        Set<String> unorderedKeys = new HashSet<>(Arrays.asList("ExtraZ", "PlayerA", "ExtraA", "PlayerB"));

        Assert.assertEquals(
                Arrays.asList("PlayerB", "PlayerA", "ExtraA", "ExtraZ"),
                GamePanel.orderHandKeys(unorderedKeys, playerOrder)
        );
    }

    @Test
    public void test_OrderHandKeys_HandlesEmptyAndNullInputs() {
        Assert.assertEquals(Collections.emptyList(), GamePanel.orderHandKeys(null, Arrays.asList("A")));
        Assert.assertEquals(Collections.emptyList(), GamePanel.orderHandKeys(Collections.emptySet(), Arrays.asList("A")));
        Assert.assertEquals(
                Arrays.asList("Alpha", "Beta"),
                GamePanel.orderHandKeys(new HashSet<>(Arrays.asList("Beta", "Alpha")), null)
        );
    }
}
