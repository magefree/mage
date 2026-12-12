package org.mage.test.cards.damage;

import mage.constants.PhaseStep;
import mage.constants.Zone;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestPlayerBase;

import static org.mage.test.player.TestPlayer.CHOICE_SKIP;

/**
 * @author TheElk801
 */
public class ExcessDamageTest extends CardTestPlayerBase {

    private static final String spill = "Flame Spill";
    private static final String bear = "Grizzly Bears";
    private static final String envoy = "Expedition Envoy";

    //Bonded Construct can’t attack alone.
    private static final String bondedConstruct = "Bonded Construct";

    // Spend only mana produced by creatures to cast this spell.
    private static final String myrSuperion = "Myr Superion";

    private static final String jab = "Flame Jab";
    private static final String spirit = "Pestilent Spirit";
    private static final String myr = "Darksteel Myr";
    private static final String gideon = "Gideon Jura";
    private static final String leyline = "Leyline of Punishment";
    private static final String bolt = "Lightning Bolt";
    private static final String aegar = "Aegar, the Freezing Flame";

    @Test
    public void testExcessDamageRegular() {
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 3);
        addCard(Zone.BATTLEFIELD, playerA, bear);
        addCard(Zone.HAND, playerA, spill);

        setStrictChooseMode(true);
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, spill, bear);

        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertGraveyardCount(playerA, bear, 1);
        assertPermanentCount(playerA, bear, 0);
        assertLife(playerA, 20 - 2);
    }

    @Test
    public void testExcessDamageAlreadyDamaged() {
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 4);
        addCard(Zone.BATTLEFIELD, playerA, bear);
        addCard(Zone.HAND, playerA, spill);
        addCard(Zone.HAND, playerA, jab);

        setStrictChooseMode(true);
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, jab, bear);
        castSpell(1, PhaseStep.POSTCOMBAT_MAIN, playerA, spill, bear);

        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertGraveyardCount(playerA, bear, 1);
        assertPermanentCount(playerA, bear, 0);
        assertLife(playerA, 20 - 3);
    }

    @Test
    public void testExcessDamageDeathtouch() {
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 3);
        addCard(Zone.BATTLEFIELD, playerA, bear);
        addCard(Zone.BATTLEFIELD, playerA, spirit);
        addCard(Zone.HAND, playerA, spill);

        setStrictChooseMode(true);
        castSpell(1, PhaseStep.POSTCOMBAT_MAIN, playerA, spill, bear);

        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertGraveyardCount(playerA, bear, 1);
        assertPermanentCount(playerA, bear, 0);
        assertLife(playerA, 20 - 3);
    }

    @Test
    public void testExcessDamageIndestructible() {
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 3);
        addCard(Zone.BATTLEFIELD, playerA, myr);
        addCard(Zone.HAND, playerA, spill);

        setStrictChooseMode(true);
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, spill, myr);

        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertGraveyardCount(playerA, myr, 0);
        assertPermanentCount(playerA, myr, 1);
        assertLife(playerA, 20 - 3);
    }

    @Test
    public void testExcessDamagePlaneswalker() {
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 4);
        addCard(Zone.BATTLEFIELD, playerA, gideon);
        addCard(Zone.BATTLEFIELD, playerA, leyline);
        addCard(Zone.HAND, playerA, spill);
        addCard(Zone.HAND, playerA, bolt);

        setStrictChooseMode(true);
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, bolt, gideon, true);
        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "0:");

        castSpell(1, PhaseStep.POSTCOMBAT_MAIN, playerA, spill, gideon);

        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertGraveyardCount(playerA, gideon, 1);
        assertPermanentCount(playerA, gideon, 0);
        assertLife(playerA, 20 - 1);
    }

    @Test
    public void testAegarTheFreezingFlame() {
        addCard(Zone.BATTLEFIELD, playerA, "Mountain");
        addCard(Zone.BATTLEFIELD, playerA, aegar);
        addCard(Zone.HAND, playerA, bolt);
        addCard(Zone.BATTLEFIELD, playerB, bear);

        setStrictChooseMode(true);
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, bolt, bear);

        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertHandCount(playerA, 1);
        assertGraveyardCount(playerA, bolt, 1);
        assertGraveyardCount(playerB, bear, 1);
    }

    @Test
    public void testAegarTheFreezingFlameMultiDamage() {

        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 1);

        addCard(Zone.BATTLEFIELD, playerA, aegar);
        addCard(Zone.BATTLEFIELD, playerA, bear);
        addCard(Zone.BATTLEFIELD, playerA, envoy);
        addCard(Zone.BATTLEFIELD, playerA, bondedConstruct);
        addCard(Zone.HAND, playerA, bolt);

        addCard(Zone.BATTLEFIELD, playerB, myrSuperion);

        castSpell(2, PhaseStep.PRECOMBAT_MAIN, playerA, bolt, myrSuperion, true);

        attack(2, playerB, myrSuperion, playerA);
        block(2, playerA, bear, myrSuperion);
        block(2, playerA, envoy, myrSuperion);
        block(2, playerA, bondedConstruct, myrSuperion);
        setChoice(playerB, CHOICE_SKIP); // Assign default damage

        setStrictChooseMode(true);
        setStopAt(2, PhaseStep.END_TURN);
        execute();

        // Excess damage was dealt by the total of 3 blocking creatures, 2 of which each dealt more than lethal damage,
        // but Aegar's ability should only trigger once
        assertHandCount(playerA, 1);
    }

    @Test
    public void testDeathtouchExcessIsAllButOne() {
        // Deathtouch: any positive amount of damage is lethal, so all damage beyond the first point is excess.
        // Toralf deals damage equal to the excess, so 4 damage with deathtouch must redirect 3.
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 5);
        addCard(Zone.BATTLEFIELD, playerA, spirit); // instant and sorcery spells you control have deathtouch
        addCard(Zone.BATTLEFIELD, playerA, "Toralf, God of Fury");
        addCard(Zone.HAND, playerA, "Lacerate Flesh"); // 4 damage
        addCard(Zone.BATTLEFIELD, playerB, bear); // 2/2

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Lacerate Flesh", bear);
        addTarget(playerA, playerB); // Toralf's damage

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertGraveyardCount(playerB, bear, 1);
        assertLife(playerB, 20 - 3);
    }

    @Test
    public void testContestOfClawsDeathtouchDiscover() {
        // Target creature you control deals damage equal to its power to another target creature.
        // If excess damage was dealt this way, discover X, where X is that excess damage.
        // With deathtouch, Gifted Aetherborn (2/3) deals 2 and only 1 is lethal, so X = 1.
        addCard(Zone.BATTLEFIELD, playerA, "Forest", 2);
        addCard(Zone.BATTLEFIELD, playerA, "Gifted Aetherborn"); // 2/3 deathtouch
        addCard(Zone.HAND, playerA, "Contest of Claws");
        addCard(Zone.BATTLEFIELD, playerB, bear); // 2/2

        skipInitShuffling();
        addCard(Zone.LIBRARY, playerA, "Elite Vanguard"); // mv 1, on top, found by discover 1

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Contest of Claws", "Gifted Aetherborn^" + bear);
        setChoice(playerA, false); // don't cast the discovered card

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertGraveyardCount(playerB, bear, 1);
        // discover 1 happens only if excess damage was dealt (deathtouch: 1 excess),
        // so Elite Vanguard is revealed and ends up in hand
        assertHandCount(playerA, "Elite Vanguard", 1);
    }

    @Test
    public void testMagmaticGalleon() {
        String mg = "Magmatic Galleon";
        // Whenever one or more creatures your opponents control are dealt excess noncombat damage, create a Treasure token.

        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 4);
        addCard(Zone.BATTLEFIELD, playerA, mg);
        addCard(Zone.HAND, playerA, "Storm's Wrath"); // 4 damage to each creature and each planeswalker
        addCard(Zone.BATTLEFIELD, playerB, bear, 2);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Storm's Wrath");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertPermanentCount(playerA, "Treasure Token", 1);
        assertGraveyardCount(playerB, bear, 2);
    }

}
