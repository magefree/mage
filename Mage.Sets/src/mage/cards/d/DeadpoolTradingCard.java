package mage.cards.d;

import mage.MageInt;
import mage.abilities.Ability;
import mage.abilities.common.AsEntersBattlefieldAbility;
import mage.abilities.common.SimpleActivatedAbility;
import mage.abilities.costs.common.SacrificeSourceCost;
import mage.abilities.costs.mana.GenericManaCost;
import mage.abilities.effects.OneShotEffect;
import mage.abilities.effects.common.LoseLifeSourceControllerEffect;
import mage.abilities.effects.common.continuous.ExchangeTextBoxesEffect;
import mage.abilities.triggers.BeginningOfUpkeepTriggeredAbility;
import mage.cards.CardImpl;
import mage.cards.CardSetInfo;
import mage.constants.CardType;
import mage.constants.Outcome;
import mage.constants.SubType;
import mage.constants.SuperType;
import mage.constants.Zone;
import mage.filter.common.FilterCreaturePermanent;
import mage.game.Game;
import mage.game.events.ZoneChangeEvent;
import mage.game.permanent.Permanent;
import mage.game.permanent.PermanentToken;
import mage.players.Player;
import mage.players.PlayerList;
import mage.target.TargetPermanent;
import mage.util.CardUtil;

import java.util.UUID;

public final class DeadpoolTradingCard extends CardImpl {

    public DeadpoolTradingCard(UUID ownerId, CardSetInfo setInfo) {
        super(ownerId, setInfo, new CardType[]{CardType.CREATURE}, "{2}{B}{R}");

        this.supertype.add(SuperType.LEGENDARY);
        this.subtype.add(SubType.MUTANT);
        this.subtype.add(SubType.MERCENARY);
        this.subtype.add(SubType.HERO);
        this.power = new MageInt(5);
        this.toughness = new MageInt(3);

        // As Deadpool enters, you may exchange his text box and another creature's.
        this.addAbility(new AsEntersBattlefieldAbility(new DeadpoolTradingCardEffect()));

        // At the beginning of your upkeep, you lose 3 life.
        this.addAbility(new BeginningOfUpkeepTriggeredAbility(new LoseLifeSourceControllerEffect(3)));

        // {3}, Sacrifice this creature: Each other player draws a card.
        Ability ability = new SimpleActivatedAbility(new DeadpoolTradingCardDrawEffect(), new GenericManaCost(3));
        ability.addCost(new SacrificeSourceCost().setText("sacrifice this creature")); // the other creature can get this text
        this.addAbility(ability);
    }

    private DeadpoolTradingCard(final DeadpoolTradingCard card) {
        super(card);
    }

    @Override
    public DeadpoolTradingCard copy() {
        return new DeadpoolTradingCard(this);
    }
}

class DeadpoolTradingCardEffect extends OneShotEffect {

    DeadpoolTradingCardEffect() {
        super(Outcome.Neutral);
        staticText = "you may exchange his text box and another creature's";
    }

    private DeadpoolTradingCardEffect(final DeadpoolTradingCardEffect effect) {
        super(effect);
    }

    @Override
    public DeadpoolTradingCardEffect copy() {
        return new DeadpoolTradingCardEffect(this);
    }

    @Override
    public boolean apply(Game game, Ability source) {
        Player controller = game.getPlayer(source.getControllerId());
        Permanent deadpool = game.getPermanentEntering(source.getSourceId());
        if (controller == null || deadpool == null) {
            return false;
        }
        // CR 614.12: if the effects already in place (Dress Down, Humility...) would take this ability away from
        // Deadpool on the battlefield, it doesn't apply
        if (!keepsThisAbilityOnBattlefield(deadpool, source, game)) {
            return false;
        }
        // "another creature": chosen, not targeted (hexproof and shroud don't stop it)
        FilterCreaturePermanent filter = new FilterCreaturePermanent("another creature");
        TargetPermanent target = new TargetPermanent(filter);
        target.withNotTarget(true);
        if (!target.canChoose(controller.getId(), source, game)) {
            return false;
        }
        // The received text can have the same ability again (another Deadpool's text): it may apply too (CR 614.5, 616.2),
        // but AI always answers yes and would never stop, so it does one exchange for each entering only
        String exchangedKey = CardUtil.getCardZoneString("DeadpoolTradingCardExchanged", source.getSourceId(), game);
        Outcome outcome = game.getState().getValue(exchangedKey) == null ? Outcome.Neutral : Outcome.AIDontUseIt;
        if (!controller.chooseUse(outcome, "Exchange the text box of " + deadpool.getLogName()
                + " and another creature's?", source, game)) {
            return false;
        }
        controller.choose(Outcome.Neutral, target, source, game);
        Permanent other = game.getPermanent(target.getFirstTarget());
        if (other == null || other.getId().equals(deadpool.getId())) {
            return false;
        }
        ExchangeTextBoxesEffect effect = new ExchangeTextBoxesEffect(deadpool, other, game);
        // the texts to exchange are captured in layer 3 (Volrath's Shapeshifter, earlier exchanges, face-down
        // status...): it's done in a simulated game where Deadpool is already on the battlefield, because
        // recalculating the real state now would drop the effects made for the entering object ("enters as a copy")
        Game simulation = simulateOnBattlefield(deadpool, source, game);
        if (simulation != null) {
            simulation.addEffect(effect, source);
            simulation.applyEffects();
            Permanent simulatedDeadpool = simulation.getPermanent(deadpool.getId());
            Permanent simulatedOther = simulation.getPermanent(other.getId());
            if (simulatedDeadpool != null && simulatedOther != null) {
                effect.takeTextFrom(ExchangeTextBoxesEffect.findAdded(simulatedDeadpool, simulatedOther, simulation));
            }
        }
        // as it enters: Deadpool enters with the other creature's text (its enters abilities apply, CR 614.12)
        effect.applyNow(source, game);
        game.addEffect(effect, source);
        game.getState().setValue(exchangedKey, true);
        game.informPlayers(controller.getLogName() + " exchanges the text boxes of "
                + deadpool.getLogName() + " and " + other.getLogName());
        return true;
    }

    /**
     * CR 614.12: the "as enters" ability applies only if Deadpool still has it once on the battlefield, taking into
     * account the continuous effects that already exist
     */
    private static boolean keepsThisAbilityOnBattlefield(Permanent entering, Ability source, Game game) {
        Game simulation = simulateOnBattlefield(entering, source, game);
        if (simulation == null) {
            return true;
        }
        simulation.applyEffects();
        Permanent onBattlefield = simulation.getPermanent(entering.getId());
        return onBattlefield != null && onBattlefield.getAbilities(simulation).stream()
                .anyMatch(ability -> ability instanceof AsEntersBattlefieldAbility
                        && ability.getOriginalId().equals(source.getOriginalId())); // same ability, any copy
    }

    /**
     * A simulated game with a copy of the entering permanent already on the battlefield, null before the game
     * starts (cards put onto the battlefield by the test setup)
     */
    private static Game simulateOnBattlefield(Permanent entering, Ability source, Game game) {
        if (game.getStartTime() == null) {
            return null;
        }
        Game simulation = game.createSimulationForPlayableCalc();
        Permanent probe = entering.copy();
        // the zone change counter grows on entering (ZonesHandler): effects made for the entering object, such as
        // "enters as a copy", must find it
        if (!(probe instanceof PermanentToken)) {
            probe.updateZoneChangeCounter(simulation, new ZoneChangeEvent(probe, source, probe.getControllerId(),
                    simulation.getState().getZone(probe.getId()), Zone.BATTLEFIELD));
        }
        simulation.getBattlefield().addPermanent(probe);
        simulation.getState().setZone(probe.getId(), Zone.BATTLEFIELD);
        simulation.getPermanentsEntering().remove(probe.getId());
        return simulation;
    }
}

class DeadpoolTradingCardDrawEffect extends OneShotEffect {

    DeadpoolTradingCardDrawEffect() {
        super(Outcome.DrawCard);
        staticText = "each other player draws a card";
    }

    private DeadpoolTradingCardDrawEffect(final DeadpoolTradingCardDrawEffect effect) {
        super(effect);
    }

    @Override
    public DeadpoolTradingCardDrawEffect copy() {
        return new DeadpoolTradingCardDrawEffect(this);
    }

    @Override
    public boolean apply(Game game, Ability source) {
        Player controller = game.getPlayer(source.getControllerId());
        if (controller == null) {
            return false;
        }
        // CR 121.2c: the active player draws first, then the others in turn order
        PlayerList playerList = game.getState().getPlayerList(game.getActivePlayerId());
        for (int i = 0; i < playerList.size(); i++) {
            Player player = playerList.getCurrent(game);
            if (player != null && !player.equals(controller) && controller.hasPlayerInRange(player.getId())) {
                player.drawCards(1, source, game);
            }
            playerList.getNext(game, false);
        }
        return true;
    }
}
