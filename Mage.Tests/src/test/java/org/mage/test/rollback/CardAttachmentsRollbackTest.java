package org.mage.test.rollback;

import mage.cards.Card;
import mage.constants.PhaseStep;
import mage.constants.Zone;
import mage.game.permanent.Permanent;
import org.junit.Assert;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestPlayerBase;

/**
 * Verifies that attachments on non-battlefield cards are restored on rollback and cleared on zone changes
 * (issue #7228, PR #16824).
 *
 * @author JayDi85
 */
public class CardAttachmentsRollbackTest extends CardTestPlayerBase {

    @Test
    public void test_TurnRollback_AnimateDead() {
        // Enchant creature card in a graveyard
        // When this Aura enters, if it's on the battlefield, it loses "enchant creature card in a graveyard"
        // and gains "enchant creature put onto the battlefield with this Aura." Return enchanted creature card
        // to the battlefield under your control and attach this Aura to it.
        // Enchanted creature gets -1/-0.
        addCard(Zone.HAND, playerA, "Animate Dead"); // {1}{B}
        addCard(Zone.BATTLEFIELD, playerA, "Swamp", 2);
        //
        addCard(Zone.GRAVEYARD, playerA, "Grizzly Bears"); // 2/2

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Animate Dead", "Grizzly Bears");
        rollbackTurns(1, PhaseStep.END_TURN, playerA, 0);

        rollbackAfterActionsStart();
        runCode("card in graveyard must have no stale attachments after rollback",
                1, PhaseStep.PRECOMBAT_MAIN, playerA, (info, player, game) -> {
                    Card bears = player.getGraveyard().getCards(game).stream()
                            .filter(c -> c.getName().equals("Grizzly Bears"))
                            .findFirst()
                            .orElse(null);
                    Assert.assertNotNull("Grizzly Bears must be back in graveyard after rollback", bears);
                    Assert.assertTrue("Grizzly Bears must have no attachments after rollback", bears.getAttachments(game).isEmpty());
                });
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Animate Dead", "Grizzly Bears");
        rollbackAfterActionsEnd();

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertPermanentCount(playerA, "Animate Dead", 1);
        assertPermanentCount(playerA, "Grizzly Bears", 1);
        assertPowerToughness(playerA, "Grizzly Bears", 1, 2);
        assertAttachedTo(playerA, "Animate Dead", "Grizzly Bears", true);
    }

    @Test
    public void test_TurnRollback_DanceOfTheDead() {
        // Enchant creature card in a graveyard
        // When this Aura enters, if it's on the battlefield, it loses "enchant creature card in a graveyard"
        // and gains "enchant creature put onto the battlefield with this Aura." Put enchanted creature card
        // onto the battlefield tapped under your control and attach this Aura to it.
        // Enchanted creature gets +1/+1 and doesn't untap during its controller's untap step.
        addCard(Zone.HAND, playerA, "Dance of the Dead"); // {1}{B}
        addCard(Zone.BATTLEFIELD, playerA, "Swamp", 2);
        //
        addCard(Zone.GRAVEYARD, playerA, "Grizzly Bears"); // 2/2

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Dance of the Dead", "Grizzly Bears");
        rollbackTurns(1, PhaseStep.END_TURN, playerA, 0);

        rollbackAfterActionsStart();
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Dance of the Dead", "Grizzly Bears");
        rollbackAfterActionsEnd();

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertPermanentCount(playerA, "Dance of the Dead", 1);
        assertPermanentCount(playerA, "Grizzly Bears", 1);
        assertPowerToughness(playerA, "Grizzly Bears", 3, 3);
        assertTapped("Grizzly Bears", true);
        assertAttachedTo(playerA, "Dance of the Dead", "Grizzly Bears", true);
    }

    @Test
    public void test_TurnRollback_DanceOfTheDead_AlreadyOnBattlefield() {
        // Enchant creature card in a graveyard
        // Put enchanted creature card onto the battlefield tapped under your control and attach this Aura to it.
        // Enchanted creature gets +1/+1 and doesn't untap during its controller's untap step.
        // At the beginning of the upkeep of enchanted creature's controller, that player may pay {1}{B}. If the player does, untap that creature.
        addCard(Zone.HAND, playerA, "Dance of the Dead"); // {1}{B}
        addCard(Zone.BATTLEFIELD, playerA, "Swamp", 2);
        //
        addCard(Zone.GRAVEYARD, playerA, "Grizzly Bears"); // 2/2

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Dance of the Dead", "Grizzly Bears");

        setChoice(playerA, false); // decline paying {1}{B} on turn 3 upkeep
        rollbackTurns(3, PhaseStep.POSTCOMBAT_MAIN, playerA, 0);

        rollbackAfterActionsStart();
        setChoice(playerA, true); // pay {1}{B} on turn 3 upkeep after rollback
        rollbackAfterActionsEnd();

        setStrictChooseMode(true);
        setStopAt(3, PhaseStep.END_TURN);
        execute();

        assertPermanentCount(playerA, "Dance of the Dead", 1);
        assertPermanentCount(playerA, "Grizzly Bears", 1);
        assertPowerToughness(playerA, "Grizzly Bears", 3, 3);
        assertTapped("Grizzly Bears", false);
        assertAttachedTo(playerA, "Dance of the Dead", "Grizzly Bears", true);
    }

    @Test
    public void test_TurnRollback_SpellweaverVolute() {
        // Enchant instant card in a graveyard
        addCard(Zone.HAND, playerA, "Spellweaver Volute"); // {3}{U}{U}
        addCard(Zone.BATTLEFIELD, playerA, "Island", 5);
        //
        addCard(Zone.GRAVEYARD, playerB, "Lightning Bolt"); // instant card

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Spellweaver Volute", "Lightning Bolt");
        rollbackTurns(1, PhaseStep.END_TURN, playerA, 0);

        rollbackAfterActionsStart();
        runCode("instant card in graveyard must have no stale attachments after rollback",
                1, PhaseStep.PRECOMBAT_MAIN, playerA, (info, player, game) -> {
                    Card bolt = game.getPlayer(playerB.getId()).getGraveyard().getCards(game).stream()
                            .filter(c -> c.getName().equals("Lightning Bolt"))
                            .findFirst()
                            .orElse(null);
                    Assert.assertNotNull(bolt);
                    Assert.assertTrue("Lightning Bolt must have no attachments after rollback", bolt.getAttachments(game).isEmpty());
                });
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Spellweaver Volute", "Lightning Bolt");
        rollbackAfterActionsEnd();

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertPermanentCount(playerA, "Spellweaver Volute", 1);
        assertGraveyardCount(playerB, "Lightning Bolt", 1);
        Permanent volute = getPermanent("Spellweaver Volute", playerA);
        Card bolt = playerB.getGraveyard().get(volute.getAttachedTo(), currentGame);
        Assert.assertNotNull("Spellweaver Volute must be attached to Lightning Bolt", bolt);
        Assert.assertEquals("Lightning Bolt", bolt.getName());
        Assert.assertEquals("Lightning Bolt must list exactly Spellweaver Volute as attachment", 1, bolt.getAttachments(currentGame).size());
        Assert.assertTrue(bolt.getAttachments(currentGame).contains(volute.getId()));
    }

    @Test
    public void test_TurnRollback_SpellweaverVolute_RestoresExistingAttachmentAfterDetached() {
        // Enchant instant card in a graveyard
        addCard(Zone.HAND, playerA, "Spellweaver Volute"); // {3}{U}{U}
        addCard(Zone.BATTLEFIELD, playerA, "Island", 5);
        //
        addCard(Zone.GRAVEYARD, playerB, "Lightning Bolt"); // instant card
        // Return target permanent to its owner's hand.
        addCard(Zone.HAND, playerB, "Boomerang"); // {U}{U}
        addCard(Zone.BATTLEFIELD, playerB, "Island", 2);

        // Turn 1: attach Spellweaver Volute to Lightning Bolt
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Spellweaver Volute", "Lightning Bolt");

        // Turn 2: bounce Spellweaver Volute (detaching it from Lightning Bolt), then roll back to start of turn 2
        castSpell(2, PhaseStep.PRECOMBAT_MAIN, playerB, "Boomerang", "Spellweaver Volute");
        rollbackTurns(2, PhaseStep.END_TURN, playerB, 0);

        rollbackAfterActionsStart();
        rollbackAfterActionsEnd();

        setStrictChooseMode(true);
        setStopAt(2, PhaseStep.END_TURN);
        execute();

        assertPermanentCount(playerA, "Spellweaver Volute", 1);
        assertGraveyardCount(playerB, "Lightning Bolt", 1);
        Permanent volute = getPermanent("Spellweaver Volute", playerA);
        Card bolt = playerB.getGraveyard().get(volute.getAttachedTo(), currentGame);
        Assert.assertNotNull("Spellweaver Volute must remain attached to Lightning Bolt after rollback", bolt);
        Assert.assertEquals("Lightning Bolt", bolt.getName());
        Assert.assertEquals("Lightning Bolt's attachment list must be restored after rollback", 1, bolt.getAttachments(currentGame).size());
        Assert.assertTrue(bolt.getAttachments(currentGame).contains(volute.getId()));
    }

    @Test
    public void test_TurnRollback_AnimateDead_OtherPlayerCastsAfterRollback() {
        // Enchant creature card in a graveyard
        addCard(Zone.HAND, playerA, "Animate Dead"); // {1}{B}
        addCard(Zone.BATTLEFIELD, playerA, "Swamp", 2);
        //
        addCard(Zone.HAND, playerB, "Animate Dead"); // {1}{B}
        addCard(Zone.BATTLEFIELD, playerB, "Swamp", 2);
        //
        addCard(Zone.GRAVEYARD, playerA, "Grizzly Bears"); // 2/2

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Animate Dead", "Grizzly Bears");
        rollbackTurns(1, PhaseStep.END_TURN, playerA, 0);

        rollbackAfterActionsStart();
        runCode("card in graveyard must have no stale attachments from playerA before playerB casts",
                2, PhaseStep.PRECOMBAT_MAIN, playerB, (info, player, game) -> {
                    Card bears = game.getPlayer(playerA.getId()).getGraveyard().getCards(game).stream()
                            .filter(c -> c.getName().equals("Grizzly Bears"))
                            .findFirst()
                            .orElse(null);
                    Assert.assertNotNull(bears);
                    Assert.assertTrue("Grizzly Bears must have no stale attachments", bears.getAttachments(game).isEmpty());
                });
        castSpell(2, PhaseStep.PRECOMBAT_MAIN, playerB, "Animate Dead", "Grizzly Bears");
        rollbackAfterActionsEnd();

        setStrictChooseMode(true);
        setStopAt(2, PhaseStep.END_TURN);
        execute();

        assertPermanentCount(playerB, "Animate Dead", 1);
        assertPermanentCount(playerB, "Grizzly Bears", 1);
        assertPowerToughness(playerB, "Grizzly Bears", 1, 2);
        assertAttachedTo(playerB, "Animate Dead", "Grizzly Bears", true);
    }

    @Test
    public void test_ZoneChange_RecastSameAnimateDeadWithoutRollback() {
        // Enchant creature card in a graveyard
        addCard(Zone.HAND, playerA, "Animate Dead"); // {1}{B}
        addCard(Zone.BATTLEFIELD, playerA, "Swamp", 2);
        // Return target card from your graveyard to your hand.
        addCard(Zone.HAND, playerA, "Regrowth"); // {1}{G}
        addCard(Zone.BATTLEFIELD, playerA, "Forest", 2);
        //
        addCard(Zone.GRAVEYARD, playerA, "Grizzly Bears"); // 2/2
        // Destroy target artifact or enchantment.
        addCard(Zone.HAND, playerB, "Disenchant"); // {1}{W}
        addCard(Zone.BATTLEFIELD, playerB, "Plains", 2);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Animate Dead", "Grizzly Bears");

        castSpell(2, PhaseStep.PRECOMBAT_MAIN, playerB, "Disenchant", "Animate Dead");

        castSpell(3, PhaseStep.PRECOMBAT_MAIN, playerA, "Regrowth", "Animate Dead", true);
        castSpell(3, PhaseStep.PRECOMBAT_MAIN, playerA, "Animate Dead", "Grizzly Bears");

        setStrictChooseMode(true);
        setStopAt(3, PhaseStep.END_TURN);
        execute();

        assertPermanentCount(playerA, "Animate Dead", 1);
        assertPermanentCount(playerA, "Grizzly Bears", 1);
        assertPowerToughness(playerA, "Grizzly Bears", 1, 2);
        assertAttachedTo(playerA, "Animate Dead", "Grizzly Bears", true);
    }
}
