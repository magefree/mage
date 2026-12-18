package org.mage.test.cards.single.slc;

import mage.constants.PhaseStep;
import mage.constants.Zone;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestPlayerBase;

/**
 * @author JayDi85
 */
public class DoctorStrangeMasterOfMagicTest extends CardTestPlayerBase {

    @Test
    public void test_CastNoncreatureSpell_TriggersProwessAndActivatesDraw() {
        // Flying, vigilance, prowess
        // {T}: Draw a card. Activate only if you've cast a noncreature spell this turn.
        addCard(Zone.BATTLEFIELD, playerA, "Doctor Strange, Master of Magic"); // 2/3
        //
        // Lightning Bolt deals 3 damage to any target.
        addCard(Zone.HAND, playerA, "Lightning Bolt"); // {R}
        addCard(Zone.BATTLEFIELD, playerA, "Mountain");

        // Cannot activate before casting a noncreature spell this turn
        checkPlayableAbility("before noncreature spell", 1, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Draw a card", false);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Lightning Bolt", playerB);
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);
        checkPT("prowess triggered", 1, PhaseStep.PRECOMBAT_MAIN, playerA, "Doctor Strange, Master of Magic", 2 + 1, 3 + 1);

        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Draw a card");
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);
        checkHandCount("drew a card on turn 1", 1, PhaseStep.POSTCOMBAT_MAIN, playerA, 1);
        checkPermanentTapped("tapped after draw", 1, PhaseStep.POSTCOMBAT_MAIN, playerA, "Doctor Strange, Master of Magic", true, 1);

        // Next turn: untaps, prowess has ended, and condition resets until another noncreature spell is cast
        checkPlayableAbility("reset on next turn", 3, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Draw a card", false);

        setStrictChooseMode(true);
        setStopAt(3, PhaseStep.PRECOMBAT_MAIN);
        execute();

        assertLife(playerB, 20 - 3);
        assertTapped("Doctor Strange, Master of Magic", false);
        assertPowerToughness(playerA, "Doctor Strange, Master of Magic", 2, 3);
        assertHandCount(playerA, 1 + 1); // 1 from Doctor Strange on turn 1 + 1 draw step on turn 3
    }

    @Test
    public void test_CreatureSpellLandAndOpponentSpell_DoNotUnlockAbilityOrProwess() {
        // Monastery Swiftspear ruling (Prowess):
        // Any spell you cast that doesn't have the type creature will cause prowess to trigger. If a spell has
        // multiple types, and one of those types is creature (such as an artifact creature), casting it won't cause
        // prowess to trigger. Playing a land also won't cause prowess to trigger.
        // (2014-09-20)
        //
        // Flying, vigilance, prowess
        // {T}: Draw a card. Activate only if you've cast a noncreature spell this turn.
        addCard(Zone.BATTLEFIELD, playerA, "Doctor Strange, Master of Magic"); // 2/3
        //
        addCard(Zone.HAND, playerA, "Island"); // land play
        addCard(Zone.HAND, playerA, "Grizzly Bears"); // {1}{G} creature 2/2
        addCard(Zone.BATTLEFIELD, playerA, "Forest", 2);
        addCard(Zone.HAND, playerA, "Memnite"); // {0} artifact creature 1/1
        // Shock deals 2 damage to any target.
        addCard(Zone.HAND, playerB, "Shock"); // {R} opponent's noncreature spell
        addCard(Zone.BATTLEFIELD, playerB, "Mountain");

        playLand(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Island");
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Grizzly Bears");
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Memnite");
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerB, "Shock", playerA);
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);

        checkPlayableAbility("cannot activate", 1, PhaseStep.POSTCOMBAT_MAIN, playerA, "{T}: Draw a card", false);

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertPermanentCount(playerA, "Island", 1);
        assertPermanentCount(playerA, "Grizzly Bears", 1);
        assertPermanentCount(playerA, "Memnite", 1);
        assertLife(playerA, 20 - 2);
        assertPowerToughness(playerA, "Doctor Strange, Master of Magic", 2, 3);
        assertHandCount(playerA, 0);
    }

    @Test
    public void test_CounteredNoncreatureSpell_StillTriggersProwessAndAllowsDraw() {
        // Seeker of Insight ruling (same activation restriction):
        // It doesn't matter whether the noncreature spell has resolved or was countered, as long as it was cast.
        // That spell may even still be on the stack when you activate Seeker of Insight's ability.
        // (2017-04-18)
        //
        // Monastery Swiftspear ruling (Prowess):
        // Once it triggers, prowess isn't connected to the spell that caused it to trigger. If that spell is
        // countered, prowess will still resolve.
        // (2014-09-20)
        //
        // Flying, vigilance, prowess
        // {T}: Draw a card. Activate only if you've cast a noncreature spell this turn.
        addCard(Zone.BATTLEFIELD, playerA, "Doctor Strange, Master of Magic"); // 2/3
        //
        // Lightning Bolt deals 3 damage to any target.
        addCard(Zone.HAND, playerA, "Lightning Bolt"); // {R}
        addCard(Zone.BATTLEFIELD, playerA, "Mountain");
        // Counter target spell.
        addCard(Zone.HAND, playerB, "Counterspell"); // {U}{U}
        addCard(Zone.BATTLEFIELD, playerB, "Island", 2);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Lightning Bolt", playerB);
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerB, "Counterspell", "Lightning Bolt");
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);

        activateAbility(1, PhaseStep.POSTCOMBAT_MAIN, playerA, "{T}: Draw a card");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertGraveyardCount(playerA, "Lightning Bolt", 1);
        assertLife(playerB, 20);
        assertPowerToughness(playerA, "Doctor Strange, Master of Magic", 2 + 1, 3 + 1);
        assertTapped("Doctor Strange, Master of Magic", true);
        assertHandCount(playerA, 1);
    }

    @Test
    public void test_NoncreatureSpellStillOnStack_AllowsDrawBeforeResolution() {
        // Seeker of Insight ruling (same activation restriction):
        // It doesn't matter whether the noncreature spell has resolved or was countered, as long as it was cast.
        // That spell may even still be on the stack when you activate Seeker of Insight's ability.
        // (2017-04-18)
        //
        // Flying, vigilance, prowess
        // {T}: Draw a card. Activate only if you've cast a noncreature spell this turn.
        addCard(Zone.BATTLEFIELD, playerA, "Doctor Strange, Master of Magic"); // 2/3
        //
        // Lightning Bolt deals 3 damage to any target.
        addCard(Zone.HAND, playerA, "Lightning Bolt"); // {R}
        addCard(Zone.BATTLEFIELD, playerA, "Mountain");

        // Cast noncreature spell and respond while it is still on the stack
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Lightning Bolt", playerB);
        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Draw a card");
        checkStackSize("Bolt + Prowess + Draw on stack together", 1, PhaseStep.PRECOMBAT_MAIN, playerA, 3);

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertLife(playerB, 20 - 3);
        assertPowerToughness(playerA, "Doctor Strange, Master of Magic", 2 + 1, 3 + 1);
        assertTapped("Doctor Strange, Master of Magic", true);
        assertHandCount(playerA, 1);
    }

    @Test
    public void test_FlyingAndVigilance_EvadesGroundBlockerAndAttacksWithoutTapping() {
        // Flying, vigilance, prowess
        // {T}: Draw a card. Activate only if you've cast a noncreature spell this turn.
        addCard(Zone.BATTLEFIELD, playerA, "Doctor Strange, Master of Magic"); // 2/3
        //
        addCard(Zone.BATTLEFIELD, playerB, "Grizzly Bears"); // 2/2 ground blocker

        attack(1, playerA, "Doctor Strange, Master of Magic");
        block(1, playerB, "Grizzly Bears", "Doctor Strange, Master of Magic"); // illegal block ignored due to flying

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        assertPermanentCount(playerA, "Doctor Strange, Master of Magic", 1);
        assertTapped("Doctor Strange, Master of Magic", false);
        assertLife(playerB, 20 - 2);
    }

    @Test
    public void test_NoncreatureSpellCastBeforeEntering_NoProwessAndAllowsDraw() {
        // Flying, vigilance, prowess
        // {T}: Draw a card. Activate only if you've cast a noncreature spell this turn.
        addCard(Zone.HAND, playerA, "Doctor Strange, Master of Magic"); // {2}{W}{U} 2/3
        addCard(Zone.BATTLEFIELD, playerA, "Plains", 2);
        addCard(Zone.BATTLEFIELD, playerA, "Island", 2);
        //
        // Creatures you control have haste.
        addCard(Zone.BATTLEFIELD, playerA, "Fervor");
        // Lightning Bolt deals 3 damage to any target.
        addCard(Zone.HAND, playerA, "Lightning Bolt"); // {R}
        addCard(Zone.BATTLEFIELD, playerA, "Mountain");

        // Cast noncreature spell before Doctor Strange enters: no Prowess boost, yet draw ability is unlocked
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Lightning Bolt", playerB);
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Doctor Strange, Master of Magic");
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);

        activateAbility(1, PhaseStep.POSTCOMBAT_MAIN, playerA, "{T}: Draw a card");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertLife(playerB, 20 - 3);
        assertPowerToughness(playerA, "Doctor Strange, Master of Magic", 2, 3);
        assertTapped("Doctor Strange, Master of Magic", true);
        assertHandCount(playerA, 1);
    }

    @Test
    public void test_BlinkAfterProwess_NewObjectLosesBoostAndCanStillDraw() {
        // Flying, vigilance, prowess
        // {T}: Draw a card. Activate only if you've cast a noncreature spell this turn.
        addCard(Zone.BATTLEFIELD, playerA, "Doctor Strange, Master of Magic"); // 2/3
        //
        // Creatures you control have haste.
        addCard(Zone.BATTLEFIELD, playerA, "Fervor");
        // Lightning Bolt deals 3 damage to any target.
        addCard(Zone.HAND, playerA, "Lightning Bolt"); // {R}
        addCard(Zone.BATTLEFIELD, playerA, "Mountain");
        // Exile target creature you control, then return that card to the battlefield under your control.
        addCard(Zone.HAND, playerA, "Cloudshift"); // {W}
        addCard(Zone.BATTLEFIELD, playerA, "Plains");

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Lightning Bolt", playerB);
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);
        checkPT("boosted before blink", 1, PhaseStep.PRECOMBAT_MAIN, playerA, "Doctor Strange, Master of Magic", 2 + 1, 3 + 1);

        // Cloudshift triggers Prowess first, then blinks Doctor Strange so the returned object resets to base 2/3
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Cloudshift", "Doctor Strange, Master of Magic");
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);

        // Returned object still sees playerA cast a noncreature spell this turn and can tap to draw (haste from Fervor)
        activateAbility(1, PhaseStep.POSTCOMBAT_MAIN, playerA, "{T}: Draw a card");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertLife(playerB, 20 - 3);
        assertPowerToughness(playerA, "Doctor Strange, Master of Magic", 2, 3);
        assertTapped("Doctor Strange, Master of Magic", true);
        assertHandCount(playerA, 1);
    }
}
