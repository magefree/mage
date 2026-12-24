package org.mage.test.cards.single.mbc;

import mage.constants.PhaseStep;
import mage.constants.Zone;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestPlayerBase;

/**
 * Matoc, Lavamancer {3}{R}
 * <p>
 * Whenever a source you control deals damage, if at least one permanent or player was dealt exactly 2 of that damage, exile the top card of your library. You may play it until the end of your next turn.
 * {R}, {T}, Exile two cards from your graveyard: Matoc deals 2 damage to any other target.
 */
public class MatocLavamancerTest extends CardTestPlayerBase {

    private static final String MATOC = "Matoc, Lavamancer";

    @Test
    public void test_ExactlyTwoDamage() {
        skipInitShuffling();
        addCard(Zone.LIBRARY, playerA, "Swamp", 3);
        addCard(Zone.LIBRARY, playerA, "Memnite"); // 1/1
        addCard(Zone.BATTLEFIELD, playerA, MATOC);
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 2);
        addCard(Zone.HAND, playerA, "Shock"); // {R} {this} deals 2 damage to any target
        addCard(Zone.HAND, playerA, "Lightning Bolt"); // {R} {this} deals 3 damage to any target

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Shock", playerB);
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);
        checkExileCount("exile", 1, PhaseStep.PRECOMBAT_MAIN, playerA, "Memnite", 1);
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Lightning Bolt", playerB);
        castSpell(3, PhaseStep.PRECOMBAT_MAIN, playerA, "Memnite");

        setStrictChooseMode(true);
        setStopAt(3, PhaseStep.BEGIN_COMBAT);
        execute();

        assertLife(playerB, 15);
        assertPermanentCount(playerA, "Memnite", 1);
        assertExileCount(playerA, 0);
    }

    @Test
    public void test_ManyTargets_OneTrigger() {
        addCard(Zone.BATTLEFIELD, playerA, MATOC);
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 2);
        addCard(Zone.BATTLEFIELD, playerB, "Hill Giant", 3); // 3/3
        addCard(Zone.HAND, playerA, "Pyroclasm"); // {1}{R} {this} deals 2 damage to each creature

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Pyroclasm");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertExileCount(playerA, 1);
    }

    @Test
    public void test_ActivatedAbility() {
        addCard(Zone.BATTLEFIELD, playerA, MATOC);
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 1);
        addCard(Zone.GRAVEYARD, playerA, "Grizzly Bears", 2); // 2/2

        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{R}, {T}, Exile", playerB);
        setChoice(playerA, "Grizzly Bears", 2);

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertLife(playerB, 18);
        assertExileCount(playerA, "Grizzly Bears", 2);
        assertExileCount(playerA, 3);
    }
}
