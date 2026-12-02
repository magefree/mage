package mage.cards.g;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import mage.MageObjectReference;
import mage.abilities.Ability;
import mage.abilities.common.ActivateAsSorceryActivatedAbility;
import mage.abilities.common.SimpleActivatedAbility;
import mage.abilities.costs.common.SacrificeSourceCost;
import mage.abilities.costs.common.TapSourceCost;
import mage.abilities.costs.mana.GenericManaCost;
import mage.abilities.effects.ContinuousEffectImpl;
import mage.abilities.effects.OneShotEffect;
import mage.abilities.effects.common.ExileTargetEffect;
import mage.cards.*;
import mage.constants.*;
import mage.counters.CounterType;
import mage.counters.Counters;
import mage.filter.StaticFilters;
import mage.game.ExileZone;
import mage.game.Game;
import mage.game.permanent.Permanent;
import mage.players.Player;
import mage.target.common.TargetCardInGraveyard;
import mage.util.CardUtil;

/**
 * @author Cguy7777
 */
public final class GhostVacuum extends CardImpl {

    public GhostVacuum(UUID ownerId, CardSetInfo setInfo) {
        super(ownerId, setInfo, new CardType[]{CardType.ARTIFACT}, "{1}");

        // {T}: Exile target card from a graveyard.
        Ability exileAbility
                = new SimpleActivatedAbility(new ExileTargetEffect().setToSourceExileZone(true), new TapSourceCost());
        exileAbility.addTarget(new TargetCardInGraveyard());
        this.addAbility(exileAbility);

        // {6}, {T}, Sacrifice Ghost Vacuum:
        // Put each creature card exiled with Ghost Vacuum onto the battlefield under your control with a flying counter on it.
        // Each of them is a 1/1 Spirit in addition to its other types. Activate only as a sorcery.
        Ability putOntoBattlefieldAbility
                = new ActivateAsSorceryActivatedAbility(new GhostVacuumEffect(), new GenericManaCost(6));
        putOntoBattlefieldAbility.addCost(new TapSourceCost());
        putOntoBattlefieldAbility.addCost(new SacrificeSourceCost());
        this.addAbility(putOntoBattlefieldAbility);
    }

    private GhostVacuum(final GhostVacuum card) {
        super(card);
    }

    @Override
    public GhostVacuum copy() {
        return new GhostVacuum(this);
    }
}

class GhostVacuumEffect extends OneShotEffect {

    GhostVacuumEffect() {
        super(Outcome.Benefit);
        staticText = "Put each creature card exiled with {this} onto the battlefield under your control " +
                "with a flying counter on it. Each of them is a 1/1 Spirit in addition to its other types.";
    }

    private GhostVacuumEffect(final GhostVacuumEffect effect) {
        super(effect);
    }

    @Override
    public boolean apply(Game game, Ability source) {
        Player player = game.getPlayer(source.getControllerId());
        ExileZone exileZone = game.getExile().getExileZone(CardUtil.getExileZoneId(game, source));

        if (player == null || exileZone == null || exileZone.isEmpty()) {
            return false;
        }

        // Put each creature card exiled with Ghost Vacuum
        // onto the battlefield under your control with a flying counter on it.
        Cards creatureCards = new CardsImpl(exileZone.getCards(StaticFilters.FILTER_CARD_CREATURE, game));
        Counters countersToAdd = new Counters();
        countersToAdd.addCounter(CounterType.FLYING.createInstance());
        List<MageObjectReference> entering = new ArrayList<>();
        for (Card card : creatureCards.getCards(game)) {
            game.setEnterWithCounters(card.getId(), countersToAdd.copy());
            Card front = CardUtil.getDefaultCardSideForBattlefield(game, card);
            entering.add(new MageObjectReference(front, game, 1));
        }
        game.addEffect(new GhostVacuumSpiritEffect(entering), source);
        player.moveCards(creatureCards, Zone.BATTLEFIELD, source, game);
        return true;
    }

    @Override
    public GhostVacuumEffect copy() {
        return new GhostVacuumEffect(this);
    }
}

class GhostVacuumSpiritEffect extends ContinuousEffectImpl {

    private final List<MageObjectReference> entering;

    GhostVacuumSpiritEffect(List<MageObjectReference> entering) {
        super(Duration.Custom, Outcome.Benefit);
        this.entering = new ArrayList<>(entering);
    }

    private GhostVacuumSpiritEffect(final GhostVacuumSpiritEffect effect) {
        super(effect);
        this.entering = new ArrayList<>(effect.entering);
    }

    @Override
    public boolean hasLayer(Layer layer) {
        return layer == Layer.TypeChangingEffects_4 || layer == Layer.PTChangingEffects_7;
    }

    @Override
    public boolean apply(Layer layer, SubLayer sublayer, Ability source, Game game) {
        // Only bind to cards that arrive during this resolution.
        if (game.getStack().getStackObject(source.getId()) != null) {
            for (MageObjectReference reference : entering) {
                if (reference.getPermanent(game) != null && !affectedObjectList.contains(reference)) {
                    affectedObjectList.add(reference);
                }
            }
        }
        for (MageObjectReference reference : affectedObjectList) {
            Permanent permanent = reference.getPermanent(game);
            if (permanent == null) {
                continue;
            }
            if (layer == Layer.TypeChangingEffects_4) {
                permanent.addSubType(game, SubType.SPIRIT);
            } else if (layer == Layer.PTChangingEffects_7 && sublayer == SubLayer.SetPT_7b) {
                permanent.getPower().setModifiedBaseValue(1);
                permanent.getToughness().setModifiedBaseValue(1);
            }
        }
        return true;
    }

    @Override
    public boolean apply(Game game, Ability source) {
        return false;
    }

    @Override
    public boolean isInactive(Ability source, Game game) {
        return game.getStack().getStackObject(source.getId()) == null
                && affectedObjectList.stream().noneMatch(reference -> reference.getPermanent(game) != null);
    }

    @Override
    public GhostVacuumSpiritEffect copy() {
        return new GhostVacuumSpiritEffect(this);
    }
}
