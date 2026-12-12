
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
public final class GlitteringLynx extends CardImpl {

    public GlitteringLynx(UUID ownerId, CardSetInfo setInfo) {
        super(ownerId, setInfo, new CardType[]{CardType.CREATURE}, "{W}");
        this.subtype.add(SubType.CAT);
        this.power = new MageInt(1);
        this.toughness = new MageInt(1);

        // Prevent all damage that would be dealt to Glittering Lynx.
        Ability preventAbility = new SimpleStaticAbility(new PreventAllDamageToSourceEffect(Duration.WhileOnBattlefield));
        this.addAbility(preventAbility);

        // {2}: Until end of turn, Glittering Lynx loses "Prevent all damage that would be dealt to Glittering Lynx." Any player may activate this ability.
        SimpleActivatedAbility ability = new SimpleActivatedAbility(
                new LoseAbilitySourceEffect(preventAbility.copy(), Duration.EndOfTurn)
                        .setText("Until end of turn, {this} loses \"Prevent all damage that would be dealt to {this}.\""),
                new ManaCostsImpl<>("{2}")
        );
        ability.setMayActivate(TargetController.ANY);
        ability.addEffect(new InfoEffect("Any player may activate this ability"));
        this.addAbility(ability);
    }

    private GlitteringLynx(final GlitteringLynx card) {
        super(card);
    }

    @Override
    public GlitteringLynx copy() {
        return new GlitteringLynx(this);
    }
}
