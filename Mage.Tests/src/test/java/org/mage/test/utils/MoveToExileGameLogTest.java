package org.mage.test.utils;

import mage.constants.PhaseStep;
import mage.constants.Zone;
import mage.game.events.TableEvent;
import org.junit.Assert;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestPlayerBase;

import java.util.ArrayList;
import java.util.List;

/**
 * Verifies game log messages emitted when permanents, spells, spell copies, and transformed
 * double-faced permanents are moved to exile.
 *
 * @author JayDi85
 */
public class MoveToExileGameLogTest extends CardTestPlayerBase {

    @Test
    public void test_ExileNormalPermanent_SwordsToPlowshares() {
        List<String> logs = new ArrayList<>();
        currentGame.addTableEventListener(event -> {
            if (event.getEventType() == TableEvent.EventType.INFO) {
                logs.add(event.getMessage());
            }
        });

        // Exile target creature. Its controller gains life equal to its power.
        addCard(Zone.HAND, playerA, "Swords to Plowshares"); // {W}
        addCard(Zone.BATTLEFIELD, playerA, "Plains", 1);
        //
        addCard(Zone.BATTLEFIELD, playerB, "Grizzly Bears"); // 2/2

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Swords to Plowshares", "Grizzly Bears");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertExileCount(playerB, "Grizzly Bears", 1);
        Assert.assertTrue(
                "Expected exile log for Grizzly Bears from battlefield, got:\n" + String.join("\n", logs),
                logs.stream().anyMatch(m -> m.contains("Grizzly Bears")
                        && m.contains("from battlefield")
                        && m.contains("to the exile zone"))
        );
    }

    @Test
    public void test_ExileSpellFromStack_SpellQueller() {
        List<String> logs = new ArrayList<>();
        currentGame.addTableEventListener(event -> {
            if (event.getEventType() == TableEvent.EventType.INFO) {
                logs.add(event.getMessage());
            }
        });

        // Flash; Flying; When Spell Queller enters, exile target spell with mana value 4 or less.
        addCard(Zone.HAND, playerA, "Spell Queller"); // {1}{W}{U}, 2/3
        addCard(Zone.BATTLEFIELD, playerA, "Plains", 2);
        addCard(Zone.BATTLEFIELD, playerA, "Island", 1);
        //
        // Lightning Bolt deals 3 damage to any target.
        addCard(Zone.HAND, playerB, "Lightning Bolt"); // {R}
        addCard(Zone.BATTLEFIELD, playerB, "Mountain", 1);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerB, "Lightning Bolt", playerA);
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Spell Queller", null, "Lightning Bolt");
        addTarget(playerA, "Lightning Bolt"); // exile Lightning Bolt on the stack

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertLife(playerA, 20);
        assertExileCount(playerB, "Lightning Bolt", 1);
        Assert.assertTrue(
                "Expected exile log for Lightning Bolt from stack, got:\n" + String.join("\n", logs),
                logs.stream().anyMatch(m -> m.contains("Lightning Bolt")
                        && m.contains("from stack")
                        && m.contains("to the exile zone"))
        );
    }

    @Test
    public void test_ExileMultiPartSpellFromStack_MindbreakTrap() {
        List<String> logs = new ArrayList<>();
        currentGame.addTableEventListener(event -> {
            if (event.getEventType() == TableEvent.EventType.INFO) {
                logs.add(event.getMessage());
            }
        });

        // Exile any number of target spells.
        addCard(Zone.HAND, playerA, "Mindbreak Trap"); // {2}{U}{U}
        addCard(Zone.BATTLEFIELD, playerA, "Island", 4);
        //
        // Fire ({1}{R}: deals 2 damage divided) // Ice ({1}{U})
        addCard(Zone.HAND, playerB, "Fire // Ice");
        addCard(Zone.BATTLEFIELD, playerB, "Mountain", 2);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerB, "Fire");
        addTargetAmount(playerB, playerA, 2); // 2 damage to playerA
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Mindbreak Trap", "Fire", "Fire");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertLife(playerA, 20);
        assertExileCount(playerB, "Fire // Ice", 1);
        Assert.assertTrue(
                "Expected exile log for Fire // Ice from stack, got:\n" + String.join("\n", logs),
                logs.stream().anyMatch(m -> m.contains("Fire // Ice")
                        && m.contains("from stack")
                        && m.contains("to the exile zone"))
        );
    }

    @Test
    public void test_ExileBackFaceSpellFromStack_MindbreakTrap() {
        List<String> logs = new ArrayList<>();
        currentGame.addTableEventListener(event -> {
            if (event.getEventType() == TableEvent.EventType.INFO) {
                logs.add(event.getMessage());
            }
        });

        // Exile any number of target spells.
        addCard(Zone.HAND, playerA, "Mindbreak Trap"); // {2}{U}{U}
        addCard(Zone.BATTLEFIELD, playerA, "Island", 4);
        //
        // Lunarch Veteran ({W}, 1/1; Disturb {1}{W}) // Luminous Phantom (1/1)
        addCard(Zone.GRAVEYARD, playerB, "Lunarch Veteran");
        addCard(Zone.BATTLEFIELD, playerB, "Plains", 2);

        activateAbility(2, PhaseStep.PRECOMBAT_MAIN, playerB, "Cast Luminous Phantom using Disturb");
        castSpell(2, PhaseStep.PRECOMBAT_MAIN, playerA, "Mindbreak Trap", "Luminous Phantom", "Luminous Phantom");

        setStrictChooseMode(true);
        setStopAt(2, PhaseStep.BEGIN_COMBAT);
        execute();

        assertPermanentCount(playerB, "Luminous Phantom", 0);
        assertExileCount(playerB, "Lunarch Veteran", 1);
        Assert.assertTrue(
                "Expected exile log for Lunarch Veteran from stack, got:\n" + String.join("\n", logs),
                logs.stream().anyMatch(m -> m.contains("Lunarch Veteran")
                        && m.contains("from stack")
                        && m.contains("to the exile zone"))
        );
    }

    @Test
    public void test_ExileEnteredTransformedPermanent_SwordsToPlowshares() {
        List<String> logs = new ArrayList<>();
        currentGame.addTableEventListener(event -> {
            if (event.getEventType() == TableEvent.EventType.INFO) {
                logs.add(event.getMessage());
            }
        });

        // Exile target creature. Its controller gains life equal to its power.
        addCard(Zone.HAND, playerA, "Swords to Plowshares"); // {W}
        addCard(Zone.BATTLEFIELD, playerA, "Plains", 1);
        //
        // Lunarch Veteran ({W}, 1/1; Disturb {1}{W}) // Luminous Phantom (1/1)
        addCard(Zone.GRAVEYARD, playerB, "Lunarch Veteran");
        addCard(Zone.BATTLEFIELD, playerB, "Plains", 2);

        activateAbility(2, PhaseStep.PRECOMBAT_MAIN, playerB, "Cast Luminous Phantom using Disturb");
        waitStackResolved(2, PhaseStep.PRECOMBAT_MAIN);

        castSpell(3, PhaseStep.PRECOMBAT_MAIN, playerA, "Swords to Plowshares", "Luminous Phantom");

        setStrictChooseMode(true);
        setStopAt(3, PhaseStep.BEGIN_COMBAT);
        execute();

        assertPermanentCount(playerB, "Luminous Phantom", 0);
        assertExileCount(playerB, "Lunarch Veteran", 1);
        Assert.assertTrue(
                "Expected exile log for Lunarch Veteran from battlefield, got:\n" + String.join("\n", logs),
                logs.stream().anyMatch(m -> m.contains("Lunarch Veteran")
                        && m.contains("from battlefield")
                        && m.contains("to the exile zone"))
        );
    }

    @Test
    public void test_ExileSpellCopyFromStack_MindbreakTrap() {
        List<String> logs = new ArrayList<>();
        currentGame.addTableEventListener(event -> {
            if (event.getEventType() == TableEvent.EventType.INFO) {
                logs.add(event.getMessage());
            }
        });

        // Exile any number of target spells.
        addCard(Zone.HAND, playerA, "Mindbreak Trap"); // {2}{U}{U}
        addCard(Zone.BATTLEFIELD, playerA, "Island", 4);
        //
        // Lightning Bolt deals 3 damage to any target.
        addCard(Zone.HAND, playerB, "Lightning Bolt"); // {R}
        addCard(Zone.BATTLEFIELD, playerB, "Mountain", 1);
        // Copy target instant or sorcery spell. You may choose new targets for the copy.
        addCard(Zone.HAND, playerB, "Twincast"); // {U}{U}
        addCard(Zone.BATTLEFIELD, playerB, "Island", 2);

        castSpell(2, PhaseStep.PRECOMBAT_MAIN, playerB, "Lightning Bolt", playerA);
        castSpell(2, PhaseStep.PRECOMBAT_MAIN, playerB, "Twincast", "Lightning Bolt", "Lightning Bolt");
        setChoice(playerB, false); // keep original target playerA for copy
        waitStackResolved(2, PhaseStep.PRECOMBAT_MAIN, 1); // Twincast resolves; copy is on top of stack

        castSpell(2, PhaseStep.PRECOMBAT_MAIN, playerA, "Mindbreak Trap", "Lightning Bolt[only copy]", "Lightning Bolt");

        setStrictChooseMode(true);
        setStopAt(2, PhaseStep.BEGIN_COMBAT);
        execute();

        assertLife(playerA, 20 - 3);
        assertExileCount(playerB, 0);
        assertGraveyardCount(playerB, "Lightning Bolt", 1);
        Assert.assertFalse(
                "Copied spell ceases to exist and must not log a card moved to exile, got:\n" + String.join("\n", logs),
                logs.stream().anyMatch(m -> m.contains("Lightning Bolt")
                        && m.contains("to the exile zone"))
        );
    }
}
