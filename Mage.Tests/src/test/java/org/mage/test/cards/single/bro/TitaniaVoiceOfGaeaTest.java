package org.mage.test.cards.single.bro;

import mage.constants.PhaseStep;
import mage.constants.Zone;
import mage.game.permanent.Permanent;
import mage.view.CardView;
import org.junit.Assert;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestPlayerBase;

/**
 * @author JayDi85
 */
public class TitaniaVoiceOfGaeaTest extends CardTestPlayerBase {

    @Test
    public void test_LandCardsMilled_OneTrigger() {
        removeAllCardsFromLibrary(playerA);

        // Whenever one or more land cards are put into your graveyard from anywhere, you gain 2 life.
        addCard(Zone.BATTLEFIELD, playerA, "Titania, Voice of Gaea");
        //
        // Target player mills ten cards.
        addCard(Zone.HAND, playerA, "Glimpse the Unthinkable"); // {U}{B}
        addCard(Zone.BATTLEFIELD, playerA, "Island", 1);
        addCard(Zone.BATTLEFIELD, playerA, "Swamp", 1);
        //
        addCard(Zone.LIBRARY, playerA, "Forest", 2);
        addCard(Zone.LIBRARY, playerA, "Grizzly Bears", 1);

        // mill 2 lands and 1 creature at once
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Glimpse the Unthinkable", playerA);

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertGraveyardCount(playerA, "Forest", 2);
        assertLife(playerA, 20 + 2);
    }

    @Test
    public void test_OpponentLandCardsMilled_NoTrigger() {
        removeAllCardsFromLibrary(playerB);

        // Whenever one or more land cards are put into your graveyard from anywhere, you gain 2 life.
        addCard(Zone.BATTLEFIELD, playerA, "Titania, Voice of Gaea");
        //
        // Target player mills ten cards.
        addCard(Zone.HAND, playerA, "Glimpse the Unthinkable"); // {U}{B}
        addCard(Zone.BATTLEFIELD, playerA, "Island", 1);
        addCard(Zone.BATTLEFIELD, playerA, "Swamp", 1);
        //
        addCard(Zone.LIBRARY, playerB, "Forest", 2);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Glimpse the Unthinkable", playerB);

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertGraveyardCount(playerB, "Forest", 2);
        assertLife(playerA, 20);
        assertLife(playerB, 20);
    }

    @Test
    public void test_MeldWithArgoth_PreviewAndMeld() {
        // At the beginning of your upkeep, if there are four or more land cards in your graveyard and you both own
        // and control Titania, Voice of Gaea and a land named Argoth, Sanctum of Nature, exile them, then meld them
        // into Titania, Gaea Incarnate.
        addCard(Zone.HAND, playerA, "Titania, Voice of Gaea"); // {1}{G}{G}
        // (Melds with Titania, Voice of Gaea.)
        addCard(Zone.BATTLEFIELD, playerA, "Argoth, Sanctum of Nature");
        addCard(Zone.BATTLEFIELD, playerA, "Forest", 3);
        addCard(Zone.GRAVEYARD, playerA, "Forest", 4);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Titania, Voice of Gaea");
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);

        // Argoth, Sanctum of Nature / Titania, Voice of Gaea ruling:
        // A player prompted to name a card may name the combined back face, and each player has the right to know that
        // combined back face's characteristics at all times.
        // (2022-10-14)
        runCode("check meld back-face preview on both halves", 1, PhaseStep.PRECOMBAT_MAIN, playerA, (info, player, game) -> {
            Permanent argoth = getPermanent("Argoth, Sanctum of Nature", playerA);
            CardView argothView = new CardView(argoth, game);
            Assert.assertTrue("Argoth must allow switching to melded preview", argothView.canTransform());
            Assert.assertNotNull("Argoth must have melded second face", argothView.getSecondCardFace());
            Assert.assertEquals("Titania, Gaea Incarnate", argothView.getSecondCardFace().getName());
            Assert.assertEquals("Titania, Gaea Incarnate", argothView.getAlternateName());

            Permanent titania = getPermanent("Titania, Voice of Gaea", playerA);
            CardView titaniaView = new CardView(titania, game);
            Assert.assertTrue("Titania must allow switching to melded preview", titaniaView.canTransform());
            Assert.assertNotNull("Titania must have melded second face", titaniaView.getSecondCardFace());
            Assert.assertEquals("Titania, Gaea Incarnate", titaniaView.getSecondCardFace().getName());
            Assert.assertEquals("Titania, Gaea Incarnate", titaniaView.getAlternateName());
        });

        setChoice(playerA, "Argoth, Sanctum of Nature");

        setStrictChooseMode(true);
        setStopAt(3, PhaseStep.PRECOMBAT_MAIN);
        execute();

        assertPermanentCount(playerA, "Titania, Gaea Incarnate", 1);
        assertPermanentCount(playerA, "Titania, Voice of Gaea", 0);
        assertPermanentCount(playerA, "Argoth, Sanctum of Nature", 0);
    }
}
