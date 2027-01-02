package mage.cards.a;

import mage.MageInt;
import mage.abilities.Ability;
import mage.abilities.effects.OneShotEffect;
import mage.abilities.effects.common.DrawCardAllEffect;
import mage.abilities.keyword.VigilanceAbility;
import mage.abilities.triggers.BeginningOfCombatTriggeredAbility;
import mage.cards.Card;
import mage.cards.CardImpl;
import mage.cards.CardSetInfo;
import mage.cards.CardsImpl;
import mage.constants.AbilityWord;
import mage.constants.CardType;
import mage.constants.Outcome;
import mage.constants.SubType;
import mage.constants.SuperType;
import mage.counters.CounterType;
import mage.game.Game;
import mage.game.permanent.Permanent;
import mage.players.Player;

import java.util.UUID;

public final class AmbassadorKEhleyr extends CardImpl {

    public AmbassadorKEhleyr(UUID ownerId, CardSetInfo setInfo) {
        super(ownerId, setInfo, new CardType[]{CardType.CREATURE}, "{2}{W}");
        this.supertype.add(SuperType.LEGENDARY);
        this.addSubType(SubType.KLINGON, SubType.HUMAN, SubType.ADVISOR);
        this.power = new MageInt(2);
        this.toughness = new MageInt(2);

        // Vigilance
        this.addAbility(VigilanceAbility.getInstance());

        // Parley — At the beginning of combat on your turn, each player reveals the top card of their library, then draws a card. For each nonland card revealed this way, put a +1/+1 counter on Ambassador K'Ehleyr.
        Ability parley = new BeginningOfCombatTriggeredAbility(new KEhleyrParleyEffect());
        parley.setAbilityWord(AbilityWord.PARLEY);
        this.addAbility(parley);
    }

    private AmbassadorKEhleyr(final AmbassadorKEhleyr card) {
        super(card);
    }

    @Override
    public AmbassadorKEhleyr copy() {
        return new AmbassadorKEhleyr(this);
    }
}

final class KEhleyrParleyEffect extends OneShotEffect {

    KEhleyrParleyEffect() {
        super(Outcome.BoostCreature);
        staticText = "each player reveals the top card of their library, then draws a card. For each nonland card revealed this way, put a +1/+1 counter on {this}";
    }

    private KEhleyrParleyEffect(final KEhleyrParleyEffect effect) {
        super(effect);
    }

    @Override
    public boolean apply(Game game, Ability source) {
        int count = 0;
        for (UUID id : game.getState().getPlayersInRange(source.getControllerId(), game)) {
            Player player = game.getPlayer(id);
            if (player == null) {
                continue;
            }
            Card top = player.getLibrary().getFromTop(game);
            if (top != null) {
                player.revealCards(source, new CardsImpl(top), game);
                if (!top.isLand(game)) {
                    count++;
                }
            }
        }
        new DrawCardAllEffect(1).apply(game, source);
        Permanent ambassador = source.getSourcePermanentIfItStillExists(game);
        if (ambassador != null && count > 0) {
            ambassador.addCounters(CounterType.P1P1.createInstance(count), source, game);
        }
        return true;
    }

    @Override
    public KEhleyrParleyEffect copy() {
        return new KEhleyrParleyEffect(this);
    }
}
