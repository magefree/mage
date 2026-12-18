package mage.cards.d;

import mage.abilities.dynamicvalue.common.TargetManaValue;
import mage.abilities.effects.common.CreateTokenEffect;
import mage.abilities.effects.common.ExileTargetEffect;
import mage.cards.CardImpl;
import mage.cards.CardSetInfo;
import mage.constants.CardType;
import mage.filter.StaticFilters;
import mage.game.permanent.token.BorgToken;
import mage.target.TargetPermanent;

import java.util.UUID;

/**
 * @author DarioBarrabinoDev
 */
public final class DeliverFromChaos extends CardImpl {

    public DeliverFromChaos(UUID ownerId, CardSetInfo setInfo) {
        super(ownerId, setInfo, new CardType[]{CardType.INSTANT}, "{3}{W}{B}");

        // Exile target artifact or creature. Create X 1/1 colorless Borg artifact creature tokens, where X is that permanent's mana value.
        this.getSpellAbility().addEffect(new ExileTargetEffect());
        this.getSpellAbility().addEffect(new CreateTokenEffect(new BorgToken(), TargetManaValue.PERMANENT));
        this.getSpellAbility().addTarget(new TargetPermanent(StaticFilters.FILTER_PERMANENT_ARTIFACT_OR_CREATURE));
    }

    private DeliverFromChaos(final DeliverFromChaos card) {
        super(card);
    }

    @Override
    public DeliverFromChaos copy() {
        return new DeliverFromChaos(this);
    }
}
