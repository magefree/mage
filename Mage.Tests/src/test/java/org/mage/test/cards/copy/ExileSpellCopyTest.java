package org.mage.test.cards.copy;

import mage.constants.PhaseStep;
import mage.constants.Zone;
import mage.counters.CounterType;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestPlayerBase;

/**
 * Tests that resolving or paying costs to exile a copy of a spell removes the copy from the stack
 * without putting a phantom card into exile or triggering card-exile abilities.
 * <p>
 * 702.99a
 * Cipher appears on some instants and sorceries. It represents two abilities. The first is a
 * spell ability that functions while the spell with cipher is on the stack. The second is a
 * static ability that functions while the card with cipher is in the exile zone. "Cipher" means
 * "If this spell is represented by a card, you may exile this card encoded on a creature you
 * control" and "For as long as this card is encoded on that creature, that creature has 'Whenever
 * this creature deals combat damage to a player, you may copy the encoded card and you may cast
 * the copy without paying its mana cost.'"
 * <p>
 * 702.170a
 * Plot is a keyword ability that functions while the card with plot is in a player's hand. "Plot
 * [cost]" means "Any time you have priority during your main phase while the stack is empty, you
 * may exile this card from your hand and pay [cost]. It becomes a plotted card."
 * <p>
 * 704.5e
 * If a copy of a spell is in a zone other than the stack, it ceases to exist. If a copy of a card
 * is in any zone other than the stack or the battlefield, it ceases to exist.
 * <p>
 * 707.10a
 * If a copy of a spell is in a zone other than the stack, it ceases to exist. If a copy of a card
 * is in any zone other than the stack or the battlefield, it ceases to exist. These are
 * state-based actions. See rule 704.
 * <p>
 * 716.3d
 * Instead of putting a spell that was cast as an Adventure into its owner's graveyard as it
 * resolves, its controller exiles it. For as long as that card remains exiled, that player may
 * play it. It can't be cast as an Adventure this way, although other effects that allow a player
 * to cast it may allow a player to cast it as an Adventure.
 *
 * @author JayDi85
 */
public class ExileSpellCopyTest extends CardTestPlayerBase {

    @Test
    public void test_ExileSpellEffect_CopyDoesNotExileCardOrTrigger_Restock() {
        // Whenever one or more cards are put into exile during your turn, put a +1/+1 counter on this creature.
        // This ability triggers only once each turn.
        addCard(Zone.BATTLEFIELD, playerA, "Stonebinder's Familiar"); // 1/1
        // Return two target cards from your graveyard to your hand. Exile Restock.
        addCard(Zone.HAND, playerA, "Restock"); // {3}{G}{G}
        // Copy target instant or sorcery spell. You may choose new targets for the copy.
        addCard(Zone.HAND, playerA, "Reverberate"); // {R}{R}
        addCard(Zone.GRAVEYARD, playerA, "Grizzly Bears");
        addCard(Zone.GRAVEYARD, playerA, "Runeclaw Bear");
        addCard(Zone.BATTLEFIELD, playerA, "Forest", 5);
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 2);

        // Counter target spell.
        addCard(Zone.HAND, playerB, "Counterspell"); // {U}{U}
        addCard(Zone.BATTLEFIELD, playerB, "Island", 2);

        activateManaAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Add {G}", 5);
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Restock", "Grizzly Bears^Runeclaw Bear");
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Reverberate", "Restock", "Restock");
        setChoice(playerA, false); // keep target 1 for copy
        setChoice(playerA, false); // keep target 2 for copy
        // Counter the original Restock so only the copy resolves and tries to exile itself
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN, 1); // Reverberate resolves, copy is on stack
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerB, "Counterspell", "Restock[no copy]");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertHandCount(playerA, "Grizzly Bears", 1);
        assertHandCount(playerA, "Runeclaw Bear", 1);
        assertGraveyardCount(playerA, "Restock", 1);
        assertExileCount(playerA, 0);
        assertCounterCount(playerA, "Stonebinder's Familiar", CounterType.P1P1, 0);
    }

    @Test
    public void test_ExileSpellEffect_OriginalExilesCardAndTriggers_Restock() {
        // Whenever one or more cards are put into exile during your turn, put a +1/+1 counter on this creature.
        addCard(Zone.BATTLEFIELD, playerA, "Stonebinder's Familiar"); // 1/1
        // Return two target cards from your graveyard to your hand. Exile Restock.
        addCard(Zone.HAND, playerA, "Restock"); // {3}{G}{G}
        addCard(Zone.GRAVEYARD, playerA, "Grizzly Bears");
        addCard(Zone.GRAVEYARD, playerA, "Runeclaw Bear");
        addCard(Zone.BATTLEFIELD, playerA, "Forest", 5);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Restock", "Grizzly Bears^Runeclaw Bear");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertHandCount(playerA, "Grizzly Bears", 1);
        assertHandCount(playerA, "Runeclaw Bear", 1);
        assertExileCount(playerA, "Restock", 1);
        assertCounterCount(playerA, "Stonebinder's Familiar", CounterType.P1P1, 1);
    }

    @Test
    public void test_ExileAdventureSpellEffect_CopyDoesNotExileOrAllowCreatureCast_BonecrusherGiant() {
        // Bonecrusher Giant // Stomp ruling:
        // If an effect copies an Adventure spell, that copy is exiled as it resolves. It ceases to
        // exist as a state-based action; it's not possible to cast the copy as a permanent.
        // (2019-10-04)

        // Whenever one or more cards are put into exile during your turn, put a +1/+1 counter on this creature.
        addCard(Zone.BATTLEFIELD, playerA, "Stonebinder's Familiar"); // 1/1
        // Bonecrusher Giant ({2}{R}, 4/3) // Stomp ({1}{R}, Instant -- Adventure):
        // Damage can't be prevented this turn. Stomp deals 2 damage to any target.
        addCard(Zone.HAND, playerA, "Bonecrusher Giant");
        // Copy target instant or sorcery spell. You may choose new targets for the copy.
        addCard(Zone.HAND, playerA, "Reverberate"); // {R}{R}
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 7); // {1}{R} + {R}{R} + {2}{R} left to check playability

        // Counter target spell.
        addCard(Zone.HAND, playerB, "Counterspell"); // {U}{U}
        addCard(Zone.BATTLEFIELD, playerB, "Island", 2);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Stomp", playerB);
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Reverberate", "Stomp", "Stomp");
        setChoice(playerA, false); // keep target playerB
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN, 1); // Reverberate resolves
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerB, "Counterspell", "Stomp[no copy]");
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);

        checkPlayableAbility("copied Adventure cannot be cast as creature from exile",
                1, PhaseStep.PRECOMBAT_MAIN, playerA, "Cast Bonecrusher Giant", false);

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertLife(playerB, 20 - 2);
        assertGraveyardCount(playerA, "Bonecrusher Giant", 1);
        assertExileCount(playerA, 0);
        assertCounterCount(playerA, "Stonebinder's Familiar", CounterType.P1P1, 0);
    }

    @Test
    public void test_ExileAdventureSpellEffect_OriginalExilesAndAllowsCreatureCast_BonecrusherGiant() {
        // Whenever one or more cards are put into exile during your turn, put a +1/+1 counter on this creature.
        addCard(Zone.BATTLEFIELD, playerA, "Stonebinder's Familiar"); // 1/1
        // Bonecrusher Giant ({2}{R}, 4/3) // Stomp ({1}{R}, Instant -- Adventure):
        // Damage can't be prevented this turn. Stomp deals 2 damage to any target.
        addCard(Zone.HAND, playerA, "Bonecrusher Giant");
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 5); // {1}{R} + {2}{R}

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Stomp", playerB);
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);

        checkExileCount("original Bonecrusher Giant exiled on adventure", 1, PhaseStep.PRECOMBAT_MAIN, playerA, "Bonecrusher Giant", 1);
        checkPermanentCounters("Stonebinder triggered on original Adventure exile", 1, PhaseStep.PRECOMBAT_MAIN, playerA, "Stonebinder's Familiar", CounterType.P1P1, 1);
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Bonecrusher Giant");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertLife(playerB, 20 - 2);
        assertPermanentCount(playerA, "Bonecrusher Giant", 1);
        assertExileCount(playerA, 0);
    }

    @Test
    public void test_ExileVengeanceSpellEffect_CopyDoesNotExileCardOrTrigger_HelaMistressOfDarkness() {
        // Whenever one or more cards are put into exile during your turn, put a +1/+1 counter on this creature.
        addCard(Zone.BATTLEFIELD, playerA, "Stonebinder's Familiar"); // 1/1
        // Hela, Mistress of Darkness // Dark Tutor ({1}{B}{B}, Sorcery -- Vengeance):
        // (Cast only from your graveyard. Then exile it.)
        // Search your library for a card, put it into your hand or graveyard, then shuffle. You lose 3 life.
        addCard(Zone.GRAVEYARD, playerA, "Hela, Mistress of Darkness");
        // Copy target instant or sorcery spell. You may choose new targets for the copy.
        addCard(Zone.HAND, playerA, "Reverberate"); // {R}{R}
        addCard(Zone.BATTLEFIELD, playerA, "Swamp", 3);
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 2);

        removeAllCardsFromLibrary(playerA);
        addCard(Zone.LIBRARY, playerA, "Grizzly Bears");

        // Counter target spell.
        addCard(Zone.HAND, playerB, "Counterspell"); // {U}{U}
        addCard(Zone.BATTLEFIELD, playerB, "Island", 2);

        activateManaAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Add {B}", 3);
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Dark Tutor");
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Reverberate", "Dark Tutor", "Dark Tutor");
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN, 1); // Reverberate resolves
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerB, "Counterspell", "Dark Tutor[no copy]");
        addTarget(playerA, "Grizzly Bears"); // search library
        setChoice(playerA, true); // put into hand

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertHandCount(playerA, "Grizzly Bears", 1);
        assertLife(playerA, 20 - 3);
        assertGraveyardCount(playerA, "Hela, Mistress of Darkness", 1);
        assertExileCount(playerA, 0);
        assertCounterCount(playerA, "Stonebinder's Familiar", CounterType.P1P1, 0);
    }

    @Test
    public void test_ExileVengeanceSpellEffect_OriginalExilesCardAndTriggers_HelaMistressOfDarkness() {
        // Whenever one or more cards are put into exile during your turn, put a +1/+1 counter on this creature.
        addCard(Zone.BATTLEFIELD, playerA, "Stonebinder's Familiar"); // 1/1
        // Hela, Mistress of Darkness // Dark Tutor ({1}{B}{B}, Sorcery -- Vengeance)
        addCard(Zone.GRAVEYARD, playerA, "Hela, Mistress of Darkness");
        addCard(Zone.BATTLEFIELD, playerA, "Swamp", 3);

        removeAllCardsFromLibrary(playerA);
        addCard(Zone.LIBRARY, playerA, "Grizzly Bears");

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Dark Tutor");
        addTarget(playerA, "Grizzly Bears"); // search library
        setChoice(playerA, true); // put into hand

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertHandCount(playerA, "Grizzly Bears", 1);
        assertLife(playerA, 20 - 3);
        assertExileCount(playerA, "Hela, Mistress of Darkness", 1);
        assertCounterCount(playerA, "Stonebinder's Familiar", CounterType.P1P1, 1);
    }

    @Test
    public void test_SynthesisPod_ExileSpellCopyAsCost_RemovesCopyAndDoesNotExileCard() {
        // {1}{U/P}, {T}, Exile a spell you control: Target opponent reveals cards from the top of their library
        // until they reveal a card with mana value equal to 1 plus the exiled spell's mana value. Exile that card,
        // then that player shuffles. You may cast that exiled card without paying its mana cost.
        addCard(Zone.BATTLEFIELD, playerA, "Synthesis Pod");
        // Whenever one or more cards are put into exile during your turn, put a +1/+1 counter on this creature.
        addCard(Zone.BATTLEFIELD, playerA, "Stonebinder's Familiar"); // 1/1
        // Lightning Bolt deals 3 damage to any target. (MV 1)
        addCard(Zone.HAND, playerA, "Lightning Bolt"); // {R}
        // Copy target instant or sorcery spell. You may choose new targets for the copy.
        addCard(Zone.HAND, playerA, "Reverberate"); // {R}{R}
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 3);
        addCard(Zone.BATTLEFIELD, playerA, "Island", 2);

        removeAllCardsFromLibrary(playerB);
        addCard(Zone.LIBRARY, playerB, "Grizzly Bears"); // MV 2 (= 1 + Lightning Bolt's MV 1)

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Lightning Bolt", playerB);
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Reverberate", "Lightning Bolt", "Lightning Bolt");
        setChoice(playerA, false); // keep target playerB
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN, 1); // Reverberate resolves; stack has original + copy of Lightning Bolt

        // Activate Synthesis Pod paying cost with the copied Lightning Bolt
        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{1}{U/P}, {T}, Exile a spell you control", playerB);
        setChoice(playerA, true); // pay {U} instead of 2 life
        addTarget(playerA, "Lightning Bolt[only copy]"); // exile the copy as cost
        // Before Synthesis Pod resolves, check Stonebinder did not trigger from exiling the spell copy
        checkPermanentCounters("exiling spell copy as cost must not trigger Stonebinder",
                1, PhaseStep.PRECOMBAT_MAIN, playerA, "Stonebinder's Familiar", CounterType.P1P1, 0);
        setChoice(playerA, true); // cast exiled Grizzly Bears without paying its mana cost

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        // Only original Lightning Bolt resolved (copy was exiled as cost and removed from stack -> 3 damage, not 6)
        assertLife(playerB, 20 - 3);
        // No phantom Lightning Bolt copy card in exile
        assertExileCount(playerA, "Lightning Bolt", 0);
        // Synthesis Pod resolved with MV 1 + 1 = 2 and cast opponent's Grizzly Bears
        assertPermanentCount(playerA, "Grizzly Bears", 1);
    }

    @Test
    public void test_SynthesisPod_ExileRealSpellAsCost_ExilesCardAndTriggers() {
        // {1}{U/P}, {T}, Exile a spell you control: ...
        addCard(Zone.BATTLEFIELD, playerA, "Synthesis Pod");
        // Whenever one or more cards are put into exile during your turn, put a +1/+1 counter on this creature.
        addCard(Zone.BATTLEFIELD, playerA, "Stonebinder's Familiar"); // 1/1
        // Lightning Bolt deals 3 damage to any target. (MV 1)
        addCard(Zone.HAND, playerA, "Lightning Bolt"); // {R}
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 1);
        addCard(Zone.BATTLEFIELD, playerA, "Island", 2);

        removeAllCardsFromLibrary(playerB);
        addCard(Zone.LIBRARY, playerB, "Forest", 3); // no MV 2 card so only the cost can trigger Stonebinder

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Lightning Bolt", playerB);
        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{1}{U/P}, {T}, Exile a spell you control", playerB);
        setChoice(playerA, true); // pay {U} instead of 2 life
        addTarget(playerA, "Lightning Bolt"); // exile real Lightning Bolt as cost

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertLife(playerB, 20); // Lightning Bolt exiled as cost, did not resolve
        assertExileCount(playerA, "Lightning Bolt", 1);
        assertCounterCount(playerA, "Stonebinder's Familiar", CounterType.P1P1, 1);
    }

    @Test
    public void test_PlotAbility_ExileSpellCopy_RemovesCopyWithoutPlottingOrTriggering_AvenInterrupter() {
        // Flash; Flying; When this creature enters, exile target spell. It becomes plotted.
        addCard(Zone.HAND, playerA, "Aven Interrupter"); // {1}{W}{W}
        // Whenever one or more cards are put into exile during your turn, put a +1/+1 counter on this creature.
        addCard(Zone.BATTLEFIELD, playerA, "Stonebinder's Familiar"); // 1/1
        // Lightning Bolt deals 3 damage to any target.
        addCard(Zone.HAND, playerA, "Lightning Bolt"); // {R}
        // Copy target instant or sorcery spell. You may choose new targets for the copy.
        addCard(Zone.HAND, playerA, "Reverberate"); // {R}{R}
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 3);
        addCard(Zone.BATTLEFIELD, playerA, "Plains", 3);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Lightning Bolt", playerB);
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Reverberate", "Lightning Bolt", "Lightning Bolt");
        setChoice(playerA, false); // keep target playerB
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN, 1); // Reverberate resolves; stack has original + copy

        // Cast Aven Interrupter targeting the copied Lightning Bolt
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Aven Interrupter");
        addTarget(playerA, "Lightning Bolt[only copy]"); // Aven Interrupter ETB target

        // Turn 3: no plotted copy exists to cast
        checkPlayableAbility("copied spell did not become plotted",
                3, PhaseStep.PRECOMBAT_MAIN, playerA, "Cast Lightning Bolt using Plot", false);

        setStrictChooseMode(true);
        setStopAt(3, PhaseStep.BEGIN_COMBAT);
        execute();

        // Only original Lightning Bolt resolved (copy was exiled and removed from stack -> 3 damage, not 6)
        assertLife(playerB, 20 - 3);
        assertPermanentCount(playerA, "Aven Interrupter", 1);
        assertExileCount(playerA, 0);
        assertCounterCount(playerA, "Stonebinder's Familiar", CounterType.P1P1, 0);
    }

    @Test
    public void test_PlotAbility_ExileRealSpell_PlotsCardAndTriggers_AvenInterrupter() {
        // Flash; Flying; When this creature enters, exile target spell. It becomes plotted.
        addCard(Zone.HAND, playerA, "Aven Interrupter"); // {1}{W}{W}
        // Whenever one or more cards are put into exile during your turn, put a +1/+1 counter on this creature.
        addCard(Zone.BATTLEFIELD, playerA, "Stonebinder's Familiar"); // 1/1
        // Lightning Bolt deals 3 damage to any target.
        addCard(Zone.HAND, playerA, "Lightning Bolt"); // {R}
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 1);
        addCard(Zone.BATTLEFIELD, playerA, "Plains", 3);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Lightning Bolt", playerB);
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Aven Interrupter");
        addTarget(playerA, "Lightning Bolt"); // exile real Lightning Bolt -> becomes plotted
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);

        checkExileCount("real Lightning Bolt exiled as plotted", 1, PhaseStep.POSTCOMBAT_MAIN, playerA, "Lightning Bolt", 1);
        checkPermanentCounters("Stonebinder triggered on real plotted spell", 1, PhaseStep.POSTCOMBAT_MAIN, playerA, "Stonebinder's Familiar", CounterType.P1P1, 1);

        // Turn 3: cast plotted Lightning Bolt for free
        castSpell(3, PhaseStep.PRECOMBAT_MAIN, playerA, "Lightning Bolt using Plot", playerB);

        setStrictChooseMode(true);
        setStopAt(3, PhaseStep.BEGIN_COMBAT);
        execute();

        assertLife(playerB, 20 - 3);
        assertGraveyardCount(playerA, "Lightning Bolt", 1);
        assertExileCount(playerA, 0);
    }

    @Test
    public void test_CipherEffect_CopyDoesNotPromptOrEncodeOrExile_HandsOfBinding() {
        // Whenever one or more cards are put into exile during your turn, put a +1/+1 counter on this creature.
        addCard(Zone.BATTLEFIELD, playerA, "Stonebinder's Familiar"); // 1/1
        addCard(Zone.BATTLEFIELD, playerA, "Grizzly Bears"); // 2/2 creature to verify no cipher encode
        // Tap target creature an opponent controls. That creature doesn't untap during its controller's next untap step.
        // Cipher (Then you may exile this spell card encoded on a creature you control...)
        addCard(Zone.HAND, playerA, "Hands of Binding"); // {1}{U}
        // Copy target instant or sorcery spell. You may choose new targets for the copy.
        addCard(Zone.HAND, playerA, "Reverberate"); // {R}{R}
        addCard(Zone.BATTLEFIELD, playerA, "Island", 2);
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 2);

        addCard(Zone.BATTLEFIELD, playerB, "Runeclaw Bear"); // target for Hands of Binding
        // Counter target spell.
        addCard(Zone.HAND, playerB, "Counterspell"); // {U}{U}
        addCard(Zone.BATTLEFIELD, playerB, "Island", 2);

        activateManaAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Add {U}", 2);
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Hands of Binding", "Runeclaw Bear");
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Reverberate", "Hands of Binding", "Hands of Binding");
        setChoice(playerA, false); // keep target Runeclaw Bear
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN, 1); // Reverberate resolves
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerB, "Counterspell", "Hands of Binding[no copy]");

        // Under strict choose mode, copy must NOT prompt "Cipher this spell to a creature?"
        // Attack on turn 3 with Grizzly Bears -> no encoded cipher trigger
        attack(3, playerA, "Grizzly Bears");

        setStrictChooseMode(true);
        setStopAt(3, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        assertTapped("Runeclaw Bear", true); // tapped by copied Hands of Binding and did not untap on T2
        assertGraveyardCount(playerA, "Hands of Binding", 1);
        assertExileCount(playerA, 0);
        assertCounterCount(playerA, "Stonebinder's Familiar", CounterType.P1P1, 0);
        assertLife(playerB, 20 - 2);
    }

    @Test
    public void test_CipherEffect_OriginalEncodesAndExiles_HandsOfBinding() {
        // Whenever one or more cards are put into exile during your turn, put a +1/+1 counter on this creature.
        addCard(Zone.BATTLEFIELD, playerA, "Stonebinder's Familiar"); // 1/1
        addCard(Zone.BATTLEFIELD, playerA, "Grizzly Bears"); // 2/2
        // Tap target creature an opponent controls... Cipher
        addCard(Zone.HAND, playerA, "Hands of Binding"); // {1}{U}
        addCard(Zone.BATTLEFIELD, playerA, "Island", 2);

        addCard(Zone.BATTLEFIELD, playerB, "Runeclaw Bear");
        addCard(Zone.BATTLEFIELD, playerB, "Balduvian Bears");

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Hands of Binding", "Runeclaw Bear");
        setChoice(playerA, true); // encode onto a creature
        addTarget(playerA, "Grizzly Bears"); // encode target

        // Turn 3 combat: Grizzly Bears deals combat damage -> cipher casts a copy targeting Balduvian Bears
        attack(3, playerA, "Grizzly Bears");
        setChoice(playerA, true); // cast copy of encoded Hands of Binding
        addTarget(playerA, "Balduvian Bears");

        setStrictChooseMode(true);
        setStopAt(3, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        assertTapped("Runeclaw Bear", true);
        assertTapped("Balduvian Bears", true);
        assertExileCount(playerA, "Hands of Binding", 1);
        assertCounterCount(playerA, "Stonebinder's Familiar", CounterType.P1P1, 1);
    }

    @Test
    public void test_ShellOfTheLastKappa_ExileSpellCopy_RemovesCopyWithoutExilingOrAllowingCast() {
        // {3}, {T}: Exile target instant or sorcery spell that targets you.
        // {3}, {T}, Sacrifice Shell of the Last Kappa: You may cast a spell from among cards exiled with it without paying its mana cost.
        addCard(Zone.BATTLEFIELD, playerA, "Shell of the Last Kappa");
        // Whenever one or more cards are put into exile during your turn, put a +1/+1 counter on this creature.
        addCard(Zone.BATTLEFIELD, playerA, "Stonebinder's Familiar"); // 1/1
        // Lightning Bolt deals 3 damage to any target.
        addCard(Zone.HAND, playerA, "Lightning Bolt"); // {R}
        // Copy target instant or sorcery spell. You may choose new targets for the copy.
        addCard(Zone.HAND, playerA, "Reverberate"); // {R}{R}
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 3);
        addCard(Zone.BATTLEFIELD, playerA, "Wastes", 6);

        // PlayerA casts Lightning Bolt targeting themselves and copies it with Reverberate
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Lightning Bolt", playerA);
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Reverberate", "Lightning Bolt", "Lightning Bolt");
        setChoice(playerA, false); // keep target playerA
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN, 1); // Reverberate resolves

        // Exile the copied Lightning Bolt with Shell of the Last Kappa
        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{3}, {T}: Exile target instant or sorcery spell", "Lightning Bolt[only copy]");
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);

        // Turn 3: sacrifice Shell of the Last Kappa -> nothing exiled with it, so no free cast prompt
        activateAbility(3, PhaseStep.PRECOMBAT_MAIN, playerA, "{3}, {T}, Sacrifice");

        setStrictChooseMode(true);
        setStopAt(3, PhaseStep.BEGIN_COMBAT);
        execute();

        // Only original Lightning Bolt resolved (copy was exiled and removed from stack -> 3 damage, not 6)
        assertLife(playerA, 20 - 3);
        assertLife(playerB, 20);
        assertExileCount(playerA, 0);
        assertCounterCount(playerA, "Stonebinder's Familiar", CounterType.P1P1, 0);
    }

    @Test
    public void test_Guile_CounterSpellCopy_ReplacesCounterWithoutTriggeringBaral() {
        // Guile ruling:
        // A spell exiled this way was never actually countered.
        // (2007-10-01)

        // If a spell or ability you control would counter a spell, instead exile that spell
        // and you may play that card without paying its mana cost.
        addCard(Zone.BATTLEFIELD, playerA, "Guile");
        // Whenever a spell or ability you control counters a spell, you may draw a card. If you do, discard a card.
        addCard(Zone.BATTLEFIELD, playerA, "Baral, Chief of Compliance");
        // Whenever one or more cards are put into exile during your turn, put a +1/+1 counter on this creature.
        addCard(Zone.BATTLEFIELD, playerA, "Stonebinder's Familiar");
        // Counter target spell.
        addCard(Zone.HAND, playerA, "Counterspell"); // {U}{U}
        addCard(Zone.BATTLEFIELD, playerA, "Island", 2);

        // Lightning Bolt deals 3 damage to any target.
        addCard(Zone.HAND, playerA, "Lightning Bolt"); // {R}
        // Copy target instant or sorcery spell. You may choose new targets for the copy.
        addCard(Zone.HAND, playerA, "Reverberate"); // {R}{R}
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 3);

        // PlayerA casts Lightning Bolt and copies it with Reverberate
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Lightning Bolt", playerB);
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Reverberate", "Lightning Bolt", "Lightning Bolt");
        setChoice(playerA, false); // keep target playerB
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN, 1); // Reverberate resolves

        // PlayerA casts Counterspell targeting the copied Lightning Bolt; Guile replaces countering with exiling
        // Under strict choose mode, Baral must NOT trigger (no draw/discard choice)
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Counterspell", "Lightning Bolt[only copy]");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        // Only original Lightning Bolt resolved (copy was exiled by Guile -> 3 damage, not 6)
        assertLife(playerB, 20 - 3);
        assertExileCount(playerA, 0);
        assertCounterCount(playerA, "Stonebinder's Familiar", CounterType.P1P1, 0);
        assertHandCount(playerA, 0);
    }
}
