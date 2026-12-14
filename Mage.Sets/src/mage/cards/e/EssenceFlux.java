package mage.cards.e;

import mage.abilities.Ability;
import mage.abilities.effects.OneShotEffect;
import mage.abilities.effects.common.ExileThenReturnTargetEffect;
import mage.cards.CardImpl;
import mage.cards.CardSetInfo;
import mage.constants.CardType;
import mage.constants.Outcome;
import mage.constants.SubType;
import mage.counters.CounterType;
import mage.game.Game;
import mage.game.permanent.Permanent;
import mage.target.common.TargetControlledCreaturePermanent;

import java.util.UUID;

/**
 * @author LevelX2, JayDi85
 */
public final class EssenceFlux extends CardImpl {

    public EssenceFlux(UUID ownerId, CardSetInfo setInfo) {
        super(ownerId, setInfo, new CardType[]{CardType.INSTANT}, "{U}");

        // Exile target creature you control, then return that card to the battlefield under its owner's control. If it's a Spirit, put a +1/+1 counter on it.
        this.getSpellAbility().addTarget(new TargetControlledCreaturePermanent());
        this.getSpellAbility().addEffect(new ExileThenReturnTargetEffect(false, true).withAfterEffect(
                new EssenceFluxCounterEffect()
        ));
    }

    private EssenceFlux(final EssenceFlux card) {
        super(card);
    }

    @Override
    public EssenceFlux copy() {
        return new EssenceFlux(this);
    }
}

class EssenceFluxCounterEffect extends OneShotEffect {

    EssenceFluxCounterEffect() {
        super(Outcome.BoostCreature);
        staticText = "if it's a Spirit, put a +1/+1 counter on it";
    }

    private EssenceFluxCounterEffect(final EssenceFluxCounterEffect effect) {
        super(effect);
    }

    @Override
    public EssenceFluxCounterEffect copy() {
        return new EssenceFluxCounterEffect(this);
    }

    @Override
    public boolean apply(Game game, Ability source) {
        boolean applied = false;
        for (UUID targetId : getTargetPointer().getTargets(game, source)) {
            Permanent permanent = game.getPermanent(targetId);
            if (permanent != null && permanent.hasSubtype(SubType.SPIRIT, game)) {
                permanent.addCounters(CounterType.P1P1.createInstance(), source, game);
                applied = true;
            }
        }
        return applied;
    }
}