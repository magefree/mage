package mage.cards.d;

import java.util.UUID;
import mage.MageInt;
import mage.abilities.common.AsEntersBattlefieldAbility;
import mage.abilities.common.SpellCastControllerTriggeredAbility;
import mage.abilities.effects.common.ChooseColorEffect;
import mage.abilities.effects.common.GainLifeEffect;
import mage.constants.SubType;
import mage.cards.CardImpl;
import mage.cards.CardSetInfo;
import mage.constants.CardType;
import mage.constants.Outcome;
import mage.filter.FilterSpell;
import mage.filter.predicate.mageobject.ChosenColorPredicate;

/**
 *
 * @author TheElk801
 */
public final class DiamondMare extends CardImpl {

    private static final FilterSpell filter = new FilterSpell("a spell of the chosen color");

    static {
        filter.add(ChosenColorPredicate.TRUE);
    }

    public DiamondMare(UUID ownerId, CardSetInfo setInfo) {
        super(ownerId, setInfo, new CardType[]{CardType.ARTIFACT, CardType.CREATURE}, "{2}");

        this.subtype.add(SubType.HORSE);
        this.power = new MageInt(1);
        this.toughness = new MageInt(3);

        // As Diamond Mare enters the battlefield, choose a color.
        this.addAbility(new AsEntersBattlefieldAbility(new ChooseColorEffect(Outcome.Neutral)));

        // Whenever you cast a spell of the chosen color, you gain 1 life.
        this.addAbility(new SpellCastControllerTriggeredAbility(new GainLifeEffect(1), filter, false));
    }

    private DiamondMare(final DiamondMare card) {
        super(card);
    }

    @Override
    public DiamondMare copy() {
        return new DiamondMare(this);
    }
}
