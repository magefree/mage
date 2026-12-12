package org.mage.test.rollback;

import mage.abilities.effects.Effect;
import mage.abilities.effects.common.ExileAdventureSpellEffect;
import mage.abilities.effects.common.ExileVengeanceSpellEffect;
import mage.abilities.effects.common.ReturnToHandSpellEffect;
import mage.abilities.effects.common.ShuffleSpellEffect;
import mage.cards.Card;
import mage.constants.PhaseStep;
import mage.constants.Zone;
import mage.game.GameState;
import mage.game.stack.Spell;
import mage.target.targetpointer.FixedTarget;
import mage.target.targetpointer.TargetPointer;
import org.junit.Assert;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestPlayerBase;

import java.util.concurrent.atomic.AtomicReference;

/**
 * Verifies that spell resolution effects (adventure exile, vengeance exile, return-to-hand,
 * and shuffle-into-library) do not share mutable singleton state across cards or GameState copies.
 *
 * @author JayDi85
 */
public class SpellResolutionEffectIsolationTest extends CardTestPlayerBase {

    @Test
    public void test_AdventureExile_NotSharedAcrossStateCopies() {
        // Stomp ({1}{R} Instant — Adventure): Damage can't be prevented this turn. Stomp deals 2 damage to any target.
        addCard(Zone.HAND, playerA, "Bonecrusher Giant");
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 2);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Stomp", playerB);
        runCode("ExileAdventureSpellEffect must not be shared across GameState copies",
                1, PhaseStep.PRECOMBAT_MAIN, playerA, (info, player, game) -> {
                    Spell liveSpell = game.getStack().getSpell(game.getStack().getFirst().getId());
                    Assert.assertNotNull(liveSpell);
                    Effect liveEffect = liveSpell.getSpellAbility().getEffects().stream()
                            .filter(ExileAdventureSpellEffect.class::isInstance)
                            .findFirst().orElse(null);
                    Assert.assertNotNull(liveEffect);

                    GameState copyState = game.getState().copy();
                    Spell copySpell = copyState.getStack().getSpell(liveSpell.getId());
                    Assert.assertNotNull(copySpell);
                    Effect copyEffect = copySpell.getSpellAbility().getEffects().stream()
                            .filter(ExileAdventureSpellEffect.class::isInstance)
                            .findFirst().orElse(null);
                    Assert.assertNotNull(copyEffect);

                    Assert.assertNotSame("ExileAdventureSpellEffect must not be shared across GameState copies",
                            liveEffect, copyEffect);
                    copyEffect.setValue("simTag", "mutated");
                    Assert.assertNull("setValue on copied ExileAdventureSpellEffect must not leak to live effect",
                            liveEffect.getValue("simTag"));
                });

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertLife(playerB, 20 - 2);
        assertExileCount(playerA, "Bonecrusher Giant", 1);
    }

    @Test
    public void test_VengeanceExile_NotSharedAcrossStateCopies() {
        // Dark Tutor ({1}{B}{B} Sorcery — Vengeance): Cast only from your graveyard. Search your library for a card,
        // put it into your hand or graveyard, then shuffle. You lose 3 life. Then exile it.
        addCard(Zone.GRAVEYARD, playerA, "Hela, Mistress of Darkness");
        addCard(Zone.LIBRARY, playerA, "Swamp");
        addCard(Zone.BATTLEFIELD, playerA, "Swamp", 3);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Dark Tutor");
        runCode("ExileVengeanceSpellEffect must not be shared across GameState copies",
                1, PhaseStep.PRECOMBAT_MAIN, playerA, (info, player, game) -> {
                    Spell liveSpell = game.getStack().getSpell(game.getStack().getFirst().getId());
                    Assert.assertNotNull(liveSpell);
                    Effect liveEffect = liveSpell.getSpellAbility().getEffects().stream()
                            .filter(ExileVengeanceSpellEffect.class::isInstance)
                            .findFirst().orElse(null);
                    Assert.assertNotNull(liveEffect);

                    GameState copyState = game.getState().copy();
                    Spell copySpell = copyState.getStack().getSpell(liveSpell.getId());
                    Assert.assertNotNull(copySpell);
                    Effect copyEffect = copySpell.getSpellAbility().getEffects().stream()
                            .filter(ExileVengeanceSpellEffect.class::isInstance)
                            .findFirst().orElse(null);
                    Assert.assertNotNull(copyEffect);

                    Assert.assertNotSame("ExileVengeanceSpellEffect must not be shared across GameState copies",
                            liveEffect, copyEffect);
                    copyEffect.setValue("simTag", "mutated");
                    Assert.assertNull("setValue on copied ExileVengeanceSpellEffect must not leak to live effect",
                            liveEffect.getValue("simTag"));
                });
        addTarget(playerA, "Swamp");
        setChoice(playerA, true); // put into hand

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertLife(playerA, 20 - 3);
        assertExileCount(playerA, "Hela, Mistress of Darkness", 1);
    }

    @Test
    public void test_ClashReturnToHand_DoesNotMutateOtherCardEffect() {
        // Release the Ants deals 1 damage to any target. Clash with an opponent. If you win, return Release the Ants to its owner's hand.
        addCard(Zone.HAND, playerA, "Release the Ants"); // {1}{R}
        // Hanabi Blast deals 2 damage to any target. Return Hanabi Blast to its owner's hand, then discard a card at random.
        addCard(Zone.HAND, playerA, "Hanabi Blast"); // {1}{R}{R}
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 2);
        addCard(Zone.LIBRARY, playerA, "Emrakul, the Aeons Torn"); // MV 15 -> wins clash
        addCard(Zone.LIBRARY, playerB, "Mountain"); // MV 0 -> loses clash
        skipInitShuffling();

        AtomicReference<Effect> hanabiEffectRef = new AtomicReference<>();
        AtomicReference<TargetPointer> hanabiPointerBeforeRef = new AtomicReference<>();

        runCode("record untouched Hanabi Blast ReturnToHandSpellEffect before resolving Release the Ants",
                1, PhaseStep.PRECOMBAT_MAIN, playerA, (info, player, game) -> {
                    Card hanabi = player.getHand().getCards(game).stream()
                            .filter(c -> c.getName().equals("Hanabi Blast"))
                            .findFirst().orElse(null);
                    Assert.assertNotNull(hanabi);
                    Effect hanabiEffect = hanabi.getSpellAbility().getEffects().stream()
                            .filter(ReturnToHandSpellEffect.class::isInstance)
                            .findFirst().orElse(null);
                    Assert.assertNotNull(hanabiEffect);
                    hanabiEffectRef.set(hanabiEffect);
                    hanabiPointerBeforeRef.set(hanabiEffect.getTargetPointer());
                });

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Release the Ants", playerB);
        setChoice(playerA, playerB.getName()); // select opponent to clash with
        setChoice(playerA, false); // keep Emrakul on top
        setChoice(playerB, false); // keep Mountain on top
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);

        runCode("winning clash on Release the Ants must not mutate Hanabi Blast's ReturnToHandSpellEffect",
                1, PhaseStep.PRECOMBAT_MAIN, playerA, (info, player, game) -> {
                    Effect hanabiEffect = hanabiEffectRef.get();
                    Assert.assertSame("untouched card's ReturnToHandSpellEffect targetPointer must not be mutated by another spell's clash",
                            hanabiPointerBeforeRef.get(), hanabiEffect.getTargetPointer());
                });

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertLife(playerB, 20 - 1);
        assertHandCount(playerA, "Release the Ants", 1);
    }

    @Test
    public void test_ShuffleSpell_NotSharedAcrossStateCopies() {
        // Red Sun's Zenith deals X damage to any target. If a creature dealt damage this way would die this turn,
        // exile it instead. Shuffle Red Sun's Zenith into its owner's library.
        addCard(Zone.HAND, playerA, "Red Sun's Zenith"); // {X}{R}
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 2);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Red Sun's Zenith", playerB);
        setChoice(playerA, "X=1");
        runCode("ShuffleSpellEffect must not be shared across GameState copies",
                1, PhaseStep.PRECOMBAT_MAIN, playerA, (info, player, game) -> {
                    Spell liveSpell = game.getStack().getSpell(game.getStack().getFirst().getId());
                    Assert.assertNotNull(liveSpell);
                    Effect liveEffect = liveSpell.getSpellAbility().getEffects().stream()
                            .filter(ShuffleSpellEffect.class::isInstance)
                            .findFirst().orElse(null);
                    Assert.assertNotNull(liveEffect);

                    GameState copyState = game.getState().copy();
                    Spell copySpell = copyState.getStack().getSpell(liveSpell.getId());
                    Assert.assertNotNull(copySpell);
                    Effect copyEffect = copySpell.getSpellAbility().getEffects().stream()
                            .filter(ShuffleSpellEffect.class::isInstance)
                            .findFirst().orElse(null);
                    Assert.assertNotNull(copyEffect);

                    Assert.assertNotSame("ShuffleSpellEffect must not be shared across GameState copies",
                            liveEffect, copyEffect);
                    copyEffect.setTargetPointer(new FixedTarget(playerB.getId()));
                    Assert.assertFalse("setTargetPointer on copied ShuffleSpellEffect must not leak to live effect",
                            liveEffect.getTargetPointer() instanceof FixedTarget);
                });

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertLife(playerB, 20 - 1);
        assertLibraryCount(playerA, "Red Sun's Zenith", 1);
    }
}
