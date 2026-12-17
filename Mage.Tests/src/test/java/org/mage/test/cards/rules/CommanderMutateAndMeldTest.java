package org.mage.test.cards.rules;

import mage.constants.PhaseStep;
import mage.constants.Zone;
import mage.counters.CounterType;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestCommanderDuelBase;

/**
 * 903.3
 * Each deck has a legendary card designated as its commander. That card must be either (a) a
 * creature card, (b) a Vehicle card, or (c) a Spacecraft card with one or more power/toughness
 * boxes. This designation is not a characteristic of the object represented by the card; rather,
 * it is an attribute of the card itself. The card retains this designation even when it changes
 * zones.
 * Example: A commander that's been turned face down (due to Ixidron's effect, for example) is
 * still a commander. A commander that's copying another card (due to Cytoshape's effect, for
 * example) is still a commander. A permanent that's copying a commander (such as a Body Double,
 * for example, copying a commander in a player's graveyard) is not a commander.
 * <p>
 * 903.3b
 * If a player's commander is a meld card and it's melded with the other member of its meld pair,
 * the resulting melded permanent is that player's commander.
 * <p>
 * 903.3c
 * If a player's commander is a component of a merged permanent, the resulting merged permanent is
 * that player's commander.
 * <p>
 * 903.3d
 * If an effect refers to controlling a commander, it refers to a permanent on the battlefield
 * that is a commander. If an effect refers to casting a commander, it refers to a spell that is
 * a commander. If an effect refers to a commander in a specific zone, it refers to a card in that
 * zone that is a commander.
 * <p>
 * 903.10a
 * A player who's been dealt 21 or more combat damage by the same commander over the course of the
 * game loses the game. (This is a state-based action. See rule 704.)
 *
 * @author JayDi85
 */
public class CommanderMutateAndMeldTest extends CardTestCommanderDuelBase {

    @Test
    public void test_ControlYourCommander_Mutated_LoyalApprentice() {
        // Lieutenant - At the beginning of combat on your turn, if you control your commander,
        // create a 1/1 colorless Thopter artifact creature token with flying. That token gains haste until end of turn.
        addCard(Zone.BATTLEFIELD, playerA, "Loyal Apprentice");
        //
        // Mutate {2}{U/B}{G}{G}
        addCard(Zone.COMMAND, playerA, "Brokkos, Apex of Forever"); // {2}{B}{G}{U}, 6/6
        addCard(Zone.BATTLEFIELD, playerA, "Underground Sea", 1);
        addCard(Zone.BATTLEFIELD, playerA, "Forest", 4);
        addCard(Zone.BATTLEFIELD, playerA, "Grizzly Bears"); // bear 2/2, mutate target

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Brokkos, Apex of Forever using Mutate", "Grizzly Bears");
        setChoice(playerA, false); // put mutating commander on top

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        assertPermanentCount(playerA, "Thopter Token", 1);
    }

    @Test
    public void test_ControlYourCommander_OpponentsCommander_LoyalApprentice() {
        // Lieutenant - At the beginning of combat on your turn, if you control your commander,
        // create a 1/1 colorless Thopter artifact creature token with flying. That token gains haste until end of turn.
        addCard(Zone.BATTLEFIELD, playerA, "Loyal Apprentice");
        //
        // Enchant creature; You control enchanted creature.
        addCard(Zone.HAND, playerA, "Control Magic"); // {2}{U}{U}
        addCard(Zone.BATTLEFIELD, playerA, "Island", 4);
        addCard(Zone.COMMAND, playerB, "Balduvian Bears"); // {1}{G}, bear 2/2
        addCard(Zone.BATTLEFIELD, playerB, "Forest", 2);

        castSpell(2, PhaseStep.PRECOMBAT_MAIN, playerB, "Balduvian Bears");

        // Controlling an opponent's commander does not satisfy "your commander"
        castSpell(3, PhaseStep.PRECOMBAT_MAIN, playerA, "Control Magic", "Balduvian Bears");

        setStrictChooseMode(true);
        setStopAt(3, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        assertPermanentCount(playerA, "Balduvian Bears", 1);
        assertPermanentCount(playerA, "Thopter Token", 0);
    }

    @Test
    public void test_ControlYourCommander_PhasedOut_LoyalApprentice() {
        // Lieutenant - At the beginning of combat on your turn, if you control your commander,
        // create a 1/1 colorless Thopter artifact creature token with flying. That token gains haste until end of turn.
        addCard(Zone.BATTLEFIELD, playerA, "Loyal Apprentice");
        //
        addCard(Zone.COMMAND, playerA, "Balduvian Bears"); // {1}{G}, bear 2/2
        addCard(Zone.BATTLEFIELD, playerA, "Forest", 2);
        // Target artifact, creature, or land phases out.
        addCard(Zone.HAND, playerB, "Reality Ripple"); // {1}{U}
        addCard(Zone.BATTLEFIELD, playerB, "Island", 2);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Balduvian Bears");
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerB, "Reality Ripple", "Balduvian Bears");

        // Turn 1 combat: phased-out commander does not trigger Loyal Apprentice
        checkPermanentCount("no Thopter while commander phased out", 1, PhaseStep.POSTCOMBAT_MAIN, playerA, "Thopter Token", 0);

        // Turn 3 combat: commander phased back in during playerA's untap step, so Loyal Apprentice triggers
        setStrictChooseMode(true);
        setStopAt(3, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        assertPermanentCount(playerA, "Thopter Token", 1);
    }

    @Test
    public void test_SacrificeCommander_Mutated_TeveshSzatDoomOfFools() {
        // +1: You may sacrifice another creature or planeswalker. If you do, draw two cards,
        // then draw another card if the sacrificed permanent was a commander.
        addCard(Zone.BATTLEFIELD, playerA, "Tevesh Szat, Doom of Fools");
        //
        // Mutate {2}{U/B}{G}{G}
        addCard(Zone.COMMAND, playerA, "Brokkos, Apex of Forever"); // {2}{B}{G}{U}, 6/6
        addCard(Zone.BATTLEFIELD, playerA, "Underground Sea", 1);
        addCard(Zone.BATTLEFIELD, playerA, "Forest", 4);
        addCard(Zone.BATTLEFIELD, playerA, "Grizzly Bears"); // bear 2/2, mutate target

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Brokkos, Apex of Forever using Mutate", "Grizzly Bears");
        setChoice(playerA, false); // put mutating commander on top
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);

        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "+1: You may sacrifice another creature or planeswalker");
        setChoice(playerA, "Brokkos, Apex of Forever"); // sacrifice mutated commander
        setChoice(playerA, false); // keep commander in graveyard instead of moving to command zone

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertHandCount(playerA, 2 + 1); // draw two + one extra for commander
    }

    @Test
    public void test_SacrificeCommander_OpponentsCommander_TeveshSzatDoomOfFools() {
        // +1: You may sacrifice another creature or planeswalker. If you do, draw two cards,
        // then draw another card if the sacrificed permanent was a commander.
        addCard(Zone.BATTLEFIELD, playerA, "Tevesh Szat, Doom of Fools");
        //
        // Enchant creature; You control enchanted creature.
        addCard(Zone.HAND, playerA, "Control Magic"); // {2}{U}{U}
        addCard(Zone.BATTLEFIELD, playerA, "Island", 4);
        addCard(Zone.COMMAND, playerB, "Balduvian Bears"); // {1}{G}, bear 2/2
        addCard(Zone.BATTLEFIELD, playerB, "Forest", 2);

        castSpell(2, PhaseStep.PRECOMBAT_MAIN, playerB, "Balduvian Bears");

        castSpell(3, PhaseStep.PRECOMBAT_MAIN, playerA, "Control Magic", "Balduvian Bears");
        waitStackResolved(3, PhaseStep.PRECOMBAT_MAIN);

        activateAbility(3, PhaseStep.PRECOMBAT_MAIN, playerA, "+1: You may sacrifice another creature or planeswalker");
        setChoice(playerA, "Balduvian Bears"); // sacrifice opponent's commander
        setChoice(playerB, true); // return commander to command zone

        setStrictChooseMode(true);
        setStopAt(3, PhaseStep.BEGIN_COMBAT);
        execute();

        assertHandCount(playerA, 1 + 2 + 1); // turn 3 draw + draw two + one extra for commander
    }

    @Test
    public void test_AttackWithCommander_Mutated_NerivCracklingVanguard() {
        removeAllCardsFromLibrary(playerA);

        // Whenever Neriv attacks, exile a number of cards from the top of your library equal to the number of
        // differently named tokens you control. During any turn you attacked with a commander, you may play those cards.
        addCard(Zone.BATTLEFIELD, playerA, "Neriv, Crackling Vanguard"); // 4/5
        //
        // Create two 1/1 white Soldier creature tokens.
        addCard(Zone.HAND, playerA, "Raise the Alarm"); // {1}{W}
        addCard(Zone.BATTLEFIELD, playerA, "Plains", 2);
        // Mutate {2}{U/B}{G}{G}
        addCard(Zone.COMMAND, playerA, "Brokkos, Apex of Forever"); // {2}{B}{G}{U}, 6/6
        addCard(Zone.BATTLEFIELD, playerA, "Swamp", 1);
        addCard(Zone.BATTLEFIELD, playerA, "Forest", 4);
        addCard(Zone.BATTLEFIELD, playerA, "Grizzly Bears"); // bear 2/2, mutate target
        // Lightning Bolt deals 3 damage to any target.
        addCard(Zone.LIBRARY, playerA, "Lightning Bolt"); // {R}, exiled by Neriv trigger
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 1);

        activateManaAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Add {W}", 2); // pay Raise the Alarm by Plains only
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Raise the Alarm");
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);

        activateManaAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Add {B}", 1); // pay Brokkos mutate
        activateManaAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Add {G}", 4);
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Brokkos, Apex of Forever using Mutate", "Grizzly Bears");
        setChoice(playerA, false); // put mutating commander on top
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);

        attack(1, playerA, "Neriv, Crackling Vanguard", playerB);
        attack(1, playerA, "Brokkos, Apex of Forever", playerB);

        castSpell(1, PhaseStep.POSTCOMBAT_MAIN, playerA, "Lightning Bolt", playerB);

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertGraveyardCount(playerA, "Lightning Bolt", 1);
        assertLife(playerB, 40 - 4 - 6 - 3); // Neriv 4 + Brokkos 6 + Lightning Bolt 3
    }

    @Test
    public void test_CommanderManaValue_Mutated_StingingStudy() {
        // You draw X cards and you lose X life, where X is the mana value of a commander you own
        // on the battlefield or in the command zone.
        addCard(Zone.HAND, playerA, "Stinging Study"); // {4}{B}
        addCard(Zone.BATTLEFIELD, playerA, "Swamp", 5);
        //
        // Mutate {1}{B}{G}{U}
        addCard(Zone.COMMAND, playerA, "Otrimi, the Ever-Playful"); // {3}{B}{G}{U}, MV 6
        addCard(Zone.BATTLEFIELD, playerA, "Island", 1);
        addCard(Zone.BATTLEFIELD, playerA, "Forest", 1);
        addCard(Zone.BATTLEFIELD, playerA, "Swamp", 2);
        addCard(Zone.BATTLEFIELD, playerA, "Grizzly Bears"); // bear 2/2, mutate target

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Otrimi, the Ever-Playful using Mutate", "Grizzly Bears");
        setChoice(playerA, false); // put mutating commander on top
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);

        castSpell(1, PhaseStep.POSTCOMBAT_MAIN, playerA, "Stinging Study");
        setChoice(playerA, "6"); // choose mutated commander Otrimi's mana value

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertHandCount(playerA, 6);
        assertLife(playerA, 40 - 6);
    }

    @Test
    public void test_CommanderCombatDamage_Melded_Brisela() {
        // Gisela, the Broken Blade ruling:
        // In a Commander game, your commander may be Bruna, the Fading Light or Gisela, the Broken Blade,
        // and the other may be in your deck. If they meld into Brisela, Voice of Nightmares, Brisela will
        // also be your commander; but if Brisela leaves the battlefield, only the card chosen as your
        // commander at the start of the game may be put into the command zone.
        // (2016-07-13)

        // (Melds with Gisela, the Broken Blade.)
        addCard(Zone.COMMAND, playerA, "Bruna, the Fading Light"); // {5}{W}{W}, 5/7
        addCard(Zone.BATTLEFIELD, playerA, "Plains", 7);
        //
        // At the beginning of your end step, if you both own and control Gisela and a creature named
        // Bruna, the Fading Light, exile them, then meld them into Brisela, Voice of Nightmares.
        addCard(Zone.HAND, playerA, "Gisela, the Broken Blade"); // {2}{W}{W}, 4/3

        setLife(playerB, 100); // keep above 0 life so loss can only come from 21 commander combat damage

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Bruna, the Fading Light");

        // Turn 3: Bruna deals 5 combat damage, then melds with Gisela into Brisela (9/10) at end step
        attack(3, playerA, "Bruna, the Fading Light", playerB);

        castSpell(3, PhaseStep.POSTCOMBAT_MAIN, playerA, "Gisela, the Broken Blade");
        setChoice(playerA, "Bruna, the Fading Light"); // choose Bruna to meld with Gisela

        // Turn 5: Brisela with +7/+7 deals 16 combat damage (5 + 16 = 21 total commander combat damage)
        addCounters(5, PhaseStep.PRECOMBAT_MAIN, playerA, "Brisela, Voice of Nightmares", CounterType.P1P1, 7);
        attack(5, playerA, "Brisela, Voice of Nightmares", playerB);

        setStrictChooseMode(true);
        setStopAt(5, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        assertLostTheGame(playerB);
    }

    @Test
    public void test_CommanderCombatDamage_MeldedNonCommander_Brisela() {
        // (Melds with Gisela, the Broken Blade.)
        addCard(Zone.HAND, playerA, "Bruna, the Fading Light"); // {5}{W}{W}, 5/7, non-commander
        addCard(Zone.BATTLEFIELD, playerA, "Plains", 7);
        //
        // At the beginning of your end step, if you both own and control Gisela and a creature named
        // Bruna, the Fading Light, exile them, then meld them into Brisela, Voice of Nightmares.
        addCard(Zone.BATTLEFIELD, playerA, "Gisela, the Broken Blade"); // 4/3, non-commander

        setLife(playerB, 100);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Bruna, the Fading Light");
        setChoice(playerA, "Bruna, the Fading Light"); // choose Bruna to meld with Gisela

        // Turn 3: non-commander Brisela with +12/+12 deals 21 combat damage without causing commander damage loss
        addCounters(3, PhaseStep.PRECOMBAT_MAIN, playerA, "Brisela, Voice of Nightmares", CounterType.P1P1, 12);
        attack(3, playerA, "Brisela, Voice of Nightmares", playerB);

        setStrictChooseMode(true);
        setStopAt(3, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        assertHasNotLostTheGame(playerB);
        assertLife(playerB, 100 - 21);
    }
}
