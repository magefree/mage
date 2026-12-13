package org.mage.test.cards.rules;

import mage.ObjectColor;
import mage.abilities.keyword.FlyingAbility;
import mage.constants.PhaseStep;
import mage.constants.SubType;
import mage.constants.Zone;
import mage.counters.CounterType;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestPlayerBase;

/**
 * 712.9
 * A player playing a modal double-faced card or a copy of a modal double-faced card as a land chooses
 * one of its faces that’s a land before putting it onto the battlefield. It enters the battlefield with
 * that face up. See rule 305, “Lands.”
 * <p>
 * 712.11
 * A double-faced card put onto the battlefield from a zone other than the stack enters the battlefield
 * with its front face up by default.
 * <p>
 * 702.145b
 * Daybound is found on the front faces of some double-faced cards and represents three static abilities.
 * “Daybound” means “If it is night and this permanent is represented by a double-faced card, it enters
 * transformed,” “As it becomes night, if this permanent is front face up, transform it,” and “This
 * permanent can’t transform except due to its daybound ability.” See rule 732, “Day and Night.”
 *
 * @author JayDi85
 */
public class EnterBattlefieldMultiPartReplacementTest extends CardTestPlayerBase {

    @Test
    public void test_ReanimateTransformed_Recommission() {
        // Brutal Cathar // Moonrage Brute ruling:
        // If it is night, permanents with daybound that enter the battlefield without being cast will
        // enter with their nightbound faces up.
        // (2021-09-24)

        // Return target artifact or creature card with mana value 3 or less from your graveyard to the
        // battlefield. If a creature enters this way, it enters with an additional +1/+1 counter on it.
        addCard(Zone.HAND, playerA, "Recommission"); // {1}{W}
        addCard(Zone.BATTLEFIELD, playerA, "Plains", 2);
        //
        // Daybound (front: Brutal Cathar {2}{W} 2/2; back: Moonrage Brute 3/3, Nightbound)
        addCard(Zone.GRAVEYARD, playerA, "Brutal Cathar"); // target creature card with MV 3

        currentGame.setDaytime(false);
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Recommission", "Brutal Cathar");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        assertPermanentCount(playerA, "Moonrage Brute", 1);
        assertCounterCount(playerA, "Moonrage Brute", CounterType.P1P1, 1);
        assertPowerToughness(playerA, "Moonrage Brute", 3 + 1, 3 + 1);
    }

    @Test
    public void test_ReanimateTransformed_NecromanticSummons() {
        // Tavern Ruffian // Tavern Smasher ruling:
        // If it is night, permanents with daybound that enter the battlefield without being cast will
        // enter with their nightbound faces up.
        // (2021-09-24)

        // Put target creature card from a graveyard onto the battlefield under your control.
        // Spell mastery — If there are two or more instant and/or sorcery cards in your graveyard, that
        // creature enters with two additional +1/+1 counters on it.
        addCard(Zone.HAND, playerA, "Necromantic Summons"); // {4}{B}
        addCard(Zone.BATTLEFIELD, playerA, "Swamp", 5);
        //
        // Daybound (front: Tavern Ruffian {3}{R} 2/5; back: Tavern Smasher 6/5, Nightbound)
        addCard(Zone.GRAVEYARD, playerA, "Tavern Ruffian"); // target creature card
        // Instant cards for Spell mastery
        addCard(Zone.GRAVEYARD, playerA, "Lightning Bolt", 2); // instant

        currentGame.setDaytime(false);
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Necromantic Summons", "Tavern Ruffian");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        assertPermanentCount(playerA, "Tavern Smasher", 1);
        assertCounterCount(playerA, "Tavern Smasher", CounterType.P1P1, 2);
        assertPowerToughness(playerA, "Tavern Smasher", 6 + 2, 5 + 2);
    }

    @Test
    public void test_ReanimateTransformed_VigorMortis() {
        // Vigor Mortis ruling:
        // The +1/+1 counter from this ability is in addition to any other counters the creature enters
        // with.
        // (2005-10-01)

        // Return target creature card from your graveyard to the battlefield. If {G} was spent to cast this
        // spell, that creature enters with an additional +1/+1 counter on it.
        addCard(Zone.HAND, playerA, "Vigor Mortis"); // {2}{B}{B}
        addCard(Zone.BATTLEFIELD, playerA, "Swamp", 3);
        addCard(Zone.BATTLEFIELD, playerA, "Forest", 1);
        //
        // Daybound (front: Tavern Ruffian {3}{R} 2/5; back: Tavern Smasher 6/5, Nightbound)
        addCard(Zone.GRAVEYARD, playerA, "Tavern Ruffian"); // target creature card

        currentGame.setDaytime(false);
        activateManaAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Add {G}", 1);
        activateManaAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Add {B}", 3);
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Vigor Mortis", "Tavern Ruffian");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        assertPermanentCount(playerA, "Tavern Smasher", 1);
        assertCounterCount(playerA, "Tavern Smasher", CounterType.P1P1, 1);
        assertPowerToughness(playerA, "Tavern Smasher", 6 + 1, 5 + 1);
    }

    @Test
    public void test_ReanimateDoubleFaced_WhatMustBeDone() {
        // What Must Be Done ruling:
        // A card, spell, or permanent is historic if it has the legendary supertype, the artifact card
        // type, or the Saga subtype. Having two of those qualities doesn’t make an object more historic
        // than another or provide an additional bonus—an object either is historic or it isn’t.
        // (2024-07-05)

        // Release Juno — Return target historic permanent card from your graveyard to the battlefield.
        // It enters with two additional +1/+1 counters on it if it's a creature.
        addCard(Zone.HAND, playerA, "What Must Be Done"); // {3}{W}{W}
        addCard(Zone.BATTLEFIELD, playerA, "Plains", 5);
        //
        // Legendary Creature — Human Werewolf 3/3 (front: Tovolar, Dire Overlord)
        addCard(Zone.GRAVEYARD, playerA, "Tovolar, Dire Overlord"); // historic double-faced creature card

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "What Must Be Done");
        setModeChoice(playerA, "2"); // choose Release Juno mode
        addTarget(playerA, "Tovolar, Dire Overlord"); // target historic creature card in graveyard

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        assertPermanentCount(playerA, "Tovolar, Dire Overlord", 1);
        assertCounterCount(playerA, "Tovolar, Dire Overlord", CounterType.P1P1, 2);
        assertPowerToughness(playerA, "Tovolar, Dire Overlord", 3 + 2, 3 + 2);
    }

    @Test
    public void test_DiesAndReturnTransformed_GraveBetrayal() {
        // Grave Betrayal ruling:
        // The phrase "with an additional +1/+1 counter on it" means that the creature enters with one more
        // +1/+1 counter than it would normally enter with. It doesn't keep any counters it had on it when
        // it died.
        // (2012-10-01)

        // Whenever a creature you don't control dies, return it to the battlefield under your control with
        // an additional +1/+1 counter on it at the beginning of the next end step. That creature is a
        // black Zombie in addition to its other colors and types.
        addCard(Zone.BATTLEFIELD, playerA, "Grave Betrayal");
        //
        // Daybound (front: Tavern Ruffian {3}{R} 2/5; back: Tavern Smasher 6/5, Nightbound)
        addCard(Zone.BATTLEFIELD, playerB, "Tavern Ruffian"); // opponent's creature
        //
        // Destroy target creature.
        addCard(Zone.HAND, playerA, "Murder"); // {1}{B}{B}
        addCard(Zone.BATTLEFIELD, playerA, "Swamp", 3);

        currentGame.setDaytime(false);
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Murder", "Tavern Smasher");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertPermanentCount(playerA, "Tavern Smasher", 1);
        assertCounterCount(playerA, "Tavern Smasher", CounterType.P1P1, 1);
        assertPowerToughness(playerA, "Tavern Smasher", 6 + 1, 5 + 1);
        assertSubtype("Tavern Smasher", SubType.ZOMBIE);
        assertColor(playerA, "Tavern Smasher", ObjectColor.BLACK, true);
    }

    @Test
    public void test_DiesAndReturnDoubleFaced_ValkyriesCall() {
        // Whenever a nontoken, non-Angel creature you control dies, return that card to the battlefield
        // under its owner's control with a +1/+1 counter on it. It has flying and is an Angel in addition
        // to its other types.
        addCard(Zone.BATTLEFIELD, playerA, "Valkyrie's Call");
        //
        // Creature — Werewolf Horror 2/1 (double-faced creature)
        addCard(Zone.BATTLEFIELD, playerA, "Kessig Prowler");
        //
        // Destroy target creature.
        addCard(Zone.HAND, playerB, "Murder"); // {1}{B}{B}
        addCard(Zone.BATTLEFIELD, playerB, "Swamp", 3);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerB, "Murder", "Kessig Prowler");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        assertPermanentCount(playerA, "Kessig Prowler", 1);
        assertCounterCount(playerA, "Kessig Prowler", CounterType.P1P1, 1);
        assertPowerToughness(playerA, "Kessig Prowler", 2 + 1, 1 + 1);
        assertSubtype("Kessig Prowler", SubType.ANGEL);
        assertAbility(playerA, "Kessig Prowler", FlyingAbility.getInstance(), true);
    }

    @Test
    public void test_DiesAndReturnTransformed_ValkyriesCall() {
        // Tavern Ruffian // Tavern Smasher ruling:
        // If it is night, permanents with daybound that enter the battlefield without being cast will
        // enter with their nightbound faces up.
        // (2021-09-24)

        // Whenever a nontoken, non-Angel creature you control dies, return that card to the battlefield
        // under its owner's control with a +1/+1 counter on it. It has flying and is an Angel in addition
        // to its other types.
        addCard(Zone.BATTLEFIELD, playerA, "Valkyrie's Call");
        //
        // Daybound (front: Tavern Ruffian {3}{R} 2/5; back: Tavern Smasher 6/5, Nightbound)
        addCard(Zone.BATTLEFIELD, playerA, "Tavern Ruffian");
        //
        // Destroy target creature.
        addCard(Zone.HAND, playerB, "Murder"); // {1}{B}{B}
        addCard(Zone.BATTLEFIELD, playerB, "Swamp", 3);

        currentGame.setDaytime(false);
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerB, "Murder", "Tavern Smasher");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        assertPermanentCount(playerA, "Tavern Smasher", 1);
        assertCounterCount(playerA, "Tavern Smasher", CounterType.P1P1, 1);
        assertPowerToughness(playerA, "Tavern Smasher", 6 + 1, 5 + 1);
        assertSubtype("Tavern Smasher", SubType.ANGEL);
        assertAbility(playerA, "Tavern Smasher", FlyingAbility.getInstance(), true);
    }

    @Test
    public void test_FlickerDoubleFaced_VanishIntoMemory() {
        // Vanish into Memory ruling:
        // Vanish into Memory cares about the creature's power just before it left the battlefield and its
        // toughness just after it returns to the battlefield. For example, if you target a 2/2 creature
        // with two +1/+1 counters on it, you'll draw four cards, then when it returns to the battlefield
        // without any counters on it, you'll discard two cards.
        // (2017-03-14)

        // Exile target creature. You draw cards equal to that creature's power. At the beginning of your
        // next upkeep, return that card to the battlefield under its owner's control. If you do, discard
        // cards equal to that creature's toughness.
        addCard(Zone.HAND, playerA, "Vanish into Memory"); // {2}{W}{U}
        addCard(Zone.BATTLEFIELD, playerA, "Plains", 2);
        addCard(Zone.BATTLEFIELD, playerA, "Island", 2);
        //
        // Creature — Werewolf Horror 2/1 (double-faced creature)
        addCard(Zone.BATTLEFIELD, playerA, "Kessig Prowler");
        addCard(Zone.HAND, playerA, "Mountain"); // card to discard on return

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Vanish into Memory", "Kessig Prowler");

        // Turn 3 upkeep: Kessig Prowler (2/1) returns and playerA discards 1 card
        setChoice(playerA, "Mountain"); // discard 1 card for toughness 1

        setStrictChooseMode(true);
        setStopAt(3, PhaseStep.PRECOMBAT_MAIN);
        execute();

        assertPermanentCount(playerA, "Kessig Prowler", 1);
        assertGraveyardCount(playerA, "Mountain", 1);
    }

    @Test
    public void test_PlayDoubleFacedFromGraveyard_JornGodOfWinter() {
        // Jorn, God of Winter // Kaldring, the Rimestaff ruling:
        // You don't play the card as Kaldring's activated ability is resolving; rather, that ability gives
        // you permission to play that card that turn. You must follow the normal timing permissions and
        // restrictions for the card when you play it. To play a land this way, you must have a land play
        // available. Notably, if you activate Kaldring's ability during an opponent's turn, you won't be
        // able to cast a spell that way unless it has flash and you won't be able to play a land that way
        // at all.
        // (2021-02-05)

        // Back face Kaldring, the Rimestaff: {T}: You may play target snow permanent card from your
        // graveyard this turn. If you do, it enters tapped.
        addCard(Zone.HAND, playerA, "Jorn, God of Winter"); // cast back face Kaldring {1}{U}{B}
        addCard(Zone.BATTLEFIELD, playerA, "Island", 1);
        addCard(Zone.BATTLEFIELD, playerA, "Swamp", 1);
        addCard(Zone.BATTLEFIELD, playerA, "Wastes", 1);
        //
        // Front face Jorn, God of Winter: Legendary Snow Creature — God 3/3
        addCard(Zone.GRAVEYARD, playerA, "Jorn, God of Winter"); // {2}{G}, target snow permanent card
        addCard(Zone.BATTLEFIELD, playerA, "Forest", 3);

        activateManaAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Add {U}");
        activateManaAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Add {B}");
        activateManaAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Add {C}");
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Kaldring, the Rimestaff");
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);

        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: You may play target snow permanent card", "Jorn, God of Winter");
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Jorn, God of Winter");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        assertPermanentCount(playerA, "Kaldring, the Rimestaff", 1);
        assertPermanentCount(playerA, "Jorn, God of Winter", 1);
        assertTapped("Jorn, God of Winter", true);
    }

    @Test
    public void test_CastTransformedWithManaEffect_Biophagus() {
        // Tavern Ruffian // Tavern Smasher ruling:
        // If you cast a spell with daybound during night, that spell will be front face up (that is,
        // daybound face up) on the stack. However, it will enter the battlefield with its back face up
        // (that is, with its nightbound face up). It won't enter with its daybound face up and then
        // transform.
        // (2021-09-24)

        // Genomic Enhancement — {T}: Add one mana of any color. If this mana is spent to cast a creature
        // spell, that creature enters with an additional +1/+1 counter on it.
        addCard(Zone.BATTLEFIELD, playerA, "Biophagus");
        //
        // Daybound (front: Tavern Ruffian {3}{R} 2/5; back: Tavern Smasher 6/5, Nightbound)
        addCard(Zone.HAND, playerA, "Tavern Ruffian"); // {3}{R}
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 3); // {3} plus {R} from Biophagus

        currentGame.setDaytime(false);
        activateManaAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "<i>Genomic Enhancement</i>");
        setChoice(playerA, "Red"); // choose red mana from Biophagus
        activateManaAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Add {R}", 3);
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Tavern Ruffian");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        assertPermanentCount(playerA, "Tavern Smasher", 1);
        assertCounterCount(playerA, "Tavern Smasher", CounterType.P1P1, 1);
        assertPowerToughness(playerA, "Tavern Smasher", 6 + 1, 5 + 1);
    }

    @Test
    public void test_CastTransformedCounteredThenReanimated_Biophagus() {
        // Tavern Ruffian // Tavern Smasher ruling:
        // If you cast a spell with daybound during night, that spell will be front face up (that is,
        // daybound face up) on the stack. However, it will enter the battlefield with its back face up
        // (that is, with its nightbound face up). It won't enter with its daybound face up and then
        // transform.
        // (2021-09-24)

        // Genomic Enhancement — {T}: Add one mana of any color. If this mana is spent to cast a creature
        // spell, that creature enters with an additional +1/+1 counter on it.
        addCard(Zone.BATTLEFIELD, playerA, "Biophagus");
        //
        // Daybound (front: Tavern Ruffian {3}{R} 2/5; back: Tavern Smasher 6/5, Nightbound)
        addCard(Zone.HAND, playerA, "Tavern Ruffian"); // {3}{R}
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 3); // {3} plus {R} from Biophagus
        //
        // Counter target spell.
        addCard(Zone.HAND, playerB, "Counterspell"); // {U}{U}
        addCard(Zone.BATTLEFIELD, playerB, "Island", 2);
        //
        // Return target creature card from your graveyard to the battlefield.
        addCard(Zone.HAND, playerA, "Zombify"); // {3}{B}
        addCard(Zone.BATTLEFIELD, playerA, "Swamp", 4);

        currentGame.setDaytime(false);
        activateManaAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "<i>Genomic Enhancement</i>");
        setChoice(playerA, "Red"); // choose red mana from Biophagus
        activateManaAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Add {R}", 3);
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Tavern Ruffian");

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerB, "Counterspell", "Tavern Ruffian", "Tavern Ruffian");
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);

        // Countered card is a new object in the graveyard, so Biophagus's bonus must not apply on reanimation
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Zombify", "Tavern Ruffian");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        assertPermanentCount(playerA, "Tavern Smasher", 1);
        assertCounterCount(playerA, "Tavern Smasher", CounterType.P1P1, 0);
        assertPowerToughness(playerA, "Tavern Smasher", 6, 5);
    }

    @Test
    public void test_PlayExiledModalDoubleFacedLand_LightstallInquisitor() {
        // Barkchannel Pathway // Tidechannel Pathway ruling:
        // If an effect allows you to play a specific modal double-faced card, you may cast it as a spell
        // or play it as a land, as determined by which face you choose to play. If an effect allows you to
        // cast (rather than “play”) a specific modal double-faced card, you can’t play it as a land.
        // (2021-02-05)

        // When this creature enters, each opponent exiles a card from their hand and may play that card
        // for as long as it remains exiled. Each spell cast this way costs {1} more to cast. Each land
        // played this way enters tapped.
        addCard(Zone.HAND, playerA, "Lightstall Inquisitor"); // {W}
        addCard(Zone.BATTLEFIELD, playerA, "Plains", 1);
        //
        // Modal double-faced land (Barkchannel Pathway // Tidechannel Pathway, both enter untapped)
        addCard(Zone.HAND, playerB, "Barkchannel Pathway");

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Lightstall Inquisitor");
        setChoice(playerB, "Barkchannel Pathway"); // exile from hand

        playLand(2, PhaseStep.PRECOMBAT_MAIN, playerB, "Tidechannel Pathway");

        setStrictChooseMode(true);
        setStopAt(2, PhaseStep.BEGIN_COMBAT);
        execute();

        assertPermanentCount(playerB, "Tidechannel Pathway", 1);
        assertTapped("Tidechannel Pathway", true);
    }

    @Test
    public void test_CastExiledModalDoubleFacedSpell_LightstallInquisitor() {
        // Sejiri Shelter // Sejiri Glacier ruling:
        // If an effect allows you to play a specific modal double-faced card, you may cast it as a spell
        // or play it as a land, as determined by which face you choose to play. If an effect allows you to
        // cast (rather than "play") a specific modal double-faced card, you can't play it as a land.
        // (2020-09-25)

        // When this creature enters, each opponent exiles a card from their hand and may play that card
        // for as long as it remains exiled. Each spell cast this way costs {1} more to cast. Each land
        // played this way enters tapped.
        addCard(Zone.HAND, playerA, "Lightstall Inquisitor"); // {W}
        addCard(Zone.BATTLEFIELD, playerA, "Plains", 1);
        //
        // Front face: Target creature you control gains protection from the color of your choice until end of turn.
        addCard(Zone.HAND, playerB, "Sejiri Shelter"); // {1}{W} + {1}
        addCard(Zone.BATTLEFIELD, playerB, "Plains", 1);
        addCard(Zone.BATTLEFIELD, playerB, "Forest", 2);
        //
        addCard(Zone.BATTLEFIELD, playerB, "Grizzly Bears"); // bear 2/2

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Lightstall Inquisitor");
        setChoice(playerB, "Sejiri Shelter"); // exile from hand

        castSpell(2, PhaseStep.PRECOMBAT_MAIN, playerB, "Sejiri Shelter", "Grizzly Bears");
        setChoice(playerB, "Red"); // choose protection color

        setStrictChooseMode(true);
        setStopAt(2, PhaseStep.BEGIN_COMBAT);
        execute();

        assertGraveyardCount(playerB, "Sejiri Shelter", 1);
        assertTappedCount("Forest", true, 2);
        assertTappedCount("Plains", true, 1 + 1); // Lightstall Inquisitor + Sejiri Shelter
    }
}
