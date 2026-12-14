package org.mage.test.cards.single.soi;

import mage.constants.PhaseStep;
import mage.constants.Zone;
import mage.counters.CounterType;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestPlayerBase;

/**
 * @author jimga150, JayDi85
 */
public class EssenceFluxTest extends CardTestPlayerBase {

    /**
     * {@link mage.cards.e.EssenceFlux Essence Flux} {U}
     * Sorcery
     * Exile target creature you control, then return that card to the battlefield under its owner's control.
     * If it's a Spirit, put a +1/+1 counter on it.
     */
    private static final String essenceFlux = "Essence Flux";

    @Test
    public void test_ExileSpiritNonSpirit() {

        addCard(Zone.BATTLEFIELD, playerA, "Island", 2);
        addCard(Zone.BATTLEFIELD, playerA, "Memnite");
        addCard(Zone.BATTLEFIELD, playerA, "Abuelo, Ancestral Echo");
        addCard(Zone.HAND, playerA, essenceFlux, 2);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, essenceFlux, true);
        addTarget(playerA, "Memnite");

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, essenceFlux, true);
        addTarget(playerA, "Abuelo, Ancestral Echo");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertCounterCount("Memnite", CounterType.P1P1, 0);
        assertCounterCount("Abuelo, Ancestral Echo", CounterType.P1P1, 1);
    }

    @Test
    public void test_TransformedDayboundSpirit_GetsCounter() {
        // Essence Flux ruling:
        // Essence Flux checks whether the creature is a Spirit after it has returned from exile.
        // (2016-04-08)

        // Exile target creature you control, then return that card to the battlefield under its owner's
        // control. If it's a Spirit, put a +1/+1 counter on it.
        addCard(Zone.HAND, playerA, essenceFlux); // {U}
        addCard(Zone.BATTLEFIELD, playerA, "Island", 1);
        //
        // Creatures you control are every creature type.
        addCard(Zone.BATTLEFIELD, playerA, "Maskwood Nexus");
        // Daybound (front: Tavern Ruffian {3}{R} 2/5; back: Tavern Smasher 6/5, Nightbound)
        addCard(Zone.BATTLEFIELD, playerA, "Tavern Ruffian");

        currentGame.setDaytime(false);
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, essenceFlux, "Tavern Smasher");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        assertPermanentCount(playerA, "Tavern Smasher", 1);
        assertCounterCount(playerA, "Tavern Smasher", CounterType.P1P1, 1);
        assertPowerToughness(playerA, "Tavern Smasher", 6 + 1, 5 + 1);
    }

    @Test
    public void test_DisturbSpiritReturningFrontFace_NoCounter() {
        // Essence Flux ruling:
        // If a double-faced card is exiled, it will return with its front face up.
        // (2016-04-08)

        // Exile target creature you control, then return that card to the battlefield under its owner's
        // control. If it's a Spirit, put a +1/+1 counter on it.
        addCard(Zone.HAND, playerA, essenceFlux); // {U}
        addCard(Zone.BATTLEFIELD, playerA, "Island", 1);
        //
        // Disturb {1}{U} (front: Baithook Angler 2/1 Human; back: Hook-Haunt Drifter 1/2 Spirit)
        addCard(Zone.GRAVEYARD, playerA, "Baithook Angler"); // Disturb {1}{U}
        addCard(Zone.BATTLEFIELD, playerA, "Island", 2);

        activateManaAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Add {U}", 2);
        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Cast Hook-Haunt Drifter using Disturb");
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, essenceFlux, "Hook-Haunt Drifter");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        assertPermanentCount(playerA, "Baithook Angler", 1);
        assertCounterCount(playerA, "Baithook Angler", CounterType.P1P1, 0);
    }

    @Test
    public void test_MutatedSpiritUnderNonSpirit_OnlySpiritGetsCounter() {
        // Essence Flux ruling:
        // Essence Flux checks whether the creature is a Spirit after it has returned from exile.
        // (2016-04-08)

        // Exile target creature you control, then return that card to the battlefield under its owner's
        // control. If it's a Spirit, put a +1/+1 counter on it.
        addCard(Zone.HAND, playerA, essenceFlux); // {U}
        addCard(Zone.BATTLEFIELD, playerA, "Island", 1);
        //
        // Mutate {1}{U}
        addCard(Zone.HAND, playerA, "Sea-Dasher Octopus"); // Octopus 2/2, Mutate {1}{U}
        addCard(Zone.BATTLEFIELD, playerA, "Island", 2);
        //
        addCard(Zone.BATTLEFIELD, playerA, "Abuelo, Ancestral Echo"); // Spirit 2/2

        activateManaAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Add {U}", 2);
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Sea-Dasher Octopus using Mutate", "Abuelo, Ancestral Echo");
        setChoice(playerA, false); // put Sea-Dasher Octopus on top
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, essenceFlux, "Sea-Dasher Octopus");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        assertPermanentCount(playerA, "Sea-Dasher Octopus", 1);
        assertPermanentCount(playerA, "Abuelo, Ancestral Echo", 1);
        assertCounterCount(playerA, "Sea-Dasher Octopus", CounterType.P1P1, 0);
        assertCounterCount(playerA, "Abuelo, Ancestral Echo", CounterType.P1P1, 1);
    }

    @Test
    public void test_MutatedNonSpiritUnderSpirit_OnlySpiritGetsCounter() {
        // Essence Flux ruling:
        // Essence Flux checks whether the creature is a Spirit after it has returned from exile.
        // (2016-04-08)

        // Exile target creature you control, then return that card to the battlefield under its owner's
        // control. If it's a Spirit, put a +1/+1 counter on it.
        addCard(Zone.HAND, playerA, essenceFlux); // {U}
        addCard(Zone.BATTLEFIELD, playerA, "Island", 1);
        //
        // Mutate {1}{U}
        addCard(Zone.HAND, playerA, "Sea-Dasher Octopus"); // Octopus 2/2, Mutate {1}{U}
        addCard(Zone.BATTLEFIELD, playerA, "Island", 2);
        //
        addCard(Zone.BATTLEFIELD, playerA, "Abuelo, Ancestral Echo"); // Spirit 2/2

        activateManaAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Add {U}", 2);
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Sea-Dasher Octopus using Mutate", "Abuelo, Ancestral Echo");
        setChoice(playerA, true); // put Sea-Dasher Octopus underneath Abuelo, Ancestral Echo
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, essenceFlux, "Abuelo, Ancestral Echo");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        assertPermanentCount(playerA, "Sea-Dasher Octopus", 1);
        assertPermanentCount(playerA, "Abuelo, Ancestral Echo", 1);
        assertCounterCount(playerA, "Sea-Dasher Octopus", CounterType.P1P1, 0);
        assertCounterCount(playerA, "Abuelo, Ancestral Echo", CounterType.P1P1, 1);
    }
}
