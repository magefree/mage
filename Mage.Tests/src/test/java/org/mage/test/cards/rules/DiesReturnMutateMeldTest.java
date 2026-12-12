package org.mage.test.cards.rules;

import mage.constants.PhaseStep;
import mage.constants.Zone;
import mage.counters.CounterType;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestPlayerBase;

/**
 * 400.7. An object that moves from one zone to another becomes a new object with no memory of, or
 * relation to, its previous existence.
 * <p>
 * 713.8c If an effect can find the new object that a melded permanent becomes as it leaves the
 * battlefield, it finds both cards. (See rule 400.7.) If that effect causes actions to be taken
 * upon those cards, the same actions are taken upon each of them.
 * <p>
 * 731.3c If an effect can find the new object that a merged permanent becomes as it leaves the
 * battlefield, it finds all of those objects. (See rule 400.7.) If that effect causes actions to
 * be taken upon those objects, the same actions are taken upon each of them.
 *
 * @author JayDi85
 */
public class DiesReturnMutateMeldTest extends CardTestPlayerBase {

    @Test
    public void test_DiesAttachedReturnToHandAndMutated_DemonicVigor() {
        // When enchanted creature dies, return that card to its owner's hand.
        addCard(Zone.HAND, playerA, "Demonic Vigor"); // {B}
        addCard(Zone.BATTLEFIELD, playerA, "Swamp", 1);
        addCard(Zone.BATTLEFIELD, playerA, "Grizzly Bears");
        // Mutate {1}{U}
        addCard(Zone.HAND, playerA, "Sea-Dasher Octopus");
        addCard(Zone.BATTLEFIELD, playerA, "Island", 2);
        // Destroy target creature.
        addCard(Zone.HAND, playerB, "Murder"); // {1}{B}{B}
        addCard(Zone.BATTLEFIELD, playerB, "Swamp", 3);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Sea-Dasher Octopus using Mutate", "Grizzly Bears");
        setChoice(playerA, true); // under Grizzly Bears

        castSpell(3, PhaseStep.PRECOMBAT_MAIN, playerA, "Demonic Vigor", "Grizzly Bears");
        waitStackResolved(3, PhaseStep.PRECOMBAT_MAIN);

        castSpell(3, PhaseStep.POSTCOMBAT_MAIN, playerB, "Murder", "Grizzly Bears");

        setStrictChooseMode(true);
        setStopAt(3, PhaseStep.END_TURN);
        execute();

        assertHandCount(playerA, "Grizzly Bears", 1);
        assertHandCount(playerA, "Sea-Dasher Octopus", 1);
        assertGraveyardCount(playerA, "Demonic Vigor", 1);
    }

    @Test
    public void test_DiesAttachedReturnToHandAndMelded_SqueesEmbrace() {
        // When enchanted creature dies, return that card to its owner's hand.
        addCard(Zone.HAND, playerA, "Squee's Embrace"); // {R}{W}
        addCard(Zone.BATTLEFIELD, playerA, "Plains", 1);
        // {3}{R}{R}, {T}: If you both own and control this land and a creature named Hanweir Garrison,
        // exile them, then meld them into Hanweir, the Writhing Township.
        addCard(Zone.BATTLEFIELD, playerA, "Hanweir Battlements");
        // (Melds with Hanweir Battlements.)
        addCard(Zone.BATTLEFIELD, playerA, "Hanweir Garrison");
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 5);
        // Destroy target creature.
        addCard(Zone.HAND, playerB, "Murder"); // {1}{B}{B}
        addCard(Zone.BATTLEFIELD, playerB, "Swamp", 3);

        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{3}{R}{R}");
        setChoice(playerA, "Hanweir Garrison");

        castSpell(3, PhaseStep.PRECOMBAT_MAIN, playerA, "Squee's Embrace", "Hanweir, the Writhing Township");
        waitStackResolved(3, PhaseStep.PRECOMBAT_MAIN);

        castSpell(3, PhaseStep.POSTCOMBAT_MAIN, playerB, "Murder", "Hanweir, the Writhing Township");
        setChoice(playerA, "Hanweir Garrison"); // graveyard order (713.8a)

        setStrictChooseMode(true);
        setStopAt(3, PhaseStep.END_TURN);
        execute();

        assertHandCount(playerA, "Hanweir Garrison", 1);
        assertHandCount(playerA, "Hanweir Battlements", 1);
        assertGraveyardCount(playerA, "Squee's Embrace", 1);
    }

    @Test
    public void test_DiesAttachedReturnToHandAndExiledInResponse_DemonicVigor() {
        // When enchanted creature dies, return that card to its owner's hand.
        addCard(Zone.HAND, playerA, "Demonic Vigor"); // {B}
        addCard(Zone.BATTLEFIELD, playerA, "Swamp", 1);
        addCard(Zone.BATTLEFIELD, playerA, "Grizzly Bears");
        // {G}: Exile target card from a graveyard.
        addCard(Zone.BATTLEFIELD, playerB, "Scavenging Ooze");
        addCard(Zone.BATTLEFIELD, playerB, "Forest", 2);
        // Destroy target creature.
        addCard(Zone.HAND, playerB, "Murder"); // {1}{B}{B}
        addCard(Zone.BATTLEFIELD, playerB, "Swamp", 3);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Demonic Vigor", "Grizzly Bears");
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);

        castSpell(1, PhaseStep.POSTCOMBAT_MAIN, playerB, "Murder", "Grizzly Bears");
        activateAbility(1, PhaseStep.POSTCOMBAT_MAIN, playerB, "{G}: Exile target card", "Grizzly Bears", "When enchanted creature dies");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertExileCount(playerA, "Grizzly Bears", 1);
        assertHandCount(playerA, "Grizzly Bears", 0);
    }

    @Test
    public void test_DiesOrExiledWithCoinCounterAndMutated_AthreosShroudVeiled() {
        // At the beginning of your end step, put a coin counter on another target creature.
        // Whenever a creature with a coin counter on it dies or is put into exile, return that card to the battlefield under your control.
        addCard(Zone.BATTLEFIELD, playerA, "Athreos, Shroud-Veiled");
        // Destroy target creature.
        addCard(Zone.HAND, playerA, "Murder"); // {1}{B}{B}
        addCard(Zone.BATTLEFIELD, playerA, "Swamp", 3);
        addCard(Zone.BATTLEFIELD, playerB, "Grizzly Bears");
        // Mutate {1}{U}
        addCard(Zone.HAND, playerB, "Sea-Dasher Octopus");
        addCard(Zone.BATTLEFIELD, playerB, "Island", 2);

        // Turn 1 end step: Athreos puts a coin counter on Grizzly Bears
        addTarget(playerA, "Grizzly Bears");

        // Turn 2: playerB mutates Sea-Dasher Octopus under Grizzly Bears (keeps coin counter)
        castSpell(2, PhaseStep.PRECOMBAT_MAIN, playerB, "Sea-Dasher Octopus using Mutate", "Grizzly Bears");
        setChoice(playerB, true); // under Grizzly Bears
        waitStackResolved(2, PhaseStep.PRECOMBAT_MAIN);

        castSpell(2, PhaseStep.POSTCOMBAT_MAIN, playerA, "Murder", "Grizzly Bears");

        setStrictChooseMode(true);
        setStopAt(2, PhaseStep.END_TURN);
        execute();

        assertPermanentCount(playerA, "Grizzly Bears", 1);
        assertPermanentCount(playerA, "Sea-Dasher Octopus", 1);
        assertGraveyardCount(playerB, 0);
    }

    @Test
    public void test_DiesOrExiledWithCoinCounterAndMelded_AthreosShroudVeiled() {
        // At the beginning of your end step, put a coin counter on another target creature.
        // Whenever a creature with a coin counter on it dies or is put into exile, return that card to the battlefield under your control.
        addCard(Zone.BATTLEFIELD, playerA, "Athreos, Shroud-Veiled");
        // Exile target creature. Its controller gains life equal to its power.
        addCard(Zone.HAND, playerA, "Swords to Plowshares"); // {W}
        addCard(Zone.BATTLEFIELD, playerA, "Plains", 1);
        // {3}{R}{R}, {T}: If you both own and control this land and a creature named Hanweir Garrison,
        // exile them, then meld them into Hanweir, the Writhing Township.
        addCard(Zone.BATTLEFIELD, playerB, "Hanweir Battlements");
        // (Melds with Hanweir Battlements.)
        addCard(Zone.BATTLEFIELD, playerB, "Hanweir Garrison");
        addCard(Zone.BATTLEFIELD, playerB, "Mountain", 5);

        // Turn 1 end step: Athreos puts a coin counter on Hanweir Garrison
        addTarget(playerA, "Hanweir Garrison");

        // Turn 2: playerB melds into Hanweir, the Writhing Township
        activateAbility(2, PhaseStep.PRECOMBAT_MAIN, playerB, "{3}{R}{R}");
        setChoice(playerB, "Hanweir Garrison");

        // Turn 3 end step: Athreos puts a coin counter on Hanweir, the Writhing Township
        addTarget(playerA, "Hanweir, the Writhing Township");

        // Turn 4: exile Hanweir, the Writhing Township
        castSpell(4, PhaseStep.PRECOMBAT_MAIN, playerA, "Swords to Plowshares", "Hanweir, the Writhing Township");

        setStrictChooseMode(true);
        setStopAt(4, PhaseStep.BEGIN_COMBAT);
        execute();

        assertPermanentCount(playerA, "Hanweir Garrison", 1);
        assertPermanentCount(playerA, "Hanweir Battlements", 1);
        assertExileCount(playerB, 0);
    }

    @Test
    public void test_DiesRemoveCountersReturnAndMutated_MagnanimousMagistrate() {
        // Enters with five reprieve counters.
        // Whenever another nontoken creature you control dies, if its mana value was 1 or greater,
        // you may remove that many reprieve counters from Magnanimous Magistrate. If you do, return that card to the battlefield under its owner's control.
        addCard(Zone.BATTLEFIELD, playerA, "Magnanimous Magistrate");
        addCard(Zone.BATTLEFIELD, playerA, "Grizzly Bears"); // MV 2
        // Mutate {1}{U}
        addCard(Zone.HAND, playerA, "Sea-Dasher Octopus");
        addCard(Zone.BATTLEFIELD, playerA, "Island", 2);
        // Destroy target creature.
        addCard(Zone.HAND, playerB, "Murder"); // {1}{B}{B}
        addCard(Zone.BATTLEFIELD, playerB, "Swamp", 3);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Sea-Dasher Octopus using Mutate", "Grizzly Bears");
        setChoice(playerA, true); // under Grizzly Bears (top MV = 2)
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);

        castSpell(1, PhaseStep.POSTCOMBAT_MAIN, playerB, "Murder", "Grizzly Bears");
        setChoice(playerA, true); // remove 2 reprieve counters

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertCounterCount(playerA, "Magnanimous Magistrate", CounterType.REPRIEVE, 5 - 2);
        assertPermanentCount(playerA, "Grizzly Bears", 1);
        assertPermanentCount(playerA, "Sea-Dasher Octopus", 1);
    }

    @Test
    public void test_DiesRemoveCountersReturnAndMelded_MagnanimousMagistrate() {
        // Enters with five reprieve counters.
        // Whenever another nontoken creature you control dies, if its mana value was 1 or greater,
        // you may remove that many reprieve counters from Magnanimous Magistrate. If you do, return that card to the battlefield under its owner's control.
        addCard(Zone.BATTLEFIELD, playerA, "Magnanimous Magistrate");
        // {3}{R}{R}, {T}: If you both own and control this land and a creature named Hanweir Garrison,
        // exile them, then meld them into Hanweir, the Writhing Township.
        addCard(Zone.BATTLEFIELD, playerA, "Hanweir Battlements"); // MV 0
        // (Melds with Hanweir Battlements.)
        addCard(Zone.BATTLEFIELD, playerA, "Hanweir Garrison"); // MV 3
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 5);
        // Destroy target creature.
        addCard(Zone.HAND, playerB, "Murder"); // {1}{B}{B}
        addCard(Zone.BATTLEFIELD, playerB, "Swamp", 3);

        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{3}{R}{R}");
        setChoice(playerA, "Hanweir Garrison");
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);

        castSpell(1, PhaseStep.POSTCOMBAT_MAIN, playerB, "Murder", "Hanweir, the Writhing Township");
        setChoice(playerA, "Hanweir Garrison"); // graveyard order (713.8a)
        setChoice(playerA, true); // remove 3 reprieve counters

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertCounterCount(playerA, "Magnanimous Magistrate", CounterType.REPRIEVE, 5 - 3);
        assertPermanentCount(playerA, "Hanweir Garrison", 1);
        assertPermanentCount(playerA, "Hanweir Battlements", 1);
    }

    @Test
    public void test_DiesOpponentCreatureWithMinusCounterAndMutated_Necroskitter() {
        // Whenever a creature an opponent controls with a -1/-1 counter on it dies, you may return that card to the battlefield under your control.
        addCard(Zone.BATTLEFIELD, playerA, "Necroskitter");
        // Destroy target creature.
        addCard(Zone.HAND, playerA, "Murder"); // {1}{B}{B}
        addCard(Zone.BATTLEFIELD, playerA, "Swamp", 3);
        addCard(Zone.BATTLEFIELD, playerB, "Grizzly Bears");
        // Mutate {1}{U}
        addCard(Zone.HAND, playerB, "Sea-Dasher Octopus");
        addCard(Zone.BATTLEFIELD, playerB, "Island", 2);

        castSpell(2, PhaseStep.PRECOMBAT_MAIN, playerB, "Sea-Dasher Octopus using Mutate", "Grizzly Bears");
        setChoice(playerB, true); // under Grizzly Bears
        waitStackResolved(2, PhaseStep.PRECOMBAT_MAIN);

        addCounters(2, PhaseStep.POSTCOMBAT_MAIN, playerB, "Grizzly Bears", CounterType.M1M1, 1);
        castSpell(2, PhaseStep.POSTCOMBAT_MAIN, playerA, "Murder", "Grizzly Bears");
        setChoice(playerA, true); // return that card

        setStrictChooseMode(true);
        setStopAt(2, PhaseStep.END_TURN);
        execute();

        assertPermanentCount(playerA, "Grizzly Bears", 1);
        assertPermanentCount(playerA, "Sea-Dasher Octopus", 1);
        assertGraveyardCount(playerB, 0);
    }

    @Test
    public void test_DiesOpponentCreatureWithMinusCounterAndMelded_Necroskitter() {
        // Whenever a creature an opponent controls with a -1/-1 counter on it dies, you may return that card to the battlefield under your control.
        addCard(Zone.BATTLEFIELD, playerA, "Necroskitter");
        // Destroy target creature.
        addCard(Zone.HAND, playerA, "Murder"); // {1}{B}{B}
        addCard(Zone.BATTLEFIELD, playerA, "Swamp", 3);
        // {3}{R}{R}, {T}: If you both own and control this land and a creature named Hanweir Garrison,
        // exile them, then meld them into Hanweir, the Writhing Township.
        addCard(Zone.BATTLEFIELD, playerB, "Hanweir Battlements");
        // (Melds with Hanweir Battlements.)
        addCard(Zone.BATTLEFIELD, playerB, "Hanweir Garrison");
        addCard(Zone.BATTLEFIELD, playerB, "Mountain", 5);

        activateAbility(2, PhaseStep.PRECOMBAT_MAIN, playerB, "{3}{R}{R}");
        setChoice(playerB, "Hanweir Garrison");
        waitStackResolved(2, PhaseStep.PRECOMBAT_MAIN);

        addCounters(2, PhaseStep.POSTCOMBAT_MAIN, playerB, "Hanweir, the Writhing Township", CounterType.M1M1, 1);
        castSpell(2, PhaseStep.POSTCOMBAT_MAIN, playerA, "Murder", "Hanweir, the Writhing Township");
        setChoice(playerB, "Hanweir Garrison"); // graveyard order (713.8a)
        setChoice(playerA, true); // return that card

        setStrictChooseMode(true);
        setStopAt(2, PhaseStep.END_TURN);
        execute();

        assertPermanentCount(playerA, "Hanweir Garrison", 1);
        assertPermanentCount(playerA, "Hanweir Battlements", 1);
        assertGraveyardCount(playerB, 0);
    }

    @Test
    public void test_DiesAttachedReturnAndMayPayAndMutated_PuppetMaster() {
        // When enchanted creature dies, return that card to its owner's hand.
        // If that card is returned to its owner's hand this way, you may pay {U}{U}{U}. If you do, return Puppet Master to its owner's hand.
        addCard(Zone.HAND, playerA, "Puppet Master"); // {U}{U}{U}
        addCard(Zone.BATTLEFIELD, playerA, "Island", 8);
        addCard(Zone.BATTLEFIELD, playerA, "Grizzly Bears");
        // Mutate {1}{U}
        addCard(Zone.HAND, playerA, "Sea-Dasher Octopus");
        // Destroy target creature.
        addCard(Zone.HAND, playerB, "Murder"); // {1}{B}{B}
        addCard(Zone.BATTLEFIELD, playerB, "Swamp", 3);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Sea-Dasher Octopus using Mutate", "Grizzly Bears");
        setChoice(playerA, true); // under Grizzly Bears
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Puppet Master", "Grizzly Bears");
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);

        castSpell(1, PhaseStep.POSTCOMBAT_MAIN, playerB, "Murder", "Grizzly Bears");
        setChoice(playerA, true); // pay {U}{U}{U}

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertHandCount(playerA, "Grizzly Bears", 1);
        assertHandCount(playerA, "Sea-Dasher Octopus", 1);
        assertHandCount(playerA, "Puppet Master", 1);
    }

    @Test
    public void test_DiesAttachedReturnAndExiledInResponse_PuppetMaster() {
        // Puppet Master ruling:
        // You only get the opportunity to pay {U}{U}{U} (and thus to return Puppet Master to its owner's hand)
        // if the creature card actually gets returned to its owner's hand. If it isn't (for instance, if it was
        // removed from the graveyard prior to this ability resolving), you don't get the option to pay.
        // (2008-05-01)
        // When enchanted creature dies, return that card to its owner's hand.
        // If that card is returned to its owner's hand this way, you may pay {U}{U}{U}. If you do, return Puppet Master to its owner's hand.
        addCard(Zone.HAND, playerA, "Puppet Master"); // {U}{U}{U}
        addCard(Zone.BATTLEFIELD, playerA, "Island", 6);
        addCard(Zone.BATTLEFIELD, playerA, "Grizzly Bears");
        // {G}: Exile target card from a graveyard.
        addCard(Zone.BATTLEFIELD, playerB, "Scavenging Ooze");
        addCard(Zone.BATTLEFIELD, playerB, "Forest", 2);
        // Destroy target creature.
        addCard(Zone.HAND, playerB, "Murder"); // {1}{B}{B}
        addCard(Zone.BATTLEFIELD, playerB, "Swamp", 3);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Puppet Master", "Grizzly Bears");
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);

        castSpell(1, PhaseStep.POSTCOMBAT_MAIN, playerB, "Murder", "Grizzly Bears");
        activateAbility(1, PhaseStep.POSTCOMBAT_MAIN, playerB, "{G}: Exile target card", "Grizzly Bears", "When enchanted creature dies");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        // No pay prompt, Puppet Master stays in graveyard
        assertExileCount(playerA, "Grizzly Bears", 1);
        assertGraveyardCount(playerA, "Puppet Master", 1);
        assertHandCount(playerA, 0);
    }
}
