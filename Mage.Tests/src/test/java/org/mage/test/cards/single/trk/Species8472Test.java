package org.mage.test.cards.single.trk;

import mage.abilities.Ability;
import mage.abilities.DelayedTriggeredAbility;
import mage.abilities.common.SimpleActivatedAbility;
import mage.abilities.common.delayed.AtTheBeginOfNextEndStepDelayedTriggeredAbility;
import mage.abilities.costs.common.SacrificeSourceCost;
import mage.abilities.effects.common.CreateDelayedTriggeredAbilityEffect;
import mage.abilities.effects.common.DamageTargetEffect;
import mage.constants.CardType;
import mage.constants.EmptyNames;
import mage.constants.PhaseStep;
import mage.constants.Zone;
import mage.counters.CounterType;
import mage.target.common.TargetCreaturePermanent;
import org.junit.Assert;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestPlayerBase;

/**
 * @author BrandonPurvis
 */
public class Species8472Test extends CardTestPlayerBase {

    @Test
    public void test_Enters_GainLifeForDifferentlyNamedLandsYouControl() {
        // Strange new worlds -- When this creature enters, you gain life equal to the number of differently named lands you control.
        addCard(Zone.HAND, playerA, "Species 8472"); // {4}{G}{G}
        addCard(Zone.BATTLEFIELD, playerA, "Forest", 5); // same name, count once
        addCard(Zone.BATTLEFIELD, playerA, "Island");
        //
        addCard(Zone.BATTLEFIELD, playerB, "Mountain"); // opponent's land, must not count

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Species 8472");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertPermanentCount(playerA, "Species 8472", 1);
        assertLife(playerA, 20 + 2);
        assertLife(playerB, 20);
    }

    @Test
    public void test_Enters_LandWithNoNameDoesNotCount() {
        // Strange new worlds -- When this creature enters, you gain life equal to the number of differently named lands you control.
        addCard(Zone.HAND, playerA, "Species 8472"); // {4}{G}{G}
        addCard(Zone.BATTLEFIELD, playerA, "Forest", 9); // for Species 8472 and Pine Walker
        //
        // Nontoken creatures you control are Forest lands in addition to their other types.
        addCard(Zone.BATTLEFIELD, playerA, "Ashaya, Soul of the Wild");
        // Morph {4}{G}
        addCard(Zone.HAND, playerA, "Pine Walker");

        // face down creature is a land with no name
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Pine Walker using Morph");
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Species 8472");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertPermanentCount(playerA, EmptyNames.FACE_DOWN_CREATURE.getTestCommand(), 1);
        assertType(EmptyNames.FACE_DOWN_CREATURE.getTestCommand(), CardType.LAND, true);
        assertLife(playerA, 20 + 3); // Forest, Ashaya, Species 8472
    }

    @Test
    public void test_Attacks_ArtifactCreature_CannotBlock() {
        // This creature can't be blocked by artifact creatures.
        addCard(Zone.BATTLEFIELD, playerA, "Species 8472"); // 7/5
        //
        addCard(Zone.BATTLEFIELD, playerB, "Ornithopter"); // 0/2, artifact creature

        attack(1, playerA, "Species 8472", playerB);
        block(1, playerB, "Ornithopter", "Species 8472");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_COMBAT);
        execute();

        assertLife(playerB, 20 - 7);
        assertPermanentCount(playerB, "Ornithopter", 1);
    }

    @Test
    public void test_Attacks_NonartifactCreature_CanBlock() {
        // This creature can't be blocked by artifact creatures.
        addCard(Zone.BATTLEFIELD, playerA, "Species 8472"); // 7/5
        //
        addCard(Zone.BATTLEFIELD, playerB, "Grizzly Bears"); // 2/2

        attack(1, playerA, "Species 8472", playerB);
        block(1, playerB, "Grizzly Bears", "Species 8472");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_COMBAT);
        execute();

        assertLife(playerB, 20);
        assertGraveyardCount(playerB, "Grizzly Bears", 1);
    }

    @Test
    public void test_Attacks_BlockerBecomesArtifact_StillBlocks() {
        // This creature can't be blocked by artifact creatures.
        addCard(Zone.BATTLEFIELD, playerA, "Species 8472"); // 7/5
        //
        addCard(Zone.BATTLEFIELD, playerB, "Grizzly Bears"); // 2/2
        // {T}: Target permanent becomes an artifact in addition to its other types until end of turn.
        addCard(Zone.BATTLEFIELD, playerB, "Liquimetal Coating");

        attack(1, playerA, "Species 8472", playerB);
        block(1, playerB, "Grizzly Bears", "Species 8472");
        activateAbility(1, PhaseStep.DECLARE_BLOCKERS, playerB, "{T}: Target permanent", "Grizzly Bears");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_COMBAT);
        execute();

        assertTapped("Liquimetal Coating", true);
        assertLife(playerB, 20);
        assertGraveyardCount(playerB, "Grizzly Bears", 1);
    }

    @Test
    public void test_OpponentActivatedAbility_ArtifactSource_CannotTarget() {
        // This creature can't be the target of abilities from artifact sources your opponents control.
        addCard(Zone.BATTLEFIELD, playerA, "Species 8472"); // 7/5
        //
        // {3}, {T}: Rod of Ruin deals 1 damage to any target.
        addCard(Zone.BATTLEFIELD, playerB, "Rod of Ruin");
        addCard(Zone.BATTLEFIELD, playerB, "Mountain", 3); // for Rod of Ruin

        activateAbility(2, PhaseStep.PRECOMBAT_MAIN, playerB, "{3}, {T}:");
        addTarget(playerB, "Species 8472");

        setStrictChooseMode(true);
        setStopAt(2, PhaseStep.BEGIN_COMBAT);
        executeWithIllegalTarget();
    }

    @Test
    public void test_OpponentTriggeredAbility_ArtifactSource_CannotTarget() {
        // This creature can't be the target of abilities from artifact sources your opponents control.
        addCard(Zone.BATTLEFIELD, playerA, "Species 8472"); // 7/5
        // Shock deals 2 damage to any target.
        addCard(Zone.HAND, playerA, "Shock"); // {R}
        addCard(Zone.BATTLEFIELD, playerA, "Mountain"); // for Shock
        //
        // When Perilous Myr dies, it deals 2 damage to any target.
        addCard(Zone.BATTLEFIELD, playerB, "Perilous Myr"); // 1/1, artifact creature

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Shock", "Perilous Myr");
        addTarget(playerB, "Species 8472"); // dies trigger

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        executeWithIllegalTarget();
    }

    @Test
    public void test_OpponentAbility_ArtifactCardInGraveyard_CannotTarget() {
        // This creature can't be the target of abilities from artifact sources your opponents control.
        addCard(Zone.BATTLEFIELD, playerA, "Species 8472"); // 7/5
        //
        // {5}, Exile Scavenged Brawler from your graveyard: Choose target creature. Put four +1/+1 counters, a flying counter,
        // a vigilance counter, a trample counter, and a lifelink counter on that creature. Activate only as a sorcery.
        addCard(Zone.GRAVEYARD, playerB, "Scavenged Brawler");
        addCard(Zone.BATTLEFIELD, playerB, "Mountain", 5); // for Scavenged Brawler
        addCard(Zone.BATTLEFIELD, playerB, "Grizzly Bears"); // legal target

        activateAbility(2, PhaseStep.PRECOMBAT_MAIN, playerB, "{5}, Exile");
        addTarget(playerB, "Species 8472");

        setStrictChooseMode(true);
        setStopAt(2, PhaseStep.BEGIN_COMBAT);
        executeWithIllegalTarget();
    }

    @Test
    public void test_OpponentAbility_NonartifactSource_CanTarget() {
        // This creature can't be the target of abilities from artifact sources your opponents control.
        addCard(Zone.BATTLEFIELD, playerA, "Species 8472"); // 7/5
        //
        // {T}: Prodigal Pyromancer deals 1 damage to any target.
        addCard(Zone.BATTLEFIELD, playerB, "Prodigal Pyromancer");

        activateAbility(2, PhaseStep.PRECOMBAT_MAIN, playerB, "{T}:");
        addTarget(playerB, "Species 8472");

        setStrictChooseMode(true);
        setStopAt(2, PhaseStep.BEGIN_COMBAT);
        execute();

        assertDamageReceived(playerA, "Species 8472", 1);
    }

    @Test
    public void test_YourAbility_ArtifactSource_CanTarget() {
        // This creature can't be the target of abilities from artifact sources your opponents control.
        addCard(Zone.BATTLEFIELD, playerA, "Species 8472"); // 7/5
        //
        // {3}, {T}: Rod of Ruin deals 1 damage to any target.
        addCard(Zone.BATTLEFIELD, playerA, "Rod of Ruin");
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 3); // for Rod of Ruin

        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{3}, {T}:");
        addTarget(playerA, "Species 8472");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertDamageReceived(playerA, "Species 8472", 1);
    }

    @Test
    public void test_OpponentSpell_CanTarget() {
        // This creature can't be the target of abilities from artifact sources your opponents control.
        addCard(Zone.BATTLEFIELD, playerA, "Species 8472"); // 7/5
        //
        // Shock deals 2 damage to any target.
        addCard(Zone.HAND, playerB, "Shock"); // {R}
        addCard(Zone.BATTLEFIELD, playerB, "Mountain"); // for Shock

        castSpell(2, PhaseStep.PRECOMBAT_MAIN, playerB, "Shock", "Species 8472");

        setStrictChooseMode(true);
        setStopAt(2, PhaseStep.BEGIN_COMBAT);
        execute();

        assertDamageReceived(playerA, "Species 8472", 2);
    }

    @Test
    public void test_OpponentArtifactSpell_CanTarget() {
        // This creature can't be the target of abilities from artifact sources your opponents control.
        addCard(Zone.BATTLEFIELD, playerA, "Species 8472"); // 7/5
        //
        // Nonland permanents you control are artifacts in addition to their other types. The same is true for permanent spells
        // you control and nonland permanent cards you own that aren't on the battlefield.
        addCard(Zone.BATTLEFIELD, playerB, "Encroaching Mycosynth");
        // Enchant creature
        // Enchanted creature can't attack or block.
        addCard(Zone.HAND, playerB, "Pacifism"); // {1}{W}
        addCard(Zone.BATTLEFIELD, playerB, "Plains", 2); // for Pacifism

        castSpell(2, PhaseStep.PRECOMBAT_MAIN, playerB, "Pacifism", "Species 8472");

        setStrictChooseMode(true);
        setStopAt(2, PhaseStep.BEGIN_COMBAT);
        execute();

        assertType("Pacifism", CardType.ARTIFACT, true);
        assertAttachedTo(playerA, "Pacifism", "Species 8472", true);
    }

    @Test
    public void test_OpponentAbility_SourceBecomesArtifactInResponse_IllegalTarget() {
        // This creature can't be the target of abilities from artifact sources your opponents control.
        addCard(Zone.BATTLEFIELD, playerA, "Species 8472"); // 7/5
        // {T}: Target permanent becomes an artifact in addition to its other types until end of turn.
        addCard(Zone.BATTLEFIELD, playerA, "Liquimetal Coating");
        //
        // {T}: Prodigal Pyromancer deals 1 damage to any target.
        addCard(Zone.BATTLEFIELD, playerB, "Prodigal Pyromancer");

        activateAbility(2, PhaseStep.PRECOMBAT_MAIN, playerB, "{T}:");
        addTarget(playerB, "Species 8472");
        // in response
        activateAbility(2, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Target permanent", "Prodigal Pyromancer");
        checkStackSize("both abilities on stack", 2, PhaseStep.PRECOMBAT_MAIN, playerA, 2);

        setStrictChooseMode(true);
        setStopAt(2, PhaseStep.BEGIN_COMBAT);
        execute();

        assertTapped("Prodigal Pyromancer", true);
        assertType("Prodigal Pyromancer", CardType.ARTIFACT, true);
        assertDamageReceived(playerA, "Species 8472", 0);
    }

    @Test
    public void test_YourAbility_OpponentGainsControlOfArtifactInResponse_StillLegalTarget() {
        // This creature can't be the target of abilities from artifact sources your opponents control.
        addCard(Zone.BATTLEFIELD, playerA, "Species 8472"); // 7/5
        // Triskelion enters the battlefield with three +1/+1 counters on it.
        // Remove a +1/+1 counter from Triskelion: Triskelion deals 1 damage to any target.
        addCard(Zone.BATTLEFIELD, playerA, "Triskelion"); // 1/1, artifact creature
        //
        // Untap target creature an opponent controls and gain control of it until end of turn.
        // That creature gains haste until end of turn. When you lose control of the creature, tap it.
        addCard(Zone.HAND, playerB, "Ray of Command"); // {3}{U}
        addCard(Zone.BATTLEFIELD, playerB, "Island", 4); // for Ray of Command

        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Remove a +1/+1 counter");
        addTarget(playerA, "Species 8472");
        // in response
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerB, "Ray of Command", "Triskelion");
        checkStackSize("ability and spell on stack", 1, PhaseStep.PRECOMBAT_MAIN, playerB, 2);

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertPermanentCount(playerB, "Triskelion", 1);
        assertCounterCount("Triskelion", CounterType.P1P1, 2);
        assertDamageReceived(playerA, "Species 8472", 1);
    }

    @Test
    public void test_YourAbility_OpponentGainsControlOfSpeciesInResponse_IllegalTarget() {
        // This creature can't be the target of abilities from artifact sources your opponents control.
        addCard(Zone.BATTLEFIELD, playerA, "Species 8472"); // 7/5
        // {3}, {T}: Rod of Ruin deals 1 damage to any target.
        addCard(Zone.BATTLEFIELD, playerA, "Rod of Ruin");
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 3); // for Rod of Ruin
        //
        // Untap target creature an opponent controls and gain control of it until end of turn.
        // That creature gains haste until end of turn. When you lose control of the creature, tap it.
        addCard(Zone.HAND, playerB, "Ray of Command"); // {3}{U}
        addCard(Zone.BATTLEFIELD, playerB, "Island", 4); // for Ray of Command

        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{3}, {T}:");
        addTarget(playerA, "Species 8472");
        // in response
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerB, "Ray of Command", "Species 8472");
        checkStackSize("ability and spell on stack", 1, PhaseStep.PRECOMBAT_MAIN, playerB, 2);

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertTapped("Rod of Ruin", true);
        assertPermanentCount(playerB, "Species 8472", 1);
        assertDamageReceived(playerB, "Species 8472", 0);
    }

    @Test
    public void test_OpponentAbility_ArtifactSource_CannotTargetTokenCopy() {
        // This creature can't be the target of abilities from artifact sources your opponents control.
        addCard(Zone.BATTLEFIELD, playerA, "Species 8472"); // 7/5
        // Create a token that's a copy of target creature you control.
        addCard(Zone.HAND, playerA, "Cackling Counterpart"); // {1}{U}{U}
        addCard(Zone.BATTLEFIELD, playerA, "Island", 3); // for Cackling Counterpart
        //
        // {3}, {T}: Rod of Ruin deals 1 damage to any target.
        addCard(Zone.BATTLEFIELD, playerB, "Rod of Ruin");
        addCard(Zone.BATTLEFIELD, playerB, "Mountain", 3); // for Rod of Ruin

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Cackling Counterpart", "Species 8472");
        checkPermanentCount("token created", 1, PhaseStep.BEGIN_COMBAT, playerA, "Species 8472", 2);

        activateAbility(2, PhaseStep.PRECOMBAT_MAIN, playerB, "{3}, {T}:");
        addTarget(playerB, "Species 8472[only copy]");

        setStrictChooseMode(true);
        setStopAt(2, PhaseStep.BEGIN_COMBAT);
        executeWithIllegalTarget();
    }

    @Test
    public void test_OpponentDelayedTrigger_SourceNoLongerExists_CanTarget() {
        // This creature can't be the target of abilities from artifact sources your opponents control.
        addCard(Zone.BATTLEFIELD, playerA, "Species 8472"); // 7/5
        //
        // Sacrifice this creature: At the beginning of the next end step, it deals 1 damage to target creature.
        DelayedTriggeredAbility delayedAbility = new AtTheBeginOfNextEndStepDelayedTriggeredAbility(new DamageTargetEffect(1));
        delayedAbility.addTarget(new TargetCreaturePermanent());
        Ability ability = new SimpleActivatedAbility(
                new CreateDelayedTriggeredAbilityEffect(delayedAbility, false), new SacrificeSourceCost()
        );
        addCustomCardWithAbility("delayed damage", playerA, ability, null, CardType.CREATURE, "", Zone.BATTLEFIELD);
        // Create a token that's a copy of target non-Frog creature, except it's a 1/1 green Frog.
        addCard(Zone.HAND, playerB, "Croaking Counterpart"); // {1}{G}{U}
        addCard(Zone.BATTLEFIELD, playerB, "Forest", 2); // for Croaking Counterpart
        addCard(Zone.BATTLEFIELD, playerB, "Island"); // for Croaking Counterpart

        // only the token is controlled by the opponent, so nothing is left of the source after the sacrifice
        castSpell(2, PhaseStep.PRECOMBAT_MAIN, playerB, "Croaking Counterpart", "delayed damage");
        activateAbility(2, PhaseStep.POSTCOMBAT_MAIN, playerB, "Sacrifice");
        addTarget(playerB, "Species 8472"); // delayed trigger

        setStrictChooseMode(true);
        setStopAt(2, PhaseStep.END_TURN);
        execute();

        assertPermanentCount(playerA, "delayed damage", 1);
        assertPermanentCount(playerB, "delayed damage", 0);
        assertDamageReceived(playerA, "Species 8472", 1);
    }

    private void executeWithIllegalTarget() {
        try {
            execute();
        } catch (Throwable e) {
            if (!e.getMessage().contains("setup good targets")) {
                Assert.fail("must throw error about bad targets, but got:\n" + e.getMessage());
            }
            return;
        }
        Assert.fail("must throw exception on execute");
    }
}
