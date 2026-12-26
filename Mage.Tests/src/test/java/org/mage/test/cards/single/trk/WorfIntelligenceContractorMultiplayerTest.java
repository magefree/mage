package org.mage.test.cards.single.trk;

import mage.abilities.keyword.HasteAbility;
import mage.constants.PhaseStep;
import mage.constants.SubType;
import mage.constants.Zone;
import org.junit.Test;
import org.mage.test.player.TestPlayer;
import org.mage.test.serverside.base.CardTestMultiPlayerBase;

/**
 * @author JayDi85
 */
public class WorfIntelligenceContractorMultiplayerTest extends CardTestMultiPlayerBase {

    @Test
    public void test_EachOpponentInRange_StealsUntapsAddsWarriorAndHaste() {
        // Seating (RangeOfInfluence.ONE): A -> D -> C -> B (opponents of A in range: D and B; C is out of range)
        // When Worf enters, for each opponent, gain control of up to one target creature that player
        // controls with mana value 3 or less until end of turn. Untap those creatures. Until end of
        // turn, they become Warriors in addition to their other types and gain haste.
        addCard(Zone.HAND, playerA, "Worf, Intelligence Contractor"); // {2}{R}
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 3);
        addCard(Zone.BATTLEFIELD, playerA, "Savannah Lions"); // controller's own creature (no target slot for A)
        addCard(Zone.BATTLEFIELD, playerD, "Elite Vanguard"); // MV 1 (in range)
        addCard(Zone.BATTLEFIELD, playerC, "Llanowar Elves"); // MV 1 (out of range)
        addCard(Zone.BATTLEFIELD, playerB, "Grizzly Bears"); // MV 2 (in range)

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Worf, Intelligence Contractor");
        addTarget(playerA, "Elite Vanguard"); // opponent D's creature
        addTarget(playerA, "Grizzly Bears"); // opponent B's creature

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        assertPermanentCount(playerA, "Elite Vanguard", 1);
        assertPermanentCount(playerA, "Grizzly Bears", 1);
        assertPermanentCount(playerA, "Llanowar Elves", 0);
        assertPermanentCount(playerC, "Llanowar Elves", 1);
        assertSubtype("Elite Vanguard", SubType.SOLDIER);
        assertSubtype("Elite Vanguard", SubType.WARRIOR);
        assertAbility(playerA, "Elite Vanguard", HasteAbility.getInstance(), true);
        assertSubtype("Grizzly Bears", SubType.BEAR);
        assertSubtype("Grizzly Bears", SubType.WARRIOR);
        assertAbility(playerA, "Grizzly Bears", HasteAbility.getInstance(), true);
    }

    @Test
    public void test_FirstOpponentSkipped_SecondOpponentStillStolen() {
        // Seating (RangeOfInfluence.ONE): A -> D -> C -> B
        // When Worf enters, for each opponent, gain control of up to one target creature that player
        // controls with mana value 3 or less until end of turn. Untap those creatures. Until end of
        // turn, they become Warriors in addition to their other types and gain haste.
        addCard(Zone.HAND, playerA, "Worf, Intelligence Contractor"); // {2}{R}
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 3);
        addCard(Zone.BATTLEFIELD, playerD, "Hill Giant"); // MV 4 -> no legal target for opponent D
        addCard(Zone.BATTLEFIELD, playerB, "Grizzly Bears"); // MV 2 -> legal target for opponent B

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Worf, Intelligence Contractor");
        addTarget(playerA, TestPlayer.TARGET_SKIP); // opponent D has no legal target
        addTarget(playerA, "Grizzly Bears"); // opponent B's creature still stolen via EachTargetPointer

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        assertPermanentCount(playerD, "Hill Giant", 1);
        assertPermanentCount(playerA, "Grizzly Bears", 1);
        assertSubtype("Grizzly Bears", SubType.WARRIOR);
        assertAbility(playerA, "Grizzly Bears", HasteAbility.getInstance(), true);
    }
}
