package org.mage.test.cards.rules;

import mage.constants.PhaseStep;
import mage.constants.SubType;
import mage.constants.Zone;
import mage.game.permanent.Permanent;
import org.junit.Assert;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestPlayerBase;

/**
 * 713.8c
 * If an effect can find the new object that a melded permanent becomes as it leaves the
 * battlefield, it finds both cards. (See rule 400.7.) If that effect causes actions to be taken
 * upon those cards, the same actions are taken upon each of them.
 * <p>
 * 731.3c
 * If an effect can find the new object that a merged permanent becomes as it leaves the
 * battlefield, it finds all of those objects. (See rule 400.7.) If that effect causes actions to
 * be taken upon those objects, the same actions are taken upon each of them.
 *
 * @author JayDi85
 */
public class DelayedAndDamageDiesMutateMeldTest extends CardTestPlayerBase {

    @Test
    public void test_ReturnToBattlefieldWhenTargetDiesAndMutated_AdarkarValkyrie() {
        // {T}: When target creature other than this creature dies this turn, return that card to the battlefield under your control.
        addCard(Zone.BATTLEFIELD, playerA, "Adarkar Valkyrie");
        // Destroy target creature.
        addCard(Zone.HAND, playerA, "Murder"); // {1}{B}{B}
        addCard(Zone.BATTLEFIELD, playerA, "Swamp", 3);
        //
        addCard(Zone.BATTLEFIELD, playerB, "Grizzly Bears"); // 2/2
        // Mutate {1}{U}
        addCard(Zone.HAND, playerB, "Sea-Dasher Octopus"); // {1}{U} mutate
        addCard(Zone.BATTLEFIELD, playerB, "Island", 2);

        castSpell(2, PhaseStep.PRECOMBAT_MAIN, playerB, "Sea-Dasher Octopus using Mutate", "Grizzly Bears");
        setChoice(playerB, false); // put on top

        activateAbility(3, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: When target creature", "Sea-Dasher Octopus");
        waitStackResolved(3, PhaseStep.PRECOMBAT_MAIN);
        castSpell(3, PhaseStep.PRECOMBAT_MAIN, playerA, "Murder", "Sea-Dasher Octopus");

        setStrictChooseMode(true);
        setStopAt(3, PhaseStep.BEGIN_COMBAT);
        execute();

        assertPermanentCount(playerA, "Sea-Dasher Octopus", 1);
        assertPermanentCount(playerA, "Grizzly Bears", 1);
        assertGraveyardCount(playerB, 0);
    }

    @Test
    public void test_ReturnToBattlefieldWhenTargetDiesAndMelded_AdarkarValkyrie() {
        // {T}: When target creature other than this creature dies this turn, return that card to the battlefield under your control.
        addCard(Zone.BATTLEFIELD, playerA, "Adarkar Valkyrie");
        // Destroy target creature.
        addCard(Zone.HAND, playerA, "Murder"); // {1}{B}{B}
        addCard(Zone.BATTLEFIELD, playerA, "Swamp", 3);
        //
        // {3}{R}{R}, {T}: If you both own and control this land and a creature named Hanweir Garrison,
        // exile them, then meld them into Hanweir, the Writhing Township.
        addCard(Zone.BATTLEFIELD, playerB, "Hanweir Battlements");
        // (Melds with Hanweir Battlements.)
        addCard(Zone.BATTLEFIELD, playerB, "Hanweir Garrison");
        addCard(Zone.BATTLEFIELD, playerB, "Mountain", 5);

        activateAbility(2, PhaseStep.PRECOMBAT_MAIN, playerB, "{3}{R}{R}");
        setChoice(playerB, "Hanweir Garrison"); // choose permanent to meld with

        activateAbility(3, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: When target creature", "Hanweir, the Writhing Township");
        waitStackResolved(3, PhaseStep.PRECOMBAT_MAIN);
        castSpell(3, PhaseStep.PRECOMBAT_MAIN, playerA, "Murder", "Hanweir, the Writhing Township");
        setChoice(playerB, "Hanweir Garrison"); // order melded halves put into graveyard

        setStrictChooseMode(true);
        setStopAt(3, PhaseStep.BEGIN_COMBAT);
        execute();

        assertPermanentCount(playerA, "Hanweir, the Writhing Township", 0);
        assertPermanentCount(playerA, "Hanweir Garrison", 1);
        assertPermanentCount(playerA, "Hanweir Battlements", 1);
        assertGraveyardCount(playerB, 0);
    }

    @Test
    public void test_ReturnToBattlefieldWhenTargetDiesAndMeldedOneHalfExiled_AdarkarValkyrie() {
        // {T}: When target creature other than this creature dies this turn, return that card to the battlefield under your control.
        addCard(Zone.BATTLEFIELD, playerA, "Adarkar Valkyrie");
        // Destroy target creature.
        addCard(Zone.HAND, playerA, "Murder"); // {1}{B}{B}
        addCard(Zone.BATTLEFIELD, playerA, "Swamp", 3);
        //
        // {3}{R}{R}, {T}: If you both own and control this land and a creature named Hanweir Garrison,
        // exile them, then meld them into Hanweir, the Writhing Township.
        addCard(Zone.BATTLEFIELD, playerB, "Hanweir Battlements");
        // (Melds with Hanweir Battlements.)
        addCard(Zone.BATTLEFIELD, playerB, "Hanweir Garrison");
        addCard(Zone.BATTLEFIELD, playerB, "Mountain", 5);
        // Exile target card from a graveyard. If it was a creature card, you gain 3 life. Otherwise, you draw a card.
        addCard(Zone.HAND, playerB, "Cling to Dust"); // {B}
        addCard(Zone.BATTLEFIELD, playerB, "Swamp", 1);

        activateManaAbility(2, PhaseStep.PRECOMBAT_MAIN, playerB, "{T}: Add {R}", 5);
        activateAbility(2, PhaseStep.PRECOMBAT_MAIN, playerB, "{3}{R}{R}");
        setChoice(playerB, "Hanweir Garrison"); // choose permanent to meld with

        activateAbility(3, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: When target creature", "Hanweir, the Writhing Township");
        waitStackResolved(3, PhaseStep.PRECOMBAT_MAIN, playerA);
        castSpell(3, PhaseStep.PRECOMBAT_MAIN, playerA, "Murder", "Hanweir, the Writhing Township");
        setChoice(playerB, "Hanweir Garrison"); // order melded halves put into graveyard
        // Wait for Murder to resolve, then exile Hanweir Battlements in response to Adarkar Valkyrie's delayed trigger
        waitStackResolved(3, PhaseStep.PRECOMBAT_MAIN, playerB, true);
        waitStackResolved(3, PhaseStep.PRECOMBAT_MAIN, playerB, true);
        checkStackSize("Adarkar Valkyrie delayed trigger on stack", 3, PhaseStep.PRECOMBAT_MAIN, playerB, 1);
        castSpell(3, PhaseStep.PRECOMBAT_MAIN, playerB, "Cling to Dust", "Hanweir Battlements");

        setStrictChooseMode(true);
        setStopAt(3, PhaseStep.BEGIN_COMBAT);
        execute();

        assertPermanentCount(playerA, "Hanweir, the Writhing Township", 0);
        assertPermanentCount(playerA, "Hanweir Garrison", 1);
        assertPermanentCount(playerA, "Hanweir Battlements", 0);
        assertExileCount(playerB, "Hanweir Battlements", 1);
        assertGraveyardCount(playerB, "Hanweir Garrison", 0);
        assertGraveyardCount(playerB, "Hanweir Battlements", 0);
    }

    @Test
    public void test_ReturnToHandWhenTargetDiesAndMutated_TogetherForever() {
        // When this enchantment enters, support 2.
        // {1}: Choose target creature with a counter on it. When that creature dies this turn, return that card to its owner's hand.
        addCard(Zone.HAND, playerA, "Together Forever"); // {W}{W}
        addCard(Zone.BATTLEFIELD, playerA, "Plains", 2);
        //
        addCard(Zone.BATTLEFIELD, playerA, "Grizzly Bears"); // 2/2
        // Mutate {1}{U}
        addCard(Zone.HAND, playerA, "Sea-Dasher Octopus"); // {1}{U} mutate
        addCard(Zone.BATTLEFIELD, playerA, "Island", 2);
        //
        // Destroy target creature.
        addCard(Zone.HAND, playerA, "Murder"); // {1}{B}{B}
        addCard(Zone.BATTLEFIELD, playerA, "Swamp", 3);
        addCard(Zone.BATTLEFIELD, playerA, "Wastes", 1);

        activateManaAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Add {U}", 2);
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Sea-Dasher Octopus using Mutate", "Grizzly Bears");
        setChoice(playerA, false); // put on top

        activateManaAbility(3, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Add {W}", 2);
        castSpell(3, PhaseStep.PRECOMBAT_MAIN, playerA, "Together Forever");
        addTarget(playerA, "Sea-Dasher Octopus"); // support 2 counter target
        waitStackResolved(3, PhaseStep.PRECOMBAT_MAIN);

        activateManaAbility(3, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Add {C}", 1);
        activateAbility(3, PhaseStep.PRECOMBAT_MAIN, playerA, "{1}: Choose target creature", "Sea-Dasher Octopus");
        waitStackResolved(3, PhaseStep.PRECOMBAT_MAIN);

        castSpell(3, PhaseStep.PRECOMBAT_MAIN, playerA, "Murder", "Sea-Dasher Octopus");

        setStrictChooseMode(true);
        setStopAt(3, PhaseStep.BEGIN_COMBAT);
        execute();

        assertHandCount(playerA, "Sea-Dasher Octopus", 1);
        assertHandCount(playerA, "Grizzly Bears", 1);
        assertGraveyardCount(playerA, "Sea-Dasher Octopus", 0);
        assertGraveyardCount(playerA, "Grizzly Bears", 0);
    }

    @Test
    public void test_ReturnToHandWhenTargetDiesAndMelded_TogetherForever() {
        // When this enchantment enters, support 2.
        // {1}: Choose target creature with a counter on it. When that creature dies this turn, return that card to its owner's hand.
        addCard(Zone.HAND, playerA, "Together Forever"); // {W}{W}
        addCard(Zone.BATTLEFIELD, playerA, "Plains", 2);
        //
        // {3}{R}{R}, {T}: If you both own and control this land and a creature named Hanweir Garrison,
        // exile them, then meld them into Hanweir, the Writhing Township.
        addCard(Zone.BATTLEFIELD, playerA, "Hanweir Battlements");
        // (Melds with Hanweir Battlements.)
        addCard(Zone.BATTLEFIELD, playerA, "Hanweir Garrison");
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 5);
        //
        // Destroy target creature.
        addCard(Zone.HAND, playerA, "Murder"); // {1}{B}{B}
        addCard(Zone.BATTLEFIELD, playerA, "Swamp", 3);
        addCard(Zone.BATTLEFIELD, playerA, "Wastes", 1);

        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{3}{R}{R}");
        setChoice(playerA, "Hanweir Garrison"); // choose permanent to meld with

        activateManaAbility(3, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Add {W}", 2);
        castSpell(3, PhaseStep.PRECOMBAT_MAIN, playerA, "Together Forever");
        addTarget(playerA, "Hanweir, the Writhing Township"); // support 2 counter target
        waitStackResolved(3, PhaseStep.PRECOMBAT_MAIN);

        activateManaAbility(3, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Add {C}", 1);
        activateAbility(3, PhaseStep.PRECOMBAT_MAIN, playerA, "{1}: Choose target creature", "Hanweir, the Writhing Township");
        waitStackResolved(3, PhaseStep.PRECOMBAT_MAIN);

        castSpell(3, PhaseStep.PRECOMBAT_MAIN, playerA, "Murder", "Hanweir, the Writhing Township");
        setChoice(playerA, "Hanweir Garrison"); // order melded halves put into graveyard

        setStrictChooseMode(true);
        setStopAt(3, PhaseStep.BEGIN_COMBAT);
        execute();

        assertPermanentCount(playerA, "Hanweir, the Writhing Township", 0);
        assertHandCount(playerA, "Hanweir Garrison", 1);
        assertHandCount(playerA, "Hanweir Battlements", 1);
        assertGraveyardCount(playerA, "Hanweir Garrison", 0);
        assertGraveyardCount(playerA, "Hanweir Battlements", 0);
    }

    @Test
    public void test_ReturnToBattlefieldUnderOwnerControlWhenTargetDies_MeliraTheLivingCure() {
        // Exile Melira: Choose another target creature or artifact. When it's put into a graveyard this turn,
        // return that card to the battlefield under its owner's control.
        addCard(Zone.BATTLEFIELD, playerA, "Melira, the Living Cure");
        // Destroy target creature.
        addCard(Zone.HAND, playerA, "Murder"); // {1}{B}{B}
        addCard(Zone.BATTLEFIELD, playerA, "Swamp", 3);
        //
        addCard(Zone.BATTLEFIELD, playerB, "Grizzly Bears"); // 2/2

        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Exile {this}:", "Grizzly Bears");
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Murder", "Grizzly Bears");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertExileCount(playerA, "Melira, the Living Cure", 1);
        assertPermanentCount(playerB, "Grizzly Bears", 1);
        assertPermanentCount(playerA, "Grizzly Bears", 0);
        assertGraveyardCount(playerB, "Grizzly Bears", 0);
    }

    @Test
    public void test_ReturnFromOwnersGraveyardWhenDyingCreatureExiledInResponse_Reincarnation() {
        // Reincarnation ruling:
        // The creature card that will be returned to the battlefield isn't chosen until the delayed triggered ability
        // resolves. The player who chooses is the player who controlled Reincarnation. The player under whose control
        // the chosen creature card enters is the player who owned the targeted creature (in other words, the player
        // into whose graveyard it went), not necessarily the controller of that creature.
        // (2009-10-01)
        //
        // Choose target creature. When that creature dies this turn, return a creature card from its owner's graveyard
        // to the battlefield under the control of that creature's owner.
        addCard(Zone.HAND, playerA, "Reincarnation"); // {1}{G}{G}
        addCard(Zone.BATTLEFIELD, playerA, "Forest", 3);
        // Destroy target creature.
        addCard(Zone.HAND, playerA, "Murder"); // {1}{B}{B}
        addCard(Zone.BATTLEFIELD, playerA, "Swamp", 3);
        //
        addCard(Zone.BATTLEFIELD, playerB, "Silvercoat Lion"); // 2/2
        addCard(Zone.GRAVEYARD, playerB, "Grizzly Bears"); // 2/2
        // Exile target card from a graveyard. If it was a creature card, you gain 3 life. Otherwise, you draw a card.
        addCard(Zone.HAND, playerB, "Cling to Dust"); // {B}
        addCard(Zone.BATTLEFIELD, playerB, "Swamp", 1);

        activateManaAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Add {G}", 3);
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Reincarnation", "Silvercoat Lion");
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN, playerA);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Murder", "Silvercoat Lion");
        // Wait for Reincarnation and Murder to resolve, then exile Silvercoat Lion in response to Reincarnation's delayed trigger
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN, playerB, true);
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN, playerB, true);
        checkStackSize("Reincarnation delayed trigger on stack", 1, PhaseStep.PRECOMBAT_MAIN, playerB, 1);
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerB, "Cling to Dust", "Silvercoat Lion");
        addTarget(playerA, "Grizzly Bears"); // creature card in Silvercoat Lion's owner's graveyard

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertExileCount(playerB, "Silvercoat Lion", 1);
        assertPermanentCount(playerB, "Grizzly Bears", 1);
        assertPermanentCount(playerA, "Grizzly Bears", 0);
        assertGraveyardCount(playerB, "Grizzly Bears", 0);
    }

    @Test
    public void test_ReturnToBattlefieldWhenDealtDamageDiesAndMutated_SoulCollector() {
        // Whenever a creature dealt damage by this creature this turn dies, return that card to the battlefield under your control.
        addCard(Zone.BATTLEFIELD, playerA, "Soul Collector"); // 3/4
        // Target creature you control deals damage equal to its power to target creature you don't control.
        addCard(Zone.HAND, playerA, "Rabid Bite"); // {1}{G}
        addCard(Zone.BATTLEFIELD, playerA, "Forest", 2);
        //
        addCard(Zone.BATTLEFIELD, playerB, "Grizzly Bears"); // 2/2
        // Mutate {1}{U}
        addCard(Zone.HAND, playerB, "Sea-Dasher Octopus"); // {1}{U} mutate
        addCard(Zone.BATTLEFIELD, playerB, "Island", 2);

        castSpell(2, PhaseStep.PRECOMBAT_MAIN, playerB, "Sea-Dasher Octopus using Mutate", "Grizzly Bears");
        setChoice(playerB, false); // put on top

        castSpell(3, PhaseStep.PRECOMBAT_MAIN, playerA, "Rabid Bite", "Soul Collector^Sea-Dasher Octopus");

        setStrictChooseMode(true);
        setStopAt(3, PhaseStep.BEGIN_COMBAT);
        execute();

        assertPermanentCount(playerA, "Sea-Dasher Octopus", 1);
        assertPermanentCount(playerA, "Grizzly Bears", 1);
        assertGraveyardCount(playerB, 0);
    }

    @Test
    public void test_ReturnAsBlackZombieWhenDealtDamageDiesAndMutated_DreadSlaver() {
        // Whenever a creature dealt damage by this creature this turn dies, return it to the battlefield under your control.
        // That creature is a black Zombie in addition to its other colors and types.
        addCard(Zone.BATTLEFIELD, playerA, "Dread Slaver"); // 3/5
        // Target creature you control deals damage equal to its power to target creature you don't control.
        addCard(Zone.HAND, playerA, "Rabid Bite"); // {1}{G}
        addCard(Zone.BATTLEFIELD, playerA, "Forest", 2);
        //
        addCard(Zone.BATTLEFIELD, playerB, "Grizzly Bears"); // 2/2
        // Mutate {1}{U}
        addCard(Zone.HAND, playerB, "Sea-Dasher Octopus"); // {1}{U} mutate
        addCard(Zone.BATTLEFIELD, playerB, "Island", 2);

        castSpell(2, PhaseStep.PRECOMBAT_MAIN, playerB, "Sea-Dasher Octopus using Mutate", "Grizzly Bears");
        setChoice(playerB, false); // put on top

        castSpell(3, PhaseStep.PRECOMBAT_MAIN, playerA, "Rabid Bite", "Dread Slaver^Sea-Dasher Octopus");

        setStrictChooseMode(true);
        setStopAt(3, PhaseStep.BEGIN_COMBAT);
        execute();

        assertPermanentCount(playerA, "Sea-Dasher Octopus", 1);
        assertPermanentCount(playerA, "Grizzly Bears", 1);
        assertGraveyardCount(playerB, 0);

        // keep + gain on Sea-Dasher Octopus
        assertColor(playerA, "Sea-Dasher Octopus", "UB", true);
        assertSubtype("Sea-Dasher Octopus", SubType.OCTOPUS);
        assertSubtype("Sea-Dasher Octopus", SubType.ZOMBIE);

        // keep + gain on Grizzly Bears
        assertColor(playerA, "Grizzly Bears", "BG", true);
        assertSubtype("Grizzly Bears", SubType.BEAR);
        assertSubtype("Grizzly Bears", SubType.ZOMBIE);
    }

    @Test
    public void test_ReturnAsBlackZombieWhenDealtDamageDiesAndMelded_DreadSlaver() {
        // Whenever a creature dealt damage by this creature this turn dies, return it to the battlefield under your control.
        // That creature is a black Zombie in addition to its other colors and types.
        addCard(Zone.BATTLEFIELD, playerA, "Dread Slaver"); // 3/5
        // Target creature you control deals damage equal to its power to target creature you don't control.
        addCard(Zone.HAND, playerA, "Rabid Bite"); // {1}{G}
        addCard(Zone.BATTLEFIELD, playerA, "Forest", 2);
        // Destroy target creature.
        addCard(Zone.HAND, playerA, "Murder"); // {1}{B}{B}
        addCard(Zone.BATTLEFIELD, playerA, "Swamp", 3);
        //
        // {3}{R}{R}, {T}: If you both own and control this land and a creature named Hanweir Garrison,
        // exile them, then meld them into Hanweir, the Writhing Township.
        addCard(Zone.BATTLEFIELD, playerB, "Hanweir Battlements");
        // (Melds with Hanweir Battlements.)
        addCard(Zone.BATTLEFIELD, playerB, "Hanweir Garrison");
        addCard(Zone.BATTLEFIELD, playerB, "Mountain", 5);

        activateAbility(2, PhaseStep.PRECOMBAT_MAIN, playerB, "{3}{R}{R}");
        setChoice(playerB, "Hanweir Garrison"); // choose permanent to meld with

        activateManaAbility(3, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Add {G}", 2);
        castSpell(3, PhaseStep.PRECOMBAT_MAIN, playerA, "Rabid Bite", "Dread Slaver^Hanweir, the Writhing Township");
        waitStackResolved(3, PhaseStep.PRECOMBAT_MAIN);

        castSpell(3, PhaseStep.PRECOMBAT_MAIN, playerA, "Murder", "Hanweir, the Writhing Township");
        setChoice(playerB, "Hanweir Garrison"); // order melded halves put into graveyard

        setStrictChooseMode(true);
        setStopAt(3, PhaseStep.BEGIN_COMBAT);
        execute();

        assertPermanentCount(playerA, "Hanweir, the Writhing Township", 0);
        assertPermanentCount(playerA, "Hanweir Garrison", 1);
        assertPermanentCount(playerA, "Hanweir Battlements", 1);
        assertGraveyardCount(playerB, 0);

        // Hanweir Garrison is a creature: keeps red Human Soldier and gains black Zombie
        assertColor(playerA, "Hanweir Garrison", "BR", true);
        assertSubtype("Hanweir Garrison", SubType.HUMAN);
        assertSubtype("Hanweir Garrison", SubType.SOLDIER);
        assertSubtype("Hanweir Garrison", SubType.ZOMBIE);

        // Hanweir Battlements is a noncreature land: becomes black, cannot gain creature subtype Zombie (205.3d)
        assertColor(playerA, "Hanweir Battlements", "B", true);
        assertNotSubtype("Hanweir Battlements", SubType.ZOMBIE);
    }

    @Test
    public void test_ReturnAtNextEndStepAndSacrificeWhenLostControlAndMutated_Seraph() {
        // Whenever a creature dealt damage by this creature this turn dies, put that card onto the battlefield
        // under your control at the beginning of the next end step. Sacrifice the creature when you lose control of this creature.
        addCard(Zone.BATTLEFIELD, playerA, "Seraph"); // 4/4
        // Target creature you control deals damage equal to its power to target creature you don't control.
        addCard(Zone.HAND, playerA, "Rabid Bite"); // {1}{G}
        addCard(Zone.BATTLEFIELD, playerA, "Forest", 2);
        //
        addCard(Zone.BATTLEFIELD, playerB, "Grizzly Bears"); // 2/2
        // Mutate {1}{U}
        addCard(Zone.HAND, playerB, "Sea-Dasher Octopus"); // {1}{U} mutate
        addCard(Zone.BATTLEFIELD, playerB, "Island", 2);
        // Destroy target creature.
        addCard(Zone.HAND, playerB, "Murder"); // {1}{B}{B}
        addCard(Zone.BATTLEFIELD, playerB, "Swamp", 3);

        activateManaAbility(2, PhaseStep.PRECOMBAT_MAIN, playerB, "{T}: Add {U}", 2);
        castSpell(2, PhaseStep.PRECOMBAT_MAIN, playerB, "Sea-Dasher Octopus using Mutate", "Grizzly Bears");
        setChoice(playerB, false); // put on top

        castSpell(3, PhaseStep.PRECOMBAT_MAIN, playerA, "Rabid Bite", "Seraph^Sea-Dasher Octopus");

        checkPermanentCount("Sea-Dasher Octopus returned before Seraph dies", 4, PhaseStep.UPKEEP, playerB, playerA, "Sea-Dasher Octopus", 1);
        checkPermanentCount("Grizzly Bears returned before Seraph dies", 4, PhaseStep.UPKEEP, playerB, playerA, "Grizzly Bears", 1);

        castSpell(4, PhaseStep.PRECOMBAT_MAIN, playerB, "Murder", "Seraph");

        setStrictChooseMode(true);
        setStopAt(4, PhaseStep.BEGIN_COMBAT);
        execute();

        assertGraveyardCount(playerA, "Seraph", 1);
        assertPermanentCount(playerA, "Sea-Dasher Octopus", 0);
        assertPermanentCount(playerA, "Grizzly Bears", 0);
        assertGraveyardCount(playerB, "Sea-Dasher Octopus", 1);
        assertGraveyardCount(playerB, "Grizzly Bears", 1);
    }

    @Test
    public void test_ReturnAndAttachWhenDealtDamageDiesAndMutated_ScytheOfTheWretched() {
        // Equipped creature gets +2/+2.
        // Whenever a creature dealt damage by equipped creature this turn dies, return that card to the battlefield
        // under your control. Attach this Equipment to that creature.
        // Equip {4}
        addCard(Zone.BATTLEFIELD, playerA, "Scythe of the Wretched");
        addCard(Zone.BATTLEFIELD, playerA, "Plains", 4);
        // {T}: This creature deals 1 damage to any target.
        addCard(Zone.BATTLEFIELD, playerA, "Prodigal Pyromancer"); // 1/1
        // Destroy target creature.
        addCard(Zone.HAND, playerA, "Murder"); // {1}{B}{B}
        addCard(Zone.BATTLEFIELD, playerA, "Swamp", 3);
        //
        addCard(Zone.BATTLEFIELD, playerB, "Grizzly Bears"); // 2/2
        // Mutate {1}{U}
        addCard(Zone.HAND, playerB, "Sea-Dasher Octopus"); // {1}{U} mutate
        addCard(Zone.BATTLEFIELD, playerB, "Island", 2);

        activateManaAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Add {W}", 4);
        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Equip {4}", "Prodigal Pyromancer");

        castSpell(2, PhaseStep.PRECOMBAT_MAIN, playerB, "Sea-Dasher Octopus using Mutate", "Grizzly Bears");
        setChoice(playerB, false); // put on top

        activateAbility(3, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: {this} deals 1 damage", "Sea-Dasher Octopus");
        waitStackResolved(3, PhaseStep.PRECOMBAT_MAIN);

        castSpell(3, PhaseStep.PRECOMBAT_MAIN, playerA, "Murder", "Sea-Dasher Octopus");
        // TODO: CR 301.5c - uncomment target choice and specific attachment assertions after AttachEffect supports multi-target choice
        // addTarget(playerA, "Sea-Dasher Octopus"); // 301.5c: choose which returned creature Scythe equips

        setStrictChooseMode(true);
        setStopAt(3, PhaseStep.BEGIN_COMBAT);
        execute();

        assertPermanentCount(playerA, "Sea-Dasher Octopus", 1);
        assertPermanentCount(playerA, "Grizzly Bears", 1);
        assertGraveyardCount(playerB, 0);

        Permanent scythe = getPermanent("Scythe of the Wretched", playerA.getId());
        Assert.assertNotNull("Scythe must attach to one of the returned creatures", scythe.getAttachedTo());
        // TODO: CR 301.5c - uncomment after AttachEffect supports multi-target choice
        // assertPowerToughness(playerA, "Sea-Dasher Octopus", 2 + 2, 2 + 2);
        // assertPowerToughness(playerA, "Grizzly Bears", 2, 2);
        // Permanent octopus = getPermanent("Sea-Dasher Octopus", playerA.getId());
        // Permanent bears = getPermanent("Grizzly Bears", playerA.getId());
        // Assert.assertEquals(octopus.getId(), scythe.getAttachedTo());
        // Assert.assertTrue(bears.getAttachments().isEmpty());
    }

    @Test
    public void test_ReturnAndAttachWhenDealtDamageDiesAndMelded_ScytheOfTheWretched() {
        // Scythe of the Wretched ruling:
        // If the card isn't a creature when it comes back onto the battlefield, then Scythe of the Wretched won't move onto it.
        // (2004-12-01)
        //
        // Equipped creature gets +2/+2.
        // Whenever a creature dealt damage by equipped creature this turn dies, return that card to the battlefield
        // under your control. Attach this Equipment to that creature.
        // Equip {4}
        addCard(Zone.BATTLEFIELD, playerA, "Scythe of the Wretched");
        addCard(Zone.BATTLEFIELD, playerA, "Plains", 4);
        // {T}: This creature deals 1 damage to any target.
        addCard(Zone.BATTLEFIELD, playerA, "Prodigal Pyromancer"); // 1/1
        // Destroy target creature.
        addCard(Zone.HAND, playerA, "Murder"); // {1}{B}{B}
        addCard(Zone.BATTLEFIELD, playerA, "Swamp", 3);
        //
        // {3}{R}{R}, {T}: If you both own and control this land and a creature named Hanweir Garrison,
        // exile them, then meld them into Hanweir, the Writhing Township.
        addCard(Zone.BATTLEFIELD, playerB, "Hanweir Battlements");
        // (Melds with Hanweir Battlements.)
        addCard(Zone.BATTLEFIELD, playerB, "Hanweir Garrison"); // 2/3
        addCard(Zone.BATTLEFIELD, playerB, "Mountain", 5);

        activateManaAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Add {W}", 4);
        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Equip {4}", "Prodigal Pyromancer");

        activateAbility(2, PhaseStep.PRECOMBAT_MAIN, playerB, "{3}{R}{R}");
        setChoice(playerB, "Hanweir Garrison"); // choose permanent to meld with

        activateAbility(3, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: {this} deals 1 damage", "Hanweir, the Writhing Township");
        waitStackResolved(3, PhaseStep.PRECOMBAT_MAIN);

        castSpell(3, PhaseStep.PRECOMBAT_MAIN, playerA, "Murder", "Hanweir, the Writhing Township");
        setChoice(playerB, "Hanweir Garrison"); // order melded halves put into graveyard

        setStrictChooseMode(true);
        setStopAt(3, PhaseStep.BEGIN_COMBAT);
        execute();

        assertPermanentCount(playerA, "Hanweir, the Writhing Township", 0);
        assertPermanentCount(playerA, "Hanweir Garrison", 1);
        assertPermanentCount(playerA, "Hanweir Battlements", 1);
        assertGraveyardCount(playerB, 0);

        // Only Hanweir Garrison is a creature, so Scythe attaches directly to it
        assertPowerToughness(playerA, "Hanweir Garrison", 2 + 2, 3 + 2);
        Permanent garrison = getPermanent("Hanweir Garrison", playerA.getId());
        Permanent scythe = getPermanent("Scythe of the Wretched", playerA.getId());
        Assert.assertEquals(garrison.getId(), scythe.getAttachedTo());
    }

    @Test
    public void test_ExileAndCreateZombieWhenDealtDamageDiesAndMutated_UnscytheKillerOfKings() {
        // Whenever a creature dealt damage by equipped creature this turn dies, you may exile that card.
        // If you do, create a 2/2 black Zombie creature token.
        // Equip {2}
        addCard(Zone.BATTLEFIELD, playerA, "Unscythe, Killer of Kings");
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 2);
        // {T}: This creature deals 1 damage to any target.
        addCard(Zone.BATTLEFIELD, playerA, "Prodigal Pyromancer"); // 1/1
        // Destroy target creature.
        addCard(Zone.HAND, playerA, "Murder"); // {1}{B}{B}
        addCard(Zone.BATTLEFIELD, playerA, "Swamp", 3);
        //
        addCard(Zone.BATTLEFIELD, playerB, "Grizzly Bears"); // 2/2
        // Mutate {1}{U}
        addCard(Zone.HAND, playerB, "Sea-Dasher Octopus"); // {1}{U} mutate
        addCard(Zone.BATTLEFIELD, playerB, "Island", 2);

        activateManaAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Add {R}", 2);
        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Equip {2}", "Prodigal Pyromancer");

        castSpell(2, PhaseStep.PRECOMBAT_MAIN, playerB, "Sea-Dasher Octopus using Mutate", "Grizzly Bears");
        setChoice(playerB, false); // put on top

        activateAbility(3, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: {this} deals 1 damage", "Sea-Dasher Octopus");
        waitStackResolved(3, PhaseStep.PRECOMBAT_MAIN);

        castSpell(3, PhaseStep.PRECOMBAT_MAIN, playerA, "Murder", "Sea-Dasher Octopus");
        setChoice(playerA, true); // exile the cards and create a Zombie token

        setStrictChooseMode(true);
        setStopAt(3, PhaseStep.BEGIN_COMBAT);
        execute();

        assertExileCount(playerB, "Sea-Dasher Octopus", 1);
        assertExileCount(playerB, "Grizzly Bears", 1);
        assertGraveyardCount(playerB, 0);
        assertPermanentCount(playerA, "Zombie Token", 1);
    }

    @Test
    public void test_ExileAndCreateZombieWhenDealtDamageDiesAndMelded_UnscytheKillerOfKings() {
        // Whenever a creature dealt damage by equipped creature this turn dies, you may exile that card.
        // If you do, create a 2/2 black Zombie creature token.
        // Equip {2}
        addCard(Zone.BATTLEFIELD, playerA, "Unscythe, Killer of Kings");
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 2);
        // {T}: This creature deals 1 damage to any target.
        addCard(Zone.BATTLEFIELD, playerA, "Prodigal Pyromancer"); // 1/1
        // Destroy target creature.
        addCard(Zone.HAND, playerA, "Murder"); // {1}{B}{B}
        addCard(Zone.BATTLEFIELD, playerA, "Swamp", 3);
        //
        // {3}{R}{R}, {T}: If you both own and control this land and a creature named Hanweir Garrison,
        // exile them, then meld them into Hanweir, the Writhing Township.
        addCard(Zone.BATTLEFIELD, playerB, "Hanweir Battlements");
        // (Melds with Hanweir Battlements.)
        addCard(Zone.BATTLEFIELD, playerB, "Hanweir Garrison");
        addCard(Zone.BATTLEFIELD, playerB, "Mountain", 5);

        activateManaAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Add {R}", 2);
        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Equip {2}", "Prodigal Pyromancer");

        activateAbility(2, PhaseStep.PRECOMBAT_MAIN, playerB, "{3}{R}{R}");
        setChoice(playerB, "Hanweir Garrison"); // choose permanent to meld with

        activateAbility(3, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: {this} deals 1 damage", "Hanweir, the Writhing Township");
        waitStackResolved(3, PhaseStep.PRECOMBAT_MAIN);

        castSpell(3, PhaseStep.PRECOMBAT_MAIN, playerA, "Murder", "Hanweir, the Writhing Township");
        setChoice(playerB, "Hanweir Garrison"); // order melded halves put into graveyard
        setChoice(playerA, true); // exile both cards and create a Zombie token

        setStrictChooseMode(true);
        setStopAt(3, PhaseStep.BEGIN_COMBAT);
        execute();

        assertExileCount(playerB, "Hanweir Garrison", 1);
        assertExileCount(playerB, "Hanweir Battlements", 1);
        assertGraveyardCount(playerB, 0);
        assertPermanentCount(playerA, "Zombie Token", 1);
    }
}
