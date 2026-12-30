package org.mage.test.cards.triggers;

import mage.ObjectColor;
import mage.abilities.keyword.FlyingAbility;
import mage.abilities.keyword.HasteAbility;
import mage.constants.CardType;
import mage.constants.PhaseStep;
import mage.constants.SubType;
import mage.constants.Zone;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestPlayerBase;

/**
 * @author luziferius
 */
public class DivineVisitationTest extends CardTestPlayerBase {

    /**
     * Test case for issue #6349. Divine Visitation should not replace Treasure tokens created by Smothering Tithe
     */
    @Test
    public void testDivineVisitationDoesNotReplaceNoncreatureTokens() {

        // If one or more creature tokens would be created under your control,
        // that many 4/4 white Angel creature tokens with flying and vigilance are created instead.
        addCard(Zone.BATTLEFIELD, playerA, "Divine Visitation");
        // Whenever an opponent draws a card, that player may pay {2}.
        // If the player doesn’t, you create a Treasure token.
        // (It’s an artifact with “{T}, Sacrifice this artifact: Add one mana of any color.”)
        addCard(Zone.BATTLEFIELD, playerA, "Smothering Tithe");
        addCard(Zone.BATTLEFIELD, playerA, "Island", 1);
        // Target player draws three cards.
        addCard(Zone.HAND, playerA, "Ancestral Recall"); // {U}
        // Let the opponent draw
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Ancestral Recall", playerB);
        setChoice(playerA, "Whenever an opponent draws a card", 2); // choose order of triggers
        setChoice(playerB, false, 3); // Decline to pay 2
        setStopAt(1, PhaseStep.BEGIN_COMBAT);

        setStrictChooseMode(true);
        execute();

        assertHandCount(playerB, 3);
        assertPermanentCount(playerA, "Treasure Token", 3);
        assertType("Treasure Token", CardType.ARTIFACT, SubType.TREASURE);
        assertNotType("Treasure Token", CardType.CREATURE);
        assertNotSubtype("Treasure Token", SubType.ANGEL);
        assertPermanentCount(playerA, "Angel Token", 0);
        assertPermanentCount(playerA, 6);
        assertGraveyardCount(playerA, 1);
    }

    @Test
    public void testDivineVisitationReplacesCreatureTokens() {

        // If one or more creature tokens would be created under your control,
        // that many 4/4 white Angel creature tokens with flying and vigilance are created instead.
        addCard(Zone.BATTLEFIELD, playerA, "Divine Visitation");
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 2);

        // Create two 1/1 red Goblin creature tokens.
        addCard(Zone.HAND, playerA, "Dragon Fodder");
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Dragon Fodder");
        setStopAt(1, PhaseStep.BEGIN_COMBAT);

        setStrictChooseMode(true);
        execute();

        assertGraveyardCount(playerA, 1);
        assertPermanentCount(playerA, 5);
        assertPermanentCount(playerA, "Goblin Token", 0);
        assertPermanentCount(playerA, "Angel Token", 2);
        assertType("Angel Token", CardType.CREATURE, SubType.ANGEL);
        assertColor(playerA, "Angel Token", ObjectColor.WHITE, true);
        assertColor(playerA, "Angel Token", ObjectColor.RED, false);
        assertPowerToughness(playerA, "Angel Token", 4, 4);
        assertNotSubtype("Angel Token", SubType.GOBLIN);

    }

    @Test
    public void testSacrificeEOT() {
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 3);
        addCard(Zone.BATTLEFIELD, playerA, "Divine Visitation");
        addCard(Zone.HAND, playerA, "Thatcher Revolt");

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Thatcher Revolt");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertPermanentCount(playerA, "Human Token", 0);
        assertPermanentCount(playerA, "Angel Token", 0);
    }

    /**
     * "That token gains haste" is not a part of the token, so it must be applied to the replaced token too.
     * See issue #17036
     */
    @Test
    public void testReplacedTokenGainsHaste() {
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 2);
        addCard(Zone.BATTLEFIELD, playerA, "Forest", 1);
        addCard(Zone.BATTLEFIELD, playerA, "Divine Visitation");
        // Whenever a nontoken creature you control enters, you may pay {R}. If you do, create a token that's a copy
        // of that creature. That token gains haste. Exile it at the beginning of the next end step.
        addCard(Zone.BATTLEFIELD, playerA, "Flameshadow Conjuring");
        addCard(Zone.HAND, playerA, "Grizzly Bears"); // {1}{G}

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Grizzly Bears");
        setChoice(playerA, true); // pay {R}
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);
        checkPermanentCount("copy replaced", 1, PhaseStep.PRECOMBAT_MAIN, playerA, "Grizzly Bears", 1);
        checkPermanentCount("copy replaced", 1, PhaseStep.PRECOMBAT_MAIN, playerA, "Angel Token", 1);
        checkAbility("angel gains haste", 1, PhaseStep.PRECOMBAT_MAIN, playerA, "Angel Token", HasteAbility.class, true);
        checkAbility("angel keeps flying", 1, PhaseStep.PRECOMBAT_MAIN, playerA, "Angel Token", FlyingAbility.class, true);

        attack(1, playerA, "Angel Token", playerB);

        setStrictChooseMode(true);
        setStopAt(2, PhaseStep.UPKEEP);
        execute();

        assertLife(playerB, 20 - 4);
        assertPermanentCount(playerA, "Angel Token", 0); // exiled at the end step
    }

    @Test
    public void testAllReplacedTokensGainHaste() {
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 1);
        addCard(Zone.BATTLEFIELD, playerA, "Divine Visitation");
        addCard(Zone.BATTLEFIELD, playerA, "Grizzly Bears");
        // At the beginning of combat on your turn, create X tokens that are copies of another target creature you
        // control, where X is one plus the number of instant and sorcery spells you've cast this turn. They gain haste.
        // Exile them at the beginning of the next end step.
        addCard(Zone.BATTLEFIELD, playerA, "Rionya, Fire Dancer");
        addCard(Zone.HAND, playerA, "Lightning Bolt");

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Lightning Bolt", playerB);
        addTarget(playerA, "Grizzly Bears");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.DECLARE_ATTACKERS);
        execute();

        assertPermanentCount(playerA, "Angel Token", 2);
        assertAbility(playerA, "Angel Token", HasteAbility.getInstance(), true, 2);
    }

    /**
     * "Except it has haste" is a part of the token, so it must be lost with other token's characteristics
     */
    @Test
    public void testReplacedTokenLosesHasteFromCopyException() {
        addCard(Zone.BATTLEFIELD, playerA, "Divine Visitation");
        addCard(Zone.BATTLEFIELD, playerA, "Grizzly Bears");
        // {T}: Create a token that's a copy of target nonlegendary creature you control, except it has haste.
        // Sacrifice it at the beginning of the next end step.
        addCard(Zone.BATTLEFIELD, playerA, "Kiki-Jiki, Mirror Breaker");

        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Create", "Grizzly Bears");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertPermanentCount(playerA, "Angel Token", 1);
        assertAbility(playerA, "Angel Token", HasteAbility.getInstance(), false);
    }
}
