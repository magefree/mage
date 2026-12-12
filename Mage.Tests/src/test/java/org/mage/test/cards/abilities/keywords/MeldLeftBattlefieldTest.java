package org.mage.test.cards.abilities.keywords;

import mage.abilities.keyword.FirstStrikeAbility;
import mage.abilities.keyword.FlyingAbility;
import mage.abilities.keyword.LifelinkAbility;
import mage.abilities.keyword.VigilanceAbility;
import mage.constants.CardType;
import mage.constants.PhaseStep;
import mage.constants.SubType;
import mage.constants.Zone;
import mage.counters.CounterType;
import org.junit.Assert;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestPlayerBase;

/**
 * 713.8. If a melded permanent leaves the battlefield, one permanent leaves the battlefield and
 * two cards are put into the appropriate zone.
 * <p>
 * 713.8c If an effect can find the new object that a melded permanent becomes as it leaves the
 * battlefield, it finds both cards. (See rule 400.7.) If that effect causes actions to be taken
 * upon those cards, the same actions are taken upon each of them.
 * <p>
 * 713.8e If an effect needs to know the number of objects that changed zones, a melded permanent
 * among those objects counts as one object that moved. If the effect needs to know the number of
 * cards that changed zones, that melded permanent counts as two cards that moved.
 * <p>
 * 731.3c If an effect can find the new object that a merged permanent becomes as it leaves the
 * battlefield, it finds all of those objects. (See rule 400.7.) If that effect causes actions to
 * be taken upon those objects, the same actions are taken upon each of them.
 *
 * @author JayDi85
 */
public class MeldLeftBattlefieldTest extends CardTestPlayerBase {

    @Test
    public void test_ExileThenReturn_MeldedPermanentReturnsUnmelded_Cloudshift() {
        // {3}{R}{R}, {T}: If you both own and control this land and a creature named Hanweir Garrison,
        // exile them, then meld them into Hanweir, the Writhing Township.
        addCard(Zone.BATTLEFIELD, playerA, "Hanweir Battlements");
        // (Melds with Hanweir Battlements.)
        addCard(Zone.BATTLEFIELD, playerA, "Hanweir Garrison");
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 5);
        addCard(Zone.BATTLEFIELD, playerA, "Plains", 1);
        // Exile target creature you control, then return that card to the battlefield under your control.
        addCard(Zone.HAND, playerA, "Cloudshift"); // {W}

        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{3}{R}{R}");
        setChoice(playerA, "Hanweir Garrison"); // choose permanent to meld with

        castSpell(3, PhaseStep.PRECOMBAT_MAIN, playerA, "Cloudshift", "Hanweir, the Writhing Township");

        setStrictChooseMode(true);
        setStopAt(3, PhaseStep.BEGIN_COMBAT);
        execute();

        assertPermanentCount(playerA, "Hanweir, the Writhing Township", 0);
        assertPermanentCount(playerA, "Hanweir Garrison", 1);
        assertPermanentCount(playerA, "Hanweir Battlements", 1);
        assertExileCount(playerA, 0);
    }

    @Test
    public void test_ExileThenReturnWithCounter_MeldedPermanentBothHalvesGetCounter_PlanarIncision() {
        // {3}{R}{R}, {T}: If you both own and control this land and a creature named Hanweir Garrison,
        // exile them, then meld them into Hanweir, the Writhing Township.
        addCard(Zone.BATTLEFIELD, playerA, "Hanweir Battlements");
        // (Melds with Hanweir Battlements.)
        addCard(Zone.BATTLEFIELD, playerA, "Hanweir Garrison");
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 5);
        addCard(Zone.BATTLEFIELD, playerA, "Island", 2);
        // Exile target artifact or creature, then return it to the battlefield under its owner's control with a +1/+1 counter on it.
        addCard(Zone.HAND, playerA, "Planar Incision"); // {1}{U}

        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{3}{R}{R}");
        setChoice(playerA, "Hanweir Garrison"); // choose permanent to meld with

        castSpell(3, PhaseStep.PRECOMBAT_MAIN, playerA, "Planar Incision", "Hanweir, the Writhing Township");

        setStrictChooseMode(true);
        setStopAt(3, PhaseStep.BEGIN_COMBAT);
        execute();

        assertPermanentCount(playerA, "Hanweir, the Writhing Township", 0);
        assertPermanentCount(playerA, "Hanweir Garrison", 1);
        assertPermanentCount(playerA, "Hanweir Battlements", 1);
        assertCounterCount(playerA, "Hanweir Garrison", CounterType.P1P1, 1);
        assertCounterCount(playerA, "Hanweir Battlements", CounterType.P1P1, 1);
    }

    @Test
    public void test_DelayedBlink_MeldedPermanentReturnsUnmelded_Flickerwisp() {
        // {3}{R}{R}, {T}: If you both own and control this land and a creature named Hanweir Garrison,
        // exile them, then meld them into Hanweir, the Writhing Township.
        addCard(Zone.BATTLEFIELD, playerA, "Hanweir Battlements");
        // (Melds with Hanweir Battlements.)
        addCard(Zone.BATTLEFIELD, playerA, "Hanweir Garrison");
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 5);
        addCard(Zone.BATTLEFIELD, playerA, "Plains", 3);
        // When this creature enters, exile another target permanent. Return that card to the battlefield
        // under its owner's control at the beginning of the next end step.
        addCard(Zone.HAND, playerA, "Flickerwisp"); // {1}{W}{W}

        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{3}{R}{R}");
        setChoice(playerA, "Hanweir Garrison"); // choose permanent to meld with

        castSpell(3, PhaseStep.PRECOMBAT_MAIN, playerA, "Flickerwisp");
        addTarget(playerA, "Hanweir, the Writhing Township");

        setStrictChooseMode(true);
        setStopAt(4, PhaseStep.UPKEEP);
        execute();

        assertPermanentCount(playerA, "Hanweir, the Writhing Township", 0);
        assertPermanentCount(playerA, "Hanweir Garrison", 1);
        assertPermanentCount(playerA, "Hanweir Battlements", 1);
        assertExileCount(playerA, 0);
    }

    @Test
    public void test_DelayedBlinkOneHalfLeavesExile_OnlyRemainingHalfReturns_Flickerwisp() {
        // {3}{R}{R}, {T}: If you both own and control this land and a creature named Hanweir Garrison,
        // exile them, then meld them into Hanweir, the Writhing Township.
        addCard(Zone.BATTLEFIELD, playerA, "Hanweir Battlements");
        // (Melds with Hanweir Battlements.)
        addCard(Zone.BATTLEFIELD, playerA, "Hanweir Garrison");
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 5);
        addCard(Zone.BATTLEFIELD, playerA, "Plains", 3);
        // When this creature enters, exile another target permanent. Return that card to the battlefield
        // under its owner's control at the beginning of the next end step.
        addCard(Zone.HAND, playerA, "Flickerwisp"); // {1}{W}{W}
        addCard(Zone.BATTLEFIELD, playerB, "Plains", 1);
        // Put target face-up exiled card into its owner's graveyard.
        addCard(Zone.HAND, playerB, "Pull from Eternity"); // {W}

        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{3}{R}{R}");
        setChoice(playerA, "Hanweir Garrison"); // choose permanent to meld with

        castSpell(3, PhaseStep.PRECOMBAT_MAIN, playerA, "Flickerwisp");
        addTarget(playerA, "Hanweir, the Writhing Township");
        waitStackResolved(3, PhaseStep.PRECOMBAT_MAIN);

        castSpell(3, PhaseStep.POSTCOMBAT_MAIN, playerB, "Pull from Eternity", "Hanweir Garrison");

        setStrictChooseMode(true);
        setStopAt(4, PhaseStep.UPKEEP);
        execute();

        assertPermanentCount(playerA, "Hanweir, the Writhing Township", 0);
        assertPermanentCount(playerA, "Hanweir Garrison", 0);
        assertGraveyardCount(playerA, "Hanweir Garrison", 1);
        assertPermanentCount(playerA, "Hanweir Battlements", 1);
        assertExileCount(playerA, 0);
    }

    @Test
    public void test_DelayedBlinkWithCounter_MeldedPermanentBothHalvesGetCounters_OtherworldlyJourney() {
        // {3}{R}{R}, {T}: If you both own and control this land and a creature named Hanweir Garrison,
        // exile them, then meld them into Hanweir, the Writhing Township.
        addCard(Zone.BATTLEFIELD, playerA, "Hanweir Battlements");
        // (Melds with Hanweir Battlements.)
        addCard(Zone.BATTLEFIELD, playerA, "Hanweir Garrison");
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 5);
        addCard(Zone.BATTLEFIELD, playerA, "Plains", 2);
        // Exile target creature. At the beginning of the next end step, return that card to the battlefield
        // under its owner's control with a +1/+1 counter on it.
        addCard(Zone.HAND, playerA, "Otherworldly Journey"); // {1}{W}

        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{3}{R}{R}");
        setChoice(playerA, "Hanweir Garrison"); // choose permanent to meld with

        castSpell(3, PhaseStep.PRECOMBAT_MAIN, playerA, "Otherworldly Journey", "Hanweir, the Writhing Township");

        setStrictChooseMode(true);
        setStopAt(4, PhaseStep.UPKEEP);
        execute();

        assertPermanentCount(playerA, "Hanweir, the Writhing Township", 0);
        assertPermanentCount(playerA, "Hanweir Garrison", 1);
        assertPermanentCount(playerA, "Hanweir Battlements", 1);
        assertCounterCount(playerA, "Hanweir Garrison", CounterType.P1P1, 1);
        assertCounterCount(playerA, "Hanweir Battlements", CounterType.P1P1, 1);
    }

    @Test
    public void test_Undying_MeldedPermanentBothHalvesReturnWithCounters_UndyingEvil() {
        // {3}{R}{R}, {T}: If you both own and control this land and a creature named Hanweir Garrison,
        // exile them, then meld them into Hanweir, the Writhing Township.
        addCard(Zone.BATTLEFIELD, playerA, "Hanweir Battlements");
        // (Melds with Hanweir Battlements.)
        addCard(Zone.BATTLEFIELD, playerA, "Hanweir Garrison");
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 5);
        addCard(Zone.BATTLEFIELD, playerA, "Swamp", 4);
        // Target creature gains undying until end of turn.
        addCard(Zone.HAND, playerA, "Undying Evil"); // {B}
        // Destroy target creature.
        addCard(Zone.HAND, playerA, "Murder"); // {1}{B}{B}

        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{3}{R}{R}");
        setChoice(playerA, "Hanweir Garrison"); // choose permanent to meld with

        castSpell(3, PhaseStep.PRECOMBAT_MAIN, playerA, "Undying Evil", "Hanweir, the Writhing Township");
        waitStackResolved(3, PhaseStep.PRECOMBAT_MAIN);
        castSpell(3, PhaseStep.PRECOMBAT_MAIN, playerA, "Murder", "Hanweir, the Writhing Township");
        setChoice(playerA, "Hanweir Garrison"); // order in graveyard (713.8a)

        setStrictChooseMode(true);
        setStopAt(3, PhaseStep.BEGIN_COMBAT);
        execute();

        assertPermanentCount(playerA, "Hanweir, the Writhing Township", 0);
        assertPermanentCount(playerA, "Hanweir Garrison", 1);
        assertPermanentCount(playerA, "Hanweir Battlements", 1);
        assertCounterCount(playerA, "Hanweir Garrison", CounterType.P1P1, 1);
        assertCounterCount(playerA, "Hanweir Battlements", CounterType.P1P1, 1);
    }

    @Test
    public void test_Persist_MeldedPermanentBothHalvesReturnWithCounters_CauldronOfSouls() {
        // {3}{R}{R}, {T}: If you both own and control this land and a creature named Hanweir Garrison,
        // exile them, then meld them into Hanweir, the Writhing Township.
        addCard(Zone.BATTLEFIELD, playerA, "Hanweir Battlements");
        // (Melds with Hanweir Battlements.)
        addCard(Zone.BATTLEFIELD, playerA, "Hanweir Garrison");
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 5);
        // {T}: Choose any number of target creatures. Each of those creatures gains persist until end of turn.
        addCard(Zone.BATTLEFIELD, playerA, "Cauldron of Souls");
        addCard(Zone.BATTLEFIELD, playerA, "Swamp", 3);
        // Destroy target creature.
        addCard(Zone.HAND, playerA, "Murder"); // {1}{B}{B}

        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{3}{R}{R}");
        setChoice(playerA, "Hanweir Garrison"); // choose permanent to meld with

        activateAbility(3, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Choose any number", "Hanweir, the Writhing Township");
        waitStackResolved(3, PhaseStep.PRECOMBAT_MAIN);
        castSpell(3, PhaseStep.PRECOMBAT_MAIN, playerA, "Murder", "Hanweir, the Writhing Township");
        setChoice(playerA, "Hanweir Garrison"); // order in graveyard (713.8a)

        setStrictChooseMode(true);
        setStopAt(3, PhaseStep.BEGIN_COMBAT);
        execute();

        assertPermanentCount(playerA, "Hanweir, the Writhing Township", 0);
        assertPermanentCount(playerA, "Hanweir Garrison", 1);
        assertPermanentCount(playerA, "Hanweir Battlements", 1);
        assertCounterCount(playerA, "Hanweir Garrison", CounterType.M1M1, 1);
        assertCounterCount(playerA, "Hanweir Battlements", CounterType.M1M1, 1);
    }

    @Test
    public void test_DiesReturnWithFlyingCounter_MeldedPermanentBothHalvesGetCounter_LuminousBroodmoth() {
        // {3}{R}{R}, {T}: If you both own and control this land and a creature named Hanweir Garrison,
        // exile them, then meld them into Hanweir, the Writhing Township.
        addCard(Zone.BATTLEFIELD, playerA, "Hanweir Battlements");
        // (Melds with Hanweir Battlements.)
        addCard(Zone.BATTLEFIELD, playerA, "Hanweir Garrison");
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 5);
        // Whenever a creature you control without flying dies, return it to the battlefield under its owner's
        // control with a flying counter on it.
        addCard(Zone.BATTLEFIELD, playerA, "Luminous Broodmoth");
        addCard(Zone.BATTLEFIELD, playerA, "Swamp", 3);
        // Destroy target creature.
        addCard(Zone.HAND, playerA, "Murder"); // {1}{B}{B}

        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{3}{R}{R}");
        setChoice(playerA, "Hanweir Garrison"); // choose permanent to meld with

        castSpell(3, PhaseStep.PRECOMBAT_MAIN, playerA, "Murder", "Hanweir, the Writhing Township");
        setChoice(playerA, "Hanweir Garrison"); // order in graveyard (713.8a)

        setStrictChooseMode(true);
        setStopAt(3, PhaseStep.BEGIN_COMBAT);
        execute();

        assertPermanentCount(playerA, "Hanweir, the Writhing Township", 0);
        assertPermanentCount(playerA, "Hanweir Garrison", 1);
        assertPermanentCount(playerA, "Hanweir Battlements", 1);
        assertCounterCount(playerA, "Hanweir Garrison", CounterType.FLYING, 1);
        assertCounterCount(playerA, "Hanweir Battlements", CounterType.FLYING, 1);
    }

    @Test
    public void test_DiesReturnWithRole_MeldedPermanentBothHalvesGetWickedRole_NotDeadAfterAll() {
        // {3}{R}{R}, {T}: If you both own and control this land and a creature named Hanweir Garrison,
        // exile them, then meld them into Hanweir, the Writhing Township.
        addCard(Zone.BATTLEFIELD, playerA, "Hanweir Battlements");
        // (Melds with Hanweir Battlements.)
        addCard(Zone.BATTLEFIELD, playerA, "Hanweir Garrison");
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 5);
        addCard(Zone.BATTLEFIELD, playerA, "Swamp", 4);
        // Until end of turn, target creature you control gains "When this creature dies, return it to the
        // battlefield tapped under its owner's control, then create a Wicked Role token attached to it."
        addCard(Zone.HAND, playerA, "Not Dead After All"); // {B}
        // Destroy target creature.
        addCard(Zone.HAND, playerA, "Murder"); // {1}{B}{B}

        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{3}{R}{R}");
        setChoice(playerA, "Hanweir Garrison"); // choose permanent to meld with

        castSpell(3, PhaseStep.PRECOMBAT_MAIN, playerA, "Not Dead After All", "Hanweir, the Writhing Township");
        waitStackResolved(3, PhaseStep.PRECOMBAT_MAIN);
        castSpell(3, PhaseStep.PRECOMBAT_MAIN, playerA, "Murder", "Hanweir, the Writhing Township");
        setChoice(playerA, "Hanweir Garrison"); // order in graveyard (713.8a)

        setStrictChooseMode(true);
        setStopAt(3, PhaseStep.BEGIN_COMBAT);
        execute();

        assertPermanentCount(playerA, "Hanweir, the Writhing Township", 0);
        assertPermanentCount(playerA, "Hanweir Garrison", 1);
        assertPermanentCount(playerA, "Hanweir Battlements", 1);
        assertTapped("Hanweir Garrison", true);
        assertTapped("Hanweir Battlements", true);
        // Wicked Role attached to Hanweir Garrison survives; the one attached to Hanweir Battlements (noncreature)
        // goes to the graveyard as a state-based action and causes each opponent to lose 1 life.
        assertPermanentCount(playerA, "Wicked", 1);
        assertPowerToughness(playerA, "Hanweir Garrison", 2 + 1, 3 + 1);
        assertLife(playerB, 20 - 1);
    }

    @Test
    public void test_DiesReturnSuspected_MeldedPermanentBothHalvesSuspected_PresumedDead() {
        // At the beginning of your end step, if you both own and control Gisela and a creature named
        // Bruna, the Fading Light, exile them, then meld them into Brisela, Voice of Nightmares.
        addCard(Zone.BATTLEFIELD, playerA, "Gisela, the Broken Blade");
        // (Melds with Gisela, the Broken Blade.)
        addCard(Zone.BATTLEFIELD, playerA, "Bruna, the Fading Light");
        addCard(Zone.BATTLEFIELD, playerA, "Swamp", 5);
        // Until end of turn, target creature gets +2/+0 and gains "When this creature dies, return it to
        // the battlefield under its owner's control and suspect it."
        addCard(Zone.HAND, playerA, "Presumed Dead"); // {1}{B}
        // Destroy target creature.
        addCard(Zone.HAND, playerA, "Murder"); // {1}{B}{B}

        // Turn 1 end step: Gisela + Bruna meld into Brisela
        setChoice(playerA, "Bruna, the Fading Light");

        castSpell(3, PhaseStep.PRECOMBAT_MAIN, playerA, "Presumed Dead", "Brisela, Voice of Nightmares");
        waitStackResolved(3, PhaseStep.PRECOMBAT_MAIN);
        castSpell(3, PhaseStep.PRECOMBAT_MAIN, playerA, "Murder", "Brisela, Voice of Nightmares");
        setChoice(playerA, "Bruna, the Fading Light"); // order in graveyard (713.8a)

        setStrictChooseMode(true);
        setStopAt(3, PhaseStep.BEGIN_COMBAT);
        execute();

        assertPermanentCount(playerA, "Brisela, Voice of Nightmares", 0);
        assertPermanentCount(playerA, "Bruna, the Fading Light", 1);
        assertPermanentCount(playerA, "Gisela, the Broken Blade", 1);
        Assert.assertTrue("Bruna should be suspected", getPermanent("Bruna, the Fading Light", playerA).isSuspected());
        Assert.assertTrue("Gisela should be suspected", getPermanent("Gisela, the Broken Blade", playerA).isSuspected());
    }

    @Test
    public void test_SacrificeReturnWithCounters_MeldedPermanentBothHalvesGetCounters_HeartShapedHerb() {
        // {3}{R}{R}, {T}: If you both own and control this land and a creature named Hanweir Garrison,
        // exile them, then meld them into Hanweir, the Writhing Township.
        addCard(Zone.BATTLEFIELD, playerA, "Hanweir Battlements");
        // (Melds with Hanweir Battlements.)
        addCard(Zone.BATTLEFIELD, playerA, "Hanweir Garrison");
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 5);
        // {2}, {T}, Sacrifice this artifact: You may sacrifice a creature. If you do, return that card
        // to the battlefield under its owner's control with three +1/+1 counters on it and you become the monarch.
        addCard(Zone.BATTLEFIELD, playerA, "Heart-Shaped Herb");

        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{3}{R}{R}");
        setChoice(playerA, "Hanweir Garrison"); // choose permanent to meld with

        activateAbility(3, PhaseStep.PRECOMBAT_MAIN, playerA, "{2}, {T}, Sacrifice");
        setChoice(playerA, true); // yes, sacrifice a creature
        setChoice(playerA, "Hanweir, the Writhing Township"); // choose creature to sacrifice
        setChoice(playerA, "Hanweir Garrison"); // order in graveyard (713.8a)

        setStrictChooseMode(true);
        setStopAt(3, PhaseStep.BEGIN_COMBAT);
        execute();

        assertPermanentCount(playerA, "Hanweir, the Writhing Township", 0);
        assertPermanentCount(playerA, "Hanweir Garrison", 1);
        assertPermanentCount(playerA, "Hanweir Battlements", 1);
        assertCounterCount(playerA, "Hanweir Garrison", CounterType.P1P1, 3);
        assertCounterCount(playerA, "Hanweir Battlements", CounterType.P1P1, 3);
    }

    @Test
    public void test_DestroyReturnAndSacrifice_MeldedBothCreaturesSacrificed_ComeBackWrong() {
        // At the beginning of combat on your turn, if you both own and control this creature and a creature
        // named Midnight Scavengers, exile them, then meld them into Chittering Host.
        addCard(Zone.BATTLEFIELD, playerA, "Graf Rats");
        // (Melds with Graf Rats.)
        addCard(Zone.BATTLEFIELD, playerA, "Midnight Scavengers");
        addCard(Zone.BATTLEFIELD, playerB, "Swamp", 3);
        // Destroy target creature. If a creature card is put into a graveyard this way, return it to the
        // battlefield under your control. Sacrifice it at the beginning of your next end step.
        addCard(Zone.HAND, playerB, "Come Back Wrong"); // {2}{B}

        // Turn 1 beginning of combat: Graf Rats + Midnight Scavengers meld into Chittering Host
        setChoice(playerA, "Midnight Scavengers");

        castSpell(2, PhaseStep.PRECOMBAT_MAIN, playerB, "Come Back Wrong", "Chittering Host");
        setChoice(playerA, "Graf Rats"); // order in graveyard (713.8a)
        setChoice(playerB, "At the beginning of your next end step"); // stack both sacrifice triggers at Turn 2 end step

        setStrictChooseMode(true);
        setStopAt(3, PhaseStep.UPKEEP);
        execute();

        assertPermanentCount(playerB, "Chittering Host", 0);
        assertPermanentCount(playerB, "Graf Rats", 0);
        assertPermanentCount(playerB, "Midnight Scavengers", 0);
        assertGraveyardCount(playerA, "Graf Rats", 1);
        assertGraveyardCount(playerA, "Midnight Scavengers", 1);
    }

    @Test
    public void test_DestroyReturnCreatureOnly_MeldedCreatureAndLandHalf_ComeBackWrong() {
        // {3}{R}{R}, {T}: If you both own and control this land and a creature named Hanweir Garrison,
        // exile them, then meld them into Hanweir, the Writhing Township.
        addCard(Zone.BATTLEFIELD, playerA, "Hanweir Battlements");
        // (Melds with Hanweir Battlements.)
        addCard(Zone.BATTLEFIELD, playerA, "Hanweir Garrison");
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 5);
        addCard(Zone.BATTLEFIELD, playerB, "Swamp", 3);
        // Destroy target creature. If a creature card is put into a graveyard this way, return it to the
        // battlefield under your control. Sacrifice it at the beginning of your next end step.
        addCard(Zone.HAND, playerB, "Come Back Wrong"); // {2}{B}

        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{3}{R}{R}");
        setChoice(playerA, "Hanweir Garrison"); // choose permanent to meld with

        castSpell(2, PhaseStep.PRECOMBAT_MAIN, playerB, "Come Back Wrong", "Hanweir, the Writhing Township");
        setChoice(playerA, "Hanweir Garrison"); // order in graveyard (713.8a)

        setStrictChooseMode(true);
        setStopAt(2, PhaseStep.BEGIN_COMBAT);
        execute();

        // Only Hanweir Garrison is a creature card in the graveyard; Hanweir Battlements is a land card and stays in graveyard
        assertPermanentCount(playerB, "Hanweir, the Writhing Township", 0);
        assertPermanentCount(playerB, "Hanweir Garrison", 1);
        assertPermanentCount(playerB, "Hanweir Battlements", 0);
        assertGraveyardCount(playerA, "Hanweir Battlements", 1);
    }

    @Test
    public void test_DiesAuraReturn_MeldedPermanentBothHalvesReturnUnmelded_KayasGhostform() {
        // {3}{R}{R}, {T}: If you both own and control this land and a creature named Hanweir Garrison,
        // exile them, then meld them into Hanweir, the Writhing Township.
        addCard(Zone.BATTLEFIELD, playerA, "Hanweir Battlements");
        // (Melds with Hanweir Battlements.)
        addCard(Zone.BATTLEFIELD, playerA, "Hanweir Garrison");
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 5);
        addCard(Zone.BATTLEFIELD, playerA, "Swamp", 4);
        // Enchant creature or planeswalker you control.
        // When enchanted permanent dies or is put into exile, return that card to the battlefield under your control.
        addCard(Zone.HAND, playerA, "Kaya's Ghostform"); // {B}
        // Destroy target creature.
        addCard(Zone.HAND, playerA, "Murder"); // {1}{B}{B}

        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{3}{R}{R}");
        setChoice(playerA, "Hanweir Garrison"); // choose permanent to meld with

        castSpell(3, PhaseStep.PRECOMBAT_MAIN, playerA, "Kaya's Ghostform", "Hanweir, the Writhing Township");
        waitStackResolved(3, PhaseStep.PRECOMBAT_MAIN);
        castSpell(3, PhaseStep.PRECOMBAT_MAIN, playerA, "Murder", "Hanweir, the Writhing Township");
        setChoice(playerA, "Hanweir Garrison"); // order in graveyard (713.8a)

        setStrictChooseMode(true);
        setStopAt(3, PhaseStep.BEGIN_COMBAT);
        execute();

        assertPermanentCount(playerA, "Hanweir, the Writhing Township", 0);
        assertPermanentCount(playerA, "Hanweir Garrison", 1);
        assertPermanentCount(playerA, "Hanweir Battlements", 1);
    }

    @Test
    public void test_ExileWithHitCounters_MeldedPermanentCountsAsTwoExiledCards_EtrataTheSilencer() {
        // {3}{R}{R}, {T}: If you both own and control this land and a creature named Hanweir Garrison,
        // exile them, then meld them into Hanweir, the Writhing Township.
        addCard(Zone.BATTLEFIELD, playerA, "Hanweir Battlements");
        // (Melds with Hanweir Battlements.)
        addCard(Zone.BATTLEFIELD, playerA, "Hanweir Garrison");
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 5);
        // Etrata can't be blocked.
        // Whenever Etrata deals combat damage to a player, exile target creature that player controls and put
        // a hit counter on that card. That player loses the game if they own three or more exiled cards with
        // hit counters on them. Etrata's owner shuffles Etrata into their library.
        addCard(Zone.BATTLEFIELD, playerB, "Etrata, the Silencer");

        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{3}{R}{R}");
        setChoice(playerA, "Hanweir Garrison"); // choose permanent to meld with

        attack(2, playerB, "Etrata, the Silencer", playerA);
        addTarget(playerB, "Hanweir, the Writhing Township");

        setStrictChooseMode(true);
        setStopAt(2, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        assertPermanentCount(playerA, "Hanweir, the Writhing Township", 0);
        assertExileCount(playerA, "Hanweir Garrison", 1);
        assertExileCount(playerA, "Hanweir Battlements", 1);
        long hitCards = currentGame.getExile().getCardsOwned(currentGame, playerA.getId())
                .stream()
                .filter(c -> c.getCounters(currentGame).getCount(CounterType.HIT) > 0)
                .count();
        Assert.assertEquals("Both exiled meld halves must have a hit counter", 2L, hitCards);
    }

    @Test
    public void test_ImprintOnDeath_MeldedPermanentImprintsBothHalves_MimicVat() {
        // {3}{R}{R}, {T}: If you both own and control this land and a creature named Hanweir Garrison,
        // exile them, then meld them into Hanweir, the Writhing Township.
        addCard(Zone.BATTLEFIELD, playerA, "Hanweir Battlements");
        // (Melds with Hanweir Battlements.)
        addCard(Zone.BATTLEFIELD, playerA, "Hanweir Garrison");
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 5);
        // Imprint - Whenever a nontoken creature dies, you may exile that card. If you do, return each other card exiled with this artifact to its owner's graveyard.
        // {3}, {T}: Create a token that's a copy of a card exiled with this artifact. It gains haste. Exile it at the beginning of the next end step.
        addCard(Zone.BATTLEFIELD, playerA, "Mimic Vat");
        addCard(Zone.BATTLEFIELD, playerA, "Swamp", 3);
        // Destroy target creature.
        addCard(Zone.HAND, playerA, "Murder"); // {1}{B}{B}

        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{3}{R}{R}");
        setChoice(playerA, "Hanweir Garrison"); // choose permanent to meld with

        castSpell(3, PhaseStep.PRECOMBAT_MAIN, playerA, "Murder", "Hanweir, the Writhing Township");
        setChoice(playerA, "Hanweir Garrison"); // order in graveyard (713.8a)
        setChoice(playerA, true); // yes, exile with Mimic Vat
        waitStackResolved(3, PhaseStep.PRECOMBAT_MAIN);

        // Mimic Vat:
        // If a melded permanent dies and triggers Mimic Vat's triggered ability, both of its component cards are exiled.
        // As Mimic Vat's second ability resolves, its controller chooses one of those cards to make a token copy of.
        // (2016-07-13)
        activateAbility(3, PhaseStep.PRECOMBAT_MAIN, playerA, "{3}, {T}: Create a token");
        addTarget(playerA, "Hanweir Garrison");

        setStrictChooseMode(true);
        setStopAt(3, PhaseStep.BEGIN_COMBAT);
        execute();

        assertExileCount(playerA, "Hanweir Garrison", 1);
        assertExileCount(playerA, "Hanweir Battlements", 1);
        assertPermanentCount(playerA, "Hanweir, the Writhing Township", 0);
        assertPermanentCount(playerA, "Hanweir Garrison", 1);
    }

    @Test
    public void test_ExileAndDraft_MeldedPermanentDraftedAsTwoSeparateCards_ThievesAuction() {
        // {3}{R}{R}, {T}: If you both own and control this land and a creature named Hanweir Garrison,
        // exile them, then meld them into Hanweir, the Writhing Township.
        addCard(Zone.BATTLEFIELD, playerA, "Hanweir Battlements");
        // (Melds with Hanweir Battlements.)
        addCard(Zone.BATTLEFIELD, playerA, "Hanweir Garrison");
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 5);
        addCard(Zone.BATTLEFIELD, playerB, "Mountain", 7);
        // Exile all nontoken permanents. Starting with you, each player chooses one of the exiled cards
        // and puts it onto the battlefield tapped under their control. Repeat this process until all cards
        // exiled this way have been chosen.
        addCard(Zone.HAND, playerB, "Thieves' Auction"); // {4}{R}{R}{R}

        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{3}{R}{R}");
        setChoice(playerA, "Hanweir Garrison"); // choose permanent to meld with

        // Turn 2: Player B casts Thieves' Auction; exile has 12 Mountains + Hanweir Garrison + Hanweir Battlements = 14 cards
        castSpell(2, PhaseStep.PRECOMBAT_MAIN, playerB, "Thieves' Auction");
        setChoice(playerB, "Hanweir Garrison");
        setChoice(playerA, "Hanweir Battlements");
        for (int i = 0; i < 6; i++) {
            setChoice(playerB, "Mountain");
            setChoice(playerA, "Mountain");
        }

        setStrictChooseMode(true);
        setStopAt(2, PhaseStep.BEGIN_COMBAT);
        execute();

        assertPermanentCount(playerA, "Hanweir, the Writhing Township", 0);
        assertPermanentCount(playerB, "Hanweir, the Writhing Township", 0);
        assertPermanentCount(playerB, "Hanweir Garrison", 1);
        assertPermanentCount(playerA, "Hanweir Battlements", 1);
    }

    @Test
    public void test_ExileLandsRedistribute_MeldedLandCountsAsTwoCards_Gerrymandering() {
        // {3}{R}{R}, {T}: If you both own and control this land and a creature named Hanweir Garrison,
        // exile them, then meld them into Hanweir, the Writhing Township.
        addCard(Zone.BATTLEFIELD, playerA, "Hanweir Battlements");
        // (Melds with Hanweir Battlements.)
        addCard(Zone.BATTLEFIELD, playerA, "Hanweir Garrison");
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 5);
        // Enchant permanent; Enchanted permanent is a colorless Forest land.
        addCard(Zone.HAND, playerB, "Song of the Dryads"); // {2}{G}
        // Exile all lands. Give each player a number of those cards chosen at random equal to the number of
        // those cards the player controlled. Each player returns those cards to the battlefield under their control.
        addCard(Zone.HAND, playerB, "Gerrymandering"); // {2}{G}
        addCard(Zone.BATTLEFIELD, playerB, "Forest", 6);

        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{3}{R}{R}");
        setChoice(playerA, "Hanweir Garrison"); // choose permanent to meld with

        // Turn 2: turn Hanweir, the Writhing Township into a Forest land, then cast Gerrymandering
        // Player A controls 5 Mountains + 1 melded land (2 cards) = 7 land cards; Player B controls 6 Forests = 6 land cards
        castSpell(2, PhaseStep.PRECOMBAT_MAIN, playerB, "Song of the Dryads", "Hanweir, the Writhing Township");
        waitStackResolved(2, PhaseStep.PRECOMBAT_MAIN);
        castSpell(2, PhaseStep.PRECOMBAT_MAIN, playerB, "Gerrymandering");

        setStrictChooseMode(true);
        setStopAt(2, PhaseStep.BEGIN_COMBAT);
        execute();

        // Hanweir, the Writhing Township must NOT return melded; total returned lands = 7 (A) + 6 (B) = 13
        assertPermanentCount(playerA, "Hanweir, the Writhing Township", 0);
        assertPermanentCount(playerB, "Hanweir, the Writhing Township", 0);
        Assert.assertEquals("Hanweir Garrison must be on the battlefield", 1,
                currentGame.getBattlefield().getAllActivePermanents().stream().filter(p -> p.getName().equals("Hanweir Garrison")).count());
        Assert.assertEquals("Hanweir Battlements must be on the battlefield", 1,
                currentGame.getBattlefield().getAllActivePermanents().stream().filter(p -> p.getName().equals("Hanweir Battlements")).count());
        assertPermanentCount(playerA, 7);
        assertPermanentCount(playerB, 6);
        assertExileCount(playerA, 0);
        assertExileCount(playerB, 0);
    }

    @Test
    public void test_DiesExileAndCopy_MeldedPermanentCreatesCopyOfMeldedFace_NightmareShepherd() {
        // {3}{R}{R}, {T}: If you both own and control this land and a creature named Hanweir Garrison,
        // exile them, then meld them into Hanweir, the Writhing Township.
        addCard(Zone.BATTLEFIELD, playerA, "Hanweir Battlements");
        // (Melds with Hanweir Battlements.)
        addCard(Zone.BATTLEFIELD, playerA, "Hanweir Garrison");
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 5);
        // Whenever another nontoken creature you control dies, you may exile it. If you do, create a token
        // that's a copy of that creature, except it's 1/1 and it's a Nightmare in addition to its other types.
        addCard(Zone.BATTLEFIELD, playerA, "Nightmare Shepherd");
        addCard(Zone.BATTLEFIELD, playerA, "Swamp", 3);
        // Destroy target creature.
        addCard(Zone.HAND, playerA, "Murder"); // {1}{B}{B}

        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{3}{R}{R}");
        setChoice(playerA, "Hanweir Garrison"); // choose permanent to meld with

        castSpell(3, PhaseStep.PRECOMBAT_MAIN, playerA, "Murder", "Hanweir, the Writhing Township");
        setChoice(playerA, "Hanweir Garrison"); // order in graveyard (713.8a)
        setChoice(playerA, true); // yes, exile with Nightmare Shepherd

        setStrictChooseMode(true);
        setStopAt(3, PhaseStep.BEGIN_COMBAT);
        execute();

        assertExileCount(playerA, "Hanweir Garrison", 1);
        assertExileCount(playerA, "Hanweir Battlements", 1);
        assertGraveyardCount(playerA, "Hanweir Garrison", 0);
        assertGraveyardCount(playerA, "Hanweir Battlements", 0);
        assertPermanentCount(playerA, "Hanweir, the Writhing Township", 1);
        assertPowerToughness(playerA, "Hanweir, the Writhing Township", 1, 1);
    }

    @Test
    public void test_LandDiesReturn_MeldedLandReturnsUnmelded_SacredGround() {
        // {3}{R}{R}, {T}: If you both own and control this land and a creature named Hanweir Garrison,
        // exile them, then meld them into Hanweir, the Writhing Township.
        addCard(Zone.BATTLEFIELD, playerA, "Hanweir Battlements");
        // (Melds with Hanweir Battlements.)
        addCard(Zone.BATTLEFIELD, playerA, "Hanweir Garrison");
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 5);
        // Whenever a spell or ability an opponent controls causes a land to be put into your graveyard
        // from the battlefield, return that card to the battlefield.
        addCard(Zone.BATTLEFIELD, playerA, "Sacred Ground");
        addCard(Zone.BATTLEFIELD, playerB, "Forest", 3);
        addCard(Zone.BATTLEFIELD, playerB, "Mountain", 3);
        // Enchant permanent; Enchanted permanent is a colorless Forest land.
        addCard(Zone.HAND, playerB, "Song of the Dryads"); // {2}{G}
        // Destroy target land.
        addCard(Zone.HAND, playerB, "Stone Rain"); // {2}{R}

        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{3}{R}{R}");
        setChoice(playerA, "Hanweir Garrison"); // choose permanent to meld with

        castSpell(2, PhaseStep.PRECOMBAT_MAIN, playerB, "Song of the Dryads", "Hanweir, the Writhing Township");
        waitStackResolved(2, PhaseStep.PRECOMBAT_MAIN);
        castSpell(2, PhaseStep.PRECOMBAT_MAIN, playerB, "Stone Rain", "Hanweir, the Writhing Township");
        setChoice(playerA, "Hanweir Garrison"); // order in graveyard (713.8a)

        setStrictChooseMode(true);
        setStopAt(2, PhaseStep.BEGIN_COMBAT);
        execute();

        assertPermanentCount(playerA, "Hanweir, the Writhing Township", 0);
        assertPermanentCount(playerA, "Hanweir Garrison", 1);
        assertPermanentCount(playerA, "Hanweir Battlements", 1);
    }

    @Test
    public void test_ArtifactDiesDelayedReturn_MeldedArtifactReturnsUnmelded_DarettiScrapSavant() {
        // Whenever you attack, if Mishra, Claimed by Gix and a creature named Phyrexian Dragon Engine are attacking,
        // and you both own and control them, exile them, then meld them into Mishra, Lost to Phyrexia.
        addCard(Zone.BATTLEFIELD, playerA, "Mishra, Claimed by Gix");
        // (Melds with Mishra, Claimed by Gix.)
        addCard(Zone.BATTLEFIELD, playerA, "Phyrexian Dragon Engine");
        // -10: You get an emblem with "Whenever an artifact is put into your graveyard from the battlefield,
        // return that card to the battlefield at the beginning of the next end step."
        addCard(Zone.BATTLEFIELD, playerA, "Daretti, Scrap Savant");
        addCounters(1, PhaseStep.UPKEEP, playerA, "Daretti, Scrap Savant", CounterType.LOYALTY, 10);
        addCard(Zone.BATTLEFIELD, playerB, "Swamp", 3);
        // Destroy target creature.
        addCard(Zone.HAND, playerB, "Murder"); // {1}{B}{B}

        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "-10:");
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);

        attack(1, playerA, "Mishra, Claimed by Gix", playerB);
        attack(1, playerA, "Phyrexian Dragon Engine", playerB);
        setChoice(playerA, "Phyrexian Dragon Engine"); // choose creature to meld with
        // Mishra, Lost to Phyrexia ETB: choose 3 modes
        setModeChoice(playerA, "4");
        setModeChoice(playerA, "5");
        setModeChoice(playerA, "6");

        castSpell(1, PhaseStep.POSTCOMBAT_MAIN, playerB, "Murder", "Mishra, Lost to Phyrexia");
        setChoice(playerA, "Mishra, Claimed by Gix"); // order in graveyard (713.8a)

        // End step: Phyrexian Dragon Engine enters from graveyard -> optional discard/draw
        setChoice(playerA, false); // decline Phyrexian Dragon Engine ETB discard/draw

        setStrictChooseMode(true);
        setStopAt(2, PhaseStep.UPKEEP);
        execute();

        assertPermanentCount(playerA, "Mishra, Lost to Phyrexia", 0);
        assertPermanentCount(playerA, "Mishra, Claimed by Gix", 1);
        assertPermanentCount(playerA, "Phyrexian Dragon Engine", 1);
    }

    @Test
    public void test_DiesReturnWithFinalityCounter_MeldedPermanentBothHalvesGetCounter_MeathookMassacreII() {
        // {3}{R}{R}, {T}: If you both own and control this land and a creature named Hanweir Garrison,
        // exile them, then meld them into Hanweir, the Writhing Township.
        addCard(Zone.BATTLEFIELD, playerA, "Hanweir Battlements");
        // (Melds with Hanweir Battlements.)
        addCard(Zone.BATTLEFIELD, playerA, "Hanweir Garrison");
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 5);
        // Whenever a creature you control dies, you may pay 3 life. If you do, return that card under your
        // control with a finality counter on it.
        addCard(Zone.BATTLEFIELD, playerA, "Meathook Massacre II");
        addCard(Zone.BATTLEFIELD, playerA, "Swamp", 3);
        // Destroy target creature.
        addCard(Zone.HAND, playerA, "Murder"); // {1}{B}{B}

        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{3}{R}{R}");
        setChoice(playerA, "Hanweir Garrison"); // choose permanent to meld with

        castSpell(3, PhaseStep.PRECOMBAT_MAIN, playerA, "Murder", "Hanweir, the Writhing Township");
        setChoice(playerA, "Hanweir Garrison"); // order in graveyard (713.8a)
        setChoice(playerA, true); // pay 3 life for Meathook Massacre II

        setStrictChooseMode(true);
        setStopAt(3, PhaseStep.BEGIN_COMBAT);
        execute();

        assertLife(playerA, 20 - 3);
        assertPermanentCount(playerA, "Hanweir, the Writhing Township", 0);
        assertPermanentCount(playerA, "Hanweir Garrison", 1);
        assertPermanentCount(playerA, "Hanweir Battlements", 1);
        assertCounterCount(playerA, "Hanweir Garrison", CounterType.FINALITY, 1);
        assertCounterCount(playerA, "Hanweir Battlements", CounterType.FINALITY, 1);
    }

    @Test
    public void test_MutatedMeldedPermanent_ExileThenReturnReturnsAllThreeCards_Cloudshift() {
        // {3}{R}{R}, {T}: If you both own and control this land and a creature named Hanweir Garrison,
        // exile them, then meld them into Hanweir, the Writhing Township.
        addCard(Zone.BATTLEFIELD, playerA, "Hanweir Battlements");
        // (Melds with Hanweir Battlements.)
        addCard(Zone.BATTLEFIELD, playerA, "Hanweir Garrison");
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 5);
        addCard(Zone.BATTLEFIELD, playerA, "Island", 4);
        addCard(Zone.BATTLEFIELD, playerA, "Plains", 1);
        // Mutate {3}{U}; Flying; Whenever this creature mutates, draw a card.
        addCard(Zone.HAND, playerA, "Dreamtail Heron"); // {4}{U}
        // Exile target creature you control, then return that card to the battlefield under your control.
        addCard(Zone.HAND, playerA, "Cloudshift"); // {W}

        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{3}{R}{R}");
        setChoice(playerA, "Hanweir Garrison"); // choose permanent to meld with

        castSpell(3, PhaseStep.PRECOMBAT_MAIN, playerA, "Dreamtail Heron using Mutate", "Hanweir, the Writhing Township");
        setChoice(playerA, true); // mutate UNDER Hanweir, the Writhing Township

        castSpell(5, PhaseStep.PRECOMBAT_MAIN, playerA, "Cloudshift", "Hanweir, the Writhing Township");

        setStrictChooseMode(true);
        setStopAt(5, PhaseStep.BEGIN_COMBAT);
        execute();

        assertPermanentCount(playerA, "Hanweir, the Writhing Township", 0);
        assertPermanentCount(playerA, "Hanweir Garrison", 1);
        assertPermanentCount(playerA, "Hanweir Battlements", 1);
        assertPermanentCount(playerA, "Dreamtail Heron", 1);
    }

    @Test
    public void test_MutatedOverMeldedPermanent_ExileThenReturnReturnsAllThreeCards_Cloudshift() {
        // {3}{R}{R}, {T}: If you both own and control this land and a creature named Hanweir Garrison,
        // exile them, then meld them into Hanweir, the Writhing Township.
        addCard(Zone.BATTLEFIELD, playerA, "Hanweir Battlements");
        // (Melds with Hanweir Battlements.)
        addCard(Zone.BATTLEFIELD, playerA, "Hanweir Garrison");
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 5);
        addCard(Zone.BATTLEFIELD, playerA, "Island", 4);
        addCard(Zone.BATTLEFIELD, playerA, "Plains", 1);
        // Mutate {3}{U}; Flying; Whenever this creature mutates, draw a card.
        addCard(Zone.HAND, playerA, "Dreamtail Heron"); // {4}{U}
        // Exile target creature you control, then return that card to the battlefield under your control.
        addCard(Zone.HAND, playerA, "Cloudshift"); // {W}

        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{3}{R}{R}");
        setChoice(playerA, "Hanweir Garrison"); // choose permanent to meld with

        castSpell(3, PhaseStep.PRECOMBAT_MAIN, playerA, "Dreamtail Heron using Mutate", "Hanweir, the Writhing Township");
        setChoice(playerA, false); // mutate OVER Hanweir, the Writhing Township

        castSpell(5, PhaseStep.PRECOMBAT_MAIN, playerA, "Cloudshift", "Dreamtail Heron");

        setStrictChooseMode(true);
        setStopAt(5, PhaseStep.BEGIN_COMBAT);
        execute();

        assertPermanentCount(playerA, "Hanweir, the Writhing Township", 0);
        assertPermanentCount(playerA, "Hanweir Garrison", 1);
        assertPermanentCount(playerA, "Hanweir Battlements", 1);
        assertPermanentCount(playerA, "Dreamtail Heron", 1);
    }

    @Test
    public void test_DiesTriggerPermanentLKI_MeldedPowerUsed_KreshTheBloodbraided() {
        // At the beginning of your end step, if you both own and control Gisela and a creature named
        // Bruna, the Fading Light, exile them, then meld them into Brisela, Voice of Nightmares.
        addCard(Zone.BATTLEFIELD, playerA, "Gisela, the Broken Blade");
        // (Melds with Gisela, the Broken Blade.)
        addCard(Zone.BATTLEFIELD, playerA, "Bruna, the Fading Light");
        // Whenever another creature dies, you may put X +1/+1 counters on Kresh, where X is that creature's power.
        addCard(Zone.BATTLEFIELD, playerA, "Kresh the Bloodbraided"); // 3/3
        addCard(Zone.BATTLEFIELD, playerA, "Swamp", 3);
        // Destroy target creature.
        addCard(Zone.HAND, playerA, "Murder"); // {1}{B}{B}

        // Turn 1 end step: Gisela + Bruna meld into Brisela (9/10)
        setChoice(playerA, "Bruna, the Fading Light");

        castSpell(3, PhaseStep.PRECOMBAT_MAIN, playerA, "Murder", "Brisela, Voice of Nightmares");
        setChoice(playerA, "Bruna, the Fading Light"); // order in graveyard (713.8a)
        setChoice(playerA, true); // yes, put +1/+1 counters on Kresh

        setStrictChooseMode(true);
        setStopAt(3, PhaseStep.BEGIN_COMBAT);
        execute();

        // Brisela's power was 9 (NOT Bruna's 5 and NOT 0)
        assertCounterCount(playerA, "Kresh the Bloodbraided", CounterType.P1P1, 9);
    }

    @Test
    public void test_DiesTriggerPermanentLKI_MeldedCopyCreated_RatadrabikOfUrborg() {
        // At the beginning of your end step, if you both own and control Gisela and a creature named
        // Bruna, the Fading Light, exile them, then meld them into Brisela, Voice of Nightmares.
        addCard(Zone.BATTLEFIELD, playerA, "Gisela, the Broken Blade");
        // (Melds with Gisela, the Broken Blade.)
        addCard(Zone.BATTLEFIELD, playerA, "Bruna, the Fading Light");
        // Whenever another legendary creature you control dies, create a token that's a copy of that creature,
        // except it's not legendary and it's a 2/2 black Zombie in addition to its other colors and types.
        addCard(Zone.BATTLEFIELD, playerA, "Ratadrabik of Urborg");
        addCard(Zone.BATTLEFIELD, playerA, "Swamp", 3);
        // Destroy target creature.
        addCard(Zone.HAND, playerA, "Murder"); // {1}{B}{B}

        // Turn 1 end step: Gisela + Bruna meld into Brisela (Legendary)
        setChoice(playerA, "Bruna, the Fading Light");

        castSpell(3, PhaseStep.PRECOMBAT_MAIN, playerA, "Murder", "Brisela, Voice of Nightmares");
        setChoice(playerA, "Bruna, the Fading Light"); // order in graveyard (713.8a)

        setStrictChooseMode(true);
        setStopAt(3, PhaseStep.BEGIN_COMBAT);
        execute();

        assertGraveyardCount(playerA, "Bruna, the Fading Light", 1);
        assertGraveyardCount(playerA, "Gisela, the Broken Blade", 1);
        assertPermanentCount(playerA, "Brisela, Voice of Nightmares", 1);
        assertPowerToughness(playerA, "Brisela, Voice of Nightmares", 2, 2);
    }

    @Test
    public void test_DiesTriggerPermanentLKI_MdfcBackFacePowerUsed_KreshTheBloodbraided() {
        // Valentin, Dean of the Vein ({B}, 1/1) // Lisette, Dean of the Root ({2}{G}{G}, 4/4)
        addCard(Zone.HAND, playerA, "Valentin, Dean of the Vein");
        addCard(Zone.BATTLEFIELD, playerA, "Forest", 4);
        // Whenever another creature dies, you may put X +1/+1 counters on Kresh, where X is that creature's power.
        addCard(Zone.BATTLEFIELD, playerA, "Kresh the Bloodbraided"); // 3/3
        addCard(Zone.BATTLEFIELD, playerA, "Swamp", 3);
        // Destroy target creature.
        addCard(Zone.HAND, playerA, "Murder"); // {1}{B}{B}

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Lisette, Dean of the Root");
        castSpell(3, PhaseStep.PRECOMBAT_MAIN, playerA, "Murder", "Lisette, Dean of the Root");
        setChoice(playerA, true); // yes, put +1/+1 counters on Kresh

        setStrictChooseMode(true);
        setStopAt(3, PhaseStep.BEGIN_COMBAT);
        execute();

        // Lisette's power was 4
        assertCounterCount(playerA, "Kresh the Bloodbraided", CounterType.P1P1, 4);
    }

    @Test
    public void test_OpponentsMeldedCreatureDies_ReturnsBothHalvesUnderYourControl_MeathookMassacreII() {
        // {3}{R}{R}, {T}: If you both own and control this land and a creature named Hanweir Garrison,
        // exile them, then meld them into Hanweir, the Writhing Township.
        addCard(Zone.BATTLEFIELD, playerB, "Hanweir Battlements");
        // (Melds with Hanweir Battlements.)
        addCard(Zone.BATTLEFIELD, playerB, "Hanweir Garrison");
        addCard(Zone.BATTLEFIELD, playerB, "Mountain", 5);
        // Whenever a creature an opponent controls dies, they may pay 3 life.
        // If they don't, return that card under your control with a finality counter on it.
        addCard(Zone.BATTLEFIELD, playerA, "Meathook Massacre II");
        addCard(Zone.BATTLEFIELD, playerA, "Swamp", 3);
        // Destroy target creature.
        addCard(Zone.HAND, playerA, "Murder"); // {1}{B}{B}

        activateAbility(2, PhaseStep.PRECOMBAT_MAIN, playerB, "{3}{R}{R}");
        setChoice(playerB, "Hanweir Garrison"); // choose permanent to meld with

        castSpell(3, PhaseStep.PRECOMBAT_MAIN, playerA, "Murder", "Hanweir, the Writhing Township");
        setChoice(playerB, "Hanweir Garrison"); // order in graveyard (713.8a)
        setChoice(playerB, false); // decline paying 3 life

        setStrictChooseMode(true);
        setStopAt(3, PhaseStep.BEGIN_COMBAT);
        execute();

        assertLife(playerB, 20);
        assertPermanentCount(playerA, "Hanweir Garrison", 1);
        assertPermanentCount(playerA, "Hanweir Battlements", 1);
        assertCounterCount(playerA, "Hanweir Garrison", CounterType.FINALITY, 1);
        assertCounterCount(playerA, "Hanweir Battlements", CounterType.FINALITY, 1);
    }

    @Test
    public void test_EquippedMeldedCreatureDies_ExilesBothHalvesAndGrantsCombinedKeywords_EaterOfVirtue() {
        // Flying, vigilance; (Melds with Gisela, the Broken Blade.)
        addCard(Zone.BATTLEFIELD, playerA, "Bruna, the Fading Light");
        // Flying, first strike, lifelink; at end step meld with Bruna into Brisela, Voice of Nightmares.
        addCard(Zone.BATTLEFIELD, playerA, "Gisela, the Broken Blade");
        // Whenever equipped creature dies, exile it. As long as a card exiled with this has flying/first strike/lifelink/vigilance...,
        // equipped creature has those abilities. Equip {1}.
        addCard(Zone.BATTLEFIELD, playerA, "Eater of Virtue");
        addCard(Zone.BATTLEFIELD, playerA, "Grizzly Bears");
        addCard(Zone.BATTLEFIELD, playerA, "Plains", 2);
        addCard(Zone.BATTLEFIELD, playerA, "Swamp", 3);
        // Destroy target creature.
        addCard(Zone.HAND, playerA, "Murder"); // {1}{B}{B}

        // Turn 1 end step: Bruna + Gisela meld into Brisela
        setChoice(playerA, "Bruna, the Fading Light");

        activateAbility(3, PhaseStep.PRECOMBAT_MAIN, playerA, "Equip", "Brisela, Voice of Nightmares");
        waitStackResolved(3, PhaseStep.PRECOMBAT_MAIN);
        castSpell(3, PhaseStep.PRECOMBAT_MAIN, playerA, "Murder", "Brisela, Voice of Nightmares");
        setChoice(playerA, "Bruna, the Fading Light"); // order in graveyard (713.8a)
        waitStackResolved(3, PhaseStep.PRECOMBAT_MAIN);
        activateAbility(3, PhaseStep.POSTCOMBAT_MAIN, playerA, "Equip", "Grizzly Bears");

        setStrictChooseMode(true);
        setStopAt(3, PhaseStep.END_TURN);
        execute();

        assertExileCount(playerA, "Bruna, the Fading Light", 1);
        assertExileCount(playerA, "Gisela, the Broken Blade", 1);
        // Bruna grants vigilance; Gisela grants first strike and lifelink; both grant flying
        assertAbility(playerA, "Grizzly Bears", FlyingAbility.getInstance(), true);
        assertAbility(playerA, "Grizzly Bears", VigilanceAbility.getInstance(), true);
        assertAbility(playerA, "Grizzly Bears", FirstStrikeAbility.getInstance(), true);
        assertAbility(playerA, "Grizzly Bears", LifelinkAbility.getInstance(), true);
    }

    @Test
    public void test_DiesExileAndFoodGolemCopy_MeldedPermanentExilesBothHalvesAndCopiesMeldedFace_Brenard() {
        // {3}{R}{R}, {T}: If you both own and control this land and a creature named Hanweir Garrison,
        // exile them, then meld them into Hanweir, the Writhing Township.
        addCard(Zone.BATTLEFIELD, playerA, "Hanweir Battlements");
        // (Melds with Hanweir Battlements.)
        addCard(Zone.BATTLEFIELD, playerA, "Hanweir Garrison");
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 5);
        // Each creature you control that's a Food or a Golem gets +2/+2 and has trample.
        // Whenever another nontoken creature you control dies, you may exile it. If you do, create a token
        // that's a copy of that creature, except it's a 1/1 Food Golem artifact creature...
        addCard(Zone.BATTLEFIELD, playerA, "Brenard, Ginger Sculptor");
        addCard(Zone.BATTLEFIELD, playerA, "Swamp", 3);
        // Destroy target creature.
        addCard(Zone.HAND, playerA, "Murder"); // {1}{B}{B}

        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{3}{R}{R}");
        setChoice(playerA, "Hanweir Garrison"); // choose permanent to meld with

        castSpell(3, PhaseStep.PRECOMBAT_MAIN, playerA, "Murder", "Hanweir, the Writhing Township");
        setChoice(playerA, "Hanweir Garrison"); // order in graveyard (713.8a)
        setChoice(playerA, true); // yes, exile with Brenard

        setStrictChooseMode(true);
        setStopAt(3, PhaseStep.BEGIN_COMBAT);
        execute();

        assertExileCount(playerA, "Hanweir Garrison", 1);
        assertExileCount(playerA, "Hanweir Battlements", 1);
        assertPermanentCount(playerA, "Hanweir, the Writhing Township", 1);
        // 1/1 base + 2/2 from Brenard's static ability = 3/3
        assertPowerToughness(playerA, "Hanweir, the Writhing Township", 3, 3);
    }

    @Test
    public void test_DiesReturnWithCounterAndTypes_BothMeldHalvesReturn_ValkyriesCall() {
        // {3}{R}{R}, {T}: If you both own and control this land and a creature named Hanweir Garrison,
        // exile them, then meld them into Hanweir, the Writhing Township.
        addCard(Zone.BATTLEFIELD, playerA, "Hanweir Battlements");
        // (Melds with Hanweir Battlements.)
        addCard(Zone.BATTLEFIELD, playerA, "Hanweir Garrison");
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 5);
        // Whenever a nontoken, non-Angel creature you control dies, return that card to the battlefield under
        // its owner's control with a +1/+1 counter on it. It has flying and is an Angel in addition to its other types.
        addCard(Zone.BATTLEFIELD, playerA, "Valkyrie's Call");
        addCard(Zone.BATTLEFIELD, playerA, "Swamp", 3);
        // Destroy target creature.
        addCard(Zone.HAND, playerA, "Murder"); // {1}{B}{B}

        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{3}{R}{R}");
        setChoice(playerA, "Hanweir Garrison"); // choose permanent to meld with

        castSpell(3, PhaseStep.PRECOMBAT_MAIN, playerA, "Murder", "Hanweir, the Writhing Township");
        setChoice(playerA, "Hanweir Garrison"); // order in graveyard (713.8a)

        setStrictChooseMode(true);
        setStopAt(3, PhaseStep.BEGIN_COMBAT);
        execute();

        assertPermanentCount(playerA, "Hanweir, the Writhing Township", 0);
        assertPermanentCount(playerA, "Hanweir Garrison", 1);
        assertPermanentCount(playerA, "Hanweir Battlements", 1);
        assertCounterCount(playerA, "Hanweir Garrison", CounterType.P1P1, 1);
        assertCounterCount(playerA, "Hanweir Battlements", CounterType.P1P1, 1);
        assertAbility(playerA, "Hanweir Garrison", FlyingAbility.getInstance(), true);
        assertAbility(playerA, "Hanweir Battlements", FlyingAbility.getInstance(), true);
        assertSubtype("Hanweir Garrison", SubType.ANGEL);
    }

    @Test
    public void test_DiesExileSpiritCopyAndReturnBothHalvesOnTokenLeave_HofriGhostforge() {
        // {3}{R}{R}, {T}: If you both own and control this land and a creature named Hanweir Garrison,
        // exile them, then meld them into Hanweir, the Writhing Township.
        addCard(Zone.BATTLEFIELD, playerA, "Hanweir Battlements");
        // (Melds with Hanweir Battlements.)
        addCard(Zone.BATTLEFIELD, playerA, "Hanweir Garrison");
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 5);
        // Whenever another nontoken creature you control dies, exile it. If you do, create a token that's a copy
        // of that creature, except it's a Spirit in addition to its other types and it has "When this token leaves
        // the battlefield, return the exiled card to its owner's graveyard."
        addCard(Zone.BATTLEFIELD, playerA, "Hofri Ghostforge");
        addCard(Zone.BATTLEFIELD, playerA, "Swamp", 6);
        // Destroy target creature.
        addCard(Zone.HAND, playerA, "Murder", 2); // {1}{B}{B}

        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{3}{R}{R}");
        setChoice(playerA, "Hanweir Garrison"); // choose permanent to meld with

        // Turn 3: Destroy melded Hanweir -> Hofri exiles both halves and creates Spirit copy of Hanweir, the Writhing Township
        castSpell(3, PhaseStep.PRECOMBAT_MAIN, playerA, "Murder", "Hanweir, the Writhing Township");
        setChoice(playerA, "Hanweir Garrison"); // order in graveyard (713.8a)
        waitStackResolved(3, PhaseStep.PRECOMBAT_MAIN);

        // Destroy the Spirit token -> its LTB trigger returns BOTH exiled halves to PlayerA's graveyard
        castSpell(3, PhaseStep.PRECOMBAT_MAIN, playerA, "Murder", "Hanweir, the Writhing Township");

        setStrictChooseMode(true);
        setStopAt(3, PhaseStep.BEGIN_COMBAT);
        execute();

        assertPermanentCount(playerA, "Hanweir, the Writhing Township", 0);
        assertExileCount(playerA, "Hanweir Garrison", 0);
        assertExileCount(playerA, "Hanweir Battlements", 0);
        assertGraveyardCount(playerA, "Hanweir Garrison", 1);
        assertGraveyardCount(playerA, "Hanweir Battlements", 1);
    }

    @Test
    public void test_LegacyDelayedBlink_MeldedPermanentReturnsUnmelded_AstralSlide() {
        // {3}{R}{R}, {T}: If you both own and control this land and a creature named Hanweir Garrison,
        // exile them, then meld them into Hanweir, the Writhing Township.
        addCard(Zone.BATTLEFIELD, playerA, "Hanweir Battlements");
        // (Melds with Hanweir Battlements.)
        addCard(Zone.BATTLEFIELD, playerA, "Hanweir Garrison");
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 5);
        // Whenever a player cycles a card, you may exile target creature. If you do, return that card to the
        // battlefield under its owner's control at the beginning of the next end step.
        addCard(Zone.BATTLEFIELD, playerA, "Astral Slide");
        addCard(Zone.BATTLEFIELD, playerA, "Plains", 2);
        // Cycling {2}
        addCard(Zone.HAND, playerA, "Drifting Meadow");

        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{3}{R}{R}");
        setChoice(playerA, "Hanweir Garrison"); // choose permanent to meld with

        activateAbility(3, PhaseStep.PRECOMBAT_MAIN, playerA, "Cycling");
        addTarget(playerA, "Hanweir, the Writhing Township");
        setChoice(playerA, true); // yes, exile with Astral Slide

        setStrictChooseMode(true);
        setStopAt(4, PhaseStep.UPKEEP);
        execute();

        assertPermanentCount(playerA, "Hanweir, the Writhing Township", 0);
        assertPermanentCount(playerA, "Hanweir Garrison", 1);
        assertPermanentCount(playerA, "Hanweir Battlements", 1);
    }

    @Test
    public void test_OpponentsMeldedCreatureDies_ReturnsBothHalvesAsTreasures_VraskaTheSilencer() {
        // {3}{R}{R}, {T}: If you both own and control this land and a creature named Hanweir Garrison,
        // exile them, then meld them into Hanweir, the Writhing Township.
        addCard(Zone.BATTLEFIELD, playerB, "Hanweir Battlements");
        // (Melds with Hanweir Battlements.)
        addCard(Zone.BATTLEFIELD, playerB, "Hanweir Garrison");
        addCard(Zone.BATTLEFIELD, playerB, "Mountain", 5);
        // Whenever a nontoken creature an opponent controls dies, you may pay {1}. If you do, return that card
        // to the battlefield tapped under your control. It's a Treasure artifact with "{T}, Sacrifice this artifact:
        // Add one mana of any color," and it loses all other card types.
        addCard(Zone.BATTLEFIELD, playerA, "Vraska, the Silencer");
        addCard(Zone.BATTLEFIELD, playerA, "Swamp", 4);
        // Destroy target creature.
        addCard(Zone.HAND, playerA, "Murder"); // {1}{B}{B}

        activateAbility(2, PhaseStep.PRECOMBAT_MAIN, playerB, "{3}{R}{R}");
        setChoice(playerB, "Hanweir Garrison"); // choose permanent to meld with

        castSpell(3, PhaseStep.PRECOMBAT_MAIN, playerA, "Murder", "Hanweir, the Writhing Township");
        setChoice(playerB, "Hanweir Garrison"); // order in graveyard (713.8a)
        setChoice(playerA, true); // pay {1} for Vraska

        setStrictChooseMode(true);
        setStopAt(3, PhaseStep.BEGIN_COMBAT);
        execute();

        assertPermanentCount(playerA, "Hanweir Garrison", 1);
        assertPermanentCount(playerA, "Hanweir Battlements", 1);
        assertTapped("Hanweir Garrison", true);
        assertTapped("Hanweir Battlements", true);
        assertType("Hanweir Garrison", CardType.ARTIFACT, true);
        assertType("Hanweir Garrison", CardType.CREATURE, false);
        assertSubtype("Hanweir Garrison", SubType.TREASURE);
        assertType("Hanweir Battlements", CardType.ARTIFACT, true);
        assertType("Hanweir Battlements", CardType.LAND, false);
        assertSubtype("Hanweir Battlements", SubType.TREASURE);
    }

    @Test
    public void test_PutIntoGraveyardPermanentLKI_MeldedArtifactTriggersBoth_LiabilityAndMagneticMine() {
        // Whenever you attack, if Mishra, Claimed by Gix and a creature named Phyrexian Dragon Engine are attacking,
        // and you both own and control them, exile them, then meld them into Mishra, Lost to Phyrexia.
        addCard(Zone.BATTLEFIELD, playerA, "Mishra, Claimed by Gix");
        // (Melds with Mishra, Claimed by Gix.)
        addCard(Zone.BATTLEFIELD, playerA, "Phyrexian Dragon Engine");
        // Whenever a nontoken permanent is put into a player's graveyard from the battlefield, that player loses 1 life.
        addCard(Zone.BATTLEFIELD, playerB, "Liability");
        // Whenever another artifact is put into a graveyard from the battlefield, Magnetic Mine deals 2 damage to that artifact's controller.
        addCard(Zone.BATTLEFIELD, playerB, "Magnetic Mine");
        addCard(Zone.BATTLEFIELD, playerB, "Swamp", 3);
        // Destroy target creature.
        addCard(Zone.HAND, playerB, "Murder"); // {1}{B}{B}

        attack(1, playerA, "Mishra, Claimed by Gix", playerB);
        attack(1, playerA, "Phyrexian Dragon Engine", playerB);
        setChoice(playerA, "Phyrexian Dragon Engine"); // choose creature to meld with
        setModeChoice(playerA, "4");
        setModeChoice(playerA, "5");
        setModeChoice(playerA, "6");

        castSpell(1, PhaseStep.POSTCOMBAT_MAIN, playerB, "Murder", "Mishra, Lost to Phyrexia");
        setChoice(playerA, "Mishra, Claimed by Gix"); // order in graveyard (713.8a)
        setChoice(playerB, "Whenever another artifact"); // stack Magnetic Mine and Liability triggers

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        // Player A started at 20, gained 2 from Mishra, Claimed by Gix's attack trigger (2 attackers),
        // then lost 1 life to Liability and took 2 damage from Magnetic Mine = 19
        assertLife(playerA, 20 + 2 - 1 - 2);
    }

    @Test
    public void test_CopyOfMeldedPermanent_BlinkReturnsOnlyCloneNotMeldHalves_Cloudshift() {
        // {3}{R}{R}, {T}: If you both own and control this land and a creature named Hanweir Garrison,
        // exile them, then meld them into Hanweir, the Writhing Township.
        addCard(Zone.BATTLEFIELD, playerA, "Hanweir Battlements");
        // (Melds with Hanweir Battlements.)
        addCard(Zone.BATTLEFIELD, playerA, "Hanweir Garrison");
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 5);
        addCard(Zone.BATTLEFIELD, playerA, "Grizzly Bears");
        // You may have Clone enter as a copy of any creature on the battlefield.
        addCard(Zone.HAND, playerB, "Clone"); // {3}{U}
        addCard(Zone.BATTLEFIELD, playerB, "Island", 4);
        addCard(Zone.BATTLEFIELD, playerB, "Plains", 1);
        // Exile target creature you control, then return that card to the battlefield under your control.
        addCard(Zone.HAND, playerB, "Cloudshift"); // {W}

        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{3}{R}{R}");
        setChoice(playerA, "Hanweir Garrison"); // choose permanent to meld with

        castSpell(2, PhaseStep.PRECOMBAT_MAIN, playerB, "Clone");
        setChoice(playerB, true); // copy on ETB
        setChoice(playerB, "Hanweir, the Writhing Township");

        // Turn 4: Player B blinks their Clone (which is copying Hanweir, the Writhing Township)
        castSpell(4, PhaseStep.PRECOMBAT_MAIN, playerB, "Cloudshift", "Hanweir, the Writhing Township");
        setChoice(playerB, true); // copy on ETB
        setChoice(playerB, "Grizzly Bears");

        setStrictChooseMode(true);
        setStopAt(4, PhaseStep.BEGIN_COMBAT);
        execute();

        // Player A still controls the real melded Hanweir; Player B's Clone returned as Grizzly Bears (not meld halves)
        assertPermanentCount(playerA, "Hanweir, the Writhing Township", 1);
        assertPermanentCount(playerB, "Grizzly Bears", 1);
        assertPermanentCount(playerB, "Hanweir Garrison", 0);
        assertPermanentCount(playerB, "Hanweir Battlements", 0);
    }
}
