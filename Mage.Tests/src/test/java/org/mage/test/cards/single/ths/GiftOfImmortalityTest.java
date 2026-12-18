package org.mage.test.cards.single.ths;

import mage.constants.PhaseStep;
import mage.constants.Zone;
import mage.game.permanent.Permanent;
import org.junit.Assert;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestPlayerBase;

/**
 * @author JayDi85
 */
public class GiftOfImmortalityTest extends CardTestPlayerBase {

    @Test
    public void test_ReturnCreatureAndAuraOnDies() {
        // Enchant creature
        // When enchanted creature dies, return that card to the battlefield under its owner's control.
        // Return this card to the battlefield attached to that creature at the beginning of the next end step.
        addCard(Zone.HAND, playerA, "Gift of Immortality"); // {2}{W}
        addCard(Zone.BATTLEFIELD, playerA, "Plains", 3);
        //
        addCard(Zone.BATTLEFIELD, playerA, "Grizzly Bears"); // 2/2
        // Destroy target creature.
        addCard(Zone.HAND, playerB, "Murder"); // {1}{B}{B}
        addCard(Zone.BATTLEFIELD, playerB, "Swamp", 3);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Gift of Immortality", "Grizzly Bears");

        castSpell(1, PhaseStep.BEGIN_COMBAT, playerB, "Murder", "Grizzly Bears");

        checkPermanentCount("Grizzly Bears returned immediately", 1, PhaseStep.POSTCOMBAT_MAIN, playerA, "Grizzly Bears", 1);
        checkGraveyardCount("Gift of Immortality waits in graveyard until end step", 1, PhaseStep.POSTCOMBAT_MAIN, playerA, "Gift of Immortality", 1);

        setStrictChooseMode(true);
        setStopAt(2, PhaseStep.UPKEEP);
        execute();

        assertPermanentCount(playerA, "Grizzly Bears", 1);
        assertPermanentCount(playerA, "Gift of Immortality", 1);
        Permanent bears = getPermanent("Grizzly Bears", playerA.getId());
        Permanent gift = getPermanent("Gift of Immortality", playerA.getId());
        Assert.assertEquals(bears.getId(), gift.getAttachedTo());
    }

    @Test
    public void test_ReturnCreatureAndAuraTwice_Sacrifice() {
        // Enchant creature
        // When enchanted creature dies, return that card to the battlefield under its owner's control.
        // Return this card to the battlefield attached to that creature at the beginning of the next end step.
        addCard(Zone.HAND, playerA, "Gift of Immortality"); // {2}{W}
        addCard(Zone.BATTLEFIELD, playerA, "Plains", 3);
        //
        // Sacrifice this creature: Search your library for a basic land card, put that card onto the battlefield tapped, then shuffle.
        addCard(Zone.BATTLEFIELD, playerA, "Sakura-Tribe Elder");
        addCard(Zone.LIBRARY, playerA, "Forest", 3); // 2 searched + 1 buffer for turn 3 draw step after shuffle

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Gift of Immortality", "Sakura-Tribe Elder");
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);

        // First sacrifice on turn 1
        activateAbility(1, PhaseStep.POSTCOMBAT_MAIN, playerA, "Sacrifice");
        addTarget(playerA, "Forest");

        // Second sacrifice on turn 3 after Gift of Immortality returned and attached at turn 1 end step
        activateAbility(3, PhaseStep.PRECOMBAT_MAIN, playerA, "Sacrifice");
        addTarget(playerA, "Forest");

        setStrictChooseMode(true);
        setStopAt(4, PhaseStep.UPKEEP);
        execute();

        assertPermanentCount(playerA, "Sakura-Tribe Elder", 1);
        assertPermanentCount(playerA, "Gift of Immortality", 1);
        assertPermanentCount(playerA, "Forest", 2);
        Permanent elder = getPermanent("Sakura-Tribe Elder", playerA.getId());
        Permanent gift = getPermanent("Gift of Immortality", playerA.getId());
        Assert.assertEquals(elder.getId(), gift.getAttachedTo());
    }

    @Test
    public void test_TokenDies_NeitherReturns() {
        // Gift of Immortality ruling:
        // If the enchanted creature is a token, neither it nor Gift of Immortality will return to the battlefield.
        // (2013-09-15)
        //
        // Enchant creature
        // When enchanted creature dies, return that card to the battlefield under its owner's control.
        // Return this card to the battlefield attached to that creature at the beginning of the next end step.
        addCard(Zone.HAND, playerA, "Gift of Immortality"); // {2}{W}
        addCard(Zone.BATTLEFIELD, playerA, "Plains", 3);
        // Create two 1/1 white Soldier creature tokens.
        addCard(Zone.HAND, playerA, "Raise the Alarm"); // {1}{W}
        addCard(Zone.BATTLEFIELD, playerA, "Plains", 2);
        //
        // Destroy target creature.
        addCard(Zone.HAND, playerB, "Murder"); // {1}{B}{B}
        addCard(Zone.BATTLEFIELD, playerB, "Swamp", 3);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Raise the Alarm");
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Gift of Immortality", "Soldier Token");

        castSpell(1, PhaseStep.POSTCOMBAT_MAIN, playerB, "Murder", "Soldier Token");

        setStrictChooseMode(true);
        setStopAt(2, PhaseStep.UPKEEP);
        execute();

        assertPermanentCount(playerA, "Soldier Token", 2 - 1);
        assertPermanentCount(playerA, "Gift of Immortality", 0);
        assertGraveyardCount(playerA, "Gift of Immortality", 1);
    }

    @Test
    public void test_ReturnedCreatureDiesAgainBeforeEndStep_AuraStaysInGraveyard() {
        // Gift of Immortality ruling:
        // If the creature is no longer on the battlefield at the beginning of the next end step after it's returned
        // to the battlefield, Gift of Immortality will remain in its owner's graveyard.
        // (2013-09-15)
        //
        // Enchant creature
        // When enchanted creature dies, return that card to the battlefield under its owner's control.
        // Return this card to the battlefield attached to that creature at the beginning of the next end step.
        addCard(Zone.HAND, playerA, "Gift of Immortality"); // {2}{W}
        addCard(Zone.BATTLEFIELD, playerA, "Plains", 3);
        //
        addCard(Zone.BATTLEFIELD, playerA, "Grizzly Bears"); // 2/2
        // Destroy target creature.
        addCard(Zone.HAND, playerB, "Murder", 2); // {1}{B}{B} each
        addCard(Zone.BATTLEFIELD, playerB, "Swamp", 6);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Gift of Immortality", "Grizzly Bears");

        // Kill Grizzly Bears once (it returns immediately)
        castSpell(1, PhaseStep.BEGIN_COMBAT, playerB, "Murder", "Grizzly Bears");

        // Kill the returned Grizzly Bears again before end step
        castSpell(1, PhaseStep.POSTCOMBAT_MAIN, playerB, "Murder", "Grizzly Bears");

        setStrictChooseMode(true);
        setStopAt(2, PhaseStep.UPKEEP);
        execute();

        assertPermanentCount(playerA, "Grizzly Bears", 0);
        assertGraveyardCount(playerA, "Grizzly Bears", 1);
        assertPermanentCount(playerA, "Gift of Immortality", 0);
        assertGraveyardCount(playerA, "Gift of Immortality", 1);
    }

    @Test
    public void test_MutatedCreatureDies_BothCardsReturn() {
        // Enchant creature
        // When enchanted creature dies, return that card to the battlefield under its owner's control.
        // Return this card to the battlefield attached to that creature at the beginning of the next end step.
        addCard(Zone.HAND, playerA, "Gift of Immortality"); // {2}{W}
        addCard(Zone.BATTLEFIELD, playerA, "Plains", 3);
        //
        addCard(Zone.BATTLEFIELD, playerA, "Grizzly Bears"); // 2/2
        // Mutate {1}{U}
        addCard(Zone.HAND, playerA, "Sea-Dasher Octopus"); // {1}{U} mutate
        addCard(Zone.BATTLEFIELD, playerA, "Island", 2);
        //
        // Destroy target creature.
        addCard(Zone.HAND, playerB, "Murder"); // {1}{B}{B}
        addCard(Zone.BATTLEFIELD, playerB, "Swamp", 3);

        activateManaAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Add {U}", 2);
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Sea-Dasher Octopus using Mutate", "Grizzly Bears");
        setChoice(playerA, false); // put on top
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Gift of Immortality", "Sea-Dasher Octopus");

        castSpell(1, PhaseStep.POSTCOMBAT_MAIN, playerB, "Murder", "Sea-Dasher Octopus");

        setStrictChooseMode(true);
        setStopAt(2, PhaseStep.UPKEEP);
        execute();

        assertPermanentCount(playerA, "Sea-Dasher Octopus", 1);
        assertPermanentCount(playerA, "Grizzly Bears", 1);
        assertGraveyardCount(playerA, 0);
        assertPermanentCount(playerA, "Gift of Immortality", 1);
        Permanent gift = getPermanent("Gift of Immortality", playerA.getId());
        Assert.assertNotNull("Gift of Immortality must attach to one of the returned creatures", gift.getAttachedTo());
        // TODO: CR 303.4d - verify controller choice when multiple legal permanents return
    }

    @Test
    public void test_MeldedCreatureDies_BothHalvesReturnAndAuraAttachesToCreature() {
        // Enchant creature
        // When enchanted creature dies, return that card to the battlefield under its owner's control.
        // Return this card to the battlefield attached to that creature at the beginning of the next end step.
        addCard(Zone.HAND, playerA, "Gift of Immortality"); // {2}{W}
        addCard(Zone.BATTLEFIELD, playerA, "Plains", 3);
        //
        // {3}{R}{R}, {T}: If you both own and control this land and a creature named Hanweir Garrison,
        // exile them, then meld them into Hanweir, the Writhing Township.
        addCard(Zone.BATTLEFIELD, playerA, "Hanweir Battlements");
        // (Melds with Hanweir Battlements.)
        addCard(Zone.BATTLEFIELD, playerA, "Hanweir Garrison");
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 5);
        //
        // Destroy target creature.
        addCard(Zone.HAND, playerB, "Murder"); // {1}{B}{B}
        addCard(Zone.BATTLEFIELD, playerB, "Swamp", 3);

        activateManaAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Add {R}", 5);
        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{3}{R}{R}");
        setChoice(playerA, "Hanweir Garrison"); // choose permanent to meld with

        castSpell(3, PhaseStep.PRECOMBAT_MAIN, playerA, "Gift of Immortality", "Hanweir, the Writhing Township");

        castSpell(3, PhaseStep.POSTCOMBAT_MAIN, playerB, "Murder", "Hanweir, the Writhing Township");
        setChoice(playerA, "Hanweir Garrison"); // order melded halves put into graveyard

        setStrictChooseMode(true);
        setStopAt(4, PhaseStep.UPKEEP);
        execute();

        assertPermanentCount(playerA, "Hanweir, the Writhing Township", 0);
        assertPermanentCount(playerA, "Hanweir Garrison", 1);
        assertPermanentCount(playerA, "Hanweir Battlements", 1);
        assertPermanentCount(playerA, "Gift of Immortality", 1);
        assertGraveyardCount(playerA, 0);

        Permanent garrison = getPermanent("Hanweir Garrison", playerA.getId());
        Permanent gift = getPermanent("Gift of Immortality", playerA.getId());
        Assert.assertEquals(garrison.getId(), gift.getAttachedTo());
    }

    @Test
    public void test_AuraLeavesAndReentersGraveyardBeforeEndStep_DoesNotReturn() {
        // Enchant creature
        // When enchanted creature dies, return that card to the battlefield under its owner's control.
        // Return this card to the battlefield attached to that creature at the beginning of the next end step.
        addCard(Zone.HAND, playerA, "Gift of Immortality"); // {2}{W}
        addCard(Zone.BATTLEFIELD, playerA, "Plains", 3);
        //
        addCard(Zone.BATTLEFIELD, playerA, "Grizzly Bears"); // 2/2
        // Return target card from your graveyard to your hand.
        addCard(Zone.HAND, playerA, "Regrowth"); // {1}{G}
        addCard(Zone.BATTLEFIELD, playerA, "Forest", 2);
        // Discard your hand.
        addCard(Zone.HAND, playerA, "One with Nothing"); // {B}
        addCard(Zone.BATTLEFIELD, playerA, "Swamp", 1);
        //
        // Destroy target creature.
        addCard(Zone.HAND, playerB, "Murder"); // {1}{B}{B}
        addCard(Zone.BATTLEFIELD, playerB, "Swamp", 3);

        activateManaAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Add {W}", 3);
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Gift of Immortality", "Grizzly Bears");

        castSpell(1, PhaseStep.BEGIN_COMBAT, playerB, "Murder", "Grizzly Bears");

        // Move Gift of Immortality out of graveyard and back into graveyard before end step (new object per CR 400.7)
        activateManaAbility(1, PhaseStep.POSTCOMBAT_MAIN, playerA, "{T}: Add {G}", 2);
        castSpell(1, PhaseStep.POSTCOMBAT_MAIN, playerA, "Regrowth", "Gift of Immortality");
        waitStackResolved(1, PhaseStep.POSTCOMBAT_MAIN);

        castSpell(1, PhaseStep.POSTCOMBAT_MAIN, playerA, "One with Nothing");

        setStrictChooseMode(true);
        setStopAt(2, PhaseStep.UPKEEP);
        execute();

        assertPermanentCount(playerA, "Grizzly Bears", 1);
        assertPermanentCount(playerA, "Gift of Immortality", 0);
        assertGraveyardCount(playerA, "Gift of Immortality", 1);
    }

    @Test
    public void test_BothCreatureAndAuraDestroyedSimultaneously_BothReturn() {
        // Enchant creature
        // When enchanted creature dies, return that card to the battlefield under its owner's control.
        // Return this card to the battlefield attached to that creature at the beginning of the next end step.
        addCard(Zone.HAND, playerA, "Gift of Immortality"); // {2}{W}
        addCard(Zone.BATTLEFIELD, playerA, "Plains", 3);
        //
        addCard(Zone.BATTLEFIELD, playerA, "Grizzly Bears"); // 2/2
        // Destroy all nonland permanents.
        addCard(Zone.HAND, playerB, "Planar Cleansing"); // {3}{W}{W}{W}
        addCard(Zone.BATTLEFIELD, playerB, "Plains", 6);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Gift of Immortality", "Grizzly Bears");

        castSpell(2, PhaseStep.PRECOMBAT_MAIN, playerB, "Planar Cleansing");

        setStrictChooseMode(true);
        setStopAt(3, PhaseStep.UPKEEP);
        execute();

        assertPermanentCount(playerA, "Grizzly Bears", 1);
        assertPermanentCount(playerA, "Gift of Immortality", 1);
        Permanent bears = getPermanent("Grizzly Bears", playerA.getId());
        Permanent gift = getPermanent("Gift of Immortality", playerA.getId());
        Assert.assertEquals(bears.getId(), gift.getAttachedTo());
    }
}
