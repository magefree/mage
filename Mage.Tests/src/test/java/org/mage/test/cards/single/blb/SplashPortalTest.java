package org.mage.test.cards.single.blb;

import mage.constants.PhaseStep;
import mage.constants.Zone;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestPlayerBase;

/**
 * @author jimga150, JayDi85
 */
public class SplashPortalTest extends CardTestPlayerBase {

    /**
     * {@link mage.cards.s.SplashPortal Splash Portal} {U}
     * Sorcery
     * Exile target creature you control, then return it to the battlefield under its owner's control.
     * If that creature is a Bird, Frog, Otter, or Rat, draw a card.
     */
    private static final String splashPortal = "Splash Portal";

    @Test
    public void test_ExileOtterNonOtter() {

        addCard(Zone.BATTLEFIELD, playerA, "Island", 2);
        addCard(Zone.BATTLEFIELD, playerA, "Memnite");
        // When Alania's Pathmaker enters, exile the top card of your library. Until the end of your next turn, you may play that card.
        addCard(Zone.BATTLEFIELD, playerA, "Alania's Pathmaker");
        addCard(Zone.HAND, playerA, splashPortal, 2);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, splashPortal, true);
        addTarget(playerA, "Memnite");

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, splashPortal, true);
        addTarget(playerA, "Alania's Pathmaker");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertHandCount(playerA, 1);
    }

    @Test
    public void test_ModalDoubleFacedReturningAsBird_DrawsCard() {
        // Splash Portal ruling:
        // In the case where the exiled permanent returns with different creature types than it had when it
        // left the battlefield (for example, if the target creature was copying something else when Splash
        // Portal began to resolve), Splash Portal will check its creature types as it exists after
        // returning to the battlefield. If it’s a Bird, Frog, Otter, or Rat at that point, you’ll draw a
        // card.
        // (2024-07-26)

        // Exile target creature you control, then return it to the battlefield under its owner's control.
        // If that creature is a Bird, Frog, Otter, or Rat, draw a card.
        addCard(Zone.HAND, playerA, splashPortal); // {U}
        addCard(Zone.BATTLEFIELD, playerA, "Island", 1);
        //
        // Modal double-faced creature (front: Shaile, Dean of Radiance 1/1 Bird; back: Embrose, Dean of Shadow 4/4 Human)
        addCard(Zone.HAND, playerA, "Shaile, Dean of Radiance"); // cast back face Embrose {2}{B}{B}
        addCard(Zone.BATTLEFIELD, playerA, "Swamp", 4);

        activateManaAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Add {B}", 4);
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Embrose, Dean of Shadow");
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, splashPortal, "Embrose, Dean of Shadow");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        assertPermanentCount(playerA, "Shaile, Dean of Radiance", 1);
        assertHandCount(playerA, 1);
    }

    @Test
    public void test_ModalDoubleFacedReturningAsNonBird_DoesNotDraw() {
        // Splash Portal ruling:
        // In the case where the exiled permanent returns with different creature types than it had when it
        // left the battlefield (for example, if the target creature was copying something else when Splash
        // Portal began to resolve), Splash Portal will check its creature types as it exists after
        // returning to the battlefield. If it’s a Bird, Frog, Otter, or Rat at that point, you’ll draw a
        // card.
        // (2024-07-26)

        // Exile target creature you control, then return it to the battlefield under its owner's control.
        // If that creature is a Bird, Frog, Otter, or Rat, draw a card.
        addCard(Zone.HAND, playerA, splashPortal); // {U}
        addCard(Zone.BATTLEFIELD, playerA, "Island", 1);
        //
        // Modal double-faced creature (front: Alrund, God of the Cosmos 1/1 God; back: Hakka, Whispering Raven 2/3 Bird)
        addCard(Zone.HAND, playerA, "Alrund, God of the Cosmos"); // cast back face Hakka {1}{U}
        addCard(Zone.BATTLEFIELD, playerA, "Island", 2);

        activateManaAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Add {U}", 2);
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Hakka, Whispering Raven");
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, splashPortal, "Hakka, Whispering Raven");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        assertPermanentCount(playerA, "Alrund, God of the Cosmos", 1);
        assertHandCount(playerA, 0);
    }

    @Test
    public void test_MutatedBirdOnNonBird_DrawsCard() {
        // Splash Portal ruling:
        // In the case where the exiled permanent returns with different creature types than it had when it
        // left the battlefield (for example, if the target creature was copying something else when Splash
        // Portal began to resolve), Splash Portal will check its creature types as it exists after
        // returning to the battlefield. If it’s a Bird, Frog, Otter, or Rat at that point, you’ll draw a
        // card.
        // (2024-07-26)

        // Exile target creature you control, then return it to the battlefield under its owner's control.
        // If that creature is a Bird, Frog, Otter, or Rat, draw a card.
        addCard(Zone.HAND, playerA, splashPortal); // {U}
        addCard(Zone.BATTLEFIELD, playerA, "Island", 1);
        //
        // Mutate {2}{W}
        addCard(Zone.HAND, playerA, "Vulpikeet"); // Fox Bird 2/3, Mutate {2}{W}
        addCard(Zone.BATTLEFIELD, playerA, "Plains", 3);
        //
        addCard(Zone.BATTLEFIELD, playerA, "Memnite"); // Construct 1/1

        activateManaAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Add {W}", 3);
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Vulpikeet using Mutate", "Memnite");
        setChoice(playerA, false); // put Vulpikeet on top
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, splashPortal, "Vulpikeet");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        assertPermanentCount(playerA, "Vulpikeet", 1);
        assertPermanentCount(playerA, "Memnite", 1);
        assertHandCount(playerA, 1);
    }

    @Test
    public void test_BirdToken_DoesNotDraw() {
        // Splash Portal ruling:
        // If a token is exiled this way, it will cease to exist and won’t return to the battlefield. You
        // won’t draw a card even if it was a Bird, Frog, Otter, or Rat.
        // (2024-07-26)

        // Exile target creature you control, then return it to the battlefield under its owner's control.
        // If that creature is a Bird, Frog, Otter, or Rat, draw a card.
        addCard(Zone.HAND, playerA, splashPortal); // {U}
        addCard(Zone.BATTLEFIELD, playerA, "Island", 1);
        //
        // Create two 1/1 white Bird creature tokens with flying.
        addCard(Zone.HAND, playerA, "Battle Screech"); // {2}{W}{W}
        addCard(Zone.BATTLEFIELD, playerA, "Plains", 4);

        activateManaAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Add {W}", 4);
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Battle Screech");
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, splashPortal, "Bird Token");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        assertPermanentCount(playerA, "Bird Token", 1);
        assertHandCount(playerA, 0);
    }
}
