package mage.game.command;

import mage.abilities.SpellAbility;
import mage.cards.CardImpl;
import mage.cards.CardSetInfo;
import mage.constants.CardType;
import mage.constants.Rarity;
import mage.constants.SpellAbilityType;
import mage.constants.Zone;
import org.junit.Test;

import java.util.EnumSet;
import java.util.Set;
import java.util.UUID;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

/**
 * @author JayDi85
 */
public class CommanderTest {

    private static final Set<SpellAbilityType> FORBIDDEN_FROM_COMMAND_ZONE = EnumSet.of(
            SpellAbilityType.SPLICE,
            SpellAbilityType.SPLIT_AFTERMATH,
            SpellAbilityType.VENGEANCE_SPELL,
            SpellAbilityType.PREPARE_SPELL,
            SpellAbilityType.TRANSFORMED,
            SpellAbilityType.TRANSFORMED_RIGHT
    );

    private static final class TestSpellTypeCard extends CardImpl {

        TestSpellTypeCard(SpellAbilityType spellAbilityType) {
            super(UUID.randomUUID(), new CardSetInfo("Test " + spellAbilityType.name(), "TST", "1", Rarity.RARE),
                    new CardType[]{CardType.CREATURE}, "{1}{U}", spellAbilityType);
        }

        private TestSpellTypeCard(final TestSpellTypeCard card) {
            super(card);
        }

        @Override
        public TestSpellTypeCard copy() {
            return new TestSpellTypeCard(this);
        }
    }

    @Test
    public void test_AllSpellAbilityTypesHandled() {
        for (SpellAbilityType spellAbilityType : SpellAbilityType.values()) {
            TestSpellTypeCard card = new TestSpellTypeCard(spellAbilityType);
            Commander commander = new Commander(card);
            if (FORBIDDEN_FROM_COMMAND_ZONE.contains(spellAbilityType)) {
                assertTrue(
                        "SpellAbilityType." + spellAbilityType + " must not be castable from command zone",
                        commander.getAbilities().isEmpty()
                );
            } else {
                assertEquals(
                        "SpellAbilityType." + spellAbilityType + " must produce one commander spell ability",
                        1,
                        commander.getAbilities().size()
                );
                SpellAbility commanderSpell = (SpellAbility) commander.getAbilities().get(0);
                assertEquals(Zone.COMMAND, commanderSpell.getZone());
                assertEquals(spellAbilityType, commanderSpell.getSpellAbilityType());
            }
        }
    }
}
