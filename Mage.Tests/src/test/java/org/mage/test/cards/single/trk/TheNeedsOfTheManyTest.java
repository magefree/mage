package org.mage.test.cards.single.trk;

import mage.abilities.keyword.HexproofAbility;
import mage.abilities.keyword.IndestructibleAbility;
import mage.constants.PhaseStep;
import mage.constants.Zone;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestPlayerBase;

/**
 * The Needs of the Many {1}{W}
 * <p>
 * As an additional cost to cast this spell, sacrifice a creature.
 * Creatures you control gain hexproof and indestructible until end of turn. You gain hexproof until end of turn. Prevent all damage that would be dealt to you this turn. Exile The Needs of the Many.
 */
public class TheNeedsOfTheManyTest extends CardTestPlayerBase {

    @Test
    public void test_ProtectAndExile() {
        addCard(Zone.HAND, playerA, "The Needs of the Many");
        addCard(Zone.BATTLEFIELD, playerA, "Plains", 2);
        addCard(Zone.BATTLEFIELD, playerA, "Grizzly Bears"); // 2/2
        addCard(Zone.BATTLEFIELD, playerA, "Memnite"); // 1/1
        addCard(Zone.BATTLEFIELD, playerB, "Mountain", 2);
        addCard(Zone.HAND, playerB, "Earthquake"); // {X}{R} {this} deals X damage to each creature without flying and each player

        castSpell(2, PhaseStep.PRECOMBAT_MAIN, playerB, "Earthquake");
        setChoice(playerB, "X=1");
        castSpell(2, PhaseStep.PRECOMBAT_MAIN, playerA, "The Needs of the Many");
        setChoice(playerA, "Grizzly Bears");

        setStrictChooseMode(true);
        setStopAt(2, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        assertExileCount(playerA, "The Needs of the Many", 1);
        assertGraveyardCount(playerA, "Grizzly Bears", 1);
        assertPermanentCount(playerA, "Memnite", 1);
        assertAbility(playerA, "Memnite", HexproofAbility.getInstance(), true);
        assertAbility(playerA, "Memnite", IndestructibleAbility.getInstance(), true);
        assertLife(playerA, 20);
    }

    @Test
    public void test_CreatureEnteredLater() {
        addCard(Zone.HAND, playerA, "The Needs of the Many");
        addCard(Zone.HAND, playerA, "Ornithopter"); // {0} 0/2 flying
        addCard(Zone.BATTLEFIELD, playerA, "Plains", 2);
        addCard(Zone.BATTLEFIELD, playerA, "Grizzly Bears"); // 2/2
        addCard(Zone.BATTLEFIELD, playerA, "Memnite"); // 1/1

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "The Needs of the Many");
        setChoice(playerA, "Grizzly Bears");
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Ornithopter");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        assertAbility(playerA, "Ornithopter", IndestructibleAbility.getInstance(), false);
        assertAbility(playerA, "Memnite", IndestructibleAbility.getInstance(), true);
    }

    @Test
    public void test_PlayerHexproof() {
        addCard(Zone.HAND, playerA, "The Needs of the Many");
        addCard(Zone.BATTLEFIELD, playerA, "Plains", 2);
        addCard(Zone.BATTLEFIELD, playerA, "Memnite"); // 1/1
        addCard(Zone.BATTLEFIELD, playerB, "Swamp", 2);
        addCard(Zone.HAND, playerB, "Duress"); // {B}

        castSpell(2, PhaseStep.UPKEEP, playerA, "The Needs of the Many");
        setChoice(playerA, "Memnite");
        checkPlayableAbility("not playable", 2, PhaseStep.PRECOMBAT_MAIN, playerB, "Cast Duress", false);

        setStrictChooseMode(true);
        setStopAt(2, PhaseStep.POSTCOMBAT_MAIN);
        execute();
    }
}
