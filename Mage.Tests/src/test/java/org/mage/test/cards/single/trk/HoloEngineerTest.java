package org.mage.test.cards.single.trk;

import mage.ObjectColor;
import mage.constants.CardType;
import mage.constants.PhaseStep;
import mage.constants.SubType;
import mage.constants.Zone;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestPlayerBase;

/**
 * @author BrandonPurvis
 */
public class HoloEngineerTest extends CardTestPlayerBase {

    @Test
    public void test_Enters_CreatesOneIllusion() {
        // When this creature enters, create a 3/3 colorless Illusion artifact creature token.
        addCard(Zone.HAND, playerA, "Holo-Engineer"); // {2}{G}{G}
        addCard(Zone.BATTLEFIELD, playerA, "Forest", 4);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Holo-Engineer");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertPermanentCount(playerA, "Holo-Engineer", 1);
        assertPermanentCount(playerA, "Illusion Token", 1);
    }

    @Test
    public void test_CreatureTokens_Replaced() {
        // If one or more tokens would be created under your control, that many 3/3 colorless Illusion
        // artifact creature tokens are created instead.
        addCard(Zone.BATTLEFIELD, playerA, "Holo-Engineer");
        // Create two 1/1 white Soldier creature tokens.
        addCard(Zone.HAND, playerA, "Raise the Alarm"); // {1}{W}
        addCard(Zone.BATTLEFIELD, playerA, "Plains", 2);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Raise the Alarm");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertPermanentCount(playerA, "Soldier Token", 0);
        assertPermanentCount(playerA, "Illusion Token", 2);
        assertType("Illusion Token", CardType.ARTIFACT, true);
        assertType("Illusion Token", CardType.CREATURE, SubType.ILLUSION);
        assertNotSubtype("Illusion Token", SubType.SOLDIER);
        assertColor(playerA, "Illusion Token", ObjectColor.WHITE, false);
        assertPowerToughness(playerA, "Illusion Token", 3, 3);
    }

    @Test
    public void test_NoncreatureTokens_Replaced() {
        // If one or more tokens would be created under your control, that many 3/3 colorless Illusion
        // artifact creature tokens are created instead.
        addCard(Zone.BATTLEFIELD, playerA, "Holo-Engineer");
        // When this artifact enters, create three Food tokens.
        addCard(Zone.HAND, playerA, "Bag End Banquet"); // {6}
        addCard(Zone.BATTLEFIELD, playerA, "Forest", 6);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Bag End Banquet");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertPermanentCount(playerA, "Food Token", 0);
        assertPermanentCount(playerA, "Illusion Token", 3);
        assertNotSubtype("Illusion Token", SubType.FOOD);
    }

    @Test
    public void test_OpponentTokens_NotReplaced() {
        // If one or more tokens would be created under your control, that many 3/3 colorless Illusion
        // artifact creature tokens are created instead.
        addCard(Zone.BATTLEFIELD, playerA, "Holo-Engineer");
        // Create two 1/1 white Soldier creature tokens.
        addCard(Zone.HAND, playerB, "Raise the Alarm"); // {1}{W}
        addCard(Zone.BATTLEFIELD, playerB, "Plains", 2);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerB, "Raise the Alarm");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertPermanentCount(playerB, "Soldier Token", 2);
        assertPermanentCount(playerA, "Illusion Token", 0);
        assertPermanentCount(playerB, "Illusion Token", 0);
    }

    @Test
    public void test_AcademyManufactor_HoloEngineerFirst() {
        // If one or more tokens would be created under your control, that many 3/3 colorless Illusion
        // artifact creature tokens are created instead.
        addCard(Zone.BATTLEFIELD, playerA, "Holo-Engineer");
        // If you would create a Clue, Food, or Treasure token, instead create one of each.
        addCard(Zone.BATTLEFIELD, playerA, "Academy Manufactor");
        // When this artifact enters, create three Food tokens.
        addCard(Zone.HAND, playerA, "Bag End Banquet"); // {6}
        addCard(Zone.BATTLEFIELD, playerA, "Forest", 6);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Bag End Banquet");
        // 3 Food -> 3 Illusion, so Academy Manufactor is no longer applicable
        setChoice(playerA, "Holo-Engineer");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertPermanentCount(playerA, "Clue Token", 0);
        assertPermanentCount(playerA, "Food Token", 0);
        assertPermanentCount(playerA, "Treasure Token", 0);
        assertPermanentCount(playerA, "Illusion Token", 3);
    }

    @Test
    public void test_AcademyManufactor_AcademyManufactorFirst() {
        // If one or more tokens would be created under your control, that many 3/3 colorless Illusion
        // artifact creature tokens are created instead.
        addCard(Zone.BATTLEFIELD, playerA, "Holo-Engineer");
        // If you would create a Clue, Food, or Treasure token, instead create one of each.
        addCard(Zone.BATTLEFIELD, playerA, "Academy Manufactor");
        // When this artifact enters, create three Food tokens.
        addCard(Zone.HAND, playerA, "Bag End Banquet"); // {6}
        addCard(Zone.BATTLEFIELD, playerA, "Forest", 6);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Bag End Banquet");
        // 3 Food -> 3 Clue + 3 Food + 3 Treasure -> 9 Illusion
        setChoice(playerA, "Academy Manufactor");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertPermanentCount(playerA, "Clue Token", 0);
        assertPermanentCount(playerA, "Food Token", 0);
        assertPermanentCount(playerA, "Treasure Token", 0);
        assertPermanentCount(playerA, "Illusion Token", 3 * 3);
    }

    @Test
    public void test_Chatterfang_HoloEngineerFirst() {
        // If one or more tokens would be created under your control, that many 3/3 colorless Illusion
        // artifact creature tokens are created instead.
        addCard(Zone.BATTLEFIELD, playerA, "Holo-Engineer");
        // If one or more tokens would be created under your control, those tokens plus that many
        // 1/1 green Squirrel creature tokens are created instead.
        addCard(Zone.BATTLEFIELD, playerA, "Chatterfang, Squirrel General");
        // When this artifact enters, create three Food tokens.
        addCard(Zone.HAND, playerA, "Bag End Banquet"); // {6}
        addCard(Zone.BATTLEFIELD, playerA, "Forest", 6);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Bag End Banquet");
        // 3 Food -> 3 Illusion -> 3 Illusion + 3 Squirrel
        // Holo-Engineer can't be applied to the same event again (rule 614.5)
        setChoice(playerA, "Holo-Engineer");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertPermanentCount(playerA, "Food Token", 0);
        assertPermanentCount(playerA, "Illusion Token", 3);
        assertPermanentCount(playerA, "Squirrel Token", 3);
    }

    @Test
    public void test_Chatterfang_ChatterfangFirst() {
        // If one or more tokens would be created under your control, that many 3/3 colorless Illusion
        // artifact creature tokens are created instead.
        addCard(Zone.BATTLEFIELD, playerA, "Holo-Engineer");
        // If one or more tokens would be created under your control, those tokens plus that many
        // 1/1 green Squirrel creature tokens are created instead.
        addCard(Zone.BATTLEFIELD, playerA, "Chatterfang, Squirrel General");
        // When this artifact enters, create three Food tokens.
        addCard(Zone.HAND, playerA, "Bag End Banquet"); // {6}
        addCard(Zone.BATTLEFIELD, playerA, "Forest", 6);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Bag End Banquet");
        // 3 Food -> 3 Food + 3 Squirrel -> 6 Illusion
        setChoice(playerA, "Chatterfang, Squirrel General");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertPermanentCount(playerA, "Food Token", 0);
        assertPermanentCount(playerA, "Illusion Token", 3 + 3);
        assertPermanentCount(playerA, "Squirrel Token", 0);
    }

    @Test
    public void test_Chatterfang_TwoHoloEngineers_EachAppliesOnce() {
        // If one or more tokens would be created under your control, that many 3/3 colorless Illusion
        // artifact creature tokens are created instead.
        addCard(Zone.BATTLEFIELD, playerA, "Holo-Engineer", 2);
        // If one or more tokens would be created under your control, those tokens plus that many
        // 1/1 green Squirrel creature tokens are created instead.
        addCard(Zone.BATTLEFIELD, playerA, "Chatterfang, Squirrel General");
        // When this artifact enters, create three Food tokens.
        addCard(Zone.HAND, playerA, "Bag End Banquet"); // {6}
        addCard(Zone.BATTLEFIELD, playerA, "Forest", 6);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Bag End Banquet");
        // 3 Food -> 3 Illusion -> 3 Illusion + 3 Squirrel -> 6 Illusion by the other Holo-Engineer
        setChoice(playerA, "Holo-Engineer");
        setChoice(playerA, "Chatterfang, Squirrel General");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertPermanentCount(playerA, "Food Token", 0);
        assertPermanentCount(playerA, "Illusion Token", 3 + 3);
        assertPermanentCount(playerA, "Squirrel Token", 0);
    }

    @Test
    public void test_TappedAndAttacking_StillApplies() {
        // If one or more tokens would be created under your control, that many 3/3 colorless Illusion
        // artifact creature tokens are created instead.
        addCard(Zone.BATTLEFIELD, playerA, "Holo-Engineer");
        // Whenever Hanweir Garrison attacks, create two 1/1 red Human creature tokens tapped and attacking.
        addCard(Zone.BATTLEFIELD, playerA, "Hanweir Garrison"); // 2/3

        attack(1, playerA, "Hanweir Garrison", playerB);

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        assertPermanentCount(playerA, "Human Token", 0);
        assertPermanentCount(playerA, "Illusion Token", 2);
        assertTappedCount("Illusion Token", true, 2);
        assertLife(playerB, 20 - 2 - 3 * 2);
    }

    @Test
    public void test_SacrificeAtEndStep_StillApplies() {
        // If one or more tokens would be created under your control, that many 3/3 colorless Illusion
        // artifact creature tokens are created instead.
        addCard(Zone.BATTLEFIELD, playerA, "Holo-Engineer");
        // Create three 1/1 red Human creature tokens with haste. Sacrifice those tokens at the beginning of the next end step.
        addCard(Zone.HAND, playerA, "Thatcher Revolt"); // {2}{R}
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 3);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Thatcher Revolt");
        checkPermanentCount("before end step", 1, PhaseStep.BEGIN_COMBAT, playerA, "Illusion Token", 3);

        setStrictChooseMode(true);
        setStopAt(2, PhaseStep.UPKEEP);
        execute();

        assertPermanentCount(playerA, "Human Token", 0);
        assertPermanentCount(playerA, "Illusion Token", 0);
    }

    @Test
    public void test_RoleToken_ReplacedAndNotAttached() {
        // If one or more tokens would be created under your control, that many 3/3 colorless Illusion
        // artifact creature tokens are created instead.
        addCard(Zone.BATTLEFIELD, playerA, "Holo-Engineer");
        // When Cursed Courtier enters the battlefield, create a Cursed Role token attached to it.
        addCard(Zone.HAND, playerA, "Cursed Courtier"); // {2}{W}, 3/3
        addCard(Zone.BATTLEFIELD, playerA, "Plains", 3);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Cursed Courtier");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertPermanentCount(playerA, "Cursed", 0);
        assertPermanentCount(playerA, "Illusion Token", 1);
        assertAttachedTo(playerA, "Illusion Token", "Cursed Courtier", false);
        assertPowerToughness(playerA, "Cursed Courtier", 3, 3); // no Cursed Role, so not 1/1
    }

    @Test
    public void test_OpponentTokensUnderYourControl_Replaced() {
        // If one or more tokens would be created under your control, that many 3/3 colorless Illusion
        // artifact creature tokens are created instead.
        addCard(Zone.BATTLEFIELD, playerA, "Holo-Engineer");
        // When Crafty Cutpurse enters the battlefield, each token that would be created under an opponent's control
        // this turn is created under your control instead.
        addCard(Zone.HAND, playerA, "Crafty Cutpurse"); // {3}{U}
        addCard(Zone.BATTLEFIELD, playerA, "Island", 4);
        // Create two 1/1 white Soldier creature tokens.
        addCard(Zone.HAND, playerB, "Raise the Alarm"); // {1}{W}
        addCard(Zone.BATTLEFIELD, playerB, "Plains", 2);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Crafty Cutpurse");
        castSpell(1, PhaseStep.POSTCOMBAT_MAIN, playerB, "Raise the Alarm");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertPermanentCount(playerA, "Soldier Token", 0);
        assertPermanentCount(playerB, "Soldier Token", 0);
        assertPermanentCount(playerA, "Illusion Token", 2);
        assertPermanentCount(playerB, "Illusion Token", 0);
    }

    @Test
    public void test_LostAbilities_NotReplaced() {
        // If one or more tokens would be created under your control, that many 3/3 colorless Illusion
        // artifact creature tokens are created instead.
        addCard(Zone.BATTLEFIELD, playerA, "Holo-Engineer");
        // Until end of turn, target creature loses all abilities and becomes a blue Frog with base power and toughness 1/1.
        addCard(Zone.HAND, playerA, "Turn to Frog"); // {1}{U}
        // Create two 1/1 white Soldier creature tokens.
        addCard(Zone.HAND, playerA, "Raise the Alarm"); // {1}{W}
        addCard(Zone.BATTLEFIELD, playerA, "Tundra", 4);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Turn to Frog", "Holo-Engineer");
        castSpell(1, PhaseStep.POSTCOMBAT_MAIN, playerA, "Raise the Alarm");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertPermanentCount(playerA, "Soldier Token", 2);
        assertPermanentCount(playerA, "Illusion Token", 0);
    }

    @Test
    public void test_CopiedCreatureSpell_NotReplaced() {
        // If one or more tokens would be created under your control, that many 3/3 colorless Illusion
        // artifact creature tokens are created instead.
        addCard(Zone.BATTLEFIELD, playerA, "Holo-Engineer");
        // Copy target creature spell you control, except it isn't legendary if the spell is legendary.
        addCard(Zone.HAND, playerA, "Double Major"); // {G}{U}
        addCard(Zone.HAND, playerA, "Grizzly Bears"); // {1}{G}
        addCard(Zone.BATTLEFIELD, playerA, "Breeding Pool", 4);

        // the copy becomes a token as it resolves, but that token isn't created
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Grizzly Bears");
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Double Major", "Grizzly Bears", "Grizzly Bears");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertPermanentCount(playerA, "Grizzly Bears", 2);
        assertTokenCount(playerA, "Grizzly Bears", 1);
        assertPermanentCount(playerA, "Illusion Token", 0);
    }
}
