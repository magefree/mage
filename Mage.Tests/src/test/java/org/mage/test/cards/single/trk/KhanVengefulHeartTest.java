package org.mage.test.cards.single.trk;

import mage.constants.PhaseStep;
import mage.constants.Zone;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestPlayerBase;

/**
 * @author PedroSeraggi, JayDi85
 */
public class KhanVengefulHeartTest extends CardTestPlayerBase {

    @Test
    public void test_EntersSacrificeArtifact_DrawsTwoCards() {
        // When Khan enters, you may sacrifice another creature or artifact. If you do, draw two cards.
        addCard(Zone.HAND, playerA, "Khan, Vengeful Heart"); // {2}{B}{B} 5/3
        addCard(Zone.BATTLEFIELD, playerA, "Swamp", 4); // for Khan
        //
        addCard(Zone.BATTLEFIELD, playerA, "Sol Ring"); // artifact to sacrifice

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Khan, Vengeful Heart");
        setChoice(playerA, true); // sacrifice another creature or artifact? -> yes
        setChoice(playerA, "Sol Ring"); // sacrifice Sol Ring

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertPermanentCount(playerA, "Khan, Vengeful Heart", 1);
        assertGraveyardCount(playerA, "Sol Ring", 1);
        assertHandCount(playerA, 2);
    }

    @Test
    public void test_EntersSacrificeAnotherCreature_DrawsTwoCards() {
        // When Khan enters, you may sacrifice another creature or artifact. If you do, draw two cards.
        addCard(Zone.HAND, playerA, "Khan, Vengeful Heart"); // {2}{B}{B} 5/3
        addCard(Zone.BATTLEFIELD, playerA, "Swamp", 4); // for Khan
        //
        addCard(Zone.BATTLEFIELD, playerA, "Grizzly Bears"); // 2/2 another creature to sacrifice

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Khan, Vengeful Heart");
        setChoice(playerA, true); // sacrifice another creature or artifact? -> yes
        setChoice(playerA, "Grizzly Bears"); // sacrifice Grizzly Bears

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertPermanentCount(playerA, "Khan, Vengeful Heart", 1);
        assertGraveyardCount(playerA, "Grizzly Bears", 1);
        assertHandCount(playerA, 2);
    }

    @Test
    public void test_EntersDeclineSacrifice_DrawsNoCards() {
        // When Khan enters, you may sacrifice another creature or artifact. If you do, draw two cards.
        addCard(Zone.HAND, playerA, "Khan, Vengeful Heart"); // {2}{B}{B} 5/3
        addCard(Zone.BATTLEFIELD, playerA, "Swamp", 4); // for Khan
        //
        addCard(Zone.BATTLEFIELD, playerA, "Sol Ring"); // artifact kept on battlefield

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Khan, Vengeful Heart");
        setChoice(playerA, false); // sacrifice another creature or artifact? -> no

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertPermanentCount(playerA, "Khan, Vengeful Heart", 1);
        assertPermanentCount(playerA, "Sol Ring", 1);
        assertHandCount(playerA, 0);
    }

    @Test
    public void test_EntersWithNoOtherCreatureOrArtifact_CannotSacrificeSelfOrEnchantment() {
        // When Khan enters, you may sacrifice another creature or artifact. If you do, draw two cards.
        addCard(Zone.HAND, playerA, "Khan, Vengeful Heart"); // {2}{B}{B} 5/3
        addCard(Zone.BATTLEFIELD, playerA, "Swamp", 4); // for Khan
        //
        addCard(Zone.BATTLEFIELD, playerA, "Glorious Anthem"); // enchantment (not creature or artifact)

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Khan, Vengeful Heart");
        // Strict mode: no legal sacrifice candidate exists, so no prompt is offered

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertPermanentCount(playerA, "Khan, Vengeful Heart", 1);
        assertPermanentCount(playerA, "Glorious Anthem", 1);
        assertHandCount(playerA, 0);
    }

    @Test
    public void test_CastFromExile_PaysCostsAndFollowsTimingRules() {
        // Khan, Vengeful Heart ruling:
        // You pay all costs and follow all timing rules when casting Khan from exile.
        // (2026-10-07)

        // You may cast this card from exile.
        addCard(Zone.EXILED, playerA, "Khan, Vengeful Heart"); // {2}{B}{B} 5/3
        addCard(Zone.BATTLEFIELD, playerA, "Swamp", 3); // 3 mana (not enough yet)
        addCard(Zone.HAND, playerA, "Swamp"); // 4th land played on turn 1

        checkPlayableAbility("not enough mana", 1, PhaseStep.PRECOMBAT_MAIN, playerA, "Cast Khan, Vengeful Heart", false);
        playLand(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Swamp");
        checkPlayableAbility("playable on your main with 4 mana", 1, PhaseStep.PRECOMBAT_MAIN, playerA, "Cast Khan, Vengeful Heart", true);

        // Cannot cast creature from exile on opponent's turn (sorcery timing)
        checkPlayableAbility("not playable on opponent's turn", 2, PhaseStep.PRECOMBAT_MAIN, playerA, "Cast Khan, Vengeful Heart", false);

        // Turn 3: cast Khan from exile paying {2}{B}{B}
        castSpell(3, PhaseStep.PRECOMBAT_MAIN, playerA, "Khan, Vengeful Heart");

        setStrictChooseMode(true);
        setStopAt(3, PhaseStep.END_TURN);
        execute();

        assertPermanentCount(playerA, "Khan, Vengeful Heart", 1);
        assertExileCount(playerA, "Khan, Vengeful Heart", 0);
        assertTappedCount("Swamp", true, 4);
    }

    @Test
    public void test_ExiledFaceUpByRemoval_OwnerCanRecastFromExile() {
        // You may cast this card from exile.
        addCard(Zone.BATTLEFIELD, playerA, "Khan, Vengeful Heart"); // {2}{B}{B} 5/3
        addCard(Zone.BATTLEFIELD, playerA, "Swamp", 4); // for recasting Khan from exile
        //
        // Exile target creature. Its controller gains life equal to its power.
        addCard(Zone.HAND, playerB, "Swords to Plowshares"); // {W}
        addCard(Zone.BATTLEFIELD, playerB, "Plains", 1); // for Swords to Plowshares

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerB, "Swords to Plowshares", "Khan, Vengeful Heart");
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);

        castSpell(1, PhaseStep.POSTCOMBAT_MAIN, playerA, "Khan, Vengeful Heart");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertLife(playerA, 20 + 5); // Swords to Plowshares life gain
        assertPermanentCount(playerA, "Khan, Vengeful Heart", 1);
        assertExileCount(playerA, "Khan, Vengeful Heart", 0);
    }

    @Test
    public void test_OpponentCannotCastYourExiledKhan() {
        // You may cast this card from exile.
        addCard(Zone.EXILED, playerA, "Khan, Vengeful Heart"); // {2}{B}{B} owned by playerA
        //
        addCard(Zone.BATTLEFIELD, playerB, "Swamp", 4); // mana for opponent

        checkPlayableAbility("opponent cannot cast playerA's exiled Khan", 2, PhaseStep.PRECOMBAT_MAIN, playerB, "Cast Khan, Vengeful Heart", false);

        setStrictChooseMode(true);
        setStopAt(2, PhaseStep.END_TURN);
        execute();

        assertExileCount(playerA, "Khan, Vengeful Heart", 1);
        assertPermanentCount(playerB, "Khan, Vengeful Heart", 0);
    }

    @Test
    public void test_InGraveyard_CannotCastFromGraveyard() {
        // You may cast this card from exile.
        addCard(Zone.GRAVEYARD, playerA, "Khan, Vengeful Heart"); // {2}{B}{B} in graveyard, not exile
        addCard(Zone.BATTLEFIELD, playerA, "Swamp", 4); // mana

        checkPlayableAbility("cannot cast from graveyard", 1, PhaseStep.PRECOMBAT_MAIN, playerA, "Cast Khan, Vengeful Heart", false);

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertGraveyardCount(playerA, "Khan, Vengeful Heart", 1);
        assertPermanentCount(playerA, "Khan, Vengeful Heart", 0);
    }

    @Test
    public void test_ExiledFaceDown_CannotCastFromExile() {
        removeAllCardsFromLibrary(playerA);
        skipInitShuffling();

        // You may cast this card from exile.
        addCard(Zone.LIBRARY, playerA, "Khan, Vengeful Heart"); // {2}{B}{B} exiled face down
        addCard(Zone.BATTLEFIELD, playerA, "Swamp", 4); // mana to cast if wrongly allowed
        //
        // {T}: Each player exiles the top card of their library face down.
        addCard(Zone.BATTLEFIELD, playerA, "Pyxis of Pandemonium");

        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Each player exiles");
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);

        checkPlayableAbility("face-down exiled Khan has no abilities and cannot be cast", 1, PhaseStep.POSTCOMBAT_MAIN, playerA, "Cast Khan, Vengeful Heart", false);

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertExileCount(playerA, "Khan, Vengeful Heart", 1);
        assertPermanentCount(playerA, "Khan, Vengeful Heart", 0);
    }
}
