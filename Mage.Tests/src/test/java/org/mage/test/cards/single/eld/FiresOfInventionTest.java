package org.mage.test.cards.single.eld;

import mage.constants.PhaseStep;
import mage.constants.Zone;
import org.junit.Test;
import org.mage.test.player.TestPlayer;
import org.mage.test.serverside.base.CardTestPlayerBase;

/**
 * @author JayDi85
 */
public class FiresOfInventionTest extends CardTestPlayerBase {

    @Test
    public void test_CastWithoutPayingManaCost_ByControlledLands() {
        // You may cast spells with mana value less than or equal to the number of lands you control without paying their mana costs.
        addCard(Zone.BATTLEFIELD, playerA, "Fires of Invention");
        addCard(Zone.BATTLEFIELD, playerA, "Wastes", 3); // 3 lands, no red mana for normal cast
        addCard(Zone.HAND, playerA, "Wastes", 1); // 4th land to play later
        //
        addCard(Zone.HAND, playerA, "Gray Ogre"); // {2}{R}, MV 3, 2/2
        addCard(Zone.HAND, playerA, "Hill Giant"); // {3}{R}, MV 4, 3/3

        // With 3 lands and no red mana: MV 3 can be cast free, MV 4 cannot
        checkPlayableAbility("MV 3 castable with 3 lands", 1, PhaseStep.PRECOMBAT_MAIN, playerA, "Cast Gray Ogre", true);
        checkPlayableAbility("MV 4 not castable with 3 lands", 1, PhaseStep.PRECOMBAT_MAIN, playerA, "Cast Hill Giant", false);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Gray Ogre", true);
        setChoice(playerA, "Cast without paying its mana cost (source: Fires of Invention"); // cast free via Fires of Invention

        playLand(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Wastes");
        checkPlayableAbility("MV 4 castable with 4 lands", 1, PhaseStep.PRECOMBAT_MAIN, playerA, "Cast Hill Giant", true);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Hill Giant");
        setChoice(playerA, "Cast without paying its mana cost (source: Fires of Invention"); // cast free via Fires of Invention

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertPermanentCount(playerA, "Gray Ogre", 1);
        assertPermanentCount(playerA, "Hill Giant", 1);
        assertTappedCount("Wastes", true, 0);
    }

    @Test
    public void test_CastOpponentsSpell_WithinOwnLandCount() {
        skipInitShuffling();

        // You may cast spells with mana value less than or equal to the number of lands you control without paying their mana costs.
        addCard(Zone.BATTLEFIELD, playerA, "Fires of Invention");
        //
        // When Gonti, Lord of Luxury enters, look at the top four cards of target opponent's library, exile one of them face down,
        // then put the rest on the bottom of that library in a random order. You may cast that card for as long as it remains exiled,
        // and mana of any type can be spent to cast it.
        addCard(Zone.HAND, playerA, "Gonti, Lord of Luxury"); // {2}{B}{B}, 2/3
        addCard(Zone.BATTLEFIELD, playerA, "Swamp", 4); // 4 lands (will all tap for Gonti)
        addCard(Zone.LIBRARY, playerB, "Hill Giant"); // {3}{R}, MV 4, 3/3 (opponent has 0 lands)

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Gonti, Lord of Luxury");
        setChoice(playerA, TestPlayer.CHOICE_NORMAL_COST); // pay {2}{B}{B} so no mana remains
        addTarget(playerA, playerB); // target opponent for Gonti ETB
        setChoice(playerA, "Hill Giant"); // exile Hill Giant face down
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);

        // PlayerA controls 4 lands (MV 4 <= 4), even though the card's owner controls 0 lands
        checkPlayableAbility("MV 4 opponent card castable with 4 own lands", 1, PhaseStep.PRECOMBAT_MAIN, playerA, "Cast Hill Giant", true);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Hill Giant");
        setChoice(playerA, "Cast without paying its mana cost (source: Fires of Invention"); // cast free via Fires of Invention

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertPermanentCount(playerA, "Gonti, Lord of Luxury", 1);
        assertPermanentCount(playerA, "Hill Giant", 1);
        assertTappedCount("Swamp", true, 4);
    }

    @Test
    public void test_CastOpponentsSpell_AboveOwnLandCount() {
        skipInitShuffling();

        // You may cast spells with mana value less than or equal to the number of lands you control without paying their mana costs.
        addCard(Zone.BATTLEFIELD, playerA, "Fires of Invention");
        //
        // When Gonti, Lord of Luxury enters, look at the top four cards of target opponent's library, exile one of them face down,
        // then put the rest on the bottom of that library in a random order. You may cast that card for as long as it remains exiled,
        // and mana of any type can be spent to cast it.
        addCard(Zone.HAND, playerA, "Gonti, Lord of Luxury"); // {2}{B}{B}, 2/3
        addCard(Zone.BATTLEFIELD, playerA, "Swamp", 4); // 4 lands (will all tap for Gonti)
        addCard(Zone.HAND, playerA, "Wastes", 1); // 5th land to play later
        addCard(Zone.BATTLEFIELD, playerB, "Island", 6); // opponent controls 6 lands
        addCard(Zone.LIBRARY, playerB, "Air Elemental"); // {3}{U}{U}, MV 5, 4/4

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Gonti, Lord of Luxury");
        setChoice(playerA, TestPlayer.CHOICE_NORMAL_COST); // pay {2}{B}{B} so no mana remains
        addTarget(playerA, playerB); // target opponent for Gonti ETB
        setChoice(playerA, "Air Elemental"); // exile Air Elemental face down
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);

        // PlayerA controls only 4 lands (MV 5 > 4), even though the card's owner controls 6 lands
        checkPlayableAbility("MV 5 opponent card not castable with 4 own lands", 1, PhaseStep.PRECOMBAT_MAIN, playerA, "Cast Air Elemental", false);

        playLand(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Wastes");
        checkPlayableAbility("MV 5 opponent card castable with 5 own lands", 1, PhaseStep.PRECOMBAT_MAIN, playerA, "Cast Air Elemental", true);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Air Elemental");
        setChoice(playerA, "Cast without paying its mana cost (source: Fires of Invention"); // cast free via Fires of Invention

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertPermanentCount(playerA, "Gonti, Lord of Luxury", 1);
        assertPermanentCount(playerA, "Air Elemental", 1);
        assertTappedCount("Swamp", true, 4);
        assertTappedCount("Wastes", true, 0);
    }

    @Test
    public void test_PayNormalManaCost() {
        // Fires of Invention ruling:
        // You may choose to pay the mana cost or an alternative cost for spells you cast, even if their
        // mana value is less than or equal to the number of lands you control.
        // (2019-10-04)

        // You may cast spells with mana value less than or equal to the number of lands you control without paying their mana costs.
        addCard(Zone.BATTLEFIELD, playerA, "Fires of Invention");
        //
        addCard(Zone.HAND, playerA, "Grizzly Bears"); // {1}{G}, MV 2, bear 2/2
        addCard(Zone.BATTLEFIELD, playerA, "Forest", 2);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Grizzly Bears");
        setChoice(playerA, TestPlayer.CHOICE_NORMAL_COST); // pay {1}{G} instead of free

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertPermanentCount(playerA, "Grizzly Bears", 1);
        assertTappedCount("Forest", true, 2);
    }

    @Test
    public void test_TwoSpellsPerTurnLimit() {
        // Fires of Invention ruling:
        // If an effect allows or instructs you to cast a spell during another player's turn, you can't
        // do so. The restriction of Fires of Invention takes precedence over that permission. Similarly,
        // if an effect allows or instructs you to cast a third spell during your turn, you can't do so.
        // (2019-10-04)

        // You can cast spells only during your turn and you can cast no more than two spells each turn.
        // You may cast spells with mana value less than or equal to the number of lands you control without paying their mana costs.
        addCard(Zone.BATTLEFIELD, playerA, "Fires of Invention");
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 2);
        //
        addCard(Zone.HAND, playerA, "Grizzly Bears", 2); // {1}{G}, MV 2, bear 2/2
        // Lightning Bolt deals 3 damage to any target.
        addCard(Zone.HAND, playerA, "Lightning Bolt"); // {R}, MV 1

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Grizzly Bears", true);
        setChoice(playerA, "Cast without paying its mana cost (source: Fires of Invention"); // 1st spell free

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Grizzly Bears", true);
        setChoice(playerA, "Cast without paying its mana cost (source: Fires of Invention"); // 2nd spell free

        // Already cast two spells this turn, so a third spell cannot be cast until next turn
        checkPlayableAbility("3rd spell not castable on turn 1", 1, PhaseStep.PRECOMBAT_MAIN, playerA, "Cast Lightning Bolt", false);

        checkPlayableAbility("spell castable again on turn 3", 3, PhaseStep.PRECOMBAT_MAIN, playerA, "Cast Lightning Bolt", true);

        setStrictChooseMode(true);
        setStopAt(3, PhaseStep.BEGIN_COMBAT);
        execute();

        assertPermanentCount(playerA, "Grizzly Bears", 2);
        assertHandCount(playerA, "Lightning Bolt", 1);
    }

    @Test
    public void test_OnlyDuringYourTurn() {
        // Fires of Invention ruling:
        // If an effect allows or instructs you to cast a spell during another player's turn, you can't
        // do so. The restriction of Fires of Invention takes precedence over that permission. Similarly,
        // if an effect allows or instructs you to cast a third spell during your turn, you can't do so.
        // (2019-10-04)

        // You can cast spells only during your turn and you can cast no more than two spells each turn.
        addCard(Zone.BATTLEFIELD, playerA, "Fires of Invention");
        //
        // Lightning Bolt deals 3 damage to any target.
        addCard(Zone.HAND, playerA, "Lightning Bolt"); // {R}, instant
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 1);

        checkPlayableAbility("instant castable on own turn", 1, PhaseStep.PRECOMBAT_MAIN, playerA, "Cast Lightning Bolt", true);
        checkPlayableAbility("instant not castable on opponent turn", 2, PhaseStep.PRECOMBAT_MAIN, playerA, "Cast Lightning Bolt", false);

        setStrictChooseMode(true);
        setStopAt(2, PhaseStep.BEGIN_COMBAT);
        execute();

        assertHandCount(playerA, "Lightning Bolt", 1);
    }
}
