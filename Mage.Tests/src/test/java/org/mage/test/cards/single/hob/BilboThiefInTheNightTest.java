package org.mage.test.cards.single.hob;

import mage.constants.PhaseStep;
import mage.constants.Zone;
import org.junit.Test;
import org.mage.test.player.TestPlayer;
import org.mage.test.serverside.base.CardTestPlayerBase;

/**
 * @author JayDi85
 */
public class BilboThiefInTheNightTest extends CardTestPlayerBase {

    @Test
    public void test_CastInstantFromGraveyard_CostReducedAndExiled() {
        // Spells you cast from anywhere other than your hand cost {1} less to cast.
        // Whenever Bilbo attacks, you may cast an artifact, instant, or sorcery spell from your graveyard.
        // If an instant or sorcery spell cast this way would be put into your graveyard, exile it instead.
        addCard(Zone.BATTLEFIELD, playerA, "Bilbo, Thief in the Night"); // 2/2
        //
        // Lightning Strike deals 3 damage to any target.
        addCard(Zone.GRAVEYARD, playerA, "Lightning Strike"); // {1}{R}, reduced to {R}
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 1);

        attack(1, playerA, "Bilbo, Thief in the Night", playerB);
        setChoice(playerA, true); // Cast spell (Lightning Strike)?
        addTarget(playerA, playerB); // target for Lightning Strike

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        assertLife(playerB, 20 - 3 - 2); // Lightning Strike (3) + Bilbo combat damage (2)
        assertExileCount(playerA, "Lightning Strike", 1);
        assertGraveyardCount(playerA, "Lightning Strike", 0);
    }

    @Test
    public void test_CastSorceryFromHand_CostNotReduced() {
        // Spells you cast from anywhere other than your hand cost {1} less to cast.
        addCard(Zone.BATTLEFIELD, playerA, "Bilbo, Thief in the Night");
        //
        // Draw two cards.
        addCard(Zone.HAND, playerA, "Divination"); // {2}{U}
        addCard(Zone.BATTLEFIELD, playerA, "Island", 2);

        checkPlayableAbility("not reduced from hand", 1, PhaseStep.PRECOMBAT_MAIN, playerA, "Cast Divination", false);

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertHandCount(playerA, "Divination", 1);
    }

    @Test
    public void test_CastArtifactFromGraveyard_CostReducedAndNotExiledOnDeath() {
        // Spells you cast from anywhere other than your hand cost {1} less to cast.
        // Whenever Bilbo attacks, you may cast an artifact, instant, or sorcery spell from your graveyard.
        // If an instant or sorcery spell cast this way would be put into your graveyard, exile it instead.
        addCard(Zone.BATTLEFIELD, playerA, "Bilbo, Thief in the Night");
        //
        // {1}, {T}: Add {W}{B}.
        addCard(Zone.GRAVEYARD, playerA, "Orzhov Signet"); // {2}, reduced to {1}
        addCard(Zone.BATTLEFIELD, playerA, "Island", 1);
        addCustomEffect_TargetDestroy(playerA);

        attack(1, playerA, "Bilbo, Thief in the Night", playerB);
        setChoice(playerA, true); // Cast spell (Orzhov Signet)?

        activateAbility(1, PhaseStep.POSTCOMBAT_MAIN, playerA, "target destroy", "Orzhov Signet");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertPermanentCount(playerA, "Orzhov Signet", 0);
        assertGraveyardCount(playerA, "Orzhov Signet", 1);
        assertExileCount(playerA, "Orzhov Signet", 0);
    }

    @Test
    public void test_CastAdventureFromGraveyard_ResolvesToExileThenCastPermanent() {
        // Bilbo, Thief in the Night ruling:
        // You can choose to cast an Adventure instant or sorcery spell from your graveyard as Bilbo's
        // ability resolves. If that Adventure spell resolves, you can exile it using the replacement
        // effect associated with the Adventure, and you can cast the permanent spell later from exile.
        // If that Adventure spell fails to resolve (because it's countered or its targets become illegal),
        // that card is exiled by the replacement effect created by Bilbo's ability; you can't cast the
        // permanent spell later from exile.
        // (2026-06-29)
        // Spells you cast from anywhere other than your hand cost {1} less to cast.
        // Whenever Bilbo attacks, you may cast an artifact, instant, or sorcery spell from your graveyard.
        // If an instant or sorcery spell cast this way would be put into your graveyard, exile it instead.
        addCard(Zone.BATTLEFIELD, playerA, "Bilbo, Thief in the Night");
        //
        // Brazen Borrower {1}{U}{U} Creature 3/1 (reduced to {U}{U} from exile) //
        // Petty Theft {1}{U} Instant — Adventure (reduced to {U} from graveyard):
        // Return target nonland permanent an opponent controls to its owner's hand.
        addCard(Zone.GRAVEYARD, playerA, "Brazen Borrower");
        addCard(Zone.BATTLEFIELD, playerA, "Island", 1); // pays Petty Theft ({U})
        addCard(Zone.BATTLEFIELD, playerA, "Island", 2); // pays Brazen Borrower ({U}{U})
        //
        addCard(Zone.BATTLEFIELD, playerB, "Grizzly Bears"); // 2/2 bounce target

        attack(1, playerA, "Bilbo, Thief in the Night", playerB);
        setChoice(playerA, true); // Cast spell (Petty Theft)?
        addTarget(playerA, "Grizzly Bears"); // target for Petty Theft

        castSpell(1, PhaseStep.POSTCOMBAT_MAIN, playerA, "Brazen Borrower");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertHandCount(playerB, "Grizzly Bears", 1);
        assertPermanentCount(playerA, "Brazen Borrower", 1);
        assertExileCount(playerA, "Brazen Borrower", 0);
        assertGraveyardCount(playerA, "Brazen Borrower", 0);
        assertTappedCount("Island", true, 1 + 2); // Petty Theft ({U}) + Brazen Borrower ({U}{U})
    }

    @Test
    public void test_CastAdventureFromGraveyard_PermanentDiesSameTurnGoesToGraveyard() {
        // Bilbo, Thief in the Night ruling:
        // You can choose to cast an Adventure instant or sorcery spell from your graveyard as Bilbo's
        // ability resolves. If that Adventure spell resolves, you can exile it using the replacement
        // effect associated with the Adventure, and you can cast the permanent spell later from exile.
        // If that Adventure spell fails to resolve (because it's countered or its targets become illegal),
        // that card is exiled by the replacement effect created by Bilbo's ability; you can't cast the
        // permanent spell later from exile.
        // (2026-06-29)
        // Spells you cast from anywhere other than your hand cost {1} less to cast.
        // Whenever Bilbo attacks, you may cast an artifact, instant, or sorcery spell from your graveyard.
        // If an instant or sorcery spell cast this way would be put into your graveyard, exile it instead.
        addCard(Zone.BATTLEFIELD, playerA, "Bilbo, Thief in the Night");
        //
        // Brazen Borrower {1}{U}{U} Creature 3/1 // Petty Theft {1}{U} Instant — Adventure:
        // Return target nonland permanent an opponent controls to its owner's hand.
        addCard(Zone.GRAVEYARD, playerA, "Brazen Borrower");
        addCard(Zone.BATTLEFIELD, playerA, "Island", 1); // pays Petty Theft ({U})
        addCard(Zone.BATTLEFIELD, playerA, "Island", 2); // pays Brazen Borrower ({U}{U})
        //
        addCard(Zone.BATTLEFIELD, playerB, "Grizzly Bears"); // 2/2 bounce target
        addCustomEffect_TargetDestroy(playerA);

        attack(1, playerA, "Bilbo, Thief in the Night", playerB);
        setChoice(playerA, true); // Cast spell (Petty Theft)?
        addTarget(playerA, "Grizzly Bears");

        castSpell(1, PhaseStep.POSTCOMBAT_MAIN, playerA, "Brazen Borrower");
        waitStackResolved(1, PhaseStep.POSTCOMBAT_MAIN);
        activateAbility(1, PhaseStep.POSTCOMBAT_MAIN, playerA, "target destroy", "Brazen Borrower");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertPermanentCount(playerA, "Brazen Borrower", 0);
        assertGraveyardCount(playerA, "Brazen Borrower", 1);
        assertExileCount(playerA, "Brazen Borrower", 0);
    }

    @Test
    public void test_CastAdventureFromGraveyard_PermanentCounteredSameTurnGoesToGraveyard() {
        // Spells you cast from anywhere other than your hand cost {1} less to cast.
        // Whenever Bilbo attacks, you may cast an artifact, instant, or sorcery spell from your graveyard.
        // If an instant or sorcery spell cast this way would be put into your graveyard, exile it instead.
        addCard(Zone.BATTLEFIELD, playerA, "Bilbo, Thief in the Night");
        //
        // Brazen Borrower {1}{U}{U} Creature 3/1 // Petty Theft {1}{U} Instant — Adventure:
        // Return target nonland permanent an opponent controls to its owner's hand.
        addCard(Zone.GRAVEYARD, playerA, "Brazen Borrower");
        addCard(Zone.BATTLEFIELD, playerA, "Island", 1); // pays Petty Theft ({U})
        addCard(Zone.BATTLEFIELD, playerA, "Island", 2); // pays Brazen Borrower ({U}{U})
        //
        addCard(Zone.BATTLEFIELD, playerB, "Grizzly Bears"); // 2/2 bounce target
        // Counter target spell.
        addCard(Zone.HAND, playerB, "Counterspell"); // {U}{U}
        addCard(Zone.BATTLEFIELD, playerB, "Island", 2);

        attack(1, playerA, "Bilbo, Thief in the Night", playerB);
        setChoice(playerA, true); // Cast spell (Petty Theft)?
        addTarget(playerA, "Grizzly Bears");

        castSpell(1, PhaseStep.POSTCOMBAT_MAIN, playerA, "Brazen Borrower");
        castSpell(1, PhaseStep.POSTCOMBAT_MAIN, playerB, "Counterspell", "Brazen Borrower", "Brazen Borrower", StackClause.WHILE_ON_STACK);

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertPermanentCount(playerA, "Brazen Borrower", 0);
        assertGraveyardCount(playerA, "Brazen Borrower", 1);
        assertExileCount(playerA, "Brazen Borrower", 0);
    }

    @Test
    public void test_CastAdventureFromGraveyard_CounteredExiledCannotCastPermanent() {
        // Bilbo, Thief in the Night ruling:
        // You can choose to cast an Adventure instant or sorcery spell from your graveyard as Bilbo's
        // ability resolves. If that Adventure spell resolves, you can exile it using the replacement
        // effect associated with the Adventure, and you can cast the permanent spell later from exile.
        // If that Adventure spell fails to resolve (because it's countered or its targets become illegal),
        // that card is exiled by the replacement effect created by Bilbo's ability; you can't cast the
        // permanent spell later from exile.
        // (2026-06-29)
        // Spells you cast from anywhere other than your hand cost {1} less to cast.
        // Whenever Bilbo attacks, you may cast an artifact, instant, or sorcery spell from your graveyard.
        // If an instant or sorcery spell cast this way would be put into your graveyard, exile it instead.
        addCard(Zone.BATTLEFIELD, playerA, "Bilbo, Thief in the Night");
        //
        // Brazen Borrower {1}{U}{U} Creature 3/1 // Petty Theft {1}{U} Instant — Adventure:
        // Return target nonland permanent an opponent controls to its owner's hand.
        addCard(Zone.GRAVEYARD, playerA, "Brazen Borrower");
        addCard(Zone.BATTLEFIELD, playerA, "Island", 1); // pays Petty Theft ({U})
        addCard(Zone.BATTLEFIELD, playerA, "Island", 2); // would pay Brazen Borrower if castable from exile
        //
        addCard(Zone.BATTLEFIELD, playerB, "Grizzly Bears"); // 2/2 bounce target
        // Counter target spell.
        addCard(Zone.HAND, playerB, "Counterspell"); // {U}{U}
        addCard(Zone.BATTLEFIELD, playerB, "Island", 2);

        attack(1, playerA, "Bilbo, Thief in the Night", playerB);
        setChoice(playerA, true); // Cast spell (Petty Theft)?
        addTarget(playerA, "Grizzly Bears");
        castSpell(1, PhaseStep.DECLARE_ATTACKERS, playerB, "Counterspell", "Petty Theft", "Petty Theft", StackClause.WHILE_ON_STACK);

        checkPlayableAbility("cannot cast creature from exile", 1, PhaseStep.POSTCOMBAT_MAIN, playerA, "Cast Brazen Borrower", false);

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertPermanentCount(playerB, "Grizzly Bears", 1);
        assertExileCount(playerA, "Brazen Borrower", 1);
        assertGraveyardCount(playerA, "Brazen Borrower", 0);
    }

    @Test
    public void test_CastAdventureFromGraveyard_FizzlesExiledCannotCastPermanent() {
        // Bilbo, Thief in the Night ruling:
        // You can choose to cast an Adventure instant or sorcery spell from your graveyard as Bilbo's
        // ability resolves. If that Adventure spell resolves, you can exile it using the replacement
        // effect associated with the Adventure, and you can cast the permanent spell later from exile.
        // If that Adventure spell fails to resolve (because it's countered or its targets become illegal),
        // that card is exiled by the replacement effect created by Bilbo's ability; you can't cast the
        // permanent spell later from exile.
        // (2026-06-29)
        // Spells you cast from anywhere other than your hand cost {1} less to cast.
        // Whenever Bilbo attacks, you may cast an artifact, instant, or sorcery spell from your graveyard.
        // If an instant or sorcery spell cast this way would be put into your graveyard, exile it instead.
        addCard(Zone.BATTLEFIELD, playerA, "Bilbo, Thief in the Night");
        //
        // Brazen Borrower {1}{U}{U} Creature 3/1 // Petty Theft {1}{U} Instant — Adventure:
        // Return target nonland permanent an opponent controls to its owner's hand.
        addCard(Zone.GRAVEYARD, playerA, "Brazen Borrower");
        addCard(Zone.BATTLEFIELD, playerA, "Island", 1); // pays Petty Theft ({U})
        addCard(Zone.BATTLEFIELD, playerA, "Island", 2); // would pay Brazen Borrower if castable from exile
        //
        addCard(Zone.BATTLEFIELD, playerB, "Grizzly Bears"); // 2/2 bounce target
        // Return target creature to its owner's hand.
        addCard(Zone.HAND, playerB, "Unsummon"); // {U}
        addCard(Zone.BATTLEFIELD, playerB, "Island", 1);

        attack(1, playerA, "Bilbo, Thief in the Night", playerB);
        setChoice(playerA, true); // Cast spell (Petty Theft)?
        addTarget(playerA, "Grizzly Bears");
        castSpell(1, PhaseStep.DECLARE_ATTACKERS, playerB, "Unsummon", "Grizzly Bears", "Petty Theft", StackClause.WHILE_ON_STACK);

        checkPlayableAbility("cannot cast creature from exile", 1, PhaseStep.POSTCOMBAT_MAIN, playerA, "Cast Brazen Borrower", false);

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertHandCount(playerB, "Grizzly Bears", 1);
        assertExileCount(playerA, "Brazen Borrower", 1);
        assertGraveyardCount(playerA, "Brazen Borrower", 0);
    }

    @Test
    public void test_CastAdventureFromGraveyard_CannotCastFlashCreatureSide() {
        // Spells you cast from anywhere other than your hand cost {1} less to cast.
        // Whenever Bilbo attacks, you may cast an artifact, instant, or sorcery spell from your graveyard.
        addCard(Zone.BATTLEFIELD, playerA, "Bilbo, Thief in the Night");
        //
        // Brazen Borrower {1}{U}{U} Flash Creature 3/1 // Petty Theft {1}{U} Instant — Adventure:
        // Return target nonland permanent an opponent controls to its owner's hand.
        // Opponent controls no nonland permanents so Petty Theft has no legal target, while Brazen Borrower
        // has flash and enough mana to cast if creature side were illegally offered.
        addCard(Zone.GRAVEYARD, playerA, "Brazen Borrower");
        addCard(Zone.BATTLEFIELD, playerA, "Island", 3);

        attack(1, playerA, "Bilbo, Thief in the Night", playerB);
        setChoice(playerA, true); // Cast spell (Petty Theft)? -> only Petty Theft allowed, fails for lack of target

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        assertPermanentCount(playerA, "Brazen Borrower", 0);
        assertGraveyardCount(playerA, "Brazen Borrower", 1);
        assertExileCount(playerA, "Brazen Borrower", 0);
    }

    @Test
    public void test_CastArtifactAdventureFromGraveyard_ArtifactSideNotExiled() {
        // Spells you cast from anywhere other than your hand cost {1} less to cast.
        // Whenever Bilbo attacks, you may cast an artifact, instant, or sorcery spell from your graveyard.
        // If an instant or sorcery spell cast this way would be put into your graveyard, exile it instead.
        addCard(Zone.BATTLEFIELD, playerA, "Bilbo, Thief in the Night");
        //
        // Two-Handed Axe {2}{R} Artifact — Equipment (reduced to {1}{R}) //
        // Sweeping Cleave {1}{R} Instant — Adventure: Target creature you control gains double strike until end of turn.
        addCard(Zone.GRAVEYARD, playerA, "Two-Handed Axe");
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 2); // pays Two-Handed Axe ({1}{R})
        addCustomEffect_TargetDestroy(playerA);

        attack(1, playerA, "Bilbo, Thief in the Night", playerB);
        setChoice(playerA, true); // Cast spell (Two-Handed Axe or Sweeping Cleave)?
        setChoice(playerA, "Cast Two-Handed Axe");

        activateAbility(1, PhaseStep.POSTCOMBAT_MAIN, playerA, "target destroy", "Two-Handed Axe");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertPermanentCount(playerA, "Two-Handed Axe", 0);
        assertGraveyardCount(playerA, "Two-Handed Axe", 1);
        assertExileCount(playerA, "Two-Handed Axe", 0);
    }

    @Test
    public void test_CastArtifactAdventureFromGraveyard_AdventureResolvesThenArtifactDiesToGraveyard() {
        // Spells you cast from anywhere other than your hand cost {1} less to cast.
        // Whenever Bilbo attacks, you may cast an artifact, instant, or sorcery spell from your graveyard.
        // If an instant or sorcery spell cast this way would be put into your graveyard, exile it instead.
        addCard(Zone.BATTLEFIELD, playerA, "Bilbo, Thief in the Night"); // 2/2
        //
        // Two-Handed Axe {2}{R} Artifact — Equipment (reduced to {1}{R} from exile) //
        // Sweeping Cleave {1}{R} Instant — Adventure (reduced to {R} from graveyard):
        // Target creature you control gains double strike until end of turn.
        addCard(Zone.GRAVEYARD, playerA, "Two-Handed Axe");
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 1); // pays Sweeping Cleave ({R})
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 2); // pays Two-Handed Axe ({1}{R})
        addCustomEffect_TargetDestroy(playerA);

        attack(1, playerA, "Bilbo, Thief in the Night", playerB);
        setChoice(playerA, true); // Cast spell (Two-Handed Axe or Sweeping Cleave)?
        setChoice(playerA, "Cast Sweeping Cleave");
        addTarget(playerA, "Bilbo, Thief in the Night");

        castSpell(1, PhaseStep.POSTCOMBAT_MAIN, playerA, "Two-Handed Axe");
        waitStackResolved(1, PhaseStep.POSTCOMBAT_MAIN);
        activateAbility(1, PhaseStep.POSTCOMBAT_MAIN, playerA, "target destroy", "Two-Handed Axe");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertLife(playerB, 20 - 4); // Bilbo 2/2 with double strike
        assertPermanentCount(playerA, "Two-Handed Axe", 0);
        assertGraveyardCount(playerA, "Two-Handed Axe", 1);
        assertExileCount(playerA, "Two-Handed Axe", 0);
    }

    @Test
    public void test_CastOmenFromGraveyard_ResolvesToLibrary() {
        // Spells you cast from anywhere other than your hand cost {1} less to cast.
        // Whenever Bilbo attacks, you may cast an artifact, instant, or sorcery spell from your graveyard.
        // If an instant or sorcery spell cast this way would be put into your graveyard, exile it instead.
        addCard(Zone.BATTLEFIELD, playerA, "Bilbo, Thief in the Night");
        //
        // Dirgur Island Dragon {5}{U} Creature // Skimming Strike {1}{U} Instant — Omen (reduced to {U}):
        // Tap up to one target creature. Draw a card. (Then shuffle this card into its owner's library.)
        addCard(Zone.GRAVEYARD, playerA, "Dirgur Island Dragon");
        addCard(Zone.BATTLEFIELD, playerA, "Island", 1);

        attack(1, playerA, "Bilbo, Thief in the Night", playerB);
        setChoice(playerA, true); // Cast spell (Skimming Strike)?
        addTarget(playerA, TestPlayer.TARGET_SKIP); // tap up to one target creature

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        assertHandCount(playerA, 1); // drew 1 card from Skimming Strike
        assertLibraryCount(playerA, "Dirgur Island Dragon", 1);
        assertExileCount(playerA, "Dirgur Island Dragon", 0);
        assertGraveyardCount(playerA, "Dirgur Island Dragon", 0);
    }

    @Test
    public void test_CastOmenFromGraveyard_CounteredExiled() {
        // Spells you cast from anywhere other than your hand cost {1} less to cast.
        // Whenever Bilbo attacks, you may cast an artifact, instant, or sorcery spell from your graveyard.
        // If an instant or sorcery spell cast this way would be put into your graveyard, exile it instead.
        addCard(Zone.BATTLEFIELD, playerA, "Bilbo, Thief in the Night");
        //
        // Dirgur Island Dragon {5}{U} Creature // Skimming Strike {1}{U} Instant — Omen (reduced to {U}):
        // Tap up to one target creature. Draw a card. (Then shuffle this card into its owner's library.)
        addCard(Zone.GRAVEYARD, playerA, "Dirgur Island Dragon");
        addCard(Zone.BATTLEFIELD, playerA, "Island", 1);
        //
        // Counter target spell.
        addCard(Zone.HAND, playerB, "Counterspell"); // {U}{U}
        addCard(Zone.BATTLEFIELD, playerB, "Island", 2);

        attack(1, playerA, "Bilbo, Thief in the Night", playerB);
        setChoice(playerA, true); // Cast spell (Skimming Strike)?
        addTarget(playerA, TestPlayer.TARGET_SKIP);
        castSpell(1, PhaseStep.DECLARE_ATTACKERS, playerB, "Counterspell", "Skimming Strike", "Skimming Strike", StackClause.WHILE_ON_STACK);

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        assertHandCount(playerA, 0);
        assertExileCount(playerA, "Dirgur Island Dragon", 1);
        assertLibraryCount(playerA, "Dirgur Island Dragon", 0);
        assertGraveyardCount(playerA, "Dirgur Island Dragon", 0);
    }

    @Test
    public void test_CastModalDoubleFacedSorceryBackFaceFromGraveyard() {
        // Spells you cast from anywhere other than your hand cost {1} less to cast.
        // Whenever Bilbo attacks, you may cast an artifact, instant, or sorcery spell from your graveyard.
        // If an instant or sorcery spell cast this way would be put into your graveyard, exile it instead.
        addCard(Zone.BATTLEFIELD, playerA, "Bilbo, Thief in the Night");
        //
        // Extus, Oriq Overlord {1}{W}{B}{B} Creature // Awaken the Blood Avatar {6}{B}{R} Sorcery (reduced to {5}{B}{R}):
        // As an additional cost to cast this spell, you may sacrifice any number of creatures.
        // Each opponent sacrifices a creature of their choice. Create a 3/6 black and red Avatar creature token with haste.
        addCard(Zone.GRAVEYARD, playerA, "Extus, Oriq Overlord");
        addCard(Zone.BATTLEFIELD, playerA, "Swamp", 6);
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 1); // total {5}{B}{R}

        attack(1, playerA, "Bilbo, Thief in the Night", playerB);
        setChoice(playerA, true); // Cast spell (Awaken the Blood Avatar)?
        setChoice(playerA, "X=0"); // sacrifice 0 creatures

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        assertPermanentCount(playerA, "Avatar Token", 1);
        assertExileCount(playerA, "Extus, Oriq Overlord", 1);
        assertGraveyardCount(playerA, "Extus, Oriq Overlord", 0);
    }

    @Test
    public void test_CastModalDoubleFacedArtifactBackFaceFromGraveyard_NotExiledOnDeath() {
        // Spells you cast from anywhere other than your hand cost {1} less to cast.
        // Whenever Bilbo attacks, you may cast an artifact, instant, or sorcery spell from your graveyard.
        // If an instant or sorcery spell cast this way would be put into your graveyard, exile it instead.
        addCard(Zone.BATTLEFIELD, playerA, "Bilbo, Thief in the Night");
        //
        // Birgi, God of Storytelling {2}{R} Creature // Harnfel, Horn of Bounty {4}{R} Artifact (reduced to {3}{R})
        addCard(Zone.GRAVEYARD, playerA, "Birgi, God of Storytelling");
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 4); // pays Harnfel ({3}{R})
        addCustomEffect_TargetDestroy(playerA);

        attack(1, playerA, "Bilbo, Thief in the Night", playerB);
        setChoice(playerA, true); // Cast spell (Harnfel, Horn of Bounty)?

        activateAbility(1, PhaseStep.POSTCOMBAT_MAIN, playerA, "target destroy", "Harnfel, Horn of Bounty");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertPermanentCount(playerA, "Harnfel, Horn of Bounty", 0);
        assertGraveyardCount(playerA, "Birgi, God of Storytelling", 1);
        assertExileCount(playerA, "Birgi, God of Storytelling", 0);
    }

    @Test
    public void test_TransformingDoubleFacedArtifactBackFace_CannotCast() {
        // Whenever Bilbo attacks, you may cast an artifact, instant, or sorcery spell from your graveyard.
        addCard(Zone.BATTLEFIELD, playerA, "Bilbo, Thief in the Night");
        //
        // Invasion of Kaladesh {U}{R} Battle — Siege // Aetherwing, Golden-Scale Flagship Artifact — Vehicle
        // Transforming double-faced card back face cannot be cast.
        addCard(Zone.GRAVEYARD, playerA, "Invasion of Kaladesh");
        addCard(Zone.BATTLEFIELD, playerA, "Island", 3);
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 3);

        attack(1, playerA, "Bilbo, Thief in the Night", playerB);
        // No cast prompt expected in strict mode

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        assertGraveyardCount(playerA, "Invasion of Kaladesh", 1);
        assertPermanentCount(playerA, "Aetherwing, Golden-Scale Flagship", 0);
    }

    @Test
    public void test_PreparationCardInstantPrepareSpell_CannotCast() {
        // Blazing Firesinger ruling:
        // Preparation cards can only be cast with their base characteristics.
        // (2026-03-20)
        // Whenever Bilbo attacks, you may cast an artifact, instant, or sorcery spell from your graveyard.
        addCard(Zone.BATTLEFIELD, playerA, "Bilbo, Thief in the Night");
        //
        // Blazing Firesinger {2}{R} Creature // Seething Song {2}{R} Instant (prepare spell, cannot be cast directly)
        addCard(Zone.GRAVEYARD, playerA, "Blazing Firesinger");
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 3);

        attack(1, playerA, "Bilbo, Thief in the Night", playerB);
        // No cast prompt expected in strict mode

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        assertGraveyardCount(playerA, "Blazing Firesinger", 1);
        assertExileCount(playerA, "Blazing Firesinger", 0);
    }

    @Test
    public void test_CastVengeanceFromOwnGraveyard_CanCastAndExiled() {
        // Spells you cast from anywhere other than your hand cost {1} less to cast.
        // Whenever Bilbo attacks, you may cast an artifact, instant, or sorcery spell from your graveyard.
        // If an instant or sorcery spell cast this way would be put into your graveyard, exile it instead.
        addCard(Zone.BATTLEFIELD, playerA, "Bilbo, Thief in the Night");
        //
        // Hela, Mistress of Darkness {4}{B}{B} Creature // Dark Tutor {1}{B}{B} Sorcery — Vengeance (reduced to {B}{B}):
        // (Cast only from your graveyard. Then exile it.)
        // Search your library for a card, put it into your hand or graveyard, then shuffle. You lose 3 life.
        addCard(Zone.GRAVEYARD, playerA, "Hela, Mistress of Darkness");
        addCard(Zone.BATTLEFIELD, playerA, "Swamp", 2);
        addCard(Zone.LIBRARY, playerA, "Grizzly Bears");

        attack(1, playerA, "Bilbo, Thief in the Night", playerB);
        setChoice(playerA, true); // Cast spell (Dark Tutor)?
        addTarget(playerA, "Grizzly Bears"); // search library
        setChoice(playerA, true); // put into hand

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        assertHandCount(playerA, "Grizzly Bears", 1);
        assertLife(playerA, 20 - 3); // Dark Tutor life loss
        assertExileCount(playerA, "Hela, Mistress of Darkness", 1);
        assertGraveyardCount(playerA, "Hela, Mistress of Darkness", 0);
    }

    @Test
    public void test_MultipleEligibleCardsInGraveyard_ChooseAdventure() {
        // Spells you cast from anywhere other than your hand cost {1} less to cast.
        // Whenever Bilbo attacks, you may cast an artifact, instant, or sorcery spell from your graveyard.
        // If an instant or sorcery spell cast this way would be put into your graveyard, exile it instead.
        addCard(Zone.BATTLEFIELD, playerA, "Bilbo, Thief in the Night");
        //
        // Brazen Borrower {1}{U}{U} Creature 3/1 // Petty Theft {1}{U} Instant — Adventure (reduced to {U}):
        // Return target nonland permanent an opponent controls to its owner's hand.
        addCard(Zone.GRAVEYARD, playerA, "Brazen Borrower");
        // Lightning Strike deals 3 damage to any target.
        addCard(Zone.GRAVEYARD, playerA, "Lightning Strike"); // {1}{R}
        addCard(Zone.BATTLEFIELD, playerA, "Island", 1); // pays Petty Theft ({U})
        //
        addCard(Zone.BATTLEFIELD, playerB, "Grizzly Bears"); // 2/2 bounce target

        attack(1, playerA, "Bilbo, Thief in the Night", playerB);
        setChoice(playerA, "Brazen Borrower"); // choose card to cast from multiple eligible graveyard cards
        setChoice(playerA, true); // Cast spell (Petty Theft)?
        addTarget(playerA, "Grizzly Bears");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        assertHandCount(playerB, "Grizzly Bears", 1);
        assertExileCount(playerA, "Brazen Borrower", 1);
        assertGraveyardCount(playerA, "Lightning Strike", 1);
    }
}
