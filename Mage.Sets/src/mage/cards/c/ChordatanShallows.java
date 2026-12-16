package mage.cards.c;

import java.util.UUID;
import mage.constants.SubType;
import mage.abilities.common.EntersBattlefieldTappedAbility;
import mage.abilities.mana.BlueManaAbility;
import mage.abilities.mana.RedManaAbility;
import mage.abilities.costs.mana.ManaCostsImpl;
import mage.abilities.keyword.FlowAbility;
import mage.cards.CardImpl;
import mage.cards.CardSetInfo;
import mage.constants.CardType;

/**
 *
 * @author muz
 */
public final class ChordatanShallows extends CardImpl {

    public ChordatanShallows(UUID ownerId, CardSetInfo setInfo) {
        super(ownerId, setInfo, new CardType[]{CardType.LAND}, "");

        this.subtype.add(SubType.REEF);

        // This land enters tapped.
        this.addAbility(new EntersBattlefieldTappedAbility());

        // {T}: Add {U} or {R}.
        this.addAbility(new BlueManaAbility());
        this.addAbility(new RedManaAbility());

        // Flow {3}
        this.addAbility(new FlowAbility(new ManaCostsImpl<>("{3}")));
    }

    private ChordatanShallows(final ChordatanShallows card) {
        super(card);
    }

    @Override
    public ChordatanShallows copy() {
        return new ChordatanShallows(this);
    }
}
