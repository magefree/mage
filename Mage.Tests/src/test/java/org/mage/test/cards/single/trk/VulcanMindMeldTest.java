package org.mage.test.cards.single.trk;

import mage.constants.PhaseStep;
import mage.constants.Zone;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestPlayerBase;

/**
 * Vulcan Mind-Meld {U}
 * <p>
 * Target opponent looks at the top card of your library, then exiles it face down. You look at the top two cards of their library, then exile them face down. For each card exiled this way, the player who exiled it may play it for as long as it remains exiled. Mana of any type can be spent to cast spells this way.
 */
public class VulcanMindMeldTest extends CardTestPlayerBase {

    @Test
    public void test_CastWithAnyMana() {
        addCard(Zone.HAND, playerA, "Vulcan Mind-Meld");
        addCard(Zone.BATTLEFIELD, playerA, "Island", 2);
        skipInitShuffling();
        addCard(Zone.LIBRARY, playerA, "Forest");
        addCard(Zone.LIBRARY, playerB, "Plains");
        addCard(Zone.LIBRARY, playerB, "Shock"); // {this} deals 2 damage to any target

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Vulcan Mind-Meld", playerB);
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Shock", playerB);

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        assertExileCount(playerA, "Forest", 1);
        assertExileCount(playerB, "Plains", 1);
        assertLife(playerB, 18);
    }

    @Test
    public void test_OpponentCasts_ColorlessSymbol() {
        addCard(Zone.HAND, playerA, "Vulcan Mind-Meld");
        addCard(Zone.BATTLEFIELD, playerA, "Island");
        addCard(Zone.BATTLEFIELD, playerA, "Grizzly Bears"); // 2/2
        addCard(Zone.BATTLEFIELD, playerB, "Forest", 2);
        skipInitShuffling();
        addCard(Zone.LIBRARY, playerA, "Spatial Contortion"); // Target creature gets +3/-3 until end of turn

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Vulcan Mind-Meld", playerB);
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);
        castSpell(1, PhaseStep.POSTCOMBAT_MAIN, playerB, "Spatial Contortion", "Grizzly Bears");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertGraveyardCount(playerA, "Spatial Contortion", 1);
        assertGraveyardCount(playerA, "Grizzly Bears", 1);
    }

    @Test
    public void test_PlayLand_NextTurns() {
        addCard(Zone.HAND, playerA, "Vulcan Mind-Meld");
        addCard(Zone.BATTLEFIELD, playerA, "Island", 1);
        skipInitShuffling();
        addCard(Zone.LIBRARY, playerA, "Swamp");
        addCard(Zone.LIBRARY, playerB, "Mountain");
        addCard(Zone.LIBRARY, playerB, "Grizzly Bears"); // 2/2

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Vulcan Mind-Meld", playerB);
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);
        checkPlayableAbility("playable", 1, PhaseStep.PRECOMBAT_MAIN, playerA, "Play Mountain", true);
        checkPlayableAbility("not playable", 1, PhaseStep.PRECOMBAT_MAIN, playerA, "Play Swamp", false);
        playLand(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Mountain");
        checkPlayableAbility("not playable", 2, PhaseStep.PRECOMBAT_MAIN, playerB, "Cast Grizzly Bears", false);
        playLand(2, PhaseStep.PRECOMBAT_MAIN, playerB, "Swamp");
        castSpell(3, PhaseStep.PRECOMBAT_MAIN, playerA, "Grizzly Bears");

        setStrictChooseMode(true);
        setStopAt(3, PhaseStep.BEGIN_COMBAT);
        execute();

        assertPermanentCount(playerA, "Mountain", 1);
        assertPermanentCount(playerB, "Swamp", 1);
        assertPermanentCount(playerA, "Grizzly Bears", 1);
    }

    @Test
    public void test_OneCardInLibrary() {
        addCard(Zone.HAND, playerA, "Vulcan Mind-Meld");
        addCard(Zone.BATTLEFIELD, playerA, "Island", 1);
        removeAllCardsFromLibrary(playerA);
        removeAllCardsFromLibrary(playerB);
        addCard(Zone.LIBRARY, playerB, "Memnite", 1); // 1/1

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Vulcan Mind-Meld", playerB);
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Memnite");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertPermanentCount(playerA, "Memnite", 1);
    }
}
