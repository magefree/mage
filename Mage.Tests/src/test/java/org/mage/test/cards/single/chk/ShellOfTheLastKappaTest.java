package org.mage.test.cards.single.chk;

import mage.constants.PhaseStep;
import mage.constants.Zone;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestPlayerBase;

/**
 * @author JayDi85
 */
public class ShellOfTheLastKappaTest extends CardTestPlayerBase {

    @Test
    public void test_ExileSpellTargetingYou_CastFromExileForFree() {
        // {3}, {T}: Exile target instant or sorcery spell that targets you.
        // {3}, {T}, Sacrifice Shell of the Last Kappa: You may cast a spell from among cards exiled with it without paying its mana cost.
        addCard(Zone.BATTLEFIELD, playerA, "Shell of the Last Kappa");
        // Whenever a spell or ability you control counters a spell, you may draw a card. If you do, discard a card.
        addCard(Zone.BATTLEFIELD, playerA, "Baral, Chief of Compliance");
        addCard(Zone.BATTLEFIELD, playerA, "Wastes", 3);

        // Whenever a spell you've cast is countered, draw a card.
        addCard(Zone.BATTLEFIELD, playerB, "Multani's Presence");
        // Lightning Bolt deals 3 damage to any target.
        addCard(Zone.HAND, playerB, "Lightning Bolt"); // {R}
        addCard(Zone.BATTLEFIELD, playerB, "Mountain", 1);

        // Turn 2: PlayerB casts Lightning Bolt targeting PlayerA; PlayerA exiles it with Shell
        // Exiling a spell does not counter it -> neither Baral nor Multani's Presence triggers
        castSpell(2, PhaseStep.PRECOMBAT_MAIN, playerB, "Lightning Bolt", playerA);
        activateAbility(2, PhaseStep.PRECOMBAT_MAIN, playerA, "{3}, {T}: Exile target instant or sorcery spell", "Lightning Bolt");
        waitStackResolved(2, PhaseStep.PRECOMBAT_MAIN);
        checkExileCount("Lightning Bolt exiled with Shell", 2, PhaseStep.POSTCOMBAT_MAIN, playerB, "Lightning Bolt", 1);
        checkLife("PlayerA took no damage from exiled bolt", 2, PhaseStep.POSTCOMBAT_MAIN, playerA, 20);
        checkHandCount("Multani's Presence did not trigger (spell was exiled, not countered)", 2, PhaseStep.POSTCOMBAT_MAIN, playerB, 1); // only turn 2 draw

        // Turn 3: PlayerA sacrifices Shell to cast the exiled Lightning Bolt at PlayerB without paying its mana cost
        activateAbility(3, PhaseStep.PRECOMBAT_MAIN, playerA, "{3}, {T}, Sacrifice");
        setChoice(playerA, true); // cast exiled card without paying its mana cost
        addTarget(playerA, playerB);

        setStrictChooseMode(true);
        setStopAt(3, PhaseStep.BEGIN_COMBAT);
        execute();

        assertLife(playerA, 20);
        assertLife(playerB, 20 - 3);
        assertGraveyardCount(playerA, "Shell of the Last Kappa", 1);
        assertGraveyardCount(playerB, "Lightning Bolt", 1);
        assertExileCount(playerB, 0);
    }

    @Test
    public void test_ExileUncounterableSpellTargetingYou_PreventsResolutionAndAllowsCast() {
        // Shell of the Last Kappa ruling:
        // Exiling a spell prevents that spell from resolving, but it doesn't technically "counter"
        // anything. This means that Shell of the Last Kappa can exile spells which "can't be
        // countered."
        // (2004-12-01)

        // {3}, {T}: Exile target instant or sorcery spell that targets you.
        // {3}, {T}, Sacrifice Shell of the Last Kappa: You may cast a spell from among cards exiled with it without paying its mana cost.
        addCard(Zone.BATTLEFIELD, playerA, "Shell of the Last Kappa");
        addCard(Zone.BATTLEFIELD, playerA, "Wastes", 3);

        // Banefire deals X damage to any target.
        // If X is 5 or more, this spell can't be countered and the damage can't be prevented.
        addCard(Zone.HAND, playerB, "Banefire"); // {X}{R}
        addCard(Zone.BATTLEFIELD, playerB, "Mountain", 6);

        // Turn 2: PlayerB casts uncounterable Banefire (X=5) targeting PlayerA; Shell exiles it anyway
        castSpell(2, PhaseStep.PRECOMBAT_MAIN, playerB, "Banefire", playerA);
        setChoice(playerB, "X=5");
        activateAbility(2, PhaseStep.PRECOMBAT_MAIN, playerA, "{3}, {T}: Exile target instant or sorcery spell", "Banefire");
        waitStackResolved(2, PhaseStep.PRECOMBAT_MAIN);
        checkExileCount("uncounterable Banefire exiled with Shell", 2, PhaseStep.POSTCOMBAT_MAIN, playerB, "Banefire", 1);
        checkLife("PlayerA took no damage from exiled Banefire", 2, PhaseStep.POSTCOMBAT_MAIN, playerA, 20);

        // Turn 3: PlayerA sacrifices Shell to cast exiled Banefire (X=0 without paying mana cost)
        activateAbility(3, PhaseStep.PRECOMBAT_MAIN, playerA, "{3}, {T}, Sacrifice");
        setChoice(playerA, true); // cast exiled Banefire for free (X=0)
        addTarget(playerA, playerB);

        setStrictChooseMode(true);
        setStopAt(3, PhaseStep.BEGIN_COMBAT);
        execute();

        assertLife(playerA, 20);
        assertLife(playerB, 20);
        assertGraveyardCount(playerA, "Shell of the Last Kappa", 1);
        assertGraveyardCount(playerB, "Banefire", 1);
        assertExileCount(playerB, 0);
    }
}
