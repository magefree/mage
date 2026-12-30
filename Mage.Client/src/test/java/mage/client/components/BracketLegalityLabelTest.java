package mage.client.components;

import mage.cards.CardImpl;
import mage.cards.decks.Deck;
import mage.client.ClientGuiTestBase;
import mage.client.deckeditor.DeckLegalityPanel;
import org.junit.Assert;
import org.junit.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/**
 * Tests Commander Bracket validation and tooltip stats in BracketLegalityLabel and DeckLegalityPanel.
 *
 * @author JayDi85
 */
public class BracketLegalityLabelTest extends ClientGuiTestBase {

    private static final class TestCard extends CardImpl {

        private final List<String> customRules;

        private TestCard(String name, String... rules) {
            super(null, name);
            this.setExpansionSetCode("TST");
            this.customRules = Arrays.asList(rules);
        }

        private TestCard(TestCard card) {
            super(card);
            this.customRules = new ArrayList<>(card.customRules);
        }

        @Override
        public List<String> getRules() {
            return this.customRules;
        }

        @Override
        public TestCard copy() {
            return new TestCard(this);
        }
    }

    private static Deck createDeck(String... cardNames) {
        Deck deck = new Deck();
        for (String cardName : cardNames) {
            deck.getCards().add(new TestCard(cardName));
        }
        return deck;
    }

    private static BracketLegalityLabel createLabel(int bracketLevel) {
        return new BracketLegalityLabel("Bracket " + bracketLevel, "B" + bracketLevel, bracketLevel);
    }

    @Test
    public void test_EmptyDeck_ValidInAllBrackets() throws Exception {
        Deck deck = createDeck();
        onSwing(() -> {
            for (int level = 1; level <= 5; level++) {
                BracketLegalityLabel label = createLabel(level);
                label.validateDeck(deck);

                Assert.assertEquals("Bracket " + level + " should be legal for empty deck",
                        LegalityLabel.COLOR_LEGAL, label.getBackground());
                Assert.assertTrue("Bracket " + level + " should have no bad cards",
                        label.selectCards().isEmpty());
                Assert.assertTrue("Bracket " + level + " tooltip should show Fast-Mana Game Changers group",
                        label.getToolTipText().contains("Fast-Mana Game Changers"));
            }
        });
    }

    @Test
    public void test_DeckLegalityPanel_ValidateDeckWithCommanderAndFastMana() throws Exception {
        Deck deck = createDeck("Arcane Signet", "Ancient Tomb", "Rhystic Study");
        deck.getSideboard().add(new TestCard("Braids, Cabal Minion"));

        onSwing(() -> {
            DeckLegalityPanel panel = new DeckLegalityPanel();
            panel.validateDeck(deck);

            long bracketLabels = Arrays.stream(panel.getComponents())
                    .filter(BracketLegalityLabel.class::isInstance)
                    .count();
            Assert.assertEquals("DeckLegalityPanel must contain 5 bracket labels", 5L, bracketLabels);
        });
    }

    @Test
    public void test_GameChangers_LimitsAcrossBracketsAndSideboard() throws Exception {
        // 1 non-fast-mana Game Changer in sideboard (Commander zone): BAD in B1/B2, GOOD in B3/B4/B5
        Deck oneCommanderGameChanger = createDeck("Arcane Signet");
        oneCommanderGameChanger.getSideboard().add(new TestCard("Braids, Cabal Minion"));
        Deck fourGameChangers = createDeck("Demonic Tutor", "Force of Will", "Rhystic Study", "Smothering Tithe");
        Deck sevenGameChangers = createDeck(
                "Ad Nauseam", "Cyclonic Rift", "Demonic Tutor", "Force of Will",
                "Necropotence", "Rhystic Study", "Smothering Tithe"
        );

        onSwing(() -> {
            BracketLegalityLabel b2 = createLabel(2);
            b2.validateDeck(oneCommanderGameChanger);
            Assert.assertEquals(LegalityLabel.COLOR_NOT_LEGAL, b2.getBackground());
            Assert.assertEquals(Collections.singletonList("Braids, Cabal Minion"), b2.selectCards());

            BracketLegalityLabel b3 = createLabel(3);
            b3.validateDeck(oneCommanderGameChanger);
            Assert.assertEquals(LegalityLabel.COLOR_LEGAL, b3.getBackground());
            Assert.assertTrue(b3.getToolTipText().contains("Game Changers (<span>1 of 3</span>)"));
            Assert.assertTrue(b3.getToolTipText().contains("Fast-Mana Game Changers (<span>0 of 0</span>)"));

            // 4 non-fast-mana Game Changers: BAD in B3 (limit 3), GOOD in B4 (limit 6) and B5
            b3.validateDeck(fourGameChangers);
            Assert.assertEquals(LegalityLabel.COLOR_NOT_LEGAL, b3.getBackground());
            Assert.assertTrue(b3.getToolTipText().contains("Game Changers (<span style='color:#BF544A;'>4 of 3</span>)"));

            BracketLegalityLabel b4 = createLabel(4);
            b4.validateDeck(fourGameChangers);
            Assert.assertEquals(LegalityLabel.COLOR_LEGAL, b4.getBackground());
            Assert.assertTrue(b4.getToolTipText().contains("Game Changers (<span>4 of 6</span>)"));

            // 7 non-fast-mana Game Changers: BAD in B4 (limit 6), GOOD in B5 (any)
            b4.validateDeck(sevenGameChangers);
            Assert.assertEquals(LegalityLabel.COLOR_NOT_LEGAL, b4.getBackground());
            Assert.assertTrue(b4.getToolTipText().contains("Game Changers (<span style='color:#BF544A;'>7 of 6</span>)"));

            BracketLegalityLabel b5 = createLabel(5);
            b5.validateDeck(sevenGameChangers);
            Assert.assertEquals(LegalityLabel.COLOR_LEGAL, b5.getBackground());
            Assert.assertTrue(b5.getToolTipText().contains("Game Changers (<span>7 of any</span>)"));
        });
    }

    @Test
    public void test_FastManaGameChangers_LimitsAcrossBrackets() throws Exception {
        // 1 Fast-Mana Game Changer (also counts as 1 Game Changer):
        // bad for B1, B2, B3 (fast-mana limit 0), good for B4 (limit 3) and B5 (any)
        Deck oneFastMana = createDeck("Ancient Tomb");
        Deck fourFastMana = createDeck("Ancient Tomb", "Chrome Mox", "Mana Vault", "Mox Diamond");

        onSwing(() -> {
            BracketLegalityLabel b3 = createLabel(3);
            b3.validateDeck(oneFastMana);
            Assert.assertEquals(LegalityLabel.COLOR_NOT_LEGAL, b3.getBackground());
            Assert.assertEquals(Collections.singletonList("Ancient Tomb"), b3.selectCards());
            Assert.assertTrue(b3.getToolTipText().contains("Game Changers (<span>1 of 3</span>)"));
            Assert.assertTrue(b3.getToolTipText().contains("Fast-Mana Game Changers (<span style='color:#BF544A;'>1 of 0</span>)"));

            BracketLegalityLabel b4 = createLabel(4);
            b4.validateDeck(oneFastMana);
            Assert.assertEquals(LegalityLabel.COLOR_LEGAL, b4.getBackground());
            Assert.assertTrue(b4.selectCards().isEmpty());
            Assert.assertTrue(b4.getToolTipText().contains("Game Changers (<span>1 of 6</span>)"));
            Assert.assertTrue(b4.getToolTipText().contains("Fast-Mana Game Changers (<span>1 of 3</span>)"));

            BracketLegalityLabel b5 = createLabel(5);
            b5.validateDeck(oneFastMana);
            Assert.assertEquals(LegalityLabel.COLOR_LEGAL, b5.getBackground());
            Assert.assertTrue(b5.getToolTipText().contains("Fast-Mana Game Changers (<span>1 of any</span>)"));

            // 4 Fast-Mana Game Changers: within B4 Game Changers limit (4 of 6), but exceeds B4 Fast-Mana limit (4 of 3)
            b4.validateDeck(fourFastMana);
            Assert.assertEquals(LegalityLabel.COLOR_NOT_LEGAL, b4.getBackground());
            Assert.assertEquals(Arrays.asList("Ancient Tomb", "Chrome Mox", "Mana Vault", "Mox Diamond"), b4.selectCards());
            Assert.assertTrue(b4.getToolTipText().contains("Game Changers (<span>4 of 6</span>)"));
            Assert.assertTrue(b4.getToolTipText().contains("Fast-Mana Game Changers (<span style='color:#BF544A;'>4 of 3</span>)"));

            b5.validateDeck(fourFastMana);
            Assert.assertEquals(LegalityLabel.COLOR_LEGAL, b5.getBackground());
            Assert.assertTrue(b5.selectCards().isEmpty());
        });
    }

    @Test
    public void test_FastManaGameChangers_RepeatedValidationClearsPreviousResults() throws Exception {
        Deck fastManaDeck = createDeck("Ancient Tomb");
        Deck cleanDeck = createDeck("Arcane Signet");

        onSwing(() -> {
            BracketLegalityLabel b4 = createLabel(4);
            // Validate the same 1-card deck 4 times: must stay 1 of 3, never accumulate to 4 of 3
            for (int i = 0; i < 4; i++) {
                b4.validateDeck(fastManaDeck);
                Assert.assertEquals("Re-validation #" + (i + 1) + " must keep B4 legal",
                        LegalityLabel.COLOR_LEGAL, b4.getBackground());
                Assert.assertTrue("Re-validation #" + (i + 1) + " must keep count at 1 of 3",
                        b4.getToolTipText().contains("Fast-Mana Game Changers (<span>1 of 3</span>)"));
            }

            // Switching to a clean deck must clear previously found Fast-Mana Game Changers
            BracketLegalityLabel b3 = createLabel(3);
            b3.validateDeck(fastManaDeck);
            Assert.assertEquals(LegalityLabel.COLOR_NOT_LEGAL, b3.getBackground());

            b3.validateDeck(cleanDeck);
            Assert.assertEquals("Clean deck after fast-mana deck must be legal in B3",
                    LegalityLabel.COLOR_LEGAL, b3.getBackground());
            Assert.assertTrue("Clean deck must have no bad cards", b3.selectCards().isEmpty());
            Assert.assertTrue("Clean deck must report 0 of 0 Fast-Mana Game Changers",
                    b3.getToolTipText().contains("Fast-Mana Game Changers (<span>0 of 0</span>)"));
        });
    }

    @Test
    public void test_FastManaGameChangers_BadCardsHasNoDuplicatesInBracket1() throws Exception {
        // Ancient Tomb violates both Game Changers (limit 0) and Fast-Mana Game Changers (limit 0) in Bracket 1
        Deck fastManaDeck = createDeck("Ancient Tomb");
        onSwing(() -> {
            BracketLegalityLabel b1 = createLabel(1);
            b1.validateDeck(fastManaDeck);

            Assert.assertEquals(LegalityLabel.COLOR_NOT_LEGAL, b1.getBackground());
            Assert.assertEquals(Collections.singletonList("Ancient Tomb"), b1.selectCards());
        });
    }

    @Test
    public void test_OtherGroups_CombosMassLandDestructionAndExtraTurns() throws Exception {
        Deck deck = new Deck();
        deck.getCards().add(new TestCard("Basalt Monolith"));
        deck.getCards().add(new TestCard("Mesmeric Orb"));
        deck.getCards().add(new TestCard("Armageddon", "Destroy all lands."));
        deck.getCards().add(new TestCard("Time Warp", "Target player takes an extra turn after this one."));
        deck.getCards().add(new TestCard("Rhystic Study"));

        onSwing(() -> {
            BracketLegalityLabel b3 = createLabel(3);
            b3.validateDeck(deck);
            Assert.assertEquals(LegalityLabel.COLOR_NOT_LEGAL, b3.getBackground());
            Assert.assertTrue(b3.getToolTipText().contains("Game Changers (<span>1 of 3</span>)"));
            Assert.assertTrue(b3.getToolTipText().contains("Fast-Mana Game Changers (<span>0 of 0</span>)"));
            Assert.assertTrue(b3.getToolTipText().contains("Early-game 2-Card Combos (<span style='color:#BF544A;'>2 of 0</span>)"));
            Assert.assertTrue(b3.getToolTipText().contains("Mass Land Destruction (<span style='color:#BF544A;'>1 of 0</span>)"));
            Assert.assertTrue(b3.getToolTipText().contains("Extra Turns (<span>1 of 2</span>)"));
            Assert.assertEquals(Arrays.asList("Basalt Monolith", "Mesmeric Orb", "Armageddon"), b3.selectCards());

            // Bracket 4 allows 2-card combos and extra turns, but still forbids mass land destruction (limit 0)
            BracketLegalityLabel b4 = createLabel(4);
            b4.validateDeck(deck);
            Assert.assertEquals(LegalityLabel.COLOR_NOT_LEGAL, b4.getBackground());
            Assert.assertEquals(Collections.singletonList("Armageddon"), b4.selectCards());

            // Bracket 5 allows all groups
            BracketLegalityLabel b5 = createLabel(5);
            b5.validateDeck(deck);
            Assert.assertEquals(LegalityLabel.COLOR_LEGAL, b5.getBackground());
            Assert.assertTrue(b5.selectCards().isEmpty());
        });
    }

    @Test
    public void test_InfiniteCombos_NormalizedCardNamesMatchInDeck() throws Exception {
        Deck deck = createDeck("Eomer, Marshal of Rohan", "Blade of Selves");

        onSwing(() -> {
            BracketLegalityLabel b3 = createLabel(3);
            b3.validateDeck(deck);
            Assert.assertEquals(LegalityLabel.COLOR_NOT_LEGAL, b3.getBackground());
            Assert.assertEquals(Arrays.asList("Blade of Selves", "Eomer, Marshal of Rohan"), b3.selectCards());
            Assert.assertTrue(b3.getToolTipText().contains("Early-game 2-Card Combos (<span style='color:#BF544A;'>2 of 0</span>)"));
        });
    }
}
