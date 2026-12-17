package org.mage.test.cards.single.fra;

import mage.constants.PhaseStep;
import mage.constants.Zone;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestPlayerBase;

/**
 * @author JayDi85
 */
public class OmnipresenceTest extends CardTestPlayerBase {

    @Test
    public void test_CastWithoutPayingManaCost_ByControlledCreatures() {
        // You may cast spells with mana value less than or equal to the number of creatures you control from your hand without paying their mana costs.
        addCard(Zone.BATTLEFIELD, playerA, "Omnipresence");
        //
        addCard(Zone.BATTLEFIELD, playerA, "Squire", 2); // 1/2, 2 creatures controlled
        addCard(Zone.HAND, playerA, "Grizzly Bears"); // {1}{G}, MV 2, bear 2/2
        addCard(Zone.HAND, playerA, "Gray Ogre"); // {2}{R}, MV 3, 2/2

        // With 2 creatures and no mana: MV 2 can be cast free, MV 3 cannot
        checkPlayableAbility("MV 2 castable with 2 creatures", 1, PhaseStep.PRECOMBAT_MAIN, playerA, "Cast Grizzly Bears", true);
        checkPlayableAbility("MV 3 not castable with 2 creatures", 1, PhaseStep.PRECOMBAT_MAIN, playerA, "Cast Gray Ogre", false);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Grizzly Bears", true);
        setChoice(playerA, "Cast without paying its mana cost (source: Omnipresence"); // cast free via Omnipresence

        // Now PlayerA controls 3 creatures, so MV 3 can be cast free
        checkPlayableAbility("MV 3 castable with 3 creatures", 1, PhaseStep.PRECOMBAT_MAIN, playerA, "Cast Gray Ogre", true);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Gray Ogre");
        setChoice(playerA, "Cast without paying its mana cost (source: Omnipresence"); // cast free via Omnipresence

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertPermanentCount(playerA, "Grizzly Bears", 1);
        assertPermanentCount(playerA, "Gray Ogre", 1);
    }

    @Test
    public void test_CastFromLibrary_CannotCastFree() {
        skipInitShuffling();

        // You may cast spells with mana value less than or equal to the number of creatures you control from your hand without paying their mana costs.
        addCard(Zone.BATTLEFIELD, playerA, "Omnipresence");
        //
        addCard(Zone.BATTLEFIELD, playerA, "Squire", 2); // 1/2, 2 creatures controlled
        // Play with the top card of your library revealed.
        // You may play lands and cast spells from the top of your library.
        addCard(Zone.BATTLEFIELD, playerA, "Future Sight");
        addCard(Zone.HAND, playerA, "Balduvian Bears"); // {1}{G}, MV 2, bear 2/2 in hand
        addCard(Zone.LIBRARY, playerA, "Grizzly Bears"); // {1}{G}, MV 2, bear 2/2 on top of library

        // Omnipresence applies only to spells cast from hand, not from library
        checkPlayableAbility("in hand castable for free", 1, PhaseStep.PRECOMBAT_MAIN, playerA, "Cast Balduvian Bears", true);
        checkPlayableAbility("top of library not castable for free", 1, PhaseStep.PRECOMBAT_MAIN, playerA, "Cast Grizzly Bears", false);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Balduvian Bears");
        setChoice(playerA, "Cast without paying its mana cost (source: Omnipresence"); // cast free via Omnipresence

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertPermanentCount(playerA, "Balduvian Bears", 1);
        assertPermanentCount(playerA, "Grizzly Bears", 0);
    }

    @Test
    public void test_XSpell_XIsZero() {
        // Omnipresence ruling:
        // If a spell has {X} in its mana cost, you must choose 0 as the value of X when casting it
        // without paying its mana cost.
        // (2026-08-21)

        // You may cast spells with mana value less than or equal to the number of creatures you control from your hand without paying their mana costs.
        addCard(Zone.BATTLEFIELD, playerA, "Omnipresence");
        //
        addCard(Zone.BATTLEFIELD, playerA, "Squire", 1); // 1/2, 1 creature controlled (MV of Blaze is 1)
        // Blaze deals X damage to any target.
        addCard(Zone.HAND, playerA, "Blaze"); // {X}{R}, MV 1

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Blaze", playerB);
        setChoice(playerA, "Cast without paying its mana cost (source: Omnipresence"); // cast free via Omnipresence (X = 0)

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertGraveyardCount(playerA, "Blaze", 1);
        assertLife(playerB, 20); // X = 0
    }

    @Test
    public void test_MandatoryAdditionalCost_MustBePaid() {
        // Omnipresence ruling:
        // If you cast a spell "without paying its mana cost," you can't choose to cast it for any
        // alternative costs. You can, however, pay additional costs, such as kicker costs. If the card
        // has any mandatory additional costs, such as that of Tormenting Voice, those must be paid to
        // cast the spell.
        // (2026-08-21)

        // You may cast spells with mana value less than or equal to the number of creatures you control from your hand without paying their mana costs.
        addCard(Zone.BATTLEFIELD, playerA, "Omnipresence");
        //
        addCard(Zone.BATTLEFIELD, playerA, "Squire", 2); // 1/2, 2 creatures controlled
        // As an additional cost to cast this spell, discard a card.
        // Draw two cards.
        addCard(Zone.HAND, playerA, "Tormenting Voice"); // {1}{R}, MV 2
        addCard(Zone.HAND, playerA, "Mountain"); // card to discard

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Tormenting Voice");
        setChoice(playerA, "Cast without paying its mana cost (source: Omnipresence"); // cast free via Omnipresence
        setChoice(playerA, "Mountain"); // mandatory additional discard cost

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertGraveyardCount(playerA, "Tormenting Voice", 1);
        assertGraveyardCount(playerA, "Mountain", 1);
        assertHandCount(playerA, 2);
    }

    @Test
    public void test_NormalTimingRestrictions() {
        // Omnipresence ruling:
        // You must follow the normal timing permissions and restrictions of each spell you cast.
        // (2026-08-21)

        // You may cast spells with mana value less than or equal to the number of creatures you control from your hand without paying their mana costs.
        addCard(Zone.BATTLEFIELD, playerA, "Omnipresence");
        //
        addCard(Zone.BATTLEFIELD, playerA, "Squire", 2); // 1/2, 2 creatures controlled
        addCard(Zone.HAND, playerA, "Grizzly Bears"); // {1}{G}, MV 2, creature (sorcery timing)

        checkPlayableAbility("creature castable in main phase", 1, PhaseStep.PRECOMBAT_MAIN, playerA, "Cast Grizzly Bears", true);
        checkPlayableAbility("creature not castable in combat", 1, PhaseStep.BEGIN_COMBAT, playerA, "Cast Grizzly Bears", false);

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_COMBAT);
        execute();
    }
}
