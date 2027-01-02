package mage.cards.j;

import mage.MageInt;
import mage.abilities.Ability;
import mage.abilities.common.AttacksTriggeredAbility;
import mage.abilities.common.DrawNthCardTriggeredAbility;
import mage.abilities.effects.common.ReturnFromGraveyardToBattlefieldTargetEffect;
import mage.abilities.effects.common.counter.AddCountersSourceEffect;
import mage.cards.Card;
import mage.cards.CardImpl;
import mage.cards.CardSetInfo;
import mage.constants.CardType;
import mage.constants.SubType;
import mage.constants.SuperType;
import mage.counters.CounterType;
import mage.filter.common.FilterCreatureCard;
import mage.filter.predicate.ObjectSourcePlayer;
import mage.filter.predicate.ObjectSourcePlayerPredicate;
import mage.filter.predicate.Predicate;
import mage.game.Game;
import mage.game.permanent.Permanent;
import mage.target.common.TargetCardInYourGraveyard;

import java.util.UUID;

public final class JulianBashirFrontierDoctor extends CardImpl {

    public JulianBashirFrontierDoctor(UUID ownerId, CardSetInfo setInfo) {
        super(ownerId, setInfo, new CardType[]{CardType.CREATURE}, "{2}{W}");
        this.supertype.add(SuperType.LEGENDARY);
        this.addSubType(SubType.HUMAN, SubType.DOCTOR);
        this.power = new MageInt(1);
        this.toughness = new MageInt(1);

        // Seek out — Whenever you draw your second card each turn, put a +1/+1 counter on Julian Bashir.
        DrawNthCardTriggeredAbility seek = new DrawNthCardTriggeredAbility(new AddCountersSourceEffect(CounterType.P1P1.createInstance()), false, 2);
        seek.withFlavorWord("Seek out");
        this.addAbility(seek);

        // Whenever Julian Bashir attacks, return target creature card with mana value X or less from your graveyard to the battlefield, where X is Julian Bashir's power.
        Ability attack = new AttacksTriggeredAbility(new ReturnFromGraveyardToBattlefieldTargetEffect()
                .setText("return target creature card with mana value X or less from your graveyard to the battlefield, "
                        + "where X is {this}'s power"), false);
        FilterCreatureCard filter = new FilterCreatureCard("creature card with mana value X or less from your graveyard");
        filter.add(JulianBashirManaValue.INSTANCE);
        attack.addTarget(new TargetCardInYourGraveyard(filter));
        this.addAbility(attack);
    }

    private JulianBashirFrontierDoctor(final JulianBashirFrontierDoctor card) {
        super(card);
    }

    @Override
    public JulianBashirFrontierDoctor copy() {
        return new JulianBashirFrontierDoctor(this);
    }
}

enum JulianBashirManaValue implements ObjectSourcePlayerPredicate<Card> {
    INSTANCE;

    @Override
    public boolean apply(ObjectSourcePlayer<Card> context, Game game) {
        Permanent bashir = context.getSource().getSourcePermanentOrLKI(game);
        return bashir != null && context.getObject().getManaValue() <= bashir.getPower().getValue();
    }
}
