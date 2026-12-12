package mage.cards.t;

import mage.MageInt;
import mage.abilities.Ability;
import mage.abilities.condition.Condition;
import mage.abilities.effects.common.MillCardsControllerEffect;
import mage.abilities.effects.common.ReturnFromGraveyardToBattlefieldTargetEffect;
import mage.abilities.triggers.BeginningOfEndStepTriggeredAbility;
import mage.abilities.triggers.BeginningOfUpkeepTriggeredAbility;
import mage.cards.CardImpl;
import mage.cards.CardSetInfo;
import mage.constants.CardType;
import mage.constants.SubType;
import mage.constants.SuperType;
import mage.constants.TargetController;
import mage.constants.WatcherScope;
import mage.constants.Zone;
import mage.filter.FilterCard;
import mage.filter.common.FilterCreatureCard;
import mage.filter.predicate.mageobject.SeaMonsterPredicate;
import mage.game.Game;
import mage.game.events.GameEvent;
import mage.target.common.TargetCardInYourGraveyard;
import mage.watchers.Watcher;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 *
 * @author muz
 */
public final class TheNobleSerpent extends CardImpl {

    private static final FilterCard filter = new FilterCreatureCard("sea monster creature card from your graveyard");

    static {
        filter.add(SeaMonsterPredicate.instance);
    }

    public TheNobleSerpent(UUID ownerId, CardSetInfo setInfo) {
        super(ownerId, setInfo, new CardType[]{CardType.CREATURE}, "{5}{B}{G}{U}");

        this.supertype.add(SuperType.LEGENDARY);
        this.subtype.add(SubType.SERPENT);
        this.subtype.add(SubType.NOBLE);
        this.power = new MageInt(7);
        this.toughness = new MageInt(9);

        // At the beginning of your first upkeep, if The Noble Serpent is in your command zone, mill four cards.
        this.addAbility(new TheNobleSerpentUpkeepAbility(), new TheNobleSerpentUpkeepWatcher());

        // At the beginning of your end step, return target sea monster creature card from your graveyard to the battlefield.
        Ability ability = new BeginningOfEndStepTriggeredAbility(new ReturnFromGraveyardToBattlefieldTargetEffect());
        ability.addTarget(new TargetCardInYourGraveyard(filter));
        this.addAbility(ability);
    }

    private TheNobleSerpent(final TheNobleSerpent card) {
        super(card);
    }

    @Override
    public TheNobleSerpent copy() {
        return new TheNobleSerpent(this);
    }
}

class TheNobleSerpentUpkeepAbility extends BeginningOfUpkeepTriggeredAbility {

    TheNobleSerpentUpkeepAbility() {
        super(Zone.COMMAND, TargetController.YOU, new MillCardsControllerEffect(4), false);
        setTriggerPhrase("At the beginning of your first upkeep, ");
        withInterveningIf(TheNobleSerpentCommandZoneCondition.instance);
    }

    private TheNobleSerpentUpkeepAbility(final TheNobleSerpentUpkeepAbility ability) {
        super(ability);
    }

    @Override
    public boolean checkTrigger(GameEvent event, Game game) {
        TheNobleSerpentUpkeepWatcher watcher = game.getState().getWatcher(TheNobleSerpentUpkeepWatcher.class);
        return watcher != null && watcher.isFirstUpkeep(event.getPlayerId()) && super.checkTrigger(event, game);
    }

    @Override
    public TheNobleSerpentUpkeepAbility copy() {
        return new TheNobleSerpentUpkeepAbility(this);
    }
}

enum TheNobleSerpentCommandZoneCondition implements Condition {
    instance;

    @Override
    public boolean apply(Game game, Ability source) {
        return game.getState().getZone(source.getSourceId()) == Zone.COMMAND
                && source.getSourceObjectIfItStillExists(game) != null;
    }

    @Override
    public String toString() {
        return "{this} is in your command zone";
    }
}

class TheNobleSerpentUpkeepWatcher extends Watcher {

    private final Map<UUID, Integer> upkeeps = new HashMap<>();

    TheNobleSerpentUpkeepWatcher() {
        super(WatcherScope.GAME);
    }

    @Override
    public void watch(GameEvent event, Game game) {
        if (event.getType() == GameEvent.EventType.UPKEEP_STEP_PRE) {
            upkeeps.merge(event.getPlayerId(), 1, Integer::sum);
        }
    }

    boolean isFirstUpkeep(UUID playerId) {
        return upkeeps.getOrDefault(playerId, 0) == 1;
    }
}
