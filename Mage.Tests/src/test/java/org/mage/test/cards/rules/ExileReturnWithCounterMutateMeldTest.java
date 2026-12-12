package org.mage.test.cards.rules;

import mage.constants.PhaseStep;
import mage.constants.Zone;
import mage.counters.CounterType;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestPlayerBase;

/**
 * 713.8c
 * If an effect can find the new object that a melded permanent becomes as it leaves the
 * battlefield, it finds both cards. (See rule 400.7.) If that effect causes actions to be taken
 * upon those cards, the same actions are taken upon each of them.
 * <p>
 * 731.3c
 * If an effect can find the new object that a merged permanent becomes as it leaves the
 * battlefield, it finds all of those objects. (See rule 400.7.) If that effect causes actions to
 * be taken upon those objects, the same actions are taken upon each of them.
 *
 * @author JayDi85
 */
public class ExileReturnWithCounterMutateMeldTest extends CardTestPlayerBase {

    @Test
    public void test_ExileAndReturnWithCounterAtNextEndStepAndMutated_OtherworldlyJourney() {
        // Exile target creature. At the beginning of the next end step, return that card to the battlefield
        // under its owner's control with a +1/+1 counter on it.
        addCard(Zone.HAND, playerA, "Otherworldly Journey"); // {1}{W}
        addCard(Zone.BATTLEFIELD, playerA, "Plains", 2);
        //
        addCard(Zone.BATTLEFIELD, playerA, "Grizzly Bears"); // 2/2
        // Mutate {1}{U}
        addCard(Zone.HAND, playerA, "Sea-Dasher Octopus"); // {1}{U} mutate
        addCard(Zone.BATTLEFIELD, playerA, "Island", 2);

        activateManaAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Add {U}", 2);
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Sea-Dasher Octopus using Mutate", "Grizzly Bears");
        setChoice(playerA, false); // put on top

        castSpell(3, PhaseStep.PRECOMBAT_MAIN, playerA, "Otherworldly Journey", "Sea-Dasher Octopus");

        setStrictChooseMode(true);
        setStopAt(4, PhaseStep.UPKEEP);
        execute();

        assertPermanentCount(playerA, "Sea-Dasher Octopus", 1);
        assertPermanentCount(playerA, "Grizzly Bears", 1);
        assertCounterCount(playerA, "Sea-Dasher Octopus", CounterType.P1P1, 1);
        assertCounterCount(playerA, "Grizzly Bears", CounterType.P1P1, 1);
        assertExileCount(playerA, 0);
    }

    @Test
    public void test_ExileAndReturnWithCounterAtNextEndStepAndMutated_LongRoadHome() {
        // Exile target creature. At the beginning of the next end step, return that card to the battlefield
        // under its owner's control with a +1/+1 counter on it.
        addCard(Zone.HAND, playerA, "Long Road Home"); // {1}{W}
        addCard(Zone.BATTLEFIELD, playerA, "Plains", 2);
        //
        addCard(Zone.BATTLEFIELD, playerA, "Grizzly Bears"); // 2/2
        // Mutate {1}{U}
        addCard(Zone.HAND, playerA, "Sea-Dasher Octopus"); // {1}{U} mutate
        addCard(Zone.BATTLEFIELD, playerA, "Island", 2);

        activateManaAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Add {U}", 2);
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Sea-Dasher Octopus using Mutate", "Grizzly Bears");
        setChoice(playerA, false); // put on top

        castSpell(3, PhaseStep.PRECOMBAT_MAIN, playerA, "Long Road Home", "Sea-Dasher Octopus");

        setStrictChooseMode(true);
        setStopAt(4, PhaseStep.UPKEEP);
        execute();

        assertPermanentCount(playerA, "Sea-Dasher Octopus", 1);
        assertPermanentCount(playerA, "Grizzly Bears", 1);
        assertCounterCount(playerA, "Sea-Dasher Octopus", CounterType.P1P1, 1);
        assertCounterCount(playerA, "Grizzly Bears", CounterType.P1P1, 1);
        assertExileCount(playerA, 0);
    }

    @Test
    public void test_ExileAndReturnWithCounterAtNextEndStepAndMelded_LongRoadHome() {
        // Long Road Home ruling:
        // If a melded permanent is exiled this way, the two cards will both return with their front faces up.
        // Each gets a +1/+1 counter.
        // (2016-07-13)
        //
        // Exile target creature. At the beginning of the next end step, return that card to the battlefield
        // under its owner's control with a +1/+1 counter on it.
        addCard(Zone.HAND, playerA, "Long Road Home"); // {1}{W}
        addCard(Zone.BATTLEFIELD, playerA, "Plains", 2);
        //
        // {3}{R}{R}, {T}: If you both own and control this land and a creature named Hanweir Garrison,
        // exile them, then meld them into Hanweir, the Writhing Township.
        addCard(Zone.BATTLEFIELD, playerA, "Hanweir Battlements");
        // (Melds with Hanweir Battlements.)
        addCard(Zone.BATTLEFIELD, playerA, "Hanweir Garrison");
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 5);

        activateManaAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Add {R}", 5);
        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{3}{R}{R}");
        setChoice(playerA, "Hanweir Garrison"); // choose permanent to meld with

        castSpell(3, PhaseStep.PRECOMBAT_MAIN, playerA, "Long Road Home", "Hanweir, the Writhing Township");

        setStrictChooseMode(true);
        setStopAt(4, PhaseStep.UPKEEP);
        execute();

        assertPermanentCount(playerA, "Hanweir, the Writhing Township", 0);
        assertPermanentCount(playerA, "Hanweir Garrison", 1);
        assertPermanentCount(playerA, "Hanweir Battlements", 1);
        assertCounterCount(playerA, "Hanweir Garrison", CounterType.P1P1, 1);
        assertCounterCount(playerA, "Hanweir Battlements", CounterType.P1P1, 1);
        assertExileCount(playerA, 0);
    }

    @Test
    public void test_ExileAndReturnWithCounterAtNextEndStepAndMutated_PartingGust() {
        // Gift a tapped Fish
        // Exile target nontoken creature. If the gift wasn't promised, return that card to the battlefield
        // under its owner's control with a +1/+1 counter on it at the beginning of the next end step.
        addCard(Zone.HAND, playerA, "Parting Gust"); // {W}{W}
        addCard(Zone.BATTLEFIELD, playerA, "Plains", 2);
        //
        addCard(Zone.BATTLEFIELD, playerA, "Grizzly Bears"); // 2/2
        // Mutate {1}{U}
        addCard(Zone.HAND, playerA, "Sea-Dasher Octopus"); // {1}{U} mutate
        addCard(Zone.BATTLEFIELD, playerA, "Island", 2);

        activateManaAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Add {U}", 2);
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Sea-Dasher Octopus using Mutate", "Grizzly Bears");
        setChoice(playerA, false); // put on top

        castSpell(3, PhaseStep.PRECOMBAT_MAIN, playerA, "Parting Gust", "Sea-Dasher Octopus");
        setChoice(playerA, false); // do not promise the gift

        setStrictChooseMode(true);
        setStopAt(4, PhaseStep.UPKEEP);
        execute();

        assertPermanentCount(playerA, "Sea-Dasher Octopus", 1);
        assertPermanentCount(playerA, "Grizzly Bears", 1);
        assertCounterCount(playerA, "Sea-Dasher Octopus", CounterType.P1P1, 1);
        assertCounterCount(playerA, "Grizzly Bears", CounterType.P1P1, 1);
        assertExileCount(playerA, 0);
    }

    @Test
    public void test_ExileAndReturnWithCounterAtNextEndStepAndMelded_PartingGust() {
        // Gift a tapped Fish
        // Exile target nontoken creature. If the gift wasn't promised, return that card to the battlefield
        // under its owner's control with a +1/+1 counter on it at the beginning of the next end step.
        addCard(Zone.HAND, playerA, "Parting Gust"); // {W}{W}
        addCard(Zone.BATTLEFIELD, playerA, "Plains", 2);
        //
        // {3}{R}{R}, {T}: If you both own and control this land and a creature named Hanweir Garrison,
        // exile them, then meld them into Hanweir, the Writhing Township.
        addCard(Zone.BATTLEFIELD, playerA, "Hanweir Battlements");
        // (Melds with Hanweir Battlements.)
        addCard(Zone.BATTLEFIELD, playerA, "Hanweir Garrison");
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 5);

        activateManaAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Add {R}", 5);
        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{3}{R}{R}");
        setChoice(playerA, "Hanweir Garrison"); // choose permanent to meld with

        castSpell(3, PhaseStep.PRECOMBAT_MAIN, playerA, "Parting Gust", "Hanweir, the Writhing Township");
        setChoice(playerA, false); // do not promise the gift

        setStrictChooseMode(true);
        setStopAt(4, PhaseStep.UPKEEP);
        execute();

        assertPermanentCount(playerA, "Hanweir, the Writhing Township", 0);
        assertPermanentCount(playerA, "Hanweir Garrison", 1);
        assertPermanentCount(playerA, "Hanweir Battlements", 1);
        assertCounterCount(playerA, "Hanweir Garrison", CounterType.P1P1, 1);
        assertCounterCount(playerA, "Hanweir Battlements", CounterType.P1P1, 1);
        assertExileCount(playerA, 0);
    }

    @Test
    public void test_ExileAndReturnWithCounterAtNextEndStepAndMutated_SalvationSwan() {
        // Whenever this creature or another Bird you control enters, exile up to one target creature you control
        // without flying. Return it to the battlefield under its owner's control with a flying counter on it
        // at the beginning of the next end step.
        addCard(Zone.HAND, playerA, "Salvation Swan"); // {3}{W}
        addCard(Zone.BATTLEFIELD, playerA, "Plains", 4);
        //
        addCard(Zone.BATTLEFIELD, playerA, "Grizzly Bears"); // 2/2
        // Mutate {1}{U}
        addCard(Zone.HAND, playerA, "Sea-Dasher Octopus"); // {1}{U} mutate
        addCard(Zone.BATTLEFIELD, playerA, "Island", 2);

        activateManaAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Add {U}", 2);
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Sea-Dasher Octopus using Mutate", "Grizzly Bears");
        setChoice(playerA, false); // put on top

        castSpell(3, PhaseStep.PRECOMBAT_MAIN, playerA, "Salvation Swan");
        addTarget(playerA, "Sea-Dasher Octopus"); // exile target for ETB trigger

        setStrictChooseMode(true);
        setStopAt(4, PhaseStep.UPKEEP);
        execute();

        assertPermanentCount(playerA, "Sea-Dasher Octopus", 1);
        assertPermanentCount(playerA, "Grizzly Bears", 1);
        assertCounterCount(playerA, "Sea-Dasher Octopus", CounterType.FLYING, 1);
        assertCounterCount(playerA, "Grizzly Bears", CounterType.FLYING, 1);
        assertExileCount(playerA, 0);
    }

    @Test
    public void test_ExileCannotTargetSelf_GilraenDunedainProtector() {
        // {2}, {T}: Exile another target creature you control. You may return that card to the battlefield
        // under its owner's control. If you don't, at the beginning of the next end step, return that card
        // to the battlefield under its owner's control with a vigilance counter and a lifelink counter on it.
        addCard(Zone.BATTLEFIELD, playerA, "Gilraen, Dunedain Protector");
        addCard(Zone.BATTLEFIELD, playerA, "Plains", 2);

        checkPlayableAbility("cannot target self", 1, PhaseStep.PRECOMBAT_MAIN, playerA,
                "{2}, {T}: Exile another target creature you control", false);

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();
    }

    @Test
    public void test_ExileTokenAndDeclineImmediateReturn_GilraenDunedainProtector() {
        // Gilraen, Dunedain Protector ruling:
        // If a token is exiled this way, it will cease to exist and won't return to the battlefield.
        // (2023-06-16)
        //
        // {2}, {T}: Exile another target creature you control. You may return that card to the battlefield
        // under its owner's control. If you don't, at the beginning of the next end step, return that card
        // to the battlefield under its owner's control with a vigilance counter and a lifelink counter on it.
        addCard(Zone.BATTLEFIELD, playerA, "Gilraen, Dunedain Protector");
        addCard(Zone.BATTLEFIELD, playerA, "Plains", 2);
        //
        // Create two 1/1 white Soldier creature tokens.
        addCard(Zone.HAND, playerA, "Raise the Alarm"); // {1}{W}
        addCard(Zone.BATTLEFIELD, playerA, "Plains", 2);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Raise the Alarm");
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);

        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA,
                "{2}, {T}: Exile another target creature you control", "Soldier Token");
        setChoice(playerA, false); // do not return now

        setStrictChooseMode(true);
        setStopAt(2, PhaseStep.UPKEEP);
        execute();

        assertPermanentCount(playerA, "Soldier Token", 2 - 1);
        assertExileCount(playerA, 0);
    }

    @Test
    public void test_ExileAndReturnNowAndMutated_GilraenDunedainProtector() {
        // {2}, {T}: Exile another target creature you control. You may return that card to the battlefield
        // under its owner's control. If you don't, at the beginning of the next end step, return that card
        // to the battlefield under its owner's control with a vigilance counter and a lifelink counter on it.
        addCard(Zone.BATTLEFIELD, playerA, "Gilraen, Dunedain Protector");
        addCard(Zone.BATTLEFIELD, playerA, "Plains", 2);
        //
        addCard(Zone.BATTLEFIELD, playerA, "Grizzly Bears"); // 2/2
        // Mutate {1}{U}
        addCard(Zone.HAND, playerA, "Sea-Dasher Octopus"); // {1}{U} mutate
        addCard(Zone.BATTLEFIELD, playerA, "Island", 2);

        activateManaAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Add {U}", 2);
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Sea-Dasher Octopus using Mutate", "Grizzly Bears");
        setChoice(playerA, false); // put on top

        activateAbility(3, PhaseStep.PRECOMBAT_MAIN, playerA,
                "{2}, {T}: Exile another target creature you control", "Sea-Dasher Octopus");
        setChoice(playerA, true); // return now

        setStrictChooseMode(true);
        setStopAt(3, PhaseStep.BEGIN_COMBAT);
        execute();

        assertPermanentCount(playerA, "Sea-Dasher Octopus", 1);
        assertPermanentCount(playerA, "Grizzly Bears", 1);
        assertCounterCount(playerA, "Sea-Dasher Octopus", CounterType.VIGILANCE, 0);
        assertCounterCount(playerA, "Sea-Dasher Octopus", CounterType.LIFELINK, 0);
        assertCounterCount(playerA, "Grizzly Bears", CounterType.VIGILANCE, 0);
        assertCounterCount(playerA, "Grizzly Bears", CounterType.LIFELINK, 0);
        assertExileCount(playerA, 0);
    }

    @Test
    public void test_ExileAndReturnAtNextEndStepWithCountersAndMutated_GilraenDunedainProtector() {
        // {2}, {T}: Exile another target creature you control. You may return that card to the battlefield
        // under its owner's control. If you don't, at the beginning of the next end step, return that card
        // to the battlefield under its owner's control with a vigilance counter and a lifelink counter on it.
        addCard(Zone.BATTLEFIELD, playerA, "Gilraen, Dunedain Protector");
        addCard(Zone.BATTLEFIELD, playerA, "Plains", 2);
        //
        addCard(Zone.BATTLEFIELD, playerA, "Grizzly Bears"); // 2/2
        // Mutate {1}{U}
        addCard(Zone.HAND, playerA, "Sea-Dasher Octopus"); // {1}{U} mutate
        addCard(Zone.BATTLEFIELD, playerA, "Island", 2);

        activateManaAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Add {U}", 2);
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Sea-Dasher Octopus using Mutate", "Grizzly Bears");
        setChoice(playerA, false); // put on top

        activateAbility(3, PhaseStep.PRECOMBAT_MAIN, playerA,
                "{2}, {T}: Exile another target creature you control", "Sea-Dasher Octopus");
        setChoice(playerA, false); // return at next end step with counters

        setStrictChooseMode(true);
        setStopAt(4, PhaseStep.UPKEEP);
        execute();

        assertPermanentCount(playerA, "Sea-Dasher Octopus", 1);
        assertPermanentCount(playerA, "Grizzly Bears", 1);
        assertCounterCount(playerA, "Sea-Dasher Octopus", CounterType.VIGILANCE, 1);
        assertCounterCount(playerA, "Sea-Dasher Octopus", CounterType.LIFELINK, 1);
        assertCounterCount(playerA, "Grizzly Bears", CounterType.VIGILANCE, 1);
        assertCounterCount(playerA, "Grizzly Bears", CounterType.LIFELINK, 1);
        assertExileCount(playerA, 0);
    }

    @Test
    public void test_ExileAndReturnNowAndMelded_GilraenDunedainProtector() {
        // {2}, {T}: Exile another target creature you control. You may return that card to the battlefield
        // under its owner's control. If you don't, at the beginning of the next end step, return that card
        // to the battlefield under its owner's control with a vigilance counter and a lifelink counter on it.
        addCard(Zone.BATTLEFIELD, playerA, "Gilraen, Dunedain Protector");
        addCard(Zone.BATTLEFIELD, playerA, "Plains", 2);
        //
        // {3}{R}{R}, {T}: If you both own and control this land and a creature named Hanweir Garrison,
        // exile them, then meld them into Hanweir, the Writhing Township.
        addCard(Zone.BATTLEFIELD, playerA, "Hanweir Battlements");
        // (Melds with Hanweir Battlements.)
        addCard(Zone.BATTLEFIELD, playerA, "Hanweir Garrison");
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 5);

        activateManaAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Add {R}", 5);
        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{3}{R}{R}");
        setChoice(playerA, "Hanweir Garrison"); // choose permanent to meld with

        activateAbility(3, PhaseStep.PRECOMBAT_MAIN, playerA,
                "{2}, {T}: Exile another target creature you control", "Hanweir, the Writhing Township");
        setChoice(playerA, true); // return now

        setStrictChooseMode(true);
        setStopAt(3, PhaseStep.BEGIN_COMBAT);
        execute();

        assertPermanentCount(playerA, "Hanweir, the Writhing Township", 0);
        assertPermanentCount(playerA, "Hanweir Garrison", 1);
        assertPermanentCount(playerA, "Hanweir Battlements", 1);
        assertCounterCount(playerA, "Hanweir Garrison", CounterType.VIGILANCE, 0);
        assertCounterCount(playerA, "Hanweir Battlements", CounterType.VIGILANCE, 0);
        assertExileCount(playerA, 0);
    }

    @Test
    public void test_ExileAndReturnAtNextEndStepWithCountersAndMelded_GilraenDunedainProtector() {
        // {2}, {T}: Exile another target creature you control. You may return that card to the battlefield
        // under its owner's control. If you don't, at the beginning of the next end step, return that card
        // to the battlefield under its owner's control with a vigilance counter and a lifelink counter on it.
        addCard(Zone.BATTLEFIELD, playerA, "Gilraen, Dunedain Protector");
        addCard(Zone.BATTLEFIELD, playerA, "Plains", 2);
        //
        // {3}{R}{R}, {T}: If you both own and control this land and a creature named Hanweir Garrison,
        // exile them, then meld them into Hanweir, the Writhing Township.
        addCard(Zone.BATTLEFIELD, playerA, "Hanweir Battlements");
        // (Melds with Hanweir Battlements.)
        addCard(Zone.BATTLEFIELD, playerA, "Hanweir Garrison");
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 5);

        activateManaAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Add {R}", 5);
        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{3}{R}{R}");
        setChoice(playerA, "Hanweir Garrison"); // choose permanent to meld with

        activateAbility(3, PhaseStep.PRECOMBAT_MAIN, playerA,
                "{2}, {T}: Exile another target creature you control", "Hanweir, the Writhing Township");
        setChoice(playerA, false); // return at next end step with counters

        setStrictChooseMode(true);
        setStopAt(4, PhaseStep.UPKEEP);
        execute();

        assertPermanentCount(playerA, "Hanweir, the Writhing Township", 0);
        assertPermanentCount(playerA, "Hanweir Garrison", 1);
        assertPermanentCount(playerA, "Hanweir Battlements", 1);
        assertCounterCount(playerA, "Hanweir Garrison", CounterType.VIGILANCE, 1);
        assertCounterCount(playerA, "Hanweir Garrison", CounterType.LIFELINK, 1);
        assertCounterCount(playerA, "Hanweir Battlements", CounterType.VIGILANCE, 1);
        assertCounterCount(playerA, "Hanweir Battlements", CounterType.LIFELINK, 1);
        assertExileCount(playerA, 0);
    }
}
