package org.mage.test.cards.enchantments;

import mage.constants.PhaseStep;
import mage.constants.SubType;
import mage.constants.Zone;
import mage.counters.CounterType;
import mage.game.permanent.Permanent;
import org.junit.Assert;
import org.junit.Test;
import org.mage.test.player.TestPlayer;
import org.mage.test.serverside.base.CardTestPlayerBase;

import java.util.List;
import java.util.stream.Collectors;

/**
 * Tests copy interactions involving Sagas and transforming double-faced Saga cards.
 * <p>
 * 707.2
 * When copying an object, the copy acquires the copiable values of the original object's
 * characteristics and, when copying a spell, choices made when casting or activating it (modes,
 * targets, the value of X, whether it was kicked, how it will affect multiple targets, and so
 * on). The copiable values are the values derived from the text printed on the object (that text
 * being name, mana cost, color indicator, card type, subtype, supertype, rules text, power,
 * toughness, loyalty, and/or defense), as modified by other copy effects, by its face-down
 * status, and by "as . . . enters" and "as . . . is turned face up" abilities that set power and
 * toughness (and may also set additional characteristics). Other effects (including type-changing
 * and text-changing effects), status, counters, and stickers are not copied.
 * <p>
 * 707.2a
 * A copy acquires the color of the object it's copying because that value is derived from its
 * mana cost or color indicator. A copy acquires the abilities of the object it's copying because
 * those values are derived from its rules text. A copy doesn't wind up with two values of each
 * ability (that is, it doesn't copy the object's abilities and its rules text, then have that
 * rules text define a new set of abilities).
 * <p>
 * 707.8
 * When copying a double-faced permanent or a melded permanent, use the copiable values of the
 * face that's currently up to determine the characteristics of the copy. See rule 712,
 * "Double-Faced Cards" and rule 713, "Meld Cards."
 * <p>
 * 707.8a
 * If an effect creates a token that is a copy of a double-faced permanent or a double-faced card
 * not on the battlefield, the resulting token is a double-faced token that has both a front face
 * and a back face. The characteristics of each face are determined by the copiable values of the
 * same face of the permanent or card it is a copy of, as modified by any other copy effects that
 * apply to that object. If the token is a copy of a double-faced permanent with its back face up,
 * the token enters the battlefield with its back face up. This rule does not apply to tokens that
 * are created with their own set of characteristics and enter the battlefield as a copy of a
 * double-faced object due to a replacement effect.
 * <p>
 * 715.3a
 * Each Saga without read ahead has the intrinsic ability "This Saga enters with a lore counter on
 * it." This ability creates a replacement effect (see rule 614.1c).
 * <p>
 * 715.4
 * If the number of lore counters on a Saga permanent with one or more chapter abilities is
 * greater than or equal to its final chapter number, and it isn't the source of a chapter ability
 * that has triggered but not yet left the stack, that Saga's controller sacrifices it. This
 * state-based action doesn't use the stack.
 *
 * @author JayDi85
 */
public class SagaCopyTest extends CardTestPlayerBase {

    @Test
    public void test_CopyTransformedSagaBackFace_NotSacrificed_MirageMirror() {
        // Azusa's Many Journeys // Likeness of the Seeker ruling:
        // Each face of a transforming double-faced card has its own set of characteristics: name,
        // types, subtypes, abilities, and so on. While a transforming double-faced permanent is on
        // the battlefield, consider only the characteristics of the face that's currently up. The
        // other set of characteristics is ignored.
        // (2022-02-18)

        // (As this Saga enters and after your draw step, add a lore counter.)
        // I -- You may play an additional land this turn.
        // II -- You gain 3 life.
        // III -- Exile this Saga, then return it to the battlefield transformed under your control.
        // Back face: Likeness of the Seeker (3/3 Enchantment Creature -- Human Monk)
        addCard(Zone.HAND, playerA, "Azusa's Many Journeys"); // {1}{G}
        // {2}: Mirage Mirror becomes a copy of target artifact, creature, enchantment, or land until end of turn.
        addCard(Zone.BATTLEFIELD, playerA, "Mirage Mirror");
        addCard(Zone.BATTLEFIELD, playerA, "Forest", 2);
        addCard(Zone.BATTLEFIELD, playerA, "Wastes", 2);

        // Turn 1: cast Azusa's Many Journeys (I)
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Azusa's Many Journeys");
        // Turn 3 M1: II (+3 life)
        // Turn 5 M1: III (exile and return transformed as Likeness of the Seeker)
        waitStackResolved(5, PhaseStep.PRECOMBAT_MAIN);
        checkPermanentCount("transformed into Likeness of the Seeker", 5, PhaseStep.PRECOMBAT_MAIN, playerA, "Likeness of the Seeker", 1);

        // Become a copy of the transformed back face (not a Saga -> must not be sacrificed by Saga SBA)
        activateAbility(5, PhaseStep.PRECOMBAT_MAIN, playerA, "{2}: {this} becomes a copy", "Likeness of the Seeker");
        waitStackResolved(5, PhaseStep.PRECOMBAT_MAIN);
        checkPermanentCount("both Likeness of the Seeker remain on battlefield", 5, PhaseStep.POSTCOMBAT_MAIN, playerA, "Likeness of the Seeker", 2);
        checkGraveyardCount("Mirage Mirror was not sacrificed", 5, PhaseStep.POSTCOMBAT_MAIN, playerA, "Mirage Mirror", 0);

        setStrictChooseMode(true);
        setStopAt(6, PhaseStep.UPKEEP);
        execute();

        assertLife(playerA, 20 + 3);
        assertPermanentCount(playerA, "Likeness of the Seeker", 1);
        assertPermanentCount(playerA, "Mirage Mirror", 1);
        assertGraveyardCount(playerA, "Mirage Mirror", 0);
    }

    @Test
    public void test_EnterAsCopyOfTransformedSagaBackFace_EstridsInvocation_TheTrueScriptures() {
        // {4}{B}: Exile Sheoldred, then return it to the battlefield transformed under its owner's control.
        // Activate only as a sorcery and only if an opponent has eight or more cards in their graveyard.
        // Back face: The True Scriptures (Enchantment -- Saga)
        // I -- For each opponent, destroy up to one target creature or planeswalker that player controls.
        addCard(Zone.BATTLEFIELD, playerA, "Sheoldred");
        addCard(Zone.GRAVEYARD, playerB, "Swamp", 8);
        addCard(Zone.BATTLEFIELD, playerB, "Grizzly Bears");
        addCard(Zone.BATTLEFIELD, playerB, "Runeclaw Bear");
        addCard(Zone.BATTLEFIELD, playerB, "Balduvian Bears");
        // You may have Estrid's Invocation enter as a copy of an enchantment you control, except it has
        // "At the beginning of your upkeep, you may exile this enchantment. If you do, return it to the battlefield under its owner's control."
        addCard(Zone.HAND, playerA, "Estrid's Invocation"); // {2}{U}
        addCard(Zone.BATTLEFIELD, playerA, "Swamp", 5);
        addCard(Zone.BATTLEFIELD, playerA, "Island", 3);

        // Transform Sheoldred into The True Scriptures
        activateManaAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Add {B}", 5);
        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{4}{B}: Exile");
        addTarget(playerA, "Grizzly Bears"); // original Chapter I target
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);
        checkPermanentCount("Sheoldred transformed", 1, PhaseStep.PRECOMBAT_MAIN, playerA, "The True Scriptures", 1);
        checkGraveyardCount("Grizzly Bears destroyed by original", 1, PhaseStep.PRECOMBAT_MAIN, playerB, "Grizzly Bears", 1);

        // Cast Estrid's Invocation entering as a copy of The True Scriptures (Enchantment -- Saga, not 0/0 creature)
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Estrid's Invocation");
        setChoice(playerA, true); // enter as copy
        setChoice(playerA, "The True Scriptures"); // enchantment to copy
        addTarget(playerA, "Runeclaw Bear"); // copy Chapter I target
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);
        checkPermanentCount("copy enters as The True Scriptures", 1, PhaseStep.PRECOMBAT_MAIN, playerA, "The True Scriptures", 2);
        checkGraveyardCount("Estrid's Invocation did not die as 0/0 creature", 1, PhaseStep.PRECOMBAT_MAIN, playerA, "Estrid's Invocation", 0);
        checkGraveyardCount("Runeclaw Bear destroyed by copy", 1, PhaseStep.PRECOMBAT_MAIN, playerB, "Runeclaw Bear", 1);

        // Turn 3 upkeep: blink Estrid's Invocation and re-enter as copy of The True Scriptures
        setChoice(playerA, true); // exile and return
        setChoice(playerA, true); // enter as copy
        setChoice(playerA, "The True Scriptures"); // enchantment to copy
        addTarget(playerA, "Balduvian Bears"); // re-entered copy Chapter I target

        setStrictChooseMode(true);
        setStopAt(3, PhaseStep.DRAW);
        execute();

        assertPermanentCount(playerA, "The True Scriptures", 2);
        assertGraveyardCount(playerA, "Estrid's Invocation", 0);
        assertGraveyardCount(playerB, "Balduvian Bears", 1);

        List<Permanent> scriptures = currentGame.getBattlefield().getAllActivePermanents(playerA.getId()).stream()
                .filter(p -> p.getName().equals("The True Scriptures"))
                .collect(Collectors.toList());
        Assert.assertEquals(2, scriptures.size());
        for (Permanent p : scriptures) {
            Assert.assertTrue("Must be Enchantment: " + p, p.isEnchantment(currentGame));
            Assert.assertTrue("Must be Saga: " + p, p.hasSubtype(SubType.SAGA, currentGame));
            Assert.assertFalse("Must not be Creature: " + p, p.isCreature(currentGame));
            Assert.assertEquals("Must have 1 lore counter: " + p, 1, p.getCounters(currentGame).getCount(CounterType.LORE));
        }
    }

    @Test
    public void test_TokenCopyOfTransformedSagaBackFace_MythosOfIlluna_TheTrueScriptures() {
        // {4}{B}: Exile Sheoldred, then return it to the battlefield transformed under its owner's control.
        // Back face: The True Scriptures (Enchantment -- Saga)
        // I -- For each opponent, destroy up to one target creature or planeswalker that player controls.
        addCard(Zone.BATTLEFIELD, playerA, "Sheoldred");
        addCard(Zone.GRAVEYARD, playerB, "Swamp", 8);
        addCard(Zone.BATTLEFIELD, playerB, "Grizzly Bears");
        addCard(Zone.BATTLEFIELD, playerB, "Runeclaw Bear");
        // Create a token that's a copy of target permanent.
        addCard(Zone.HAND, playerA, "Mythos of Illuna"); // {2}{U}{U}
        addCard(Zone.BATTLEFIELD, playerA, "Swamp", 5);
        addCard(Zone.BATTLEFIELD, playerA, "Island", 4);

        activateManaAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Add {B}", 5);
        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{4}{B}: Exile");
        addTarget(playerA, "Grizzly Bears"); // original Chapter I target
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Mythos of Illuna", "The True Scriptures");
        addTarget(playerA, "Runeclaw Bear"); // token copy Chapter I target

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertPermanentCount(playerA, "The True Scriptures", 2);
        assertGraveyardCount(playerB, "Grizzly Bears", 1);
        assertGraveyardCount(playerB, "Runeclaw Bear", 1);

        List<Permanent> scriptures = currentGame.getBattlefield().getAllActivePermanents(playerA.getId()).stream()
                .filter(p -> p.getName().equals("The True Scriptures"))
                .collect(Collectors.toList());
        Assert.assertEquals(2, scriptures.size());
        for (Permanent p : scriptures) {
            Assert.assertTrue("Must be Enchantment: " + p, p.isEnchantment(currentGame));
            Assert.assertTrue("Must be Saga: " + p, p.hasSubtype(SubType.SAGA, currentGame));
            Assert.assertFalse("Must not be Creature: " + p, p.isCreature(currentGame));
            Assert.assertEquals("Must have 1 lore counter: " + p, 1, p.getCounters(currentGame).getCount(CounterType.LORE));
        }
    }

    @Test
    public void test_CopyOfCopySagaLoop_EntersWithSingleLoreCounter_HaraldUnitesTheElves_MoritteOfTheFrost() {
        // Moritte of the Frost ruling:
        // Any enters-the-battlefield abilities of the copied permanent will trigger when Moritte
        // enters the battlefield. Any "as [this permanent] enters the battlefield" or "[this
        // permanent] enters the battlefield with" abilities of the chosen permanent will also work.
        // (2021-02-05)
        //
        // Moritte of the Frost ruling:
        // If the chosen permanent is copying something else, Moritte will use the copiable values
        // of the chosen permanent. In most cases, it will be a copy of whatever the chosen
        // permanent is copying. If it's copying a permanent or card with {X} in its mana cost, X
        // is 0.
        // (2021-02-05)

        // (As this Saga enters and after your draw step, add a lore counter. Sacrifice after III.)
        // I -- Mill three cards. You may put an Elf or Tyvar card from your graveyard onto the battlefield.
        // II -- Put a +1/+1 counter on each Elf you control.
        addCard(Zone.HAND, playerA, "Harald Unites the Elves@harald"); // {2}{B}{G}
        // Changeling; You may have Moritte enter as a copy of a permanent you control,
        // except it's legendary and snow in addition to its other types...
        addCard(Zone.GRAVEYARD, playerA, "Moritte of the Frost@moritte1");
        // Changeling; You may have Moritte enter as a copy of a permanent you control,
        // except it's legendary and snow in addition to its other types...
        addCard(Zone.GRAVEYARD, playerA, "Moritte of the Frost@moritte2");
        // 1/1 Elf (detects any spurious Chapter II trigger)
        addCard(Zone.BATTLEFIELD, playerA, "Llanowar Elves");
        addCard(Zone.BATTLEFIELD, playerA, "Swamp", 2);
        addCard(Zone.BATTLEFIELD, playerA, "Forest", 2);

        removeAllCardsFromLibrary(playerA);
        addCard(Zone.LIBRARY, playerA, "Plains", 25);
        skipInitShuffling();

        // 1. Cast @harald -> Chapter I puts @moritte1 onto battlefield copying @harald
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Harald Unites the Elves");
        setChoice(playerA, "@moritte1"); // return @moritte1 from graveyard
        setChoice(playerA, true); // enter as copy
        setChoice(playerA, "@harald"); // copy original Harald

        // 2. @moritte1 Chapter I puts @moritte2 onto battlefield copying @moritte1 (copy of copy)
        setChoice(playerA, "@moritte2"); // return @moritte2 from graveyard
        setChoice(playerA, true); // enter as copy
        setChoice(playerA, "@moritte1"); // copy Legendary Moritte-Harald
        setChoice(playerA, "@moritte1"); // Legend rule: keep @moritte1, put @moritte2 into graveyard

        // 3. @moritte2 Chapter I returns @moritte2 itself copying @moritte1, then keeps @moritte2
        setChoice(playerA, "@moritte2"); // return @moritte2 itself from graveyard
        setChoice(playerA, true); // enter as copy
        setChoice(playerA, "@moritte1"); // copy @moritte1
        setChoice(playerA, "@moritte2"); // Legend rule: keep @moritte2, put @moritte1 into graveyard

        // 4. @moritte2 Chapter I returns @moritte1 copying @moritte2, then keeps @moritte1
        setChoice(playerA, "@moritte1"); // return @moritte1 from graveyard
        setChoice(playerA, true); // enter as copy
        setChoice(playerA, "@moritte2"); // copy @moritte2
        setChoice(playerA, "@moritte1"); // Legend rule: keep @moritte1, put @moritte2 into graveyard

        // 5. @moritte1 Chapter I returns @moritte2 copying @harald, then keeps @moritte2
        setChoice(playerA, "@moritte2"); // return @moritte2 from graveyard
        setChoice(playerA, true); // enter as copy
        setChoice(playerA, "@harald"); // copy original Harald
        setChoice(playerA, "@moritte2"); // Legend rule: keep @moritte2, put @moritte1 into graveyard

        // 6. Stop loop on @moritte2 Chapter I
        setChoice(playerA, TestPlayer.CHOICE_SKIP); // decline returning another Elf

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        // No copy ever entered with 2 lore counters, so Chapter II never triggered
        assertCounterCount(playerA, "Llanowar Elves", CounterType.P1P1, 0);
        assertPowerToughness(playerA, "Llanowar Elves", 1, 1);
        assertPermanentCount(playerA, "Harald Unites the Elves", 2);
        assertGraveyardCount(playerA, "Moritte of the Frost", 1);

        List<Permanent> haralds = currentGame.getBattlefield().getAllActivePermanents(playerA.getId()).stream()
                .filter(p -> p.getName().equals("Harald Unites the Elves"))
                .collect(Collectors.toList());
        Assert.assertEquals(2, haralds.size());
        for (Permanent p : haralds) {
            Assert.assertEquals("Every Harald must have exactly 1 lore counter: " + p, 1, p.getCounters(currentGame).getCount(CounterType.LORE));
        }
    }
}
