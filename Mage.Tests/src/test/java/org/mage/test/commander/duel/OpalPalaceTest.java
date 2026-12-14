package org.mage.test.commander.duel;

import mage.constants.PhaseStep;
import mage.constants.Zone;
import mage.counters.CounterType;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestCommanderDuelBase;

/**
 * @author LevelX2, JayDi85
 */
public class OpalPalaceTest extends CardTestCommanderDuelBase {

    /**
     * I cast my commander with Opal Palace's second ability and it did not
     * receive a +1/+1 counter the first time it was cast (rulings say it should
     * on the first time cast).
     */
    @Test
    public void testFirstAbility() {
        addCard(Zone.BATTLEFIELD, playerA, "Swamp", 1);
        addCard(Zone.BATTLEFIELD, playerA, "Forest", 4);

        // {T}: Add {C}.
        // {1}, {T}: Add one mana of any color in your commander's color identity.
        // If you spend this mana to cast your commander, it enters with a number of +1/+1 counters on it
        // equal to the number of times it's been cast from the command zone this game.
        addCard(Zone.BATTLEFIELD, playerA, "Opal Palace", 1);

        // showHand("hand", 1, PhaseStep.PRECOMBAT_MAIN, playerA);
        // showCommand("command", 1, PhaseStep.PRECOMBAT_MAIN, playerA);
        // showAvailableAbilities("abi", 1, PhaseStep.PRECOMBAT_MAIN, playerA);
        activateManaAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Add {G}");
        activateManaAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{1}, {T}");
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Ob Nixilis of the Black Oath"); // {3}{B}{B}

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertLife(playerA, 40);
        assertLife(playerB, 40);

        assertPermanentCount(playerA, "Ob Nixilis of the Black Oath", 1);
        assertCounterCount("Ob Nixilis of the Black Oath", CounterType.P1P1, 1);
    }

    @Test
    public void test_DayboundCommanderAtDay_EntersWithCounter() {
        // Opal Palace ruling:
        // The "number of times it's been cast from the command zone" includes the most recent time. For
        // example, the first time you cast your commander from the command zone in a game, if you spent
        // mana from Opal Palace's last ability to do so, it will enter the battlefield with a +1/+1
        // counter.
        // (2020-11-10)

        currentGame.setDaytime(true);
        // {1}, {T}: Add one mana of any color in your commander's color identity. If you spend this mana
        // to cast your commander, it enters with a number of additional +1/+1 counters on it equal to the
        // number of times it's been cast from the command zone this game.
        addCard(Zone.BATTLEFIELD, playerA, "Opal Palace");
        addCard(Zone.BATTLEFIELD, playerA, "Forest", 1);
        //
        // Front face: Tovolar, Dire Overlord (3/3) — Daybound.
        // Back face: Tovolar, the Midnight Scourge (4/4) — Nightbound.
        addCard(Zone.COMMAND, playerA, "Tovolar, Dire Overlord"); // {1}{R}{G}
        addCard(Zone.BATTLEFIELD, playerA, "Forest", 1);
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 1);

        activateManaAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Add {G}");
        activateManaAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{1}, {T}");
        setChoice(playerA, "Red"); // mana color

        activateManaAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Add {G}");
        activateManaAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Add {R}");
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Tovolar, Dire Overlord");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertPermanentCount(playerA, "Tovolar, Dire Overlord", 1);
        assertCounterCount(playerA, "Tovolar, Dire Overlord", CounterType.P1P1, 1);
        assertPowerToughness(playerA, "Tovolar, Dire Overlord", 3 + 1, 3 + 1);
    }

    @Test
    public void test_DayboundCommanderAtNight_EntersWithCounter() {
        // Opal Palace ruling:
        // The "number of times it's been cast from the command zone" includes the most recent time. For
        // example, the first time you cast your commander from the command zone in a game, if you spent
        // mana from Opal Palace's last ability to do so, it will enter the battlefield with a +1/+1
        // counter.
        // (2020-11-10)

        currentGame.setDaytime(false);
        // {1}, {T}: Add one mana of any color in your commander's color identity. If you spend this mana
        // to cast your commander, it enters with a number of additional +1/+1 counters on it equal to the
        // number of times it's been cast from the command zone this game.
        addCard(Zone.BATTLEFIELD, playerA, "Opal Palace");
        addCard(Zone.BATTLEFIELD, playerA, "Forest", 1);
        //
        // Front face: Tovolar, Dire Overlord (3/3) — Daybound.
        // Back face: Tovolar, the Midnight Scourge (4/4) — Nightbound.
        addCard(Zone.COMMAND, playerA, "Tovolar, Dire Overlord"); // {1}{R}{G}
        addCard(Zone.BATTLEFIELD, playerA, "Forest", 1);
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 1);

        activateManaAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Add {G}");
        activateManaAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{1}, {T}");
        setChoice(playerA, "Red"); // mana color

        activateManaAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Add {G}");
        activateManaAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Add {R}");
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Tovolar, Dire Overlord");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertPermanentCount(playerA, "Tovolar, the Midnight Scourge", 1);
        assertCounterCount(playerA, "Tovolar, the Midnight Scourge", CounterType.P1P1, 1);
        assertPowerToughness(playerA, "Tovolar, the Midnight Scourge", 4 + 1, 4 + 1);
    }
}
