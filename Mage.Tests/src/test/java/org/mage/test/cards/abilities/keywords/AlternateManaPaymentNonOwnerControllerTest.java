package org.mage.test.cards.abilities.keywords;

import mage.constants.PhaseStep;
import mage.constants.Zone;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestPlayerBase;

/**
 * 702.48a
 * Offering is a static ability that functions while the spell with offering is on the stack.
 * "[Quality] offering" means "As an additional cost to cast this spell, you may sacrifice a
 * [quality] permanent. If you chose to pay the additional cost, this spell's total cost is
 * reduced by the sacrificed permanent's mana cost, and you may cast this spell any time you could
 * cast an instant."
 * <p>
 * 702.51a
 * Convoke is a static ability that functions while the spell with convoke is on the stack.
 * "Convoke" means "For each colored mana in this spell's total cost, you may tap an untapped
 * creature of that color you control rather than pay that mana. For each generic mana in this
 * spell's total cost, you may tap an untapped creature you control rather than pay that mana."
 * <p>
 * 702.66a
 * Delve is a static ability that functions while the spell with delve is on the stack. "Delve"
 * means "For each generic mana in this spell's total cost, you may exile a card from your
 * graveyard rather than pay that mana."
 * <p>
 * 702.126a
 * Improvise is a static ability that functions while the spell with improvise is on the stack.
 * "Improvise" means "For each generic mana in this spell's total cost, you may tap an untapped
 * artifact you control rather than pay that mana."
 * <p>
 * 702.132a
 * Assist is a static ability that modifies the rules of paying for the spell with assist (see
 * rules 601.2g-h). If the total cost to cast a spell with assist includes a generic mana
 * component, before you activate mana abilities while casting it, you may choose another player.
 * That player has a chance to activate mana abilities. Once that player chooses not to activate
 * any more mana abilities, you have a chance to activate mana abilities. Before you begin to pay
 * the total cost of the spell, the player you chose may pay for any amount of the generic mana in
 * the spell's total cost.
 *
 * @author JayDi85
 */
public class AlternateManaPaymentNonOwnerControllerTest extends CardTestPlayerBase {

    @Test
    public void test_DelveDoesNotUseOpponentsGraveyard_GurmagAngler() {
        // At the beginning of your upkeep, choose target opponent. This turn, that player can't cast spells or activate abilities and plays with their hand revealed. You may play lands and cast spells from that player's hand this turn.
        addCard(Zone.BATTLEFIELD, playerA, "Sen Triplets");
        addCard(Zone.BATTLEFIELD, playerA, "Swamp", 1);
        //
        // {6}{B}
        // Delve
        addCard(Zone.HAND, playerB, "Gurmag Angler");
        addCard(Zone.GRAVEYARD, playerB, "Grizzly Bears", 6);

        addTarget(playerA, playerB); // Sen Triplets upkeep trigger
        checkPlayableAbility("opponent's graveyard must not count for playerA's delve",
                1, PhaseStep.PRECOMBAT_MAIN, playerA, "Cast Gurmag Angler", false);

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();
    }

    @Test
    public void test_DelveUsesCastersGraveyard_GurmagAngler() {
        // At the beginning of your upkeep, choose target opponent. This turn, that player can't cast spells or activate abilities and plays with their hand revealed. You may play lands and cast spells from that player's hand this turn.
        addCard(Zone.BATTLEFIELD, playerA, "Sen Triplets");
        addCard(Zone.BATTLEFIELD, playerA, "Swamp", 1);
        addCard(Zone.GRAVEYARD, playerA, "Grizzly Bears", 6);
        //
        // {6}{B}
        // Delve
        addCard(Zone.HAND, playerB, "Gurmag Angler");

        addTarget(playerA, playerB); // Sen Triplets upkeep trigger
        checkPlayableAbility("playerA's own graveyard makes opponent's Gurmag Angler playable",
                1, PhaseStep.PRECOMBAT_MAIN, playerA, "Cast Gurmag Angler", true);

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();
    }

    @Test
    public void test_ConvokeDoesNotUseOpponentsCreatures_StokeTheFlames() {
        // At the beginning of your upkeep, choose target opponent. This turn, that player can't cast spells or activate abilities and plays with their hand revealed. You may play lands and cast spells from that player's hand this turn.
        addCard(Zone.BATTLEFIELD, playerA, "Sen Triplets");
        //
        // {2}{R}{R}
        // Convoke
        // Stoke the Flames deals 4 damage to any target.
        addCard(Zone.HAND, playerB, "Stoke the Flames");
        addCard(Zone.BATTLEFIELD, playerB, "Goblin Piker", 4);

        addTarget(playerA, playerB); // Sen Triplets upkeep trigger
        checkPlayableAbility("opponent's creatures must not count for playerA's convoke",
                1, PhaseStep.PRECOMBAT_MAIN, playerA, "Cast Stoke the Flames", false);

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();
    }

    @Test
    public void test_ConvokeUsesCastersCreatures_StokeTheFlames() {
        // At the beginning of your upkeep, choose target opponent. This turn, that player can't cast spells or activate abilities and plays with their hand revealed. You may play lands and cast spells from that player's hand this turn.
        addCard(Zone.BATTLEFIELD, playerA, "Sen Triplets");
        addCard(Zone.BATTLEFIELD, playerA, "Goblin Piker", 4);
        //
        // {2}{R}{R}
        // Convoke
        // Stoke the Flames deals 4 damage to any target.
        addCard(Zone.HAND, playerB, "Stoke the Flames");

        addTarget(playerA, playerB); // Sen Triplets upkeep trigger
        checkPlayableAbility("playerA's own creatures make opponent's Stoke the Flames playable",
                1, PhaseStep.PRECOMBAT_MAIN, playerA, "Cast Stoke the Flames", true);

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();
    }

    @Test
    public void test_ImproviseDoesNotUseOpponentsArtifacts_ReverseEngineer() {
        // At the beginning of your upkeep, choose target opponent. This turn, that player can't cast spells or activate abilities and plays with their hand revealed. You may play lands and cast spells from that player's hand this turn.
        addCard(Zone.BATTLEFIELD, playerA, "Sen Triplets");
        addCard(Zone.BATTLEFIELD, playerA, "Island", 2);
        //
        // {3}{U}{U}
        // Improvise
        // Draw three cards.
        addCard(Zone.HAND, playerB, "Reverse Engineer");
        addCard(Zone.BATTLEFIELD, playerB, "Ornithopter", 3);

        addTarget(playerA, playerB); // Sen Triplets upkeep trigger
        checkPlayableAbility("opponent's artifacts must not count for playerA's improvise",
                1, PhaseStep.PRECOMBAT_MAIN, playerA, "Cast Reverse Engineer", false);

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();
    }

    @Test
    public void test_ImproviseUsesCastersArtifacts_ReverseEngineer() {
        // At the beginning of your upkeep, choose target opponent. This turn, that player can't cast spells or activate abilities and plays with their hand revealed. You may play lands and cast spells from that player's hand this turn.
        addCard(Zone.BATTLEFIELD, playerA, "Sen Triplets");
        addCard(Zone.BATTLEFIELD, playerA, "Island", 2);
        addCard(Zone.BATTLEFIELD, playerA, "Ornithopter", 2);
        //
        // {3}{U}{U}
        // Improvise
        // Draw three cards.
        addCard(Zone.HAND, playerB, "Reverse Engineer");

        addTarget(playerA, playerB); // Sen Triplets upkeep trigger
        checkPlayableAbility("playerA's own artifacts make opponent's Reverse Engineer playable",
                1, PhaseStep.PRECOMBAT_MAIN, playerA, "Cast Reverse Engineer", true);

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();
    }

    @Test
    public void test_OfferingDoesNotUseOpponentsCreatures_PatronOfTheAkki() {
        // At the beginning of your upkeep, choose target opponent. This turn, that player can't cast spells or activate abilities and plays with their hand revealed. You may play lands and cast spells from that player's hand this turn.
        addCard(Zone.BATTLEFIELD, playerA, "Sen Triplets");
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 2);
        //
        // {4}{R}{R}
        // Goblin offering
        addCard(Zone.HAND, playerB, "Patron of the Akki");
        // {3}{R}{R} Goblin
        addCard(Zone.BATTLEFIELD, playerB, "Siege-Gang Commander");

        addTarget(playerA, playerB); // Sen Triplets upkeep trigger
        checkPlayableAbility("opponent's Goblin must not count for playerA's Goblin offering",
                1, PhaseStep.PRECOMBAT_MAIN, playerA, "Cast Patron of the Akki", false);

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();
    }

    @Test
    public void test_OfferingUsesCastersCreatures_PatronOfTheAkki() {
        // At the beginning of your upkeep, choose target opponent. This turn, that player can't cast spells or activate abilities and plays with their hand revealed. You may play lands and cast spells from that player's hand this turn.
        addCard(Zone.BATTLEFIELD, playerA, "Sen Triplets");
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 2);
        // {3}{R}{R} Goblin
        addCard(Zone.BATTLEFIELD, playerA, "Siege-Gang Commander");
        //
        // {4}{R}{R}
        // Goblin offering
        addCard(Zone.HAND, playerB, "Patron of the Akki");

        addTarget(playerA, playerB); // Sen Triplets upkeep trigger
        checkPlayableAbility("playerA's own Goblin makes opponent's Patron of the Akki playable",
                1, PhaseStep.PRECOMBAT_MAIN, playerA, "Cast Patron of the Akki", true);

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();
    }

    @Test
    public void test_AssistDoesNotCountCastersOwnManaAsOpponentsHelp_PlayOfTheGame() {
        skipInitShuffling();

        // Whenever Nightveil Specter deals combat damage to a player, that player exiles the top card of their library.
        // You may play cards exiled with Nightveil Specter.
        addCard(Zone.BATTLEFIELD, playerA, "Nightveil Specter");
        addCard(Zone.BATTLEFIELD, playerA, "Plains", 2);
        addCard(Zone.BATTLEFIELD, playerA, "Swamp", 4);
        //
        // {6}{W}{W}
        // Assist
        // Exile all nonland permanents.
        addCard(Zone.LIBRARY, playerB, "Play of the Game");

        attack(1, playerA, "Nightveil Specter", playerB);
        checkPlayableAbility("playerA's own mana must not be counted twice as assist help when opponent has no mana",
                1, PhaseStep.POSTCOMBAT_MAIN, playerA, "Cast Play of the Game", false);

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertExileCount(playerB, "Play of the Game", 1);
    }

    @Test
    public void test_AssistCountsOpponentsManaForStolenSpell_PlayOfTheGame() {
        skipInitShuffling();

        // Whenever Nightveil Specter deals combat damage to a player, that player exiles the top card of their library.
        // You may play cards exiled with Nightveil Specter.
        addCard(Zone.BATTLEFIELD, playerA, "Nightveil Specter");
        addCard(Zone.BATTLEFIELD, playerA, "Plains", 2);
        addCard(Zone.BATTLEFIELD, playerA, "Swamp", 4);
        //
        // {6}{W}{W}
        // Assist
        // Exile all nonland permanents.
        addCard(Zone.LIBRARY, playerB, "Play of the Game");
        addCard(Zone.BATTLEFIELD, playerB, "Forest", 2);

        attack(1, playerA, "Nightveil Specter", playerB);
        checkPlayableAbility("opponent's untapped lands count for assist on opponent's Play of the Game",
                1, PhaseStep.POSTCOMBAT_MAIN, playerA, "Cast Play of the Game", true);

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertExileCount(playerB, "Play of the Game", 1);
    }
}
