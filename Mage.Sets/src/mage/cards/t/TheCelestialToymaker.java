package mage.cards.t;

import java.util.*;

import mage.MageInt;
import mage.MageObject;
import mage.abilities.Ability;
import mage.abilities.common.AttacksTriggeredAbility;
import mage.abilities.dynamicvalue.DynamicValue;
import mage.abilities.dynamicvalue.MultipliedValue;
import mage.abilities.effects.Effect;
import mage.abilities.effects.OneShotEffect;
import mage.abilities.effects.common.LoseLifeOpponentsEffect;
import mage.abilities.hint.ValueHint;
import mage.abilities.triggers.BeginningOfEndStepTriggeredAbility;
import mage.cards.Cards;
import mage.cards.CardsImpl;
import mage.constants.*;
import mage.cards.CardImpl;
import mage.cards.CardSetInfo;
import mage.filter.FilterCard;
import mage.game.Game;
import mage.game.events.GameEvent;
import mage.players.Player;
import mage.target.TargetCard;
import mage.watchers.Watcher;

/**
 *
 * @author Grath
 */
public final class TheCelestialToymaker extends CardImpl {

    private static final DynamicValue hintValue = new TheCelestialToymakerDynamicValue();
    private static final DynamicValue xValue = new MultipliedValue(hintValue, 2);

    public TheCelestialToymaker(UUID ownerId, CardSetInfo setInfo) {
        super(ownerId, setInfo, new CardType[]{CardType.CREATURE}, "{W}{U}{B}");
        
        this.supertype.add(SuperType.LEGENDARY);
        this.subtype.add(SubType.ROGUE);
        this.subtype.add(SubType.ARTIFICER);
        this.power = new MageInt(2);
        this.toughness = new MageInt(4);

        // Whenever The Celestial Toymaker attacks, look at the top three cards of your library. Exile any number of
        // them in a face-down pile and the rest in a face-up pile. Defending player chooses one of those piles. Put
        // that pile into your hand.
        this.addAbility(new AttacksTriggeredAbility(new TheCelestialToymakerAttackEffect(), false, "", SetTargetPointer.PLAYER));

        // At the beginning of each end step, each opponent loses 2 life for each spell or ability that caused one or
        // more players to guess or to group cards or permanents into a pile this turn.
        this.addAbility(new BeginningOfEndStepTriggeredAbility(TargetController.ANY,
                new LoseLifeOpponentsEffect(xValue).setText(
                        "each opponent loses 2 life for each spell or ability that caused one or " +
                        "more players to guess or to group cards or permanents into a pile this turn."
                ), false
        ).addHint(new ValueHint("Spells or abilities that caused one or more players to guess or "
                + "to group cards or permanents into a pile this turn", hintValue)), new TheCelestialToymakerWatcher());
    }

    private TheCelestialToymaker(final TheCelestialToymaker card) {
        super(card);
    }

    @Override
    public TheCelestialToymaker copy() {
        return new TheCelestialToymaker(this);
    }
}

class TheCelestialToymakerAttackEffect extends OneShotEffect {

    private static final FilterCard filter = new FilterCard("cards for the face-down pile");

    TheCelestialToymakerAttackEffect() {
        super(Outcome.Benefit);
        this.staticText = "look at the top three cards of your library. Exile any number of them in a face-down pile "
                + "and the rest in a face-up pile. Defending player chooses one of those piles. Put that pile into "
                + "your hand.";
    }

    private TheCelestialToymakerAttackEffect(final TheCelestialToymakerAttackEffect effect) {
        super(effect);
    }

    @Override
    public TheCelestialToymakerAttackEffect copy() {
        return new TheCelestialToymakerAttackEffect(this);
    }

    @Override
    public boolean apply(Game game, Ability source) {
        Player controller = game.getPlayer(source.getControllerId());
        MageObject sourceObject = source.getSourceObject(game);
        if (controller == null || sourceObject == null) {
            return false;
        }
        Cards cards = new CardsImpl(controller.getLibrary().getTopCards(game, 3));
        TargetCard target = new TargetCard(0, Integer.MAX_VALUE, Zone.LIBRARY, filter);
        controller.choose(outcome, cards, target, source, game);
        Cards faceDownPile = new CardsImpl(target.getTargets());
        target.getTargets().forEach(cards::remove);
        controller.revealCards(sourceObject.getIdName() + " - face-up pile", cards, game);
        game.informPlayers(controller.getLogName() + " puts " + faceDownPile.size() + " card" + (faceDownPile.size() == 1 ? "" : "s") + " into the face-down pile");
        game.fireEvent(GameEvent.getEvent(GameEvent.EventType.PILED, controller.getId(), source, source.getControllerId(), cards.size() + faceDownPile.size()));

        Player defendingPlayer = game.getPlayer(this.getTargetPointer().getFirst(game, source));
        boolean choice = defendingPlayer.chooseUse(outcome, "Choose a pile to put into " + controller.getLogName() + "'s hand.", null, "Face-down", "Face-up", source, game);
        if (choice) {
            controller.moveCards(faceDownPile, Zone.HAND, source, game);
        }
        else {
            controller.moveCards(cards, Zone.HAND, source, game);
        }
        return true;
    }
}

class TheCelestialToymakerDynamicValue implements DynamicValue {

    @Override
    public int calculate(Game game, Ability sourceAbility, Effect effect) {
        TheCelestialToymakerWatcher watcher = game.getState().getWatcher(TheCelestialToymakerWatcher.class);
        if (watcher != null) {
            return watcher.countInRangeOfPlayer(sourceAbility.getControllerId(), game);
        }
        return 0;
    }

    @Override
    public TheCelestialToymakerDynamicValue copy() {
        return new TheCelestialToymakerDynamicValue();
    }

    @Override
    public String toString() {
        return "1";
    }

    @Override
    public String getMessage() {
        return "spells or abilities that caused an opponent to guess or to group cards or to group cards or permanents into a pile";
    }
}

class TheCelestialToymakerWatcher extends Watcher {

    // Ability -> Players who guessed or piled
    private final Map<UUID, List<UUID>> effectsGuessedOrPiledMap = new HashMap<>();

    public TheCelestialToymakerWatcher() {
        super(WatcherScope.GAME);
    }

    @Override
    public void watch(GameEvent event, Game game) {
        if ((event.getType() == GameEvent.EventType.GUESSED || event.getType() == GameEvent.EventType.PILED)
                && event.getAmount() > 0) {
            effectsGuessedOrPiledMap.putIfAbsent(event.getSourceId(), new ArrayList<>());
            effectsGuessedOrPiledMap.get(event.getSourceId()).add(event.getTargetId());
        }
    }

    @Override
    public void reset() {
        effectsGuessedOrPiledMap.clear();
        super.reset();
    }

    int countInRangeOfPlayer(UUID playerId, Game game) {
        Set<UUID> opponentsInRange = game.getOpponents(playerId);
        int effectsCount = 0;
        for (UUID source : effectsGuessedOrPiledMap.keySet()) {
            for (UUID player : effectsGuessedOrPiledMap.get(source)) {
                if (player == playerId || opponentsInRange.contains(player)) {
                    effectsCount++;
                }
            }
        }
        return effectsCount;
    }
}