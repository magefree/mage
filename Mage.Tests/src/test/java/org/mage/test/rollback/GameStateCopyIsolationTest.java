package org.mage.test.rollback;

import mage.ObjectColor;
import mage.cards.Card;
import mage.constants.CardType;
import mage.constants.PhaseStep;
import mage.constants.SubType;
import mage.constants.SuperType;
import mage.constants.Zone;
import mage.game.GameState;
import mage.game.LookedAt;
import mage.game.MageObjectAttribute;
import mage.game.stack.Spell;
import mage.players.Player;
import org.junit.Assert;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestPlayerBase;

import java.util.UUID;

/**
 * Verifies that copying and restoring GameState isolates mutable fields on players,
 * MageObjectAttribute, LookedAt, and Spell copies.
 *
 * @author JayDi85
 */
public class GameStateCopyIsolationTest extends CardTestPlayerBase {

    @Test
    public void test_PlayerCopyAndRestore_PayLifeCostRestrictionsIsolated() {
        // Players can't pay life or sacrifice nonland permanents to cast spells or activate abilities.
        addCard(Zone.BATTLEFIELD, playerA, "Yasharn, Implacable Earth");

        runCode("copying or restoring Player must not share mutable payLifeCostRestrictions",
                1, PhaseStep.PRECOMBAT_MAIN, playerA, (info, player, game) -> {
                    Player livePlayer = game.getPlayer(playerA.getId());
                    Assert.assertFalse("Yasharn must apply pay-life cost restrictions", livePlayer.getPayLifeCostRestrictions().isEmpty());

                    GameState copyState = game.getState().copy();
                    Player copyPlayer = copyState.getPlayer(playerA.getId());
                    copyPlayer.getPayLifeCostRestrictions().clear();

                    Assert.assertFalse("clearing restrictions on copied state must not mutate live player",
                            livePlayer.getPayLifeCostRestrictions().isEmpty());

                    int bookmark = game.bookmarkState();
                    livePlayer.getPayLifeCostRestrictions().clear();
                    Assert.assertTrue(livePlayer.getPayLifeCostRestrictions().isEmpty());

                    Assert.assertNotNull(game.restoreState(bookmark, "test payLifeCostRestrictions restore"));
                    Assert.assertFalse("restore must bring back pay-life cost restrictions",
                            livePlayer.getPayLifeCostRestrictions().isEmpty());
                });

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();
    }

    @Test
    public void test_PlayerCopy_CommandersIdsIsolated() {
        addCard(Zone.BATTLEFIELD, playerA, "Grizzly Bears"); // 2/2

        runCode("copying Player must not share mutable commandersIds set",
                1, PhaseStep.PRECOMBAT_MAIN, playerA, (info, player, game) -> {
                    Player livePlayer = game.getPlayer(playerA.getId());
                    UUID origCommanderId = UUID.randomUUID();
                    livePlayer.addCommanderId(origCommanderId);

                    GameState copyState = game.getState().copy();
                    Player copyPlayer = copyState.getPlayer(playerA.getId());
                    UUID extraCommanderId = UUID.randomUUID();
                    copyPlayer.addCommanderId(extraCommanderId);

                    Assert.assertTrue(livePlayer.getCommandersIds().contains(origCommanderId));
                    Assert.assertFalse("mutating commandersIds on copy must not leak to live player",
                            livePlayer.getCommandersIds().contains(extraCommanderId));
                });

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();
    }

    @Test
    public void test_MageObjectAttributeCopy_CharacteristicsIsolated() {
        addCard(Zone.HAND, playerA, "Grizzly Bears"); // {1}{G} green Bear creature

        runCode("copying MageObjectAttribute must not share mutable color, subtype, cardType, or superType",
                1, PhaseStep.PRECOMBAT_MAIN, playerA, (info, player, game) -> {
                    Card bears = player.getHand().getCards(game).iterator().next();
                    MageObjectAttribute origAttr = game.getState().getCreateMageObjectAttribute(bears, game);

                    GameState copyState = game.getState().copy();
                    MageObjectAttribute copyAttr = copyState.getMageObjectAttribute(bears.getId());
                    Assert.assertNotNull(copyAttr);

                    copyAttr.getColor().setRed(true);
                    copyAttr.getSubtype().add(SubType.GOBLIN);
                    copyAttr.getCardType().add(CardType.ARTIFACT);
                    copyAttr.getSuperType().add(SuperType.LEGENDARY);

                    Assert.assertFalse("color mutation on copy must not leak to live MageObjectAttribute", origAttr.getColor().isRed());
                    Assert.assertFalse("subtype mutation on copy must not leak to live MageObjectAttribute", origAttr.getSubtype().contains(SubType.GOBLIN));
                    Assert.assertFalse("cardType mutation on copy must not leak to live MageObjectAttribute", origAttr.getCardType().contains(CardType.ARTIFACT));
                    Assert.assertFalse("superType mutation on copy must not leak to live MageObjectAttribute", origAttr.getSuperType().contains(SuperType.LEGENDARY));
                });

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();
    }

    @Test
    public void test_GameStateCopyAndRestore_LookedAtIsolated() {
        addCard(Zone.HAND, playerA, "Grizzly Bears"); // 2/2
        addCard(Zone.HAND, playerA, "Mountain");

        runCode("copying and restoring GameState must isolate LookedAt entries",
                1, PhaseStep.PRECOMBAT_MAIN, playerA, (info, player, game) -> {
                    Card bears = player.getHand().getCards(game).stream()
                            .filter(c -> c.getName().equals("Grizzly Bears")).findFirst().orElse(null);
                    Card mountain = player.getHand().getCards(game).stream()
                            .filter(c -> c.getName().equals("Mountain")).findFirst().orElse(null);
                    Assert.assertNotNull(bears);
                    Assert.assertNotNull(mountain);

                    game.getState().getLookedAt(playerA.getId()).add("Peek", bears);

                    GameState copyState = game.getState().copy();
                    LookedAt copyLookedAt = copyState.getLookedAt(playerA.getId());
                    copyLookedAt.add("SimPeek", mountain);

                    Assert.assertFalse("adding LookedAt entry in copied state must not leak to live state",
                            game.getState().getLookedAt(playerA.getId()).containsKey("SimPeek"));
                    Assert.assertTrue(game.getState().getLookedAt(playerA.getId()).containsKey("Peek"));

                    int bookmark = game.bookmarkState();
                    game.getState().getLookedAt(playerA.getId()).add("AfterBookmark", mountain);
                    Assert.assertTrue(game.getState().getLookedAt(playerA.getId()).containsKey("AfterBookmark"));

                    Assert.assertNotNull(game.restoreState(bookmark, "test LookedAt restore"));
                    Assert.assertFalse("restore must roll back LookedAt additions made after bookmark",
                            game.getState().getLookedAt(playerA.getId()).containsKey("AfterBookmark"));
                    Assert.assertTrue(game.getState().getLookedAt(playerA.getId()).containsKey("Peek"));
                });

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();
    }

    @Test
    public void test_SpellCopy_PreservesFrameColor() {
        // Lightning Bolt deals 3 damage to any target.
        addCard(Zone.HAND, playerA, "Lightning Bolt"); // {R}
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 1);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Lightning Bolt", playerB);
        runCode("copying a Spell on stack must preserve its frameColor instead of overwriting it with spell color",
                1, PhaseStep.PRECOMBAT_MAIN, playerA, (info, player, game) -> {
                    Spell liveSpell = game.getStack().getSpell(game.getStack().getFirst().getId());
                    Assert.assertNotNull(liveSpell);

                    ObjectColor origColor = liveSpell.getColor(null).copy();
                    ObjectColor origFrameColor = liveSpell.getFrameColor(null).copy();
                    Assert.assertTrue("Lightning Bolt spell color must be red", origColor.isRed());
                    Assert.assertNotEquals("test requires spell color and frameColor to differ", origColor, origFrameColor);

                    Spell copiedSpell = liveSpell.copy();
                    Assert.assertEquals("copied spell must keep original color", origColor, copiedSpell.getColor(null));
                    Assert.assertEquals("copied spell must keep original frameColor", origFrameColor, copiedSpell.getFrameColor(null));
                });

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertLife(playerB, 20 - 3);
    }
}
