package mage.cards.u;

import mage.MageInt;
import mage.abilities.Ability;
import mage.abilities.common.EntersBattlefieldOrDiesSourceTriggeredAbility;
import mage.abilities.effects.OneShotEffect;
import mage.abilities.keyword.FlyingAbility;
import mage.abilities.keyword.StationAbility;
import mage.abilities.keyword.StationLevelAbility;
import mage.cards.CardImpl;
import mage.cards.CardSetInfo;
import mage.cards.Cards;
import mage.constants.CardType;
import mage.constants.Outcome;
import mage.constants.SubType;
import mage.constants.SuperType;
import mage.game.Game;
import mage.players.Player;

import java.util.UUID;

public final class USSEnterpriseCTimeTossed extends CardImpl {

    public USSEnterpriseCTimeTossed(UUID ownerId, CardSetInfo setInfo) {
        super(ownerId, setInfo, new CardType[]{CardType.ARTIFACT}, "{5}");
        this.supertype.add(SuperType.LEGENDARY);
        this.addSubType(SubType.SPACECRAFT);
        this.power = new MageInt(6);
        this.toughness = new MageInt(6);

        // When U.S.S. Enterprise-C enters or dies, you may discard your hand. If you do, draw a card for each card discarded this way.
        this.addAbility(new EntersBattlefieldOrDiesSourceTriggeredAbility(new EnterpriseCDiscardEffect(), true));

        // Station (Tap another creature you control: Put charge counters equal to its power on this Spacecraft. Station only as a sorcery. It's an artifact creature at 3+.)
        this.addAbility(new StationAbility());

        // 3+ | Flying
        this.addAbility(new StationLevelAbility(3).withLevelAbility(FlyingAbility.getInstance()).withPT(6, 6));
    }

    private USSEnterpriseCTimeTossed(final USSEnterpriseCTimeTossed card) {
        super(card);
    }

    @Override
    public USSEnterpriseCTimeTossed copy() {
        return new USSEnterpriseCTimeTossed(this);
    }
}

final class EnterpriseCDiscardEffect extends OneShotEffect {

    EnterpriseCDiscardEffect() {
        super(Outcome.DrawCard);
        staticText = "discard your hand. If you do, draw a card for each card discarded this way";
    }

    private EnterpriseCDiscardEffect(final EnterpriseCDiscardEffect effect) {
        super(effect);
    }

    @Override
    public boolean apply(Game game, Ability source) {
        Player controller = game.getPlayer(source.getControllerId());
        if (controller == null) {
            return false;
        }
        Cards discarded = controller.discard(controller.getHand().size(), false, false, source, game);
        controller.drawCards(discarded.size(), source, game);
        return true;
    }

    @Override
    public EnterpriseCDiscardEffect copy() {
        return new EnterpriseCDiscardEffect(this);
    }
}
