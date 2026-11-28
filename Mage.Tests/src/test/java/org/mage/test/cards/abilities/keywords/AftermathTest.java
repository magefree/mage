package org.mage.test.cards.abilities.keywords;

import mage.abilities.common.SimpleStaticAbility;
import mage.abilities.effects.common.asthought.PlayFromNotOwnHandZoneAllEffect;
import mage.constants.Duration;
import mage.constants.PhaseStep;
import mage.constants.TargetController;
import mage.constants.Zone;
import mage.filter.StaticFilters;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestPlayerBase;

/**
 *
 * @author jeffwadsworth, JayDi85
 */
public class AftermathTest extends CardTestPlayerBase {

    @Test
    public void testCastFromGraveyard() {
        addCard(Zone.GRAVEYARD, playerA, "Spring // Mind", 1);
        /*
        Aftermath (Cast this spell only from your graveyard. Then exile it.)
        Draw two cards.
        */
        addCard(Zone.BATTLEFIELD, playerA, "Island", 6);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Mind");
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertExileCount(playerA, "Spring // Mind", 1);  // card is exiled after casting from graveyard
        assertHandCount(playerA, 2);  // two cards drawn
        
    }

    @Test
    public void test_CantCastFromHand() {
        // Spring {2}{G} - Search your library for a basic land card, put it onto the battlefield tapped, then shuffle.
        // Mind {4}{U}{U} - Aftermath. Draw two cards.
        addCard(Zone.HAND, playerA, "Spring // Mind");
        addCard(Zone.BATTLEFIELD, playerA, "Island", 6);
        addCard(Zone.BATTLEFIELD, playerA, "Forest", 3);

        checkPlayableAbility("first half", 1, PhaseStep.PRECOMBAT_MAIN, playerA, "Cast Spring", true);
        checkPlayableAbility("aftermath half", 1, PhaseStep.PRECOMBAT_MAIN, playerA, "Cast Mind", false);

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();
    }

    @Test
    public void test_CantCastFromOpponentsGraveyard() {
        // Mind {4}{U}{U} - Aftermath. Draw two cards.
        addCard(Zone.GRAVEYARD, playerB, "Spring // Mind");
        //
        addCard(Zone.BATTLEFIELD, playerA, "Island", 6);

        // you may cast this half from your graveyard
        checkPlayableAbility("opponent's graveyard", 1, PhaseStep.PRECOMBAT_MAIN, playerA, "Cast Mind", false);

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();
    }

    @Test
    public void test_CastFromOpponentsGraveyard_WithPlayPermission() {
        // 702.127a ... "This half of this split card can't be cast from any zone other than a graveyard"

        // you may play cards from any graveyard
        addCustomCardWithAbility("play from any graveyard", playerA, new SimpleStaticAbility(
                new PlayFromNotOwnHandZoneAllEffect(
                        StaticFilters.FILTER_CARD, Zone.GRAVEYARD, false, TargetController.YOU, Duration.WhileOnBattlefield
                )
        ));
        addCard(Zone.BATTLEFIELD, playerA, "Island", 6);
        //
        // Mind {4}{U}{U} - Aftermath. Draw two cards.
        addCard(Zone.GRAVEYARD, playerB, "Spring // Mind");

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Mind");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertHandCount(playerA, 2);
        assertExileCount(playerB, "Spring // Mind", 1);
    }

    @Test
    public void test_CantCastFromExile_WithPlayPermission() {
        // you may play cards from exile
        addCustomCardWithAbility("play from exile", playerA, new SimpleStaticAbility(
                new PlayFromNotOwnHandZoneAllEffect(
                        StaticFilters.FILTER_CARD, Zone.EXILED, false, TargetController.YOU, Duration.WhileOnBattlefield
                )
        ));
        addCard(Zone.BATTLEFIELD, playerA, "Island", 6);
        addCard(Zone.BATTLEFIELD, playerA, "Forest", 3);
        //
        // Spring {2}{G} - Search your library for a basic land card, put it onto the battlefield tapped, then shuffle.
        // Mind {4}{U}{U} - Aftermath. Draw two cards.
        addCard(Zone.EXILED, playerA, "Spring // Mind");

        // can't be cast from any zone other than a graveyard
        checkPlayableAbility("first half", 1, PhaseStep.PRECOMBAT_MAIN, playerA, "Cast Spring", true);
        checkPlayableAbility("aftermath half", 1, PhaseStep.PRECOMBAT_MAIN, playerA, "Cast Mind", false);

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();
    }

    @Test
    public void test_CastFirstHalfFromGraveyard_WithPlayPermission_NotExiled() {
        removeAllCardsFromLibrary(playerA);
        addCard(Zone.LIBRARY, playerA, "Forest");

        // you may play cards from any graveyard
        addCustomCardWithAbility("play from any graveyard", playerA, new SimpleStaticAbility(
                new PlayFromNotOwnHandZoneAllEffect(
                        StaticFilters.FILTER_CARD, Zone.GRAVEYARD, false, TargetController.YOU, Duration.WhileOnBattlefield
                )
        ));
        addCard(Zone.BATTLEFIELD, playerA, "Forest", 3);
        //
        // Spring {2}{G} - Search your library for a basic land card, put it onto the battlefield tapped, then shuffle.
        // Mind {4}{U}{U} - Aftermath. Draw two cards.
        addCard(Zone.GRAVEYARD, playerA, "Spring // Mind");

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Spring");
        addTarget(playerA, "Forest"); // search basic land

        // only the aftermath half is exiled after a cast from a graveyard
        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertPermanentCount(playerA, "Forest", 3 + 1);
        assertGraveyardCount(playerA, "Spring // Mind", 1);
    }

    @Test
    public void test_CastFromHandByEffect_OnlyLeftHalfCastable() {
        // When Mindclaw Shaman enters, target opponent reveals their hand. You may cast an instant or sorcery card
        // from it without paying its mana cost.
        addCard(Zone.HAND, playerA, "Mindclaw Shaman"); // {4}{R}
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 5);
        //
        // Cut {1}{R} (Sorcery): Cut deals 4 damage to target creature.
        // Ribbons {X}{B}{B} (Sorcery, Aftermath): Each opponent loses X life.
        addCard(Zone.HAND, playerB, "Cut // Ribbons");
        addCard(Zone.BATTLEFIELD, playerB, "Grizzly Bears"); // bear 2/2

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Mindclaw Shaman");
        addTarget(playerA, playerB);
        setChoice(playerA, true); // confirm casting Cut // Ribbons (only Cut is legal from hand, no half choice)
        addTarget(playerA, "Grizzly Bears"); // Cut target

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertPermanentCount(playerA, "Mindclaw Shaman", 1);
        assertGraveyardCount(playerB, "Cut // Ribbons", 1);
        assertGraveyardCount(playerB, "Grizzly Bears", 1);
    }

    @Test
    public void test_CastCopyFromExile_OnlyLeftHalfCastable() {
        // Exile target card that's an instant or sorcery from your graveyard. For each card exiled this way,
        // copy it, and you may cast the copy without paying its mana cost. Exile Mizzix's Mastery.
        addCard(Zone.HAND, playerA, "Mizzix's Mastery"); // {3}{R}
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 4);
        //
        // Cut {1}{R} (Sorcery): Cut deals 4 damage to target creature.
        // Ribbons {X}{B}{B} (Sorcery, Aftermath): Each opponent loses X life.
        addCard(Zone.GRAVEYARD, playerA, "Cut // Ribbons");
        addCard(Zone.BATTLEFIELD, playerB, "Grizzly Bears"); // bear 2/2

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Mizzix's Mastery", "Cut // Ribbons");
        addTarget(playerA, "Cut // Ribbons"); // choose copy to cast from exile (only Cut is legal, no half choice)
        addTarget(playerA, "Grizzly Bears"); // Cut target

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertExileCount(playerA, "Mizzix's Mastery", 1);
        assertExileCount(playerA, "Cut // Ribbons", 1);
        assertGraveyardCount(playerB, "Grizzly Bears", 1);
    }

    @Test
    public void test_CastFromHandByElectrodominance_OnlyLeftHalfCastable() {
        // Electrodominance deals X damage to any target. You may cast a spell with mana value X or less
        // from your hand without paying its mana cost.
        addCard(Zone.HAND, playerA, "Electrodominance"); // {X}{R}{R}
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 4); // X=2
        //
        // Cut {1}{R} (Sorcery, MV 2): Cut deals 4 damage to target creature.
        // Ribbons {X}{B}{B} (Sorcery, MV 2, Aftermath): Each opponent loses X life.
        addCard(Zone.HAND, playerA, "Cut // Ribbons");
        addCard(Zone.BATTLEFIELD, playerB, "Grizzly Bears"); // bear 2/2

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Electrodominance", playerB);
        setChoice(playerA, "X=2");
        setChoice(playerA, true); // confirm casting Cut // Ribbons (only Cut is legal from hand, no half choice)
        addTarget(playerA, "Grizzly Bears"); // Cut target

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertLife(playerB, 20 - 2);
        assertGraveyardCount(playerA, "Cut // Ribbons", 1);
        assertGraveyardCount(playerB, "Grizzly Bears", 1);
    }

    @Test
    public void test_CastFromGraveyardByEffect_CanCastLeftHalf() {
        removeAllCardsFromLibrary(playerA);
        addCard(Zone.LIBRARY, playerA, "Forest");

        // When Torrential Gearhulk enters, you may cast target instant card from your graveyard without paying
        // its mana cost. If that spell would be put into your graveyard, exile it instead.
        addCard(Zone.HAND, playerA, "Torrential Gearhulk"); // {4}{U}{U}
        addCard(Zone.BATTLEFIELD, playerA, "Island", 6);
        //
        // Spring {2}{G} (Sorcery): Search your library for a basic land card, put it onto the battlefield tapped, then shuffle.
        // Mind {4}{U}{U} (Instant, Aftermath): Draw two cards.
        addCard(Zone.GRAVEYARD, playerA, "Spring // Mind");

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Torrential Gearhulk");
        addTarget(playerA, "Spring // Mind");
        setChoice(playerA, true); // cast Spring // Mind
        setChoice(playerA, "Cast Spring"); // both halves are castable from graveyard
        addTarget(playerA, "Forest"); // search basic land

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertPermanentCount(playerA, "Torrential Gearhulk", 1);
        assertPermanentCount(playerA, "Forest", 1);
        assertExileCount(playerA, "Spring // Mind", 1);
    }

    @Test
    public void test_CastFromGraveyardByEffect_CanCastAftermathHalf() {
        // When Torrential Gearhulk enters, you may cast target instant card from your graveyard without paying
        // its mana cost. If that spell would be put into your graveyard, exile it instead.
        addCard(Zone.HAND, playerA, "Torrential Gearhulk"); // {4}{U}{U}
        addCard(Zone.BATTLEFIELD, playerA, "Island", 6);
        //
        // Spring {2}{G} (Sorcery): Search your library for a basic land card, put it onto the battlefield tapped, then shuffle.
        // Mind {4}{U}{U} (Instant, Aftermath): Draw two cards.
        addCard(Zone.GRAVEYARD, playerA, "Spring // Mind");

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Torrential Gearhulk");
        addTarget(playerA, "Spring // Mind");
        setChoice(playerA, true); // cast Spring // Mind
        setChoice(playerA, "Cast Mind"); // both halves are castable from graveyard
        setChoice(playerA, "Mind"); // choose Aftermath exile replacement effect over Gearhulk's

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertPermanentCount(playerA, "Torrential Gearhulk", 1);
        assertHandCount(playerA, 2);
        assertExileCount(playerA, "Spring // Mind", 1);
    }
}
