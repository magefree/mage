package org.mage.test.cards.single.leg;

import mage.constants.PhaseStep;
import mage.constants.Zone;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestPlayerBase;

/**
 * Silhouette {1}{U}
 * <p>
 * Choose target creature. If a spell or ability that targets that creature would cause a source to deal damage to that creature this turn, prevent that damage.
 */
public class SilhouetteTest extends CardTestPlayerBase {

    @Test
    public void test_PreventsOnlyFromObjectsThatTargetIt() {
        // Lightning Bolt and Prodigal Sorcerer target it, Pyroclasm and combat damage don't.
        addCard(Zone.BATTLEFIELD, playerA, "Island", 2);
        addCard(Zone.BATTLEFIELD, playerA, "Hill Giant"); // 3/3
        addCard(Zone.HAND, playerA, "Silhouette");
        addCard(Zone.BATTLEFIELD, playerB, "Mountain", 3);
        addCard(Zone.BATTLEFIELD, playerB, "Prodigal Sorcerer"); // 1/1, {T}: This creature deals 1 damage to any target
        addCard(Zone.HAND, playerB, "Lightning Bolt"); // {R} {this} deals 3 damage to any target
        addCard(Zone.HAND, playerB, "Pyroclasm"); // {1}{R} {this} deals 2 damage to each creature
        addCard(Zone.BATTLEFIELD, playerB, "Craw Wurm"); // 6/4

        castSpell(2, PhaseStep.PRECOMBAT_MAIN, playerA, "Silhouette", "Hill Giant");
        waitStackResolved(2, PhaseStep.PRECOMBAT_MAIN);

        castSpell(2, PhaseStep.PRECOMBAT_MAIN, playerB, "Lightning Bolt", "Hill Giant");
        waitStackResolved(2, PhaseStep.PRECOMBAT_MAIN);

        activateAbility(2, PhaseStep.PRECOMBAT_MAIN, playerB, "{T}: {this} deals 1 damage", "Hill Giant");
        waitStackResolved(2, PhaseStep.PRECOMBAT_MAIN);

        castSpell(2, PhaseStep.PRECOMBAT_MAIN, playerB, "Pyroclasm");
        waitStackResolved(2, PhaseStep.PRECOMBAT_MAIN);

        runCode("check", 2, PhaseStep.BEGIN_COMBAT, playerA, (info, player, game) -> {
            assertPermanentCount(playerA, "Hill Giant", 1);
        });

        attack(2, playerB, "Craw Wurm", playerA);
        block(2, playerA, "Hill Giant", "Craw Wurm");

        setStrictChooseMode(true);
        setStopAt(2, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        assertGraveyardCount(playerA, "Hill Giant", 1);
        assertGraveyardCount(playerB, "Craw Wurm", 1);
    }

    @Test
    public void test_FightSpell() {
        // The source of damage is the other creature, but the spell targets the chosen one.
        addCard(Zone.BATTLEFIELD, playerA, "Island", 2);
        addCard(Zone.BATTLEFIELD, playerA, "Grizzly Bears"); // 2/2
        addCard(Zone.HAND, playerA, "Silhouette");
        addCard(Zone.BATTLEFIELD, playerB, "Forest", 1);
        addCard(Zone.BATTLEFIELD, playerB, "Hill Giant"); // 3/3
        addCard(Zone.HAND, playerB, "Prey Upon"); // {G} Target creature you control fights target creature you don't control

        castSpell(2, PhaseStep.PRECOMBAT_MAIN, playerA, "Silhouette", "Grizzly Bears");
        waitStackResolved(2, PhaseStep.PRECOMBAT_MAIN);
        castSpell(2, PhaseStep.PRECOMBAT_MAIN, playerB, "Prey Upon", "Hill Giant^Grizzly Bears");

        setStrictChooseMode(true);
        setStopAt(2, PhaseStep.BEGIN_COMBAT);
        execute();

        assertPermanentCount(playerA, "Grizzly Bears", 1);
        assertPermanentCount(playerB, "Hill Giant", 1);
    }

    @Test
    public void test_RedirectedDamageIsNotPrevented() {
        // Lightning Bolt targets the player, Pariah redirects the damage.
        addCard(Zone.BATTLEFIELD, playerA, "Plains", 4);
        addCard(Zone.BATTLEFIELD, playerA, "Island", 1);
        addCard(Zone.HAND, playerA, "Island");
        addCard(Zone.BATTLEFIELD, playerA, "Grizzly Bears"); // 2/2
        addCard(Zone.HAND, playerA, "Pariah"); // {2}{W}
        addCard(Zone.HAND, playerA, "Silhouette");
        addCard(Zone.BATTLEFIELD, playerB, "Mountain", 1);
        addCard(Zone.HAND, playerB, "Lightning Bolt"); // {R} {this} deals 3 damage to any target

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Pariah", "Grizzly Bears");
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);
        playLand(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Island");
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Silhouette", "Grizzly Bears");
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerB, "Lightning Bolt", playerA);

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertLife(playerA, 20);
        assertGraveyardCount(playerA, "Grizzly Bears", 1);
    }

    @Test
    public void test_FusedSpell() {
        // Only one half of the fused spell targets the chosen creature.
        addCard(Zone.BATTLEFIELD, playerA, "Island", 2);
        addCard(Zone.BATTLEFIELD, playerA, "Grizzly Bears"); // 2/2
        addCard(Zone.BATTLEFIELD, playerA, "Hill Giant"); // 3/3
        addCard(Zone.HAND, playerA, "Silhouette");
        addCard(Zone.BATTLEFIELD, playerB, "Volcanic Island", 5);
        addCard(Zone.HAND, playerB, "Turn // Burn"); // {2}{U} // {1}{R}

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Silhouette", "Grizzly Bears");
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerB, "fused Turn // Burn");
        addTarget(playerB, "Hill Giant");
        addTarget(playerB, "Grizzly Bears");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertGraveyardCount(playerB, "Turn // Burn", 1);
        assertPermanentCount(playerA, "Grizzly Bears", 1);
    }

    @Test
    public void test_SplicedSpell() {
        // Only the spliced part targets the chosen creature.
        addCard(Zone.BATTLEFIELD, playerA, "Island", 2);
        addCard(Zone.BATTLEFIELD, playerA, "Grizzly Bears"); // 2/2
        addCard(Zone.HAND, playerA, "Silhouette");
        addCard(Zone.BATTLEFIELD, playerB, "Mountain", 3);
        addCard(Zone.HAND, playerB, "Lava Spike"); // {R} {this} deals 3 damage to target player or planeswalker
        addCard(Zone.HAND, playerB, "Glacial Ray"); // {1}{R} {this} deals 2 damage to any target. Splice onto Arcane {1}{R}

        castSpell(2, PhaseStep.PRECOMBAT_MAIN, playerA, "Silhouette", "Grizzly Bears");
        waitStackResolved(2, PhaseStep.PRECOMBAT_MAIN);
        castSpell(2, PhaseStep.PRECOMBAT_MAIN, playerB, "Lava Spike", playerA);
        setChoice(playerB, true);
        addTarget(playerB, "Glacial Ray");
        addTarget(playerB, "Grizzly Bears");

        setStrictChooseMode(true);
        setStopAt(2, PhaseStep.BEGIN_COMBAT);
        execute();

        assertLife(playerA, 17);
        assertHandCount(playerB, "Glacial Ray", 1);
        assertTappedCount("Mountain", true, 3);
        assertPermanentCount(playerA, "Grizzly Bears", 1);
    }

    @Test
    public void test_BlinkedCreature_NewObject() {
        addCard(Zone.BATTLEFIELD, playerA, "Tundra", 3);
        addCard(Zone.BATTLEFIELD, playerA, "Grizzly Bears"); // 2/2
        addCard(Zone.HAND, playerA, "Silhouette");
        addCard(Zone.HAND, playerA, "Cloudshift"); // {W}
        addCard(Zone.BATTLEFIELD, playerB, "Mountain", 1);
        addCard(Zone.HAND, playerB, "Lightning Bolt"); // {R} {this} deals 3 damage to any target

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Silhouette", "Grizzly Bears");
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Cloudshift", "Grizzly Bears");
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerB, "Lightning Bolt", "Grizzly Bears");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertGraveyardCount(playerA, "Grizzly Bears", 1);
    }
}
