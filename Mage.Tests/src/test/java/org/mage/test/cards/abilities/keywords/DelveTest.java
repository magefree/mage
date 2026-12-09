package org.mage.test.cards.abilities.keywords;

import mage.constants.PhaseStep;
import mage.constants.Zone;
import mage.game.ExileZone;
import org.junit.Assert;
import org.junit.Test;
import org.mage.test.player.TestPlayer;
import org.mage.test.serverside.base.CardTestPlayerBaseWithAIHelps;

/**
 * @author JayDi85
 */

public class DelveTest extends CardTestPlayerBaseWithAIHelps {

    // no simple playable tests for delve, it's same as ConvokeTest

    @Test
    public void test_PlayDelve_Manual() {
        // {4}{U}{U} creature
        // Delve (Each card you exile from your graveyard while casting this spell pays for {1}.)
        addCard(Zone.HAND, playerA, "Ethereal Forager", 1);
        addCard(Zone.BATTLEFIELD, playerA, "Island", 2);
        addCard(Zone.GRAVEYARD, playerA, "Balduvian Bears", 4); // delve pay

        // use special action to pay (need disabled auto-payment and prepared mana pool)
        disableManaAutoPayment(playerA);
        activateManaAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Add {U}", 2);
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Ethereal Forager");
        setChoice(playerA, "Blue"); // pay 1
        setChoice(playerA, "Blue"); // pay 2
        setChoice(playerA, "Exile up to");
        setChoice(playerA, "Balduvian Bears", 4); // pay 3-6 as delve

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertPermanentCount(playerA, "Ethereal Forager", 1);
    }

    @Test
    public void test_PlayDelve_AI_AutoPay() {
        // {4}{U}{U} creature
        // Delve (Each card you exile from your graveyard while casting this spell pays for {1}.)
        addCard(Zone.HAND, playerA, "Ethereal Forager", 1);
        addCard(Zone.BATTLEFIELD, playerA, "Island", 2);
        addCard(Zone.GRAVEYARD, playerA, "Balduvian Bears", 4); // delve pay

        // AI must use special actions to pay as delve
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Ethereal Forager");

        setStrictChooseMode(false); // AI must choose targets
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertPermanentCount(playerA, "Ethereal Forager", 1);
    }

    @Test
    public void test_PlayDelve_AI_FullPlay() {
        // {4}{U}{U} creature
        // Delve (Each card you exile from your graveyard while casting this spell pays for {1}.)
        addCard(Zone.HAND, playerA, "Ethereal Forager", 1);
        addCard(Zone.BATTLEFIELD, playerA, "Island", 2);
        addCard(Zone.GRAVEYARD, playerA, "Balduvian Bears", 4); // delve pay

        aiPlayPriority(1, PhaseStep.PRECOMBAT_MAIN, playerA);

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertPermanentCount(playerA, "Ethereal Forager", 1);
    }

    @Test
    public void test_CheatWithCancel() {
        // possible bug: users can start to pay delve special action with nothing (done button) and gets no mana cast
        // https://github.com/magefree/mage/issues/6937

        disableManaAutoPayment(playerA);
        removeAllCardsFromHand(playerA);

        // Delve (Each card you exile from your graveyard while casting this spell pays for {1}.)
        // Draw 3 Cards
        addCard(Zone.HAND, playerA, "Treasure Cruise", 1); // {7}{U} sorcery
        addCard(Zone.BATTLEFIELD, playerA, "Island", 1);
        addCard(Zone.GRAVEYARD, playerA, "Balduvian Bears", 7); // delve pay

        // use case:
        // 1. Use mana from land (fill mana pool)
        // 2. Use delve as special action
        // 3. Press done without real delve pay
        // 4. All generic cost will be removed and card go to stack for {U} instead {7}{U}

        activateManaAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Add {U}");
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Treasure Cruise");
        setChoice(playerA, "Exile up to"); // delve activate (special button in UI)
        setChoice(playerA, TestPlayer.CHOICE_SKIP); // devle cost with nothing (done button in UI)
        setChoice(playerA, TestPlayer.MANA_CANCEL); // mana payment cancel (cancel button in UI)
        setChoice(playerA, TestPlayer.SKIP_FAILED_COMMAND); // delete cast/activate command from queue

        // it uses bug with rollback, so test player will execute it multiple times
        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertHandCount(playerA, 1); // no resolve, so no draw cards (if rollback bug active then it shows 3 cards)
    }

    @Test
    public void test_DelveExileZone_CopiedCardPreservesSourceExileZone_Soulflayer() {
        // {4}{B}{B}
        // Delve
        // If a creature card with flying was exiled with Soulflayer's delve ability, Soulflayer has flying...
        addCard(Zone.GRAVEYARD, playerA, "Soulflayer", 1);
        addCard(Zone.GRAVEYARD, playerA, "Balduvian Bears", 4);
        addCard(Zone.BATTLEFIELD, playerA, "Swamp", 2);
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 1);
        //
        // Whenever you commit a crime, exile up to one target black card from your graveyard and copy it. You may cast the copy. If you do, you lose 2 life.
        addCard(Zone.BATTLEFIELD, playerA, "Kaervek, the Punisher");
        // {R}: Lightning Bolt deals 3 damage to any target.
        addCard(Zone.HAND, playerA, "Lightning Bolt");

        disableManaAutoPayment(playerA);
        activateManaAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Add {R}");
        activateManaAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Add {B}", 2);
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Lightning Bolt", playerB);
        setChoice(playerA, "Red"); // pay for Lightning Bolt
        addTarget(playerA, "Soulflayer"); // Kaervek trigger target
        setChoice(playerA, "Black"); // pay {B}
        setChoice(playerA, "Black"); // pay {B}
        setChoice(playerA, "Exile up to"); // delve
        setChoice(playerA, "Balduvian Bears", 4);

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertPermanentCount(playerA, "Soulflayer", 1);
        assertExileCount(playerA, "Balduvian Bears", 4);
        ExileZone sourceZone = currentGame.getExile().getExileZones().stream()
                .filter(z -> z.getName().contains("Soulflayer"))
                .findFirst()
                .orElse(null);
        Assert.assertNotNull("Delved cards for copied Soulflayer must be placed in its source exile zone", sourceZone);
        Assert.assertEquals(4, sourceZone.size());
        Assert.assertEquals(1, currentGame.getExile().getPermanentExile().size());
    }

    @Test
    public void test_DelveExileZone_UsesGlobalExileZoneForUnlinkedCard() {
        // {6}{B}
        // Delve
        addCard(Zone.HAND, playerA, "Gurmag Angler", 1);
        addCard(Zone.BATTLEFIELD, playerA, "Swamp", 1);
        //
        addCard(Zone.GRAVEYARD, playerA, "Balduvian Bears", 6);

        disableManaAutoPayment(playerA);
        activateManaAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Add {B}");
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Gurmag Angler");
        setChoice(playerA, "Black");
        setChoice(playerA, "Exile up to");
        setChoice(playerA, "Balduvian Bears", 6);

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertPermanentCount(playerA, "Gurmag Angler", 1);
        assertExileCount(playerA, "Balduvian Bears", 6);
        boolean hasNamedZone = currentGame.getExile().getExileZones().stream()
                .anyMatch(z -> z.getName().contains("Gurmag Angler"));
        Assert.assertFalse("Delved cards for Gurmag Angler must not create a dedicated source exile zone", hasNamedZone);
        Assert.assertEquals(6, currentGame.getExile().getPermanentExile().size());
    }
}
