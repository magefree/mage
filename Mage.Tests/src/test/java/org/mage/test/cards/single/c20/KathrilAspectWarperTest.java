package org.mage.test.cards.single.c20;

import mage.constants.PhaseStep;
import mage.constants.Zone;
import mage.counters.CounterType;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestPlayerBase;

/**
 * @author JayDi85
 */
public class KathrilAspectWarperTest extends CardTestPlayerBase {

    @Test
    public void test_GraveyardKeywords_DistributesCounters() {
        // Kathril, Aspect Warper:
        // For each applicable keyword, the appropriate counter may be put on any creature you control,
        // including Kathril. The counters don't need to all be put on the same creature.
        // (2020-04-17)
        //
        // Kathril, Aspect Warper:
        // You check once for each keyword. If you have two creature cards with flying in your graveyard,
        // you put just one flying counter on a creature you control, not two.
        // (2020-04-17)

        // When Kathril enters, put a flying counter on any creature you control if a creature card in your
        // graveyard has flying. Repeat this process for first strike, double strike, deathtouch, hexproof,
        // indestructible, lifelink, menace, reach, trample, and vigilance. Then put a +1/+1 counter on
        // Kathril for each counter put on a creature this way.
        addCard(Zone.HAND, playerA, "Kathril, Aspect Warper"); // {2}{W}{B}{G}, 3/3
        addCard(Zone.BATTLEFIELD, playerA, "Plains", 2);
        addCard(Zone.BATTLEFIELD, playerA, "Swamp", 2);
        addCard(Zone.BATTLEFIELD, playerA, "Forest", 1);
        //
        addCard(Zone.BATTLEFIELD, playerA, "Grizzly Bears"); // 2/2
        addCard(Zone.GRAVEYARD, playerA, "Vampire Nighthawk"); // flying, deathtouch, lifelink
        addCard(Zone.GRAVEYARD, playerA, "Serra Angel"); // flying, vigilance

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Kathril, Aspect Warper");
        setChoice(playerA, "Grizzly Bears"); // deathtouch counter
        setChoice(playerA, "Kathril, Aspect Warper"); // flying counter (only once despite two flyers)
        setChoice(playerA, "Grizzly Bears"); // lifelink counter
        setChoice(playerA, "Kathril, Aspect Warper"); // vigilance counter

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertCounterCount(playerA, "Grizzly Bears", CounterType.DEATHTOUCH, 1);
        assertCounterCount(playerA, "Grizzly Bears", CounterType.LIFELINK, 1);
        assertCounterCount(playerA, "Grizzly Bears", CounterType.FLYING, 0);
        assertCounterCount(playerA, "Grizzly Bears", CounterType.VIGILANCE, 0);

        assertCounterCount(playerA, "Kathril, Aspect Warper", CounterType.FLYING, 1);
        assertCounterCount(playerA, "Kathril, Aspect Warper", CounterType.VIGILANCE, 1);
        assertCounterCount(playerA, "Kathril, Aspect Warper", CounterType.DEATHTOUCH, 0);
        assertCounterCount(playerA, "Kathril, Aspect Warper", CounterType.LIFELINK, 0);
        assertCounterCount(playerA, "Kathril, Aspect Warper", CounterType.P1P1, 4);
        assertPowerToughness(playerA, "Kathril, Aspect Warper", 3 + 4, 3 + 4);
    }

    @Test
    public void test_NoMatchingKeywordsInGraveyard_NoCountersAdded() {
        // When Kathril enters, put a flying counter on any creature you control if a creature card in your
        // graveyard has flying. Repeat this process for first strike, double strike, deathtouch, hexproof,
        // indestructible, lifelink, menace, reach, trample, and vigilance. Then put a +1/+1 counter on
        // Kathril for each counter put on a creature this way.
        addCard(Zone.HAND, playerA, "Kathril, Aspect Warper"); // {2}{W}{B}{G}, 3/3
        addCard(Zone.BATTLEFIELD, playerA, "Plains", 2);
        addCard(Zone.BATTLEFIELD, playerA, "Swamp", 2);
        addCard(Zone.BATTLEFIELD, playerA, "Forest", 1);
        //
        addCard(Zone.GRAVEYARD, playerA, "Grizzly Bears"); // 2/2, no listed keywords

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Kathril, Aspect Warper");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertCounterCount(playerA, "Kathril, Aspect Warper", CounterType.P1P1, 0);
        assertPowerToughness(playerA, "Kathril, Aspect Warper", 3, 3);
    }
}
