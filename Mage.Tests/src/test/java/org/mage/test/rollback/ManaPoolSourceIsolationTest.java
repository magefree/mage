package org.mage.test.rollback;

import mage.MageObject;
import mage.constants.EmptyNames;
import mage.constants.PhaseStep;
import mage.constants.Zone;
import mage.game.GameState;
import mage.game.permanent.Permanent;
import mage.players.ManaPoolItem;
import org.junit.Assert;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestPlayerBase;

import java.util.List;

/**
 * Verifies that floating mana retains an isolated snapshot of its source object
 * across source changes and GameState copies.
 *
 * @author JayDi85
 */
public class ManaPoolSourceIsolationTest extends CardTestPlayerBase {

    @Test
    public void test_FaceDownCreatureTurnedFaceUp_StillPaysForMyrSuperion() {
        // {T}: Add {C}.
        // Morph {2}
        addCard(Zone.HAND, playerA, "Zoetic Cavern");
        // Creatures you control have "{T}: Add one mana of any color."
        addCard(Zone.BATTLEFIELD, playerA, "Cryptolith Rite");
        // {T}: Add {G}.
        addCard(Zone.BATTLEFIELD, playerA, "Llanowar Elves");
        // Spend only mana produced by creatures to cast this spell.
        addCard(Zone.HAND, playerA, "Myr Superion"); // {2}
        // Target creature gets +1/+0 until end of turn. Draw a card.
        addCard(Zone.HAND, playerA, "Defiant Strike"); // {W}
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 3);
        addCard(Zone.BATTLEFIELD, playerA, "Plains", 1);

        // Turn target face-down creature an opponent controls face up.
        addCard(Zone.HAND, playerB, "Break Open"); // {1}{R}
        addCard(Zone.BATTLEFIELD, playerB, "Mountain", 2);

        // Turn 1: cast Zoetic Cavern face down as a 2/2 creature
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Zoetic Cavern using Morph");

        // Turn 3: float {G}{G} from two creatures (Llanowar Elves and face-down Zoetic Cavern),
        // then opponent turns Zoetic Cavern face up (becoming a non-creature land) while Defiant Strike is on stack.
        // The floating {G} was produced by a creature, so Myr Superion must still be castable.
        activateManaAbility(3, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Add {G}");
        activateManaAbility(3, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Add one mana of any color");
        setChoice(playerA, "Green");
        castSpell(3, PhaseStep.PRECOMBAT_MAIN, playerA, "Defiant Strike", "Llanowar Elves");
        castSpell(3, PhaseStep.PRECOMBAT_MAIN, playerB, "Break Open", EmptyNames.FACE_DOWN_CREATURE.getTestCommand());
        waitStackResolved(3, PhaseStep.PRECOMBAT_MAIN);
        castSpell(3, PhaseStep.PRECOMBAT_MAIN, playerA, "Myr Superion");

        setStrictChooseMode(true);
        setStopAt(3, PhaseStep.BEGIN_COMBAT);
        execute();

        assertPermanentCount(playerA, "Zoetic Cavern", 1);
        assertPermanentCount(playerA, "Myr Superion", 1);
    }

    @Test
    public void test_CopyState_ManaPoolSourceIsolatedFromLivePermanent() {
        // {T}: Add {G}.
        addCard(Zone.BATTLEFIELD, playerA, "Llanowar Elves");

        activateManaAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Add {G}");
        runCode("floating mana source must be an isolated snapshot, not the live permanent or shared across copies",
                1, PhaseStep.PRECOMBAT_MAIN, playerA, (info, player, game) -> {
                    Permanent liveElves = game.getBattlefield().getAllActivePermanents(playerA.getId()).stream()
                            .filter(p -> p.getName().equals("Llanowar Elves"))
                            .findFirst().orElse(null);
                    Assert.assertNotNull(liveElves);

                    List<ManaPoolItem> liveItems = game.getPlayer(playerA.getId()).getManaPool().getManaItems();
                    Assert.assertEquals(1, liveItems.size());
                    MageObject liveSource = liveItems.get(0).getSourceObject();
                    Assert.assertNotNull(liveSource);
                    Assert.assertNotSame("ManaPoolItem must not hold a direct reference to the live permanent",
                            liveElves, liveSource);

                    GameState copyState = game.getState().copy();
                    List<ManaPoolItem> copyItems = copyState.getPlayer(playerA.getId()).getManaPool().getManaItems();
                    Assert.assertEquals(1, copyItems.size());
                    MageObject copySource = copyItems.get(0).getSourceObject();
                    Assert.assertNotNull(copySource);
                    Assert.assertNotSame("copied ManaPoolItem must not share sourceObject with live state",
                            liveSource, copySource);
                });

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();
    }
}
