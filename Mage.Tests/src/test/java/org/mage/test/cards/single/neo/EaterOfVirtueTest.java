package org.mage.test.cards.single.neo;

import mage.abilities.keyword.FlyingAbility;
import mage.abilities.keyword.HasteAbility;
import mage.abilities.keyword.HexproofFromBlackAbility;
import mage.abilities.keyword.LifelinkAbility;
import mage.constants.PhaseStep;
import mage.constants.Zone;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestPlayerBase;

import java.util.Arrays;


public class EaterOfVirtueTest extends CardTestPlayerBase {

    /*
    Eater of Virtue
    {1}
    Legendary Artifact — Equipment

    Whenever equipped creature dies, exile it.

    Equipped creature gets +2/+0.

    As long as a card exiled with Eater of Virtue has flying, equipped creature has flying.
    The same is true for first strike, double strike, deathtouch, haste, hexproof, indestructible, lifelink, menace, protection, reach, trample, and vigilance.

    Equip {1}
     */
    public static final String eaterOfVirtue = "Eater of Virtue";

    @Test
    public void testEaterOfVirtue() {
        setStrictChooseMode(true);

        addCard(Zone.BATTLEFIELD, playerA, eaterOfVirtue);
        addCard(Zone.BATTLEFIELD, playerA, "Island", 5);
        addCard(Zone.BATTLEFIELD, playerA, "Adult Gold Dragon"); // Flying, Lifelink, Haste
        addCard(Zone.BATTLEFIELD, playerA, "Balduvian Bears");
        addCard(Zone.HAND, playerB, "Doom Blade");
        addCard(Zone.BATTLEFIELD, playerB, "Swamp", 2);

        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Equip", "Adult Gold Dragon");
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN, 1);
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerB, "Doom Blade", "Adult Gold Dragon");
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN, 1);
        activateAbility(1, PhaseStep.POSTCOMBAT_MAIN, playerA, "Equip", "Balduvian Bears");

        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertAbilities(playerA, "Balduvian Bears", Arrays.asList(FlyingAbility.getInstance(), LifelinkAbility.getInstance(), HasteAbility.getInstance()));
    }

    /**
     * Per the rulings: "hexproof from" is granted like hexproof; the creature is exiled even if
     * Eater dies at the same time; and a returned Eater is a new object, so it grants nothing
     * from cards it exiled before.
     */
    @Test
    public void testHexproofFromSimultaneousDeathAndNewObject() {
        addCard(Zone.BATTLEFIELD, playerA, "Plains", 12);
        addCard(Zone.BATTLEFIELD, playerA, "Garruk's Harbinger"); // 4/3, hexproof from black
        addCard(Zone.BATTLEFIELD, playerA, "Grizzly Bears");
        // Added after the Bears so that the wrath destroys the Bears first. Whether the trigger
        // sees an attachment that moved first is DiesAttachedTriggeredAbility's concern, not Eater's.
        addCard(Zone.BATTLEFIELD, playerA, eaterOfVirtue);
        addCard(Zone.HAND, playerA, "Akroma's Vengeance"); // destroy all artifacts, creatures and enchantments
        addCard(Zone.HAND, playerA, "Argivian Find"); // return an artifact card from your graveyard to hand
        addCard(Zone.HAND, playerA, "Savannah Lions");
        addCard(Zone.BATTLEFIELD, playerB, "Mountain");
        addCard(Zone.HAND, playerB, "Lightning Bolt");

        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Equip", "Garruk's Harbinger");
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerB, "Lightning Bolt", "Garruk's Harbinger");

        activateAbility(1, PhaseStep.POSTCOMBAT_MAIN, playerA, "Equip", "Grizzly Bears");
        waitStackResolved(1, PhaseStep.POSTCOMBAT_MAIN);
        checkAbility("hexproof from black granted", 1, PhaseStep.POSTCOMBAT_MAIN, playerA, "Grizzly Bears", HexproofFromBlackAbility.class, true);

        // Eater and the Bears die together.
        castSpell(1, PhaseStep.POSTCOMBAT_MAIN, playerA, "Akroma's Vengeance");

        castSpell(3, PhaseStep.PRECOMBAT_MAIN, playerA, "Argivian Find", eaterOfVirtue);
        waitStackResolved(3, PhaseStep.PRECOMBAT_MAIN);
        castSpell(3, PhaseStep.PRECOMBAT_MAIN, playerA, eaterOfVirtue);
        waitStackResolved(3, PhaseStep.PRECOMBAT_MAIN);
        castSpell(3, PhaseStep.PRECOMBAT_MAIN, playerA, "Savannah Lions");
        waitStackResolved(3, PhaseStep.PRECOMBAT_MAIN);
        activateAbility(3, PhaseStep.PRECOMBAT_MAIN, playerA, "Equip", "Savannah Lions");

        setStrictChooseMode(true);
        setStopAt(3, PhaseStep.END_TURN);
        execute();

        assertExileCount(playerA, "Garruk's Harbinger", 1);
        assertExileCount(playerA, "Grizzly Bears", 1);
        assertPowerToughness(playerA, "Savannah Lions", 2 + 2, 1);
        assertAbility(playerA, "Savannah Lions", HexproofFromBlackAbility.getInstance(), false);
    }
}
