package mage.cards.m;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

import mage.abilities.Ability;
import mage.abilities.common.EntersBattlefieldTriggeredAbility;
import mage.abilities.common.SimpleActivatedAbility;
import mage.abilities.costs.common.SacrificeSourceCost;
import mage.abilities.costs.mana.ManaCostsImpl;
import mage.abilities.dynamicvalue.common.ControllerSpeedCount;
import mage.abilities.effects.Effect;
import mage.abilities.effects.OneShotEffect;
import mage.abilities.effects.common.GainLifeEffect;
import mage.abilities.effects.common.SacrificeAllEffect;
import mage.abilities.effects.common.SacrificeOpponentsEffect;
import mage.abilities.effects.common.discard.DiscardEachPlayerEffect;
import mage.abilities.keyword.StartYourEnginesAbility;
import mage.cards.CardImpl;
import mage.cards.CardSetInfo;
import mage.constants.CardType;
import mage.constants.Outcome;
import mage.filter.StaticFilters;
import mage.game.Game;
import mage.game.permanent.Permanent;

/**
 *
 * @author Jmlundeen, JayDi85
 */
public final class MomentumBreaker extends CardImpl {

    public MomentumBreaker(UUID ownerId, CardSetInfo setInfo) {
        super(ownerId, setInfo, new CardType[]{CardType.ENCHANTMENT}, "{1}{B}");
        

        // Start your engines!
        this.addAbility(new StartYourEnginesAbility());

        // When this enchantment enters, each opponent sacrifices a creature or Vehicle of their choice. Each opponent who can't discards a card.
        this.addAbility(new EntersBattlefieldTriggeredAbility(new MomentumBreakerEffect()));
        // {2}, Sacrifice this enchantment: You gain life equal to your speed.
        Effect gainLifeEffect = new GainLifeEffect(ControllerSpeedCount.instance).setText("You gain life equal to your speed");
        Ability ability = new SimpleActivatedAbility(gainLifeEffect,new ManaCostsImpl<>("{2}"));
        ability.addCost(new SacrificeSourceCost());
        this.addAbility(ability);
    }

    private MomentumBreaker(final MomentumBreaker card) {
        super(card);
    }

    @Override
    public MomentumBreaker copy() {
        return new MomentumBreaker(this);
    }
}

class MomentumBreakerEffect extends OneShotEffect {

    MomentumBreakerEffect() {
        super(Outcome.Benefit);
        this.staticText = "each opponent sacrifices a creature or Vehicle of their choice. " +
                "Each opponent who can't discards a card.";
    }

    private MomentumBreakerEffect(final MomentumBreakerEffect effect) {
        super(effect);
    }

    @Override
    public MomentumBreakerEffect copy() {
        return new MomentumBreakerEffect(this);
    }

    @Override
    public boolean apply(Game game, Ability source) {
        new SacrificeOpponentsEffect(StaticFilters.FILTER_PERMANENT_CREATURE_OR_VEHICLE).apply(game, source);
        List<Permanent> sacrificed = SacrificeAllEffect.getSacrificedPermanentsList(source.getSourceId(), game, false);
        Set<UUID> sacrificedPlayers = sacrificed == null
                ? Collections.emptySet()
                : sacrificed.stream().map(Permanent::getControllerId).collect(Collectors.toSet());
        game.processAction();

        Map<UUID, Integer> playerAmounts = new LinkedHashMap<>();
        for (UUID opponentId : game.getOpponents(source.getControllerId())) {
            if (!sacrificedPlayers.contains(opponentId)) {
                playerAmounts.put(opponentId, 1);
            }
        }
        DiscardEachPlayerEffect.doDiscard(game, source, playerAmounts, false);
        return true;
    }
}
