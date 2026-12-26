package org.mage.test.cards.single.drk;

import mage.constants.PhaseStep;
import mage.constants.Zone;
import org.junit.Test;
import org.mage.test.player.TestPlayer;
import org.mage.test.serverside.base.CardTestPlayerBase;

/**
 * Reflecting Mirror {4}
 * <p>
 * {X}, {T}: Change the target of target spell with a single target if that target is you. The new target must be a player. X is twice the mana value of that spell.
 */
public class ReflectingMirrorTest extends CardTestPlayerBase {

    @Test
    public void test_ChangeTargetToOpponent() {
        addCard(Zone.BATTLEFIELD, playerA, "Reflecting Mirror");
        addCard(Zone.BATTLEFIELD, playerA, "Island", 2);
        addCard(Zone.BATTLEFIELD, playerB, "Mountain", 1);
        addCard(Zone.HAND, playerB, "Lightning Bolt"); // {R} {this} deals 3 damage to any target

        castSpell(2, PhaseStep.PRECOMBAT_MAIN, playerB, "Lightning Bolt", playerA);
        activateAbility(2, PhaseStep.PRECOMBAT_MAIN, playerA, "{X}, {T}: Change", TestPlayer.NO_TARGET, "Lightning Bolt");
        addTarget(playerA, "Lightning Bolt");
        addTarget(playerA, playerB);

        setStrictChooseMode(true);
        setStopAt(2, PhaseStep.BEGIN_COMBAT);
        execute();

        assertLife(playerA, 20);
        assertLife(playerB, 17);
    }

    @Test
    public void test_SpellTargetsCreature_NothingChanges() {
        // The spell is a legal target for the ability, but its target is not you.
        addCard(Zone.BATTLEFIELD, playerA, "Reflecting Mirror");
        addCard(Zone.BATTLEFIELD, playerA, "Island", 2);
        addCard(Zone.BATTLEFIELD, playerA, "Grizzly Bears"); // 2/2
        addCard(Zone.BATTLEFIELD, playerB, "Mountain", 1);
        addCard(Zone.HAND, playerB, "Lightning Bolt"); // {R} {this} deals 3 damage to any target

        castSpell(2, PhaseStep.PRECOMBAT_MAIN, playerB, "Lightning Bolt", "Grizzly Bears");
        activateAbility(2, PhaseStep.PRECOMBAT_MAIN, playerA, "{X}, {T}: Change", TestPlayer.NO_TARGET, "Lightning Bolt");
        addTarget(playerA, "Lightning Bolt");

        setStrictChooseMode(true);
        setStopAt(2, PhaseStep.BEGIN_COMBAT);
        execute();

        assertGraveyardCount(playerA, "Grizzly Bears", 1);
        assertLife(playerB, 20);
    }

    @Test
    public void test_SpellWithTwoTargets_CantActivate() {
        addCard(Zone.BATTLEFIELD, playerA, "Reflecting Mirror");
        addCard(Zone.BATTLEFIELD, playerA, "Island", 4);
        addCard(Zone.BATTLEFIELD, playerA, "Llanowar Elves"); // 1/1, {T}: Add {G}
        addCard(Zone.BATTLEFIELD, playerB, "Mountain", 2);
        addCard(Zone.HAND, playerB, "Arc Trail"); // {1}{R} {this} deals 2 damage to any target and 1 damage to any other target

        castSpell(2, PhaseStep.PRECOMBAT_MAIN, playerB, "Arc Trail");
        addTarget(playerB, playerA);
        addTarget(playerB, "Llanowar Elves");
        checkPlayableAbility("not playable", 2, PhaseStep.PRECOMBAT_MAIN, playerA, "{X}, {T}: Change", false);

        setStrictChooseMode(true);
        setStopAt(2, PhaseStep.BEGIN_COMBAT);
        execute();

        assertGraveyardCount(playerA, "Llanowar Elves", 1);
        assertLife(playerA, 18);
    }

    @Test
    public void test_NoOtherLegalPlayer_TargetIsUnchanged() {
        // The new target must be a player, and the only other player has shroud.
        addCard(Zone.BATTLEFIELD, playerA, "Reflecting Mirror");
        addCard(Zone.BATTLEFIELD, playerA, "Island", 2);
        addCard(Zone.BATTLEFIELD, playerB, "Ivory Mask"); // You have shroud
        addCard(Zone.BATTLEFIELD, playerB, "Grizzly Bears"); // 2/2
        addCard(Zone.BATTLEFIELD, playerB, "Mountain", 1);
        addCard(Zone.HAND, playerB, "Lightning Bolt"); // {R} {this} deals 3 damage to any target

        castSpell(2, PhaseStep.PRECOMBAT_MAIN, playerB, "Lightning Bolt", playerA);
        activateAbility(2, PhaseStep.PRECOMBAT_MAIN, playerA, "{X}, {T}: Change", TestPlayer.NO_TARGET, "Lightning Bolt");
        addTarget(playerA, "Lightning Bolt");

        setStrictChooseMode(true);
        setStopAt(2, PhaseStep.BEGIN_COMBAT);
        execute();

        assertLife(playerA, 17);
        assertLife(playerB, 20);
        assertPermanentCount(playerB, "Grizzly Bears", 1);
    }

    @Test
    public void test_XIsTwiceManaValue() {
        addCard(Zone.BATTLEFIELD, playerA, "Reflecting Mirror");
        addCard(Zone.BATTLEFIELD, playerA, "Island", 3);
        addCard(Zone.BATTLEFIELD, playerB, "Mountain", 2);
        addCard(Zone.HAND, playerB, "Incinerate"); // {1}{R}

        castSpell(2, PhaseStep.PRECOMBAT_MAIN, playerB, "Incinerate", playerA);
        checkPlayableAbility("not playable", 2, PhaseStep.PRECOMBAT_MAIN, playerA, "{X}, {T}: Change", false);

        setStrictChooseMode(true);
        setStopAt(2, PhaseStep.BEGIN_COMBAT);
        execute();

        assertLife(playerA, 17);
    }
}
