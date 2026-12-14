package org.mage.test.cards.rules;

import mage.abilities.keyword.DeathtouchAbility;
import mage.abilities.keyword.FirstStrikeAbility;
import mage.abilities.keyword.FlyingAbility;
import mage.abilities.keyword.HasteAbility;
import mage.abilities.keyword.LifelinkAbility;
import mage.abilities.keyword.TrampleAbility;
import mage.constants.PhaseStep;
import mage.constants.Zone;
import mage.counters.CounterType;
import org.junit.Assert;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestPlayerBase;

/**
 * 122.6
 * Some spells and abilities refer to counters being put on an object. This refers to putting
 * counters on that object while it’s on the battlefield and also to an object that’s given
 * counters as it enters the battlefield.
 * <p>
 * 122.6a
 * If an object enters the battlefield with counters on it, the effect causing the object to be
 * given counters may specify which player puts those counters on it. If the effect doesn’t
 * specify a player, the object’s controller puts those counters on it.
 * <p>
 * 614.1c
 * Effects that read “[This permanent] enters with . . . ,” “As [this permanent] enters . . . ,”
 * or “[This permanent] enters as . . . “ are replacement effects.
 * <p>
 * 614.5
 * A replacement effect doesn’t invoke itself repeatedly; it gets only one opportunity to affect
 * an event or any modified events that may replace that event.
 * Example: A player controls two permanents, each with an ability that reads “If a creature you
 * control would deal damage to a permanent or player, it deals double that damage to that
 * permanent or player instead.” A creature that normally deals 2 damage will deal 8 damage—not
 * just 4, and not an infinite amount.
 * <p>
 * 616.1
 * If two or more replacement and/or prevention effects are attempting to modify the way an event
 * affects an object or player, the affected object’s controller (or its owner if it has no
 * controller) or the affected player chooses one to apply, following the steps listed below. If
 * two or more players have to make these choices at the same time, choices are made in APNAP
 * order (see rule 101.4).
 *
 * @author JayDi85
 */
public class EnterWithCountersReplacementTest extends CardTestPlayerBase {

    @Test
    public void test_MultipleKinds_IndominusRexAlpha_Double() {
        // Doubling Season ruling:
        // Doubling Season affects permanents that enter with counters.
        // (2024-11-08)

        // As Indominus Rex enters, discard any number of creature cards. It enters with a flying counter on it if a
        // card discarded this way has flying. The same is true for first strike, double strike, deathtouch, hexproof,
        // haste, indestructible, lifelink, menace, reach, trample, and vigilance.
        // When Indominus Rex enters, draw a card for each counter on it.
        addCard(Zone.HAND, playerA, "Indominus Rex, Alpha"); // {1}{U/B}{U/B}{G}{G}, 6/6
        addCard(Zone.BATTLEFIELD, playerA, "Swamp", 2);
        addCard(Zone.BATTLEFIELD, playerA, "Forest", 3);
        //
        // Flying, first strike, haste
        addCard(Zone.HAND, playerA, "Gurmag Swiftwing");
        // If an effect would put one or more counters on a permanent you control, it puts twice that many of those
        // counters on that permanent instead.
        addCard(Zone.BATTLEFIELD, playerA, "Doubling Season");
        addCard(Zone.LIBRARY, playerA, "Plains", 10);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Indominus Rex, Alpha");
        setChoice(playerA, "Gurmag Swiftwing"); // discard for flying, first strike, haste

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertPermanentCount(playerA, "Indominus Rex, Alpha", 1);
        assertCounterCount(playerA, "Indominus Rex, Alpha", CounterType.FLYING, 2);
        assertCounterCount(playerA, "Indominus Rex, Alpha", CounterType.FIRST_STRIKE, 2);
        assertCounterCount(playerA, "Indominus Rex, Alpha", CounterType.HASTE, 2);
        assertAbility(playerA, "Indominus Rex, Alpha", FlyingAbility.getInstance(), true);
        assertAbility(playerA, "Indominus Rex, Alpha", FirstStrikeAbility.getInstance(), true);
        assertAbility(playerA, "Indominus Rex, Alpha", HasteAbility.getInstance(), true);
        assertHandCount(playerA, 2 + 2 + 2); // 2 flying + 2 first strike + 2 haste
    }

    @Test
    public void test_MultipleKinds_IndominusRexAlpha_AddOne() {
        // Winding Constrictor ruling:
        // If you would get counters of multiple kinds at the same time, Winding Constrictor increases the number of
        // each of those kinds of counters by one. The same is true if counters of multiple kinds would be placed on an
        // artifact or creature you control.
        // (2017-02-09)

        // As Indominus Rex enters, discard any number of creature cards. It enters with a flying counter on it if a
        // card discarded this way has flying. The same is true for first strike, double strike, deathtouch, hexproof,
        // haste, indestructible, lifelink, menace, reach, trample, and vigilance.
        // When Indominus Rex enters, draw a card for each counter on it.
        addCard(Zone.HAND, playerA, "Indominus Rex, Alpha"); // {1}{U/B}{U/B}{G}{G}, 6/6
        addCard(Zone.BATTLEFIELD, playerA, "Swamp", 2);
        addCard(Zone.BATTLEFIELD, playerA, "Forest", 3);
        //
        // Flying, first strike, haste
        addCard(Zone.HAND, playerA, "Gurmag Swiftwing");
        // If one or more counters would be put on an artifact or creature you control, that many plus one of each of
        // those kinds of counters are put on that permanent instead.
        addCard(Zone.BATTLEFIELD, playerA, "Winding Constrictor");
        addCard(Zone.LIBRARY, playerA, "Plains", 10);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Indominus Rex, Alpha");
        setChoice(playerA, "Gurmag Swiftwing"); // discard for flying, first strike, haste

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertPermanentCount(playerA, "Indominus Rex, Alpha", 1);
        assertCounterCount(playerA, "Indominus Rex, Alpha", CounterType.FLYING, 2);
        assertCounterCount(playerA, "Indominus Rex, Alpha", CounterType.FIRST_STRIKE, 2);
        assertCounterCount(playerA, "Indominus Rex, Alpha", CounterType.HASTE, 2);
        assertHandCount(playerA, 2 + 2 + 2); // 2 flying + 2 first strike + 2 haste
    }

    @Test
    public void test_MultipleKinds_IndominusRexAlpha_Halve() {
        // As Indominus Rex enters, discard any number of creature cards. It enters with a flying counter on it if a
        // card discarded this way has flying. The same is true for first strike, double strike, deathtouch, hexproof,
        // haste, indestructible, lifelink, menace, reach, trample, and vigilance.
        // When Indominus Rex enters, draw a card for each counter on it.
        addCard(Zone.HAND, playerA, "Indominus Rex, Alpha"); // {1}{U/B}{U/B}{G}{G}, 6/6
        addCard(Zone.BATTLEFIELD, playerA, "Swamp", 2);
        addCard(Zone.BATTLEFIELD, playerA, "Forest", 3);
        //
        // Flying, first strike, haste
        addCard(Zone.HAND, playerA, "Gurmag Swiftwing");
        // If an opponent would put one or more counters on a permanent or player, they put half that many of each of
        // those kinds of counters on that permanent or player instead, rounded down.
        addCard(Zone.BATTLEFIELD, playerB, "Vorinclex, Monstrous Raider");
        addCard(Zone.LIBRARY, playerA, "Plains", 10);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Indominus Rex, Alpha");
        setChoice(playerA, "Gurmag Swiftwing"); // discard for flying, first strike, haste

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertPermanentCount(playerA, "Indominus Rex, Alpha", 1);
        assertCounterCount(playerA, "Indominus Rex, Alpha", CounterType.FLYING, 0);
        assertCounterCount(playerA, "Indominus Rex, Alpha", CounterType.FIRST_STRIKE, 0);
        assertCounterCount(playerA, "Indominus Rex, Alpha", CounterType.HASTE, 0);
        assertHandCount(playerA, 0);
    }

    @Test
    public void test_MultipleKinds_IndominusRexAlpha_Additional() {
        // Winding Constrictor ruling:
        // If you would get counters of multiple kinds at the same time, Winding Constrictor increases the number of
        // each of those kinds of counters by one. The same is true if counters of multiple kinds would be placed on an
        // artifact or creature you control.
        // (2017-02-09)

        // As Indominus Rex enters, discard any number of creature cards. It enters with a flying counter on it if a
        // card discarded this way has flying. The same is true for first strike, double strike, deathtouch, hexproof,
        // haste, indestructible, lifelink, menace, reach, trample, and vigilance.
        // When Indominus Rex enters, draw a card for each counter on it.
        addCard(Zone.HAND, playerA, "Indominus Rex, Alpha"); // {1}{U/B}{U/B}{G}{G}, 6/6 Dinosaur Mutant
        addCard(Zone.BATTLEFIELD, playerA, "Swamp", 2);
        addCard(Zone.BATTLEFIELD, playerA, "Forest", 3);
        //
        // Flying, first strike, haste
        addCard(Zone.HAND, playerA, "Gurmag Swiftwing");
        // If one or more counters would be put on an artifact or creature you control, that many plus one of each of
        // those kinds of counters are put on that permanent instead.
        addCard(Zone.BATTLEFIELD, playerA, "Winding Constrictor");
        // Each other non-Human creature you control enters with an additional +1/+1 counter on it.
        addCard(Zone.BATTLEFIELD, playerA, "Grumgully, the Generous");
        addCard(Zone.LIBRARY, playerA, "Plains", 10);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Indominus Rex, Alpha");
        setChoice(playerA, "Grumgully, the Generous"); // apply Grumgully before Indominus Rex
        setChoice(playerA, "Gurmag Swiftwing"); // discard for flying, first strike, haste

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertPermanentCount(playerA, "Indominus Rex, Alpha", 1);
        assertCounterCount(playerA, "Indominus Rex, Alpha", CounterType.P1P1, 2);
        assertCounterCount(playerA, "Indominus Rex, Alpha", CounterType.FLYING, 2);
        assertCounterCount(playerA, "Indominus Rex, Alpha", CounterType.FIRST_STRIKE, 2);
        assertCounterCount(playerA, "Indominus Rex, Alpha", CounterType.HASTE, 2);
        assertPowerToughness(playerA, "Indominus Rex, Alpha", 6 + 2, 6 + 2);
        assertHandCount(playerA, 2 + 2 + 2 + 2); // 2 +1/+1 + 2 flying + 2 first strike + 2 haste
    }

    @Test
    public void test_MultipleKinds_IndominusRexAlpha_Duplicate() {
        // Indominus Rex, Alpha ruling:
        // Indominus Rex's first ability will give it only one of each kind of counter, even if you discard more than
        // one creature card with the relevant ability.
        // (2023-11-10)

        // As Indominus Rex enters, discard any number of creature cards. It enters with a flying counter on it if a
        // card discarded this way has flying. The same is true for first strike, double strike, deathtouch, hexproof,
        // haste, indestructible, lifelink, menace, reach, trample, and vigilance.
        // When Indominus Rex enters, draw a card for each counter on it.
        addCard(Zone.HAND, playerA, "Indominus Rex, Alpha"); // {1}{U/B}{U/B}{G}{G}, 6/6
        addCard(Zone.BATTLEFIELD, playerA, "Swamp", 2);
        addCard(Zone.BATTLEFIELD, playerA, "Forest", 3);
        //
        // Flying, first strike, haste
        addCard(Zone.HAND, playerA, "Gurmag Swiftwing");
        // Flying
        addCard(Zone.HAND, playerA, "Storm Crow");
        // If an effect would put one or more counters on a permanent you control, it puts twice that many of those
        // counters on that permanent instead.
        addCard(Zone.BATTLEFIELD, playerA, "Doubling Season");
        addCard(Zone.LIBRARY, playerA, "Plains", 10);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Indominus Rex, Alpha");
        setChoice(playerA, "Gurmag Swiftwing^Storm Crow"); // discard two flyers

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertPermanentCount(playerA, "Indominus Rex, Alpha", 1);
        assertCounterCount(playerA, "Indominus Rex, Alpha", CounterType.FLYING, 2);
        assertCounterCount(playerA, "Indominus Rex, Alpha", CounterType.FIRST_STRIKE, 2);
        assertCounterCount(playerA, "Indominus Rex, Alpha", CounterType.HASTE, 2);
        assertHandCount(playerA, 2 + 2 + 2); // 2 flying + 2 first strike + 2 haste
    }

    @Test
    public void test_MultipleKinds_AgentsToolkit_Double() {
        // This artifact enters with a +1/+1 counter, a flying counter, a deathtouch counter, and a shield counter on it.
        addCard(Zone.HAND, playerA, "Agent's Toolkit"); // {1}{G}{U}
        addCard(Zone.BATTLEFIELD, playerA, "Forest", 2);
        addCard(Zone.BATTLEFIELD, playerA, "Island", 1);
        //
        // If an effect would put one or more counters on a permanent you control, it puts twice that many of those
        // counters on that permanent instead.
        addCard(Zone.BATTLEFIELD, playerA, "Doubling Season");

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Agent's Toolkit");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertPermanentCount(playerA, "Agent's Toolkit", 1);
        assertCounterCount(playerA, "Agent's Toolkit", CounterType.P1P1, 2);
        assertCounterCount(playerA, "Agent's Toolkit", CounterType.FLYING, 2);
        assertCounterCount(playerA, "Agent's Toolkit", CounterType.DEATHTOUCH, 2);
        assertCounterCount(playerA, "Agent's Toolkit", CounterType.SHIELD, 2);
    }

    @Test
    public void test_MultipleKinds_AgentsToolkit_AddOne() {
        // Winding Constrictor ruling:
        // If you would get counters of multiple kinds at the same time, Winding Constrictor increases the number of
        // each of those kinds of counters by one. The same is true if counters of multiple kinds would be placed on an
        // artifact or creature you control.
        // (2017-02-09)

        // This artifact enters with a +1/+1 counter, a flying counter, a deathtouch counter, and a shield counter on it.
        addCard(Zone.HAND, playerA, "Agent's Toolkit"); // {1}{G}{U}
        addCard(Zone.BATTLEFIELD, playerA, "Forest", 2);
        addCard(Zone.BATTLEFIELD, playerA, "Island", 1);
        //
        // If one or more counters would be put on an artifact or creature you control, that many plus one of each of
        // those kinds of counters are put on that permanent instead.
        addCard(Zone.BATTLEFIELD, playerA, "Winding Constrictor");

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Agent's Toolkit");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertPermanentCount(playerA, "Agent's Toolkit", 1);
        assertCounterCount(playerA, "Agent's Toolkit", CounterType.P1P1, 2);
        assertCounterCount(playerA, "Agent's Toolkit", CounterType.FLYING, 2);
        assertCounterCount(playerA, "Agent's Toolkit", CounterType.DEATHTOUCH, 2);
        assertCounterCount(playerA, "Agent's Toolkit", CounterType.SHIELD, 2);
        assertAbility(playerA, "Agent's Toolkit", FlyingAbility.getInstance(), true);
        assertAbility(playerA, "Agent's Toolkit", DeathtouchAbility.getInstance(), true);
    }

    @Test
    public void test_MultipleKinds_DustAnimus() {
        // If you control five or more untapped lands, this creature enters with two +1/+1 counters and a lifelink
        // counter on it.
        addCard(Zone.HAND, playerA, "Dust Animus"); // {1}{W}, 2/3
        addCard(Zone.BATTLEFIELD, playerA, "Plains", 2 + 5); // {1}{W} + 5 untapped lands for condition
        //
        // If an effect would put one or more counters on a permanent you control, it puts twice that many of those
        // counters on that permanent instead.
        addCard(Zone.BATTLEFIELD, playerA, "Doubling Season");

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Dust Animus");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertPermanentCount(playerA, "Dust Animus", 1);
        assertCounterCount(playerA, "Dust Animus", CounterType.P1P1, 4);
        assertCounterCount(playerA, "Dust Animus", CounterType.LIFELINK, 2);
        assertPowerToughness(playerA, "Dust Animus", 2 + 4, 3 + 4);
        assertAbility(playerA, "Dust Animus", LifelinkAbility.getInstance(), true);
    }

    @Test
    public void test_MultipleKinds_DustAnimus_OrderAddFirst() {
        // If you control five or more untapped lands, this creature enters with two +1/+1 counters and a lifelink
        // counter on it.
        addCard(Zone.HAND, playerA, "Dust Animus"); // {1}{W}, 2/3
        addCard(Zone.BATTLEFIELD, playerA, "Plains", 2 + 5); // {1}{W} + 5 untapped lands for condition
        //
        // If one or more counters would be put on an artifact or creature you control, that many plus one of each of
        // those kinds of counters are put on that permanent instead.
        addCard(Zone.BATTLEFIELD, playerA, "Winding Constrictor");
        // If an opponent would put one or more counters on a permanent or player, they put half that many of each of
        // those kinds of counters on that permanent or player instead, rounded down.
        addCard(Zone.BATTLEFIELD, playerB, "Vorinclex, Monstrous Raider");

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Dust Animus");
        setChoice(playerA, "Winding Constrictor"); // apply Winding Constrictor before Vorinclex for all kinds

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertPermanentCount(playerA, "Dust Animus", 1);
        // (2 + 1) / 2 = 1 +1/+1 counter; (1 + 1) / 2 = 1 lifelink counter
        assertCounterCount(playerA, "Dust Animus", CounterType.P1P1, 1);
        assertCounterCount(playerA, "Dust Animus", CounterType.LIFELINK, 1);
        assertPowerToughness(playerA, "Dust Animus", 2 + 1, 3 + 1);
        assertAbility(playerA, "Dust Animus", LifelinkAbility.getInstance(), true);
    }

    @Test
    public void test_MultipleKinds_DustAnimus_OrderHalveFirst() {
        // If you control five or more untapped lands, this creature enters with two +1/+1 counters and a lifelink
        // counter on it.
        addCard(Zone.HAND, playerA, "Dust Animus"); // {1}{W}, 2/3
        addCard(Zone.BATTLEFIELD, playerA, "Plains", 2 + 5); // {1}{W} + 5 untapped lands for condition
        //
        // If one or more counters would be put on an artifact or creature you control, that many plus one of each of
        // those kinds of counters are put on that permanent instead.
        addCard(Zone.BATTLEFIELD, playerA, "Winding Constrictor");
        // If an opponent would put one or more counters on a permanent or player, they put half that many of each of
        // those kinds of counters on that permanent or player instead, rounded down.
        addCard(Zone.BATTLEFIELD, playerB, "Vorinclex, Monstrous Raider");

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Dust Animus");
        setChoice(playerA, "Vorinclex, Monstrous Raider"); // apply Vorinclex before Winding Constrictor for all kinds

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertPermanentCount(playerA, "Dust Animus", 1);
        // (2 / 2) + 1 = 2 +1/+1 counters; floor(1 / 2) = 0 lifelink counters (gone before Constrictor)
        assertCounterCount(playerA, "Dust Animus", CounterType.P1P1, 2);
        assertCounterCount(playerA, "Dust Animus", CounterType.LIFELINK, 0);
        assertPowerToughness(playerA, "Dust Animus", 2 + 2, 3 + 2);
        assertAbility(playerA, "Dust Animus", LifelinkAbility.getInstance(), false);
    }

    @Test
    public void test_MultipleKinds_Voidpouncer() {
        // Kicker {2}{C}
        // If this creature was kicked, it enters with two +1/+1 counters and a trample counter on it and with haste.
        addCard(Zone.HAND, playerA, "Voidpouncer"); // {1}{R} + kicker {2}{C}, 3/1
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 1);
        addCard(Zone.BATTLEFIELD, playerA, "Wastes", 4);
        //
        // If an effect would put one or more counters on a permanent you control, it puts twice that many of those
        // counters on that permanent instead.
        addCard(Zone.BATTLEFIELD, playerA, "Doubling Season");

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Voidpouncer");
        setChoice(playerA, true); // pay kicker {2}{C}

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertPermanentCount(playerA, "Voidpouncer", 1);
        assertCounterCount(playerA, "Voidpouncer", CounterType.P1P1, 4);
        assertCounterCount(playerA, "Voidpouncer", CounterType.TRAMPLE, 2);
        assertPowerToughness(playerA, "Voidpouncer", 3 + 4, 1 + 4);
        assertAbility(playerA, "Voidpouncer", TrampleAbility.getInstance(), true);
        assertAbility(playerA, "Voidpouncer", HasteAbility.getInstance(), true);
    }

    @Test
    public void test_MultipleKinds_DapperShieldmate() {
        // This creature enters with a shield counter on it.
        addCard(Zone.HAND, playerA, "Dapper Shieldmate"); // {3}{W}, 2/2 Human Soldier
        addCard(Zone.BATTLEFIELD, playerA, "Plains", 1);
        addCard(Zone.BATTLEFIELD, playerA, "Wastes", 3);
        //
        // As this creature enters, choose a creature type.
        // Each other creature you control of the chosen type enters with an additional +1/+1 counter on it.
        addCard(Zone.HAND, playerA, "Metallic Mimic"); // {2}, 2/1
        addCard(Zone.BATTLEFIELD, playerA, "Wastes", 2);
        // If an effect would put one or more counters on a permanent you control, it puts twice that many of those
        // counters on that permanent instead.
        addCard(Zone.BATTLEFIELD, playerA, "Doubling Season");

        activateManaAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Add {C}", 2); // pay Metallic Mimic
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Metallic Mimic", true);
        setChoice(playerA, "Human"); // choose creature type

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Dapper Shieldmate");
        setChoice(playerA, "Metallic Mimic"); // replacement order

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertPermanentCount(playerA, "Dapper Shieldmate", 1);
        assertCounterCount(playerA, "Dapper Shieldmate", CounterType.SHIELD, 2);
        assertCounterCount(playerA, "Dapper Shieldmate", CounterType.P1P1, 2);
    }

    @Test
    public void test_MultipleKinds_BlueLoyalRaptor() {
        // For each kind of counter on Blue, Loyal Raptor, each other Dinosaur you control enters with a counter of that
        // kind on it.
        addCard(Zone.BATTLEFIELD, playerA, "Blue, Loyal Raptor");
        //
        // Put a +1/+1 counter on target creature and untap it.
        addCard(Zone.HAND, playerA, "Burst of Strength"); // {G}
        addCard(Zone.BATTLEFIELD, playerA, "Forest", 1);
        // Cycling {2}{U}
        // When you cycle this card, put a flying counter on target creature you control.
        addCard(Zone.HAND, playerA, "Avian Oddity");
        addCard(Zone.BATTLEFIELD, playerA, "Island", 1);
        addCard(Zone.BATTLEFIELD, playerA, "Wastes", 2);
        // Dinosaur 6/6
        addCard(Zone.HAND, playerA, "Colossal Dreadmaw"); // {4}{G}{G}
        addCard(Zone.BATTLEFIELD, playerA, "Forest", 2);
        addCard(Zone.BATTLEFIELD, playerA, "Wastes", 4);
        // If an effect would put one or more counters on a permanent you control, it puts twice that many of those
        // counters on that permanent instead.
        addCard(Zone.BATTLEFIELD, playerA, "Doubling Season");
        addCard(Zone.LIBRARY, playerA, "Plains", 5);

        activateManaAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Add {G}", 1); // pay Burst of Strength
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Burst of Strength", "Blue, Loyal Raptor", true);

        activateManaAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Add {U}", 1); // pay Cycling {2}{U}
        activateManaAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Add {C}", 2);
        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Cycling");
        addTarget(playerA, "Blue, Loyal Raptor"); // target for flying counter trigger
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Colossal Dreadmaw");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertPermanentCount(playerA, "Colossal Dreadmaw", 1);
        assertCounterCount(playerA, "Colossal Dreadmaw", CounterType.P1P1, 2);
        assertCounterCount(playerA, "Colossal Dreadmaw", CounterType.FLYING, 2);
        assertPowerToughness(playerA, "Colossal Dreadmaw", 6 + 2, 6 + 2);
        assertAbility(playerA, "Colossal Dreadmaw", FlyingAbility.getInstance(), true);
    }

    @Test
    public void test_SameKind_HangarbackWalker_AddOne() {
        // Hardened Scales ruling:
        // If a creature you control would enter the battlefield with a number of +1/+1 counters on it, it enters with
        // that many plus one instead.
        // (2023-09-01)

        // This creature enters with X +1/+1 counters on it.
        addCard(Zone.HAND, playerA, "Hangarback Walker"); // {X}{X}, 0/0 Construct
        addCard(Zone.BATTLEFIELD, playerA, "Wastes", 2);
        //
        // As this creature enters, choose a creature type.
        // Each other creature you control of the chosen type enters with an additional +1/+1 counter on it.
        addCard(Zone.HAND, playerA, "Metallic Mimic"); // {2}, 2/1
        addCard(Zone.BATTLEFIELD, playerA, "Wastes", 2);
        // If one or more +1/+1 counters would be put on a creature you control, that many plus one +1/+1 counters are
        // put on it instead.
        addCard(Zone.BATTLEFIELD, playerA, "Hardened Scales");

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Metallic Mimic", true);
        setChoice(playerA, "Construct"); // choose creature type

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Hangarback Walker");
        setChoice(playerA, "X=1"); // enter with 1 counter
        setChoice(playerA, "Hangarback Walker"); // replacement order

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertPermanentCount(playerA, "Hangarback Walker", 1);
        assertCounterCount(playerA, "Hangarback Walker", CounterType.P1P1, 1 + 1 + 1); // X=1 + Mimic + Hardened Scales once
        assertPowerToughness(playerA, "Hangarback Walker", 3, 3);
    }

    @Test
    public void test_SameKind_HangarbackWalker_Double() {
        // Doubling Season ruling:
        // Doubling Season affects permanents that enter with counters.
        // (2024-11-08)

        // This creature enters with X +1/+1 counters on it.
        addCard(Zone.HAND, playerA, "Hangarback Walker"); // {X}{X}, 0/0 Construct
        addCard(Zone.BATTLEFIELD, playerA, "Wastes", 2);
        //
        // As this creature enters, choose a creature type.
        // Each other creature you control of the chosen type enters with an additional +1/+1 counter on it.
        addCard(Zone.HAND, playerA, "Metallic Mimic"); // {2}, 2/1
        addCard(Zone.BATTLEFIELD, playerA, "Wastes", 2);
        // If an effect would put one or more counters on a permanent you control, it puts twice that many of those
        // counters on that permanent instead.
        addCard(Zone.BATTLEFIELD, playerA, "Doubling Season");

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Metallic Mimic", true);
        setChoice(playerA, "Construct"); // choose creature type

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Hangarback Walker");
        setChoice(playerA, "X=1"); // enter with 1 counter
        setChoice(playerA, "Hangarback Walker"); // replacement order

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertPermanentCount(playerA, "Hangarback Walker", 1);
        assertCounterCount(playerA, "Hangarback Walker", CounterType.P1P1, (1 + 1) * 2); // (X=1 + Mimic) * 2
        assertPowerToughness(playerA, "Hangarback Walker", 4, 4);
    }

    @Test
    public void test_SameKind_BlueLoyalRaptor() {
        // For each kind of counter on Blue, Loyal Raptor, each other Dinosaur you control enters with a counter of that
        // kind on it.
        addCard(Zone.BATTLEFIELD, playerA, "Blue, Loyal Raptor");
        //
        // Put a +1/+1 counter on target creature and untap it.
        addCard(Zone.HAND, playerA, "Burst of Strength"); // {G}
        addCard(Zone.BATTLEFIELD, playerA, "Forest", 1);
        // Dinosaur 6/6
        addCard(Zone.HAND, playerA, "Colossal Dreadmaw"); // {4}{G}{G}
        addCard(Zone.BATTLEFIELD, playerA, "Forest", 2);
        addCard(Zone.BATTLEFIELD, playerA, "Wastes", 4);
        // Each other non-Human creature you control enters with an additional +1/+1 counter on it.
        addCard(Zone.BATTLEFIELD, playerA, "Grumgully, the Generous");
        // If one or more +1/+1 counters would be put on a creature you control, that many plus one +1/+1 counters are
        // put on it instead.
        addCard(Zone.BATTLEFIELD, playerA, "Hardened Scales");

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Burst of Strength", "Blue, Loyal Raptor", true);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Colossal Dreadmaw");
        setChoice(playerA, "Blue, Loyal Raptor"); // replacement order

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertPermanentCount(playerA, "Colossal Dreadmaw", 1);
        assertCounterCount(playerA, "Colossal Dreadmaw", CounterType.P1P1, 1 + 1 + 1); // Blue + Grumgully + Hardened Scales once
        assertPowerToughness(playerA, "Colossal Dreadmaw", 6 + 3, 6 + 3);
    }

    @Test
    public void test_SameKind_ArcboundSlasher() {
        // Modular 4 (This creature enters with four +1/+1 counters on it.)
        // Riot (This creature enters with your choice of an additional +1/+1 counter or haste.)
        addCard(Zone.HAND, playerA, "Arcbound Slasher"); // {4}{R}, 0/0
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 1);
        addCard(Zone.BATTLEFIELD, playerA, "Wastes", 4);
        //
        // If an effect would put one or more counters on a permanent you control, it puts twice that many of those
        // counters on that permanent instead.
        addCard(Zone.BATTLEFIELD, playerA, "Doubling Season");

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Arcbound Slasher");
        setChoice(playerA, "Arcbound Slasher*four +1/+1 counters"); // apply Modular before Riot
        setChoice(playerA, true); // Riot: choose +1/+1 counter

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertPermanentCount(playerA, "Arcbound Slasher", 1);
        assertCounterCount(playerA, "Arcbound Slasher", CounterType.P1P1, (4 + 1) * 2); // (Modular + Riot) * 2
        assertPowerToughness(playerA, "Arcbound Slasher", 10, 10);
    }

    @Test
    public void test_SameKind_Anavolver() {
        // Kicker {1}{U} and/or {B}
        // If Anavolver was kicked with its {1}{U} kicker, it enters with two +1/+1 counters on it and with flying.
        // If Anavolver was kicked with its {B} kicker, it enters with a +1/+1 counter on it and with
        // "Pay 3 life: Regenerate this creature."
        addCard(Zone.HAND, playerA, "Anavolver"); // {3}{G} + kickers {1}{U} and {B}, 3/3
        addCard(Zone.BATTLEFIELD, playerA, "Forest", 1);
        addCard(Zone.BATTLEFIELD, playerA, "Island", 1);
        addCard(Zone.BATTLEFIELD, playerA, "Swamp", 1);
        addCard(Zone.BATTLEFIELD, playerA, "Wastes", 4);
        //
        // If an effect would put one or more counters on a permanent you control, it puts twice that many of those
        // counters on that permanent instead.
        addCard(Zone.BATTLEFIELD, playerA, "Doubling Season");

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Anavolver");
        setChoice(playerA, true); // pay kicker {1}{U}
        setChoice(playerA, true); // pay kicker {B}
        setChoice(playerA, "Anavolver*{1}{U} kicker"); // replacement order

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertPermanentCount(playerA, "Anavolver", 1);
        assertCounterCount(playerA, "Anavolver", CounterType.P1P1, (2 + 1) * 2); // (blue kicker + black kicker) * 2
        assertPowerToughness(playerA, "Anavolver", 3 + 6, 3 + 6);
        assertAbility(playerA, "Anavolver", FlyingAbility.getInstance(), true);
    }

    @Test
    public void test_SameKind_SparkDouble() {
        // Pir, Imaginative Rascal ruling:
        // If a permanent your team controls would enter the battlefield with one or more counters of any kind on it,
        // it enters with that many plus one instead.
        // (2018-06-08)

        // You may have Spark Double enter as a copy of a creature or planeswalker you control, except it enters with
        // an additional +1/+1 counter on it if it's a creature, it enters with an additional loyalty counter on it
        // if it's a planeswalker, and it isn't legendary if that permanent is legendary.
        addCard(Zone.HAND, playerA, "Spark Double"); // {3}{U}
        addCard(Zone.BATTLEFIELD, playerA, "Island", 1);
        addCard(Zone.BATTLEFIELD, playerA, "Wastes", 3);
        //
        // Legendary Planeswalker — Ajani, starting loyalty 5
        addCard(Zone.BATTLEFIELD, playerA, "Ajani, the Greathearted");
        // If one or more counters would be put on a permanent your team controls, that many plus one of each of those
        // kinds of counters are put on that permanent instead.
        addCard(Zone.BATTLEFIELD, playerA, "Pir, Imaginative Rascal");

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Spark Double");
        setChoice(playerA, true); // enter as a copy
        setChoice(playerA, "Ajani, the Greathearted"); // planeswalker to copy

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        // Both original Ajani (5 loyalty) and nonlegendary copy (5 starting + 1 Spark Double + 1 Pir = 7 loyalty)
        assertPermanentCount(playerA, "Ajani, the Greathearted", 2);
        int copyLoyalty = currentGame.getBattlefield().getAllActivePermanents(playerA.getId())
                .stream()
                .filter(p -> p.getName().equals("Ajani, the Greathearted") && !p.isLegendary(currentGame))
                .mapToInt(p -> p.getCounters(currentGame).getCount(CounterType.LOYALTY))
                .findFirst()
                .orElse(-1);
        Assert.assertEquals("Spark Double copy of Ajani must enter with 5 + 1 + 1 = 7 loyalty counters", 5 + 1 + 1, copyLoyalty);
    }

    @Test
    public void test_SameKind_MasterBiomancer() {
        // Master Biomancer ruling:
        // To determine how many additional +1/+1 counters a creature enters with, use Master Biomancer's power as that
        // creature is entering.
        // (2013-01-24)

        // Each other creature you control enters with a number of additional +1/+1 counters on it equal to this
        // creature's power and as a Mutant in addition to its other types.
        addCard(Zone.BATTLEFIELD, playerA, "Master Biomancer"); // 2/4
        //
        addCard(Zone.HAND, playerA, "Grizzly Bears"); // {1}{G}, bear 2/2
        addCard(Zone.BATTLEFIELD, playerA, "Forest", 1);
        addCard(Zone.BATTLEFIELD, playerA, "Wastes", 1);
        // Each other non-Human creature you control enters with an additional +1/+1 counter on it.
        addCard(Zone.BATTLEFIELD, playerA, "Grumgully, the Generous");
        // If one or more +1/+1 counters would be put on a creature you control, that many plus one +1/+1 counters are
        // put on it instead.
        addCard(Zone.BATTLEFIELD, playerA, "Hardened Scales");

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Grizzly Bears");
        setChoice(playerA, "Master Biomancer"); // replacement order

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertPermanentCount(playerA, "Grizzly Bears", 1);
        assertCounterCount(playerA, "Grizzly Bears", CounterType.P1P1, 2 + 1 + 1); // Biomancer + Grumgully + Hardened Scales once
        assertPowerToughness(playerA, "Grizzly Bears", 2 + 4, 2 + 4);
    }

    @Test
    public void test_SameKind_GracefulRestoration() {
        // Choose one — Return target creature card from your graveyard to the battlefield with an additional +1/+1
        // counter on it.
        addCard(Zone.HAND, playerA, "Graceful Restoration"); // {3}{W}{B}
        addCard(Zone.BATTLEFIELD, playerA, "Plains", 1);
        addCard(Zone.BATTLEFIELD, playerA, "Swamp", 1);
        addCard(Zone.BATTLEFIELD, playerA, "Wastes", 3);
        //
        addCard(Zone.GRAVEYARD, playerA, "Grizzly Bears"); // bear 2/2
        // Each other non-Human creature you control enters with an additional +1/+1 counter on it.
        addCard(Zone.BATTLEFIELD, playerA, "Grumgully, the Generous");
        // If one or more +1/+1 counters would be put on a creature you control, that many plus one +1/+1 counters are
        // put on it instead.
        addCard(Zone.BATTLEFIELD, playerA, "Hardened Scales");

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Graceful Restoration");
        setModeChoice(playerA, "1"); // return creature with +1/+1 counter
        addTarget(playerA, "Grizzly Bears"); // creature to return

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertPermanentCount(playerA, "Grizzly Bears", 1);
        assertCounterCount(playerA, "Grizzly Bears", CounterType.P1P1, 1 + 1 + 1); // Restoration + Grumgully + Hardened Scales once
        assertPowerToughness(playerA, "Grizzly Bears", 2 + 3, 2 + 3);
    }

    @Test
    public void test_SameKind_HydroidKrasis() {
        // Loading Zone ruling:
        // If a creature, Spacecraft, or Planet you control would enter the battlefield with a number of counters on it,
        // it enters with twice that many instead.
        // (2025-07-25)

        // When you cast this spell, you gain half X life and draw half X cards. Round down each time.
        // This creature enters with X +1/+1 counters on it.
        addCard(Zone.HAND, playerA, "Hydroid Krasis"); // {X}{G}{U}, 0/0
        addCard(Zone.BATTLEFIELD, playerA, "Forest", 1);
        addCard(Zone.BATTLEFIELD, playerA, "Island", 1);
        addCard(Zone.BATTLEFIELD, playerA, "Wastes", 4);
        //
        // Whenever you cast a creature spell with mana value 5 or greater, that creature enters with X additional
        // +1/+1 counters on it, where X is its mana value minus 4.
        addCard(Zone.BATTLEFIELD, playerA, "Runadi, Behemoth Caller");
        // If one or more counters would be put on a creature, Spacecraft, or Planet you control, twice that many of
        // each of those kinds of counters are put on it instead.
        addCard(Zone.BATTLEFIELD, playerA, "Loading Zone");
        addCard(Zone.LIBRARY, playerA, "Plains", 10);

        activateManaAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Add {G}", 1);
        activateManaAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Add {U}", 1);
        activateManaAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Add {C}", 4);
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Hydroid Krasis");
        setChoice(playerA, "X=4"); // MV 6 -> Runadi adds 6 - 4 = 2 additional +1/+1 counters
        setChoice(playerA, "When you cast this spell"); // order cast triggers: Hydroid Krasis vs Runadi
        setChoice(playerA, "Hydroid Krasis"); // replacement order: Krasis vs Runadi

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertPermanentCount(playerA, "Hydroid Krasis", 1);
        assertCounterCount(playerA, "Hydroid Krasis", CounterType.P1P1, (4 + 2) * 2); // (4 + 2) doubled by Loading Zone
        assertPowerToughness(playerA, "Hydroid Krasis", 12, 12);
        assertLife(playerA, 20 + 2);
        assertHandCount(playerA, 2);
    }

    @Test
    public void test_TwoPlayers_FlameWreathedPhoenix_AddOne() {
        // Flame-Wreathed Phoenix ruling:
        // For effects that check which player put counters on the entering creature, the player chosen to pay tribute
        // puts those counters on it, not the creature’s controller.
        // (2017-04-18)

        // Tribute 2 (As this creature enters, an opponent of your choice may put two +1/+1 counters on it.)
        addCard(Zone.HAND, playerA, "Flame-Wreathed Phoenix"); // {2}{R}{R}, 3/3
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 2);
        addCard(Zone.BATTLEFIELD, playerA, "Wastes", 2);
        //
        // Each other non-Human creature you control enters with an additional +1/+1 counter on it.
        addCard(Zone.BATTLEFIELD, playerA, "Grumgully, the Generous");
        // If one or more +1/+1 counters would be put on a creature you control, that many plus one +1/+1 counters are
        // put on it instead.
        addCard(Zone.BATTLEFIELD, playerA, "Hardened Scales");

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Flame-Wreathed Phoenix");
        setChoice(playerA, "Flame-Wreathed Phoenix"); // replacement order
        setChoice(playerB, true); // pay tribute 2

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertPermanentCount(playerA, "Flame-Wreathed Phoenix", 1);
        assertCounterCount(playerA, "Flame-Wreathed Phoenix", CounterType.P1P1, 2 + 1 + 1); // tribute + Grumgully + Hardened Scales once
        assertPowerToughness(playerA, "Flame-Wreathed Phoenix", 3 + 4, 3 + 4);
    }

    @Test
    public void test_TwoPlayers_FlameWreathedPhoenix_Double() {
        // Flame-Wreathed Phoenix ruling:
        // For effects that check which player put counters on the entering creature, the player chosen to pay tribute
        // puts those counters on it, not the creature’s controller.
        // (2017-04-18)

        // Tribute 2 (As this creature enters, an opponent of your choice may put two +1/+1 counters on it.)
        addCard(Zone.HAND, playerA, "Flame-Wreathed Phoenix"); // {2}{R}{R}, 3/3
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 2);
        addCard(Zone.BATTLEFIELD, playerA, "Wastes", 2);
        //
        // Each other non-Human creature you control enters with an additional +1/+1 counter on it.
        addCard(Zone.BATTLEFIELD, playerA, "Grumgully, the Generous");
        // If an effect would put one or more counters on a permanent you control, it puts twice that many of those
        // counters on that permanent instead.
        addCard(Zone.BATTLEFIELD, playerA, "Doubling Season");

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Flame-Wreathed Phoenix");
        setChoice(playerA, "Flame-Wreathed Phoenix"); // replacement order
        setChoice(playerB, true); // pay tribute 2

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertPermanentCount(playerA, "Flame-Wreathed Phoenix", 1);
        assertCounterCount(playerA, "Flame-Wreathed Phoenix", CounterType.P1P1, (2 + 1) * 2); // (tribute + Grumgully) * 2
        assertPowerToughness(playerA, "Flame-Wreathed Phoenix", 3 + 6, 3 + 6);
    }

    @Test
    public void test_TwoPlayers_FlameWreathedPhoenix_HalveAndDouble() {
        // Flame-Wreathed Phoenix ruling:
        // For effects that check which player put counters on the entering creature, the player chosen to pay tribute
        // puts those counters on it, not the creature’s controller.
        // (2017-04-18)
        //
        // Vorinclex, Monstrous Raider ruling:
        // Unlike many similar effects, Vorinclex cares deeply about who is putting the counters on the permanent or
        // player to determine which of its two last abilities applies.
        // (2021-02-05)

        // Tribute 2 (As this creature enters, an opponent of your choice may put two +1/+1 counters on it.)
        addCard(Zone.HAND, playerA, "Flame-Wreathed Phoenix"); // {2}{R}{R}, 3/3
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 2);
        addCard(Zone.BATTLEFIELD, playerA, "Wastes", 2);
        //
        // Each other non-Human creature you control enters with an additional +1/+1 counter on it.
        addCard(Zone.BATTLEFIELD, playerA, "Grumgully, the Generous");
        // If you would put one or more counters on a permanent or player, put twice that many of each of those kinds
        // of counters on that permanent or player instead.
        // If an opponent would put one or more counters on a permanent or player, they put half that many of each of
        // those kinds of counters on that permanent or player instead, rounded down.
        addCard(Zone.BATTLEFIELD, playerA, "Vorinclex, Monstrous Raider");

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Flame-Wreathed Phoenix");
        setChoice(playerA, "Flame-Wreathed Phoenix"); // replacement order
        setChoice(playerB, true); // pay tribute 2
        setChoice(playerA, "Vorinclex, Monstrous Raider*if you would put"); // apply controller doubling before opponent halving

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertPermanentCount(playerA, "Flame-Wreathed Phoenix", 1);
        assertCounterCount(playerA, "Flame-Wreathed Phoenix", CounterType.P1P1, 1 + 2); // tribute 2 halved + Grumgully 1 doubled
        assertPowerToughness(playerA, "Flame-Wreathed Phoenix", 3 + 3, 3 + 3);
    }

    @Test
    public void test_SingleTrigger_AllWillBeOne_SameKind() {
        // All Will Be One ruling:
        // All Will Be One's ability will trigger any time you put one or more counters on a permanent or player. This
        // might be due to a spell or ability resolving, a permanent you control entering the battlefield with counters,
        // or combat damage from a source with toxic, infect, or wither.
        // (2023-02-04)

        // Whenever you put one or more counters on a permanent or player, this enchantment deals that much damage to
        // target opponent, creature an opponent controls, or planeswalker an opponent controls.
        addCard(Zone.BATTLEFIELD, playerA, "All Will Be One");
        //
        // This creature enters with X +1/+1 counters on it.
        addCard(Zone.HAND, playerA, "Hangarback Walker"); // {X}{X}, 0/0 Construct
        addCard(Zone.BATTLEFIELD, playerA, "Wastes", 2);
        // If a red source you control would deal damage to an opponent or a permanent an opponent controls, it deals
        // that much damage plus 2 instead.
        addCard(Zone.BATTLEFIELD, playerA, "Torbran, Thane of Red Fell");
        // Each other non-Human creature you control enters with an additional +1/+1 counter on it.
        addCard(Zone.BATTLEFIELD, playerA, "Grumgully, the Generous");

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Hangarback Walker");
        setChoice(playerA, "X=1"); // enter with 1 counter
        setChoice(playerA, "Hangarback Walker"); // replacement order
        addTarget(playerA, playerB); // single All Will Be One trigger for 2 counters

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertPermanentCount(playerA, "Hangarback Walker", 1);
        assertCounterCount(playerA, "Hangarback Walker", CounterType.P1P1, 1 + 1); // X=1 + Grumgully
        // Single trigger deals 2 + 2 = 4 damage (two separate triggers would deal (1 + 2) + (1 + 2) = 6)
        assertLife(playerB, 20 - (2 + 2));
    }

    @Test
    public void test_SingleTrigger_AllWillBeOne_MultipleKinds() {
        // Whenever you put one or more counters on a permanent or player, this enchantment deals that much damage to
        // target opponent, creature an opponent controls, or planeswalker an opponent controls.
        addCard(Zone.BATTLEFIELD, playerA, "All Will Be One");
        //
        // As Indominus Rex enters, discard any number of creature cards. It enters with a flying counter on it if a
        // card discarded this way has flying. The same is true for first strike, double strike, deathtouch, hexproof,
        // haste, indestructible, lifelink, menace, reach, trample, and vigilance.
        // When Indominus Rex enters, draw a card for each counter on it.
        addCard(Zone.HAND, playerA, "Indominus Rex, Alpha"); // {1}{U/B}{U/B}{G}{G}, 6/6
        addCard(Zone.BATTLEFIELD, playerA, "Swamp", 2);
        addCard(Zone.BATTLEFIELD, playerA, "Forest", 3);
        // Flying, first strike, haste
        addCard(Zone.HAND, playerA, "Gurmag Swiftwing");
        // If a red source you control would deal damage to an opponent or a permanent an opponent controls, it deals
        // that much damage plus 2 instead.
        addCard(Zone.BATTLEFIELD, playerA, "Torbran, Thane of Red Fell");
        addCard(Zone.LIBRARY, playerA, "Plains", 10);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Indominus Rex, Alpha");
        setChoice(playerA, "Gurmag Swiftwing"); // discard for flying, first strike, haste
        setChoice(playerA, "When {this} enters"); // trigger order: Indominus draw vs All Will Be One
        addTarget(playerA, playerB); // single All Will Be One trigger for all 3 counters

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertPermanentCount(playerA, "Indominus Rex, Alpha", 1);
        assertCounterCount(playerA, "Indominus Rex, Alpha", CounterType.FLYING, 1);
        assertCounterCount(playerA, "Indominus Rex, Alpha", CounterType.FIRST_STRIKE, 1);
        assertCounterCount(playerA, "Indominus Rex, Alpha", CounterType.HASTE, 1);
        // Single trigger deals 3 + 2 = 5 damage (three triggers would deal (1 + 2) * 3 = 9)
        assertLife(playerB, 20 - (3 + 2));
    }

    @Test
    public void test_SingleTrigger_AnimationModule() {
        // Whenever one or more +1/+1 counters are put on a permanent you control, you may pay {1}. If you do, create
        // a 1/1 colorless Servo artifact creature token.
        addCard(Zone.BATTLEFIELD, playerA, "Animation Module");
        addCard(Zone.BATTLEFIELD, playerA, "Wastes", 1); // {1} for one trigger payment
        //
        // As this creature enters, choose a creature type.
        // Each other creature you control of the chosen type enters with an additional +1/+1 counter on it.
        addCard(Zone.HAND, playerA, "Metallic Mimic"); // {2}, 2/1
        addCard(Zone.BATTLEFIELD, playerA, "Wastes", 2);
        // Tribute 2 (As this creature enters, an opponent of your choice may put two +1/+1 counters on it.)
        addCard(Zone.HAND, playerA, "Flame-Wreathed Phoenix"); // {2}{R}{R}, 3/3
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 2);
        addCard(Zone.BATTLEFIELD, playerA, "Wastes", 2);

        activateManaAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Add {C}", 2); // pay Metallic Mimic
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Metallic Mimic", true);
        setChoice(playerA, "Phoenix"); // choose creature type

        activateManaAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Add {R}", 2); // pay Phoenix {2}{R}{R}
        activateManaAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Add {C}", 2);
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Flame-Wreathed Phoenix");
        setChoice(playerA, "Flame-Wreathed Phoenix"); // replacement order
        setChoice(playerB, true); // pay tribute 2
        setChoice(playerA, true); // single Animation Module trigger: pay {1}

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertPermanentCount(playerA, "Flame-Wreathed Phoenix", 1);
        assertCounterCount(playerA, "Flame-Wreathed Phoenix", CounterType.P1P1, 2 + 1);
        assertPermanentCount(playerA, "Servo Token", 1);
    }

    @Test
    public void test_SingleTrigger_Terrasymbiosis() {
        // Arwen, Weaver of Hope ruling:
        // To determine how many additional +1/+1 counters a creature enters the battlefield with, use Arwen, Weaver of
        // Hope's toughness as that creature is entering the battlefield.
        // (2023-06-16)

        // Whenever you put one or more +1/+1 counters on a creature you control, you may draw that many cards. Do this
        // only once each turn.
        addCard(Zone.BATTLEFIELD, playerA, "Terrasymbiosis");
        // Each other creature you control enters with a number of additional +1/+1 counters on it equal to Arwen's
        // toughness.
        addCard(Zone.BATTLEFIELD, playerA, "Arwen, Weaver of Hope"); // 2/1
        // When you cast this spell, you gain half X life and draw half X cards. Round down each time.
        // This creature enters with X +1/+1 counters on it.
        addCard(Zone.HAND, playerA, "Hydroid Krasis"); // {X}{G}{U}, 0/0
        addCard(Zone.BATTLEFIELD, playerA, "Forest", 1);
        addCard(Zone.BATTLEFIELD, playerA, "Island", 1);
        addCard(Zone.BATTLEFIELD, playerA, "Wastes", 2);
        addCard(Zone.LIBRARY, playerA, "Plains", 10);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Hydroid Krasis");
        setChoice(playerA, "X=2"); // 2 counters + 1 from Arwen = 3 counters in one event
        setChoice(playerA, "Hydroid Krasis"); // replacement order: Krasis vs Arwen
        setChoice(playerA, true); // single Terrasymbiosis trigger: draw 3 cards

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertPermanentCount(playerA, "Hydroid Krasis", 1);
        assertCounterCount(playerA, "Hydroid Krasis", CounterType.P1P1, 2 + 1);
        assertPowerToughness(playerA, "Hydroid Krasis", 3, 3);
        assertLife(playerA, 20 + 1);
        // 1 card from Hydroid Krasis cast trigger + 3 cards from single Terrasymbiosis trigger
        assertHandCount(playerA, 1 + (2 + 1));
    }

    @Test
    public void test_ReplacedEntry_HallowedMoonlight() {
        // Simic Ascendancy ruling:
        // An ability that triggers when counters are put on a permanent will trigger if that permanent somehow enters
        // the battlefield with those counters.
        // (2019-01-25)

        // Until end of turn, if a creature would enter and it wasn't cast, exile it instead. Draw a card.
        addCard(Zone.HAND, playerB, "Hallowed Moonlight"); // {1}{W}
        addCard(Zone.BATTLEFIELD, playerB, "Plains", 1);
        addCard(Zone.BATTLEFIELD, playerB, "Wastes", 1);
        //
        // Return target creature card from your graveyard to the battlefield.
        addCard(Zone.HAND, playerA, "Zombify"); // {3}{B}
        addCard(Zone.BATTLEFIELD, playerA, "Swamp", 1);
        addCard(Zone.BATTLEFIELD, playerA, "Wastes", 3);
        addCard(Zone.GRAVEYARD, playerA, "Grizzly Bears"); // bear 2/2
        // Each other non-Human creature you control enters with an additional +1/+1 counter on it.
        addCard(Zone.BATTLEFIELD, playerA, "Grumgully, the Generous");
        // Whenever one or more +1/+1 counters are put on a creature you control, put that many growth counters on
        // this enchantment.
        addCard(Zone.BATTLEFIELD, playerA, "Simic Ascendancy");

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerB, "Hallowed Moonlight", true);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Zombify", "Grizzly Bears");
        setChoice(playerA, "Grumgully, the Generous"); // apply Grumgully before Hallowed Moonlight exiles it

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertPermanentCount(playerA, "Grizzly Bears", 0);
        assertExileCount(playerA, "Grizzly Bears", 1);
        assertCounterCount(playerA, "Simic Ascendancy", CounterType.GROWTH, 0);
    }

    @Test
    public void test_ReplacedEntry_ContainmentPriest() {
        // If a nontoken creature would enter and it wasn't cast, exile it instead.
        addCard(Zone.BATTLEFIELD, playerB, "Containment Priest");
        //
        // Exile target artifact or creature, then return it to the battlefield under its owner's control with a +1/+1
        // counter on it.
        addCard(Zone.HAND, playerA, "Planar Incision"); // {1}{U}
        addCard(Zone.BATTLEFIELD, playerA, "Island", 1);
        addCard(Zone.BATTLEFIELD, playerA, "Wastes", 1);
        addCard(Zone.BATTLEFIELD, playerA, "Grizzly Bears"); // bear 2/2
        // Whenever one or more +1/+1 counters are put on a creature you control, put that many growth counters on
        // this enchantment.
        addCard(Zone.BATTLEFIELD, playerA, "Simic Ascendancy");

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Planar Incision", "Grizzly Bears");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertPermanentCount(playerA, "Grizzly Bears", 0);
        assertExileCount(playerA, "Grizzly Bears", 1);
        assertCounterCount(playerA, "Simic Ascendancy", CounterType.GROWTH, 0);
    }
}
