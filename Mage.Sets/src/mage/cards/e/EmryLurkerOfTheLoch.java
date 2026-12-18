package mage.cards.e;

import mage.MageInt;
import mage.abilities.Ability;
import mage.abilities.common.EntersBattlefieldTriggeredAbility;
import mage.abilities.common.SimpleActivatedAbility;
import mage.abilities.costs.common.TapSourceCost;
import mage.abilities.effects.common.MayCastTargetCardEffect;
import mage.abilities.effects.common.MillCardsControllerEffect;
import mage.abilities.keyword.AffinityForArtifactsAbility;
import mage.cards.CardImpl;
import mage.cards.CardSetInfo;
import mage.constants.CardType;
import mage.constants.Duration;
import mage.constants.SubType;
import mage.constants.SuperType;
import mage.filter.StaticFilters;
import mage.target.common.TargetCardInYourGraveyard;

import java.util.UUID;

/**
 * @author TheElk801
 */
public final class EmryLurkerOfTheLoch extends CardImpl {

    public EmryLurkerOfTheLoch(UUID ownerId, CardSetInfo setInfo) {
        super(ownerId, setInfo, new CardType[]{CardType.CREATURE}, "{2}{U}");

        this.supertype.add(SuperType.LEGENDARY);
        this.subtype.add(SubType.MERFOLK);
        this.subtype.add(SubType.WIZARD);
        this.power = new MageInt(1);
        this.toughness = new MageInt(2);

        // This spell costs {1} less to cast for each artifact you control.
        this.addAbility(new AffinityForArtifactsAbility());

        // When Emry, Lurker of the Loch enters the battlefield, put the top four cards of your library into your graveyard.
        this.addAbility(new EntersBattlefieldTriggeredAbility(new MillCardsControllerEffect(4)));

        // {T}: Choose target artifact card in your graveyard. You may cast that card this turn.
        Ability ability = new SimpleActivatedAbility(
                new MayCastTargetCardEffect(Duration.EndOfTurn, false)
                        .setText("Choose target artifact card in your graveyard. You may cast that card this turn."),
                new TapSourceCost()
        );
        ability.addTarget(new TargetCardInYourGraveyard(StaticFilters.FILTER_CARD_ARTIFACT));
        this.addAbility(ability);
    }

    private EmryLurkerOfTheLoch(final EmryLurkerOfTheLoch card) {
        super(card);
    }

    @Override
    public EmryLurkerOfTheLoch copy() {
        return new EmryLurkerOfTheLoch(this);
    }
}
