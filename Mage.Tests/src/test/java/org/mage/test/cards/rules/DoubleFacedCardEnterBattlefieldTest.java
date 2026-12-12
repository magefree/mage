package org.mage.test.cards.rules;

import mage.abilities.Ability;
import mage.abilities.common.SimpleActivatedAbility;
import mage.abilities.costs.mana.GenericManaCost;
import mage.abilities.effects.OneShotEffect;
import mage.constants.EmptyNames;
import mage.constants.Outcome;
import mage.constants.PhaseStep;
import mage.constants.PutCards;
import mage.constants.Zone;
import mage.game.Game;
import mage.players.Player;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestPlayerBase;

/**
 * 712.9
 * A player playing a modal double-faced card or a copy of a modal double-faced card as a land
 * chooses one of its faces that's a land before putting it onto the battlefield. It enters the
 * battlefield with that face up. See rule 305, "Lands."
 * <p>
 * 712.10
 * By default, a resolving double-faced spell that becomes a permanent is put onto the battlefield
 * with the same face up that was face up on the stack. (See rule 701.27j.)
 * <p>
 * 712.11
 * A double-faced card put onto the battlefield from a zone other than the stack enters the
 * battlefield with its front face up by default.
 * <p>
 * 712.11a
 * If a spell or ability puts a double-faced card onto the battlefield "transformed" or
 * "converted," it enters the battlefield with its back face up. If a player is instructed to put a
 * card that isn't a double-faced card onto the battlefield transformed or converted, that card
 * stays in its current zone.
 * <p>
 * 712.11b
 * If a player is instructed to put a double-faced card onto the battlefield with an instant or
 * sorcery face up, that card stays in its current zone. If that zone is the stack, that card is
 * put into its owner's graveyard instead.
 * <p>
 * 712.12a
 * While face down, a double-faced permanent can't transform or convert. If it's turned face up, it
 * will have its front face up.
 *
 * @author JayDi85
 */
public class DoubleFacedCardEnterBattlefieldTest extends CardTestPlayerBase {

    @Test
    public void test_PutTransformed_TransformingDoubleFaced_EntersBackFaceUp() {
        // Jace, Vryn's Prodigy ruling:
        // A double-faced card enters the battlefield with its front face up by default, unless a spell
        // or ability instructs you to put it onto the battlefield transformed, in which case it enters
        // with its back face up.
        // (2015-06-22)

        // {T}: Draw a card, then discard a card. If there are five or more cards in your graveyard,
        // exile Jace, then return him to the battlefield transformed under his owner's control.
        addCard(Zone.BATTLEFIELD, playerA, "Jace, Vryn's Prodigy");
        //
        addCard(Zone.GRAVEYARD, playerA, "Grizzly Bears", 4);
        addCard(Zone.HAND, playerA, "Mountain");

        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Draw a card");
        setChoice(playerA, "Mountain"); // discard 5th card to graveyard

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        assertPermanentCount(playerA, "Jace, Telepath Unbound", 1);
        assertPermanentCount(playerA, "Jace, Vryn's Prodigy", 0);
        assertExileCount(playerA, "Jace, Vryn's Prodigy", 0);
    }

    @Test
    public void test_PutTransformed_ModalDoubleFaced_EntersBackFaceUp() {
        // Eddie Brock ruling:
        // A modal double-faced card can be transformed or be put onto the battlefield transformed. This
        // is a change from previous rules. If an effect instructs you to transform a modal double-faced
        // card on the battlefield, it transforms only if its other face has a permanent type (that is,
        // if its other face isn't an instant or sorcery). If it doesn't, it simply won't transform.
        // Similarly, if an effect attempts to put a modal double-faced card onto the battlefield
        // transformed, it will enter transformed if its back face has a permanent type. If it doesn't,
        // it will simply stay in its current zone.
        // (2025-09-19)

        // Front face: Eddie Brock {2}{B} (Creature - Human Hero Villain)
        // Back face: Venom, Lethal Protector {3}{B}{R}{G} (Creature - Symbiote Hero Villain)
        addCard(Zone.BATTLEFIELD, playerA, "Eddie Brock");
        //
        // Enchant creature. As this Aura enters, choose a creature.
        // Enchanted creature is a copy of the chosen creature.
        addCard(Zone.HAND, playerA, "Metamorphic Alteration"); // {1}{U}
        addCard(Zone.BATTLEFIELD, playerA, "Island", 2);
        //
        // {T}: Draw a card, then discard a card. If there are five or more cards in your graveyard,
        // exile Jace, then return him to the battlefield transformed under his owner's control.
        addCard(Zone.BATTLEFIELD, playerB, "Jace, Vryn's Prodigy");
        addCard(Zone.GRAVEYARD, playerA, "Grizzly Bears", 4);
        addCard(Zone.HAND, playerA, "Mountain");

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Metamorphic Alteration", "Eddie Brock");
        setChoice(playerA, "Jace, Vryn's Prodigy"); // creature to copy
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);

        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Draw a card");
        setChoice(playerA, "Mountain"); // discard 5th card to graveyard

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        assertPermanentCount(playerA, "Venom, Lethal Protector", 1);
        assertPermanentCount(playerA, "Eddie Brock", 0);
        assertExileCount(playerA, "Eddie Brock", 0);
    }

    @Test
    public void test_PutTransformed_ModalDoubleFacedInstantBackFace_StaysInExile() {
        // Eddie Brock ruling:
        // A modal double-faced card can be transformed or be put onto the battlefield transformed. This
        // is a change from previous rules. If an effect instructs you to transform a modal double-faced
        // card on the battlefield, it transforms only if its other face has a permanent type (that is,
        // if its other face isn't an instant or sorcery). If it doesn't, it simply won't transform.
        // Similarly, if an effect attempts to put a modal double-faced card onto the battlefield
        // transformed, it will enter transformed if its back face has a permanent type. If it doesn't,
        // it will simply stay in its current zone.
        // (2025-09-19)

        // Front face: Flamescroll Celebrant (Creature)
        // Back face: Revel in Silence (Instant)
        addCard(Zone.BATTLEFIELD, playerA, "Flamescroll Celebrant");
        //
        // Enchant creature. As this Aura enters, choose a creature.
        // Enchanted creature is a copy of the chosen creature.
        addCard(Zone.HAND, playerA, "Metamorphic Alteration"); // {1}{U}
        addCard(Zone.BATTLEFIELD, playerA, "Island", 2);
        //
        // {T}: Draw a card, then discard a card. If there are five or more cards in your graveyard,
        // exile Jace, then return him to the battlefield transformed under his owner's control.
        addCard(Zone.BATTLEFIELD, playerB, "Jace, Vryn's Prodigy");
        addCard(Zone.GRAVEYARD, playerA, "Grizzly Bears", 4);
        addCard(Zone.HAND, playerA, "Mountain");

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Metamorphic Alteration", "Flamescroll Celebrant");
        setChoice(playerA, "Jace, Vryn's Prodigy"); // creature to copy
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);

        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Draw a card");
        setChoice(playerA, "Mountain"); // discard 5th card to graveyard

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        assertPermanentCount(playerA, "Flamescroll Celebrant", 0);
        assertPermanentCount(playerA, "Revel in Silence", 0);
        assertExileCount(playerA, "Flamescroll Celebrant", 1);
    }

    @Test
    public void test_PutTransformed_NonDoubleFaced_StaysInExile() {
        // Altered Ego ruling:
        // If you copy a double-faced creature, Altered Ego will be a copy of the face that's up when
        // Altered Ego enters. Because Altered Ego is not a double-faced card, it won't be able to
        // transform. If an effect instructs you to return it to the battlefield transformed when it
        // leaves the battlefield, it won't return and will remain in its new zone.
        // (2025-01-24)
        //
        // Nicol Bolas, the Ravager ruling:
        // If another permanent that isn't a double-faced card (such as Mirror Image) becomes a copy of
        // Nicol Bolas, the Ravager, activating the ability to exile it and return it transformed will
        // only exile it. It won't return to the battlefield at all.
        // (2018-07-13)

        // You may have Altered Ego enter the battlefield as a copy of any creature on the battlefield,
        // except it enters with an additional X +1/+1 counters on it.
        addCard(Zone.HAND, playerA, "Altered Ego"); // {X}{2}{G}{U}
        addCard(Zone.BATTLEFIELD, playerA, "Forest", 2);
        addCard(Zone.BATTLEFIELD, playerA, "Island", 2);
        //
        // {4}{U}{B}{R}: Exile Nicol Bolas, the Ravager, then return him to the battlefield transformed
        // under his owner's control. Activate only as a sorcery.
        addCard(Zone.BATTLEFIELD, playerB, "Nicol Bolas, the Ravager");
        addCard(Zone.BATTLEFIELD, playerA, "Island", 5);
        addCard(Zone.BATTLEFIELD, playerA, "Swamp", 1);
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 1);

        activateManaAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Add {G}", 2);
        activateManaAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Add {U}", 2);
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Altered Ego");
        setChoice(playerA, "X=0"); // no additional counters
        setChoice(playerA, true); // enter as copy
        setChoice(playerA, "Nicol Bolas, the Ravager"); // creature to copy
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);

        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{4}{U}{B}{R}: Exile");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        assertPermanentCount(playerA, "Altered Ego", 0);
        assertPermanentCount(playerA, "Nicol Bolas, the Ravager", 0);
        assertPermanentCount(playerA, "Nicol Bolas, the Arisen", 0);
        assertExileCount(playerA, "Altered Ego", 1);
    }

    @Test
    public void test_PutTransformed_MultipleCards_DoubleFacedAndNonDoubleFaced() {
        // Eddie Brock ruling:
        // A modal double-faced card can be transformed or be put onto the battlefield transformed. This
        // is a change from previous rules. If an effect instructs you to transform a modal double-faced
        // card on the battlefield, it transforms only if its other face has a permanent type (that is,
        // if its other face isn't an instant or sorcery). If it doesn't, it simply won't transform.
        // Similarly, if an effect attempts to put a modal double-faced card onto the battlefield
        // transformed, it will enter transformed if its back face has a permanent type. If it doesn't,
        // it will simply stay in its current zone.
        // (2025-09-19)

        // Custom effect: put all cards from your graveyard onto the battlefield transformed.
        addCustomCardWithAbility("Return All Transformed", playerA, new SimpleActivatedAbility(
                new OneShotEffect(Outcome.PutCardInPlay) {
                    @Override
                    public OneShotEffect copy() {
                        return this;
                    }

                    @Override
                    public boolean apply(Game game, Ability source) {
                        Player controller = game.getPlayer(source.getControllerId());
                        return controller != null && PutCards.BATTLEFIELD_TRANSFORMED.moveCards(
                                controller, controller.getGraveyard(), source, game
                        );
                    }
                },
                new GenericManaCost(0)
        ));
        //
        // Nonmodal DFC: Delver of Secrets // Insectile Aberration (permanent back face)
        addCard(Zone.GRAVEYARD, playerA, "Delver of Secrets");
        // Modal DFC: Eddie Brock // Venom, Lethal Protector (permanent back face)
        addCard(Zone.GRAVEYARD, playerA, "Eddie Brock");
        // Modal DFC: Flamescroll Celebrant // Revel in Silence (instant back face)
        addCard(Zone.GRAVEYARD, playerA, "Flamescroll Celebrant");
        // Non-DFC creature
        addCard(Zone.GRAVEYARD, playerA, "Grizzly Bears");

        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{0}:");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        assertPermanentCount(playerA, "Insectile Aberration", 1);
        assertPermanentCount(playerA, "Delver of Secrets", 0);
        assertPermanentCount(playerA, "Venom, Lethal Protector", 1);
        assertPermanentCount(playerA, "Eddie Brock", 0);
        assertPermanentCount(playerA, "Flamescroll Celebrant", 0);
        assertGraveyardCount(playerA, "Flamescroll Celebrant", 1);
        assertPermanentCount(playerA, "Grizzly Bears", 0);
        assertGraveyardCount(playerA, "Grizzly Bears", 1);
    }

    @Test
    public void test_InstantSpellFlicker_BackFaceDoubleFaced_EntersFrontFaceUp() {
        // Alrund, God of the Cosmos ruling:
        // If an effect puts a double-faced card onto the battlefield, it enters with its front face
        // up. If that front face can't be put onto the battlefield, it doesn't enter the battlefield.
        // (2021-02-05)

        // Front face: Alrund, God of the Cosmos {3}{U}{U} (Creature)
        // Back face: Hakka, Whispering Raven {1}{U} (Creature)
        addCard(Zone.HAND, playerA, "Alrund, God of the Cosmos"); // cast back face {1}{U}
        addCard(Zone.BATTLEFIELD, playerA, "Island", 2);
        //
        // Exile target creature you control, then return that card to the battlefield under its
        // owner's control. If a Pirate was exiled this way, draw a card.
        addCard(Zone.HAND, playerA, "Siren's Ruse"); // {1}{U}
        addCard(Zone.BATTLEFIELD, playerA, "Island", 2);

        activateManaAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Add {U}", 2);
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Hakka, Whispering Raven");
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);
        checkPermanentCount("back face on battlefield", 1, PhaseStep.PRECOMBAT_MAIN, playerA, "Hakka, Whispering Raven", 1);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Siren's Ruse", "Hakka, Whispering Raven");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        assertPermanentCount(playerA, "Alrund, God of the Cosmos", 1);
        assertPermanentCount(playerA, "Hakka, Whispering Raven", 0);
    }

    @Test
    public void test_PlayModalDoubleFacedLand_BackFace_EntersBackFaceUp() {
        // Sejiri Shelter ruling:
        // To determine whether it is legal to play a modal double-faced card, consider only the
        // characteristics of the face you're playing and ignore the other face's characteristics.
        // (2020-09-25)

        // Front face: Sejiri Shelter (Instant)
        // Back face: Sejiri Glacier (Land, enters tapped)
        addCard(Zone.HAND, playerA, "Sejiri Shelter");

        playLand(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Sejiri Glacier");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        assertPermanentCount(playerA, "Sejiri Glacier", 1);
        assertTapped("Sejiri Glacier", true);
        assertPermanentCount(playerA, "Sejiri Shelter", 0);
    }

    @Test
    public void test_CastModalDoubleFacedPermanentSpell_BackFace_EntersBackFaceUp() {
        // Toralf, God of Fury ruling:
        // To determine whether it is legal to play a modal double-faced card, consider only the
        // characteristics of the face you're playing and ignore the other face's characteristics.
        // (2021-02-05)

        // Front face: Toralf, God of Fury {2}{R}{R} (Creature)
        // Back face: Toralf's Hammer {1}{R} (Artifact - Equipment)
        addCard(Zone.HAND, playerA, "Toralf, God of Fury"); // back face {1}{R}
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 2);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Toralf's Hammer");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        assertPermanentCount(playerA, "Toralf's Hammer", 1);
        assertPermanentCount(playerA, "Toralf, God of Fury", 0);
    }

    @Test
    public void test_FlickerModalDoubleFaced_InstantFrontFace_StaysInExile() {
        // Sejiri Shelter ruling:
        // If an effect puts a double-faced card onto the battlefield, it enters with its front face
        // up. If that front face can't be put onto the battlefield, it doesn't enter the battlefield.
        // (2020-09-25)

        // Front face: Sejiri Shelter (Instant)
        // Back face: Sejiri Glacier (Land)
        addCard(Zone.HAND, playerA, "Sejiri Shelter");
        //
        // Exile target nontoken permanent, then return it to the battlefield under its owner's control.
        addCard(Zone.HAND, playerA, "Flicker"); // {1}{W}
        addCard(Zone.BATTLEFIELD, playerA, "Plains", 2);

        playLand(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Sejiri Glacier");
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Flicker", "Sejiri Glacier");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        assertPermanentCount(playerA, "Sejiri Glacier", 0);
        assertPermanentCount(playerA, "Sejiri Shelter", 0);
        assertExileCount(playerA, "Sejiri Shelter", 1);
    }

    @Test
    public void test_ManifestDoubleFaced_EntersFaceDown_TurnsFaceUpFrontFace() {
        // Manifest Dread ruling:
        // If a double-faced card is manifested, it will be put onto the battlefield face down. While
        // face down, it can't transform. If the front face of the card is a creature card, you can
        // turn it face up by paying its mana cost. If you do, its front face will be up.
        // (2024-09-20)

        // Manifest dread. (Look at the top two cards of your library. Put one onto the battlefield
        // face down as a 2/2 creature and the other into your graveyard. Turn it face up any time
        // for its mana cost if it's a creature card.)
        addCard(Zone.HAND, playerA, "Manifest Dread"); // {1}{G}
        addCard(Zone.BATTLEFIELD, playerA, "Forest", 2);
        //
        // Front face: Delver of Secrets {U} (Creature)
        // Back face: Insectile Aberration (Creature)
        addCard(Zone.LIBRARY, playerA, "Plains");
        addCard(Zone.LIBRARY, playerA, "Delver of Secrets"); // top of library
        addCard(Zone.BATTLEFIELD, playerA, "Island", 1); // to turn manifested Delver face up

        skipInitShuffling();

        activateManaAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Add {G}", 2);
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Manifest Dread");
        setChoice(playerA, "Delver of Secrets"); // manifest Delver, mill Plains
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);
        checkPermanentCount("face down", 1, PhaseStep.PRECOMBAT_MAIN, playerA, EmptyNames.FACE_DOWN_CREATURE.getTestCommand(), 1);

        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{U}: Turn");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        assertPermanentCount(playerA, "Delver of Secrets", 1);
        assertPermanentCount(playerA, "Insectile Aberration", 0);
        assertPermanentCount(playerA, EmptyNames.FACE_DOWN_CREATURE.getTestCommand(), 0);
    }
}
