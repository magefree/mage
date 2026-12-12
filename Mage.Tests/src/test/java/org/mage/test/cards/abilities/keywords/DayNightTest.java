package org.mage.test.cards.abilities.keywords;

import mage.cards.Card;
import mage.cards.DoubleFacedCard;
import mage.constants.EmptyNames;
import mage.constants.PhaseStep;
import mage.constants.Zone;
import mage.game.permanent.Permanent;
import mage.util.CardUtil;
import org.junit.Assert;
import org.junit.Ignore;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestPlayerBase;

/**
 * 702.145b
 * Daybound is found on the front faces of some double-faced cards and represents three static abilities.
 * "Daybound" means "If it is night and this permanent is represented by a double-faced card, it enters
 * transformed," "As it becomes night, if this permanent is front face up, transform it," and "This
 * permanent can't transform except due to its daybound ability." See rule 732, "Day and Night."
 * <p>
 * 704.5p
 * If a battle or creature is attached to an object or player, it becomes unattached and remains on the
 * battlefield. Similarly, if any nonbattle, noncreature permanent that's neither an Aura, an Equipment,
 * nor a Fortification is attached to an object or player, it becomes unattached and remains on the
 * battlefield.
 * <p>
 * 712.12a
 * While face down, a double-faced permanent can't transform or convert. If it's turned face up, it
 * will have its front face up.
 *
 * @author TheElk801, JayDi85
 */
public class DayNightTest extends CardTestPlayerBase {

    private static final String ruffian = "Tavern Ruffian";
    private static final String smasher = "Tavern Smasher";
    private static final String moonmist = "Moonmist";
    private static final String outcasts = "Grizzled Outcasts";
    private static final String wantons = "Krallenhorde Wantons";
    private static final String immerwolf = "Immerwolf";
    private static final String bolt = "Lightning Bolt";
    private static final String curse = "Curse of Leeches";
    private static final String lurker = "Leeching Lurker";
    private static final String vandal = "Brimstone Vandal";

    private void assertDayNight(boolean daytime) {
        Assert.assertTrue("It should not be neither day nor night", currentGame.hasDayNight());
        Assert.assertTrue("It should be " + (daytime ? "day" : "night"), currentGame.checkDayNight(daytime));
        Assert.assertFalse("It should not be " + (daytime ? "night" : "day"), currentGame.checkDayNight(!daytime));
    }

    private void assertRuffianSmasher(boolean daytime) {
        assertDayNight(daytime);
        if (daytime) {
            assertPowerToughness(playerA, ruffian, 2, 5);
            assertPermanentCount(playerA, smasher, 0);
        } else {
            assertPermanentCount(playerA, ruffian, 0);
            assertPowerToughness(playerA, smasher, 6, 5);
        }
    }

    private void setDayNight(int turn, PhaseStep phaseStep, boolean daytime) {
        runCode("set game to " + (daytime ? "day" : "night"), turn, phaseStep, playerA, (i, p, game) -> game.setDaytime(daytime));
    }

    @Test
    public void testRegularDay() {
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 4);
        addCard(Zone.HAND, playerA, ruffian);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, ruffian);

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertRuffianSmasher(true);
    }

    @Test
    public void testCopy() {
        // possible bug: stack overflow on copy
        addCard(Zone.HAND, playerA, ruffian);

        runCode("copy", 1, PhaseStep.PRECOMBAT_MAIN, playerA, (info, player, game) -> {
            Card card = currentGame.getCards().stream().filter(c -> c.getName().equals(ruffian) && c instanceof DoubleFacedCard).findFirst().orElse(null);
            Assert.assertNotNull(card);
            Assert.assertNotNull(card.getSecondCardFace());

            // original
            Assert.assertNotNull(card.getSecondCardFace());
            // copy
            Card copy = card.copy();
            Assert.assertNotNull(copy.getSecondCardFace());
            // deep copy
            copy = CardUtil.deepCopyObject(card);
            Assert.assertNotNull(copy.getSecondCardFace());

            // copied
            Card copied = game.copyCard(card, null, playerA.getId());
            Assert.assertNotNull(copied.getSecondCardFace());
            // copy
            copy = copied.copy();
            Assert.assertNotNull(copy.getSecondCardFace());
            // deep copy
            copy = CardUtil.deepCopyObject(copied);
            Assert.assertNotNull(copy.getSecondCardFace());
        });

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();
    }

    @Test
    public void testNightbound() {
        currentGame.setDaytime(false);
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 4);
        addCard(Zone.HAND, playerA, ruffian);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, ruffian);

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertRuffianSmasher(false);
    }

    @Test
    public void testDayToNightTransform() {
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 4);
        addCard(Zone.HAND, playerA, ruffian);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, ruffian);
        setDayNight(1, PhaseStep.POSTCOMBAT_MAIN, false);

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertRuffianSmasher(false);
    }

    @Test
    public void testNightToDayTransform() {
        currentGame.setDaytime(false);
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 4);
        addCard(Zone.HAND, playerA, ruffian);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, ruffian);
        setDayNight(1, PhaseStep.POSTCOMBAT_MAIN, true);

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertRuffianSmasher(true);
    }

    @Test
    public void testMoonmistFails() {
        addCard(Zone.BATTLEFIELD, playerA, "Forest", 2);
        addCard(Zone.BATTLEFIELD, playerA, ruffian);
        addCard(Zone.BATTLEFIELD, playerA, outcasts);
        addCard(Zone.HAND, playerA, moonmist);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, moonmist);

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertRuffianSmasher(true);
        assertPermanentCount(playerA, outcasts, 0);
        assertPowerToughness(playerA, wantons, 7, 7);
    }

    @Test
    public void testImmerwolfPreventsTransformation() {
        currentGame.setDaytime(false);
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 4);
        addCard(Zone.BATTLEFIELD, playerA, immerwolf);
        addCard(Zone.HAND, playerA, ruffian);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, ruffian);
        setDayNight(1, PhaseStep.POSTCOMBAT_MAIN, true);

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertDayNight(true);
        assertPowerToughness(playerA, smasher, 6 + 1, 5 + 1);
        assertPermanentCount(playerA, ruffian, 0);
    }

    @Test
    public void testImmerwolfRemoved() {
        currentGame.setDaytime(false);
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 5);
        addCard(Zone.BATTLEFIELD, playerA, immerwolf);
        addCard(Zone.HAND, playerA, bolt);
        addCard(Zone.HAND, playerA, ruffian);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, ruffian);
        setDayNight(1, PhaseStep.BEGIN_COMBAT, true);

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_COMBAT);
        execute();

        assertDayNight(true);
        assertPowerToughness(playerA, smasher, 6 + 1, 5 + 1);
        assertPermanentCount(playerA, ruffian, 0);

        castSpell(1, PhaseStep.POSTCOMBAT_MAIN, playerA, bolt, immerwolf);

        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertRuffianSmasher(true);
    }

    @Test
    public void testNoSpellsBecomesNight() {
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 4);
        addCard(Zone.HAND, playerA, ruffian);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, ruffian);

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertRuffianSmasher(true);

        setStopAt(2, PhaseStep.END_TURN);
        execute();

        assertRuffianSmasher(true);

        setStopAt(3, PhaseStep.END_TURN);
        execute();

        assertRuffianSmasher(false);
    }

    @Test
    public void testTwoSpellsBecomesDay() {
        currentGame.setDaytime(false);
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 5);
        addCard(Zone.HAND, playerA, ruffian);
        addCard(Zone.HAND, playerA, bolt);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, ruffian);
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, bolt, playerB);

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertLife(playerB, 20 - 3);
        assertGraveyardCount(playerA, bolt, 1);
        assertRuffianSmasher(false);

        setStopAt(2, PhaseStep.END_TURN);
        execute();

        assertRuffianSmasher(true);

        setStopAt(3, PhaseStep.END_TURN);
        execute();

        assertRuffianSmasher(false);
    }

    @Test
    public void testCurseOfLeechesRegular() {
        addCard(Zone.BATTLEFIELD, playerA, "Swamp", 3);
        addCard(Zone.HAND, playerA, curse);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, curse, playerB);

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertDayNight(true);
        Permanent permanent = getPermanent(curse);
        Assert.assertTrue("Curse is attached to playerB", permanent.isAttachedTo(playerB.getId()));
        assertPermanentCount(playerA, lurker, 0);
    }

    @Test
    public void testCurseOfLeechesNightbound() {
        currentGame.setDaytime(false);
        addCard(Zone.BATTLEFIELD, playerA, "Swamp", 3);
        addCard(Zone.HAND, playerA, curse);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, curse, playerB);

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertDayNight(false);
        assertPermanentCount(playerA, curse, 0);
        assertPermanentCount(playerA, lurker, 1);
    }

    @Test
    public void testCurseOfLeechesDayToNight() {
        addCard(Zone.BATTLEFIELD, playerA, "Swamp", 3);
        addCard(Zone.HAND, playerA, curse);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, curse, playerB);
        setDayNight(1, PhaseStep.POSTCOMBAT_MAIN, false);

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertDayNight(false);
        assertPermanentCount(playerA, curse, 0);
        assertPermanentCount(playerA, lurker, 1);
    }

    @Test
    public void testCurseOfLeechesNightToDay() {
        currentGame.setDaytime(false);
        addCard(Zone.BATTLEFIELD, playerA, "Swamp", 3);
        addCard(Zone.HAND, playerA, curse);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, curse, playerB);
        setChoice(playerA, playerB.getName());
        setDayNight(1, PhaseStep.POSTCOMBAT_MAIN, true);

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertDayNight(true);
        Permanent permanent = getPermanent(curse);
        Assert.assertTrue("Curse is attached to playerB", permanent.isAttachedTo(playerB.getId()));
        assertPermanentCount(playerA, lurker, 0);
    }

    @Test
    public void testBrimstoneVandalBecomeDay() {
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 3);
        addCard(Zone.HAND, playerA, vandal);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, vandal);

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertDayNight(true);
        assertLife(playerB, 20);
    }

    @Test
    public void testBrimstoneVandalTrigger() {
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 3);
        addCard(Zone.HAND, playerA, bolt, 2);
        addCard(Zone.HAND, playerA, vandal);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, vandal);

        setStrictChooseMode(true);
        setStopAt(3, PhaseStep.UPKEEP);
        execute();

        assertDayNight(false);
        assertLife(playerB, 20 - 1);

        castSpell(3, PhaseStep.PRECOMBAT_MAIN, playerA, bolt, playerB);
        castSpell(3, PhaseStep.PRECOMBAT_MAIN, playerA, bolt, playerB);

        setStopAt(4, PhaseStep.UPKEEP);
        execute();

        assertDayNight(true);
        assertLife(playerB, 20 - 1 - 3 - 3 - 1);
    }

    @Test
    @Ignore // debug only, use it to performance profiling only, can be slow
    public void test_TransformDayboundPerformance() {
        // day/night transform can take too much CPU usage, see https://github.com/magefree/mage/issues/11081
        final int TEST_MAX_TURN = 300;
        final int TEST_MAX_SIMPLE_CARDS = 50;
        final int TEST_MAX_DAYBOUND_CARDS = 15;

        // You have no maximum hand size.
        playerA.setMaxCallsWithoutAction(10000);
        playerB.setMaxCallsWithoutAction(10000);
        addCard(Zone.BATTLEFIELD, playerA, "Graceful Adept", 1);
        addCard(Zone.BATTLEFIELD, playerB, "Graceful Adept", 1);
        // skip draw step
        addCard(Zone.BATTLEFIELD, playerA, "Damia, Sage of Stone", 1);
        addCard(Zone.BATTLEFIELD, playerB, "Damia, Sage of Stone", 1);
        // simple cards
        addCard(Zone.BATTLEFIELD, playerA, "Angelfire Crusader", TEST_MAX_SIMPLE_CARDS);
        addCard(Zone.BATTLEFIELD, playerB, "Angelfire Crusader", TEST_MAX_SIMPLE_CARDS);
        // day/night cards
        addCard(Zone.BATTLEFIELD, playerA, "Baneblade Scoundrel", TEST_MAX_DAYBOUND_CARDS);
        addCard(Zone.BATTLEFIELD, playerB, "Baneblade Scoundrel", TEST_MAX_DAYBOUND_CARDS);

        for (int i = 10; i <= TEST_MAX_TURN; i++) {
            if (i % 2 == 0) {
                runCode("on turn " + i, i, PhaseStep.PRECOMBAT_MAIN, playerA, (info, player, game) -> {
                    // switch to night: auto on untap
                    // switch to day: here by workaround instead 2+ spells cast
                    game.setDaytime(!game.checkDayNight(true));
                });
            }
            runCode("on turn " + i, i, PhaseStep.PRECOMBAT_MAIN, playerA, (info, player, game) -> {
                System.out.println(String.format("turn %d, is day: %s", game.getTurnNum(), game.checkDayNight(true) ? "yes" : "no"));
            });
        }
        showBattlefield("after", TEST_MAX_TURN, PhaseStep.PRECOMBAT_MAIN, playerA);

        setStrictChooseMode(true);
        setStopAt(TEST_MAX_TURN, PhaseStep.END_TURN);
        execute();

        Assert.assertEquals(TEST_MAX_TURN, currentGame.getTurnNum());
    }

    @Test
    public void test_DayboundCastAtNight_EntersTransformedDirectly_NoFrontFaceETBTrigger() {
        // Brutal Cathar // Moonrage Brute ruling:
        // If you cast a spell with daybound during night, that spell will be front face up (that is,
        // daybound face up) on the stack. However, it will enter the battlefield with its back face
        // up (that is, with its nightbound face up). It won't enter with its daybound face up and
        // then transform.
        // (2021-09-24)

        currentGame.setDaytime(false);
        // Front face: Brutal Cathar {2}{W} 2/2 - Whenever this creature enters or transforms into
        // Brutal Cathar, exile target creature an opponent controls until this creature leaves the
        // battlefield. Daybound.
        // Back face: Moonrage Brute 3/3 - First strike, Ward—Pay 3 life, Nightbound.
        addCard(Zone.HAND, playerA, "Brutal Cathar"); // {2}{W}
        addCard(Zone.BATTLEFIELD, playerA, "Plains", 3);
        //
        // Whenever a permanent you control transforms into a non-Human creature, create a 2/2 green
        // Wolf creature token.
        addCard(Zone.BATTLEFIELD, playerA, "Cult of the Waxing Moon");
        //
        // Creature an opponent controls (would be exiled if Brutal Cathar entered front-face up).
        addCard(Zone.BATTLEFIELD, playerB, "Grizzly Bears");

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Brutal Cathar");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        assertDayNight(false);
        assertPermanentCount(playerA, "Moonrage Brute", 1);
        assertPermanentCount(playerA, "Brutal Cathar", 0);
        assertPermanentCount(playerA, "Wolf Token", 0);
        assertPermanentCount(playerB, "Grizzly Bears", 1);
    }

    @Test
    public void test_DayboundCastAtNight_BackFaceETBTrigger_GraveyardTrespasser() {
        // Graveyard Trespasser // Graveyard Glutton ruling:
        // If you cast a spell with daybound during night, that spell will be front face up (that is,
        // daybound face up) on the stack. However, it will enter the battlefield with its back face
        // up (that is, with its nightbound face up). It won't enter with its daybound face up and
        // then transform.
        // (2021-09-24)

        currentGame.setDaytime(false);
        // Front face: Graveyard Trespasser {2}{B} 3/3 - Whenever this creature enters or attacks,
        // exile up to one target card from a graveyard. If a creature card was exiled this way,
        // each opponent loses 1 life and you gain 1 life. Daybound.
        // Back face: Graveyard Glutton 4/4 - Whenever this creature enters or attacks, exile up to
        // two target cards from graveyards. For each creature card exiled this way, each opponent
        // loses 1 life and you gain 1 life. Nightbound.
        addCard(Zone.HAND, playerA, "Graveyard Trespasser"); // {2}{B}
        addCard(Zone.BATTLEFIELD, playerA, "Swamp", 3);
        //
        // Two creature cards in opponent's graveyard to be exiled by Graveyard Glutton's ETB.
        addCard(Zone.GRAVEYARD, playerB, "Grizzly Bears");
        addCard(Zone.GRAVEYARD, playerB, "Runeclaw Bear");

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Graveyard Trespasser");
        addTarget(playerA, "Grizzly Bears^Runeclaw Bear");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        assertDayNight(false);
        assertPermanentCount(playerA, "Graveyard Glutton", 1);
        assertPermanentCount(playerA, "Graveyard Trespasser", 0);
        assertExileCount(playerB, "Grizzly Bears", 1);
        assertExileCount(playerB, "Runeclaw Bear", 1);
        assertLife(playerB, 20 - 2);
        assertLife(playerA, 20 + 2);
    }

    @Test
    public void test_DayboundCastAtNight_BackFaceStatsOnETB_ElementalBond() {
        // Tavern Ruffian // Tavern Smasher ruling:
        // If you cast a spell with daybound during night, that spell will be front face up (that is,
        // daybound face up) on the stack. However, it will enter the battlefield with its back face
        // up (that is, with its nightbound face up). It won't enter with its daybound face up and
        // then transform.
        // (2021-09-24)

        currentGame.setDaytime(false);
        // Front face: Tavern Ruffian {3}{R} 2/5 - Daybound.
        // Back face: Tavern Smasher 6/5 - Nightbound.
        addCard(Zone.HAND, playerA, "Tavern Ruffian"); // {3}{R}
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 4);
        //
        // Whenever a creature you control with power 3 or greater enters, draw a card.
        addCard(Zone.BATTLEFIELD, playerA, "Elemental Bond");

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Tavern Ruffian");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        assertRuffianSmasher(false);
        assertHandCount(playerA, 1);
    }

    @Test
    public void test_DayboundPutWithoutCastingAtNight_EntersTransformedDirectly() {
        // Brutal Cathar // Moonrage Brute ruling:
        // If it is night, permanents with daybound that enter the battlefield without being cast
        // will enter with their nightbound faces up.
        // (2021-09-24)

        currentGame.setDaytime(false);
        // Front face: Brutal Cathar {2}{W} 2/2 - Whenever this creature enters or transforms into
        // Brutal Cathar, exile target creature an opponent controls until this creature leaves the
        // battlefield. Daybound.
        // Back face: Moonrage Brute 3/3 - First strike, Ward—Pay 3 life, Nightbound.
        addCard(Zone.GRAVEYARD, playerA, "Brutal Cathar");
        //
        // Put target creature card from a graveyard onto the battlefield under your control. You
        // lose life equal to that card's mana value.
        addCard(Zone.HAND, playerA, "Reanimate"); // {B}
        addCard(Zone.BATTLEFIELD, playerA, "Swamp", 1);
        //
        // Whenever a permanent you control transforms into a non-Human creature, create a 2/2 green
        // Wolf creature token.
        addCard(Zone.BATTLEFIELD, playerA, "Cult of the Waxing Moon");
        //
        // Creature an opponent controls (must not be exiled).
        addCard(Zone.BATTLEFIELD, playerB, "Grizzly Bears");

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Reanimate", "Brutal Cathar");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        assertDayNight(false);
        assertPermanentCount(playerA, "Moonrage Brute", 1);
        assertPermanentCount(playerA, "Brutal Cathar", 0);
        assertPermanentCount(playerA, "Wolf Token", 0);
        assertPermanentCount(playerB, "Grizzly Bears", 1);
        assertLife(playerA, 20 - 3);
    }

    @Test
    public void test_DayboundManifestFaceDownAtNight_StaysFaceDown() {
        // Manifest Dread ruling:
        // If a double-faced card is manifested, it will be put onto the battlefield face down. While
        // face down, it can't transform. If the front face of the card is a creature card, you can
        // turn it face up by paying its mana cost. If you do, its front face will be up.
        // (2024-09-20)

        currentGame.setDaytime(false);
        skipInitShuffling();
        // Front face: Tavern Ruffian {3}{R} 2/5 - Daybound.
        // Back face: Tavern Smasher 6/5 - Nightbound.
        addCard(Zone.LIBRARY, playerA, "Tavern Ruffian");
        //
        // Look at the top two cards of your library. Put one onto the battlefield face down as a
        // 2/2 creature and the other into your graveyard.
        addCard(Zone.HAND, playerA, "Manifest Dread"); // {1}{G}
        addCard(Zone.BATTLEFIELD, playerA, "Forest", 2);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Manifest Dread");
        setChoice(playerA, "Tavern Ruffian");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        assertDayNight(false);
        assertPermanentCount(playerA, EmptyNames.FACE_DOWN_CREATURE.getTestCommand(), 1);
        assertPermanentCount(playerA, "Tavern Ruffian", 0);
        assertPermanentCount(playerA, "Tavern Smasher", 0);
    }

    @Test
    public void test_CurseOfLeechesCastAtNight_EntersTransformedUnattached() {
        // Curse of Leeches // Leeching Lurker ruling:
        // If you cast Curse of Leeches while it is night, you must still choose a target player, and
        // that player must be a legal target as Curse of Leeches resolves. It enters the battlefield
        // transformed and is not attached to that player.
        // (2021-09-24)

        currentGame.setDaytime(false);
        // Front face: Curse of Leeches {2}{B} Enchantment — Aura Curse. Enchant player. Daybound.
        // Back face: Leeching Lurker 4/4 Creature — Leech Horror. Lifelink. Nightbound.
        addCard(Zone.HAND, playerA, "Curse of Leeches"); // {2}{B}
        addCard(Zone.BATTLEFIELD, playerA, "Swamp", 3);
        //
        // Whenever you cast an enchantment spell, draw a card. (Triggers on cast: front face on stack)
        addCard(Zone.BATTLEFIELD, playerA, "Enchantress's Presence");
        //
        // Constellation — Whenever this creature or another enchantment you control enters, draw a
        // card. (Must NOT trigger: enters as Leeching Lurker, a non-enchantment creature)
        addCard(Zone.BATTLEFIELD, playerA, "Eidolon of Blossoms");

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Curse of Leeches", playerB);

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        assertDayNight(false);
        assertPermanentCount(playerA, "Curse of Leeches", 0);
        assertPermanentCount(playerA, "Leeching Lurker", 1);
        Permanent lurkerPerm = getPermanent("Leeching Lurker", playerA);
        Assert.assertNull("Leeching Lurker must not be attached to any player", lurkerPerm.getAttachedTo());
        Assert.assertTrue("playerB must have no attachments", playerB.getAttachments().isEmpty());
        // Only Enchantress's Presence drew (1 card), not Eidolon of Blossoms
        assertHandCount(playerA, 1);
    }

    @Test
    public void test_CurseOfLeechesCastAtNight_IllegalTargetFizzles() {
        // Curse of Leeches // Leeching Lurker ruling:
        // If you cast Curse of Leeches while it is night, you must still choose a target player, and
        // that player must be a legal target as Curse of Leeches resolves. It enters the battlefield
        // transformed and is not attached to that player.
        // (2021-09-24)

        currentGame.setDaytime(false);
        // Front face: Curse of Leeches {2}{B} Enchantment — Aura Curse. Enchant player. Daybound.
        // Back face: Leeching Lurker 4/4 Creature — Leech Horror. Lifelink. Nightbound.
        addCard(Zone.HAND, playerA, "Curse of Leeches"); // {2}{B}
        addCard(Zone.BATTLEFIELD, playerA, "Swamp", 3);
        //
        // You and permanents you control gain hexproof until end of turn.
        addCard(Zone.HAND, playerB, "Surge of Salvation"); // {W}
        addCard(Zone.BATTLEFIELD, playerB, "Plains", 1);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Curse of Leeches", playerB);
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerB, "Surge of Salvation", null, "Curse of Leeches");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        assertDayNight(false);
        assertPermanentCount(playerA, "Curse of Leeches", 0);
        assertPermanentCount(playerA, "Leeching Lurker", 0);
        assertGraveyardCount(playerA, "Curse of Leeches", 1);
    }

    @Test
    public void test_CurseOfLeechesPutWithoutCastingAtNight_Replenish_EntersUnattached() {
        // Curse of Leeches // Leeching Lurker ruling:
        // If it is night, permanents with daybound that enter the battlefield without being cast
        // will enter with their nightbound faces up.
        // (2021-09-24)

        currentGame.setDaytime(false);
        // Front face: Curse of Leeches {2}{B} Enchantment — Aura Curse. Enchant player. Daybound.
        // Back face: Leeching Lurker 4/4 Creature — Leech Horror. Lifelink. Nightbound.
        addCard(Zone.GRAVEYARD, playerA, "Curse of Leeches");
        //
        // Return all enchantment cards from your graveyard to the battlefield.
        addCard(Zone.HAND, playerA, "Replenish"); // {3}{W}
        addCard(Zone.BATTLEFIELD, playerA, "Plains", 4);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Replenish");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        assertDayNight(false);
        assertPermanentCount(playerA, "Curse of Leeches", 0);
        assertPermanentCount(playerA, "Leeching Lurker", 1);
        Permanent lurkerPerm = getPermanent("Leeching Lurker", playerA);
        Assert.assertNull("Leeching Lurker must not be attached to any player", lurkerPerm.getAttachedTo());
        Assert.assertTrue("playerA must have no attachments", playerA.getAttachments().isEmpty());
        Assert.assertTrue("playerB must have no attachments", playerB.getAttachments().isEmpty());
    }

    @Test
    public void test_CurseOfLeechesDayToNight_UnattachesFromPlayerBySBA() {
        // Curse of Leeches // Leeching Lurker ruling:
        // After Curse of Leeches transforms into Leeching Lurker, it will become unattached from the
        // player it's attached to as a state-based action.
        // (2021-09-24)

        // Front face: Curse of Leeches {2}{B} Enchantment — Aura Curse. Enchant player. Daybound.
        // Back face: Leeching Lurker 4/4 Creature — Leech Horror. Lifelink. Nightbound.
        addCard(Zone.HAND, playerA, "Curse of Leeches"); // {2}{B}
        addCard(Zone.BATTLEFIELD, playerA, "Swamp", 3);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Curse of Leeches", playerB);
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);
        runCode("attached during day", 1, PhaseStep.PRECOMBAT_MAIN, playerA, (info, p, game) -> {
            Permanent cursePerm = getPermanent("Curse of Leeches", playerA);
            Assert.assertTrue("Curse of Leeches must be attached to playerB", cursePerm.isAttachedTo(playerB.getId()));
        });
        setDayNight(1, PhaseStep.POSTCOMBAT_MAIN, false);

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertDayNight(false);
        assertPermanentCount(playerA, "Curse of Leeches", 0);
        assertPermanentCount(playerA, "Leeching Lurker", 1);
        Permanent lurkerPerm = getPermanent("Leeching Lurker", playerA);
        Assert.assertNull("Leeching Lurker must be unattached by SBA (704.5p)", lurkerPerm.getAttachedTo());
        Assert.assertTrue("playerB must have no attachments", playerB.getAttachments().isEmpty());
    }

    @Test
    public void test_CurseOfLeechesNightToDay_AttachesToChosenPlayerWithHexproof() {
        // Curse of Leeches // Leeching Lurker ruling:
        // Attaching Curse of Leeches as it transforms doesn't target a player, so it can be attached
        // to a player with hexproof this way.
        // (2021-09-24)

        currentGame.setDaytime(false);
        // Front face: Curse of Leeches {2}{B} Enchantment — Aura Curse. Enchant player.
        // As this permanent transforms into Curse of Leeches, attach it to a player.
        // At the beginning of enchanted player's upkeep, they lose 1 life and you gain 1 life. Daybound.
        // Back face: Leeching Lurker 4/4 Creature — Leech Horror. Lifelink. Nightbound.
        addCard(Zone.HAND, playerA, "Curse of Leeches"); // {2}{B}
        addCard(Zone.BATTLEFIELD, playerA, "Swamp", 3);
        //
        // You have hexproof. (Must still allow non-targeting attach on transform into Curse of Leeches)
        addCard(Zone.BATTLEFIELD, playerB, "Leyline of Sanctity");

        // Cast Curse of Leeches at night targeting playerA (playerB has hexproof); enters as unattached Leeching Lurker.
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Curse of Leeches", playerA);
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);
        runCode("unattached at night", 1, PhaseStep.PRECOMBAT_MAIN, playerA, (info, p, game) -> {
            Permanent lurkerPerm = getPermanent("Leeching Lurker", playerA);
            Assert.assertNull("Leeching Lurker must not be attached", lurkerPerm.getAttachedTo());
        });

        // Switch to day: Leeching Lurker transforms into Curse of Leeches and attaches to playerB despite hexproof.
        setChoice(playerA, playerB.getName());
        setDayNight(1, PhaseStep.POSTCOMBAT_MAIN, true);

        setStrictChooseMode(true);
        setStopAt(2, PhaseStep.PRECOMBAT_MAIN);
        execute();

        assertDayNight(true);
        assertPermanentCount(playerA, "Curse of Leeches", 1);
        assertPermanentCount(playerA, "Leeching Lurker", 0);
        Permanent cursePerm = getPermanent("Curse of Leeches", playerA);
        Assert.assertTrue("Curse of Leeches must be attached to playerB", cursePerm.isAttachedTo(playerB.getId()));
        Assert.assertTrue("playerB attachments must contain Curse of Leeches", playerB.getAttachments().contains(cursePerm.getId()));
        // Turn 2 upkeep of playerB triggered Curse of Leeches
        assertLife(playerB, 20 - 1);
        assertLife(playerA, 20 + 1);
    }
}
