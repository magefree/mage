package org.mage.test.cards.single.otj;

import mage.constants.PhaseStep;
import mage.constants.Zone;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestPlayerBase;

/**
 * @author JayDi85
 */
public class KaervekThePunisherTest extends CardTestPlayerBase {

    @Test
    public void test_CastAdventureSide_ConceitedWitch() {
        // Kaervek, the Punisher ruling:
        // You cast the copy while the ability is resolving and still on the stack. You can’t wait to cast it later in the turn.
        // (2024-04-12)
        // Conceited Witch ruling:
        // If an effect copies an Adventure spell, that copy is exiled as it resolves. It ceases to exist as a state-based action;
        // it’s not possible to cast the copy as a permanent.
        // (2023-09-01)
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 1);
        addCard(Zone.BATTLEFIELD, playerA, "Swamp", 1);
        // Whenever you commit a crime, exile up to one target black card from your graveyard and copy it.
        // You may cast the copy. If you do, you lose 2 life.
        addCard(Zone.BATTLEFIELD, playerA, "Kaervek, the Punisher"); // 3/3
        // Shock deals 2 damage to any target.
        addCard(Zone.HAND, playerA, "Shock");
        // Conceited Witch {2}{B} Creature 2/3 // Price of Beauty {B} Sorcery — Adventure:
        // Create a Wicked Role token attached to target creature you control.
        addCard(Zone.GRAVEYARD, playerA, "Conceited Witch");

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Shock", playerB);
        addTarget(playerA, "Conceited Witch");
        setChoice(playerA, "Cast Price of Beauty");
        addTarget(playerA, "Kaervek, the Punisher");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertLife(playerA, 20 - 2);
        assertLife(playerB, 20 - 2);
        assertExileCount(playerA, "Conceited Witch", 1);
        assertPermanentCount(playerA, "Conceited Witch", 0);
        assertPermanentCount(playerA, "Wicked", 1);
        assertPowerToughness(playerA, "Kaervek, the Punisher", 3 + 1, 3 + 1);
    }

    @Test
    public void test_CastCreatureSide_ConceitedWitch() {
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 1);
        addCard(Zone.BATTLEFIELD, playerA, "Swamp", 3);
        // Whenever you commit a crime, exile up to one target black card from your graveyard and copy it.
        // You may cast the copy. If you do, you lose 2 life.
        addCard(Zone.BATTLEFIELD, playerA, "Kaervek, the Punisher"); // 3/3
        // Shock deals 2 damage to any target.
        addCard(Zone.HAND, playerA, "Shock");
        // Conceited Witch {2}{B} Creature 2/3 // Price of Beauty {B} Sorcery — Adventure
        addCard(Zone.GRAVEYARD, playerA, "Conceited Witch");

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Shock", playerB);
        addTarget(playerA, "Conceited Witch");
        setChoice(playerA, "Cast Conceited Witch");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertLife(playerA, 20 - 2);
        assertLife(playerB, 20 - 2);
        assertExileCount(playerA, "Conceited Witch", 1);
        assertPermanentCount(playerA, "Conceited Witch", 1);
        assertPermanentCount(playerA, "Wicked Role Token", 0);
    }
}
