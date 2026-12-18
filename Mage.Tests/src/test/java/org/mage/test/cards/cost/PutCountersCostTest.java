package org.mage.test.cards.cost;

import mage.abilities.Ability;
import mage.abilities.common.SimpleStaticAbility;
import mage.abilities.effects.ReplacementEffectImpl;
import mage.constants.Duration;
import mage.constants.Outcome;
import mage.constants.PhaseStep;
import mage.constants.Zone;
import mage.counters.CounterType;
import mage.game.Game;
import mage.game.events.AddCountersEvent;
import mage.game.events.GameEvent;
import mage.util.CardUtil;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestPlayerBase;

/**
 * Tests that counters put on permanents or players as a cost are not treated as effects
 * for replacement effects that only apply to effects, while still allowing replacement effects
 * that apply regardless of source (and chained effect-only replacements per rule 614.16).
 * <p>
 * 609.1
 * An effect is something that happens in the game as a result of a spell or ability. When a
 * spell, activated ability, or triggered ability resolves, it may create one or more one-shot or
 * continuous effects. Static abilities may create one or more continuous effects. Text itself is
 * never an effect.
 * <p>
 * 614.16
 * Some replacement effects apply "if an effect would create one or more tokens" or "if an effect
 * would put one or more counters on a permanent." These replacement effects apply if the effect
 * of a resolving spell or ability creates a token or puts a counter on a permanent, and they also
 * apply if another replacement or prevention effect does so, even if the original event being
 * modified wasn't itself an effect.
 *
 * @author JayDi85
 */
public class PutCountersCostTest extends CardTestPlayerBase {

    @Test
    public void test_PutCountersTargetCost_NotDoubledByDoublingSeason_HatchetBully() {
        // If an effect would put one or more counters on a permanent you control, it puts twice that many of those counters on that permanent instead.
        addCard(Zone.BATTLEFIELD, playerA, "Doubling Season");
        //
        // {2}{R}, {T}, Put a -1/-1 counter on a creature you control: This creature deals 2 damage to any target.
        addCard(Zone.BATTLEFIELD, playerA, "Hatchet Bully"); // 3/3
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 3);
        //
        addCard(Zone.BATTLEFIELD, playerA, "Craw Wurm"); // 6/4 creature to receive the cost counter

        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{2}{R}, {T}", playerB);
        setChoice(playerA, "Craw Wurm"); // choose creature for put -1/-1 counter cost

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertLife(playerB, 20 - 2);
        // Cost is not an effect -> only 1 -1/-1 counter (not doubled to 2)
        assertCounterCount(playerA, "Craw Wurm", CounterType.M1M1, 1);
        assertPowerToughness(playerA, "Craw Wurm", 6 - 1, 4 - 1);
    }

    @Test
    public void test_PutCountersTargetCost_DoublingSeasonAppliesAfterWindingConstrictor_HatchetBully() {
        // If an effect would put one or more counters on a permanent you control, it puts twice that many of those counters on that permanent instead.
        addCard(Zone.BATTLEFIELD, playerA, "Doubling Season");
        // If one or more counters would be put on an artifact or creature you control, that many plus one of each of those kinds of counters are put on that permanent instead.
        addCard(Zone.BATTLEFIELD, playerA, "Winding Constrictor");
        //
        // {2}{R}, {T}, Put a -1/-1 counter on a creature you control: This creature deals 2 damage to any target.
        addCard(Zone.BATTLEFIELD, playerA, "Hatchet Bully"); // 3/3
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 3);
        //
        addCard(Zone.BATTLEFIELD, playerA, "Enormous Baloth"); // 7/7 creature to survive 4 -1/-1 counters

        // Cost (1, non-effect) cannot be replaced by Doubling Season first -> Winding Constrictor applies (1 + 1 = 2),
        // then Doubling Season applies per 614.16 (2 * 2 = 4), with no replacement order choice
        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{2}{R}, {T}", playerB);
        setChoice(playerA, "Enormous Baloth"); // choose creature for put -1/-1 counter cost

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertLife(playerB, 20 - 2);
        assertCounterCount(playerA, "Enormous Baloth", CounterType.M1M1, (1 + 1) * 2);
        assertPowerToughness(playerA, "Enormous Baloth", 7 - 4, 7 - 4);
    }

    @Test
    public void test_BlightCost_NotDoubledByDoublingSeason_GristleGlutton() {
        // If an effect would put one or more counters on a permanent you control, it puts twice that many of those counters on that permanent instead.
        addCard(Zone.BATTLEFIELD, playerA, "Doubling Season");
        //
        // {T}, Blight 1: Discard a card. If you do, draw a card.
        addCard(Zone.BATTLEFIELD, playerA, "Gristle Glutton"); // 1/3
        addCard(Zone.HAND, playerA, "Grizzly Bears"); // card to discard
        //
        addCard(Zone.BATTLEFIELD, playerA, "Craw Wurm"); // 6/4 creature to receive blight 1 cost

        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}, Blight 1");
        setChoice(playerA, "Craw Wurm"); // choose creature for blight 1 cost
        setChoice(playerA, "Grizzly Bears"); // discard to draw a card

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        // Blight paid as a cost is not an effect -> only 1 -1/-1 counter (not doubled to 2)
        assertCounterCount(playerA, "Craw Wurm", CounterType.M1M1, 1);
        assertPowerToughness(playerA, "Craw Wurm", 6 - 1, 4 - 1);
    }

    @Test
    public void test_BlightCost_DoublingSeasonAppliesAfterWindingConstrictor_GristleGlutton() {
        // If an effect would put one or more counters on a permanent you control, it puts twice that many of those counters on that permanent instead.
        addCard(Zone.BATTLEFIELD, playerA, "Doubling Season");
        // If one or more counters would be put on an artifact or creature you control, that many plus one of each of those kinds of counters are put on that permanent instead.
        addCard(Zone.BATTLEFIELD, playerA, "Winding Constrictor");
        //
        // {T}, Blight 1: Discard a card. If you do, draw a card.
        addCard(Zone.BATTLEFIELD, playerA, "Gristle Glutton"); // 1/3
        addCard(Zone.HAND, playerA, "Grizzly Bears"); // card to discard
        //
        addCard(Zone.BATTLEFIELD, playerA, "Enormous Baloth"); // 7/7 creature to survive 4 -1/-1 counters

        // Blight cost (1, non-effect) -> Winding Constrictor first (1 + 1 = 2), then Doubling Season (2 * 2 = 4)
        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}, Blight 1");
        setChoice(playerA, "Enormous Baloth"); // choose creature for blight 1 cost
        setChoice(playerA, "Grizzly Bears"); // discard to draw a card

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertCounterCount(playerA, "Enormous Baloth", CounterType.M1M1, (1 + 1) * 2);
        assertPowerToughness(playerA, "Enormous Baloth", 7 - 4, 7 - 4);
    }

    @Test
    public void test_BlightEffect_StillDoubledByDoublingSeason_ChaosSpewer() {
        // If an effect would put one or more counters on a permanent you control, it puts twice that many of those counters on that permanent instead.
        addCard(Zone.BATTLEFIELD, playerA, "Doubling Season");
        //
        // When this creature enters, you may pay {2}. If you don't, blight 2.
        addCard(Zone.HAND, playerA, "Chaos Spewer"); // {2}{B/R}, 5/4
        addCard(Zone.BATTLEFIELD, playerA, "Swamp", 3);
        //
        addCard(Zone.BATTLEFIELD, playerA, "Enormous Baloth"); // 7/7 creature to receive blight 2 effect

        // Blight 2 here is an effect (not a cost) -> doubled by Doubling Season to 2 * 2 = 4
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Chaos Spewer");
        setChoice(playerA, false); // decline paying {2} -> resolve blight 2 effect
        setChoice(playerA, "Enormous Baloth"); // choose creature for blight 2 effect

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertCounterCount(playerA, "Enormous Baloth", CounterType.M1M1, 2 * 2);
        assertPowerToughness(playerA, "Enormous Baloth", 7 - 4, 7 - 4);
    }

    @Test
    public void test_GetPoisonCountersCost_NotModifiedByEffectOnlyReplacement_TheSerpentSociety() {
        // Custom effect-only player counter doubler: doubles counters put on you only if put by an effect
        addCustomCardWithAbility(
                "Effect Only Player Counter Doubler", playerA,
                new SimpleStaticAbility(new EffectOnlyPlayerCounterDoublerEffect())
        );
        //
        // Ward -- Get five poison counters.
        addCard(Zone.BATTLEFIELD, playerB, "The Serpent Society"); // 3/4
        //
        // Lightning Bolt deals 3 damage to any target.
        addCard(Zone.HAND, playerA, "Lightning Bolt"); // {R}
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 1);

        // Targeting The Serpent Society triggers Ward; paying 5 poison counters is a cost (not an effect),
        // so the effect-only doubler does not double 5 -> 10 (playerA gets 5 poison counters and does not lose)
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Lightning Bolt", "The Serpent Society");
        setChoice(playerA, true); // pay ward cost (get 5 poison counters)

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertCounterCount(playerA, CounterType.POISON, 5);
        assertLife(playerA, 20);
    }

    @Test
    public void test_GetPoisonCountersCost_DoubledByVorinclex_TheSerpentSociety() {
        // If you would put one or more counters on a permanent or player, put twice that many of each of those kinds of counters on that permanent or player instead.
        addCard(Zone.BATTLEFIELD, playerA, "Vorinclex, Monstrous Raider");
        //
        // Ward -- Get five poison counters.
        addCard(Zone.BATTLEFIELD, playerB, "The Serpent Society"); // 3/4
        //
        // Lightning Bolt deals 3 damage to any target.
        addCard(Zone.HAND, playerA, "Lightning Bolt"); // {R}
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 1);

        // Vorinclex applies even to costs ("If you would put...") -> playerA gets 5 * 2 = 10 poison counters and loses
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Lightning Bolt", "The Serpent Society");
        setChoice(playerA, true); // pay ward cost (get 5 poison counters -> doubled to 10)

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertCounterCount(playerA, CounterType.POISON, 5 * 2);
        assertLostTheGame(playerA);
    }

    private static final class EffectOnlyPlayerCounterDoublerEffect extends ReplacementEffectImpl {

        EffectOnlyPlayerCounterDoublerEffect() {
            super(Duration.WhileOnBattlefield, Outcome.Neutral, false);
        }

        private EffectOnlyPlayerCounterDoublerEffect(final EffectOnlyPlayerCounterDoublerEffect effect) {
            super(effect);
        }

        @Override
        public boolean checksEventType(GameEvent event, Game game) {
            return event.getType() == GameEvent.EventType.ADD_COUNTERS;
        }

        @Override
        public boolean applies(GameEvent event, Ability source, Game game) {
            if (!event.getTargetId().equals(source.getControllerId())) {
                return false;
            }
            for (AddCountersEvent.CounterEntry entry : ((AddCountersEvent) event).getCounters()) {
                if (entry.getCount() > 0 && entry.isEffect()) {
                    return true;
                }
            }
            return false;
        }

        @Override
        public boolean replaceEvent(GameEvent event, Ability source, Game game) {
            for (AddCountersEvent.CounterEntry entry : ((AddCountersEvent) event).getCounters()) {
                if (entry.getCount() > 0 && entry.isEffect()) {
                    entry.setAmountForCounters(CardUtil.overflowMultiply(entry.getCount(), 2), true);
                }
            }
            return false;
        }

        @Override
        public EffectOnlyPlayerCounterDoublerEffect copy() {
            return new EffectOnlyPlayerCounterDoublerEffect(this);
        }
    }
}
