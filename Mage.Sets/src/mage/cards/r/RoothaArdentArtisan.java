package mage.cards.r;

import mage.MageInt;
import mage.abilities.common.LimitedTimesPerTurnActivatedAbility;
import mage.abilities.costs.common.SacrificeTargetCost;
import mage.abilities.dynamicvalue.common.GetXValue;
import mage.abilities.dynamicvalue.IntPlusDynamicValue;
import mage.abilities.effects.common.BecomePreparedSourceEffect;
import mage.abilities.effects.common.ConjureRandomArtifactEffect;
import mage.cards.CardSetInfo;
import mage.cards.PrepareCard;
import mage.constants.CardType;
import mage.constants.SubType;
import mage.constants.SuperType;
import mage.constants.TimingRule;
import mage.constants.Zone;
import mage.filter.StaticFilters;

import java.util.UUID;

public final class RoothaArdentArtisan extends PrepareCard {

    public RoothaArdentArtisan(UUID ownerId, CardSetInfo setInfo) {
        super(ownerId, setInfo, new CardType[]{CardType.CREATURE}, "{R}{G}",
                "Next Iteration", CardType.SORCERY, "{X}{R}");

        this.supertype.add(SuperType.LEGENDARY);
        this.subtype.add(SubType.ORC);
        this.subtype.add(SubType.ARTIFICER);
        this.power = new MageInt(2);
        this.toughness = new MageInt(3);

        // Sacrifice an artifact: Rootha becomes prepared. Activate only as a sorcery and only once each turn.
        this.addAbility(new LimitedTimesPerTurnActivatedAbility(
                Zone.BATTLEFIELD,
                new BecomePreparedSourceEffect(),
                new SacrificeTargetCost(StaticFilters.FILTER_CONTROLLED_PERMANENT_ARTIFACT)
        ).setTiming(TimingRule.SORCERY));

        // Next Iteration
        // Sorcery {X}{R}
        // Conjure a random artifact card with mana value X plus 1 onto the battlefield.
        this.getSpellCard().getSpellAbility().addEffect(
                new ConjureRandomArtifactEffect(new IntPlusDynamicValue(1, GetXValue.instance), 1)
                        .setText("Conjure a random artifact card with mana value X plus 1 onto the battlefield.")
        );
    }

    private RoothaArdentArtisan(final RoothaArdentArtisan card) {
        super(card);
    }

    @Override
    public RoothaArdentArtisan copy() {
        return new RoothaArdentArtisan(this);
    }
}
