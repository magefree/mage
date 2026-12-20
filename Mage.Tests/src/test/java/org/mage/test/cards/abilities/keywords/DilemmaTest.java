package org.mage.test.cards.abilities.keywords;

import mage.constants.PhaseStep;
import mage.constants.Zone;
import mage.counters.CounterType;
import org.junit.Test;
import org.mage.test.player.TestPlayer;
import org.mage.test.serverside.base.CardTestPlayerBaseWithAIHelps;

/**
 * 700.17
 * Some abilities trigger when a player "faces a dilemma." A player faces a dilemma whenever they
 * choose one or more modes for a spell or ability. Some effects refer to whether a player has
 * "faced a dilemma this turn." This means that player has chosen one or more modes for a spell or
 * ability this turn. An effect that refers to the number of dilemmas a player has faced in a turn
 * counts the number of spells and/or abilities the player has chosen one or more modes for that
 * turn.
 * <p>
 * 700.2a
 * The controller of a modal spell or activated ability chooses the mode(s) as part of casting
 * that spell or activating that ability. If one of the modes would be illegal (due to an
 * inability to choose legal targets, for example), that mode can't be chosen. (See rule 601.2b.)
 * <p>
 * 700.2b
 * The controller of a modal triggered ability chooses the mode(s) as part of putting that ability
 * on the stack. If one of the modes would be illegal (due to an inability to choose legal
 * targets, for example), that mode can't be chosen. If no mode is chosen, the ability is removed
 * from the stack. (See rule 603.3c.)
 * <p>
 * 700.2e
 * Some spells and abilities specify that a player other than their controller chooses a mode for
 * it. In that case, the other player does so when the spell or ability's controller normally
 * would do so. If there is more than one other player who could make such a choice, the spell or
 * ability's controller decides which of those players will make the choice.
 * <p>
 * 700.2g
 * A copy of a modal spell or ability copies the mode(s) chosen for it. The controller of the copy
 * can't choose a different mode. (See rule 707.10.)
 * <p>
 * 700.2h
 * Some modal spells have one or more modes with a cost listed before the effect of that mode.
 * This indicates that the mode has an additional cost that must be paid as the spell is cast if
 * that mode is chosen. If more than one such mode is chosen, all additional costs must be paid to
 * cast that spell. Paying these costs follows the rules for paying additional costs in rules
 * 601.2b and 601.2f-h.
 * <p>
 * 700.2i
 * Some modal spells have one or more pawprint symbols ({P}) rather than bullet points, as well as
 * an instruction to choose up to a specified number of {P} "worth of modes." While casting such a
 * spell, its controller can choose any number of modes such that the total number of pawprint
 * symbols listed for the chosen modes is not greater than the specified number.
 * <p>
 * 603.3c
 * If a triggered ability is modal, its controller announces the mode choice when putting the
 * ability on the stack. If one of the modes would be illegal (due to an inability to choose legal
 * targets, for example), that mode can't be chosen. If no mode is chosen, the ability is removed
 * from the stack. (See rule 700.2.)
 *
 * @author BrandonPurvis, JayDi85
 */
public class DilemmaTest extends CardTestPlayerBaseWithAIHelps {

    @Test
    public void test_ModalSpell_TriggersAndResolvesFirst() {
        // Melkotian Adjudicator ruling:
        // An ability that triggers whenever a player faces a dilemma will resolve before the spell or
        // ability that caused it to trigger. It resolves even if that spell or ability is countered or
        // otherwise leaves the stack without resolving.
        // (2026-10-07)

        // Whenever you face a dilemma, put a +1/+1 counter on this creature.
        addCard(Zone.BATTLEFIELD, playerA, "Melkotian Adjudicator");
        // Choose one -- Permanents you control gain indestructible until end of turn.
        addCard(Zone.HAND, playerA, "Boros Charm"); // {R}{W}
        addCard(Zone.BATTLEFIELD, playerA, "Plateau", 2);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Boros Charm");
        setModeChoice(playerA, "2"); // indestructible
        checkStackSize("after cast", 1, PhaseStep.PRECOMBAT_MAIN, playerA, 2);
        checkStackObject("after cast", 1, PhaseStep.PRECOMBAT_MAIN, playerA, "Whenever you face a dilemma", 1);
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN, true); // dilemma trigger resolves first
        checkPermanentCounters("after trigger", 1, PhaseStep.PRECOMBAT_MAIN, playerA, "Melkotian Adjudicator", CounterType.P1P1, 1);
        checkStackObject("after trigger", 1, PhaseStep.PRECOMBAT_MAIN, playerA, "Cast Boros Charm", 1);

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertGraveyardCount(playerA, "Boros Charm", 1);
        assertCounterCount(playerA, "Melkotian Adjudicator", CounterType.P1P1, 1);
    }

    @Test
    public void test_ModalSpellCountered_TriggerStillResolves() {
        // Seven of Nine ruling:
        // As long as you choose one or more modes for a spell or ability, you've faced a dilemma. It
        // doesn't matter if that spell or ability goes on to resolve or not.
        // (2026-10-07)

        // Whenever you face a dilemma, draw a card.
        addCard(Zone.BATTLEFIELD, playerA, "Seven of Nine");
        // Choose one -- Permanents you control gain indestructible until end of turn.
        addCard(Zone.HAND, playerA, "Boros Charm"); // {R}{W}
        addCard(Zone.BATTLEFIELD, playerA, "Plateau", 2);
        // Counter target spell.
        addCard(Zone.HAND, playerB, "Counterspell"); // {U}{U}
        addCard(Zone.BATTLEFIELD, playerB, "Island", 2);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Boros Charm");
        setModeChoice(playerA, "2"); // indestructible
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerB, "Counterspell", "Boros Charm");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertGraveyardCount(playerA, "Boros Charm", 1);
        assertGraveyardCount(playerB, "Counterspell", 1);
        assertHandCount(playerA, 0 + 1); // drew from Seven of Nine despite counter
    }

    @Test
    public void test_ModalActivatedAbility_TriggersAndResolvesFirst() {
        // Whenever you face a dilemma, put a +1/+1 counter on this creature.
        addCard(Zone.BATTLEFIELD, playerA, "Melkotian Adjudicator");
        // {1}{G}, {T}: Choose one -- You gain 3 life.
        addCard(Zone.BATTLEFIELD, playerA, "Bow of Nylea");
        addCard(Zone.BATTLEFIELD, playerA, "Forest", 2);

        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{1}{G}, {T}:");
        setModeChoice(playerA, "3"); // gain 3 life
        checkStackSize("after activation", 1, PhaseStep.PRECOMBAT_MAIN, playerA, 2);
        checkStackObject("after activation", 1, PhaseStep.PRECOMBAT_MAIN, playerA, "Whenever you face a dilemma", 1);
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN, true); // dilemma trigger resolves first
        checkPermanentCounters("after trigger", 1, PhaseStep.PRECOMBAT_MAIN, playerA, "Melkotian Adjudicator", CounterType.P1P1, 1);
        checkStackObject("after trigger", 1, PhaseStep.PRECOMBAT_MAIN, playerA, "{1}{G}, {T}:", 1);

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertLife(playerA, 20 + 3);
        assertCounterCount(playerA, "Melkotian Adjudicator", CounterType.P1P1, 1);
    }

    @Test
    public void test_ModalTriggeredAbility_TriggersAndResolvesFirst() {
        // Whenever you face a dilemma, put a +1/+1 counter on this creature.
        addCard(Zone.BATTLEFIELD, playerA, "Melkotian Adjudicator");
        // When this creature enters, choose one -- You gain 3 life.
        addCard(Zone.HAND, playerA, "Charming Prince"); // {1}{W}
        addCard(Zone.BATTLEFIELD, playerA, "Plains", 2);

        // Creature spell itself is not modal; ETB trigger is modal
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Charming Prince");
        setModeChoice(playerA, "2"); // gain 3 life
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN, true); // Charming Prince enters, ETB trigger goes on stack
        checkStackSize("after enters", 1, PhaseStep.PRECOMBAT_MAIN, playerA, 2);
        checkStackObject("after enters", 1, PhaseStep.PRECOMBAT_MAIN, playerA, "Whenever you face a dilemma", 1);
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN, true); // dilemma trigger resolves first
        checkPermanentCounters("after trigger", 1, PhaseStep.PRECOMBAT_MAIN, playerA, "Melkotian Adjudicator", CounterType.P1P1, 1);
        checkStackObject("after trigger", 1, PhaseStep.PRECOMBAT_MAIN, playerA, "When {this} enters", 1);

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertLife(playerA, 20 + 3);
        assertCounterCount(playerA, "Melkotian Adjudicator", CounterType.P1P1, 1);
    }

    @Test
    public void test_MultipleModesAndEntwine_CountAsOneDilemmaEach() {
        // Melkotian Adjudicator ruling:
        // If a player chooses more than one mode for a spell or ability, that player still faced only
        // one dilemma.
        // (2026-10-07)

        // Whenever you face a dilemma, put a +1/+1 counter on this creature.
        addCard(Zone.BATTLEFIELD, playerA, "Melkotian Adjudicator");
        // Choose two -- Tap all creatures your opponents control. / Draw a card.
        addCard(Zone.HAND, playerA, "Cryptic Command"); // {1}{U}{U}{U}
        addCard(Zone.BATTLEFIELD, playerA, "Island", 4);
        // Choose one -- 3 damage to target creature / 3 damage to target player or planeswalker; Entwine {2}
        addCard(Zone.HAND, playerA, "Barbed Lightning"); // {2}{R} + {2} entwine
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 5);
        addCard(Zone.BATTLEFIELD, playerB, "Grizzly Bears"); // 2/2 target for Barbed Lightning

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Cryptic Command");
        setModeChoice(playerA, "3"); // tap opponents' creatures
        setModeChoice(playerA, "4"); // draw a card
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);
        checkPermanentCounters("two modes", 1, PhaseStep.PRECOMBAT_MAIN, playerA, "Melkotian Adjudicator", CounterType.P1P1, 1);

        castSpell(3, PhaseStep.PRECOMBAT_MAIN, playerA, "Barbed Lightning");
        setChoice(playerA, true); // pay entwine to choose both modes
        addTarget(playerA, "Grizzly Bears"); // mode 1 target
        addTarget(playerA, playerB); // mode 2 target

        setStrictChooseMode(true);
        setStopAt(3, PhaseStep.END_TURN);
        execute();

        assertGraveyardCount(playerB, "Grizzly Bears", 1);
        assertLife(playerB, 20 - 3);
        assertCounterCount(playerA, "Melkotian Adjudicator", CounterType.P1P1, 1 + 1); // Cryptic + Barbed Lightning
    }

    @Test
    public void test_SpreeAndTiered_TriggerOnceEach() {
        // Melkotian Adjudicator ruling:
        // A spell or ability is modal if it has two or more options in a bulleted list and
        // instructions for a player to choose a number of those options, such as "Choose one" or
        // "Choose one or more." Each of those options is a mode. Spells with spree or tiered are modal
        // spells.
        // (2026-10-07)

        // Whenever you face a dilemma, put a +1/+1 counter on this creature.
        addCard(Zone.BATTLEFIELD, playerA, "Melkotian Adjudicator");
        // Spree: +{1} Destroy target artifact / +{1} Destroy target enchantment / +{1} +1/+1 counter on each creature target player controls
        addCard(Zone.HAND, playerA, "Requisition Raid"); // {W} + {1} + {1}
        addCard(Zone.BATTLEFIELD, playerA, "Plains", 3);
        // Tiered: Cure {0} -- Target permanent gains hexproof and indestructible until end of turn.
        addCard(Zone.HAND, playerA, "Restoration Magic"); // {W} + {0}
        addCard(Zone.BATTLEFIELD, playerA, "Tundra", 1);
        addCard(Zone.BATTLEFIELD, playerB, "Sol Ring"); // artifact target for Spree mode 1

        // Spree with two modes chosen counts as one dilemma
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Requisition Raid");
        setModeChoice(playerA, "1"); // destroy artifact
        setModeChoice(playerA, "3"); // +1/+1 counter on each creature target player controls
        setModeChoice(playerA, TestPlayer.MODE_SKIP); // done choosing Spree modes
        addTarget(playerA, "Sol Ring"); // mode 1 target
        addTarget(playerA, playerA); // mode 3 target
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);
        // 1 from dilemma trigger + 1 from Requisition Raid mode 3
        checkPermanentCounters("after spree", 1, PhaseStep.PRECOMBAT_MAIN, playerA, "Melkotian Adjudicator", CounterType.P1P1, 1 + 1);

        // Tiered counts as one dilemma
        castSpell(1, PhaseStep.POSTCOMBAT_MAIN, playerA, "Restoration Magic");
        setModeChoice(playerA, "1"); // Cure {0}
        addTarget(playerA, "Melkotian Adjudicator"); // mode 1 target

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertGraveyardCount(playerB, "Sol Ring", 1);
        assertCounterCount(playerA, "Melkotian Adjudicator", CounterType.P1P1, 1 + 1 + 1); // Spree dilemma + Raid effect + Tiered dilemma
    }

    @Test
    public void test_Pawprint_ZeroModesNoDilemma_MultiModeOneDilemma() {
        // Melkotian Adjudicator ruling:
        // If a player chooses no modes for a spell or ability, the player did not face a dilemma. This
        // can happen because the instruction to choose modes for the spell or ability is optional
        // ("You may choose one," or similar) or because there are no legal modes to choose for a modal
        // triggered ability.
        // (2026-10-07)

        // Whenever you face a dilemma, put a +1/+1 counter on this creature.
        addCard(Zone.BATTLEFIELD, playerA, "Melkotian Adjudicator");
        // Choose up to five {P} worth of modes.
        // {P} Each player sacrifices a creature / {P}{P} Draw a card for each creature you controlled that died / {P}{P}{P} Each opponent loses X life
        addCard(Zone.HAND, playerA, "Season of Loss", 2); // {3}{B}{B} each
        addCard(Zone.BATTLEFIELD, playerA, "Swamp", 5);
        addCard(Zone.BATTLEFIELD, playerA, "Scrubland", 5);

        // Zero modes chosen: no dilemma
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Season of Loss");
        setModeChoice(playerA, TestPlayer.MODE_SKIP); // choose 0 pawprints worth of modes
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);
        checkPermanentCounters("zero pawprint modes", 1, PhaseStep.PRECOMBAT_MAIN, playerA, "Melkotian Adjudicator", CounterType.P1P1, 0);

        // Two modes chosen (2 + 3 = 5 pawprints): one dilemma
        castSpell(1, PhaseStep.POSTCOMBAT_MAIN, playerA, "Season of Loss");
        setModeChoice(playerA, "2"); // {P}{P} draw for creatures that died
        setModeChoice(playerA, "3"); // {P}{P}{P} opponents lose life

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertGraveyardCount(playerA, "Season of Loss", 2);
        assertCounterCount(playerA, "Melkotian Adjudicator", CounterType.P1P1, 1);
    }

    @Test
    public void test_OpponentChoosesModes_OpponentFacesDilemma() {
        // Whenever you face a dilemma, put a +1/+1 counter on this creature.
        addCard(Zone.BATTLEFIELD, playerA, "Melkotian Adjudicator");
        // Whenever you face a dilemma, put a +1/+1 counter on this creature.
        addCard(Zone.BATTLEFIELD, playerB, "Melkotian Adjudicator");
        // An opponent chooses one -- You draw three cards / Destroy up to two target creatures that player controls...
        addCard(Zone.HAND, playerA, "Fatal Lore"); // {2}{B}{B}
        addCard(Zone.BATTLEFIELD, playerA, "Swamp", 4);
        // Choose one -- Permanents you control gain indestructible until end of turn.
        addCard(Zone.HAND, playerA, "Boros Charm"); // {R}{W}
        addCard(Zone.BATTLEFIELD, playerA, "Plateau", 2);

        // Opponent chooses the mode, so only opponent faces the dilemma
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Fatal Lore");
        setChoice(playerA, playerB.getName()); // opponent who chooses the mode
        setModeChoice(playerB, "1"); // playerA draws three cards
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);
        checkPermanentCounters("chooser", 1, PhaseStep.PRECOMBAT_MAIN, playerB, "Melkotian Adjudicator", CounterType.P1P1, 1);
        checkPermanentCounters("caster", 1, PhaseStep.PRECOMBAT_MAIN, playerA, "Melkotian Adjudicator", CounterType.P1P1, 0);

        // Controller chooses the mode, so opponent's Adjudicator does not trigger
        castSpell(3, PhaseStep.PRECOMBAT_MAIN, playerA, "Boros Charm");
        setModeChoice(playerA, "2"); // indestructible

        setStrictChooseMode(true);
        setStopAt(3, PhaseStep.END_TURN);
        execute();

        assertCounterCount(playerA, "Melkotian Adjudicator", CounterType.P1P1, 1);
        assertCounterCount(playerB, "Melkotian Adjudicator", CounterType.P1P1, 1);
    }

    @Test
    public void test_OpponentChoosesModes_AI_FatalLore() {
        // Regression test: AI must not preselect modes on "an opponent chooses" spells
        // (avoids skipping opponent choice, firing FACED_DILEMMA for the caster, and NPE in FatalLoreAdjuster).

        // Whenever you face a dilemma, draw a card.
        addCard(Zone.BATTLEFIELD, playerA, "Seven of Nine");
        // Whenever you face a dilemma, draw a card.
        addCard(Zone.BATTLEFIELD, playerB, "Seven of Nine");
        // An opponent chooses one -- You draw three cards / Destroy up to two target creatures that player controls...
        addCard(Zone.HAND, playerA, "Fatal Lore"); // {2}{B}{B}
        addCard(Zone.BATTLEFIELD, playerA, "Swamp", 4);
        addCard(Zone.BATTLEFIELD, playerB, "Grizzly Bears"); // 2/2 creature for mode 2

        // AI casts Fatal Lore; opponent chooses mode 2 and faces the dilemma
        aiPlayPriority(1, PhaseStep.PRECOMBAT_MAIN, playerA);
        setModeChoice(playerB, "2"); // destroy up to two target creatures playerB controls; playerB draws up to 3
        setChoiceAmount(playerB, 1); // playerB chooses to draw 1 card from Fatal Lore

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertGraveyardCount(playerA, "Fatal Lore", 1);
        assertGraveyardCount(playerB, "Grizzly Bears", 1); // AI destroyed Grizzly Bears
        assertHandCount(playerA, 0); // playerA did not face a dilemma
        assertHandCount(playerB, 0 + 1 + 1); // 1 from Seven of Nine dilemma trigger + 1 from Fatal Lore
    }

    @Test
    public void test_OpponentChoosesModes_AI_Misfortune_Mode1() {
        // Whenever you face a dilemma, put a +1/+1 counter on this creature. (2/1)
        addCard(Zone.BATTLEFIELD, playerA, "Melkotian Adjudicator");
        // Whenever you face a dilemma, put a +1/+1 counter on this creature. (2/1)
        addCard(Zone.BATTLEFIELD, playerB, "Melkotian Adjudicator");
        // An opponent chooses one --
        // * You put a +1/+1 counter on each creature you control and gain 4 life.
        // * You put a -1/-1 counter on each creature that player controls and Misfortune deals 4 damage to that player.
        addCard(Zone.HAND, playerA, "Misfortune"); // {1}{B}{R}{G}
        addCard(Zone.BATTLEFIELD, playerA, "Swamp", 1);
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 1);
        addCard(Zone.BATTLEFIELD, playerA, "Forest", 2);

        // AI casts Misfortune; playerB chooses mode 1 and faces the dilemma
        aiPlayPriority(1, PhaseStep.PRECOMBAT_MAIN, playerA);
        setModeChoice(playerB, "1"); // playerA puts a +1/+1 counter on each creature they control and gains 4 life

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertGraveyardCount(playerA, "Misfortune", 1);
        assertLife(playerA, 20 + 4);
        assertCounterCount(playerA, "Melkotian Adjudicator", CounterType.P1P1, 0 + 1); // from Misfortune only, no dilemma
        assertCounterCount(playerB, "Melkotian Adjudicator", CounterType.P1P1, 0 + 1); // from the dilemma
    }

    @Test
    public void test_OpponentChoosesModes_AI_Misfortune_Mode2() {
        // Regression test: AI casting Misfortune lets opponent choose mode 2, sets choosingPlayer,
        // and triggers opponent's dilemma before Misfortune resolves.

        // Whenever you face a dilemma, put a +1/+1 counter on this creature. (2/1)
        addCard(Zone.BATTLEFIELD, playerA, "Melkotian Adjudicator");
        // Whenever you face a dilemma, put a +1/+1 counter on this creature. (2/1)
        addCard(Zone.BATTLEFIELD, playerB, "Melkotian Adjudicator");
        // An opponent chooses one --
        // * You put a +1/+1 counter on each creature you control and gain 4 life.
        // * You put a -1/-1 counter on each creature that player controls and Misfortune deals 4 damage to that player.
        addCard(Zone.HAND, playerA, "Misfortune"); // {1}{B}{R}{G}
        addCard(Zone.BATTLEFIELD, playerA, "Badlands", 2);
        addCard(Zone.BATTLEFIELD, playerA, "Taiga", 2);

        // AI casts Misfortune; playerB chooses mode 2 and faces the dilemma.
        // PlayerB's 2/1 Melkotian Adjudicator gets +1/+1 first, then -1/-1 from Misfortune cancels it so it survives.
        aiPlayPriority(1, PhaseStep.PRECOMBAT_MAIN, playerA);
        setModeChoice(playerB, "2"); // -1/-1 counter on playerB's creatures and 4 damage to playerB

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertGraveyardCount(playerA, "Misfortune", 1);
        assertPermanentCount(playerB, "Melkotian Adjudicator", 1); // survived because dilemma trigger resolved first
        assertCounterCount(playerA, "Melkotian Adjudicator", CounterType.P1P1, 0);
        assertCounterCount(playerB, "Melkotian Adjudicator", CounterType.P1P1, 0); // +1/+1 and -1/-1 annihilated
        assertLife(playerB, 20 - 4);
    }

    @Test
    public void test_RandomModes_TriggersDilemma() {
        // Whenever you face a dilemma, put a +1/+1 counter on this creature.
        addCard(Zone.BATTLEFIELD, playerA, "Melkotian Adjudicator");
        // Whenever Cult of Skaro attacks, choose one at random --
        addCard(Zone.BATTLEFIELD, playerA, "Cult of Skaro");

        attack(1, playerA, "Cult of Skaro");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertCounterCount(playerA, "Melkotian Adjudicator", CounterType.P1P1, 1);
    }

    @Test
    public void test_OnlyOneLegalMode_TriggersDilemma_NoLegalModes_DoesNot() {
        // Whenever you face a dilemma, you may pay {B}. If you do, return this card from your graveyard to your hand.
        addCard(Zone.GRAVEYARD, playerA, "Gabriel Lorca, Mirror Menace");
        // Choose one -- 3 damage to target creature / Destroy target artifact.
        addCard(Zone.HAND, playerA, "Abrade"); // {1}{R}
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 2);
        // When this creature enters, choose one -- Target creature an opponent controls gets -1/-1 / Destroy damaged opponent's creature.
        addCard(Zone.HAND, playerA, "Downwind Ambusher"); // {3}{B} 4/2
        addCard(Zone.BATTLEFIELD, playerA, "Swamp", 4);
        addCard(Zone.BATTLEFIELD, playerA, "Bayou", 1); // {B} for Gabriel Lorca

        // No creature or artifact to target, so Abrade cannot be cast
        checkPlayableAbility("no legal mode", 1, PhaseStep.PRECOMBAT_MAIN, playerA, "Cast Abrade", false);

        // Opponent controls no creatures, so Downwind Ambusher's trigger has no legal mode and is removed
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Downwind Ambusher");
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);
        checkGraveyardCount("no dilemma", 1, PhaseStep.PRECOMBAT_MAIN, playerA, "Gabriel Lorca, Mirror Menace", 1);

        // Only one mode of Abrade is legal (creature target only), yet player still faces a dilemma
        castSpell(3, PhaseStep.PRECOMBAT_MAIN, playerA, "Abrade");
        setModeChoice(playerA, "1"); // 3 damage to target creature
        addTarget(playerA, "Downwind Ambusher");
        setChoice(playerA, true); // pay {B} to return Gabriel Lorca

        setStrictChooseMode(true);
        setStopAt(3, PhaseStep.END_TURN);
        execute();

        assertGraveyardCount(playerA, "Downwind Ambusher", 1);
        assertHandCount(playerA, "Gabriel Lorca, Mirror Menace", 1);
    }

    @Test
    public void test_NoModeChosen_AndNonModal_DoNotTrigger() {
        // Whenever you face a dilemma, put a +1/+1 counter on this creature.
        addCard(Zone.BATTLEFIELD, playerA, "Melkotian Adjudicator");
        // Whenever you cast a spell, choose up to one -- Return target spell you don't control / Return target nonland permanent.
        addCard(Zone.BATTLEFIELD, playerA, "Hullbreaker Horror");
        // {T}: This creature deals 1 damage to target player or planeswalker.
        addCard(Zone.BATTLEFIELD, playerA, "Goblin Fireslinger");
        // Lightning Bolt deals 3 damage to any target.
        addCard(Zone.HAND, playerA, "Lightning Bolt"); // {R}
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 1);
        // When this creature enters, draw a card.
        addCard(Zone.HAND, playerA, "Elvish Visionary"); // {1}{G}
        addCard(Zone.BATTLEFIELD, playerA, "Forest", 2);
        // Choose one -- Permanents you control gain indestructible until end of turn.
        addCard(Zone.HAND, playerA, "Boros Charm"); // {R}{W}
        addCard(Zone.BATTLEFIELD, playerA, "Plateau", 2);

        // Non-modal spell, activated ability, and triggered ability; Hullbreaker Horror skips mode selection
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Lightning Bolt", playerB);
        setModeChoice(playerA, TestPlayer.MODE_SKIP); // skip Hullbreaker Horror
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);
        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: {this} deals 1 damage", playerB);
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Elvish Visionary");
        setModeChoice(playerA, TestPlayer.MODE_SKIP); // skip Hullbreaker Horror
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);
        checkPermanentCounters("no dilemma", 1, PhaseStep.PRECOMBAT_MAIN, playerA, "Melkotian Adjudicator", CounterType.P1P1, 0);

        // Positive check: modal spell triggers dilemma once while Hullbreaker Horror still skips
        castSpell(3, PhaseStep.PRECOMBAT_MAIN, playerA, "Boros Charm");
        setModeChoice(playerA, "2"); // indestructible
        setChoice(playerA, "Whenever you face a dilemma"); // stack order: dilemma trigger first
        setModeChoice(playerA, TestPlayer.MODE_SKIP); // skip Hullbreaker Horror

        setStrictChooseMode(true);
        setStopAt(3, PhaseStep.END_TURN);
        execute();

        assertLife(playerB, 20 - 3 - 1);
        assertCounterCount(playerA, "Melkotian Adjudicator", CounterType.P1P1, 1);
    }

    @Test
    public void test_SpellAndAbilityCopies_DoNotTrigger_CardCopyCast_Triggers() {
        // Whenever you face a dilemma, put a +1/+1 counter on this creature.
        addCard(Zone.BATTLEFIELD, playerA, "Melkotian Adjudicator");
        // Choose one -- Permanents you control gain indestructible until end of turn.
        addCard(Zone.HAND, playerA, "Boros Charm", 2); // {R}{W}
        addCard(Zone.BATTLEFIELD, playerA, "Plateau", 2);
        // Copy target instant or sorcery spell. You may choose new targets for the copy.
        addCard(Zone.HAND, playerA, "Twincast"); // {U}{U}
        addCard(Zone.BATTLEFIELD, playerA, "Island", 2);
        // When this creature enters, choose one -- You gain 3 life.
        addCard(Zone.HAND, playerA, "Charming Prince"); // {1}{W}
        addCard(Zone.BATTLEFIELD, playerA, "Plains", 2);
        // {2}, {T}: Copy target triggered ability you control.
        addCard(Zone.BATTLEFIELD, playerA, "Strionic Resonator");
        addCard(Zone.BATTLEFIELD, playerA, "Wastes", 2);
        // Imprint -- exile instant MV <= 2; {2}, {T}: copy exiled card and cast copy without paying its mana cost.
        addCard(Zone.HAND, playerA, "Isochron Scepter"); // {2}
        addCard(Zone.BATTLEFIELD, playerA, "Swamp", 2);
        addCard(Zone.BATTLEFIELD, playerA, "Forest", 2);

        // Copying a modal spell on the stack keeps the chosen mode (no second dilemma)
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Boros Charm");
        setModeChoice(playerA, "2"); // indestructible
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Twincast", "Boros Charm", "Boros Charm");
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);
        checkPermanentCounters("copy of spell", 1, PhaseStep.PRECOMBAT_MAIN, playerA, "Melkotian Adjudicator", CounterType.P1P1, 1);

        // Copying a modal triggered ability on the stack keeps the chosen mode (no second dilemma)
        castSpell(3, PhaseStep.PRECOMBAT_MAIN, playerA, "Charming Prince");
        setModeChoice(playerA, "2"); // gain 3 life
        waitStackResolved(3, PhaseStep.PRECOMBAT_MAIN, true); // Charming Prince enters
        waitStackResolved(3, PhaseStep.PRECOMBAT_MAIN, true); // dilemma trigger resolves
        activateAbility(3, PhaseStep.PRECOMBAT_MAIN, playerA, "{2}, {T}: Copy target triggered ability", "stack ability (When {this} enters");
        waitStackResolved(3, PhaseStep.PRECOMBAT_MAIN);
        checkPermanentCounters("copy of triggered ability", 3, PhaseStep.PRECOMBAT_MAIN, playerA, "Melkotian Adjudicator", CounterType.P1P1, 1 + 1);

        // Casting a copy of a modal card chooses modes normally (faces a dilemma)
        castSpell(5, PhaseStep.PRECOMBAT_MAIN, playerA, "Isochron Scepter");
        setChoice(playerA, true); // imprint
        setChoice(playerA, "Boros Charm"); // exiled card
        waitStackResolved(5, PhaseStep.PRECOMBAT_MAIN);
        activateAbility(5, PhaseStep.PRECOMBAT_MAIN, playerA, "{2}, {T}:");
        setChoice(playerA, true); // copy exiled card
        setChoice(playerA, true); // cast the copy
        setModeChoice(playerA, "2"); // indestructible

        setStrictChooseMode(true);
        setStopAt(5, PhaseStep.END_TURN);
        execute();

        assertGraveyardCount(playerA, "Twincast", 1);
        assertExileCount(playerA, "Boros Charm", 1);
        assertLife(playerA, 20 + 3 + 3); // original Charming Prince trigger + Strionic Resonator copy
        assertCounterCount(playerA, "Melkotian Adjudicator", CounterType.P1P1, 1 + 1 + 1); // Boros Charm + Charming Prince + Scepter copy cast
    }

    @Test
    public void test_AsEntersChoice_DoesNotTrigger() {
        // Whenever you face a dilemma, put a +1/+1 counter on this creature.
        addCard(Zone.BATTLEFIELD, playerA, "Melkotian Adjudicator");
        // As Outpost Siege enters, choose Khans or Dragons.
        addCard(Zone.HAND, playerA, "Outpost Siege"); // {3}{R}
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 4);
        // Choose one -- Permanents you control gain indestructible until end of turn.
        addCard(Zone.HAND, playerA, "Boros Charm"); // {R}{W}
        addCard(Zone.BATTLEFIELD, playerA, "Plateau", 2);

        // Choice made as a permanent enters is not a mode
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Outpost Siege");
        setChoice(playerA, "Khans");
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);
        checkPermanentCounters("no dilemma", 1, PhaseStep.PRECOMBAT_MAIN, playerA, "Melkotian Adjudicator", CounterType.P1P1, 0);

        castSpell(3, PhaseStep.PRECOMBAT_MAIN, playerA, "Boros Charm");
        setModeChoice(playerA, "2"); // indestructible

        setStrictChooseMode(true);
        setStopAt(3, PhaseStep.END_TURN);
        execute();

        assertPermanentCount(playerA, "Outpost Siege", 1);
        assertCounterCount(playerA, "Melkotian Adjudicator", CounterType.P1P1, 1);
    }

    @Test
    public void test_VillainousChoice_DoesNotTrigger() {
        // Whenever you face a dilemma, put a +1/+1 counter on this creature.
        addCard(Zone.BATTLEFIELD, playerA, "Melkotian Adjudicator");
        // Whenever you face a dilemma, put a +1/+1 counter on this creature.
        addCard(Zone.BATTLEFIELD, playerB, "Melkotian Adjudicator");
        // Draw three cards. Then target opponent faces a villainous choice -- ...
        addCard(Zone.HAND, playerA, "Great Intelligence's Plan"); // {4}{U}{B}
        addCard(Zone.BATTLEFIELD, playerA, "Island", 5);
        addCard(Zone.BATTLEFIELD, playerA, "Swamp", 1);
        // Choose one -- Permanents you control gain indestructible until end of turn.
        addCard(Zone.HAND, playerA, "Boros Charm"); // {R}{W}
        addCard(Zone.BATTLEFIELD, playerA, "Plateau", 2);

        // A villainous choice is not a mode
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Great Intelligence's Plan");
        addTarget(playerA, playerB);
        setChoice(playerB, true); // discard three cards
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);
        checkPermanentCounters("no dilemma A", 1, PhaseStep.PRECOMBAT_MAIN, playerA, "Melkotian Adjudicator", CounterType.P1P1, 0);
        checkPermanentCounters("no dilemma B", 1, PhaseStep.PRECOMBAT_MAIN, playerB, "Melkotian Adjudicator", CounterType.P1P1, 0);

        castSpell(3, PhaseStep.PRECOMBAT_MAIN, playerA, "Boros Charm");
        setModeChoice(playerA, "2"); // indestructible

        setStrictChooseMode(true);
        setStopAt(3, PhaseStep.END_TURN);
        execute();

        assertCounterCount(playerA, "Melkotian Adjudicator", CounterType.P1P1, 1);
        assertCounterCount(playerB, "Melkotian Adjudicator", CounterType.P1P1, 0);
    }

    @Test
    public void test_SacrificedAsCost_SevenOfNineStillTriggers() {
        // Whenever you face a dilemma, draw a card.
        addCard(Zone.BATTLEFIELD, playerA, "Seven of Nine");
        addCard(Zone.BATTLEFIELD, playerA, "Hill Giant"); // extra creature so sacrifice requires a choice
        // As an additional cost to cast this spell, sacrifice a creature. Choose one or both -- Destroy target creature.
        addCard(Zone.HAND, playerA, "Desperate Plea"); // {1}{B}
        addCard(Zone.BATTLEFIELD, playerA, "Swamp", 2);
        addCard(Zone.BATTLEFIELD, playerB, "Grizzly Bears"); // target creature

        // Dilemma is faced in 601.2b before costs are paid, while Seven of Nine is still on the battlefield
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Desperate Plea");
        setModeChoice(playerA, "2"); // destroy target creature
        setModeChoice(playerA, TestPlayer.MODE_SKIP); // done choosing modes
        addTarget(playerA, "Grizzly Bears");
        setChoice(playerA, "Seven of Nine"); // sacrifice as additional cost

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertGraveyardCount(playerA, "Seven of Nine", 1);
        assertGraveyardCount(playerB, "Grizzly Bears", 1);
        assertHandCount(playerA, 0 + 1); // drew a card from Seven of Nine
    }

    @Test
    public void test_DiscardedAsCost_GabrielLorcaDoesNotTrigger() {
        // Whenever you face a dilemma, you may pay {B}. If you do, return this card from your graveyard to your hand.
        addCard(Zone.HAND, playerA, "Gabriel Lorca, Mirror Menace"); // discarded for escalate
        // Whenever you face a dilemma, you may pay {B}. If you do, return this card from your graveyard to your hand.
        addCard(Zone.GRAVEYARD, playerA, "Gabriel Lorca, Mirror Menace"); // already in graveyard, returns
        // Whenever you face a dilemma, you may pay {B}. If you do, return this card from your graveyard to your hand.
        addCard(Zone.BATTLEFIELD, playerA, "Gabriel Lorca, Mirror Menace"); // on battlefield, does not trigger
        addCard(Zone.HAND, playerA, "Mountain"); // extra card in hand so escalate discard requires a choice
        // Escalate -- Discard a card. Choose one or more -- Reveal hand / -2/-2 / Drain 2.
        addCard(Zone.HAND, playerA, "Collective Brutality"); // {1}{B}
        addCard(Zone.BATTLEFIELD, playerA, "Swamp", 2);
        addCard(Zone.BATTLEFIELD, playerA, "Bayou", 1); // {B} for Gabriel Lorca

        // Dilemma is faced before costs are paid, while the discarded Lorca is still in hand
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Collective Brutality");
        setModeChoice(playerA, "1"); // target opponent reveals hand
        setModeChoice(playerA, "3"); // target opponent loses 2, you gain 2
        setModeChoice(playerA, TestPlayer.MODE_SKIP); // done choosing modes
        addTarget(playerA, playerB); // mode 1 target
        addTarget(playerA, playerB); // mode 3 target
        setChoice(playerA, "Gabriel Lorca, Mirror Menace"); // discard for escalate
        setChoice(playerA, true); // pay {B} to return the Lorca already in graveyard

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertLife(playerB, 20 - 2);
        assertPermanentCount(playerA, "Gabriel Lorca, Mirror Menace", 1);
        assertGraveyardCount(playerA, "Gabriel Lorca, Mirror Menace", 1);
        assertHandCount(playerA, "Gabriel Lorca, Mirror Menace", 1);
        assertHandCount(playerA, "Mountain", 1);
    }

    @Test
    public void test_GabrielLorca_DeclinePayment_StaysInGraveyard() {
        // Whenever you face a dilemma, you may pay {B}. If you do, return this card from your graveyard to your hand.
        addCard(Zone.GRAVEYARD, playerA, "Gabriel Lorca, Mirror Menace");
        // Choose one -- Permanents you control gain indestructible until end of turn.
        addCard(Zone.HAND, playerA, "Boros Charm"); // {R}{W}
        addCard(Zone.BATTLEFIELD, playerA, "Plateau", 2);
        addCard(Zone.BATTLEFIELD, playerA, "Swamp", 1); // {B} available to pay

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Boros Charm");
        setModeChoice(playerA, "2"); // indestructible
        setChoice(playerA, false); // decline paying {B}

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertGraveyardCount(playerA, "Gabriel Lorca, Mirror Menace", 1);
        assertHandCount(playerA, "Gabriel Lorca, Mirror Menace", 0);
        assertTapped("Swamp", false);
    }

    @Test
    public void test_GabrielLorca_LeavesAndReturnsToGraveyard_DoesNotReturnNewObject() {
        // Whenever you face a dilemma, you may pay {B}. If you do, return this card from your graveyard to your hand.
        addCard(Zone.GRAVEYARD, playerA, "Gabriel Lorca, Mirror Menace");
        // Choose one -- Permanents you control gain indestructible until end of turn.
        addCard(Zone.HAND, playerA, "Boros Charm"); // {R}{W}
        addCard(Zone.BATTLEFIELD, playerA, "Plateau", 2);
        addCard(Zone.BATTLEFIELD, playerA, "Swamp", 1); // {B} for Gabriel Lorca trigger
        // Return the top creature card of your graveyard to the battlefield.
        addCard(Zone.HAND, playerA, "Shallow Grave"); // {1}{B}
        addCard(Zone.BATTLEFIELD, playerA, "Bayou", 2);
        // Destroy target creature.
        addCard(Zone.HAND, playerB, "Murder"); // {1}{B}{B}
        addCard(Zone.BATTLEFIELD, playerB, "Swamp", 3);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Boros Charm");
        setModeChoice(playerA, "2"); // indestructible; Lorca trigger goes on stack
        // Reanimate Lorca, then Murder kills him so he returns to graveyard as a new object (CR 400.7)
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Shallow Grave");
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN, true); // Shallow Grave resolves, Lorca enters battlefield
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerB, "Murder", "Gabriel Lorca, Mirror Menace");
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN, true); // Murder resolves, Lorca is a new object in graveyard
        setChoice(playerA, true); // pay {B} for the original dilemma trigger

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertGraveyardCount(playerA, "Gabriel Lorca, Mirror Menace", 1); // new object stays in graveyard
        assertHandCount(playerA, "Gabriel Lorca, Mirror Menace", 0);
    }

    @Test
    public void test_MelkotianAdjudicator_BlinkedInResponse_GetsNoCounter() {
        // Whenever you face a dilemma, put a +1/+1 counter on this creature.
        addCard(Zone.BATTLEFIELD, playerA, "Melkotian Adjudicator");
        // Choose one -- Permanents you control gain indestructible until end of turn.
        addCard(Zone.HAND, playerA, "Boros Charm"); // {R}{W}
        addCard(Zone.BATTLEFIELD, playerA, "Plateau", 2);
        // Exile target creature you control, then return that card to the battlefield under your control.
        addCard(Zone.HAND, playerA, "Cloudshift"); // {W}
        addCard(Zone.BATTLEFIELD, playerA, "Plains", 1);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Boros Charm");
        setModeChoice(playerA, "2"); // indestructible; Adjudicator trigger goes on stack
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Cloudshift", "Melkotian Adjudicator");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertPermanentCount(playerA, "Melkotian Adjudicator", 1);
        assertCounterCount(playerA, "Melkotian Adjudicator", CounterType.P1P1, 0); // new object after blink
    }

    @Test
    public void test_CanceledCastAndActivation_RollBackDilemma() {
        // Whenever you face a dilemma, put a +1/+1 counter on this creature.
        addCard(Zone.BATTLEFIELD, playerA, "Melkotian Adjudicator");
        // Choose one -- Permanents you control gain indestructible until end of turn.
        addCard(Zone.HAND, playerA, "Boros Charm"); // {R}{W}
        addCard(Zone.BATTLEFIELD, playerA, "Plateau", 2);
        // {1}{G}, {T}: Choose one -- You gain 3 life.
        addCard(Zone.BATTLEFIELD, playerA, "Bow of Nylea");
        addCard(Zone.BATTLEFIELD, playerA, "Forest", 2);

        disableManaAutoPayment(playerA); // manual payment so cast/activation can be canceled

        // Canceled spell cast rolls back the dilemma
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Boros Charm");
        setModeChoice(playerA, "2"); // indestructible
        setChoice(playerA, TestPlayer.MANA_CANCEL); // cancel mana payment
        setChoice(playerA, TestPlayer.SKIP_FAILED_COMMAND); // discard failed cast command
        checkPermanentCounters("reversed cast", 1, PhaseStep.PRECOMBAT_MAIN, playerA, "Melkotian Adjudicator", CounterType.P1P1, 0);

        // Completed spell cast faces a dilemma
        activateManaAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Add {R}");
        activateManaAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Add {W}");
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Boros Charm");
        setModeChoice(playerA, "2"); // indestructible
        setChoice(playerA, "Red");
        setChoice(playerA, "White");
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);
        checkPermanentCounters("completed cast", 1, PhaseStep.PRECOMBAT_MAIN, playerA, "Melkotian Adjudicator", CounterType.P1P1, 1);

        // Canceled ability activation rolls back the dilemma
        activateAbility(1, PhaseStep.POSTCOMBAT_MAIN, playerA, "{1}{G}, {T}:");
        setModeChoice(playerA, "3"); // gain 3 life
        setChoice(playerA, TestPlayer.MANA_CANCEL); // cancel mana payment
        setChoice(playerA, TestPlayer.SKIP_FAILED_COMMAND); // discard failed activate command
        checkPermanentCounters("reversed activation", 1, PhaseStep.POSTCOMBAT_MAIN, playerA, "Melkotian Adjudicator", CounterType.P1P1, 1);

        // Completed ability activation faces a dilemma
        activateManaAbility(1, PhaseStep.POSTCOMBAT_MAIN, playerA, "{T}: Add {G}", 2);
        activateAbility(1, PhaseStep.POSTCOMBAT_MAIN, playerA, "{1}{G}, {T}:");
        setModeChoice(playerA, "3"); // gain 3 life
        setChoice(playerA, "Green", 2);

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertGraveyardCount(playerA, "Boros Charm", 1);
        assertTapped("Bow of Nylea", true);
        assertLife(playerA, 20 + 3);
        assertCounterCount(playerA, "Melkotian Adjudicator", CounterType.P1P1, 1 + 1);
    }
}
