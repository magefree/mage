package org.mage.test.cards.single.c20;

import mage.constants.PhaseStep;
import mage.constants.Zone;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestCommanderDuelBase;

/**
 * @author JayDi85
 */
public class DeflectingSwatTest extends CardTestCommanderDuelBase {

    @Test
    public void test_MutatedCommanderOver_CastFree() {
        // If you control a commander, you may cast this spell without paying its mana cost.
        // You may choose new targets for target spell or ability.
        addCard(Zone.HAND, playerA, "Deflecting Swat"); // {2}{R}
        //
        // Mutate {2}{U/B}{G}{G}
        addCard(Zone.COMMAND, playerA, "Brokkos, Apex of Forever"); // {2}{B}{G}{U}, 6/6
        addCard(Zone.BATTLEFIELD, playerA, "Swamp", 1);
        addCard(Zone.BATTLEFIELD, playerA, "Forest", 4);
        addCard(Zone.BATTLEFIELD, playerA, "Grizzly Bears"); // bear 2/2, mutate target
        // Lightning Bolt deals 3 damage to any target.
        addCard(Zone.HAND, playerB, "Lightning Bolt", 2); // {R}
        addCard(Zone.BATTLEFIELD, playerB, "Mountain", 2);

        // Turn 2: before mutating commander onto battlefield, Deflecting Swat cannot be cast without red mana
        castSpell(2, PhaseStep.PRECOMBAT_MAIN, playerB, "Lightning Bolt", playerA);
        checkPlayableAbility("cannot cast before commander enters battlefield", 2, PhaseStep.PRECOMBAT_MAIN, playerA, "Cast Deflecting Swat", false);
        waitStackResolved(2, PhaseStep.PRECOMBAT_MAIN);

        // Turn 3: mutate Brokkos over Grizzly Bears (uses all 5 lands, leaving 0 mana)
        castSpell(3, PhaseStep.PRECOMBAT_MAIN, playerA, "Brokkos, Apex of Forever using Mutate", "Grizzly Bears");
        setChoice(playerA, false); // put mutating commander on top
        waitStackResolved(3, PhaseStep.PRECOMBAT_MAIN);

        // Turn 4: merged permanent is a commander, so Deflecting Swat can be cast free with all lands tapped
        castSpell(4, PhaseStep.PRECOMBAT_MAIN, playerB, "Lightning Bolt", playerA);
        checkPlayableAbility("can cast with mutated commander on top", 4, PhaseStep.PRECOMBAT_MAIN, playerA, "Cast Deflecting Swat", true);
        castSpell(4, PhaseStep.PRECOMBAT_MAIN, playerA, "Deflecting Swat", "Lightning Bolt");
        setChoice(playerA, "Cast without paying its mana cost"); // cast free via controlling a commander
        setChoice(playerA, true); // choose new targets
        addTarget(playerA, playerB); // redirect Lightning Bolt to playerB

        setStrictChooseMode(true);
        setStopAt(4, PhaseStep.BEGIN_COMBAT);
        execute();

        assertGraveyardCount(playerA, "Deflecting Swat", 1);
        assertLife(playerA, 40 - 3);
        assertLife(playerB, 40 - 3);
    }

    @Test
    public void test_MutatedCommanderUnder_CastFree() {
        // If you control a commander, you may cast this spell without paying its mana cost.
        // You may choose new targets for target spell or ability.
        addCard(Zone.HAND, playerA, "Deflecting Swat"); // {2}{R}
        //
        // Mutate {2}{U/B}{G}{G}
        addCard(Zone.COMMAND, playerA, "Brokkos, Apex of Forever"); // {2}{B}{G}{U}, 6/6
        addCard(Zone.BATTLEFIELD, playerA, "Swamp", 1);
        addCard(Zone.BATTLEFIELD, playerA, "Forest", 4);
        addCard(Zone.BATTLEFIELD, playerA, "Grizzly Bears"); // bear 2/2, mutate target
        // Lightning Bolt deals 3 damage to any target.
        addCard(Zone.HAND, playerB, "Lightning Bolt"); // {R}
        addCard(Zone.BATTLEFIELD, playerB, "Mountain", 1);

        // Turn 1: mutate Brokkos under Grizzly Bears (uses all 5 lands, leaving 0 mana)
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Brokkos, Apex of Forever using Mutate", "Grizzly Bears");
        setChoice(playerA, true); // put mutating commander underneath
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);

        // Turn 2: merged permanent with commander underneath is still a commander
        castSpell(2, PhaseStep.PRECOMBAT_MAIN, playerB, "Lightning Bolt", playerA);
        checkPlayableAbility("can cast with mutated commander underneath", 2, PhaseStep.PRECOMBAT_MAIN, playerA, "Cast Deflecting Swat", true);
        castSpell(2, PhaseStep.PRECOMBAT_MAIN, playerA, "Deflecting Swat", "Lightning Bolt");
        setChoice(playerA, "Cast without paying its mana cost"); // cast free via controlling a commander
        setChoice(playerA, true); // choose new targets
        addTarget(playerA, playerB); // redirect Lightning Bolt to playerB

        setStrictChooseMode(true);
        setStopAt(2, PhaseStep.BEGIN_COMBAT);
        execute();

        assertGraveyardCount(playerA, "Deflecting Swat", 1);
        assertLife(playerA, 40);
        assertLife(playerB, 40 - 3);
    }

    @Test
    public void test_NonCommanderMutatedOverCommander_CastFree() {
        // If you control a commander, you may cast this spell without paying its mana cost.
        // You may choose new targets for target spell or ability.
        addCard(Zone.HAND, playerA, "Deflecting Swat"); // {2}{R}
        //
        addCard(Zone.COMMAND, playerA, "Brokkos, Apex of Forever"); // {2}{B}{G}{U}, 6/6
        addCard(Zone.BATTLEFIELD, playerA, "Swamp", 1);
        addCard(Zone.BATTLEFIELD, playerA, "Island", 1);
        addCard(Zone.BATTLEFIELD, playerA, "Forest", 3);
        // Mutate {3}{U}; Whenever this creature mutates, draw a card.
        addCard(Zone.HAND, playerA, "Dreamtail Heron"); // {4}{U}, 3/4
        addCard(Zone.BATTLEFIELD, playerA, "Island", 1);
        addCard(Zone.BATTLEFIELD, playerA, "Forest", 3);
        // Lightning Bolt deals 3 damage to any target.
        addCard(Zone.HAND, playerB, "Lightning Bolt"); // {R}
        addCard(Zone.BATTLEFIELD, playerB, "Mountain", 1);

        // Turn 1: cast commander normally, then mutate Dreamtail Heron over it (uses all 9 lands)
        activateManaAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Add {B}", 1); // pay Brokkos
        activateManaAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Add {U}", 1);
        activateManaAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Add {G}", 3);
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Brokkos, Apex of Forever");
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Dreamtail Heron using Mutate", "Brokkos, Apex of Forever");
        setChoice(playerA, false); // put Dreamtail Heron on top of commander
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);

        // Turn 2: merged permanent is still playerA's commander
        castSpell(2, PhaseStep.PRECOMBAT_MAIN, playerB, "Lightning Bolt", playerA);
        checkPlayableAbility("can cast with non-commander mutated over commander", 2, PhaseStep.PRECOMBAT_MAIN, playerA, "Cast Deflecting Swat", true);
        castSpell(2, PhaseStep.PRECOMBAT_MAIN, playerA, "Deflecting Swat", "Lightning Bolt");
        setChoice(playerA, "Cast without paying its mana cost"); // cast free via controlling a commander
        setChoice(playerA, true); // choose new targets
        addTarget(playerA, playerB); // redirect Lightning Bolt to playerB

        setStrictChooseMode(true);
        setStopAt(2, PhaseStep.BEGIN_COMBAT);
        execute();

        assertGraveyardCount(playerA, "Deflecting Swat", 1);
        assertLife(playerA, 40);
        assertLife(playerB, 40 - 3);
    }

    @Test
    public void test_OpponentsCommanderYouControl_CastFree() {
        // Deflecting Swat ruling:
        // It doesn't matter whose commander you control. Any one will do.
        // If you have two commanders, you just need to control one of them.
        // (2020-04-17)

        // If you control a commander, you may cast this spell without paying its mana cost.
        // You may choose new targets for target spell or ability.
        addCard(Zone.HAND, playerA, "Deflecting Swat"); // {2}{R}
        //
        // Enchant creature; You control enchanted creature.
        addCard(Zone.HAND, playerA, "Control Magic"); // {2}{U}{U}
        addCard(Zone.BATTLEFIELD, playerA, "Island", 4);
        addCard(Zone.COMMAND, playerB, "Balduvian Bears"); // {1}{G}, bear 2/2
        addCard(Zone.BATTLEFIELD, playerB, "Forest", 2);
        // Lightning Bolt deals 3 damage to any target.
        addCard(Zone.HAND, playerB, "Lightning Bolt", 2); // {R}
        addCard(Zone.BATTLEFIELD, playerB, "Mountain", 2);

        // Turn 2: playerB casts their commander; playerA still cannot cast Deflecting Swat without red mana
        castSpell(2, PhaseStep.PRECOMBAT_MAIN, playerB, "Balduvian Bears");
        waitStackResolved(2, PhaseStep.PRECOMBAT_MAIN);

        castSpell(2, PhaseStep.PRECOMBAT_MAIN, playerB, "Lightning Bolt", playerA);
        checkPlayableAbility("cannot cast when opponent controls commander", 2, PhaseStep.PRECOMBAT_MAIN, playerA, "Cast Deflecting Swat", false);
        waitStackResolved(2, PhaseStep.PRECOMBAT_MAIN);

        // Turn 3: playerA steals playerB's commander (taps all 4 Islands, leaving 0 mana)
        castSpell(3, PhaseStep.PRECOMBAT_MAIN, playerA, "Control Magic", "Balduvian Bears");
        waitStackResolved(3, PhaseStep.PRECOMBAT_MAIN);

        // Turn 4: controlling opponent's commander enables free cast
        castSpell(4, PhaseStep.PRECOMBAT_MAIN, playerB, "Lightning Bolt", playerA);
        checkPlayableAbility("can cast when controlling opponent's commander", 4, PhaseStep.PRECOMBAT_MAIN, playerA, "Cast Deflecting Swat", true);
        castSpell(4, PhaseStep.PRECOMBAT_MAIN, playerA, "Deflecting Swat", "Lightning Bolt");
        setChoice(playerA, "Cast without paying its mana cost"); // cast free via controlling opponent's commander
        setChoice(playerA, true); // choose new targets
        addTarget(playerA, playerB); // redirect Lightning Bolt to playerB

        setStrictChooseMode(true);
        setStopAt(4, PhaseStep.BEGIN_COMBAT);
        execute();

        assertGraveyardCount(playerA, "Deflecting Swat", 1);
        assertLife(playerA, 40 - 3);
        assertLife(playerB, 40 - 3);
    }

    @Test
    public void test_PhasedOutCommander_CannotCastFree() {
        // If you control a commander, you may cast this spell without paying its mana cost.
        // You may choose new targets for target spell or ability.
        addCard(Zone.HAND, playerA, "Deflecting Swat"); // {2}{R}
        //
        addCard(Zone.COMMAND, playerA, "Balduvian Bears"); // {1}{G}, bear 2/2
        addCard(Zone.BATTLEFIELD, playerA, "Forest", 2);
        // Target artifact, creature, or land phases out.
        addCard(Zone.HAND, playerB, "Reality Ripple"); // {1}{U}
        addCard(Zone.BATTLEFIELD, playerB, "Island", 2);
        // Lightning Bolt deals 3 damage to any target.
        addCard(Zone.HAND, playerB, "Lightning Bolt", 2); // {R}
        addCard(Zone.BATTLEFIELD, playerB, "Mountain", 2);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Balduvian Bears");
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);

        // While commander is phased in, Deflecting Swat can be cast free
        castSpell(2, PhaseStep.PRECOMBAT_MAIN, playerB, "Lightning Bolt", playerA);
        checkPlayableAbility("castable while commander is phased in", 2, PhaseStep.PRECOMBAT_MAIN, playerA, "Cast Deflecting Swat", true);
        waitStackResolved(2, PhaseStep.PRECOMBAT_MAIN);

        activateManaAbility(2, PhaseStep.POSTCOMBAT_MAIN, playerB, "{T}: Add {U}", 2); // pay Reality Ripple by Islands only
        castSpell(2, PhaseStep.POSTCOMBAT_MAIN, playerB, "Reality Ripple", "Balduvian Bears");
        waitStackResolved(2, PhaseStep.POSTCOMBAT_MAIN);

        // While commander is phased out, Deflecting Swat cannot be cast without red mana
        castSpell(2, PhaseStep.POSTCOMBAT_MAIN, playerB, "Lightning Bolt", playerA);
        checkPlayableAbility("not castable while commander is phased out", 2, PhaseStep.POSTCOMBAT_MAIN, playerA, "Cast Deflecting Swat", false);

        setStrictChooseMode(true);
        setStopAt(2, PhaseStep.END_TURN);
        execute();

        assertHandCount(playerA, "Deflecting Swat", 1);
        assertLife(playerA, 40 - 3 - 3);
    }

    @Test
    public void test_CloneOfCommander_CannotCastFree() {
        // If you control a commander, you may cast this spell without paying its mana cost.
        // You may choose new targets for target spell or ability.
        addCard(Zone.HAND, playerA, "Deflecting Swat"); // {2}{R}
        //
        // You may have Clone enter as a copy of any creature on the battlefield.
        addCard(Zone.HAND, playerA, "Clone"); // {3}{U}
        addCard(Zone.BATTLEFIELD, playerA, "Island", 4);
        addCard(Zone.COMMAND, playerA, "Isamaru, Hound of Konda"); // {W}, 2/2
        addCard(Zone.BATTLEFIELD, playerA, "Plains", 1);
        addCard(Zone.COMMAND, playerB, "Balduvian Bears"); // {1}{G}, bear 2/2
        addCard(Zone.BATTLEFIELD, playerB, "Forest", 2);
        // Lightning Bolt deals 3 damage to any target.
        addCard(Zone.HAND, playerB, "Lightning Bolt", 2); // {R}
        addCard(Zone.BATTLEFIELD, playerB, "Mountain", 2);

        castSpell(2, PhaseStep.PRECOMBAT_MAIN, playerB, "Balduvian Bears");
        waitStackResolved(2, PhaseStep.PRECOMBAT_MAIN);

        activateManaAbility(3, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Add {U}", 4); // pay Clone by Islands only
        castSpell(3, PhaseStep.PRECOMBAT_MAIN, playerA, "Clone");
        setChoice(playerA, true); // enter as a copy
        setChoice(playerA, "Balduvian Bears"); // copy opponent's commander
        waitStackResolved(3, PhaseStep.PRECOMBAT_MAIN);

        // A copy of a commander is not a commander, so Deflecting Swat cannot be cast free
        castSpell(4, PhaseStep.PRECOMBAT_MAIN, playerB, "Lightning Bolt", playerA);
        checkPlayableAbility("clone of commander does not enable free cast", 4, PhaseStep.PRECOMBAT_MAIN, playerA, "Cast Deflecting Swat", false);
        waitStackResolved(4, PhaseStep.PRECOMBAT_MAIN);

        castSpell(5, PhaseStep.PRECOMBAT_MAIN, playerA, "Isamaru, Hound of Konda");
        waitStackResolved(5, PhaseStep.PRECOMBAT_MAIN);

        castSpell(6, PhaseStep.PRECOMBAT_MAIN, playerB, "Lightning Bolt", playerA);
        checkPlayableAbility("real commander enables free cast", 6, PhaseStep.PRECOMBAT_MAIN, playerA, "Cast Deflecting Swat", true);

        setStrictChooseMode(true);
        setStopAt(6, PhaseStep.BEGIN_COMBAT);
        execute();

        assertHandCount(playerA, "Deflecting Swat", 1);
    }

    @Test
    public void test_MeldedCommander_CastFree() {
        // Gisela, the Broken Blade ruling:
        // In a Commander game, your commander may be Bruna, the Fading Light or Gisela, the Broken Blade,
        // and the other may be in your deck. If they meld into Brisela, Voice of Nightmares, Brisela will
        // also be your commander; but if Brisela leaves the battlefield, only the card chosen as your
        // commander at the start of the game may be put into the command zone.
        // (2016-07-13)

        // If you control a commander, you may cast this spell without paying its mana cost.
        // You may choose new targets for target spell or ability.
        addCard(Zone.HAND, playerA, "Deflecting Swat"); // {2}{R}
        //
        // (Melds with Gisela, the Broken Blade.)
        addCard(Zone.COMMAND, playerA, "Bruna, the Fading Light"); // {5}{W}{W}, 5/7
        addCard(Zone.BATTLEFIELD, playerA, "Plains", 7);
        // At the beginning of your end step, if you both own and control Gisela and a creature named Bruna, the Fading Light,
        // exile them, then meld them into Brisela, Voice of Nightmares.
        addCard(Zone.BATTLEFIELD, playerA, "Gisela, the Broken Blade"); // 4/3
        // Lava Axe deals 5 damage to target player or planeswalker.
        addCard(Zone.HAND, playerB, "Lava Axe"); // {4}{R}, MV 5 (not blocked by Brisela)
        addCard(Zone.BATTLEFIELD, playerB, "Mountain", 5);

        // Turn 1: cast commander Bruna (taps all 7 Plains), then meld at end step into Brisela
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Bruna, the Fading Light");
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);
        setChoice(playerA, "Bruna, the Fading Light"); // choose Bruna to meld with Gisela

        // Turn 2: melded commander Brisela enables free cast with all Plains tapped
        castSpell(2, PhaseStep.PRECOMBAT_MAIN, playerB, "Lava Axe", playerA);
        checkPlayableAbility("can cast with melded commander", 2, PhaseStep.PRECOMBAT_MAIN, playerA, "Cast Deflecting Swat", true);
        castSpell(2, PhaseStep.PRECOMBAT_MAIN, playerA, "Deflecting Swat", "Lava Axe");
        setChoice(playerA, "Cast without paying its mana cost"); // cast free via controlling melded commander
        setChoice(playerA, true); // choose new targets
        addTarget(playerA, playerB); // redirect Lava Axe to playerB

        setStrictChooseMode(true);
        setStopAt(2, PhaseStep.BEGIN_COMBAT);
        execute();

        assertPermanentCount(playerA, "Brisela, Voice of Nightmares", 1);
        assertGraveyardCount(playerA, "Deflecting Swat", 1);
        assertLife(playerA, 40);
        assertLife(playerB, 40 - 5);
    }
}
