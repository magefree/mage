package mage.cards.d;

import mage.abilities.Ability;
import mage.abilities.effects.OneShotEffect;
import mage.abilities.effects.common.CreateTokenCopyTargetEffect;
import mage.abilities.effects.common.continuous.GainAbilityTargetEffect;
import mage.abilities.keyword.ChangelingAbility;
import mage.abilities.keyword.HasteAbility;
import mage.cards.CardImpl;
import mage.cards.CardSetInfo;
import mage.constants.CardType;
import mage.constants.Duration;
import mage.constants.Outcome;
import mage.filter.StaticFilters;
import mage.game.Game;
import mage.game.permanent.Permanent;
import mage.target.TargetPermanent;
import mage.target.targetadjustment.TargetAdjuster;
import mage.target.targetpointer.FixedTarget;
import mage.util.CardUtil;

import java.util.UUID;

public final class DominionInfiltration extends CardImpl {

    public DominionInfiltration(UUID ownerId, CardSetInfo setInfo) {
        super(ownerId, setInfo, new CardType[]{CardType.SORCERY}, "{X}{R}{R}{R}");

        // Choose X target creatures your opponents control. For each of them, create a token that's a copy of that creature, except it has changeling. Those tokens gain haste. Exile those tokens at the beginning of the next end step. (They're every creature type.)
        this.getSpellAbility().addTarget(new TargetPermanent(0, 0, StaticFilters.FILTER_OPPONENTS_PERMANENT_CREATURES));
        this.getSpellAbility().setTargetAdjuster(DominionInfiltrationAdjuster.INSTANCE);
        this.getSpellAbility().addEffect(new DominionInfiltrationEffect());
    }

    private DominionInfiltration(final DominionInfiltration card) {
        super(card);
    }

    @Override
    public DominionInfiltration copy() {
        return new DominionInfiltration(this);
    }
}

enum DominionInfiltrationAdjuster implements TargetAdjuster {
    INSTANCE;

    @Override
    public void adjustTargets(Ability ability, Game game) {
        int count = CardUtil.getSourceCostsTag(game, ability, "X", 0);
        ability.getTargets().clear();
        ability.addTarget(new TargetPermanent(count, count, StaticFilters.FILTER_OPPONENTS_PERMANENT_CREATURES));
    }
}

class DominionInfiltrationEffect extends OneShotEffect {

    DominionInfiltrationEffect() {
        super(Outcome.Copy);
        staticText = "Choose X target creatures your opponents control. For each of them, create a token that's "
                + "a copy of that creature, except it has changeling. Those tokens gain haste. "
                + "Exile those tokens at the beginning of the next end step";
    }

    private DominionInfiltrationEffect(final DominionInfiltrationEffect effect) {
        super(effect);
    }

    @Override
    public DominionInfiltrationEffect copy() {
        return new DominionInfiltrationEffect(this);
    }

    @Override
    public boolean apply(Game game, Ability source) {
        CreateTokenCopyTargetEffect copy = new CreateTokenCopyTargetEffect()
                .addAdditionalAbilities(new ChangelingAbility());
        copy.setTargetPointer(getTargetPointer().copy());
        copy.apply(game, source);
        for (Permanent token : copy.getAddedTokenPermanents()) {
            game.addEffect(new GainAbilityTargetEffect(HasteAbility.getInstance(), Duration.Custom)
                    .setTargetPointer(new FixedTarget(token, game)), source);
        }
        copy.exileTokensCreatedAtNextEndStep(game, source);
        return true;
    }
}
