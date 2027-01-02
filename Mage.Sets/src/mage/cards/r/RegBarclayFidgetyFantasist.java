package mage.cards.r;

import mage.MageInt;
import mage.abilities.Ability;
import mage.abilities.common.DrawNthCardTriggeredAbility;
import mage.abilities.effects.OneShotEffect;
import mage.abilities.effects.common.CreateTokenCopyTargetEffect;
import mage.cards.CardImpl;
import mage.cards.CardSetInfo;
import mage.constants.CardType;
import mage.constants.Outcome;
import mage.constants.SubType;
import mage.constants.SuperType;
import mage.filter.StaticFilters;
import mage.game.Game;
import mage.target.TargetPermanent;

import java.util.UUID;

public final class RegBarclayFidgetyFantasist extends CardImpl {

    public RegBarclayFidgetyFantasist(UUID ownerId, CardSetInfo setInfo) {
        super(ownerId, setInfo, new CardType[]{CardType.CREATURE}, "{2}{U}{R}");
        this.supertype.add(SuperType.LEGENDARY);
        this.addSubType(SubType.HUMAN, SubType.ARTIFICER);
        this.power = new MageInt(1);
        this.toughness = new MageInt(5);

        // Seek out — Whenever you draw your second card each turn, create a token that's a copy of another target creature you control, except it isn't legendary, it's an Illusion artifact in addition to its other types, and it has haste. Exile that token at the beginning of the next end step.
        DrawNthCardTriggeredAbility seek = new DrawNthCardTriggeredAbility(new BarclayCopyEffect(), false, 2);
        seek.addTarget(new TargetPermanent(StaticFilters.FILTER_ANOTHER_TARGET_CREATURE_YOU_CONTROL));
        seek.withFlavorWord("Seek out");
        this.addAbility(seek);
    }

    private RegBarclayFidgetyFantasist(final RegBarclayFidgetyFantasist card) {
        super(card);
    }

    @Override
    public RegBarclayFidgetyFantasist copy() {
        return new RegBarclayFidgetyFantasist(this);
    }
}

final class BarclayCopyEffect extends OneShotEffect {

    BarclayCopyEffect() {
        super(Outcome.Copy);
        staticText = "create a token that's a copy of another target creature you control, except it isn't legendary, it's an Illusion artifact in addition to its other types, and it has haste. Exile that token at the beginning of the next end step";
    }

    private BarclayCopyEffect(final BarclayCopyEffect effect) {
        super(effect);
    }

    @Override
    public boolean apply(Game game, Ability source) {
        CreateTokenCopyTargetEffect copy = new CreateTokenCopyTargetEffect(null, CardType.ARTIFACT, true)
                .setIsntLegendary(true).withAdditionalSubType(SubType.ILLUSION);
        copy.setTargetPointer(getTargetPointer().copy());
        boolean created = copy.apply(game, source);
        copy.exileTokensCreatedAtNextEndStep(game, source);
        return created;
    }

    @Override
    public BarclayCopyEffect copy() {
        return new BarclayCopyEffect(this);
    }
}
