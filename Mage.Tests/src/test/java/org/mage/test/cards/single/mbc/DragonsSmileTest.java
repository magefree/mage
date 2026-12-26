package org.mage.test.cards.single.mbc;

import mage.constants.PhaseStep;
import mage.constants.Zone;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestPlayerBase;

/**
 * Dragon's Smile {5}{R}{R}
 * <p>
 * Flying
 * Once during each of your turns, you may pay {0} rather than pay the mana cost for a spell you cast from exile.
 * Whenever Dragon's Smile deals combat damage to a player, that player exiles that many cards from the top of their library. You may play those cards this turn.
 * Crew 3
 */
public class DragonsSmileTest extends CardTestPlayerBase {

    private static final String SMILE = "Dragon's Smile";

    private static final String GRATIS = "Cast with alternative cost: {0}";

    private static final String NORMALE = "Cast with no alternative cost";

    @Test
    public void test_FreeSpell_OncePerTurn() {
        addCard(Zone.BATTLEFIELD, playerA, SMILE);

        addCard(Zone.EXILED, playerA, "Misthollow Griffin", 3); // 3/3 flying, You may cast this card from exile
        addCard(Zone.HAND, playerA, "Grizzly Bears"); // {1}{G} 2/2

        checkPlayableAbility("not playable", 1, PhaseStep.PRECOMBAT_MAIN, playerA, "Cast Grizzly Bears", false);
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Misthollow Griffin");
        setChoice(playerA, GRATIS);
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);
        checkPlayableAbility("not playable", 1, PhaseStep.PRECOMBAT_MAIN, playerA, "Cast Misthollow Griffin", false);
        checkPlayableAbility("not playable", 2, PhaseStep.PRECOMBAT_MAIN, playerA, "Cast Misthollow Griffin", false);
        castSpell(3, PhaseStep.PRECOMBAT_MAIN, playerA, "Misthollow Griffin");
        setChoice(playerA, GRATIS);

        setStrictChooseMode(true);
        setStopAt(3, PhaseStep.BEGIN_COMBAT);
        execute();

        assertPermanentCount(playerA, "Misthollow Griffin", 2);
        assertExileCount(playerA, "Misthollow Griffin", 1);
    }

    @Test
    public void test_NormalCostDoesNotUseFreeSpell() {
        addCard(Zone.BATTLEFIELD, playerA, SMILE);
        addCard(Zone.EXILED, playerA, "Misthollow Griffin", 2); // 3/3 flying, You may cast this card from exile
        addCard(Zone.BATTLEFIELD, playerA, "Island", 4);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Misthollow Griffin");
        setChoice(playerA, NORMALE);
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Misthollow Griffin");
        setChoice(playerA, GRATIS);

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertPermanentCount(playerA, "Misthollow Griffin", 2);
        assertTappedCount("Island", true, 4);
    }

    @Test
    public void test_CombatDamage_PlayThisTurnOnly() {
        skipInitShuffling();
        removeAllCardsFromLibrary(playerB);
        addCard(Zone.LIBRARY, playerB, "Mountain", 5);
        addCard(Zone.LIBRARY, playerB, "Forest", 1);
        addCard(Zone.LIBRARY, playerB, "Hill Giant", 2); // 3/3
        addCard(Zone.LIBRARY, playerB, "Silvercoat Lion", 1); // 2/2
        addCard(Zone.BATTLEFIELD, playerA, SMILE);
        addCard(Zone.BATTLEFIELD, playerA, "Hill Giant"); // 3/3

        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Crew 3");
        setChoice(playerA, "Hill Giant");
        attack(1, playerA, SMILE, playerB);
        castSpell(1, PhaseStep.POSTCOMBAT_MAIN, playerA, "Silvercoat Lion");
        setChoice(playerA, GRATIS);
        waitStackResolved(1, PhaseStep.POSTCOMBAT_MAIN);
        playLand(1, PhaseStep.POSTCOMBAT_MAIN, playerA, "Forest");
        checkPlayableAbility("not playable", 3, PhaseStep.PRECOMBAT_MAIN, playerA, "Cast Hill Giant", false);

        setStrictChooseMode(true);
        setStopAt(3, PhaseStep.BEGIN_COMBAT);
        execute();

        assertLife(playerB, 16);
        assertPermanentCount(playerA, "Silvercoat Lion", 1);
        assertPermanentCount(playerA, "Forest", 1);
        assertExileCount(playerB, "Hill Giant", 2);
    }
}
