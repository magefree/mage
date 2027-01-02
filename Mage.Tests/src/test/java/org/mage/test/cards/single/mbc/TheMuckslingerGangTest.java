package org.mage.test.cards.single.mbc;

import mage.cards.Card;
import mage.constants.PhaseStep;
import mage.constants.Zone;
import mage.game.Game;
import mage.game.stack.Spell;
import org.junit.Assert;
import org.junit.Test;
import org.mage.test.player.TestPlayer;
import org.mage.test.serverside.base.CardTestPlayerBase;

/**
 * The Muckslinger Gang {1}{B}{R}{G}
 * <p>
 * Each other creature you control gets +3/+3 as long as it's not attacking or blocking.
 * Creature spells you control and creature cards you own in any zone other than the battlefield or the stack get +3/+3.
 */
public class TheMuckslingerGangTest extends CardTestPlayerBase {

    private static final String GANG = "The Muckslinger Gang";

    private static Card findCard(TestPlayer owner, Zone zone, String cardName, Game game) {
        return game.getCards().stream()
                .filter(card -> card.isOwnedBy(owner.getId()))
                .filter(card -> card.getName().equals(cardName))
                .filter(card -> game.getState().getZone(card.getId()) == zone)
                .findFirst()
                .orElseThrow(() -> new AssertionError("missing " + cardName + " in " + zone));
    }

    @Test
    public void test_Battlefield_NotAttackingOrBlocking() {
        addCard(Zone.BATTLEFIELD, playerA, GANG);
        addCard(Zone.BATTLEFIELD, playerA, "Grizzly Bears"); // 2/2
        addCard(Zone.BATTLEFIELD, playerA, "Hill Giant"); // 3/3
        addCard(Zone.BATTLEFIELD, playerB, "Silvercoat Lion"); // 2/2

        checkPT("pt", 1, PhaseStep.PRECOMBAT_MAIN, playerA, GANG, 3, 3);
        checkPT("pt", 1, PhaseStep.PRECOMBAT_MAIN, playerA, "Grizzly Bears", 5, 5);
        checkPT("pt", 1, PhaseStep.PRECOMBAT_MAIN, playerB, "Silvercoat Lion", 2, 2);
        attack(1, playerA, "Grizzly Bears", playerB);
        checkPT("pt", 1, PhaseStep.DECLARE_BLOCKERS, playerA, "Grizzly Bears", 2, 2);
        checkPT("pt", 1, PhaseStep.DECLARE_BLOCKERS, playerA, "Hill Giant", 6, 6);
        checkPT("pt", 1, PhaseStep.POSTCOMBAT_MAIN, playerA, "Grizzly Bears", 5, 5);
        attack(2, playerB, "Silvercoat Lion", playerA);
        block(2, playerA, "Hill Giant", "Silvercoat Lion");
        checkPT("pt", 2, PhaseStep.DECLARE_BLOCKERS, playerA, "Hill Giant", 3, 3);

        setStrictChooseMode(true);
        setStopAt(2, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        assertLife(playerB, 18);
        assertGraveyardCount(playerB, "Silvercoat Lion", 1);
    }

    @Test
    public void test_CardsInAllZones() {
        skipInitShuffling();
        addCard(Zone.BATTLEFIELD, playerA, GANG);
        addCard(Zone.HAND, playerA, "Grizzly Bears", 2); // {1}{G} 2/2
        addCard(Zone.HAND, playerA, "Lightning Bolt"); // {R} {this} deals 3 damage to any target
        addCard(Zone.GRAVEYARD, playerA, "Grizzly Bears"); // 2/2
        addCard(Zone.LIBRARY, playerA, "Hill Giant", 5); // 3/3
        addCard(Zone.EXILED, playerA, "Hill Giant"); // 3/3
        addCard(Zone.HAND, playerB, "Grizzly Bears"); // {1}{G} 2/2
        addCard(Zone.BATTLEFIELD, playerA, "Forest", 2);

        runCode("check", 1, PhaseStep.UPKEEP, playerA, (info, player, game) -> {
            Card card = findCard(playerA, Zone.HAND, "Grizzly Bears", game);
            Assert.assertEquals(info + ": power", 5, card.getPower().getValue());
            Assert.assertEquals(info + ": toughness", 5, card.getToughness().getValue());
        });

        runCode("check", 1, PhaseStep.UPKEEP, playerA, (info, player, game) -> {
            Card card = findCard(playerA, Zone.GRAVEYARD, "Grizzly Bears", game);
            Assert.assertEquals(info + ": power", 5, card.getPower().getValue());
            Assert.assertEquals(info + ": toughness", 5, card.getToughness().getValue());
        });

        runCode("check", 1, PhaseStep.UPKEEP, playerA, (info, player, game) -> {
            Card card = findCard(playerA, Zone.LIBRARY, "Hill Giant", game);
            Assert.assertEquals(info + ": power", 6, card.getPower().getValue());
            Assert.assertEquals(info + ": toughness", 6, card.getToughness().getValue());
        });

        runCode("check", 1, PhaseStep.UPKEEP, playerA, (info, player, game) -> {
            Card card = findCard(playerA, Zone.EXILED, "Hill Giant", game);
            Assert.assertEquals(info + ": power", 6, card.getPower().getValue());
            Assert.assertEquals(info + ": toughness", 6, card.getToughness().getValue());
        });

        runCode("check", 1, PhaseStep.UPKEEP, playerA, (info, player, game) -> {
            Card card = findCard(playerB, Zone.HAND, "Grizzly Bears", game);
            Assert.assertEquals(info + ": power", 2, card.getPower().getValue());
            Assert.assertEquals(info + ": toughness", 2, card.getToughness().getValue());
        });

        runCode("check", 1, PhaseStep.UPKEEP, playerA, (info, player, game) -> {
            Card card = findCard(playerA, Zone.HAND, "Lightning Bolt", game);
            Assert.assertEquals(info + ": power", 0, card.getPower().getValue());
            Assert.assertEquals(info + ": toughness", 0, card.getToughness().getValue());
        });

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Grizzly Bears");
        runCode("check", 1, PhaseStep.PRECOMBAT_MAIN, playerA, (info, player, game) -> {
            Spell spell = (Spell) game.getStack().getFirst();
            Assert.assertEquals(info, 5, spell.getPower().getValue());
            Assert.assertEquals(info, 5, spell.getToughness().getValue());
        });

        checkPT("pt", 1, PhaseStep.BEGIN_COMBAT, playerA, "Grizzly Bears", 5, 5);

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        assertBasePowerToughness(playerA, "Grizzly Bears", 2, 2);
    }

    @Test
    public void test_LeavesBattlefield() {
        addCard(Zone.BATTLEFIELD, playerA, GANG);
        addCard(Zone.HAND, playerA, "Grizzly Bears"); // {1}{G} 2/2
        addCard(Zone.HAND, playerB, "Murder"); // {1}{B}{B} Destroy target creature
        addCard(Zone.BATTLEFIELD, playerB, "Swamp", 3);

        runCode("check", 1, PhaseStep.UPKEEP, playerA, (info, player, game) -> {
            Card card = findCard(playerA, Zone.HAND, "Grizzly Bears", game);
            Assert.assertEquals(info + ": power", 5, card.getPower().getValue());
            Assert.assertEquals(info + ": toughness", 5, card.getToughness().getValue());
        });

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerB, "Murder", GANG);
        runCode("check", 1, PhaseStep.BEGIN_COMBAT, playerA, (info, player, game) -> {
            Card card = findCard(playerA, Zone.HAND, "Grizzly Bears", game);
            Assert.assertEquals(info + ": power", 2, card.getPower().getValue());
            Assert.assertEquals(info + ": toughness", 2, card.getToughness().getValue());
        });

        runCode("check", 1, PhaseStep.BEGIN_COMBAT, playerA, (info, player, game) -> {
            Card card = findCard(playerA, Zone.GRAVEYARD, GANG, game);
            Assert.assertEquals(info + ": power", 3, card.getPower().getValue());
            Assert.assertEquals(info + ": toughness", 3, card.getToughness().getValue());
        });

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.POSTCOMBAT_MAIN);
        execute();
    }

    @Test
    public void test_LosesAbilities() {
        addCard(Zone.BATTLEFIELD, playerA, GANG);
        addCard(Zone.BATTLEFIELD, playerA, "Grizzly Bears"); // 2/2
        addCard(Zone.HAND, playerA, "Hill Giant"); // {3}{R} 3/3
        addCard(Zone.HAND, playerB, "Turn to Frog"); // {1}{U}
        addCard(Zone.BATTLEFIELD, playerB, "Island", 2);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerB, "Turn to Frog", GANG);
        checkPT("pt", 1, PhaseStep.BEGIN_COMBAT, playerA, "Grizzly Bears", 2, 2);
        runCode("check", 1, PhaseStep.BEGIN_COMBAT, playerA, (info, player, game) -> {
            Card card = findCard(playerA, Zone.HAND, "Hill Giant", game);
            Assert.assertEquals(info + ": power", 3, card.getPower().getValue());
            Assert.assertEquals(info + ": toughness", 3, card.getToughness().getValue());
        });

        runCode("check", 2, PhaseStep.PRECOMBAT_MAIN, playerA, (info, player, game) -> {
            Card card = findCard(playerA, Zone.HAND, "Hill Giant", game);
            Assert.assertEquals(info + ": power", 6, card.getPower().getValue());
            Assert.assertEquals(info + ": toughness", 6, card.getToughness().getValue());
        });

        setStrictChooseMode(true);
        setStopAt(2, PhaseStep.BEGIN_COMBAT);
        execute();
    }

    @Test
    public void test_TwoGangs() {
        addCard(Zone.BATTLEFIELD, playerA, GANG);
        addCard(Zone.BATTLEFIELD, playerA, "Mirror Gallery"); // The "legend rule" doesn't apply
        addCard(Zone.BATTLEFIELD, playerA, GANG);
        addCard(Zone.HAND, playerA, "Grizzly Bears"); // {1}{G} 2/2

        runCode("check", 1, PhaseStep.PRECOMBAT_MAIN, playerA, (info, player, game) -> {
            Card card = findCard(playerA, Zone.HAND, "Grizzly Bears", game);
            Assert.assertEquals(info + ": power", 8, card.getPower().getValue());
            Assert.assertEquals(info + ": toughness", 8, card.getToughness().getValue());
        });

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertPowerToughness(playerA, GANG, 6, 6);
    }

    @Test
    public void test_Rollback() {
        addCard(Zone.HAND, playerA, GANG);
        addCard(Zone.HAND, playerA, "Grizzly Bears"); // {1}{G} 2/2
        addCard(Zone.BATTLEFIELD, playerA, "Badlands", 2);
        addCard(Zone.BATTLEFIELD, playerA, "Taiga", 2);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, GANG);
        runCode("check", 1, PhaseStep.BEGIN_COMBAT, playerA, (info, player, game) -> {
            Card card = findCard(playerA, Zone.HAND, "Grizzly Bears", game);
            Assert.assertEquals(info + ": power", 5, card.getPower().getValue());
            Assert.assertEquals(info + ": toughness", 5, card.getToughness().getValue());
        });

        rollbackTurns(1, PhaseStep.POSTCOMBAT_MAIN, playerA, 0);
        rollbackAfterActionsStart();
        runCode("check", 1, PhaseStep.PRECOMBAT_MAIN, playerA, (info, player, game) -> {
            Card card = findCard(playerA, Zone.HAND, "Grizzly Bears", game);
            Assert.assertEquals(info + ": power", 2, card.getPower().getValue());
            Assert.assertEquals(info + ": toughness", 2, card.getToughness().getValue());
        });

        rollbackAfterActionsEnd();

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertPermanentCount(playerA, GANG, 0);
        assertHandCount(playerA, GANG, 1);
    }

    @Test
    public void test_CopyAndReanimate() {
        addCard(Zone.BATTLEFIELD, playerA, GANG);
        addCard(Zone.BATTLEFIELD, playerA, "Underground Sea", 9);
        addCard(Zone.GRAVEYARD, playerA, "Hill Giant"); // 3/3
        addCard(Zone.GRAVEYARD, playerA, "Grizzly Bears"); // 2/2
        addCard(Zone.HAND, playerA, "Body Double"); // {4}{U} 0/0
        addCard(Zone.HAND, playerA, "Zombify"); // {3}{B} Return target creature card from your graveyard to the battlefield

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Body Double");
        setChoice(playerA, true);
        setChoice(playerA, "Hill Giant");
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Zombify", "Grizzly Bears");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertPowerToughness(playerA, "Hill Giant", 6, 6);
        assertBasePowerToughness(playerA, "Hill Giant", 3, 3);
        assertPowerToughness(playerA, "Grizzly Bears", 5, 5);
        assertBasePowerToughness(playerA, "Grizzly Bears", 2, 2);
    }

    @Test
    public void test_OtherEffectsSeeBonus() {
        addCard(Zone.BATTLEFIELD, playerA, GANG);
        addCard(Zone.BATTLEFIELD, playerA, "Reveillark"); // 4/3 flying
        addCard(Zone.BATTLEFIELD, playerA, "Swamp", 1);
        addCard(Zone.GRAVEYARD, playerA, "Grizzly Bears"); // 2/2
        addCard(Zone.HAND, playerA, "Village Rites"); // {B} As an additional cost to cast this spell, sacrifice a creature. Draw two cards

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Village Rites");
        setChoice(playerA, "Reveillark");
        addTarget(playerA, TestPlayer.TARGET_SKIP);

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertGraveyardCount(playerA, "Reveillark", 1);
        assertGraveyardCount(playerA, "Grizzly Bears", 1);
    }

    @Test
    public void test_CharacteristicDefiningAbilities() {
        skipInitShuffling();
        addCard(Zone.BATTLEFIELD, playerA, GANG);
        addCard(Zone.HAND, playerA, "Tarmogoyf", 2); // {1}{G} */1+*
        addCard(Zone.GRAVEYARD, playerA, "Tarmogoyf"); // */1+*
        addCard(Zone.LIBRARY, playerA, "Tarmogoyf", 3); // */1+*
        addCard(Zone.GRAVEYARD, playerB, "Lightning Bolt"); // {this} deals 3 damage to any target
        addCard(Zone.BATTLEFIELD, playerA, "Forest", 2);
        addCard(Zone.HAND, playerB, "Murder"); // {1}{B}{B} Destroy target creature
        addCard(Zone.BATTLEFIELD, playerB, "Swamp", 3);

        runCode("check", 1, PhaseStep.UPKEEP, playerA, (info, player, game) -> {
            Card card = findCard(playerA, Zone.HAND, "Tarmogoyf", game);
            Assert.assertEquals(info + ": power", 5, card.getPower().getValue());
            Assert.assertEquals(info + ": toughness", 6, card.getToughness().getValue());
        });

        runCode("check", 1, PhaseStep.UPKEEP, playerA, (info, player, game) -> {
            Card card = findCard(playerA, Zone.GRAVEYARD, "Tarmogoyf", game);
            Assert.assertEquals(info + ": power", 5, card.getPower().getValue());
            Assert.assertEquals(info + ": toughness", 6, card.getToughness().getValue());
        });

        runCode("check", 1, PhaseStep.UPKEEP, playerA, (info, player, game) -> {
            Card card = findCard(playerA, Zone.LIBRARY, "Tarmogoyf", game);
            Assert.assertEquals(info + ": power", 5, card.getPower().getValue());
            Assert.assertEquals(info + ": toughness", 6, card.getToughness().getValue());
        });

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Tarmogoyf");
        runCode("check", 1, PhaseStep.PRECOMBAT_MAIN, playerA, (info, player, game) -> {
            Spell spell = (Spell) game.getStack().getFirst();
            Assert.assertEquals(info, 5, spell.getPower().getValue());
            Assert.assertEquals(info, 6, spell.getToughness().getValue());
        });
        checkPT("pt", 1, PhaseStep.BEGIN_COMBAT, playerA, "Tarmogoyf", 5, 6);
        castSpell(1, PhaseStep.END_COMBAT, playerB, "Murder", GANG);
        runCode("check", 1, PhaseStep.POSTCOMBAT_MAIN, playerA, (info, player, game) -> {
            Card card = findCard(playerA, Zone.HAND, "Tarmogoyf", game);
            Assert.assertEquals(info + ": power", 2, card.getPower().getValue());
            Assert.assertEquals(info + ": toughness", 3, card.getToughness().getValue());
        });

        checkPT("pt", 1, PhaseStep.POSTCOMBAT_MAIN, playerA, "Tarmogoyf", 2, 3);

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();
    }
}
