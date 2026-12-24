package org.mage.test.cards.single.ice;

import mage.constants.PhaseStep;
import mage.constants.Zone;
import org.junit.Ignore;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestPlayerBase;

/**
 * {@link mage.cards.k.KrovikanVampire}
 *
 * @author JayDi85
 */
public class KrovikanVampireTest extends CardTestPlayerBase {

    @Test
    public void test_CombatDamageAndDied_ReturnsUnderYourControlAndSacrificedWhenKrovikanLeaves() {
        // At the beginning of each end step, if a creature dealt damage by this creature this turn died,
        // put that card onto the battlefield under your control. Sacrifice it when you lose control of this creature.
        addCard(Zone.BATTLEFIELD, playerA, "Krovikan Vampire"); // 3/3
        //
        addCard(Zone.BATTLEFIELD, playerB, "Grizzly Bears"); // 2/2
        // Destroy target creature.
        addCard(Zone.HAND, playerB, "Murder"); // {1}{B}{B}
        addCard(Zone.BATTLEFIELD, playerB, "Swamp", 3);

        attack(1, playerA, "Krovikan Vampire");
        block(1, playerB, "Grizzly Bears", "Krovikan Vampire");

        checkPermanentCount("returned at end step", 2, PhaseStep.UPKEEP, playerA, "Grizzly Bears", 1);

        castSpell(2, PhaseStep.PRECOMBAT_MAIN, playerB, "Murder", "Krovikan Vampire");

        setStrictChooseMode(true);
        setStopAt(2, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        assertGraveyardCount(playerA, "Krovikan Vampire", 1);
        assertPermanentCount(playerA, "Grizzly Bears", 0);
        assertGraveyardCount(playerB, "Grizzly Bears", 1);
    }

    @Test
    public void test_NoncombatDamageAndDifferentKillSource_ReturnsAndSacrificedWhenLoseControl() {
        // Krovikan Vampire ruling:
        // At the beginning of each end step, the game checks all creatures that died that turn to see
        // if Krovikan Vampire had dealt damage to them during the turn. It doesn't matter whether the
        // damage was combat damage, and it doesn't matter whether the damage was what caused the
        // creatures to die.
        // (2004-10-04)

        // At the beginning of each end step, if a creature dealt damage by this creature this turn died,
        // put that card onto the battlefield under your control. Sacrifice it when you lose control of this creature.
        addCard(Zone.BATTLEFIELD, playerA, "Krovikan Vampire"); // 3/3
        // Equipped creature has "{T}: This creature deals 1 damage to any target." Equip {3}
        addCard(Zone.BATTLEFIELD, playerA, "Viridian Longbow");
        addCard(Zone.BATTLEFIELD, playerA, "Plains", 3); // for Equip {3}
        // Destroy target creature.
        addCard(Zone.HAND, playerA, "Murder"); // {1}{B}{B}
        addCard(Zone.BATTLEFIELD, playerA, "Swamp", 3);
        //
        addCard(Zone.BATTLEFIELD, playerB, "Hill Giant"); // 3/3
        // You control enchanted creature.
        addCard(Zone.HAND, playerB, "Control Magic"); // {2}{U}{U}
        addCard(Zone.BATTLEFIELD, playerB, "Island", 4);

        activateManaAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Add {W}", 3);
        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Equip {3}", "Krovikan Vampire");
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);

        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: This creature deals 1 damage", "Hill Giant");
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Murder", "Hill Giant");

        checkPermanentCount("returned at end step", 2, PhaseStep.UPKEEP, playerA, "Hill Giant", 1);

        castSpell(2, PhaseStep.PRECOMBAT_MAIN, playerB, "Control Magic", "Krovikan Vampire");

        setStrictChooseMode(true);
        setStopAt(2, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        assertPermanentCount(playerB, "Krovikan Vampire", 1);
        assertPermanentCount(playerA, "Hill Giant", 0);
        assertGraveyardCount(playerB, "Hill Giant", 1);
    }

    @Test
    public void test_DamagedCreatureLeavesGraveyardAndReturnsBeforeEndStep_NotReturned() {
        // Krovikan Vampire ruling:
        // If a creature Krovikan Vampire dealt damage to dies, then leaves the graveyard by some
        // means, the game loses track of it. Krovikan Vampire's ability won't be able to return it to
        // the battlefield, even if it's put back into the graveyard before the end step.
        // (2004-10-04)

        // At the beginning of each end step, if a creature dealt damage by this creature this turn died,
        // put that card onto the battlefield under your control. Sacrifice it when you lose control of this creature.
        addCard(Zone.BATTLEFIELD, playerA, "Krovikan Vampire"); // 3/3
        // Equipped creature has "{T}: This creature deals 1 damage to any target." Equip {3}
        addCard(Zone.BATTLEFIELD, playerA, "Viridian Longbow");
        addCard(Zone.BATTLEFIELD, playerA, "Plains", 3); // for Equip {3}
        // Destroy target creature.
        addCard(Zone.HAND, playerA, "Murder"); // {1}{B}{B}
        addCard(Zone.BATTLEFIELD, playerA, "Swamp", 3);
        // Return target creature card from your graveyard to your hand.
        addCard(Zone.HAND, playerA, "Raise Dead"); // {B}
        addCard(Zone.BATTLEFIELD, playerA, "Swamp", 1);
        // Target player discards a card.
        addCard(Zone.HAND, playerA, "Raven's Crime"); // {B}
        addCard(Zone.BATTLEFIELD, playerA, "Swamp", 1);
        //
        addCard(Zone.BATTLEFIELD, playerA, "Grizzly Bears"); // 2/2

        activateManaAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Add {W}", 3);
        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Equip {3}", "Krovikan Vampire");
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);

        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: This creature deals 1 damage", "Grizzly Bears");
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Murder", "Grizzly Bears");
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Raise Dead", "Grizzly Bears");
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Raven's Crime", playerA); // discards sole card Grizzly Bears back to graveyard before end step

        setStrictChooseMode(true);
        setStopAt(2, PhaseStep.UPKEEP);
        execute();

        assertPermanentCount(playerA, "Grizzly Bears", 0);
        assertGraveyardCount(playerA, "Grizzly Bears", 1);
    }

    @Test
    public void test_KrovikanNotOnBattlefieldAtEndStep_DoesNotTrigger() {
        // Krovikan Vampire ruling:
        // If Krovikan Vampire isn't on the battlefield at the beginning of the end step, its ability
        // won't trigger. No cards will be returned to the battlefield, even if Krovikan Vampire dealt
        // damage to some creatures that died that turn.
        // (2008-08-01)

        // At the beginning of each end step, if a creature dealt damage by this creature this turn died,
        // put that card onto the battlefield under your control. Sacrifice it when you lose control of this creature.
        addCard(Zone.BATTLEFIELD, playerA, "Krovikan Vampire"); // 3/3
        //
        addCard(Zone.BATTLEFIELD, playerB, "Hill Giant"); // 3/3 (kills Krovikan Vampire in combat)

        attack(1, playerA, "Krovikan Vampire");
        block(1, playerB, "Hill Giant", "Krovikan Vampire");

        setStrictChooseMode(true);
        setStopAt(2, PhaseStep.UPKEEP);
        execute();

        assertGraveyardCount(playerA, "Krovikan Vampire", 1);
        assertPermanentCount(playerA, "Hill Giant", 0);
        assertGraveyardCount(playerB, "Hill Giant", 1);
    }

    @Test
    public void test_ControlChangesBeforeEndStep_NewControllerReturnsAndSacrificesOnControlLoss() {
        // Krovikan Vampire ruling:
        // Whoever controls Krovikan Vampire when the ability triggers will return the applicable cards
        // to the battlefield under their control. It doesn't matter who controlled it at the time the
        // damage was dealt.
        // (2008-08-01)

        // At the beginning of each end step, if a creature dealt damage by this creature this turn died,
        // put that card onto the battlefield under your control. Sacrifice it when you lose control of this creature.
        addCard(Zone.BATTLEFIELD, playerA, "Krovikan Vampire"); // 3/3
        // Destroy target artifact or enchantment.
        addCard(Zone.HAND, playerA, "Disenchant"); // {1}{W}
        addCard(Zone.BATTLEFIELD, playerA, "Plains", 2);
        //
        addCard(Zone.BATTLEFIELD, playerB, "Grizzly Bears"); // 2/2
        // You control enchanted creature.
        addCard(Zone.HAND, playerB, "Control Magic"); // {2}{U}{U}
        addCard(Zone.BATTLEFIELD, playerB, "Island", 4);

        // Turn 2 (playerB's turn): playerA blocks with Krovikan Vampire, kills Grizzly Bears,
        // then playerB steals Krovikan Vampire before the end step.
        attack(2, playerB, "Grizzly Bears");
        block(2, playerA, "Krovikan Vampire", "Grizzly Bears");

        castSpell(2, PhaseStep.POSTCOMBAT_MAIN, playerB, "Control Magic", "Krovikan Vampire");

        checkPermanentCount("playerB returns Grizzly Bears at end step", 3, PhaseStep.UPKEEP, playerB, "Grizzly Bears", 1);

        // Turn 3: playerA destroys Control Magic, so playerB loses control of Krovikan Vampire and sacrifices Grizzly Bears.
        castSpell(3, PhaseStep.PRECOMBAT_MAIN, playerA, "Disenchant", "Control Magic");

        setStrictChooseMode(true);
        setStopAt(3, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        assertPermanentCount(playerA, "Krovikan Vampire", 1);
        assertPermanentCount(playerA, "Grizzly Bears", 0);
        assertPermanentCount(playerB, "Grizzly Bears", 0);
        assertGraveyardCount(playerB, "Grizzly Bears", 1);
    }

    @Test
    public void test_SecondDamagedCreatureDiesInResponseToTrigger_BothReturned() {
        // Krovikan Vampire ruling:
        // If a creature that Krovikan Vampire dealt damage to that turn dies in response to the
        // triggered ability, that creature card will be put onto the battlefield. Note that an
        // appropriate creature must have died prior to the beginning of the end step in order for the
        // ability to trigger in the first place.
        // (2008-10-01)

        // At the beginning of each end step, if a creature dealt damage by this creature this turn died,
        // put that card onto the battlefield under your control. Sacrifice it when you lose control of this creature.
        addCard(Zone.BATTLEFIELD, playerA, "Krovikan Vampire"); // 3/3
        // Destroy target creature.
        addCard(Zone.HAND, playerA, "Murder"); // {1}{B}{B}
        addCard(Zone.BATTLEFIELD, playerA, "Swamp", 3);
        //
        addCard(Zone.BATTLEFIELD, playerB, "Grizzly Bears"); // 2/2
        addCard(Zone.BATTLEFIELD, playerB, "Wall of Wood"); // 0/3
        // Destroy target creature.
        addCard(Zone.HAND, playerB, "Murder"); // {1}{B}{B}
        addCard(Zone.BATTLEFIELD, playerB, "Swamp", 3);

        attack(1, playerA, "Krovikan Vampire");
        block(1, playerB, "Grizzly Bears", "Krovikan Vampire");
        block(1, playerB, "Wall of Wood", "Krovikan Vampire");
        setChoice(playerA, "X=2"); // assign 2 lethal damage to Grizzly Bears
        setChoice(playerA, "X=1"); // assign 1 nonlethal damage to Wall of Wood

        // In response to Krovikan Vampire's end step trigger, destroy damaged Wall of Wood.
        checkStackSize("end step trigger on stack", 1, PhaseStep.END_TURN, playerA, 1);
        castSpell(1, PhaseStep.END_TURN, playerA, "Murder", "Wall of Wood");

        checkPermanentCount("Grizzly Bears returned", 2, PhaseStep.UPKEEP, playerA, "Grizzly Bears", 1);
        checkPermanentCount("Wall of Wood returned", 2, PhaseStep.UPKEEP, playerA, "Wall of Wood", 1);

        // Losing control of Krovikan Vampire sacrifices both returned creatures.
        castSpell(2, PhaseStep.PRECOMBAT_MAIN, playerB, "Murder", "Krovikan Vampire");

        setStrictChooseMode(true);
        setStopAt(2, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        assertGraveyardCount(playerA, "Krovikan Vampire", 1);
        assertPermanentCount(playerA, "Grizzly Bears", 0);
        assertPermanentCount(playerA, "Wall of Wood", 0);
        assertGraveyardCount(playerB, "Grizzly Bears", 1);
        assertGraveyardCount(playerB, "Wall of Wood", 1);
    }

    @Test
    public void test_UndamagedCreatureDied_DoesNotTrigger() {
        // At the beginning of each end step, if a creature dealt damage by this creature this turn died,
        // put that card onto the battlefield under your control. Sacrifice it when you lose control of this creature.
        addCard(Zone.BATTLEFIELD, playerA, "Krovikan Vampire"); // 3/3
        // Destroy target creature.
        addCard(Zone.HAND, playerA, "Murder"); // {1}{B}{B}
        addCard(Zone.BATTLEFIELD, playerA, "Swamp", 3);
        //
        addCard(Zone.BATTLEFIELD, playerB, "Grizzly Bears"); // 2/2

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Murder", "Grizzly Bears");

        checkStackSize("no end step trigger without damage from Krovikan Vampire", 1, PhaseStep.END_TURN, playerA, 0);

        setStrictChooseMode(true);
        setStopAt(2, PhaseStep.UPKEEP);
        execute();

        assertPermanentCount(playerA, "Grizzly Bears", 0);
        assertGraveyardCount(playerB, "Grizzly Bears", 1);
    }

    @Test
    public void test_TwoKrovikanVampires_EachTracksOnlyItsOwnDamagedCreatures() {
        // At the beginning of each end step, if a creature dealt damage by this creature this turn died,
        // put that card onto the battlefield under your control. Sacrifice it when you lose control of this creature.
        addCard(Zone.BATTLEFIELD, playerA, "Krovikan Vampire"); // 3/3
        addCard(Zone.BATTLEFIELD, playerA, "Grizzly Bears"); // 2/2
        //
        // At the beginning of each end step, if a creature dealt damage by this creature this turn died,
        // put that card onto the battlefield under your control. Sacrifice it when you lose control of this creature.
        addCard(Zone.BATTLEFIELD, playerB, "Krovikan Vampire"); // 3/3

        attack(1, playerA, "Grizzly Bears");
        block(1, playerB, "Krovikan Vampire", "Grizzly Bears");

        setStrictChooseMode(true);
        setStopAt(2, PhaseStep.UPKEEP);
        execute();

        assertPermanentCount(playerB, "Grizzly Bears", 1);
        assertPermanentCount(playerA, "Grizzly Bears", 0);
    }

    @Test
    public void test_KrovikanBlinkedAfterDealingDamage_NewObjectDoesNotTrigger() {
        // At the beginning of each end step, if a creature dealt damage by this creature this turn died,
        // put that card onto the battlefield under your control. Sacrifice it when you lose control of this creature.
        addCard(Zone.BATTLEFIELD, playerA, "Krovikan Vampire"); // 3/3
        // Equipped creature has "{T}: This creature deals 1 damage to any target." Equip {3}
        addCard(Zone.BATTLEFIELD, playerA, "Viridian Longbow");
        addCard(Zone.BATTLEFIELD, playerA, "Plains", 3); // for Equip {3}
        // Exile target creature you control, then return that card to the battlefield under your control.
        addCard(Zone.HAND, playerA, "Cloudshift"); // {W}
        addCard(Zone.BATTLEFIELD, playerA, "Plains", 1);
        // Destroy target creature.
        addCard(Zone.HAND, playerA, "Murder"); // {1}{B}{B}
        addCard(Zone.BATTLEFIELD, playerA, "Swamp", 3);
        //
        addCard(Zone.BATTLEFIELD, playerB, "Grizzly Bears"); // 2/2

        activateManaAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Add {W}", 3);
        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Equip {3}", "Krovikan Vampire");
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);

        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: This creature deals 1 damage", "Grizzly Bears");
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Cloudshift", "Krovikan Vampire");
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Murder", "Grizzly Bears");

        checkStackSize("blinked Krovikan Vampire is a new object and does not trigger", 1, PhaseStep.END_TURN, playerA, 0);

        setStrictChooseMode(true);
        setStopAt(2, PhaseStep.UPKEEP);
        execute();

        assertPermanentCount(playerA, "Grizzly Bears", 0);
        assertGraveyardCount(playerB, "Grizzly Bears", 1);
    }

    @Test
    public void test_TriggerCounteredWithStifle_DoesNotReturnOnNextEndStep() {
        // At the beginning of each end step, if a creature dealt damage by this creature this turn died,
        // put that card onto the battlefield under your control. Sacrifice it when you lose control of this creature.
        addCard(Zone.BATTLEFIELD, playerA, "Krovikan Vampire"); // 3/3
        //
        addCard(Zone.BATTLEFIELD, playerB, "Grizzly Bears"); // 2/2
        // Counter target activated or triggered ability.
        addCard(Zone.HAND, playerB, "Stifle"); // {U}
        addCard(Zone.BATTLEFIELD, playerB, "Island", 1);

        attack(1, playerA, "Krovikan Vampire");
        block(1, playerB, "Grizzly Bears", "Krovikan Vampire");

        castSpell(1, PhaseStep.END_TURN, playerB, "Stifle", "stack ability (At the beginning of each end step");

        setStrictChooseMode(true);
        setStopAt(3, PhaseStep.UPKEEP);
        execute();

        assertPermanentCount(playerA, "Grizzly Bears", 0);
        assertGraveyardCount(playerB, "Grizzly Bears", 1);
    }

    @Test
    public void test_KrovikanLeavesInResponseToTrigger_CreatureReturnsAndIsNotSacrificedLater() {
        // At the beginning of each end step, if a creature dealt damage by this creature this turn died,
        // put that card onto the battlefield under your control. Sacrifice it when you lose control of this creature.
        addCard(Zone.BATTLEFIELD, playerA, "Krovikan Vampire"); // 3/3
        // Put target creature card from a graveyard onto the battlefield under your control. You lose life equal to its mana value.
        addCard(Zone.HAND, playerA, "Reanimate"); // {B}
        addCard(Zone.BATTLEFIELD, playerA, "Swamp", 1);
        //
        addCard(Zone.BATTLEFIELD, playerB, "Grizzly Bears"); // 2/2
        // Destroy target creature.
        addCard(Zone.HAND, playerB, "Murder", 2); // {1}{B}{B} each
        addCard(Zone.BATTLEFIELD, playerB, "Swamp", 3);

        attack(1, playerA, "Krovikan Vampire");
        block(1, playerB, "Grizzly Bears", "Krovikan Vampire");

        // Kill Krovikan Vampire in response to its own end step trigger:
        // Grizzly Bears still returns, and because that Krovikan Vampire object already left the battlefield,
        // reanimating Krovikan Vampire and killing the new object must not trigger sacrifice.
        castSpell(1, PhaseStep.END_TURN, playerB, "Murder", "Krovikan Vampire");

        checkPermanentCount("returned even though Krovikan Vampire died in response", 2, PhaseStep.UPKEEP, playerA, "Grizzly Bears", 1);

        castSpell(3, PhaseStep.PRECOMBAT_MAIN, playerA, "Reanimate", "Krovikan Vampire");
        waitStackResolved(3, PhaseStep.PRECOMBAT_MAIN);

        castSpell(3, PhaseStep.PRECOMBAT_MAIN, playerB, "Murder", "Krovikan Vampire");

        setStrictChooseMode(true);
        setStopAt(3, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        assertLife(playerA, 20 - 5);
        assertGraveyardCount(playerA, "Krovikan Vampire", 1);
        assertPermanentCount(playerA, "Grizzly Bears", 1);
    }

    @Test
    public void test_ReturnedCreatureBlinkedOrStolenBeforeLoseControl_NotSacrificed() {
        // At the beginning of each end step, if a creature dealt damage by this creature this turn died,
        // put that card onto the battlefield under your control. Sacrifice it when you lose control of this creature.
        addCard(Zone.BATTLEFIELD, playerA, "Krovikan Vampire"); // 3/3
        // Deals 2 damage to any target.
        addCard(Zone.HAND, playerA, "Shock"); // {R}
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 1);
        // Exile target creature you control, then return that card to the battlefield under your control.
        addCard(Zone.HAND, playerA, "Cloudshift"); // {W}
        addCard(Zone.BATTLEFIELD, playerA, "Plains", 1);
        //
        addCard(Zone.BATTLEFIELD, playerB, "Grizzly Bears"); // 2/2
        addCard(Zone.BATTLEFIELD, playerB, "Ornithopter"); // 0/2
        // You control enchanted creature.
        addCard(Zone.HAND, playerB, "Control Magic"); // {2}{U}{U}
        addCard(Zone.BATTLEFIELD, playerB, "Island", 4);
        // Destroy target creature.
        addCard(Zone.HAND, playerB, "Murder"); // {1}{B}{B}
        addCard(Zone.BATTLEFIELD, playerB, "Swamp", 3);

        attack(1, playerA, "Krovikan Vampire");
        block(1, playerB, "Grizzly Bears", "Krovikan Vampire");
        block(1, playerB, "Ornithopter", "Krovikan Vampire");
        setChoice(playerA, "X=2"); // assign 2 lethal damage to Grizzly Bears
        setChoice(playerA, "X=1"); // assign 1 nonlethal damage to Ornithopter

        castSpell(1, PhaseStep.POSTCOMBAT_MAIN, playerA, "Shock", "Ornithopter");

        checkPermanentCount("Grizzly Bears returned", 2, PhaseStep.UPKEEP, playerA, "Grizzly Bears", 1);
        checkPermanentCount("Ornithopter returned", 2, PhaseStep.UPKEEP, playerA, "Ornithopter", 1);

        // Turn 2: blink Grizzly Bears (new object) and let opponent steal Ornithopter before killing Krovikan Vampire.
        castSpell(2, PhaseStep.UPKEEP, playerA, "Cloudshift", "Grizzly Bears");

        activateManaAbility(2, PhaseStep.PRECOMBAT_MAIN, playerB, "{T}: Add {U}", 4);
        castSpell(2, PhaseStep.PRECOMBAT_MAIN, playerB, "Control Magic", "Ornithopter");
        waitStackResolved(2, PhaseStep.PRECOMBAT_MAIN);

        castSpell(2, PhaseStep.PRECOMBAT_MAIN, playerB, "Murder", "Krovikan Vampire");

        setStrictChooseMode(true);
        setStopAt(2, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        assertGraveyardCount(playerA, "Krovikan Vampire", 1);
        assertPermanentCount(playerA, "Grizzly Bears", 1);
        assertPermanentCount(playerB, "Ornithopter", 1);
    }

    @Test
    public void test_TokenDamagedAndDied_TriggersAndAllowsInResponseCreatureReturn() {
        // At the beginning of each end step, if a creature dealt damage by this creature this turn died,
        // put that card onto the battlefield under your control. Sacrifice it when you lose control of this creature.
        addCard(Zone.BATTLEFIELD, playerA, "Krovikan Vampire"); // 3/3
        // Destroy target creature.
        addCard(Zone.HAND, playerA, "Murder"); // {1}{B}{B}
        addCard(Zone.BATTLEFIELD, playerA, "Swamp", 3);
        //
        // Create two 1/1 white Soldier creature tokens.
        addCard(Zone.HAND, playerB, "Raise the Alarm"); // {1}{W}
        addCard(Zone.BATTLEFIELD, playerB, "Plains", 2);
        addCard(Zone.BATTLEFIELD, playerB, "Wall of Wood"); // 0/3

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerB, "Raise the Alarm");

        attack(1, playerA, "Krovikan Vampire");
        block(1, playerB, "Soldier Token", "Krovikan Vampire");
        block(1, playerB, "Wall of Wood", "Krovikan Vampire");
        setChoice(playerA, "X=1"); // assign 1 lethal damage to Soldier Token
        setChoice(playerA, "X=2"); // assign 2 nonlethal damage to Wall of Wood

        // Soldier Token died, so Krovikan Vampire triggers at end step; destroy damaged Wall of Wood in response.
        checkStackSize("end step trigger on stack after token died", 1, PhaseStep.END_TURN, playerA, 1);
        castSpell(1, PhaseStep.END_TURN, playerA, "Murder", "Wall of Wood");

        setStrictChooseMode(true);
        setStopAt(2, PhaseStep.UPKEEP);
        execute();

        assertPermanentCount(playerA, "Wall of Wood", 1);
        assertPermanentCount(playerA, "Soldier Token", 0);
    }

    @Test
    public void test_AnimatedLandDamagedAndDied_ReturnsAndSacrificedWhenKrovikanLeaves() {
        // At the beginning of each end step, if a creature dealt damage by this creature this turn died,
        // put that card onto the battlefield under your control. Sacrifice it when you lose control of this creature.
        addCard(Zone.BATTLEFIELD, playerA, "Krovikan Vampire"); // 3/3
        //
        // {1}: This land becomes a 2/2 Assembly-Worker artifact creature until end of turn. It's still a land.
        addCard(Zone.BATTLEFIELD, playerB, "Mishra's Factory");
        addCard(Zone.BATTLEFIELD, playerB, "Plains", 1); // for {1}
        // Destroy target creature.
        addCard(Zone.HAND, playerB, "Murder"); // {1}{B}{B}
        addCard(Zone.BATTLEFIELD, playerB, "Swamp", 3);

        activateAbility(1, PhaseStep.BEGIN_COMBAT, playerB, "{1}: {this} becomes a 2/2");

        attack(1, playerA, "Krovikan Vampire");
        block(1, playerB, "Mishra's Factory", "Krovikan Vampire");

        checkPermanentCount("animated land returned at end step", 2, PhaseStep.UPKEEP, playerA, "Mishra's Factory", 1);

        castSpell(2, PhaseStep.PRECOMBAT_MAIN, playerB, "Murder", "Krovikan Vampire");

        setStrictChooseMode(true);
        setStopAt(2, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        assertGraveyardCount(playerA, "Krovikan Vampire", 1);
        assertPermanentCount(playerA, "Mishra's Factory", 0);
        assertGraveyardCount(playerB, "Mishra's Factory", 1);
    }

    @Test
    public void test_DamagedCreatureExiledInsteadOfDied_DoesNotTrigger() {
        // At the beginning of each end step, if a creature dealt damage by this creature this turn died,
        // put that card onto the battlefield under your control. Sacrifice it when you lose control of this creature.
        addCard(Zone.BATTLEFIELD, playerA, "Krovikan Vampire"); // 3/3
        // Equipped creature has "{T}: This creature deals 1 damage to any target." Equip {3}
        addCard(Zone.BATTLEFIELD, playerA, "Viridian Longbow");
        addCard(Zone.BATTLEFIELD, playerA, "Wastes", 3); // for Equip {3}
        // Exile target creature. Its controller gains life equal to its power.
        addCard(Zone.HAND, playerA, "Swords to Plowshares"); // {W}
        addCard(Zone.BATTLEFIELD, playerA, "Plains", 1);
        //
        addCard(Zone.BATTLEFIELD, playerB, "Grizzly Bears"); // 2/2

        activateManaAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Add {C}", 3);
        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Equip {3}", "Krovikan Vampire");
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);

        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: This creature deals 1 damage", "Grizzly Bears");
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Swords to Plowshares", "Grizzly Bears");

        checkStackSize("exiled creature did not die so no end step trigger", 1, PhaseStep.END_TURN, playerA, 0);

        setStrictChooseMode(true);
        setStopAt(2, PhaseStep.UPKEEP);
        execute();

        assertExileCount(playerB, "Grizzly Bears", 1);
        assertPermanentCount(playerA, "Grizzly Bears", 0);
        assertLife(playerB, 20 + 2);
    }

    @Test
    public void test_DamagedPlaneswalkerDied_DoesNotTrigger() {
        // At the beginning of each end step, if a creature dealt damage by this creature this turn died,
        // put that card onto the battlefield under your control. Sacrifice it when you lose control of this creature.
        addCard(Zone.BATTLEFIELD, playerA, "Krovikan Vampire"); // 3/3
        //
        addCard(Zone.BATTLEFIELD, playerB, "Tibalt, the Fiend-Blooded"); // planeswalker, 2 loyalty

        attack(1, playerA, "Krovikan Vampire", "Tibalt, the Fiend-Blooded");

        checkStackSize("planeswalker is not a creature so no end step trigger", 1, PhaseStep.END_TURN, playerA, 0);

        setStrictChooseMode(true);
        setStopAt(2, PhaseStep.UPKEEP);
        execute();

        assertGraveyardCount(playerB, "Tibalt, the Fiend-Blooded", 1);
        assertPermanentCount(playerA, "Tibalt, the Fiend-Blooded", 0);
    }

    @Test
    public void test_KrovikanStolenInResponseToTrigger_NotSacrificedOnRegain_SacrificedOnLaterLoss() {
        // At the beginning of each end step, if a creature dealt damage by this creature this turn died,
        // put that card onto the battlefield under your control. Sacrifice it when you lose control of this creature.
        addCard(Zone.BATTLEFIELD, playerA, "Krovikan Vampire"); // 3/3
        //
        addCard(Zone.BATTLEFIELD, playerB, "Grizzly Bears"); // 2/2
        // Untap target creature an opponent controls and gain control of it until end of turn.
        addCard(Zone.HAND, playerB, "Ray of Command"); // {3}{U}
        addCard(Zone.BATTLEFIELD, playerB, "Island", 4);
        // Destroy target creature.
        addCard(Zone.HAND, playerB, "Murder"); // {1}{B}{B}
        addCard(Zone.BATTLEFIELD, playerB, "Swamp", 3);

        attack(1, playerA, "Krovikan Vampire");
        block(1, playerB, "Grizzly Bears", "Krovikan Vampire");

        // In response to Krovikan Vampire's end step trigger, opponent steals Krovikan Vampire until end of turn.
        // Grizzly Bears still enters under playerA's control. At cleanup, Ray of Command ends (playerB loses
        // control and playerA regains control) - Grizzly Bears must NOT be sacrificed yet.
        activateManaAbility(1, PhaseStep.END_TURN, playerB, "{T}: Add {U}", 4);
        castSpell(1, PhaseStep.END_TURN, playerB, "Ray of Command", "Krovikan Vampire");

        checkPermanentCount("playerA regained Krovikan Vampire at turn 2 upkeep", 2, PhaseStep.UPKEEP, playerA, "Krovikan Vampire", 1);
        checkPermanentCount("Grizzly Bears survived regain of control", 2, PhaseStep.UPKEEP, playerA, "Grizzly Bears", 1);

        // Now playerA loses control of Krovikan Vampire on turn 2 -> Grizzly Bears must be sacrificed.
        castSpell(2, PhaseStep.PRECOMBAT_MAIN, playerB, "Murder", "Krovikan Vampire");

        setStrictChooseMode(true);
        setStopAt(2, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        assertGraveyardCount(playerA, "Krovikan Vampire", 1);
        assertPermanentCount(playerA, "Grizzly Bears", 0);
        assertGraveyardCount(playerB, "Grizzly Bears", 1);
    }

    @Test
    public void test_MeldedCreatureDamagedAndDied_BothHalvesReturnAndBothSacrificedWhenKrovikanLeaves() {
        // At the beginning of each end step, if a creature dealt damage by this creature this turn died,
        // put that card onto the battlefield under your control. Sacrifice it when you lose control of this creature.
        addCard(Zone.BATTLEFIELD, playerA, "Krovikan Vampire"); // 3/3
        // Equipped creature has "{T}: This creature deals 1 damage to any target." Equip {3}
        addCard(Zone.BATTLEFIELD, playerA, "Viridian Longbow");
        addCard(Zone.BATTLEFIELD, playerA, "Plains", 3); // for Equip {3}
        // Destroy target creature.
        addCard(Zone.HAND, playerA, "Murder"); // {1}{B}{B}
        addCard(Zone.BATTLEFIELD, playerA, "Swamp", 3);
        //
        // {3}{R}{R}, {T}: If you both own and control this land and a creature named Hanweir Garrison,
        // exile them, then meld them into Hanweir, the Writhing Township.
        addCard(Zone.BATTLEFIELD, playerB, "Hanweir Battlements");
        // (Melds with Hanweir Battlements.)
        addCard(Zone.BATTLEFIELD, playerB, "Hanweir Garrison"); // 2/3
        addCard(Zone.BATTLEFIELD, playerB, "Mountain", 5);
        // Destroy target creature.
        addCard(Zone.HAND, playerB, "Murder"); // {1}{B}{B}
        addCard(Zone.BATTLEFIELD, playerB, "Swamp", 3);

        activateManaAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Add {W}", 3);
        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Equip {3}", "Krovikan Vampire");

        activateAbility(2, PhaseStep.PRECOMBAT_MAIN, playerB, "{3}{R}{R}");
        setChoice(playerB, "Hanweir Garrison"); // choose permanent to meld with

        activateAbility(3, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: This creature deals 1 damage", "Hanweir, the Writhing Township");
        waitStackResolved(3, PhaseStep.PRECOMBAT_MAIN);

        castSpell(3, PhaseStep.PRECOMBAT_MAIN, playerA, "Murder", "Hanweir, the Writhing Township");
        setChoice(playerB, "Hanweir Garrison"); // order melded halves put into graveyard

        checkPermanentCount("Hanweir Garrison returned at end step", 4, PhaseStep.UPKEEP, playerA, "Hanweir Garrison", 1);
        checkPermanentCount("Hanweir Battlements returned at end step", 4, PhaseStep.UPKEEP, playerA, "Hanweir Battlements", 1);

        castSpell(4, PhaseStep.PRECOMBAT_MAIN, playerB, "Murder", "Krovikan Vampire");

        setStrictChooseMode(true);
        setStopAt(4, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        assertGraveyardCount(playerA, "Krovikan Vampire", 1);
        assertPermanentCount(playerA, "Hanweir, the Writhing Township", 0);
        assertPermanentCount(playerA, "Hanweir Garrison", 0);
        assertPermanentCount(playerA, "Hanweir Battlements", 0);
        assertGraveyardCount(playerB, "Hanweir Garrison", 1);
        assertGraveyardCount(playerB, "Hanweir Battlements", 1);
    }

    @Test
    public void test_MeldedCreatureOneHalfExiledBeforeEndStep_OtherHalfReturnsAndSacrificed() {
        // At the beginning of each end step, if a creature dealt damage by this creature this turn died,
        // put that card onto the battlefield under your control. Sacrifice it when you lose control of this creature.
        addCard(Zone.BATTLEFIELD, playerA, "Krovikan Vampire"); // 3/3
        // Equipped creature has "{T}: This creature deals 1 damage to any target." Equip {3}
        addCard(Zone.BATTLEFIELD, playerA, "Viridian Longbow");
        addCard(Zone.BATTLEFIELD, playerA, "Plains", 3); // for Equip {3}
        // Destroy target creature.
        addCard(Zone.HAND, playerA, "Murder"); // {1}{B}{B}
        addCard(Zone.BATTLEFIELD, playerA, "Swamp", 3);
        //
        // {3}{R}{R}, {T}: If you both own and control this land and a creature named Hanweir Garrison,
        // exile them, then meld them into Hanweir, the Writhing Township.
        addCard(Zone.BATTLEFIELD, playerB, "Hanweir Battlements");
        // (Melds with Hanweir Battlements.)
        addCard(Zone.BATTLEFIELD, playerB, "Hanweir Garrison"); // 2/3
        addCard(Zone.BATTLEFIELD, playerB, "Mountain", 5);
        // Exile target card from a graveyard. If it was a creature card, you gain 3 life. Otherwise, you draw a card.
        addCard(Zone.HAND, playerB, "Cling to Dust"); // {B}
        // Destroy target creature.
        addCard(Zone.HAND, playerB, "Murder"); // {1}{B}{B}
        addCard(Zone.BATTLEFIELD, playerB, "Swamp", 3);

        activateManaAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Add {W}", 3);
        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Equip {3}", "Krovikan Vampire");

        activateManaAbility(2, PhaseStep.PRECOMBAT_MAIN, playerB, "{T}: Add {R}", 5);
        activateAbility(2, PhaseStep.PRECOMBAT_MAIN, playerB, "{3}{R}{R}");
        setChoice(playerB, "Hanweir Garrison"); // choose permanent to meld with

        activateAbility(3, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: This creature deals 1 damage", "Hanweir, the Writhing Township");
        waitStackResolved(3, PhaseStep.PRECOMBAT_MAIN);

        castSpell(3, PhaseStep.PRECOMBAT_MAIN, playerA, "Murder", "Hanweir, the Writhing Township");
        setChoice(playerB, "Hanweir Garrison"); // order melded halves put into graveyard
        waitStackResolved(3, PhaseStep.PRECOMBAT_MAIN);

        castSpell(3, PhaseStep.POSTCOMBAT_MAIN, playerB, "Cling to Dust", "Hanweir Garrison");

        checkPermanentCount("Hanweir Battlements returned at end step", 4, PhaseStep.UPKEEP, playerA, "Hanweir Battlements", 1);
        checkPermanentCount("exiled Hanweir Garrison not returned", 4, PhaseStep.UPKEEP, playerA, "Hanweir Garrison", 0);

        castSpell(4, PhaseStep.PRECOMBAT_MAIN, playerB, "Murder", "Krovikan Vampire");

        setStrictChooseMode(true);
        setStopAt(4, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        assertGraveyardCount(playerA, "Krovikan Vampire", 1);
        assertExileCount(playerB, "Hanweir Garrison", 1);
        assertPermanentCount(playerA, "Hanweir Battlements", 0);
        assertGraveyardCount(playerB, "Hanweir Battlements", 1);
        assertLife(playerB, 20 + 3);
    }

    @Test
    public void test_MutatedCreatureDamagedAndDied_AllCardsReturnAndAllSacrificedWhenKrovikanLeaves() {
        // At the beginning of each end step, if a creature dealt damage by this creature this turn died,
        // put that card onto the battlefield under your control. Sacrifice it when you lose control of this creature.
        addCard(Zone.BATTLEFIELD, playerA, "Krovikan Vampire"); // 3/3
        // Equipped creature has "{T}: This creature deals 1 damage to any target." Equip {3}
        addCard(Zone.BATTLEFIELD, playerA, "Viridian Longbow");
        addCard(Zone.BATTLEFIELD, playerA, "Plains", 3); // for Equip {3}
        // Destroy target creature.
        addCard(Zone.HAND, playerA, "Murder"); // {1}{B}{B}
        addCard(Zone.BATTLEFIELD, playerA, "Swamp", 3);
        //
        addCard(Zone.BATTLEFIELD, playerB, "Grizzly Bears"); // 2/2
        // Mutate {1}{U}
        addCard(Zone.HAND, playerB, "Sea-Dasher Octopus"); // {1}{U} mutate
        addCard(Zone.BATTLEFIELD, playerB, "Island", 2);
        // Destroy target creature.
        addCard(Zone.HAND, playerB, "Murder"); // {1}{B}{B}
        addCard(Zone.BATTLEFIELD, playerB, "Swamp", 3);

        activateManaAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Add {W}", 3);
        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Equip {3}", "Krovikan Vampire");

        castSpell(2, PhaseStep.PRECOMBAT_MAIN, playerB, "Sea-Dasher Octopus using Mutate", "Grizzly Bears");
        setChoice(playerB, false); // put on top

        activateAbility(3, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: This creature deals 1 damage", "Sea-Dasher Octopus");
        waitStackResolved(3, PhaseStep.PRECOMBAT_MAIN);

        castSpell(3, PhaseStep.PRECOMBAT_MAIN, playerA, "Murder", "Sea-Dasher Octopus");

        checkPermanentCount("Sea-Dasher Octopus returned at end step", 4, PhaseStep.UPKEEP, playerA, "Sea-Dasher Octopus", 1);
        checkPermanentCount("Grizzly Bears returned at end step", 4, PhaseStep.UPKEEP, playerA, "Grizzly Bears", 1);

        castSpell(4, PhaseStep.PRECOMBAT_MAIN, playerB, "Murder", "Krovikan Vampire");

        setStrictChooseMode(true);
        setStopAt(4, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        assertGraveyardCount(playerA, "Krovikan Vampire", 1);
        assertPermanentCount(playerA, "Sea-Dasher Octopus", 0);
        assertPermanentCount(playerA, "Grizzly Bears", 0);
        assertGraveyardCount(playerB, "Sea-Dasher Octopus", 1);
        assertGraveyardCount(playerB, "Grizzly Bears", 1);
    }

    @Test
    public void test_MutatedOverTokenDamagedAndDied_MutatedCardReturnsAndSacrificedWhenKrovikanLeaves() {
        // At the beginning of each end step, if a creature dealt damage by this creature this turn died,
        // put that card onto the battlefield under your control. Sacrifice it when you lose control of this creature.
        addCard(Zone.BATTLEFIELD, playerA, "Krovikan Vampire"); // 3/3
        // Equipped creature has "{T}: This creature deals 1 damage to any target." Equip {3}
        addCard(Zone.BATTLEFIELD, playerA, "Viridian Longbow");
        addCard(Zone.BATTLEFIELD, playerA, "Plains", 3); // for Equip {3}
        // Destroy target creature.
        addCard(Zone.HAND, playerA, "Murder"); // {1}{B}{B}
        addCard(Zone.BATTLEFIELD, playerA, "Swamp", 3);
        //
        // Create a 1/1 green Squirrel creature token.
        addCard(Zone.HAND, playerB, "Chatter of the Squirrel"); // {G}
        addCard(Zone.BATTLEFIELD, playerB, "Forest", 1);
        // Mutate {1}{U}
        addCard(Zone.HAND, playerB, "Sea-Dasher Octopus"); // {1}{U} mutate
        addCard(Zone.BATTLEFIELD, playerB, "Island", 2);
        // Destroy target creature.
        addCard(Zone.HAND, playerB, "Murder"); // {1}{B}{B}
        addCard(Zone.BATTLEFIELD, playerB, "Swamp", 3);

        activateManaAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Add {W}", 3);
        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Equip {3}", "Krovikan Vampire");

        castSpell(2, PhaseStep.PRECOMBAT_MAIN, playerB, "Chatter of the Squirrel");
        waitStackResolved(2, PhaseStep.PRECOMBAT_MAIN);

        castSpell(2, PhaseStep.PRECOMBAT_MAIN, playerB, "Sea-Dasher Octopus using Mutate", "Squirrel Token");
        setChoice(playerB, false); // put on top

        activateAbility(3, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: This creature deals 1 damage", "Sea-Dasher Octopus");
        waitStackResolved(3, PhaseStep.PRECOMBAT_MAIN);

        castSpell(3, PhaseStep.PRECOMBAT_MAIN, playerA, "Murder", "Sea-Dasher Octopus");

        checkPermanentCount("Sea-Dasher Octopus returned at end step", 4, PhaseStep.UPKEEP, playerA, "Sea-Dasher Octopus", 1);

        castSpell(4, PhaseStep.PRECOMBAT_MAIN, playerB, "Murder", "Krovikan Vampire");

        setStrictChooseMode(true);
        setStopAt(4, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        assertGraveyardCount(playerA, "Krovikan Vampire", 1);
        assertPermanentCount(playerA, "Sea-Dasher Octopus", 0);
        assertPermanentCount(playerA, "Squirrel Token", 0);
        assertGraveyardCount(playerB, "Sea-Dasher Octopus", 1);
    }

    @Test
    public void test_MutatedUnderTokenDamagedAndDied_MutatedCardReturnsAndSacrificedWhenKrovikanLeaves() {
        // At the beginning of each end step, if a creature dealt damage by this creature this turn died,
        // put that card onto the battlefield under your control. Sacrifice it when you lose control of this creature.
        addCard(Zone.BATTLEFIELD, playerA, "Krovikan Vampire"); // 3/3
        // Equipped creature has "{T}: This creature deals 1 damage to any target." Equip {3}
        addCard(Zone.BATTLEFIELD, playerA, "Viridian Longbow");
        addCard(Zone.BATTLEFIELD, playerA, "Plains", 3); // for Equip {3}
        //
        // Create a 1/1 green Squirrel creature token.
        addCard(Zone.HAND, playerB, "Chatter of the Squirrel"); // {G}
        addCard(Zone.BATTLEFIELD, playerB, "Forest", 1);
        // Mutate {1}{U}
        addCard(Zone.HAND, playerB, "Sea-Dasher Octopus"); // {1}{U} mutate
        addCard(Zone.BATTLEFIELD, playerB, "Island", 2);
        // Destroy target creature.
        addCard(Zone.HAND, playerB, "Murder"); // {1}{B}{B}
        addCard(Zone.BATTLEFIELD, playerB, "Swamp", 3);

        activateManaAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Add {W}", 3);
        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Equip {3}", "Krovikan Vampire");

        castSpell(2, PhaseStep.PRECOMBAT_MAIN, playerB, "Chatter of the Squirrel");
        waitStackResolved(2, PhaseStep.PRECOMBAT_MAIN);

        castSpell(2, PhaseStep.PRECOMBAT_MAIN, playerB, "Sea-Dasher Octopus using Mutate", "Squirrel Token");
        setChoice(playerB, true); // put on bottom

        activateAbility(3, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: This creature deals 1 damage", "Squirrel Token");

        checkPermanentCount("Sea-Dasher Octopus returned at end step", 4, PhaseStep.UPKEEP, playerA, "Sea-Dasher Octopus", 1);

        castSpell(4, PhaseStep.PRECOMBAT_MAIN, playerB, "Murder", "Krovikan Vampire");

        setStrictChooseMode(true);
        setStopAt(4, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        assertGraveyardCount(playerA, "Krovikan Vampire", 1);
        assertPermanentCount(playerA, "Sea-Dasher Octopus", 0);
        assertPermanentCount(playerA, "Squirrel Token", 0);
        assertGraveyardCount(playerB, "Sea-Dasher Octopus", 1);
    }

    @Test
    @Ignore("Engine bug in PermanentImpl.doDamage: dealtDamageByThisTurn looks up attackerId without source ZCC (see backlog-zcc.md Z9)")
    public void test_KrovikanBlinkedWithDamageAbilityOnStack_NewObjectDoesNotTrigger() {
        // At the beginning of each end step, if a creature dealt damage by this creature this turn died,
        // put that card onto the battlefield under your control. Sacrifice it when you lose control of this creature.
        addCard(Zone.BATTLEFIELD, playerA, "Krovikan Vampire"); // 3/3
        // Equipped creature has "{T}: This creature deals 1 damage to any target." Equip {3}
        addCard(Zone.BATTLEFIELD, playerA, "Viridian Longbow");
        addCard(Zone.BATTLEFIELD, playerA, "Plains", 3); // for Equip {3}
        // Exile target creature you control, then return that card to the battlefield under your control.
        addCard(Zone.HAND, playerA, "Cloudshift"); // {W}
        addCard(Zone.BATTLEFIELD, playerA, "Plains", 1);
        // Destroy target creature.
        addCard(Zone.HAND, playerA, "Murder"); // {1}{B}{B}
        addCard(Zone.BATTLEFIELD, playerA, "Swamp", 3);
        //
        addCard(Zone.BATTLEFIELD, playerB, "Grizzly Bears"); // 2/2

        activateManaAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Add {W}", 3);
        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Equip {3}", "Krovikan Vampire");
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);

        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: This creature deals 1 damage", "Grizzly Bears");
        // Blink Krovikan Vampire in response while its damage ability is still on the stack.
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Cloudshift", "Krovikan Vampire");
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Murder", "Grizzly Bears");

        checkStackSize("blinked Krovikan Vampire is a new object and does not trigger", 1, PhaseStep.END_TURN, playerA, 0);

        setStrictChooseMode(true);
        setStopAt(2, PhaseStep.UPKEEP);
        execute();

        assertPermanentCount(playerA, "Grizzly Bears", 0);
        assertGraveyardCount(playerB, "Grizzly Bears", 1);
    }

    @Test
    @Ignore("Engine bug in PermanentImpl.doDamage: dealtDamageByThisTurn looks up attackerId without source ZCC (see backlog-zcc.md Z9)")
    public void test_KrovikanDiedAndReturnedWithLethalDamageAbilityOnStack_NewObjectDoesNotTrigger() {
        // At the beginning of each end step, if a creature dealt damage by this creature this turn died,
        // put that card onto the battlefield under your control. Sacrifice it when you lose control of this creature.
        addCard(Zone.BATTLEFIELD, playerA, "Krovikan Vampire"); // 3/3
        // Equipped creature has "{T}: This creature deals 1 damage to any target." Equip {3}
        addCard(Zone.BATTLEFIELD, playerA, "Viridian Longbow");
        addCard(Zone.BATTLEFIELD, playerA, "Plains", 3); // for Equip {3}
        // Until end of turn, target creature gets +2/+0 and gains
        // "When this creature dies, return it to the battlefield tapped under its owner's control."
        addCard(Zone.HAND, playerA, "Supernatural Stamina"); // {B}
        // Destroy target creature.
        addCard(Zone.HAND, playerA, "Murder"); // {1}{B}{B}
        addCard(Zone.BATTLEFIELD, playerA, "Swamp", 4);
        //
        addCard(Zone.BATTLEFIELD, playerB, "Eager Cadet"); // 1/1

        activateManaAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Add {W}", 3);
        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Equip {3}", "Krovikan Vampire");
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);

        activateManaAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Add {B}", 1);
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Supernatural Stamina", "Krovikan Vampire");
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);

        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: This creature deals 1 damage", "Eager Cadet");
        // Destroy Krovikan Vampire in response so it dies and returns as a new object before its lethal damage resolves.
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Murder", "Krovikan Vampire");

        checkStackSize("returned Krovikan Vampire is a new object and does not trigger", 1, PhaseStep.END_TURN, playerA, 0);

        setStrictChooseMode(true);
        setStopAt(2, PhaseStep.UPKEEP);
        execute();

        assertPermanentCount(playerA, "Krovikan Vampire", 1);
        assertPermanentCount(playerA, "Eager Cadet", 0);
        assertGraveyardCount(playerB, "Eager Cadet", 1);
    }
}
