package org.mage.test.cards.rules;

import mage.constants.CardType;
import mage.constants.PhaseStep;
import mage.constants.SubType;
import mage.constants.Zone;
import mage.counters.CounterType;
import org.junit.Ignore;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestPlayerBase;

/**
 * 611.2e
 * If a resolving spell or ability both puts a nontoken permanent onto the battlefield and creates a
 * continuous effect stating that the permanent "is [characteristic]," that it "has
 * [characteristic]," or that it doesn't have a particular characteristic, that continuous effect
 * applies simultaneously with the permanent entering the battlefield. This characteristic is
 * usually a color or a creature type. If the continuous effect says the permanent "becomes
 * [characteristic]" or "gains [an ability]," that effect applies after the permanent is on the
 * battlefield.
 * <p>
 * 614.12.
 * Some replacement effects modify how a permanent enters the battlefield. (See rules 614.1c-d.)
 * Such effects may come from the permanent itself if they affect only that permanent (as opposed to
 * a general subset of permanents that includes it). They may also come from other sources. To
 * determine which replacement effects apply and how they apply, check the characteristics of the
 * permanent as it would exist on the battlefield, taking into account replacement effects that have
 * already modified how it enters the battlefield (see rule 616.1), continuous effects from the
 * permanent's own static abilities that would apply to it once it's on the battlefield, and
 * continuous effects that already exist and would apply to the permanent.
 *
 * @author JayDi85
 */
public class EnterWithCharacteristicsTimingTest extends CardTestPlayerBase {

    @Test
    @Ignore("TODO: enable after blood moon problem fix, see #16899 and #4202")
    public void test_EnterAs11Spirit_StormOfSouls() {
        // Return all creature cards from your graveyard to the battlefield. Each of them is a 1/1 Spirit with flying in addition to its other types. Exile Storm of Souls.
        addCard(Zone.HAND, playerA, "Storm of Souls"); // {4}{W}{W}
        addCard(Zone.BATTLEFIELD, playerA, "Plains", 6);
        //
        // Whenever a creature you control enters, if that creature is 1/1, put two +1/+1 counters on it.
        addCard(Zone.BATTLEFIELD, playerA, "Sigil Captain");
        addCard(Zone.GRAVEYARD, playerA, "Hill Giant"); // 3/3 Giant

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Storm of Souls");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertPowerToughness(playerA, "Hill Giant", 1 + 2, 1 + 2);
        assertCounterCount(playerA, "Hill Giant", CounterType.P1P1, 2);
        assertSubtype("Hill Giant", SubType.SPIRIT);
    }

    @Test
    @Ignore("TODO: enable after blood moon problem fix, see #16899 and #4202")
    public void test_EnterAs44Creature_DanceOfTheManse() {
        // Return up to X target artifact and/or non-Aura enchantment cards each with mana value X or less from your graveyard to the battlefield. If X is 6 or more, those permanents are 4/4 creatures in addition to their other types.
        addCard(Zone.HAND, playerA, "Dance of the Manse"); // {X}{W}{U}
        addCard(Zone.BATTLEFIELD, playerA, "Plains", 1);
        addCard(Zone.BATTLEFIELD, playerA, "Island", 7);
        //
        // Whenever another creature enters, you gain 1 life.
        addCard(Zone.BATTLEFIELD, playerA, "Soul Warden");
        addCard(Zone.GRAVEYARD, playerA, "Sol Ring"); // {1} artifact

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Dance of the Manse");
        setChoice(playerA, "X=6"); // X = 6 so returned permanent enters as a 4/4 creature
        addTarget(playerA, "Sol Ring");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertType("Sol Ring", CardType.CREATURE, true);
        assertPowerToughness(playerA, "Sol Ring", 4, 4);
        assertLife(playerA, 20 + 1); // Soul Warden triggers because Sol Ring enters as a 4/4 creature
    }

    @Test
    @Ignore("TODO: enable after blood moon problem fix, see #16899 and #4202")
    public void test_EnterAsEnchantment_ArbiterOfTheIdeal() {
        skipInitShuffling();

        // Inspired — Whenever this creature becomes untapped, reveal the top card of your library. If it's an artifact, creature, or land card, you may put it onto the battlefield with a manifestation counter on it. That permanent is an enchantment in addition to its other types.
        addCard(Zone.BATTLEFIELD, playerA, "Arbiter of the Ideal", 1, true); // tapped
        //
        // Constellation — Whenever this creature or another enchantment you control enters, draw a card.
        addCard(Zone.BATTLEFIELD, playerA, "Eidolon of Blossoms");
        addCard(Zone.LIBRARY, playerA, "Grizzly Bears"); // top of library (2/2 creature)

        // Turn 3 untap step untaps Arbiter of the Ideal -> Inspired triggers in upkeep
        setChoice(playerA, true); // put Grizzly Bears onto the battlefield

        setStrictChooseMode(true);
        setStopAt(3, PhaseStep.PRECOMBAT_MAIN);
        execute();

        assertPermanentCount(playerA, "Grizzly Bears", 1);
        assertType("Grizzly Bears", CardType.ENCHANTMENT, true);
        assertHandCount(playerA, 1 + 1); // turn 3 draw step + Eidolon of Blossoms Constellation trigger
    }

    @Test
    @Ignore("TODO: enable after blood moon problem fix, see #16899 and #4202")
    public void test_EnterAsSpiritReplacement_GhostVacuumAndMetallicMimic() {
        // {T}: Exile target card from a graveyard.
        // {6}, {T}, Sacrifice this artifact: Put each creature card exiled with this artifact onto the battlefield under your control with a flying counter on it. Each of them is a 1/1 Spirit in addition to its other types. Activate only as a sorcery.
        addCard(Zone.BATTLEFIELD, playerA, "Ghost Vacuum");
        addCard(Zone.BATTLEFIELD, playerA, "Plains", 6);
        // As Metallic Mimic enters, choose a creature type.
        // Each other creature you control of the chosen type enters with an additional +1/+1 counter on it.
        addCard(Zone.HAND, playerA, "Metallic Mimic"); // {2}
        addCard(Zone.BATTLEFIELD, playerA, "Plains", 2);
        //
        addCard(Zone.GRAVEYARD, playerB, "Hill Giant"); // 3/3 Giant (not a Spirit)

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Metallic Mimic");
        setChoice(playerA, "Spirit"); // choose Spirit as Metallic Mimic enters

        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Exile", "Hill Giant");

        activateAbility(3, PhaseStep.PRECOMBAT_MAIN, playerA, "{6}, {T}, Sacrifice");

        setStrictChooseMode(true);
        setStopAt(3, PhaseStep.END_TURN);
        execute();

        assertSubtype("Hill Giant", SubType.SPIRIT);
        assertCounterCount(playerA, "Hill Giant", CounterType.FLYING, 1);
        assertCounterCount(playerA, "Hill Giant", CounterType.P1P1, 1);
        assertPowerToughness(playerA, "Hill Giant", 1 + 1, 1 + 1);
    }
}
