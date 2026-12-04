package org.mage.test.cards.abilities.keywords;

import mage.abilities.keyword.HasteAbility;
import mage.constants.PhaseStep;
import mage.constants.Zone;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestPlayerBase;

/**
 * @author BetaSteward, JayDi85
 */
public class MadnessTest extends CardTestPlayerBase {

    /**
     * 702.34. Madness 702.34a Madness is a keyword that represents two
     * abilities. The first is a static ability that functions while the card
     * with madness is in a player's hand. The second is a triggered ability
     * that functions when the first ability is applied. “Madness [cost]” means
     * “If a player would discard this card, that player discards it, but may
     * exile it instead of putting it into their graveyard” and “When this
     * card is exiled this way, its owner may cast it by paying [cost] rather
     * than paying its mana cost. If that player doesn't, they put this
     * card into their graveyard.” 702.34b Casting a spell using its
     * madness ability follows the rules for paying alternative costs in rules
     * 601.2b and 601.2e–g.
     * <p>
     * Arrogant Wurm 3GG Creature -- Wurm 4/4 Trample Madness {2}{G} (If you
     * discard this card, you may cast it for its madness cost instead of
     * putting it into your graveyard.)
     * <p>
     * Raven's Crime B Sorcery Target player discards a card. Retrace (You may
     * cast this card from your graveyard by discarding a land card in addition
     * to paying its other costs.)
     */
    @Test
    public void testMadness() {
        addCard(Zone.BATTLEFIELD, playerA, "Forest", 3);
        //
        // Madness {2}{G} (If you discard this card, discard it into exile. When you do, cast it for its madness cost or put it into your graveyard.)
        addCard(Zone.HAND, playerA, "Arrogant Wurm");
        //
        // Target player discards a card.
        addCard(Zone.HAND, playerA, "Raven's Crime"); // {B}
        addCard(Zone.BATTLEFIELD, playerA, "Swamp", 1);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Raven's Crime", playerA);
        setChoice(playerA, true); // use madness triggered ability

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertPermanentCount(playerA, "Arrogant Wurm", 1);
        assertGraveyardCount(playerA, "Raven's Crime", 1);
        assertHandCount(playerA, 0);

    }

    @Test
    public void testNoMadness() {
        addCard(Zone.BATTLEFIELD, playerA, "Forest", 3);
        addCard(Zone.BATTLEFIELD, playerA, "Swamp", 1);
        addCard(Zone.HAND, playerA, "Arrogant Wurm");
        addCard(Zone.HAND, playerA, "Raven's Crime");

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Raven's Crime", playerA);
        setChoice(playerA, false);

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertPermanentCount(playerA, "Arrogant Wurm", 0);
        assertGraveyardCount(playerA, "Raven's Crime", 1);
        assertGraveyardCount(playerA, "Arrogant Wurm", 1);
        assertHandCount(playerA, 0);
    }

    @Test
    public void testFalkenrathGorger() {
        addCard(Zone.BATTLEFIELD, playerA, "Swamp", 3);

        // Each Vampire creature card you own that isn't on the battlefield has madness. Its madness cost is equal to its mana cost.
        addCard(Zone.BATTLEFIELD, playerA, "Falkenrath Gorger", 1);

        // Sacrifice a creature: Vampire Aristocrat gets +2/+2 until end of turn.
        addCard(Zone.HAND, playerA, "Vampire Aristocrat"); // {2}{B}

        addCard(Zone.BATTLEFIELD, playerB, "Swamp", 6);
        // Target player discards two cards. If you cast this spell during your main phase, that player discards four cards instead.
        addCard(Zone.HAND, playerB, "Haunting Hymn");

        setStrictChooseMode(true);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerB, "Haunting Hymn", playerA);
        setChoice(playerA, true); // Can't Vampirefor madness cost

        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertPermanentCount(playerA, "Vampire Aristocrat", 1);
        assertGraveyardCount(playerA, 0);

        assertGraveyardCount(playerB, 1);
        assertGraveyardCount(playerB, "Haunting Hymn", 1);
    }

    @Test
    public void testAvacynsJudgment() {
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 5);

        // Madness {X}{R}
        // Avacyn's Judgment deals 2 damage divided as you choose among any number of target creatures and/or players.
        // If Avacyn's Judgment's madness cost was paid, it deals X damage divided as you choose among those creatures and/or players instead.
        addCard(Zone.HAND, playerA, "Avacyn's Judgment", 1);

        addCard(Zone.BATTLEFIELD, playerB, "Pillarfield Ox", 1);

        addCard(Zone.BATTLEFIELD, playerB, "Swamp", 6);
        // Target player discards two cards. If you cast this spell during your main phase, that player discards four cards instead.
        addCard(Zone.HAND, playerB, "Haunting Hymn");

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerB, "Haunting Hymn", playerA);
        setChoice(playerA, true); // use madness triggered ability
        setChoice(playerA, "X=4");
        addTargetAmount(playerA, "Pillarfield Ox", 4);

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertGraveyardCount(playerB, "Haunting Hymn", 1);
        assertGraveyardCount(playerA, "Avacyn's Judgment", 1);
        assertGraveyardCount(playerB, "Pillarfield Ox", 1);
    }

    /**
     * Falkenrath Gorger + Asylum Visitor (& probably any Vampire with printed
     * Madness) + Olivia, Mobilized for War - Haste part of the triggered effect
     * may not affect entering Vampire properly, please read further for more
     * details.
     * <p>
     * When I cast Falkenrath Gorger and then discarded Asylum Visitor with
     * Olivia, Mobilized for War 's triggered ability, two Madness pop-ups
     * appeared, I have used the first one, Asylum Visitor entered the
     * battlefield, Olivia triggered again and I used the ability to give Asylum
     * Visitor Haste and +1/+1. Then the second Madness trigger resolved for the
     * Visitor and I have cancelled it (by choosing "No" at first pop-up, but
     * from what I have tested, the choice at this point does not matter).
     * Asylum Visitor lost Haste and was both visually and functionally affected
     * by Summoning Sickness.
     * <p>
     * I was able to avoid this issue by cancelling the first Madness pop-up and
     * then using only the second one.
     */
    @Test
    public void testFalkenrathGorgerWithAsylumVisitor() {
        addCard(Zone.BATTLEFIELD, playerA, "Swamp", 2);
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 1);

        // Flying
        // Whenever another creature you control enters, you may discard a card. If you do, put a +1/+1 counter on that creature,
        // it gains haste until end of turn, and it becomes a Vampire in addition to its other types.
        addCard(Zone.BATTLEFIELD, playerA, "Olivia, Mobilized for War", 1);

        // Each Vampire creature card you own that isn't on the battlefield has madness. Its madness cost is equal to its mana cost.
        addCard(Zone.HAND, playerA, "Falkenrath Gorger", 1); // Creature Vampire 2/1 {R}
        // At the beginning of each player's upkeep, if that player has no cards in hand, you draw a card and you lose 1 life.
        // Madness {1}{B}
        addCard(Zone.HAND, playerA, "Asylum Visitor"); // Creature Vampire 3/1 {1}{B}
        addCard(Zone.HAND, playerA, "Forest");

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Falkenrath Gorger");

        setChoice(playerA, true); // Discard a card and put a +1/+1 counter on that creature, it gains haste until end of turn, and it becomes a Vampire in addition to its other types?
        setChoice(playerA, "Asylum Visitor"); // Card to discard from Falkenrath entering by Olivia effect
        setChoice(playerA, "Asylum Visito"); // Madness {1}{B}
        setChoice(playerA, true); // use madness triggered ability
        setChoice(playerA, true); // Discard a card and put a +1/+1 counter on that creature, it gains haste until end of turn, and it becomes a Vampire in addition to its other types?
        setChoice(playerA, "Forest");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertPermanentCount(playerA, "Falkenrath Gorger", 1);
        assertPermanentCount(playerA, "Asylum Visitor", 1);

        assertPowerToughness(playerA, "Falkenrath Gorger", 3, 2);
        assertAbility(playerA, "Falkenrath Gorger", HasteAbility.getInstance(), true);

        assertPowerToughness(playerA, "Asylum Visitor", 4, 2);
        assertAbility(playerA, "Asylum Visitor", HasteAbility.getInstance(), true);

        assertGraveyardCount(playerA, "Forest", 1);
    }

    @Test
    public void test_Madness_TransformingDoubleFacedCard_VoldarenPariah() {
        addCard(Zone.BATTLEFIELD, playerA, "Swamp", 1); // pays Raven's Crime {B}
        addCard(Zone.BATTLEFIELD, playerA, "Swamp", 3); // pays Madness {B}{B}{B}
        // Flying
        // Madness {B}{B}{B}
        addCard(Zone.HAND, playerA, "Voldaren Pariah"); // {3}{B}{B} Creature -- Vampire Horror 3/3 (TDFC)
        // Target player discards a card.
        addCard(Zone.HAND, playerA, "Raven's Crime"); // {B}

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Raven's Crime", playerA);
        setChoice(playerA, true); // cast Voldaren Pariah for madness {B}{B}{B}

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertPermanentCount(playerA, "Voldaren Pariah", 1);
        assertPowerToughness(playerA, "Voldaren Pariah", 3, 3);
        assertGraveyardCount(playerA, "Raven's Crime", 1);
        assertGraveyardCount(playerA, "Voldaren Pariah", 0);
        assertExileCount(playerA, "Voldaren Pariah", 0);
        assertTappedCount("Swamp", true, 1 + 3);
    }

    @Test
    public void test_Madness_TransformingDoubleFacedCard_Decline_VoldarenPariah() {
        addCard(Zone.BATTLEFIELD, playerA, "Swamp", 1); // pays Raven's Crime {B}
        addCard(Zone.BATTLEFIELD, playerA, "Swamp", 3);
        // Madness {B}{B}{B}
        addCard(Zone.HAND, playerA, "Voldaren Pariah"); // {3}{B}{B} Creature -- Vampire Horror (TDFC)
        // Target player discards a card.
        addCard(Zone.HAND, playerA, "Raven's Crime"); // {B}

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Raven's Crime", playerA);
        setChoice(playerA, false); // decline madness

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertPermanentCount(playerA, "Voldaren Pariah", 0);
        assertGraveyardCount(playerA, "Voldaren Pariah", 1);
        assertExileCount(playerA, "Voldaren Pariah", 0);
        assertTappedCount("Swamp", true, 1);
    }

    @Test
    public void test_Madness_FalkenrathGorger_TransformingDoubleFacedCard_HeirOfFalkenrath() {
        addCard(Zone.BATTLEFIELD, playerA, "Swamp", 1); // pays Raven's Crime {B}
        addCard(Zone.BATTLEFIELD, playerA, "Swamp", 2); // pays Heir of Falkenrath {1}{B}
        // Each Vampire creature card you own that isn't on the battlefield has madness. The madness cost is equal to its mana cost.
        addCard(Zone.BATTLEFIELD, playerA, "Falkenrath Gorger");
        // Discard a card: Transform this creature. Activate only once each turn.
        addCard(Zone.HAND, playerA, "Heir of Falkenrath"); // {1}{B} Creature -- Vampire 2/1 (TDFC)
        // Target player discards a card.
        addCard(Zone.HAND, playerA, "Raven's Crime"); // {B}

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Raven's Crime", playerA);
        setChoice(playerA, true); // cast Heir of Falkenrath for madness {1}{B}

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertPermanentCount(playerA, "Heir of Falkenrath", 1);
        assertPowerToughness(playerA, "Heir of Falkenrath", 2, 1);
        assertGraveyardCount(playerA, "Heir of Falkenrath", 0);
        assertTappedCount("Swamp", true, 1 + 2);
    }

    @Test
    public void test_Madness_FalkenrathGorger_ModalDoubleFacedCardFront_ValentinDeanOfTheVein() {
        addCard(Zone.BATTLEFIELD, playerA, "Swamp", 1); // pays Raven's Crime {B}
        addCard(Zone.BATTLEFIELD, playerA, "Swamp", 1); // pays Valentin {B}
        // Each Vampire creature card you own that isn't on the battlefield has madness. The madness cost is equal to its mana cost.
        addCard(Zone.BATTLEFIELD, playerA, "Falkenrath Gorger");
        // Valentin, Dean of the Vein {B} (1/1 Vampire Warlock) // Lisette, Dean of the Root {2}{G}{G} (4/4 Human Druid)
        addCard(Zone.HAND, playerA, "Valentin, Dean of the Vein");
        // Target player discards a card.
        addCard(Zone.HAND, playerA, "Raven's Crime"); // {B}

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Raven's Crime", playerA);
        setChoice(playerA, true); // use madness trigger
        setChoice(playerA, "Cast Valentin, Dean of the Vein"); // choose front face ({B})

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertPermanentCount(playerA, "Valentin, Dean of the Vein", 1);
        assertPermanentCount(playerA, "Lisette, Dean of the Root", 0);
        assertPowerToughness(playerA, "Valentin, Dean of the Vein", 1, 1);
        assertTappedCount("Swamp", true, 1 + 1);
    }

    @Test
    public void test_Madness_FalkenrathGorger_ModalDoubleFacedCardBack_ValentinDeanOfTheVein() {
        addCard(Zone.BATTLEFIELD, playerA, "Swamp", 1); // pays Raven's Crime {B}
        addCard(Zone.BATTLEFIELD, playerA, "Forest", 4); // pays Lisette {2}{G}{G}
        // Each Vampire creature card you own that isn't on the battlefield has madness. The madness cost is equal to its mana cost.
        addCard(Zone.BATTLEFIELD, playerA, "Falkenrath Gorger");
        // Valentin, Dean of the Vein {B} (1/1 Vampire Warlock) // Lisette, Dean of the Root {2}{G}{G} (4/4 Human Druid)
        addCard(Zone.HAND, playerA, "Valentin, Dean of the Vein");
        // Target player discards a card.
        addCard(Zone.HAND, playerA, "Raven's Crime"); // {B}

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Raven's Crime", playerA);
        setChoice(playerA, true); // use madness trigger
        setChoice(playerA, "Cast Lisette, Dean of the Root"); // choose back face ({2}{G}{G})

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertPermanentCount(playerA, "Lisette, Dean of the Root", 1);
        assertPermanentCount(playerA, "Valentin, Dean of the Vein", 0);
        assertPowerToughness(playerA, "Lisette, Dean of the Root", 4, 4);
        assertTappedCount("Swamp", true, 1);
        assertTappedCount("Forest", true, 4);
    }

    @Test
    public void test_Madness_FalkenrathGorger_AdventureCreature_FoulmireKnight() {
        addCard(Zone.BATTLEFIELD, playerA, "Swamp", 1); // pays Raven's Crime {B}
        addCard(Zone.BATTLEFIELD, playerA, "Swamp", 1); // pays Foulmire Knight {B}
        // Each Vampire creature card you own that isn't on the battlefield has madness. The madness cost is equal to its mana cost.
        addCard(Zone.BATTLEFIELD, playerA, "Falkenrath Gorger");
        // Creatures you control are every creature type. The same is true for creature spells you control and creature cards you own that aren't on the battlefield.
        addCard(Zone.BATTLEFIELD, playerA, "Maskwood Nexus");
        // Foulmire Knight {B} (1/1 Deathtouch) // Profane Insight {2}{B} (Instant -- Adventure: draw a card, lose 1 life)
        addCard(Zone.HAND, playerA, "Foulmire Knight");
        // Target player discards a card.
        addCard(Zone.HAND, playerA, "Raven's Crime"); // {B}

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Raven's Crime", playerA);
        setChoice(playerA, true); // use madness trigger
        setChoice(playerA, "Cast Foulmire Knight"); // choose creature side ({B})

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertPermanentCount(playerA, "Foulmire Knight", 1);
        assertExileCount(playerA, "Foulmire Knight", 0);
        assertTappedCount("Swamp", true, 1 + 1);
    }

    @Test
    public void test_Madness_FalkenrathGorger_AdventureSpell_FoulmireKnight() {
        addCard(Zone.BATTLEFIELD, playerA, "Swamp", 1); // pays Raven's Crime {B}
        addCard(Zone.BATTLEFIELD, playerA, "Swamp", 3); // pays Profane Insight {2}{B}
        // Each Vampire creature card you own that isn't on the battlefield has madness. The madness cost is equal to its mana cost.
        addCard(Zone.BATTLEFIELD, playerA, "Falkenrath Gorger");
        // Creatures you control are every creature type. The same is true for creature spells you control and creature cards you own that aren't on the battlefield.
        addCard(Zone.BATTLEFIELD, playerA, "Maskwood Nexus");
        // Foulmire Knight {B} (1/1 Deathtouch) // Profane Insight {2}{B} (Instant -- Adventure: You draw a card and you lose 1 life.)
        addCard(Zone.HAND, playerA, "Foulmire Knight");
        // Target player discards a card.
        addCard(Zone.HAND, playerA, "Raven's Crime"); // {B}

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Raven's Crime", playerA);
        setChoice(playerA, true); // use madness trigger
        setChoice(playerA, "Cast Profane Insight"); // choose Adventure side ({2}{B})

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertPermanentCount(playerA, "Foulmire Knight", 0);
        assertExileCount(playerA, "Foulmire Knight", 1); // sent on an adventure
        assertHandCount(playerA, 1); // drew 1 card from Profane Insight
        assertLife(playerA, 20 - 1);
        assertTappedCount("Swamp", true, 1 + 3);
    }

    @Test
    public void test_Madness_FalkenrathGorger_ModalDoubleFacedLandBack_KazanduMammoth() {
        // Kazandu Mammoth // Kazandu Valley ruling:
        // If an effect allows you to play a specific modal double-faced card, you may cast it as a spell or play it as a
        // land, as determined by which face you choose to play. If an effect allows you to cast (rather than "play") a
        // specific modal double-faced card, you can't play it as a land.
        // (2020-09-25)
        addCard(Zone.BATTLEFIELD, playerA, "Swamp", 1); // pays Raven's Crime {B}
        addCard(Zone.BATTLEFIELD, playerA, "Forest", 3); // pays Kazandu Mammoth {1}{G}{G}
        // Each Vampire creature card you own that isn't on the battlefield has madness. The madness cost is equal to its mana cost.
        addCard(Zone.BATTLEFIELD, playerA, "Falkenrath Gorger");
        // Creatures you control are every creature type. The same is true for creature spells you control and creature cards you own that aren't on the battlefield.
        addCard(Zone.BATTLEFIELD, playerA, "Maskwood Nexus");
        // Kazandu Mammoth {1}{G}{G} (3/3 Creature -- Elephant) // Kazandu Valley (Land)
        addCard(Zone.HAND, playerA, "Kazandu Mammoth");
        // Target player discards a card.
        addCard(Zone.HAND, playerA, "Raven's Crime"); // {B}

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Raven's Crime", playerA);
        setChoice(playerA, true); // only Kazandu Mammoth is castable; land back face is not offered

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertPermanentCount(playerA, "Kazandu Mammoth", 1);
        assertPermanentCount(playerA, "Kazandu Valley", 0);
        assertTappedCount("Swamp", true, 1);
        assertTappedCount("Forest", true, 3);
    }

    @Test
    public void test_Madness_FalkenrathGorger_PrepareCard_BloodlineRecollector() {
        // Bloodline Recollector // Ancestral Craving ruling:
        // Preparation cards can be cast only with their base characteristics.
        // (2026-08-21)
        addCard(Zone.BATTLEFIELD, playerA, "Swamp", 1); // pays Raven's Crime {B}
        addCard(Zone.BATTLEFIELD, playerA, "Swamp", 2); // pays Bloodline Recollector {1}{B}
        // Each Vampire creature card you own that isn't on the battlefield has madness. The madness cost is equal to its mana cost.
        addCard(Zone.BATTLEFIELD, playerA, "Falkenrath Gorger");
        // Bloodline Recollector {1}{B} (2/2 Creature -- Vampire Warlock) // Ancestral Craving {B} (Prepare Instant)
        addCard(Zone.HAND, playerA, "Bloodline Recollector");
        // Target player discards a card.
        addCard(Zone.HAND, playerA, "Raven's Crime"); // {B}

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Raven's Crime", playerA);
        setChoice(playerA, true); // only Bloodline Recollector is castable; prepare spell is not offered

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertPermanentCount(playerA, "Bloodline Recollector", 1);
        assertTappedCount("Swamp", true, 1 + 2);
    }

    @Test
    public void test_Madness_FalkenrathGorger_MandatoryAdditionalCost_SadisticSkymarcher() {
        addCard(Zone.BATTLEFIELD, playerA, "Swamp", 1); // pays Raven's Crime {B}
        addCard(Zone.BATTLEFIELD, playerA, "Swamp", 4); // pays Sadistic Skymarcher {2}{B} + mandatory additional {1}
        // Each Vampire creature card you own that isn't on the battlefield has madness. The madness cost is equal to its mana cost.
        addCard(Zone.BATTLEFIELD, playerA, "Falkenrath Gorger");
        // As an additional cost to cast this spell, reveal a Vampire card from your hand or pay {1}.
        addCard(Zone.HAND, playerA, "Sadistic Skymarcher"); // {2}{B} Creature -- Vampire Soldier 2/2
        // Target player discards a card.
        addCard(Zone.HAND, playerA, "Raven's Crime"); // {B}

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Raven's Crime", playerA);
        setChoice(playerA, true); // cast Sadistic Skymarcher for madness {2}{B} + mandatory additional {1}

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertPermanentCount(playerA, "Sadistic Skymarcher", 1);
        assertTappedCount("Swamp", true, 1 + 4); // must pay {2}{B} + {1}, not just {2}{B}
    }

    @Test
    public void test_Madness_LifeCost_ShadowgrangeArchfiend() {
        addCard(Zone.BATTLEFIELD, playerA, "Swamp", 1); // pays Raven's Crime {B}
        addCard(Zone.BATTLEFIELD, playerA, "Swamp", 3); // pays Madness {2}{B}
        // When this creature enters, each opponent sacrifices a creature with the greatest power among creatures they control.
        // You gain life equal to the greatest power among creatures sacrificed this way.
        // Madness—{2}{B}, Pay 8 life.
        addCard(Zone.HAND, playerA, "Shadowgrange Archfiend");
        // Target player discards a card.
        addCard(Zone.HAND, playerA, "Raven's Crime"); // {B}
        addCard(Zone.BATTLEFIELD, playerB, "Grizzly Bears"); // 2/2

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Raven's Crime", playerA);
        setChoice(playerA, true); // cast Shadowgrange Archfiend for madness {2}{B} and 8 life

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertPermanentCount(playerA, "Shadowgrange Archfiend", 1);
        assertGraveyardCount(playerB, "Grizzly Bears", 1);
        assertLife(playerA, 20 - 8 + 2);
        assertTappedCount("Swamp", true, 1 + 3);
    }

    @Test
    public void test_Madness_CannotCombineWithOtherAlternativeCost_FistOfSuns() {
        // Provide {W}{U}{B}{R}{G} which can pay Fist of Suns, but cannot pay Archfiend of Spite's Madness {3}{B}{B}
        addCard(Zone.BATTLEFIELD, playerA, "Plains", 1);
        addCard(Zone.BATTLEFIELD, playerA, "Island", 1);
        addCard(Zone.BATTLEFIELD, playerA, "Swamp", 1);
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 1);
        addCard(Zone.BATTLEFIELD, playerA, "Forest", 1);
        // You may pay {W}{U}{B}{R}{G} rather than pay the mana cost for spells that you cast.
        addCard(Zone.BATTLEFIELD, playerA, "Fist of Suns");
        // Madness {3}{B}{B}
        addCard(Zone.HAND, playerA, "Archfiend of Spite"); // {5}{B}{B}

        addCard(Zone.BATTLEFIELD, playerB, "Swamp", 1); // pays Raven's Crime {B}
        // Target player discards a card.
        addCard(Zone.HAND, playerB, "Raven's Crime"); // {B}

        castSpell(2, PhaseStep.PRECOMBAT_MAIN, playerB, "Raven's Crime", playerA);
        setChoice(playerA, true); // attempt to cast for madness; cannot substitute Fist of Suns, cannot pay {3}{B}{B}

        setStrictChooseMode(true);
        setStopAt(2, PhaseStep.BEGIN_COMBAT);
        execute();

        assertPermanentCount(playerA, "Archfiend of Spite", 0);
        assertGraveyardCount(playerA, "Archfiend of Spite", 1);
    }

    @Test
    public void test_Madness_FalkenrathGorger_NoManaCostUnpayable_Asmoranomardicadaistinaculdacar() {
        // Asmoranomardicadaistinaculdacar ruling:
        // Asmoranomardicadaistinaculdacar has no mana cost and its mana value is 0. It cannot be cast normally. You'll
        // need an alternative cost (like the one provided by Asmoranomardicadaistinaculdacar's own ability) to be able
        // to cast it.
        // (2021-06-18)
        addCard(Zone.BATTLEFIELD, playerA, "Swamp", 1); // pays Raven's Crime {B}
        addCard(Zone.BATTLEFIELD, playerA, "Swamp", 1); // available for {B/R} if alternative cost were illegally combined
        // Each Vampire creature card you own that isn't on the battlefield has madness. The madness cost is equal to its mana cost.
        addCard(Zone.BATTLEFIELD, playerA, "Falkenrath Gorger");
        // Creatures you control are every creature type. The same is true for creature spells you control and creature cards you own that aren't on the battlefield.
        addCard(Zone.BATTLEFIELD, playerA, "Maskwood Nexus");
        // As long as you've discarded a card this turn, you may pay {B/R} to cast this spell.
        addCard(Zone.HAND, playerA, "Asmoranomardicadaistinaculdacar"); // no mana cost
        // Target player discards a card.
        addCard(Zone.HAND, playerA, "Raven's Crime"); // {B}

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Raven's Crime", playerA);
        setChoice(playerA, true); // attempt madness cast; madness cost is empty (unpayable) -> goes to graveyard

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertPermanentCount(playerA, "Asmoranomardicadaistinaculdacar", 0);
        assertGraveyardCount(playerA, "Asmoranomardicadaistinaculdacar", 1);
        assertExileCount(playerA, "Asmoranomardicadaistinaculdacar", 0);
    }
}
