package org.mage.test.cards.single.trk;

import mage.abilities.Ability;
import mage.abilities.common.EntersBattlefieldTriggeredAbility;
import mage.cards.Card;
import mage.constants.PhaseStep;
import mage.constants.Zone;
import mage.counters.CounterType;
import mage.target.Target;
import org.junit.Test;
import org.mage.test.player.TestPlayer;
import org.mage.test.serverside.base.CardTestPlayerBase;

import static org.junit.Assert.assertFalse;

/**
 * Dr. Leonard "Bones" McCoy {1}{G}{G}
 * <p>
 * Flash
 * When Dr. McCoy enters, choose one —
 * • Return target non-Doctor permanent card from your graveyard to your hand.
 * • Choose up to one other target creature. When it dies this turn, return that card to the battlefield under its owner's control with a +1/+1 counter on it at the beginning of the next end step.
 */
public class DrLeonardBonesMcCoyTest extends CardTestPlayerBase {

    @Test
    public void test_ReturnToHand_NonDoctor() {
        addCard(Zone.HAND, playerA, "Dr. Leonard \"Bones\" McCoy");
        addCard(Zone.BATTLEFIELD, playerA, "Forest", 3);
        addCard(Zone.GRAVEYARD, playerA, "Command Tower");
        addCard(Zone.GRAVEYARD, playerA, "The Eleventh Doctor"); // 3/2
        addCard(Zone.GRAVEYARD, playerA, "Shock"); // {this} deals 2 damage to any target

        runCode("check", 1, PhaseStep.PRECOMBAT_MAIN, playerA, (info, player, game) -> {
            Card bones = player.getHand().getCards(game).stream()
                    .filter(card -> card.getName().endsWith("McCoy"))
                    .findFirst().orElseThrow(AssertionError::new);
            Card doctor = player.getGraveyard().getCards(game).stream()
                    .filter(card -> card.getName().equals("The Eleventh Doctor"))
                    .findFirst().orElseThrow(AssertionError::new);
            Ability trigger = bones.getAbilities(game).stream()
                    .filter(EntersBattlefieldTriggeredAbility.class::isInstance)
                    .findFirst().orElseThrow(AssertionError::new).copy();
            trigger.setControllerId(player.getId());
            Target target = trigger.getModes().values().iterator().next().getTargets().get(0);
            assertFalse(target.canTarget(player.getId(), doctor.getId(), trigger, game));
        });
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Dr. Leonard \"Bones\" McCoy");
        setModeChoice(playerA, "1");

        addTarget(playerA, "Command Tower");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        assertHandCount(playerA, "Command Tower", 1);
        assertHandCount(playerA, 1);
    }

    @Test
    public void test_ReturnToBattlefield_OwnerControl() {
        addCard(Zone.HAND, playerA, "Dr. Leonard \"Bones\" McCoy");
        addCard(Zone.BATTLEFIELD, playerA, "Forest", 3);
        addCard(Zone.BATTLEFIELD, playerB, "Swamp", 2);
        addCard(Zone.BATTLEFIELD, playerB, "Grizzly Bears"); // 2/2
        addCard(Zone.HAND, playerB, "Doom Blade"); // {1}{B} Destroy target nonblack creature

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Dr. Leonard \"Bones\" McCoy");
        setModeChoice(playerA, "2");
        addTarget(playerA, "Grizzly Bears");
        castSpell(1, PhaseStep.POSTCOMBAT_MAIN, playerB, "Doom Blade", "Grizzly Bears");

        setStrictChooseMode(true);
        setStopAt(2, PhaseStep.PRECOMBAT_MAIN);
        execute();

        assertCounterCount(playerB, "Grizzly Bears", CounterType.P1P1, 1);
    }

    @Test
    public void test_NoTarget() {
        addCard(Zone.HAND, playerA, "Dr. Leonard \"Bones\" McCoy");
        addCard(Zone.BATTLEFIELD, playerA, "Forest", 3);
        addCard(Zone.BATTLEFIELD, playerA, "Swamp", 2);
        addCard(Zone.BATTLEFIELD, playerB, "Grizzly Bears"); // 2/2
        addCard(Zone.HAND, playerA, "Doom Blade"); // {1}{B} Destroy target nonblack creature

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Dr. Leonard \"Bones\" McCoy");
        setModeChoice(playerA, "2");
        addTarget(playerA, TestPlayer.TARGET_SKIP);
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Doom Blade", "Grizzly Bears");

        setStrictChooseMode(true);
        setStopAt(2, PhaseStep.UPKEEP);
        execute();

        assertGraveyardCount(playerB, "Grizzly Bears", 1);
    }

    @Test
    public void test_DiesInEndStep() {
        addCard(Zone.HAND, playerA, "Dr. Leonard \"Bones\" McCoy");
        addCard(Zone.BATTLEFIELD, playerA, "Forest", 3);
        addCard(Zone.BATTLEFIELD, playerA, "Swamp", 2);
        addCard(Zone.BATTLEFIELD, playerB, "Grizzly Bears"); // 2/2
        addCard(Zone.HAND, playerA, "Doom Blade"); // {1}{B} Destroy target nonblack creature

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Dr. Leonard \"Bones\" McCoy");
        setModeChoice(playerA, "2");
        addTarget(playerA, "Grizzly Bears");
        castSpell(1, PhaseStep.END_TURN, playerA, "Doom Blade", "Grizzly Bears");
        checkPermanentCount("permanents", 2, PhaseStep.PRECOMBAT_MAIN, playerB, "Grizzly Bears", 0);

        setStrictChooseMode(true);
        setStopAt(3, PhaseStep.UPKEEP);
        execute();

        assertCounterCount(playerB, "Grizzly Bears", CounterType.P1P1, 1);
    }
}
