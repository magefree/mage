package org.mage.test.cards.single.trc;

import mage.constants.PhaseStep;
import mage.constants.SubType;
import mage.constants.Zone;
import mage.counters.CounterType;
import mage.game.permanent.Permanent;
import org.junit.Assert;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestPlayerBase;

/**
 * @author DarioBarrabinoDev
 */
public class ShoreLeavePlanetTest extends CardTestPlayerBase {

    // {4}{U}: This land becomes a copy of target creature you control until end of turn,
    // except it isn't legendary and it's a Robot artifact in addition to its other types.

    /**
     * The permanent keeps its id while it copies, so the copy can be inspected by alias
     * even when it shares its name with the copied creature.
     */
    private Permanent getPlanet() {
        return currentGame.getPermanent(playerA.getAliasByName("planet"));
    }

    @Test
    public void test_Copy_Creature() {
        addCard(Zone.BATTLEFIELD, playerA, "Shore Leave Planet@planet");
        addCard(Zone.BATTLEFIELD, playerA, "Island", 5);
        addCard(Zone.BATTLEFIELD, playerA, "Grizzly Bears"); // 2/2 Bear

        // Planet is a land subtype with no special meaning, it grants no intrinsic abilities
        checkSubType("planet before copy", 1, PhaseStep.UPKEEP, playerA, "Shore Leave Planet", SubType.PLANET, true);

        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{4}{U}:", "Grizzly Bears");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertPermanentCount(playerA, "Shore Leave Planet", 0);
        assertPermanentCount(playerA, "Grizzly Bears", 2);

        Permanent planet = getPlanet();
        Assert.assertEquals("copy must have the creature's name", "Grizzly Bears", planet.getName());
        Assert.assertEquals("copy must have the creature's power", 2, planet.getPower().getValue());
        Assert.assertEquals("copy must have the creature's toughness", 2, planet.getToughness().getValue());
        Assert.assertTrue("copy must be a creature", planet.isCreature(currentGame));
        Assert.assertTrue("copy must be an artifact", planet.isArtifact(currentGame));
        Assert.assertTrue("copy must be a Robot", planet.hasSubtype(SubType.ROBOT, currentGame));
        Assert.assertTrue("copy must keep the creature's subtypes", planet.hasSubtype(SubType.BEAR, currentGame));
        // the copy replaces the land's own types, so the mana ability is gone too
        Assert.assertFalse("copy must not be a land", planet.isLand(currentGame));
        Assert.assertFalse("copy must not be a Planet", planet.hasSubtype(SubType.PLANET, currentGame));
    }

    @Test
    public void test_Copy_LegendaryCreature_IsntLegendary() {
        addCard(Zone.BATTLEFIELD, playerA, "Shore Leave Planet@planet");
        addCard(Zone.BATTLEFIELD, playerA, "Island", 5);
        addCard(Zone.BATTLEFIELD, playerA, "Isamaru, Hound of Konda"); // legendary 2/2 Dog

        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{4}{U}:", "Isamaru, Hound of Konda");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        // the copy isn't legendary, so the legend rule doesn't put one of them into the graveyard
        assertPermanentCount(playerA, "Isamaru, Hound of Konda", 2);
        assertGraveyardCount(playerA, "Isamaru, Hound of Konda", 0);

        Permanent planet = getPlanet();
        Assert.assertFalse("copy must not be legendary", planet.isLegendary(currentGame));
        Assert.assertTrue("copy must be an artifact", planet.isArtifact(currentGame));
        Assert.assertTrue("copy must be a Robot", planet.hasSubtype(SubType.ROBOT, currentGame));
    }

    /**
     * Ruling: if the copied creature has {X} in its mana cost, X is 0.
     */
    @Test
    public void test_Copy_CreatureWithXInManaCost_XIsZero() {
        addCard(Zone.BATTLEFIELD, playerA, "Shore Leave Planet@planet");
        addCard(Zone.BATTLEFIELD, playerA, "Island", 9);
        addCard(Zone.HAND, playerA, "Walking Ballista"); // {X}{X}, printed 0/0, enters with X +1/+1 counters

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Walking Ballista");
        setChoice(playerA, "X=2");
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);

        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{4}{U}:", "Walking Ballista");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        // X is 0 for the copy, so it is a 0/0 and dies as a state-based action
        assertPermanentCount(playerA, "Walking Ballista", 1);
        assertPowerToughness(playerA, "Walking Ballista", 2, 2);
        assertGraveyardCount(playerA, "Shore Leave Planet", 1);
    }

    /**
     * Ruling: the land isn't entering the battlefield, so "when this creature enters"
     * abilities of the copied creature don't apply.
     */
    @Test
    public void test_Copy_CreatureWithEntersAbility_DoesNotTrigger() {
        addCard(Zone.BATTLEFIELD, playerA, "Shore Leave Planet@planet");
        addCard(Zone.BATTLEFIELD, playerA, "Island", 5);
        addCard(Zone.BATTLEFIELD, playerA, "Elvish Visionary"); // When this creature enters, draw a card.

        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{4}{U}:", "Elvish Visionary");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertPermanentCount(playerA, "Elvish Visionary", 2);
        assertHandCount(playerA, 0);
    }

    /**
     * Ruling: if the copied creature is copying something else, the land becomes a copy
     * of whatever that creature copied, with the listed exceptions.
     */
    @Test
    public void test_Copy_CreatureThatIsACopy_CopiesTheOriginalCreature() {
        addCard(Zone.BATTLEFIELD, playerA, "Shore Leave Planet@planet");
        addCard(Zone.BATTLEFIELD, playerA, "Island", 9);
        addCard(Zone.HAND, playerA, "Clone"); // {2}{U}{U}, enters as a copy of any creature on the battlefield
        addCard(Zone.BATTLEFIELD, playerB, "Hill Giant"); // 3/3 Giant

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Clone");
        setChoice(playerA, true); // use the enters as a copy effect
        setChoice(playerA, "Hill Giant");
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);

        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{4}{U}:", "Hill Giant");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertPermanentCount(playerA, "Hill Giant", 2);
        assertPermanentCount(playerB, "Hill Giant", 1);

        Permanent planet = getPlanet();
        Assert.assertEquals("copy must be the original creature, not the Clone", "Hill Giant", planet.getName());
        Assert.assertEquals("copy must have the original's power", 3, planet.getPower().getValue());
        Assert.assertTrue("copy must keep the original's subtypes", planet.hasSubtype(SubType.GIANT, currentGame));
        Assert.assertTrue("copy must be an artifact", planet.isArtifact(currentGame));
        Assert.assertTrue("copy must be a Robot", planet.hasSubtype(SubType.ROBOT, currentGame));
    }

    /**
     * Ruling: the copy doesn't take the tapped status, the counters or the non-copy effects
     * that changed the copied creature.
     */
    @Test
    public void test_Copy_IgnoresTappedStatusCountersAndNonCopyEffects() {
        addCard(Zone.BATTLEFIELD, playerA, "Shore Leave Planet@planet");
        addCard(Zone.BATTLEFIELD, playerA, "Island", 5);
        addCard(Zone.BATTLEFIELD, playerA, "Forest");
        addCard(Zone.BATTLEFIELD, playerA, "Grizzly Bears", 1, true); // 2/2 Bear, tapped
        addCard(Zone.HAND, playerA, "Giant Growth"); // {G}, target creature gets +3/+3 until end of turn
        addCounters(1, PhaseStep.UPKEEP, playerA, "Grizzly Bears", CounterType.P1P1, 1);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Giant Growth", "Grizzly Bears");
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);

        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{4}{U}:", "Grizzly Bears");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        Permanent planet = getPlanet();
        Assert.assertEquals("copy must use the printed power", 2, planet.getPower().getValue());
        Assert.assertEquals("copy must use the printed toughness", 2, planet.getToughness().getValue());
        Assert.assertEquals("copy must not take the counters", 0, planet.getCounters(currentGame).getCount(CounterType.P1P1));
        Assert.assertFalse("copy must not take the tapped status", planet.isTapped());
    }

    /**
     * Ruling: if the copied creature is a token, the land copies the original characteristics
     * of that token as stated by the effect that created it.
     */
    @Test
    public void test_Copy_Token_CopiesTokenOriginalCharacteristics() {
        addCard(Zone.BATTLEFIELD, playerA, "Shore Leave Planet@planet");
        addCard(Zone.BATTLEFIELD, playerA, "Island", 5);
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 2);
        addCard(Zone.HAND, playerA, "Dragon Fodder"); // {1}{R}, create two 1/1 red Goblin creature tokens

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Dragon Fodder");
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);

        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{4}{U}:", "Goblin Token");

        runCode("copy of a token", 1, PhaseStep.END_TURN, playerA, (info, player, game) -> {
            Permanent planet = getPlanet();
            Assert.assertEquals("copy must have the token's name", "Goblin Token", planet.getName());
            Assert.assertEquals("copy must have the token's power", 1, planet.getPower().getValue());
            Assert.assertTrue("copy must keep the token's subtypes", planet.hasSubtype(SubType.GOBLIN, game));
            Assert.assertTrue("copy must be an artifact", planet.isArtifact(game));
            Assert.assertTrue("copy must be a Robot", planet.hasSubtype(SubType.ROBOT, game));
        });

        setStrictChooseMode(true);
        setStopAt(2, PhaseStep.PRECOMBAT_MAIN);
        execute();

        // the land is not a token, so it stays on the battlefield once the copy ends
        assertPermanentCount(playerA, "Shore Leave Planet", 1);
        assertPermanentCount(playerA, "Goblin Token", 2);
    }

    @Test
    public void test_Copy_DoubleFacedCreature_CopiesFrontFace() {
        addCard(Zone.BATTLEFIELD, playerA, "Shore Leave Planet@planet");
        addCard(Zone.BATTLEFIELD, playerA, "Island", 5);
        addCard(Zone.BATTLEFIELD, playerA, "Delver of Secrets"); // TDFC 1/1 Human Wizard

        setChoice(playerA, false); // don't reveal the top card on upkeep, keep the front face
        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{4}{U}:", "Delver of Secrets");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertPermanentCount(playerA, "Delver of Secrets", 2);

        Permanent planet = getPlanet();
        Assert.assertEquals("copy must be the front face", "Delver of Secrets", planet.getName());
        Assert.assertEquals("copy must have the front face's power", 1, planet.getPower().getValue());
        Assert.assertTrue("copy must keep the front face's subtypes", planet.hasSubtype(SubType.HUMAN, currentGame));
        Assert.assertTrue("copy must be an artifact", planet.isArtifact(currentGame));
        Assert.assertTrue("copy must be a Robot", planet.hasSubtype(SubType.ROBOT, currentGame));
    }

    @Test
    public void test_Copy_EndsAtEndOfTurn() {
        addCard(Zone.BATTLEFIELD, playerA, "Shore Leave Planet@planet");
        addCard(Zone.BATTLEFIELD, playerA, "Island", 5);
        addCard(Zone.BATTLEFIELD, playerA, "Grizzly Bears"); // 2/2 Bear

        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{4}{U}:", "Grizzly Bears");

        setStrictChooseMode(true);
        setStopAt(2, PhaseStep.PRECOMBAT_MAIN);
        execute();

        assertPermanentCount(playerA, "Shore Leave Planet", 1);
        assertPermanentCount(playerA, "Grizzly Bears", 1);

        Permanent planet = getPlanet();
        Assert.assertEquals("the land must be itself again", "Shore Leave Planet", planet.getName());
        Assert.assertTrue("the land must be a land again", planet.isLand(currentGame));
        Assert.assertTrue("the land must be a Planet again", planet.hasSubtype(SubType.PLANET, currentGame));
        Assert.assertFalse("the land must not be a creature anymore", planet.isCreature(currentGame));
    }

    @Test
    public void test_Copy_TargetRemovedInResponse_AbilityFizzles() {
        addCard(Zone.BATTLEFIELD, playerA, "Shore Leave Planet@planet");
        addCard(Zone.BATTLEFIELD, playerA, "Island", 5);
        addCard(Zone.BATTLEFIELD, playerA, "Grizzly Bears"); // 2/2 Bear
        addCustomEffect_TargetDestroy(playerB);

        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{4}{U}:", "Grizzly Bears");
        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerB, "target destroy", "Grizzly Bears", "becomes a copy");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertGraveyardCount(playerA, "Grizzly Bears", 1);
        assertPermanentCount(playerA, "Shore Leave Planet", 1);

        Permanent planet = getPlanet();
        Assert.assertTrue("the land must stay a land", planet.isLand(currentGame));
        Assert.assertFalse("the land must not become a creature", planet.isCreature(currentGame));
    }

    @Test
    public void test_Copy_SourceBlinkedInResponse_NoCopy() {
        addCard(Zone.BATTLEFIELD, playerA, "Shore Leave Planet@planet");
        addCard(Zone.BATTLEFIELD, playerA, "Island", 5);
        addCard(Zone.BATTLEFIELD, playerA, "Grizzly Bears"); // 2/2 Bear
        addCustomEffect_TargetBlink(playerA);

        // 400.7 the returned land is a new object, the ability on the stack can't make it a copy
        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{4}{U}:", "Grizzly Bears");
        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "target blink", "Shore Leave Planet", "becomes a copy");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertPermanentCount(playerA, "Shore Leave Planet", 1);
        assertPermanentCount(playerA, "Grizzly Bears", 1);
    }
}
