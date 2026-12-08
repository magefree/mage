package org.mage.test.cards.replacement;

import mage.constants.PhaseStep;
import mage.constants.Zone;
import org.junit.Test;
import org.mage.test.player.TestPlayer;
import org.mage.test.serverside.base.CardTestPlayerBase;

/**
 * @author xenohedron, JayDi85
 */
public class MayCastTargetThenExileTest extends CardTestPlayerBase {

    private static final String spike = "Lava Spike"; // Sorcery {R}; deals 3 damage to target player or planeswalker

    @Test
    public void testWrexial() {
        String wrexial = "Wrexial, the Risen Deep"; // 5/8
        /* Whenever Wrexial, the Risen Deep deals combat damage to a player,
         * you may cast target instant or sorcery card from that player’s graveyard without paying its mana cost.
         * If that spell would be put into a graveyard, exile it instead.
         */
        addCard(Zone.BATTLEFIELD, playerA, wrexial);
        addCard(Zone.GRAVEYARD, playerB, spike);

        attack(1, playerA, wrexial, playerB);
        setChoice(playerA, true);
        addTarget(playerA, spike);
        addTarget(playerA, playerB);

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertLife(playerB, 20 - 5 - 3);
        assertExileCount(spike, 1);
    }

    @Test
    public void testForager() {
        String forager = "Halo Forager"; // 3/1
        /*
         * When Halo Forager enters the battlefield, you may pay {X}.
         * When you do, you may cast target instant or sorcery card with mana value X from a graveyard without paying its mana cost.
         * If that spell would be put into a graveyard, exile it instead.
         */
        addCard(Zone.HAND, playerA, forager);
        addCard(Zone.GRAVEYARD, playerB, spike);
        addCard(Zone.BATTLEFIELD, playerA, "Underground Sea", 4);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, forager);
        setChoice(playerA, true);
        setChoice(playerA, "X=1");
        addTarget(playerA, spike);
        setChoice(playerA, true);
        addTarget(playerA, playerB);

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertLife(playerB, 20 - 3);
        assertExileCount(spike, 1);
    }

    @Test
    public void testVohar() {
        String vohar = "Vohar, Vodalian Desecrator"; // 1/2
        /*
         * {2}, Sacrifice Vohar, Vodalian Desecrator: You may cast target instant or sorcery card from your graveyard this turn.
         * If that spell would be put into your graveyard, exile it instead. Activate only as a sorcery.
         */
        addCard(Zone.BATTLEFIELD, playerA, vohar);
        addCard(Zone.GRAVEYARD, playerA, spike);
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 3);

        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{2}, Sacrifice");
        addTarget(playerA, spike);
        castSpell(1, PhaseStep.POSTCOMBAT_MAIN, playerA, spike, playerB);

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertLife(playerB, 20 - 3);
        assertExileCount(spike, 1);
    }

    @Test
    public void testDreadhordeArcanist() {
        String arcanist = "Dreadhorde Arcanist"; // 1/3
        /*
         * Whenever Dreadhorde Arcanist attacks, you may cast target instant or sorcery card with mana value
         * less than or equal to Dreadhorde Arcanist’s power from your graveyard without paying its mana cost.
         * If that spell would be put into your graveyard, exile it instead.
         */
        addCard(Zone.BATTLEFIELD, playerA, arcanist);
        addCard(Zone.GRAVEYARD, playerA, spike);

        attack(1, playerA, arcanist, playerB);
        setChoice(playerA, true);
        addTarget(playerA, spike);
        addTarget(playerA, playerB);

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertLife(playerB, 20 - 1 - 3);
        assertExileCount(spike, 1);
    }

    @Test
    public void testChandra() {
        String chandra = "Chandra, Acolyte of Flame"; // 4 loyalty
        /*
         * −2: You may cast target instant or sorcery card with mana value 3 or less from your graveyard.
         * If that spell would be put into your graveyard, exile it instead.
         */
        addCard(Zone.BATTLEFIELD, playerA, chandra);
        addCard(Zone.GRAVEYARD, playerA, spike);
        addCard(Zone.BATTLEFIELD, playerA, "Mountain");

        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "-2: You may cast");
        addTarget(playerA, spike);
        setChoice(playerA, true);
        addTarget(playerA, playerB);

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertLife(playerB, 20 - 3);
        assertExileCount(spike, 1);
    }

    @Test
    public void test_Vohar_ReturnedToHandThenCastFromHand_GoesToGraveyard() {
        // {2}, Sacrifice this creature: You may cast target instant or sorcery card from your graveyard
        // this turn. If that spell would be put into your graveyard, exile it instead. Activate only as a sorcery.
        addCard(Zone.BATTLEFIELD, playerA, "Vohar, Vodalian Desecrator");
        addCard(Zone.BATTLEFIELD, playerA, "Island", 2);
        //
        // Return target instant or sorcery card from your graveyard to your hand.
        addCard(Zone.HAND, playerA, "Call to Mind"); // {2}{U}
        addCard(Zone.BATTLEFIELD, playerA, "Island", 3);
        //
        // Lava Spike deals 3 damage to target player or planeswalker.
        addCard(Zone.GRAVEYARD, playerA, "Lava Spike"); // {R}
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 1);

        activateManaAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Add {U}", 2);
        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{2}, Sacrifice");
        addTarget(playerA, "Lava Spike");
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);

        activateManaAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Add {U}", 3);
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Call to Mind", "Lava Spike");
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);

        castSpell(1, PhaseStep.POSTCOMBAT_MAIN, playerA, "Lava Spike", playerB);

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertLife(playerB, 20 - 3);
        assertGraveyardCount(playerA, "Lava Spike", 1);
        assertExileCount(playerA, "Lava Spike", 0);
    }

    @Test
    public void test_DireFleetDaredevil_PullFromEternitySameTurn_GoesToGraveyard() {
        // When this creature enters, exile target instant or sorcery card from an opponent's graveyard.
        // You may cast it this turn, and mana of any type can be spent to cast that spell.
        // If that spell would be put into a graveyard, exile it instead.
        addCard(Zone.HAND, playerA, "Dire Fleet Daredevil"); // {1}{R}
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 2);
        //
        // Put target face-up exiled card into its owner's graveyard.
        addCard(Zone.HAND, playerB, "Pull from Eternity"); // {W}
        addCard(Zone.BATTLEFIELD, playerB, "Plains", 1);
        // Lava Spike deals 3 damage to target player or planeswalker.
        addCard(Zone.GRAVEYARD, playerB, "Lava Spike");

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Dire Fleet Daredevil");
        addTarget(playerA, "Lava Spike");
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerB, "Pull from Eternity", "Lava Spike");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertGraveyardCount(playerB, "Lava Spike", 1);
        assertExileCount(playerB, "Lava Spike", 0);
    }

    @Test
    public void test_QuistisTrepe_CastAdventureThenMainSpellCounteredSameTurn_GoesToGraveyard() {
        // When Quistis Trepe enters, you may cast target instant or sorcery card from a graveyard,
        // and mana of any type can be spent to cast that spell.
        // If that spell would be put into a graveyard, exile it instead.
        addCard(Zone.HAND, playerA, "Quistis Trepe"); // {2}{U}
        addCard(Zone.BATTLEFIELD, playerA, "Island", 3);
        //
        // Twice Upon a Time {4}{U}{U} Sorcery (Cast only if you control two or more Doctors) //
        // Unlikely Meeting {2}{U} Sorcery — Adventure: Search your library for a Doctor card, reveal it, put it into your hand, then shuffle.
        addCard(Zone.GRAVEYARD, playerA, "Twice Upon a Time");
        addCard(Zone.BATTLEFIELD, playerA, "Island", 3); // pays Unlikely Meeting ({2}{U})
        addCard(Zone.BATTLEFIELD, playerA, "Island", 6); // pays Twice Upon a Time ({4}{U}{U})
        addCard(Zone.BATTLEFIELD, playerA, "The First Doctor");
        addCard(Zone.BATTLEFIELD, playerA, "The Second Doctor");
        //
        // Counter target spell.
        addCard(Zone.HAND, playerB, "Counterspell"); // {U}{U}
        addCard(Zone.BATTLEFIELD, playerB, "Island", 2);

        activateManaAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Add {U}", 3);
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Quistis Trepe");
        addTarget(playerA, "Twice Upon a Time");
        setChoice(playerA, true); // Cast Twice Upon a Time?
        setChoice(playerA, "Cast Unlikely Meeting");
        addTarget(playerA, TestPlayer.TARGET_SKIP);
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);

        castSpell(1, PhaseStep.POSTCOMBAT_MAIN, playerA, "Twice Upon a Time");
        castSpell(1, PhaseStep.POSTCOMBAT_MAIN, playerB, "Counterspell", "Twice Upon a Time", "Twice Upon a Time", StackClause.WHILE_ON_STACK);

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        assertGraveyardCount(playerA, "Twice Upon a Time", 1);
        assertExileCount(playerA, "Twice Upon a Time", 0);
    }

    @Test
    public void test_QuistisTrepe_FailedCastThenCastFromGraveyardAnotherWay_GoesToGraveyard() {
        // When Quistis Trepe enters, you may cast target instant or sorcery card from a graveyard,
        // and mana of any type can be spent to cast that spell.
        // If that spell would be put into a graveyard, exile it instead.
        addCard(Zone.HAND, playerA, "Quistis Trepe"); // {2}{U}
        addCard(Zone.BATTLEFIELD, playerA, "Island", 3); // pays Quistis Trepe only; no mana left to cast Lava Spike
        //
        // Each nonland card in your graveyard has escape. The escape cost is equal to the card's mana cost
        // plus exile three other cards from your graveyard.
        addCard(Zone.BATTLEFIELD, playerA, "Underworld Breach");
        // Lava Spike deals 3 damage to target player or planeswalker.
        addCard(Zone.GRAVEYARD, playerA, "Lava Spike"); // {R}
        addCard(Zone.GRAVEYARD, playerA, "Plains", 3); // escape fodder
        addCard(Zone.HAND, playerA, "Mountain"); // played later in postcombat main to cast Lava Spike via escape

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Quistis Trepe");
        addTarget(playerA, "Lava Spike");
        setChoice(playerA, true); // yes to cast Lava Spike, but cannot pay {R} so cast fails
        setChoice(playerA, "Cast Lava Spike"); // choose normal cast (fails for lack of mana)
        addTarget(playerA, playerB); // target chosen before mana payment fails

        playLand(1, PhaseStep.POSTCOMBAT_MAIN, playerA, "Mountain");
        castSpell(1, PhaseStep.POSTCOMBAT_MAIN, playerA, "Lava Spike with Escape", playerB);
        setChoice(playerA, "Plains^Plains^Plains"); // exile 3 other cards for escape

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertLife(playerB, 20 - 3);
        assertGraveyardCount(playerA, "Lava Spike", 1);
        assertExileCount(playerA, "Lava Spike", 0);
    }

    @Test
    public void test_DireFleetDaredevil_CastExiledSpell_ExiledInsteadOfGraveyard() {
        // When this creature enters, exile target instant or sorcery card from an opponent's graveyard.
        // You may cast it this turn, and mana of any type can be spent to cast that spell.
        // If that spell would be put into a graveyard, exile it instead.
        addCard(Zone.HAND, playerA, "Dire Fleet Daredevil"); // {1}{R}
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 2);
        addCard(Zone.BATTLEFIELD, playerA, "Island", 1); // pays Lava Spike ({R}) as any mana type
        //
        // Lava Spike deals 3 damage to target player or planeswalker.
        addCard(Zone.GRAVEYARD, playerB, "Lava Spike"); // {R}

        activateManaAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Add {R}", 2);
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Dire Fleet Daredevil");
        addTarget(playerA, "Lava Spike");
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);

        castSpell(1, PhaseStep.POSTCOMBAT_MAIN, playerA, "Lava Spike", playerB);

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertLife(playerB, 20 - 3);
        assertExileCount(playerB, "Lava Spike", 1);
        assertGraveyardCount(playerB, "Lava Spike", 0);
    }

    @Test
    public void test_NitaForumConciliator_CastExiledSpell_ExiledInsteadOfGraveyard() {
        // {2}, Sacrifice another creature: Exile target instant or sorcery card from an opponent's graveyard.
        // You may cast it this turn, and mana of any type can be spent to cast that spell.
        // If that spell would be put into a graveyard, exile it instead. Activate only as a sorcery.
        addCard(Zone.BATTLEFIELD, playerA, "Nita, Forum Conciliator");
        addCard(Zone.BATTLEFIELD, playerA, "Grizzly Bears"); // sacrifice fodder
        addCard(Zone.BATTLEFIELD, playerA, "Plains", 2); // pays {2}
        addCard(Zone.BATTLEFIELD, playerA, "Island", 1); // pays Lava Spike ({R}) as any mana type
        //
        // Lava Spike deals 3 damage to target player or planeswalker.
        addCard(Zone.GRAVEYARD, playerB, "Lava Spike"); // {R}

        activateManaAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Add {W}", 2);
        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{2}, Sacrifice", "Lava Spike");
        setChoice(playerA, "Grizzly Bears"); // sacrifice another creature
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);

        castSpell(1, PhaseStep.POSTCOMBAT_MAIN, playerA, "Lava Spike", playerB);

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertLife(playerB, 20 - 3);
        assertExileCount(playerB, "Lava Spike", 1);
        assertGraveyardCount(playerB, "Lava Spike", 0);
    }

    @Test
    public void test_FlotsamJetsam_CastSpellFromOpponentsGraveyard_ExiledInsteadOfGraveyard() {
        removeAllCardsFromLibrary(playerB);
        // Jetsam {4}{U/B}{U/B}: Each opponent mills three cards, then you may cast a spell from each opponent's
        // graveyard without paying its mana cost. If a spell cast this way would be put into a graveyard, exile it instead.
        addCard(Zone.HAND, playerA, "Flotsam // Jetsam");
        addCard(Zone.BATTLEFIELD, playerA, "Island", 6);
        //
        // Lava Spike deals 3 damage to target player or planeswalker.
        addCard(Zone.GRAVEYARD, playerB, "Lava Spike");

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Jetsam");
        addTarget(playerA, "Lava Spike"); // choose card from opponent's graveyard
        setChoice(playerA, true); // Cast spell without paying its mana cost (Lava Spike)?
        addTarget(playerA, playerB); // target for Lava Spike

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertLife(playerB, 20 - 3);
        assertExileCount(playerB, "Lava Spike", 1);
        assertGraveyardCount(playerB, "Lava Spike", 0);
    }

}
