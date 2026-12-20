package org.mage.test.cards.single.hob;

import mage.constants.PhaseStep;
import mage.constants.Zone;
import mage.counters.CounterType;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestPlayerBase;

/**
 * @author JayDi85
 */
public class BifurMelodicRiderTest extends CardTestPlayerBase {

    @Test
    public void test_WithoutEnduringStory_TriggersOnce() {
        // Storied (If you control three or more artifacts, legendaries, and/or Sagas, you have an enduring story for the rest of the game.)
        // Whenever Bifur enters or attacks, put a +1/+1 counter on target creature.
        // As long as you have an enduring story, if a triggered ability of a Dwarf you control triggers, that ability triggers an additional time.
        addCard(Zone.HAND, playerA, "Bifur, Melodic Rider"); // {4}{R/W}{R/W}, 4/5
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 6);
        //
        addCard(Zone.BATTLEFIELD, playerA, "Sol Ring"); // 1st storied permanent (Bifur is only 2nd)
        addCard(Zone.BATTLEFIELD, playerA, "Grizzly Bears"); // 2/2 target

        // Turn 1: enters without enduring story -> triggers once
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Bifur, Melodic Rider");
        addTarget(playerA, "Grizzly Bears"); // ETB counter

        // Turn 3: attacks without enduring story -> triggers once
        attack(3, playerA, "Bifur, Melodic Rider");
        addTarget(playerA, "Grizzly Bears"); // attack counter

        setStrictChooseMode(true);
        setStopAt(3, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        assertCounterCount(playerA, "Grizzly Bears", CounterType.P1P1, 1 + 1); // ETB + attack
        assertPowerToughness(playerA, "Grizzly Bears", 2 + 1 + 1, 2 + 1 + 1);
        assertLife(playerB, 20 - 4);
    }

    @Test
    public void test_LegendaryArtifactCountsOnce_NoEnduringStory() {
        // Bifur, Melodic Rider:
        // A single permanent can only count once toward the three legendary, Saga, and/or artifact
        // permanents needed to get an enduring story, even if it has more than one of those
        // qualities. If you control one permanent that is a legendary artifact and a second
        // permanent that is a Saga, you will only have two of the three permanents required to get
        // an enduring story.
        // (2026-06-29)

        // Storied (If you control three or more artifacts, legendaries, and/or Sagas, you have an enduring story for the rest of the game.)
        // Whenever Bifur enters or attacks, put a +1/+1 counter on target creature.
        // As long as you have an enduring story, if a triggered ability of a Dwarf you control triggers, that ability triggers an additional time.
        addCard(Zone.HAND, playerA, "Bifur, Melodic Rider"); // {4}{R/W}{R/W}, 4/5
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 6);
        //
        addCard(Zone.BATTLEFIELD, playerA, "Mox Amber"); // legendary artifact counts as 1 permanent (2 total with Bifur)

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Bifur, Melodic Rider");
        addTarget(playerA, "Bifur, Melodic Rider"); // only 1 trigger

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertCounterCount(playerA, "Bifur, Melodic Rider", CounterType.P1P1, 1);
        assertPowerToughness(playerA, "Bifur, Melodic Rider", 4 + 1, 5 + 1);
    }

    @Test
    public void test_EntersAsThirdStoried_TriggersTwiceWithSeparateTargets() {
        // Bifur, Melodic Rider:
        // If Bifur entering causes you to have an enduring story, his "enters or attacks" ability
        // triggers an additional time.
        // (2026-06-29)
        //
        // Bifur, Melodic Rider:
        // Bifur's last ability doesn't copy the triggered ability; it just causes the ability to
        // trigger an additional time. Any choices made as you put the ability onto the stack, such
        // as modes and targets, are made separately for each instance of the ability. Any choices
        // made on resolution, such as whether to put counters on a permanent, are also made
        // individually.
        // (2026-06-29)

        // Storied (If you control three or more artifacts, legendaries, and/or Sagas, you have an enduring story for the rest of the game.)
        // Whenever Bifur enters or attacks, put a +1/+1 counter on target creature.
        // As long as you have an enduring story, if a triggered ability of a Dwarf you control triggers, that ability triggers an additional time.
        addCard(Zone.HAND, playerA, "Bifur, Melodic Rider"); // {4}{R/W}{R/W}, 4/5
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 6);
        //
        addCard(Zone.BATTLEFIELD, playerA, "Sol Ring", 2); // 2 artifacts; Bifur entering is the 3rd storied permanent
        addCard(Zone.BATTLEFIELD, playerA, "Grizzly Bears"); // 2/2 target

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Bifur, Melodic Rider");
        setChoice(playerA, "Whenever"); // order the two identical ETB triggers
        addTarget(playerA, "Bifur, Melodic Rider"); // first trigger target
        addTarget(playerA, "Grizzly Bears"); // second trigger target

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertCounterCount(playerA, "Bifur, Melodic Rider", CounterType.P1P1, 1);
        assertPowerToughness(playerA, "Bifur, Melodic Rider", 4 + 1, 5 + 1);
        assertCounterCount(playerA, "Grizzly Bears", CounterType.P1P1, 1);
        assertPowerToughness(playerA, "Grizzly Bears", 2 + 1, 2 + 1);
    }

    @Test
    public void test_LoseStoriedPermanents_KeepsEnduringStory() {
        // Bifur, Melodic Rider:
        // Once you have an enduring story, you have it for the rest of the game, even if you lose
        // control of some or all of your storied permanents. The enduring story designation is on
        // the player and can't be removed by any effect.
        // (2026-06-29)

        // Storied (If you control three or more artifacts, legendaries, and/or Sagas, you have an enduring story for the rest of the game.)
        // Whenever Bifur enters or attacks, put a +1/+1 counter on target creature.
        // As long as you have an enduring story, if a triggered ability of a Dwarf you control triggers, that ability triggers an additional time.
        addCard(Zone.BATTLEFIELD, playerA, "Bifur, Melodic Rider"); // 4/5
        //
        addCard(Zone.BATTLEFIELD, playerA, "Sol Ring", 2); // 3 storied permanents total -> enduring story
        addCard(Zone.BATTLEFIELD, playerA, "Grizzly Bears"); // 2/2 target
        // Destroy target artifact.
        addCard(Zone.HAND, playerB, "Shatter", 2); // {1}{R} each
        addCard(Zone.BATTLEFIELD, playerB, "Mountain", 4);

        // Destroy both Sol Rings before Bifur attacks so only 1 legendary remains
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerB, "Shatter", "Sol Ring");
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerB, "Shatter", "Sol Ring");
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);

        attack(1, playerA, "Bifur, Melodic Rider");
        setChoice(playerA, "Whenever"); // order the two attack triggers
        addTarget(playerA, "Grizzly Bears"); // first attack trigger
        addTarget(playerA, "Grizzly Bears"); // second attack trigger

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        assertPermanentCount(playerA, "Sol Ring", 0);
        assertCounterCount(playerA, "Grizzly Bears", CounterType.P1P1, 1 + 1);
        assertPowerToughness(playerA, "Grizzly Bears", 2 + 1 + 1, 2 + 1 + 1);
    }

    @Test
    public void test_ThirdLegendaryDiesToLegendRule_StillGetsEnduringStory() {
        // Bifur, Melodic Rider:
        // If your third legendary, Saga, or artifact permanent enters the battlefield and then one
        // of those permanents leaves the battlefield immediately afterwards (most likely due to the
        // "legend rule" or due to being a creature with 0 toughness), you get an enduring story
        // before it leaves the battlefield.
        // (2026-06-29)

        // Storied (If you control three or more artifacts, legendaries, and/or Sagas, you have an enduring story for the rest of the game.)
        // Whenever Bifur enters or attacks, put a +1/+1 counter on target creature.
        // As long as you have an enduring story, if a triggered ability of a Dwarf you control triggers, that ability triggers an additional time.
        addCard(Zone.BATTLEFIELD, playerA, "Bifur, Melodic Rider"); // 4/5, 1st legendary
        //
        addCard(Zone.BATTLEFIELD, playerA, "Isamaru, Hound of Konda"); // 2/2, 2nd legendary
        addCard(Zone.HAND, playerA, "Isamaru, Hound of Konda"); // {W}, 3rd legendary (triggers legend rule)
        addCard(Zone.BATTLEFIELD, playerA, "Plains");

        // Cast 2nd Isamaru -> 3rd legendary grants enduring story before legend rule puts one into graveyard
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Isamaru, Hound of Konda");
        setChoice(playerA, "Isamaru, Hound of Konda"); // keep one Isamaru for legend rule
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);

        attack(1, playerA, "Bifur, Melodic Rider");
        setChoice(playerA, "Whenever"); // order the two attack triggers
        addTarget(playerA, "Bifur, Melodic Rider"); // first attack trigger
        addTarget(playerA, "Bifur, Melodic Rider"); // second attack trigger

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        assertPermanentCount(playerA, "Isamaru, Hound of Konda", 1);
        assertGraveyardCount(playerA, "Isamaru, Hound of Konda", 1);
        assertCounterCount(playerA, "Bifur, Melodic Rider", CounterType.P1P1, 1 + 1);
        assertPowerToughness(playerA, "Bifur, Melodic Rider", 4 + 1 + 1, 5 + 1 + 1);
    }

    @Test
    public void test_OtherDwarfKeywordTrigger_Doubled() {
        // Bifur, Melodic Rider:
        // Triggered abilities use the word "when," "whenever," or "at." They're often written as
        // "[Trigger condition], [effect]." Some keyword abilities are triggered abilities and will
        // have "when," "whenever," or "at" in their reminder text.
        // (2026-06-29)

        // Storied (If you control three or more artifacts, legendaries, and/or Sagas, you have an enduring story for the rest of the game.)
        // As long as you have an enduring story, if a triggered ability of a Dwarf you control triggers, that ability triggers an additional time.
        addCard(Zone.BATTLEFIELD, playerA, "Bifur, Melodic Rider"); // 4/5
        //
        addCard(Zone.BATTLEFIELD, playerA, "Sol Ring", 2); // enduring story
        // Prowess (Whenever you cast a noncreature spell, this creature gets +1/+1 until end of turn.)
        addCard(Zone.BATTLEFIELD, playerA, "Dwarven Forge-Chanter"); // Dwarf Wizard 1/3
        // Shock deals 2 damage to any target.
        addCard(Zone.HAND, playerA, "Shock"); // {R}
        addCard(Zone.BATTLEFIELD, playerA, "Mountain");

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Shock", playerB);
        setChoice(playerA, "Prowess"); // order the two prowess triggers

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertPowerToughness(playerA, "Dwarven Forge-Chanter", 1 + 1 + 1, 3 + 1 + 1);
        assertLife(playerB, 20 - 2);
    }

    @Test
    public void test_DyingDwarfViaBattlefieldTypeChange_Doubled() {
        // Storied (If you control three or more artifacts, legendaries, and/or Sagas, you have an enduring story for the rest of the game.)
        // As long as you have an enduring story, if a triggered ability of a Dwarf you control triggers, that ability triggers an additional time.
        addCard(Zone.BATTLEFIELD, playerA, "Bifur, Melodic Rider"); // 4/5
        //
        addCard(Zone.BATTLEFIELD, playerA, "Sol Ring", 2); // enduring story
        // When this creature dies, create a 1/1 white Spirit creature token with flying.
        addCard(Zone.BATTLEFIELD, playerA, "Doomed Traveler"); // Human Soldier 1/1 (not a Dwarf in graveyard)
        // {1}: Choose a creature type other than Wall. Target creature becomes that type until end of turn.
        addCard(Zone.BATTLEFIELD, playerA, "Unnatural Selection");
        addCard(Zone.BATTLEFIELD, playerA, "Wastes");
        // Destroy target creature.
        addCard(Zone.HAND, playerB, "Murder"); // {1}{B}{B}
        addCard(Zone.BATTLEFIELD, playerB, "Swamp", 3);

        // Turn Doomed Traveler into a Dwarf on the battlefield, then destroy it
        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{1}: Choose a creature type", "Doomed Traveler");
        setChoice(playerA, "Dwarf"); // make Doomed Traveler a Dwarf on the battlefield
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerB, "Murder", "Doomed Traveler");
        setChoice(playerA, "When {this} dies"); // order the two dies triggers

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertGraveyardCount(playerA, "Doomed Traveler", 1);
        assertPermanentCount(playerA, "Spirit Token", 1 + 1); // dies trigger doubled using battlefield LKI
    }

    @Test
    public void test_NonDwarfYouControl_NotDoubled() {
        // Storied (If you control three or more artifacts, legendaries, and/or Sagas, you have an enduring story for the rest of the game.)
        // As long as you have an enduring story, if a triggered ability of a Dwarf you control triggers, that ability triggers an additional time.
        addCard(Zone.BATTLEFIELD, playerA, "Bifur, Melodic Rider"); // 4/5
        //
        addCard(Zone.BATTLEFIELD, playerA, "Sol Ring", 2); // enduring story
        // When this creature enters, draw a card.
        addCard(Zone.HAND, playerA, "Elvish Visionary"); // {1}{G}, Elf Shaman 1/1
        addCard(Zone.BATTLEFIELD, playerA, "Forest", 2);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Elvish Visionary");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertPermanentCount(playerA, "Elvish Visionary", 1);
        assertHandCount(playerA, 1); // only 1 draw, not 2
    }

    @Test
    public void test_OpponentDwarf_NotDoubled() {
        // Storied (If you control three or more artifacts, legendaries, and/or Sagas, you have an enduring story for the rest of the game.)
        // As long as you have an enduring story, if a triggered ability of a Dwarf you control triggers, that ability triggers an additional time.
        addCard(Zone.BATTLEFIELD, playerA, "Bifur, Melodic Rider"); // 4/5
        //
        addCard(Zone.BATTLEFIELD, playerA, "Sol Ring", 2); // playerA has enduring story
        // Prowess (Whenever you cast a noncreature spell, this creature gets +1/+1 until end of turn.)
        addCard(Zone.BATTLEFIELD, playerB, "Dwarven Forge-Chanter"); // opponent's Dwarf Wizard 1/3
        // Shock deals 2 damage to any target.
        addCard(Zone.HAND, playerB, "Shock"); // {R}
        addCard(Zone.BATTLEFIELD, playerB, "Mountain");

        castSpell(2, PhaseStep.PRECOMBAT_MAIN, playerB, "Shock", playerA);

        setStrictChooseMode(true);
        setStopAt(2, PhaseStep.BEGIN_COMBAT);
        execute();

        assertPowerToughness(playerB, "Dwarven Forge-Chanter", 1 + 1, 3 + 1); // prowess triggered once, not twice
        assertLife(playerA, 20 - 2);
    }

    @Test
    public void test_TwoCopiesOfBifur_TriggersThreeTimes() {
        // Storied (If you control three or more artifacts, legendaries, and/or Sagas, you have an enduring story for the rest of the game.)
        // As long as you have an enduring story, if a triggered ability of a Dwarf you control triggers, that ability triggers an additional time.
        addCard(Zone.BATTLEFIELD, playerA, "Bifur, Melodic Rider", 2); // two copies via Mirror Box
        //
        // The "legend rule" doesn't apply to permanents you control.
        addCard(Zone.BATTLEFIELD, playerA, "Mirror Box"); // artifact (3rd storied permanent -> enduring story)
        // Prowess (Whenever you cast a noncreature spell, this creature gets +1/+1 until end of turn.)
        addCard(Zone.BATTLEFIELD, playerA, "Dwarven Forge-Chanter"); // Dwarf Wizard 1/3
        // Shock deals 2 damage to any target.
        addCard(Zone.HAND, playerA, "Shock"); // {R}
        addCard(Zone.BATTLEFIELD, playerA, "Mountain");

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Shock", playerB);
        setChoice(playerA, "Bifur, Melodic Rider"); // order the two replacement effects
        setChoice(playerA, "Prowess"); // order 1st of 3 prowess triggers
        setChoice(playerA, "Prowess"); // order 2nd of 3 prowess triggers

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertPowerToughness(playerA, "Dwarven Forge-Chanter", 1 + 1 + 1 + 1, 3 + 1 + 1 + 1); // 1 base + 2 additional triggers
        assertLife(playerB, 20 - 2);
    }

    @Test
    public void test_DwarfSpellCastTrigger_NotDoubled() {
        // Storied (If you control three or more artifacts, legendaries, and/or Sagas, you have an enduring story for the rest of the game.)
        // As long as you have an enduring story, if a triggered ability of a Dwarf you control triggers, that ability triggers an additional time.
        addCard(Zone.BATTLEFIELD, playerA, "Bifur, Melodic Rider"); // 4/5
        //
        // Creatures you control are every creature type. The same is true for creature spells you control
        // and creature cards you own that aren't on the battlefield.
        addCard(Zone.BATTLEFIELD, playerA, "Maskwood Nexus"); // artifact
        addCard(Zone.BATTLEFIELD, playerA, "Sol Ring"); // artifact (3 storied permanents -> enduring story)
        // When you cast this spell, draw four cards.
        addCard(Zone.HAND, playerA, "Kozilek, Butcher of Truth"); // {10}, Dwarf spell on stack via Maskwood Nexus
        addCard(Zone.BATTLEFIELD, playerA, "Wastes", 10);

        // Cast trigger belongs to a Dwarf spell on the stack, not a Dwarf permanent on the battlefield (CR 109.2)
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Kozilek, Butcher of Truth");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertPermanentCount(playerA, "Kozilek, Butcher of Truth", 1);
        assertHandCount(playerA, 4); // cast trigger fired once, not twice
    }
}
