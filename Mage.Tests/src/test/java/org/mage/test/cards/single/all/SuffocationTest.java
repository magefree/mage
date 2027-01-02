package org.mage.test.cards.single.all;

import mage.constants.PhaseStep;
import mage.constants.Zone;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestPlayerBase;

/**
 * Suffocation {1}{U}
 * <p>
 * Cast this spell only if you were dealt damage this turn by a red instant or sorcery spell.
 * Suffocation deals 4 damage to the controller of the last red instant or sorcery spell that dealt damage to you this turn.
 * Draw a card at the beginning of the next turn's upkeep.
 */
public class SuffocationTest extends CardTestPlayerBase {

    @Test
    public void test_CastOnlyAfterRedInstantOrSorcery() {
        // A blue instant is not enough. After a red one, its controller takes 4 damage and the card is drawn at the next upkeep.
        addCard(Zone.BATTLEFIELD, playerA, "Island", 2);
        addCard(Zone.HAND, playerA, "Suffocation");
        addCard(Zone.BATTLEFIELD, playerB, "Island", 3);
        addCard(Zone.HAND, playerB, "Mountain");
        addCard(Zone.HAND, playerB, "Psionic Blast"); // {2}{U} {this} deals 4 damage to any target and 2 damage to you
        addCard(Zone.HAND, playerB, "Lightning Bolt"); // {R} {this} deals 3 damage to any target

        checkPlayableAbility("not playable", 2, PhaseStep.PRECOMBAT_MAIN, playerA, "Cast Suffocation", false);

        castSpell(2, PhaseStep.PRECOMBAT_MAIN, playerB, "Psionic Blast", playerA);
        waitStackResolved(2, PhaseStep.PRECOMBAT_MAIN);
        checkPlayableAbility("not playable", 2, PhaseStep.PRECOMBAT_MAIN, playerA, "Cast Suffocation", false);

        playLand(2, PhaseStep.POSTCOMBAT_MAIN, playerB, "Mountain");
        castSpell(2, PhaseStep.POSTCOMBAT_MAIN, playerB, "Lightning Bolt", playerA);
        waitStackResolved(2, PhaseStep.POSTCOMBAT_MAIN);
        castSpell(2, PhaseStep.POSTCOMBAT_MAIN, playerA, "Suffocation");

        setStrictChooseMode(true);
        setStopAt(3, PhaseStep.PRECOMBAT_MAIN);
        execute();

        assertLife(playerA, 13);
        assertLife(playerB, 14);
        assertHandCount(playerA, 2);
    }

    @Test
    public void test_RedPermanentDamage_CantCast() {
        // Damage from a red permanent is not damage from a red instant or sorcery spell.
        addCard(Zone.BATTLEFIELD, playerA, "Island", 2);
        addCard(Zone.HAND, playerA, "Suffocation");
        addCard(Zone.BATTLEFIELD, playerB, "Prodigal Pyromancer"); // 1/1, {T}: This creature deals 1 damage to any target

        activateAbility(2, PhaseStep.PRECOMBAT_MAIN, playerB, "{T}: {this} deals 1 damage", playerA);
        waitStackResolved(2, PhaseStep.PRECOMBAT_MAIN);
        checkPlayableAbility("not playable", 2, PhaseStep.PRECOMBAT_MAIN, playerA, "Cast Suffocation", false);

        setStrictChooseMode(true);
        setStopAt(2, PhaseStep.BEGIN_COMBAT);
        execute();

        assertLife(playerA, 19);
    }
}
