package mage.cards.m;

import mage.abilities.Ability;
import mage.abilities.condition.common.KickedCondition;
import mage.abilities.effects.OneShotEffect;
import mage.abilities.effects.common.CreateTokenCopyTargetEffect;
import mage.abilities.keyword.KickerAbility;
import mage.abilities.keyword.MenaceAbility;
import mage.cards.CardImpl;
import mage.cards.CardSetInfo;
import mage.constants.CardType;
import mage.constants.Outcome;
import mage.filter.FilterOpponent;
import mage.filter.StaticFilters;
import mage.filter.common.FilterPermanentOrPlayer;
import mage.game.Game;
import mage.game.permanent.Permanent;
import mage.target.TargetPermanent;
import mage.target.common.TargetOpponent;
import mage.target.common.TargetPermanentOrPlayer;
import mage.target.targetadjustment.ConditionalTargetAdjuster;
import mage.target.targetpointer.FixedTargets;

import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

public final class MirrorUniverseIntrusion extends CardImpl {

    public MirrorUniverseIntrusion(UUID ownerId, CardSetInfo setInfo) {
        super(ownerId, setInfo, new CardType[]{CardType.SORCERY}, "{1}{U}{B}");

        // Kicker {4}{U}{B} (You may pay an additional {4}{U}{B} as you cast this spell.)
        // Create a token that's a copy of target creature an opponent controls, except it has menace. If this spell was kicked, instead for each creature target opponent controls, create a token that's a copy of that creature, except it has menace.
        this.addAbility(new KickerAbility("{4}{U}{B}"));
        this.getSpellAbility().addTarget(new TargetPermanentOrPlayer(new FilterPermanentOrPlayer(
                "opponent or creature an opponent controls", StaticFilters.FILTER_OPPONENTS_PERMANENT_CREATURE,
                new FilterOpponent()
        )));
        this.getSpellAbility().setTargetAdjuster(new ConditionalTargetAdjuster(KickedCondition.ONCE,
                new TargetPermanent(StaticFilters.FILTER_OPPONENTS_PERMANENT_CREATURE), new TargetOpponent()));
        this.getSpellAbility().addEffect(new MirrorUniverseCopyEffect());
    }

    private MirrorUniverseIntrusion(final MirrorUniverseIntrusion card) {
        super(card);
    }

    @Override
    public MirrorUniverseIntrusion copy() {
        return new MirrorUniverseIntrusion(this);
    }
}

class MirrorUniverseCopyEffect extends OneShotEffect {

    MirrorUniverseCopyEffect() {
        super(Outcome.Copy);
        staticText = "Create a token that's a copy of target creature an opponent controls, except it has menace. "
                + "If this spell was kicked, instead for each creature target opponent controls, "
                + "create a token that's a copy of that creature, except it has menace";
    }

    private MirrorUniverseCopyEffect(final MirrorUniverseCopyEffect effect) {
        super(effect);
    }

    @Override
    public MirrorUniverseCopyEffect copy() {
        return new MirrorUniverseCopyEffect(this);
    }

    @Override
    public boolean apply(Game game, Ability source) {
        CreateTokenCopyTargetEffect copy = new CreateTokenCopyTargetEffect().addAdditionalAbilities(new MenaceAbility());
        if (KickedCondition.ONCE.apply(game, source)) {
            UUID opponent = getTargetPointer().getFirst(game, source);
            if (opponent == null) {
                return false;
            }
            List<Permanent> creatures = game.getBattlefield().getAllActivePermanents(opponent).stream()
                    .filter(permanent -> permanent.isCreature(game)).collect(Collectors.toList());
            copy.setTargetPointer(new FixedTargets(creatures, game));
        } else {
            copy.setTargetPointer(getTargetPointer().copy());
        }
        return copy.apply(game, source);
    }
}
