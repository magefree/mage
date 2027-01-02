package mage.cards.e;

import mage.Mana;
import mage.abilities.Ability;
import mage.abilities.common.LandfallAbility;
import mage.abilities.condition.common.SourceHasCounterCondition;
import mage.abilities.decorator.ConditionalOneShotEffect;
import mage.abilities.effects.OneShotEffect;
import mage.abilities.effects.common.asthought.PlayFromNotOwnHandZoneTargetEffect;
import mage.abilities.effects.common.counter.AddCountersSourceEffect;
import mage.abilities.effects.mana.AddManaToManaPoolSourceControllerEffect;
import mage.cards.Card;
import mage.cards.CardImpl;
import mage.cards.CardSetInfo;
import mage.constants.CardType;
import mage.constants.Duration;
import mage.constants.Outcome;
import mage.constants.Zone;
import mage.counters.CounterType;
import mage.game.Game;
import mage.players.Player;
import mage.target.targetpointer.FixedTarget;

import java.util.UUID;

public final class ExploratoryMission extends CardImpl {

    public ExploratoryMission(UUID ownerId, CardSetInfo setInfo) {
        super(ownerId, setInfo, new CardType[]{CardType.ENCHANTMENT}, "{2}{R}{R}");

        // Landfall — Whenever a land you control enters, put a quest counter on this enchantment. Then exile cards from the top of your library until you exile a nonland card. You may play that card this turn. If this enchantment has five or more quest counters on it, add {R}{R}.
        Ability ability = new LandfallAbility(new AddCountersSourceEffect(CounterType.QUEST.createInstance()), false);
        ability.addEffect(new ExploratoryMissionExileEffect());
        ability.addEffect(new ConditionalOneShotEffect(
                new AddManaToManaPoolSourceControllerEffect(Mana.RedMana(2)),
                new SourceHasCounterCondition(CounterType.QUEST, 5),
                "If {this} has five or more quest counters on it, add {R}{R}"
        ));
        this.addAbility(ability);
    }

    private ExploratoryMission(final ExploratoryMission card) {
        super(card);
    }

    @Override
    public ExploratoryMission copy() {
        return new ExploratoryMission(this);
    }
}

class ExploratoryMissionExileEffect extends OneShotEffect {

    ExploratoryMissionExileEffect() {
        super(Outcome.Benefit);
        staticText = "Then exile cards from the top of your library until you exile a nonland card. "
                + "You may play that card this turn";
    }

    private ExploratoryMissionExileEffect(final ExploratoryMissionExileEffect effect) {
        super(effect);
    }

    @Override
    public ExploratoryMissionExileEffect copy() {
        return new ExploratoryMissionExileEffect(this);
    }

    @Override
    public boolean apply(Game game, Ability source) {
        Player controller = game.getPlayer(source.getControllerId());
        if (controller == null) {
            return false;
        }
        for (Card card : controller.getLibrary().getCards(game)) {
            boolean land = card.isLand(game);
            if (controller.moveCards(card, Zone.EXILED, source, game) && !land
                    && game.getState().getZone(card.getId()) == Zone.EXILED) {
                game.addEffect(new PlayFromNotOwnHandZoneTargetEffect(Zone.EXILED, Duration.EndOfTurn)
                        .setTargetPointer(new FixedTarget(card, game)), source);
                break;
            }
        }
        return true;
    }
}
