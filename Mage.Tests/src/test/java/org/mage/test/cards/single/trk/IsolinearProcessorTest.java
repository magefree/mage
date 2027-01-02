package org.mage.test.cards.single.trk;

import mage.constants.PhaseStep;
import mage.constants.Zone;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestPlayerBase;

/**
 * Isolinear Processor {2}
 * <p>
 * {T}: Add {C}. Spend this mana only to cast an artifact spell or activate an ability of an artifact source.
 * {2}, {T}: Draw a card, then discard a card.
 */
public class IsolinearProcessorTest extends CardTestPlayerBase {

    @Test
    public void test_DrawAndDiscard() {
        addCard(Zone.BATTLEFIELD, playerA, "Isolinear Processor");
        addCard(Zone.BATTLEFIELD, playerA, "Island", 2);
        addCard(Zone.HAND, playerA, "Grizzly Bears"); // {1}{G} 2/2
        skipInitShuffling();
        addCard(Zone.LIBRARY, playerA, "Shock"); // {this} deals 2 damage to any target

        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{2}, {T}:");
        setChoice(playerA, "Grizzly Bears");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        assertHandCount(playerA, "Shock", 1);
        assertGraveyardCount(playerA, "Grizzly Bears", 1);
    }

    @Test
    public void test_ManaForSpell() {
        addCard(Zone.BATTLEFIELD, playerA, "Isolinear Processor", 2);
        addCard(Zone.HAND, playerA, "Sol Ring"); // {1} {T}: Add {C}{C}
        addCard(Zone.HAND, playerA, "Eldrazi Mimic"); // {2} 2/1

        checkPlayableAbility("playable", 1, PhaseStep.PRECOMBAT_MAIN,
                playerA, "Cast Eldrazi Mimic", false);
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Sol Ring");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        assertPermanentCount(playerA, "Sol Ring", 1);
    }

    @Test
    public void test_ManaForAbility() {
        addCard(Zone.BATTLEFIELD, playerA, "Isolinear Processor", 3);
        addCard(Zone.BATTLEFIELD, playerA, "Mind Stone"); // {T}: Add {C}. {1}, {T}, Sacrifice this artifact: Draw a card
        addCard(Zone.BATTLEFIELD, playerA, "Mirror Entity"); // 1/1

        checkPlayableAbility("playable", 1, PhaseStep.PRECOMBAT_MAIN, playerA, "{1}, {T}, Sacrifice", true);

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.POSTCOMBAT_MAIN);
        execute();
    }
}
