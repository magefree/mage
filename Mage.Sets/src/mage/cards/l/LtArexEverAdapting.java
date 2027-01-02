package mage.cards.l;

import mage.abilities.Ability;
import mage.abilities.common.EntersBattlefieldTriggeredAbility;
import mage.abilities.common.SimpleStaticAbility;
import mage.abilities.dynamicvalue.common.StrangeNewWorldsValue;
import mage.abilities.effects.OneShotEffect;
import mage.abilities.effects.common.DrawCardSourceControllerEffect;
import mage.abilities.effects.common.continuous.SetBasePowerToughnessSourceEffect;
import mage.abilities.keyword.TrampleAbility;
import mage.cards.CardImpl;
import mage.cards.CardSetInfo;
import mage.cards.Cards;
import mage.cards.CardsImpl;
import mage.constants.AbilityWord;
import mage.constants.CardType;
import mage.constants.Outcome;
import mage.constants.SubType;
import mage.constants.SuperType;
import mage.constants.Zone;
import mage.filter.common.FilterLandCard;
import mage.game.Game;
import mage.players.Player;
import mage.target.common.TargetCardInHand;

import java.util.UUID;

public final class LtArexEverAdapting extends CardImpl {

    public LtArexEverAdapting(UUID ownerId, CardSetInfo setInfo) {
        super(ownerId, setInfo, new CardType[]{CardType.CREATURE}, "{5}{G}{U}");
        this.supertype.add(SuperType.LEGENDARY);
        this.addSubType(SubType.EDOSIAN, SubType.OFFICER);

        // Trample
        this.addAbility(TrampleAbility.getInstance());

        // Strange new worlds — Lt. Arex's power and toughness are each equal to the number of differently named lands you control.
        Ability power = new SimpleStaticAbility(new SetBasePowerToughnessSourceEffect(
                StrangeNewWorldsValue.instance)
                .setText("{this}'s power and toughness are each equal to the number of differently named lands you control"));
        power.setAbilityWord(AbilityWord.STRANGE_NEW_WORLDS);
        this.addAbility(power);

        // When Lt. Arex enters, draw three cards. You may put up to three land cards from your hand onto the battlefield tapped.
        Ability enters = new EntersBattlefieldTriggeredAbility(new DrawCardSourceControllerEffect(3));
        enters.addEffect(new ArexLandEffect());
        this.addAbility(enters);
    }

    private LtArexEverAdapting(final LtArexEverAdapting card) {
        super(card);
    }

    @Override
    public LtArexEverAdapting copy() {
        return new LtArexEverAdapting(this);
    }
}

final class ArexLandEffect extends OneShotEffect {

    ArexLandEffect() {
        super(Outcome.PutLandInPlay);
        staticText = "You may put up to three land cards from your hand onto the battlefield tapped";
    }

    private ArexLandEffect(final ArexLandEffect effect) {
        super(effect);
    }

    @Override
    public boolean apply(Game game, Ability source) {
        Player controller = game.getPlayer(source.getControllerId());
        if (controller == null) {
            return false;
        }
        TargetCardInHand lands = new TargetCardInHand(0, 3, new FilterLandCard());
        lands.withNotTarget(true);
        if (controller.choose(outcome, lands, source, game)) {
            Cards cards = new CardsImpl(lands.getTargets());
            controller.moveCards(cards.getCards(game), Zone.BATTLEFIELD, source, game, true, false, false, null);
        }
        return true;
    }

    @Override
    public ArexLandEffect copy() {
        return new ArexLandEffect(this);
    }
}
