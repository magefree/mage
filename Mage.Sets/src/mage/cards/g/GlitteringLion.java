
package mage.cards.g;

import mage.MageInt;
import mage.abilities.Ability;
import mage.abilities.common.SimpleActivatedAbility;
import mage.abilities.common.SimpleStaticAbility;
import mage.abilities.costs.mana.ManaCostsImpl;
import mage.abilities.effects.common.InfoEffect;
import mage.abilities.effects.common.PreventAllDamageToSourceEffect;
import mage.abilities.effects.common.continuous.LoseAbilitySourceEffect;
import mage.cards.CardImpl;
import mage.cards.CardSetInfo;
import mage.constants.CardType;
import mage.constants.Duration;
import mage.constants.SubType;
import mage.constants.TargetController;

import java.util.UUID;

/**
 * @author L_J, JayDi85
 */
public final class GlitteringLion extends CardImpl {

    public GlitteringLion(UUID ownerId, CardSetInfo setInfo) {
        super(ownerId, setInfo, new CardType[]{CardType.CREATURE}, "{2}{W}");
        this.subtype.add(SubType.CAT);
        this.power = new MageInt(2);
        this.toughness = new MageInt(2);

        // Prevent all damage that would be dealt to Glittering Lion.
        Ability preventAbility = new SimpleStaticAbility(new PreventAllDamageToSourceEffect(Duration.WhileOnBattlefield));
        this.addAbility(preventAbility);

        // {3}: Until end of turn, Glittering Lion loses "Prevent all damage that would be dealt to Glittering Lion." Any player may activate this ability.
        SimpleActivatedAbility ability = new SimpleActivatedAbility(
                new LoseAbilitySourceEffect(preventAbility.copy(), Duration.EndOfTurn)
                        .setText("Until end of turn, {this} loses \"Prevent all damage that would be dealt to {this}.\""),
                new ManaCostsImpl<>("{3}")
        );
        ability.setMayActivate(TargetController.ANY);
        ability.addEffect(new InfoEffect("Any player may activate this ability"));
        this.addAbility(ability);
    }

    private GlitteringLion(final GlitteringLion card) {
        super(card);
    }

    @Override
    public GlitteringLion copy() {
        return new GlitteringLion(this);
    }
}
