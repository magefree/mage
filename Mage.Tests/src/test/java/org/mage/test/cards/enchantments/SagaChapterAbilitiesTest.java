package org.mage.test.cards.enchantments;

import mage.abilities.Ability;
import mage.abilities.TriggeredAbility;
import mage.abilities.common.SagaAbility;
import mage.abilities.common.SimpleStaticAbility;
import mage.abilities.effects.common.GainLifeEffect;
import mage.abilities.effects.common.continuous.GainAbilityControlledEffect;
import mage.cards.Card;
import mage.cards.repository.CardRepository;
import mage.constants.CardType;
import mage.constants.Duration;
import mage.constants.PhaseStep;
import mage.constants.SagaChapter;
import mage.constants.SubType;
import mage.constants.Zone;
import mage.counters.CounterType;
import mage.filter.common.FilterControlledPermanent;
import org.junit.Assert;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestPlayerBase;

/**
 * Tests Saga chapter ability detection and final chapter number calculation across
 * turn-based lore counters, state-based sacrifice, and final chapter triggers.
 * <p>
 * 704.5s
 * If the number of lore counters on a Saga permanent with one or more chapter abilities is
 * greater than or equal to its final chapter number and it isn't the source of a chapter ability
 * that has triggered but not yet left the stack, that Saga's controller sacrifices it. See rule
 * 715, "Saga Cards."
 * <p>
 * 715.2d
 * A Saga's final chapter number is the greatest value among chapter abilities it has. If a Saga
 * somehow has no chapter abilities, its final chapter number is 0.
 * <p>
 * 715.2e
 * A Saga's final chapter ability is the chapter ability which has its final chapter number in its
 * chapter symbol.
 * <p>
 * 715.3c
 * As a player's precombat main phase begins, that player puts a lore counter on each Saga they
 * control with one or more chapter abilities. This turn-based action doesn't use the stack.
 * <p>
 * 715.4
 * If the number of lore counters on a Saga permanent with one or more chapter abilities is
 * greater than or equal to its final chapter number, and it isn't the source of a chapter ability
 * that has triggered but not yet left the stack, that Saga's controller sacrifices it. This
 * state-based action doesn't use the stack.
 *
 * @author JayDi85
 */
public class SagaChapterAbilitiesTest extends CardTestPlayerBase {

    @Test
    public void test_SagaLosesChapterAbilities_NoLoreCounterAndNoSacrifice_UrzasSaga() {
        // Summon: Fenrir ruling (shared Saga rules change):
        // Due to a rules change that takes effect with this release (see below for details), a Saga
        // that somehow loses all of its chapter abilities will not be sacrificed as a state-based
        // action. It will also not gain a lore counter at the beginning of each of its controller's
        // first main phases.
        // (2025-06-06)

        // (As this Saga enters and after your draw step, add a lore counter. Sacrifice after III.)
        // I -- This Saga gains "{T}: Add {C}."
        addCard(Zone.HAND, playerA, "Urza's Saga");
        //
        // Nonbasic lands are Mountains.
        addCard(Zone.HAND, playerA, "Blood Moon"); // {2}{R}
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 3);

        // Turn 1: Urza's Saga enters with 1 lore counter, then Blood Moon strips all its chapter abilities
        playLand(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Urza's Saga");
        checkPermanentCounters("entered with 1 lore counter", 1, PhaseStep.BEGIN_COMBAT, playerA, "Urza's Saga", CounterType.LORE, 1);

        castSpell(1, PhaseStep.POSTCOMBAT_MAIN, playerA, "Blood Moon");

        // Turn 3 precombat main: no chapter abilities -> no lore counter added (715.3c) and not sacrificed (715.4)
        setStrictChooseMode(true);
        setStopAt(3, PhaseStep.BEGIN_COMBAT);
        execute();

        assertPermanentCount(playerA, "Urza's Saga", 1);
        assertCounterCount(playerA, "Urza's Saga", CounterType.LORE, 1);
    }

    @Test
    public void test_SagaLosesChapterAbilitiesWhileFinalChapterOnStack_FinalChapterTriggerDoesNotFire_NarciFableSinger() {
        // Narci, Fable Singer ruling:
        // The final chapter ability of a Saga is the ability with the greatest chapter number among
        // chapter abilities that Saga has.
        // (2023-07-28)

        // Whenever you sacrifice an enchantment, draw a card.
        // Whenever the final chapter ability of a Saga you control resolves, each opponent loses X life and you gain X life, where X is that Saga's mana value.
        addCard(Zone.BATTLEFIELD, playerA, "Narci, Fable Singer");
        //
        // (As this Saga enters and after your draw step, add a lore counter. Sacrifice after III.)
        // I -- Search your library for a basic land card, put it onto the battlefield tapped, then shuffle.
        // II -- When you next cast a creature spell this turn, that creature enters with an additional +1/+1 counter on it.
        // III -- Draw a card if you control the creature with the greatest power or tied for the greatest power.
        addCard(Zone.HAND, playerA, "Summon: Fenrir"); // {2}{G}, 3/2
        addCard(Zone.BATTLEFIELD, playerA, "Forest", 3);
        addCard(Zone.LIBRARY, playerA, "Forest"); // basic land for chapter I search
        //
        // Until end of turn, target creature loses all abilities and becomes a blue Frog with base power and toughness 1/1.
        addCard(Zone.HAND, playerB, "Turn to Frog"); // {1}{U}
        addCard(Zone.BATTLEFIELD, playerB, "Island", 2);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Summon: Fenrir");
        addTarget(playerA, "Forest"); // search for basic land for chapter I

        // Turn 5 precombat main: chapter III triggers; opponent casts Turn to Frog in response,
        // stripping Summon: Fenrir's chapter abilities before chapter III resolves (final chapter number becomes 0)
        castSpell(5, PhaseStep.PRECOMBAT_MAIN, playerB, "Turn to Frog", "Summon: Fenrir");

        setStrictChooseMode(true);
        setStopAt(5, PhaseStep.BEGIN_COMBAT);
        execute();

        // Summon: Fenrir had 0 chapter abilities when chapter III resolved -> Narci does not trigger and Saga is not sacrificed
        assertPermanentCount(playerA, "Summon: Fenrir", 1);
        assertCounterCount(playerA, "Summon: Fenrir", CounterType.LORE, 3);
        assertLife(playerA, 20);
        assertLife(playerB, 20);
    }

    @Test
    public void test_SagaWithoutChapterAbilities_NoLoreCounterAndNoSacrifice_CustomSaga() {
        Card dummyCard = CardRepository.instance.findCard("Grizzly Bears").createCard();
        // Saga permanent with no chapter abilities (final chapter number = 0 per 715.2d)
        addCustomCardWithAbility(
                "Empty Saga", playerA,
                new SagaAbility(dummyCard, SagaChapter.CHAPTER_III),
                null, CardType.ENCHANTMENT, "{1}", Zone.BATTLEFIELD, SubType.SAGA
        );

        // Turn 3 precombat main: must not receive a lore counter (715.3c) and must not be sacrificed (715.4)
        setStrictChooseMode(true);
        setStopAt(3, PhaseStep.BEGIN_COMBAT);
        execute();

        assertPermanentCount(playerA, "Empty Saga", 1);
        assertCounterCount(playerA, "Empty Saga", CounterType.LORE, 0);
    }

    @Test
    public void test_SagaWithChapterAbilityOnly_ReceivesLoreCounterAndSacrifices_CustomSaga() {
        Card dummyCard = CardRepository.instance.findCard("Grizzly Bears").createCard();
        SagaAbility builder = new SagaAbility(dummyCard, SagaChapter.CHAPTER_I);
        builder.addChapterEffect(dummyCard, SagaChapter.CHAPTER_I, new GainLifeEffect(2));
        Ability chapterAbility = dummyCard.getAbilities().stream()
                .filter(a -> a instanceof TriggeredAbility && SagaAbility.isChapterAbility((TriggeredAbility) a))
                .findFirst()
                .orElse(null);
        Assert.assertNotNull(chapterAbility);

        // Saga permanent having a chapter I ability directly (without the static SagaAbility reminder)
        addCustomCardWithAbility(
                "Chapter Only Saga", playerA,
                chapterAbility,
                null, CardType.ENCHANTMENT, "{1}", Zone.BATTLEFIELD, SubType.SAGA
        );

        // Turn 1 precombat main: receives 1 lore counter (715.3c), chapter I triggers (+2 life), then sacrificed by SBA (715.4)
        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertLife(playerA, 20 + 2);
        assertPermanentCount(playerA, "Chapter Only Saga", 0);
        assertGraveyardCount(playerA, "Chapter Only Saga", 1);
    }

    @Test
    public void test_SagaWithMultipleSagaAbilities_UsesMaxNotSum_HistoriansBoonAndNarci() {
        // Historian's Boon ruling:
        // The final chapter ability of a Saga is the ability with the greatest chapter number among
        // chapter abilities that Saga has.
        // (2022-09-09)

        // Whenever this enchantment or another nontoken enchantment you control enters, create a 1/1 white Soldier creature token.
        // Whenever the final chapter ability of a Saga you control triggers, create a 4/4 white Angel creature token with flying and vigilance.
        addCard(Zone.BATTLEFIELD, playerA, "Historian's Boon");
        // Whenever you sacrifice an enchantment, draw a card.
        // Whenever the final chapter ability of a Saga you control resolves, each opponent loses X life and you gain X life, where X is that Saga's mana value.
        addCard(Zone.BATTLEFIELD, playerA, "Narci, Fable Singer");
        //
        // Custom static effect granting a second SagaAbility to Sagas you control so final chapter must be max (3), not sum (6)
        Card dummyCard = CardRepository.instance.findCard("Grizzly Bears").createCard();
        addCustomCardWithAbility(
                "Extra Saga Granter", playerA,
                new SimpleStaticAbility(new GainAbilityControlledEffect(
                        new SagaAbility(dummyCard, SagaChapter.CHAPTER_III),
                        Duration.WhileOnBattlefield,
                        new FilterControlledPermanent(SubType.SAGA)
                ))
        );
        //
        // (As this Saga enters and after your draw step, add a lore counter. Sacrifice after III.)
        // I, II -- Create two 0/1 black Cleric creature tokens.
        // III -- Create a 6/6 black Demon creature token.
        addCard(Zone.HAND, playerA, "Rite of Belzenlok"); // {2}{B}{B}, MV 4
        addCard(Zone.BATTLEFIELD, playerA, "Swamp", 4);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Rite of Belzenlok");
        setChoice(playerA, "I, II - Create"); // order Rite chapter I and Historian's Boon ETB triggers

        // Turn 5 precombat main: chapter III triggers (Historian's Boon creates 4/4 Angel),
        // then chapter III resolves and Rite is sacrificed (Narci triggers for both)
        setChoice(playerA, "Whenever you sacrifice an enchantment"); // order Narci's sacrifice and final-chapter triggers

        setStrictChooseMode(true);
        setStopAt(5, PhaseStep.BEGIN_COMBAT);
        execute();

        assertGraveyardCount(playerA, "Rite of Belzenlok", 1);
        assertPermanentCount(playerA, "Demon Token", 1);
        assertPermanentCount(playerA, "Angel Token", 1); // Historian's Boon triggered on final chapter III
        assertLife(playerA, 20 + 4); // Narci triggered on final chapter III (MV 4)
        assertLife(playerB, 20 - 4);
    }
}
