package org.mage.test.cards.rules;

import mage.constants.PhaseStep;
import mage.constants.Zone;
import mage.counters.CounterType;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestPlayerBase;

/**
 * 702.145b
 * Daybound is found on the front faces of some double-faced cards and represents three static abilities.
 * "Daybound" means "If it is night and this permanent is represented by a double-faced card, it enters
 * transformed," "As it becomes night, if this permanent is front face up, transform it," and "This
 * permanent can't transform except due to its daybound ability." See rule 732, "Day and Night."
 *
 * @author JayDi85
 */
public class CastSpellEntersBattlefieldMultiPartTest extends CardTestPlayerBase {

    @Test
    public void test_CastDayboundAtNight_YunaGrandSummoner_EntersWithCounters() {
        // Tavern Ruffian ruling:
        // If you cast a spell with daybound during night, that spell will be front face up (that is,
        // daybound face up) on the stack. However, it will enter the battlefield with its back face up
        // (that is, with its nightbound face up). It won't enter with its daybound face up and then
        // transform.
        // (2021-09-24)

        currentGame.setDaytime(false);
        // Grand Summon — {T}: Add one mana of any color. When you next cast a creature spell this turn,
        // that creature enters with two additional +1/+1 counters on it.
        addCard(Zone.BATTLEFIELD, playerA, "Yuna, Grand Summoner");
        //
        // Front face: Tavern Ruffian {3}{R} 2/5 - Daybound.
        // Back face: Tavern Smasher 6/5 - Nightbound.
        addCard(Zone.HAND, playerA, "Tavern Ruffian"); // {3}{R}
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 3);

        activateManaAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "<i>Grand Summon</i>");
        setChoice(playerA, "Red");
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Tavern Ruffian");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        assertPermanentCount(playerA, "Tavern Smasher", 1);
        assertCounterCount(playerA, "Tavern Smasher", CounterType.P1P1, 2);
        assertPowerToughness(playerA, "Tavern Smasher", 6 + 2, 5 + 2);
    }

    @Test
    public void test_CastDayboundAtNight_BorealOutrider_EntersWithCounter() {
        // Boreal Outrider ruling:
        // A creature affected by Boreal Outrider’s triggered ability will enter with only one additional
        // +1/+1 counter on it, even if you spent more than one snow mana of the appropriate color(s) to
        // cast it.
        // (2021-02-05)

        currentGame.setDaytime(false);
        // Whenever you cast a creature spell, if {S} of any of that spell's colors was spent to cast it,
        // that creature enters with an additional +1/+1 counter on it.
        addCard(Zone.BATTLEFIELD, playerA, "Boreal Outrider");
        //
        // Front face: Tavern Ruffian {3}{R} 2/5 - Daybound.
        // Back face: Tavern Smasher 6/5 - Nightbound.
        addCard(Zone.HAND, playerA, "Tavern Ruffian"); // {3}{R}
        addCard(Zone.BATTLEFIELD, playerA, "Snow-Covered Mountain", 4);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Tavern Ruffian");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        assertPermanentCount(playerA, "Tavern Smasher", 1);
        assertCounterCount(playerA, "Tavern Smasher", CounterType.P1P1, 1);
        assertPowerToughness(playerA, "Tavern Smasher", 6 + 1, 5 + 1);
    }

    @Test
    public void test_CastDayboundAtNight_CommunalBrewing_EntersWithCounters() {
        // Communal Brewing ruling:
        // The value of X is calculated as Communal Brewing's last ability resolves.
        // (2024-07-26)

        currentGame.setDaytime(false);
        // When this enchantment enters, any number of target opponents each draw a card. Put an ingredient
        // counter on this enchantment, then put an ingredient counter on it for each card drawn this way.
        // Whenever you cast a creature spell, that creature enters with X additional +1/+1 counters on it,
        // where X is the number of ingredient counters on this enchantment.
        addCard(Zone.HAND, playerA, "Communal Brewing"); // {2}{G}
        addCard(Zone.BATTLEFIELD, playerA, "Forest", 3);
        //
        // Front face: Tavern Ruffian {3}{R} 2/5 - Daybound.
        // Back face: Tavern Smasher 6/5 - Nightbound.
        addCard(Zone.HAND, playerA, "Tavern Ruffian"); // {3}{R}
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 4);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Communal Brewing");
        addTarget(playerA, playerB); // 1 opponent draws -> 2 ingredient counters total
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Tavern Ruffian");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        assertCounterCount(playerA, "Communal Brewing", CounterType.INGREDIENT, 2);
        assertPermanentCount(playerA, "Tavern Smasher", 1);
        assertCounterCount(playerA, "Tavern Smasher", CounterType.P1P1, 2);
        assertPowerToughness(playerA, "Tavern Smasher", 6 + 2, 5 + 2);
    }

    @Test
    public void test_CastDayboundAtNight_RunadiBehemothCaller_EntersWithCounters() {
        // Tireless Hauler ruling:
        // If you cast a spell with daybound during night, that spell will be front face up (that is,
        // daybound face up) on the stack. However, it will enter the battlefield with its back face up
        // (that is, with its nightbound face up). It won't enter with its daybound face up and then
        // transform.
        // (2021-09-24)

        currentGame.setDaytime(false);
        // Whenever you cast a creature spell with mana value 5 or greater, that creature enters with
        // X additional +1/+1 counters on it, where X is its mana value minus 4.
        addCard(Zone.BATTLEFIELD, playerA, "Runadi, Behemoth Caller");
        //
        // Front face: Tireless Hauler {4}{G} 4/5 - Vigilance. Daybound.
        // Back face: Dire-Strain Brawler 6/6 - Vigilance. Nightbound.
        addCard(Zone.HAND, playerA, "Tireless Hauler"); // {4}{G}, MV 5
        addCard(Zone.BATTLEFIELD, playerA, "Forest", 5);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Tireless Hauler");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        assertPermanentCount(playerA, "Dire-Strain Brawler", 1);
        assertCounterCount(playerA, "Dire-Strain Brawler", CounterType.P1P1, 5 - 4);
        assertPowerToughness(playerA, "Dire-Strain Brawler", 6 + 1, 6 + 1);
    }

    @Test
    public void test_CastDayboundHumanAtNight_TorgalAFineHound_EntersWithCounter() {
        // Tavern Ruffian ruling:
        // If you cast a spell with daybound during night, that spell will be front face up (that is,
        // daybound face up) on the stack. However, it will enter the battlefield with its back face up
        // (that is, with its nightbound face up). It won't enter with its daybound face up and then
        // transform.
        // (2021-09-24)

        currentGame.setDaytime(false);
        // Legendary Creature — Wolf 2/2.
        // Whenever you cast your first Human creature spell each turn, that creature enters with an
        // additional +1/+1 counter on it for each Dog and/or Wolf you control.
        addCard(Zone.BATTLEFIELD, playerA, "Torgal, A Fine Hound");
        //
        // Front face: Tavern Ruffian {3}{R} 2/5 Human Warrior Werewolf - Daybound.
        // Back face: Tavern Smasher 6/5 Werewolf - Nightbound.
        addCard(Zone.HAND, playerA, "Tavern Ruffian"); // {3}{R}
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 4);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Tavern Ruffian");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        assertPermanentCount(playerA, "Tavern Smasher", 1);
        assertCounterCount(playerA, "Tavern Smasher", CounterType.P1P1, 1);
        assertPowerToughness(playerA, "Tavern Smasher", 6 + 1, 5 + 1);
    }

    @Test
    public void test_CastDayboundAtNight_WildgrowthArchaic_EntersWithCounters() {
        // Tovolar, Dire Overlord ruling:
        // If you cast a spell with daybound during night, that spell will be front face up (that is,
        // daybound face up) on the stack. However, it will enter the battlefield with its back face up
        // (that is, with its nightbound face up). It won't enter with its daybound face up and then
        // transform.
        // (2021-09-24)

        currentGame.setDaytime(false);
        // Converge — This creature enters with a +1/+1 counter on it for each color of mana spent to cast it.
        // Whenever you cast a creature spell, that creature enters with X additional +1/+1 counters on it,
        // where X is the number of colors of mana spent to cast it.
        addCard(Zone.HAND, playerA, "Wildgrowth Archaic"); // {2/G}{2/G}
        //
        // Front face: Tovolar, Dire Overlord {1}{R}{G} 3/3 - Daybound.
        // Back face: Tovolar, the Midnight Scourge 4/4 - Nightbound.
        addCard(Zone.HAND, playerA, "Tovolar, Dire Overlord"); // {1}{R}{G}
        addCard(Zone.BATTLEFIELD, playerA, "Forest", 3);
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 1);
        addCard(Zone.BATTLEFIELD, playerA, "Plains", 1);

        activateManaAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Add {G}", 2);
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Wildgrowth Archaic");
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);
        activateManaAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Add {G}", 1);
        activateManaAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Add {R}", 1);
        activateManaAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Add {W}", 1);
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Tovolar, Dire Overlord");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        assertPermanentCount(playerA, "Tovolar, the Midnight Scourge", 1);
        assertCounterCount(playerA, "Tovolar, the Midnight Scourge", CounterType.P1P1, 3);
        assertPowerToughness(playerA, "Tovolar, the Midnight Scourge", 4 + 3, 4 + 3);
    }

    @Test
    public void test_CastDayboundAtNight_SavageSummoning_EntersWithCounter() {
        // Savage Summoning ruling:
        // You don’t choose a creature card when Savage Summoning resolves. Rather, it applies to the
        // next creature card you cast that turn, even if you cast it at a time when you normally could
        // cast a creature and even if you cast it from a zone other than your hand.
        // (2013-07-01)

        currentGame.setDaytime(false);
        // The next creature spell you cast this turn can be cast as though it had flash. That spell can't
        // be countered. That creature enters with an additional +1/+1 counter on it.
        addCard(Zone.HAND, playerA, "Savage Summoning"); // {G}
        addCard(Zone.BATTLEFIELD, playerA, "Forest", 1);
        //
        // Front face: Tavern Ruffian {3}{R} 2/5 - Daybound.
        // Back face: Tavern Smasher 6/5 - Nightbound.
        addCard(Zone.HAND, playerA, "Tavern Ruffian"); // {3}{R}
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 4);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Savage Summoning");
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Tavern Ruffian");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        assertPermanentCount(playerA, "Tavern Smasher", 1);
        assertCounterCount(playerA, "Tavern Smasher", CounterType.P1P1, 1);
        assertPowerToughness(playerA, "Tavern Smasher", 6 + 1, 5 + 1);
    }

    @Test
    public void test_CastDayboundAtNight_CycleOfLife_CanTargetTransformedCreature() {
        // Tavern Ruffian ruling:
        // If you cast a spell with daybound during night, that spell will be front face up (that is,
        // daybound face up) on the stack. However, it will enter the battlefield with its back face up
        // (that is, with its nightbound face up). It won't enter with its daybound face up and then
        // transform.
        // (2021-09-24)

        currentGame.setDaytime(false);
        // Return this enchantment to its owner's hand: Target creature you cast this turn has base power
        // and toughness 0/1 until your next upkeep. At the beginning of your next upkeep, put a +1/+1
        // counter on that creature.
        addCard(Zone.BATTLEFIELD, playerA, "Cycle of Life");
        //
        // Front face: Tavern Ruffian {3}{R} 2/5 - Daybound.
        // Back face: Tavern Smasher 6/5 - Nightbound.
        addCard(Zone.HAND, playerA, "Tavern Ruffian"); // {3}{R}
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 4);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Tavern Ruffian");
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);
        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Return {this} to its owner's hand:", "Tavern Smasher");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        assertHandCount(playerA, "Cycle of Life", 1);
        assertPermanentCount(playerA, "Tavern Smasher", 1);
        assertPowerToughness(playerA, "Tavern Smasher", 0, 1);
    }

    @Test
    public void test_PutDayboundWithoutCastingAtNight_CycleOfLife_CannotTarget() {
        // Cycle of Life ruling:
        // This does not work on creatures which are put onto the battlefield by an effect instead of by
        // being cast.
        // (2004-10-04)

        currentGame.setDaytime(false);
        // Return this enchantment to its owner's hand: Target creature you cast this turn has base power
        // and toughness 0/1 until your next upkeep. At the beginning of your next upkeep, put a +1/+1
        // counter on that creature.
        addCard(Zone.BATTLEFIELD, playerA, "Cycle of Life");
        //
        // Front face: Tavern Ruffian {3}{R} 2/5 - Daybound.
        // Back face: Tavern Smasher 6/5 - Nightbound.
        addCard(Zone.GRAVEYARD, playerA, "Tavern Ruffian");
        //
        // Return target creature card from your graveyard to the battlefield.
        addCard(Zone.HAND, playerA, "Zombify"); // {3}{B}
        addCard(Zone.BATTLEFIELD, playerA, "Swamp", 4);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Zombify", "Tavern Ruffian");
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);
        checkPlayableAbility("cannot target non-cast creature", 1, PhaseStep.PRECOMBAT_MAIN, playerA, "Return {this} to its owner's hand:", false);

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        assertPermanentCount(playerA, "Cycle of Life", 1);
        assertPermanentCount(playerA, "Tavern Smasher", 1);
        assertPowerToughness(playerA, "Tavern Smasher", 6, 5);
    }

    @Test
    public void test_CastBolasPlaneswalker_DarkIntimations_EntersWithAdditionalLoyalty() {
        // Dark Intimations ruling:
        // If two or more Dark Intimations are in your graveyard when you cast a Bolas planeswalker spell,
        // you'll exile each of them and that planeswalker will enter the battlefield with that many
        // additional loyalty counters.
        // (2017-02-09)

        // When you cast a Bolas planeswalker spell, exile this card from your graveyard. That planeswalker
        // enters with an additional loyalty counter on it.
        addCard(Zone.GRAVEYARD, playerA, "Dark Intimations");
        //
        // Legendary Planeswalker — Bolas (Loyalty 7).
        addCard(Zone.HAND, playerA, "Nicol Bolas, God-Pharaoh"); // {4}{U}{B}{R}
        addCard(Zone.BATTLEFIELD, playerA, "Island", 5);
        addCard(Zone.BATTLEFIELD, playerA, "Swamp", 1);
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 1);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Nicol Bolas, God-Pharaoh");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        assertExileCount(playerA, "Dark Intimations", 1);
        assertPermanentCount(playerA, "Nicol Bolas, God-Pharaoh", 1);
        assertCounterCount(playerA, "Nicol Bolas, God-Pharaoh", CounterType.LOYALTY, 7 + 1);
    }
}
