package mage.cards.s;

import mage.MageInt;
import mage.abilities.dynamicvalue.DynamicValue;
import mage.abilities.dynamicvalue.common.PermanentsOnBattlefieldCount;
import mage.abilities.effects.common.GainLifeEffect;
import mage.abilities.effects.common.LoseLifeOpponentsEffect;
import mage.abilities.keyword.LifelinkAbility;
import mage.cards.AdventureCard;
import mage.cards.CardSetInfo;
import mage.constants.CardType;
import mage.constants.SubType;
import mage.filter.FilterPermanent;
import mage.filter.common.FilterControlledPermanent;

import java.util.UUID;

/**
 * @author TheElk801
 */
public final class SmittenSwordmaster extends AdventureCard {

    private static final FilterPermanent filter = new FilterControlledPermanent(SubType.KNIGHT);
    private static final DynamicValue xValue = new PermanentsOnBattlefieldCount(filter);

    public SmittenSwordmaster(UUID ownerId, CardSetInfo setInfo) {
        super(ownerId, setInfo, new CardType[]{CardType.CREATURE}, new CardType[]{CardType.SORCERY}, "{1}{B}", "Curry Favor", "{B}");

        this.subtype.add(SubType.HUMAN);
        this.subtype.add(SubType.KNIGHT);
        this.power = new MageInt(2);
        this.toughness = new MageInt(1);

        // Lifelink
        this.addAbility(LifelinkAbility.getInstance());

        // Curry Favor
        // You gain X life and each opponent loses X life, where X is the number of Knights you control.
        this.getSpellCard().getSpellAbility().addEffect(new GainLifeEffect(xValue).setText("you gain X life"));
        this.getSpellCard().getSpellAbility().addEffect(new LoseLifeOpponentsEffect(xValue)
                .setText("each opponent loses X life, where X is the number of Knights you control").concatBy("and"));

        this.finalizeAdventure();
    }

    private SmittenSwordmaster(final SmittenSwordmaster card) {
        super(card);
    }

    @Override
    public SmittenSwordmaster copy() {
        return new SmittenSwordmaster(this);
    }
}
