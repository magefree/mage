package org.mage.test.cards.rules;

import mage.constants.EmptyNames;
import mage.constants.PhaseStep;
import mage.constants.Zone;
import org.junit.Test;
import org.mage.test.player.TestPlayer;
import org.mage.test.serverside.base.CardTestPlayerBase;

/**
 * 603.10a
 * Some zone-change triggers look back in time. These are leaves-the-battlefield abilities, abilities that
 * trigger when a player sacrifices a permanent, abilities that trigger when a card leaves a graveyard, and
 * abilities that trigger when an object that all players can see is put into a hand or library.
 * <p>
 * 708.2.
 * Face-down spells and face-down permanents have no characteristics other than those listed by the ability
 * or rules that allowed the spell or permanent to be face down. Any listed characteristics are the copiable
 * values of that object’s characteristics. (See rule 613, “Interaction of Continuous Effects,” and rule
 * 707, “Copying Objects.”)
 *
 * @author JayDi85
 */
public class SacrificeSourceTriggeredAbilityTest extends CardTestPlayerBase {

    @Test
    public void test_SacrificedFaceDown_CarrotCake() {
        // When this artifact enters and when you sacrifice it, create a 1/1 white Rabbit creature token and scry 1.
        addCard(Zone.HAND, playerA, "Carrot Cake");
        //
        // {T}: Manifest a card from your hand.
        addCard(Zone.BATTLEFIELD, playerA, "Scroll of Fate");
        // {1}, Sacrifice a permanent: You gain 1 life.
        addCard(Zone.BATTLEFIELD, playerA, "Claws of Gix");
        addCard(Zone.BATTLEFIELD, playerA, "Wastes", 1);

        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Manifest");
        addTarget(playerA, "Carrot Cake");
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);

        activateAbility(1, PhaseStep.POSTCOMBAT_MAIN, playerA, "{1}, Sacrifice a permanent");
        setChoice(playerA, EmptyNames.FACE_DOWN_CREATURE.getTestCommand()); // sacrifice face-down Carrot Cake

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertGraveyardCount(playerA, "Carrot Cake", 1);
        assertPermanentCount(playerA, "Rabbit Token", 0);
    }

    @Test
    public void test_SacrificedUnderRestInPeace_CarrotCake() {
        // When this artifact enters and when you sacrifice it, create a 1/1 white Rabbit creature token and scry 1.
        addCard(Zone.BATTLEFIELD, playerA, "Carrot Cake");
        //
        // If a card or token would be put into a graveyard from anywhere, exile it instead.
        addCard(Zone.BATTLEFIELD, playerA, "Rest in Peace");
        // {1}, Sacrifice a permanent: You gain 1 life.
        addCard(Zone.BATTLEFIELD, playerA, "Claws of Gix");
        addCard(Zone.BATTLEFIELD, playerA, "Wastes", 1);

        activateAbility(1, PhaseStep.POSTCOMBAT_MAIN, playerA, "{1}, Sacrifice a permanent");
        setChoice(playerA, "Carrot Cake"); // sacrifice cost -> exiled by Rest in Peace
        addTarget(playerA, TestPlayer.TARGET_SKIP); // scry 1 -> keep on top

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertExileCount(playerA, "Carrot Cake", 1);
        assertPermanentCount(playerA, "Rabbit Token", 1);
    }

    @Test
    public void test_SacrificedWithoutAbilities_DaemogothWoeEater() {
        // When you sacrifice this creature, each opponent discards a card, you draw a card, and you gain 2 life.
        addCard(Zone.BATTLEFIELD, playerA, "Daemogoth Woe-Eater"); // 7/6
        //
        // Creatures lose all abilities.
        addCard(Zone.BATTLEFIELD, playerA, "Dress Down");
        // {1}, Sacrifice a permanent: You gain 1 life.
        addCard(Zone.BATTLEFIELD, playerA, "Claws of Gix");
        addCard(Zone.BATTLEFIELD, playerA, "Wastes", 1);
        addCard(Zone.HAND, playerB, "Plains"); // must NOT be discarded

        activateAbility(1, PhaseStep.POSTCOMBAT_MAIN, playerA, "{1}, Sacrifice a permanent");
        setChoice(playerA, "Daemogoth Woe-Eater"); // sacrificed while having no abilities

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        assertGraveyardCount(playerA, "Daemogoth Woe-Eater", 1);
        assertHandCount(playerB, 1); // Plains not discarded
        assertHandCount(playerA, 0); // did not draw
        assertLife(playerA, 20 + 1); // only Claws of Gix life gain, no +2 from Daemogoth
    }
}
